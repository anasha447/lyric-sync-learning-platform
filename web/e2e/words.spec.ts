import { expect, test, type Locator, type Page } from "@playwright/test";
import { audioTime, mockApi } from "./fixtures";

// DESIGN.md → Components → Gender token, Lyric line, Word card and Toasts (FE-4.8)

const lyrics = (page: Page) => page.getByRole("list", { name: "Lyrics" });
const word = (page: Page, text: string) => lyrics(page).locator(`[data-word$="/${text}"]`);
const card = (page: Page, title: string | RegExp) => page.getByRole("dialog", { name: title });
const hint = (page: Page) => page.getByText("Press and hold a word to see what it means.");
const isPaused = (page: Page) => page.evaluate(() => document.querySelector("audio")!.paused);
const isPhone = () => test.info().project.name === "phone";

/** A finger on the word for `ms`, moving `dy` before it lifts. */
async function hold(page: Page, target: Locator, ms = 700, dy = 0) {
  await target.scrollIntoViewIfNeeded();
  const box = (await target.boundingBox())!;
  const [x, y] = [box.x + box.width / 2, box.y + box.height / 2];
  const cdp = await page.context().newCDPSession(page);
  await cdp.send("Input.dispatchTouchEvent", { type: "touchStart", touchPoints: [{ x, y }] });
  if (dy) await cdp.send("Input.dispatchTouchEvent", { type: "touchMove", touchPoints: [{ x, y: y + dy }] });
  await page.waitForTimeout(ms);
  await cdp.send("Input.dispatchTouchEvent", { type: "touchEnd", touchPoints: [] });
}

/** The device's own way to look up a word. */
const lookUp = (page: Page, text: string) => (isPhone() ? hold(page, word(page, text)) : word(page, text).click());

test.beforeEach(async ({ page }) => {
  await mockApi(page);
  await page.goto("/songs/words-song");
  await expect(word(page, "Brunnen")).toBeVisible();
});

test("nouns have their gender's colour; der die das explains it", async ({ page }) => {
  await expect(word(page, "Brunnen")).toHaveCSS("color", "rgb(110, 168, 254)");
  await expect(word(page, "Linde")).toHaveCSS("color", "rgb(255, 122, 138)");
  await expect(word(page, "Tore")).toHaveCSS("color", "rgb(139, 214, 107)");
  await expect(lyrics(page).getByRole("button", { name: /^Brunnen ?, masculine$/ })).toHaveCount(1);
  await expect(lyrics(page).locator("sup")).toHaveCount(0);

  await page.getByRole("button", { name: /der.*die.*das/ }).click();
  await expect(page.getByText("feminine", { exact: true })).toBeVisible();
  await expect(page.getByRole("switch")).toHaveCount(0);
  await page.keyboard.press("Escape");
  await expect(page.getByText("feminine", { exact: true })).toHaveCount(0);
});

test("looking up a word pauses the song and shows what it means", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page)).toBeGreaterThan(0.1);
  await lookUp(page, "Tore");

  const open = card(page, /das Tor/);
  await expect(open).toBeVisible();
  await expect(open).toContainText("Tore");
  await expect(open).toContainText("Noun, neuter");
  await expect(open.locator("[data-meanings]")).toHaveText("gate");
  expect(await isPaused(page)).toBe(true);

  // letting go didn't count as a tap on the line
  const paused = await audioTime(page);
  await page.waitForTimeout(300);
  expect(await audioTime(page)).toBe(paused);
});

test("closing the card plays on from the word, also after Hear the line", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page)).toBeGreaterThan(0.1);
  await lookUp(page, "Brunnen");
  await expect(card(page, /der Brunnen/)).toBeVisible();
  const paused = await audioTime(page);
  await page.getByRole("button", { name: "Hear the line" }).click();
  await expect.poll(() => isPaused(page)).toBe(false);
  await page.getByRole("button", { name: "Close the word card" }).click();
  await page.waitForTimeout(200);
  expect(await isPaused(page)).toBe(false);
  expect(await audioTime(page)).toBeGreaterThanOrEqual(paused);
  expect(await audioTime(page)).toBeLessThan(paused + 1.2);
});

test("either half of a split verb shows the whole verb and highlights both", async ({ page }) => {
  await lookUp(page, "an");
  await expect(card(page, "anrufen")).toContainText("rufe … an");
  const none = "rgba(0, 0, 0, 0)";
  await expect(word(page, "rufe")).not.toHaveCSS("background-color", none);
  await expect(word(page, "an")).not.toHaveCSS("background-color", none);
  await expect(word(page, "Ich")).toHaveCSS("background-color", none);
});

test("the card shows a noun's plural and a verb's tenses", async ({ page }) => {
  await lookUp(page, "rufe");
  await expect(card(page, "anrufen").getByRole("definition")).toHaveText(["er ruft an", "er rief an", "er hat angerufen"]);
  await page.getByRole("button", { name: "Close the word card" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await lookUp(page, "Brunnen");
  await expect(card(page, /der Brunnen/).getByRole("definition")).toHaveText(["die Brunnen"]);
  await page.getByRole("button", { name: "Close the word card" }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await lookUp(page, "Tore");
  await expect(card(page, /das Tor/).getByRole("definition")).toHaveCount(0);
});

test("Hear the line plays the line once and stops at its end", async ({ page }) => {
  await lookUp(page, "rufe");
  await page.getByRole("button", { name: "Hear the line" }).click();
  await expect.poll(() => isPaused(page)).toBe(false);
  await expect.poll(() => isPaused(page), { timeout: 10_000 }).toBe(true);
  expect(await audioTime(page)).toBeGreaterThan(2.9);
  expect(await audioTime(page)).toBeLessThan(3);
  await expect(card(page, "anrufen")).toBeVisible();
  await expect(lyrics(page).locator('li[aria-current="true"]')).toContainText("Ich");
});

test("the keyboard opens a word, and Escape brings focus back to it", async ({ page }) => {
  await word(page, "Brunnen").focus();
  await page.keyboard.press("Enter");
  await expect(card(page, /der Brunnen/)).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(page.getByRole("button", { name: "Close the word card" })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(card(page, /der Brunnen/)).toHaveCount(0);
  await expect(word(page, "Brunnen")).toBeFocused();
});

test("a guest gets five words a day; the sixth card asks to sign up", async ({ page }) => {
  for (const text of ["Am", "Brunnen", "vor", "dem", "Tore", "Brunnen"]) {
    await word(page, text).focus();
    await page.keyboard.press("Enter");
    await expect(page.getByRole("dialog").getByRole("button", { name: "Hear the line" })).toBeVisible();
    await page.keyboard.press("Escape");
    await expect(page.getByRole("dialog")).toHaveCount(0);
  }
  await lookUp(page, "Linde");
  const limit = card(page, "Linde");
  await expect(limit).toContainText("You've used today's 5 free words.");
  await expect(limit).not.toContainText("lime tree");
  await expect(limit.getByRole("button", { name: "I already have an account" })).toBeVisible();
  await limit.getByRole("button", { name: "Sign up" }).click();
  await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
});

test("PC: the card takes the cover's place, and a press elsewhere closes it", async ({ page }) => {
  test.skip(isPhone(), "the wide layout");
  for (const [width, height] of [[1440, 900], [1024, 700]]) {
    await page.setViewportSize({ width, height });
    await page.waitForTimeout(600);
    const before = (await word(page, "Tore").boundingBox())!;
    await word(page, "Tore").click();
    const open = card(page, /das Tor/);
    await expect(open).toBeVisible();
    await page.waitForTimeout(400);
    const [box, cover] = [(await open.boundingBox())!, (await page.getByRole("img", { name: /^Cover of/ }).boundingBox())!];
    for (const side of ["x", "y", "width", "height"] as const) expect(box[side]).toBeCloseTo(cover[side], 0);
    expect((await word(page, "Tore").boundingBox())!.y).toBeCloseTo(before.y, 0); // no lyrics move
    await expect(open.getByRole("button", { name: "Save word" })).toBeInViewport({ ratio: 1 });
    await page.keyboard.press("Escape");
    await expect(page.getByRole("dialog")).toHaveCount(0);
  }
  // another word's card replaces this one
  await word(page, "Brunnen").click();
  await word(page, "Am").click();
  await expect(page.getByRole("dialog")).toHaveCount(1);
  await expect(card(page, "Am")).toBeVisible();
  await page.getByRole("heading", { level: 1 }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
});
test("phone: a tap plays from the line, and a moving finger scrolls instead of opening a card", async ({ page }) => {
  test.skip(!isPhone(), "touch");
  await hold(page, word(page, "Tore"), 700, -40);
  await expect(page.getByRole("dialog")).toHaveCount(0);

  await word(page, "dich").tap();
  await expect.poll(() => audioTime(page)).toBeGreaterThanOrEqual(1.5);
  expect(await isPaused(page)).toBe(false);
  await expect(page.getByRole("dialog")).toHaveCount(0);
});

test("phone: the card stays after the finger lifts, and a tap beside it closes it", async ({ page }) => {
  test.skip(!isPhone(), "the phone layout");
  await lookUp(page, "Brunnen");
  await page.waitForTimeout(700); // longer than the closing animation
  await expect(card(page, /der Brunnen/)).toBeVisible();
  await page.touchscreen.tap(160, 24);
  await expect(page.getByRole("dialog")).toHaveCount(0);
  expect(await isPaused(page)).toBe(true);
});


test("phone: the card opens under its line, and both can be seen", async ({ page }) => {
  test.skip(!isPhone(), "the phone layout");
  await page.setViewportSize({ width: 390, height: 640 });
  await word(page, "Linde").evaluate((e) => window.scrollBy(0, e.getBoundingClientRect().bottom - 480));
  await word(page, "Linde").focus();
  await page.keyboard.press("Enter");
  const open = card(page, /die Linde/);
  await expect(open).toBeVisible();
  await page.waitForTimeout(700); // opened and scrolled
  const [sung, box] = [(await word(page, "Linde").boundingBox())!, (await open.boundingBox())!];
  const player = (await page.getByRole("region", { name: "Player" }).boundingBox())!;
  expect(box.y).toBeGreaterThan(sung.y + sung.height);
  expect(box.y + box.height).toBeLessThanOrEqual(player.y);
  expect(sung.y).toBeGreaterThan(64);
});

test("phone: scrolling leaves the card open", async ({ page }) => {
  test.skip(!isPhone(), "touch");
  await lookUp(page, "Brunnen");
  await expect(card(page, /der Brunnen/)).toBeVisible();
  const cdp = await page.context().newCDPSession(page);
  await cdp.send("Input.dispatchTouchEvent", { type: "touchStart", touchPoints: [{ x: 200, y: 600 }] });
  for (const y of [570, 540, 510]) await cdp.send("Input.dispatchTouchEvent", { type: "touchMove", touchPoints: [{ x: 200, y }] });
  await cdp.send("Input.dispatchTouchEvent", { type: "touchEnd", touchPoints: [] });
  await page.waitForTimeout(500);
  await expect(card(page, /der Brunnen/)).toBeVisible();
});

test("a guest who wants to save a word is asked to sign up", async ({ page }) => {
  await lookUp(page, "Brunnen");
  await card(page, /der Brunnen/).getByRole("button", { name: "Save word" }).click();
  await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
});

test("a guest who logs in while saving a word finds its card again, with the word saved", async ({ page }) => {
  let signedIn = false;
  const saves: string[] = [];
  await page.route(/\/api\/(auth|me|favourites)\//, (route) => {
    const { pathname } = new URL(route.request().url());
    if (pathname === "/api/auth/options") return route.fulfill({ json: { google: false } });
    if (pathname === "/api/me/learner") return route.fulfill({ json: { displayName: "Ana", level: "A2", hintsSeen: [] } });
    if (pathname === "/api/favourites/ids") return route.fulfill({ json: [] });
    if (pathname === "/api/auth/login") signedIn = true;
    return signedIn ? route.fulfill({ json: { email: "a@example.com", emailVerified: true, role: "LEARNER" } }) : route.fulfill({ status: 401, json: {} });
  });
  await page.route("**/api/vocab", (route) => {
    saves.push(route.request().method());
    return route.fulfill({ status: 201, json: { outcome: "SAVED", word: { id: "saved-1" } } });
  });
  await lookUp(page, "Brunnen");
  await card(page, /der Brunnen/).getByRole("button", { name: "Save word" }).click();
  await page.getByRole("dialog", { name: "Sign up" }).getByRole("button", { name: "Log in" }).click();
  const login = page.getByRole("dialog", { name: "Log in" });
  await login.getByLabel("Email").fill("a@example.com");
  await login.getByLabel("Password", { exact: true }).fill("sommer-lied-24");
  await login.getByRole("button", { name: "Log in", exact: true }).click();
  await expect(card(page, /der Brunnen/).getByRole("button", { name: "Saved" })).toBeVisible();
  expect(saves).toEqual(["POST"]);
});

test("a learner saves a word, and can take it out again", async ({ page }) => {
  const sent: string[] = [];
  await page.route("**/api/auth/refresh", (route) => route.fulfill({ json: { email: "a@b.de", emailVerified: true, role: "LEARNER" } }));
  await page.route("**/api/me/learner", (route) => route.fulfill({ json: { displayName: "Ana", level: "A2", hintsSeen: [] } }));
  await page.route("**/api/favourites/ids", (route) => route.fulfill({ json: [] }));
  await page.route("**/api/vocab**", (route) => {
    sent.push(`${route.request().method()} ${new URL(route.request().url()).pathname} ${route.request().postData()}`);
    return route.request().method() === "POST" ? route.fulfill({ status: 201, json: { outcome: "SAVED", word: { id: "saved-1" } } }) : route.fulfill({ status: 204 });
  });
  await page.route("**/api/vocab/**", (route) => {
    sent.push(`${route.request().method()} ${new URL(route.request().url()).pathname}`);
    return route.fulfill({ status: 204 });
  });
  await page.evaluate((key) => localStorage.setItem(key, "true"), "lyricsync.signed-in");
  await page.reload();
  await expect(word(page, "Brunnen")).toBeVisible();
  await expect(page.getByRole("button", { name: /^Favourite/ })).toBeEnabled(); // we know who is here
  await lookUp(page, "Brunnen");
  const open = card(page, /der Brunnen/);
  await open.getByRole("button", { name: "Save word" }).click();
  await expect(open.getByRole("button", { name: "Saved" })).toHaveAttribute("aria-pressed", "true");
  expect(JSON.parse(sent[0].split(" ").slice(2).join(" ")).tokenId).toMatch(/\/Brunnen$/);
  await open.getByRole("button", { name: "Saved" }).click();
  await expect(open.getByRole("button", { name: "Save word" })).toBeVisible();
  expect(sent[1]).toBe("DELETE /api/vocab/saved-1");
});
test("the hint shows once, in the words of the device, and never again", async ({ page }) => {
  const mine = isPhone() ? hint(page) : page.getByText("Click a word to see what it means.");
  const other = isPhone() ? page.getByText("Click a word to see what it means.") : hint(page);
  await expect(mine).toBeVisible();
  await expect(other).toHaveCount(0);
  await page.waitForTimeout(3_000);
  await expect(mine).toBeVisible();
  await expect(mine).toHaveCount(0, { timeout: 6_000 });
  await page.reload();
  await expect(word(page, "Brunnen")).toBeVisible();
  await page.waitForTimeout(500);
  await expect(mine).toHaveCount(0);
});

test("the hint goes away when it's dismissed or when a word is looked up", async ({ page }) => {
  const mine = page.getByRole("status").getByRole("button");
  await mine.click();
  await expect(mine).toHaveCount(0);

  await page.evaluate(() => localStorage.clear());
  await page.reload();
  await expect(mine).toBeVisible();
  await lookUp(page, "Brunnen");
  await expect(card(page, /der Brunnen/)).toBeVisible();
  await expect(mine).toHaveCount(0);
});
