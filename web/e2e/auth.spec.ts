import { expect, test, type Page } from "@playwright/test";
import { mockApi } from "./fixtures";

// DESIGN.md → Components → Login popup (FE-5.6)

const LINK_TOO_OLD = "This link isn't valid any more.";
const PASSWORD = "sommer-lied-42";

/** The login service and the learner, as far as the pages see them. */
async function mockAuth(page: Page, { signedIn = false, google = false, emailVerified = false } = {}) {
  let account = signedIn ? { email: "anas@example.com", emailVerified, role: "LEARNER" } : null;
  let displayName: string | null = signedIn ? "Anas" : null;
  const requests: { path: string; body: unknown }[] = [];
  if (signedIn) await page.addInitScript(() => localStorage.setItem("lyricsync.signed-in", "true"));

  const problem = (status: number, detail: string, errors?: unknown) => ({ status, contentType: "application/problem+json", body: JSON.stringify({ status, detail, errors }) });
  const learner = () => ({ json: { displayName, level: null, hintsSeen: [] } });
  await page.route(/\/api\/(auth|me)\//, async (route) => {
    const path = new URL(route.request().url()).pathname;
    const body = route.request().postDataJSON() as Record<string, string> | null;
    requests.push({ path, body });
    const enter = () => {
      account = { email: body?.email ?? "anas@example.com", emailVerified, role: "LEARNER" };
      return route.fulfill({ json: account });
    };
    switch (path) {
      case "/api/auth/options":
        return route.fulfill({ json: { google } });
      case "/api/auth/refresh":
        return account ? route.fulfill({ json: account }) : route.fulfill(problem(401, "Please log in."));
      case "/api/auth/signup":
        if (body?.email === "used@example.com") return route.fulfill(problem(409, "This email already has an account. Log in instead."));
        if (body?.password !== PASSWORD) {
          return route.fulfill(problem(422, "Please correct the marked fields.", [{ field: "password", message: "Add 1 more number." }]));
        }
        return enter();
      case "/api/auth/login":
        return body?.password === PASSWORD ? enter() : route.fulfill(problem(401, "The email or the password is wrong."));
      case "/api/auth/google/link":
      case "/api/auth/password/reset":
        return enter();
      case "/api/auth/verify-email":
        return body?.token === "good" ? route.fulfill({ status: 204 }) : route.fulfill(problem(410, LINK_TOO_OLD));
      case "/api/auth/password/forgot":
      case "/api/auth/verify-email/again":
        return route.fulfill({ status: 202 });
      case "/api/auth/logout":
      case "/api/auth/logout-all":
        account = null;
        return route.fulfill({ status: 204 });
      case "/api/me/guest-import":
        displayName = body?.displayName ?? null;
        return route.fulfill(learner());
      case "/api/me/learner":
        return route.fulfill(learner());
      default:
        return route.fulfill({ status: 404 });
    }
  });
  return { sent: (path: string) => requests.filter((request) => request.path === path).map(({ body }) => body) };
}

const popup = (page: Page, name: string) => page.getByRole("dialog", { name });
/** The page with the account on every screen size. */
const profile = (page: Page) => page.getByRole("main");

test.beforeEach(async ({ page }) => {
  await mockApi(page);
  await page.route("**/api/songs?*", (route) => route.fulfill({ json: { items: [], page: 0, size: 24, totalItems: 0, totalPages: 0 } }));
});

test("a guest signs up in a popup, and the page behind stays", async ({ page }) => {
  const auth = await mockAuth(page);
  await page.goto("/profile");
  await profile(page).getByRole("button", { name: "Sign up" }).click();
  const signUp = popup(page, "Sign up");
  await expect(signUp).toBeFocused();
  await expect(page).toHaveURL("/profile");
  await expect(signUp.getByRole("button", { name: "Continue with Google" })).toHaveCount(0);

  // nothing filled in: each field says so, and the first one has the focus
  await signUp.getByRole("button", { name: "Sign up" }).click();
  await expect(signUp.getByLabel("Email")).toBeFocused();
  await expect(signUp.getByLabel("Email")).toHaveAccessibleDescription("Enter your email.");

  await signUp.getByLabel("Name (optional)").fill("Anas");
  await signUp.getByLabel("Email").fill("used@example.com");
  await signUp.getByLabel("Password", { exact: true }).fill("sommer-lied");
  await signUp.getByLabel("Confirm password", { exact: true }).fill("sommer");
  await signUp.getByRole("button", { name: "Sign up" }).click();
  await expect(signUp.getByLabel("Confirm password", { exact: true })).toHaveAccessibleDescription("The passwords aren't the same.");
  await signUp.getByLabel("Confirm password", { exact: true }).fill("sommer-lied");
  await signUp.getByRole("button", { name: "Sign up" }).click();
  await expect(signUp.getByLabel("Email")).toHaveAccessibleDescription("This email already has an account. Log in instead.");

  await signUp.getByLabel("Email").fill("anas@example.com");
  await signUp.getByRole("button", { name: "Sign up" }).click();
  await expect(signUp.getByLabel("Password", { exact: true })).toHaveAccessibleDescription("Add 1 more number.");
  await signUp.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await signUp.getByLabel("Confirm password", { exact: true }).fill(PASSWORD);
  await signUp.getByRole("button", { name: "Sign up" }).click();

  const done = popup(page, "You're signed up");
  await expect(done).toContainText("anas@example.com");
  await done.getByRole("button", { name: "Go on" }).click();
  await expect(done).toBeHidden();
  await expect(profile(page).getByText("Anas", { exact: true })).toBeVisible();
  await expect(profile(page).getByText("Confirm your email with the button in our mail.")).toBeVisible();

  // the guest's answers go to the account once
  await page.reload();
  await expect(profile(page).getByText("Anas", { exact: true })).toBeVisible();
  expect(auth.sent("/api/me/guest-import")).toEqual([expect.objectContaining({ displayName: "Anas", hintsSeen: [] })]);
});

test("logging in says when something is wrong, and shows the password on request", async ({ page }) => {
  await mockAuth(page);
  await page.goto("/profile");
  await profile(page).getByRole("button", { name: "Log in" }).click();
  const logIn = popup(page, "Log in");
  await logIn.getByLabel("Email").fill("anas@example.com");
  const password = logIn.getByLabel("Password", { exact: true });
  await password.fill("wrong");
  await expect(password).toHaveAttribute("type", "password");
  await logIn.getByRole("button", { name: "Show password" }).click();
  await expect(password).toHaveAttribute("type", "text");
  await logIn.getByRole("button", { name: "Log in" }).click();
  await expect(logIn.getByRole("alert")).toHaveText("The email or the password is wrong.");
  await password.fill(PASSWORD);
  await logIn.getByRole("button", { name: "Log in" }).click();
  await expect(logIn).toBeHidden();
  await expect(profile(page).getByText("anas@example.com", { exact: true })).toBeVisible();
});

test("the keyboard stays in the popup; Escape closes it and goes back", async ({ page }) => {
  await mockAuth(page);
  await page.goto("/profile");
  const opener = profile(page).getByRole("button", { name: "Log in" });
  await opener.focus();
  await page.keyboard.press("Enter");
  const logIn = popup(page, "Log in");
  await expect(logIn).toBeFocused();
  for (let i = 0; i < 12; i++) {
    await page.keyboard.press("Tab");
    expect(await logIn.evaluate((dialog) => dialog.contains(document.activeElement))).toBe(true);
  }
  await page.keyboard.press("Escape");
  await expect(logIn).toBeHidden();
  await expect(opener).toBeFocused();
});

test("a guest at the lookup limit logs in, and the word opens", async ({ page }) => {
  await mockAuth(page);
  await page.addInitScript(() => {
    const now = new Date();
    if (!localStorage.getItem("lyricsync.lookups"))
      localStorage.setItem("lyricsync.lookups", JSON.stringify({ day: `${now.getFullYear()}-${now.getMonth() + 1}-${now.getDate()}`, words: ["a", "b", "c", "d", "e"] }));
  });
  await page.goto("/songs/words-song");
  const word = page.locator("[data-word]", { hasText: "Linde" });
  await word.focus();
  await page.keyboard.press("Enter");
  await page.getByRole("button", { name: "I already have an account" }).click();
  const logIn = popup(page, "Log in");
  await logIn.getByLabel("Email").fill("anas@example.com");
  await logIn.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await logIn.getByRole("button", { name: "Log in" }).click();
  await expect(logIn).toBeHidden();
  await expect(page.getByRole("dialog", { name: /die Linde/ })).toContainText("lime tree");
});

test("Google comes back into the popup, over the page the learner came from", async ({ page }) => {
  await mockAuth(page, { google: true });
  await page.goto("/login?google=connect&returnTo=%2Flibrary");
  const connect = popup(page, "Connect Google");
  await expect(connect).toBeVisible();
  await expect(page).toHaveURL("/library");
  await connect.getByLabel("Password", { exact: true }).fill(PASSWORD);
  await connect.getByRole("button", { name: "Connect and log in" }).click();
  await expect(connect).toBeHidden();

  await page.goto("/login?google=cancelled&returnTo=https%3A%2F%2Fevil.example");
  await expect(popup(page, "Log in").getByRole("alert")).toHaveText("You stopped the login with Google. Nothing has changed.");
  await expect(page).toHaveURL("/home");
});

test("Continue with Google leaves with the way back", async ({ page }) => {
  await mockAuth(page, { google: true });
  await page.route("**/api/auth/google?*", (route) => route.fulfill({ contentType: "text/html", body: "Google" }));
  await page.goto("/library");
  await page.goto("/profile");
  await profile(page).getByRole("button", { name: "Log in" }).click();
  const left = page.waitForRequest("**/api/auth/google?*");
  await popup(page, "Log in").getByRole("button", { name: "Continue with Google" }).click();
  expect(new URL((await left).url()).search).toBe("?returnTo=%2Fprofile&keepSignedIn=true");
});

test("the links in our mails open the popup, and their secret leaves the address", async ({ page }) => {
  const auth = await mockAuth(page);
  await page.goto("/reset-password#token=secret");
  const reset = popup(page, "Set a new password");
  await expect(page).toHaveURL("/home");
  await reset.getByLabel("New password", { exact: true }).fill(PASSWORD);
  await reset.getByLabel("Confirm password", { exact: true }).fill(PASSWORD);
  await reset.getByRole("button", { name: "Save and log in" }).click();
  await expect(reset).toBeHidden();
  expect(auth.sent("/api/auth/password/reset")).toEqual([{ token: "secret", password: PASSWORD, keepSignedIn: true }]);

  await page.goto("/verify-email#token=good");
  await expect(popup(page, "Your email is confirmed")).toBeVisible();
  expect(auth.sent("/api/auth/verify-email")).toHaveLength(1);
});

test("an old confirmation link offers a new mail", async ({ page }) => {
  await mockAuth(page, { signedIn: true });
  await page.goto("/verify-email#token=old");
  const failed = popup(page, "We couldn't confirm your email");
  await expect(failed).toContainText(LINK_TOO_OLD);
  await failed.getByRole("button", { name: "Send the mail again" }).click();
  await expect(popup(page, "Check your inbox")).toBeVisible();
});

test("a forgotten password", async ({ page }) => {
  await mockAuth(page);
  await page.goto("/login");
  await popup(page, "Log in").getByLabel("Email").fill("anas@example.com");
  await popup(page, "Log in").getByRole("button", { name: "Forgot password?" }).click();
  const forgot = popup(page, "Forgot your password?");
  await expect(forgot.getByLabel("Email")).toHaveValue("anas@example.com");
  await forgot.getByRole("button", { name: "Send the link" }).click();
  await expect(popup(page, "Check your inbox")).toContainText("If anas@example.com has an account");
});

test("a learner stays signed in and can sign out; guests cost no request", async ({ page }) => {
  const auth = await mockAuth(page, { signedIn: true, emailVerified: true });
  await page.goto("/profile");
  await expect(profile(page).getByText("Anas", { exact: true })).toBeVisible();
  await expect(profile(page).getByText("Confirm your email")).toHaveCount(0);
  await profile(page).getByRole("button", { name: "Sign out", exact: true }).click();
  await expect(profile(page).getByText("Guest")).toBeVisible();
  expect(await page.evaluate(() => localStorage.getItem("lyricsync.signed-in"))).toBeNull();
  expect(auth.sent("/api/auth/refresh")).toHaveLength(1);
});

test("whoever logs in on the landing page, or already is, goes to Home", async ({ page }) => {
  await mockAuth(page);
  await page.goto("/");
  await page.getByRole("link", { name: "Sign up" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Log in" }).click();
  await popup(page, "Log in").getByLabel("Email").fill("anna@example.com");
  await popup(page, "Log in").getByLabel("Password", { exact: true }).fill(PASSWORD);
  await popup(page, "Log in").getByRole("button", { name: "Log in" }).click();
  await expect(page).toHaveURL("/home");
  await page.goto("/");
  await expect(page).toHaveURL("/home");
});
