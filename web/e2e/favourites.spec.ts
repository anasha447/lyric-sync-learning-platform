import { expect, test, type Page } from "@playwright/test";
import { goTo, mockApi, testSong } from "./fixtures";

// DESIGN.md → Components → Favourite button (FE-5.13)

const song = (slug: string, title: string) => ({ id: slug, slug, title, artist: "x", level: "A1", durationMs: 60_000, coverUrl: null });
const tree = song("lindenbaum", "Der Lindenbaum");
const thoughts = song("gedanken", "Die Gedanken sind frei");

/** The library, the login and the favourites, as far as the pages see them. */
async function mockServices(page: Page, { signedIn = false, favourites = [] as object[] } = {}) {
  const state = { signedIn, favourites: favourites as { id: string }[], refuse: false, requests: [] as string[] };
  const account = { email: "anas@example.com", emailVerified: true, role: "LEARNER" };
  if (signedIn) await page.addInitScript(() => localStorage.setItem("lyricsync.signed-in", "true"));
  await mockApi(page);
  const items = [tree, thoughts];
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({ json: { items, page: 0, size: 20, totalItems: 2, totalPages: 1 } }));
  await page.route(/\/api\/(auth|me)\//, (route) => {
    const { pathname } = new URL(route.request().url());
    if (pathname === "/api/auth/options") return route.fulfill({ json: { google: false } });
    if (pathname.startsWith("/api/me/")) return route.fulfill({ json: { displayName: "Anas", level: null, hintsSeen: [] } });
    if (pathname === "/api/auth/login") state.signedIn = true;
    return state.signedIn ? route.fulfill({ json: account }) : route.fulfill({ status: 401, json: {} });
  });
  await page.route("**/api/favourites**", (route) => {
    const request = route.request();
    const { pathname, searchParams } = new URL(request.url());
    if (pathname.endsWith("/ids")) return route.fulfill({ json: state.favourites.map(({ id }) => id) });
    if (request.method() === "GET") {
      const number = Number(searchParams.get("page"));
      const items = state.favourites.slice(number * 20, number * 20 + 20);
      const totalItems = state.favourites.length;
      return route.fulfill({ json: { items, page: number, size: 20, totalItems, totalPages: Math.ceil(totalItems / 20) } });
    }
    const id = pathname.split("/").pop()!;
    state.requests.push(`${request.method()} ${id}`);
    if (state.refuse) return route.fulfill({ status: 503, json: {} });
    const others = state.favourites.filter((favourite) => favourite.id !== id);
    state.favourites = request.method() === "PUT" ? [[tree, thoughts, testSong].find((s) => s.id === id)!, ...others] : others;
    return route.fulfill({ status: 204 });
  });
  return state;
}

const heart = (page: Page, title: string) => page.getByRole("button", { name: `Favourite: ${title}` }).filter({ visible: true });

test("a learner keeps a song, finds it in Favourites and takes it out", async ({ page }, testInfo) => {
  const server = await mockServices(page, { signedIn: true, favourites: [thoughts] });
  await page.goto("/library");
  await expect(heart(page, thoughts.title)).toHaveAttribute("aria-pressed", "true");
  await expect(heart(page, tree.title)).toHaveAttribute("aria-pressed", "false");
  const box = (await heart(page, tree.title).boundingBox())!;
  expect(Math.round(Math.min(box.width, box.height))).toBeGreaterThanOrEqual(testInfo.project.name === "phone" ? 44 : 36);

  await heart(page, tree.title).click();
  await expect(heart(page, tree.title)).toHaveAttribute("aria-pressed", "true");
  await expect(page).toHaveURL(/\/library$/); // the card's link didn't open
  await expect.poll(() => server.requests).toEqual([`PUT ${tree.id}`]);

  await goTo(page, "Favourites");
  await expect(page.getByRole("heading", { level: 1, name: "Favourites" })).toBeVisible();
  const cards = page.getByRole("main").getByRole("listitem");
  await expect(cards).toHaveCount(2);
  await expect(cards.first()).toContainText(tree.title);
  await expect(page.getByText("2 songs")).toBeVisible();
  if (testInfo.project.name === "desktop") {
    const nav = page.getByRole("navigation", { name: "Main" }).filter({ visible: true });
    await expect(nav.getByRole("link", { name: "Favourites" })).toHaveAttribute("aria-current", "page");
  }

  await heart(page, tree.title).click();
  await expect(cards).toHaveCount(1);
  await heart(page, thoughts.title).click();
  await expect(page.getByText("Press the heart on a song to keep it here.")).toBeVisible();
  await expect(page.getByRole("link", { name: "Browse songs" })).toBeVisible();
});

test("the heart takes a song out, and Undo puts it back in its place", async ({ page }) => {
  const server = await mockServices(page, { signedIn: true, favourites: [tree, thoughts] });
  await page.goto("/favourites");
  const rows = page.getByRole("list", { name: "Favourite songs" }).getByRole("listitem");
  await expect(rows).toHaveCount(2);
  await heart(page, tree.title).click();
  await expect(rows).toHaveCount(1);
  await expect(page.getByText("1 song", { exact: true })).toBeVisible();
  await page.getByRole("button", { name: "Undo" }).click();
  await expect(rows).toHaveCount(2);
  await expect(rows.first()).toContainText(tree.title);

  await heart(page, thoughts.title).click();
  await expect(rows).toHaveCount(1);
  expect(server.requests).toEqual([]); // it can still be undone
  await expect.poll(() => server.requests, { timeout: 9_000 }).toEqual([`DELETE ${thoughts.id}`]);
  await expect(rows).toHaveCount(1);

  // it can come back later
  await goTo(page, "Library");
  await heart(page, thoughts.title).click();
  await goTo(page, "Favourites");
  await expect(rows).toHaveCount(2);
});

test("a favourite plays from its row, and goes on where the learner stopped", async ({ page }) => {
  await mockServices(page, { signedIn: true, favourites: [testSong, tree] });
  await page.route("**/api/continue-listening", (route) =>
    route.fulfill({ json: [{ song: { ...testSong, lines: undefined }, positionMs: 3_000, playedAt: "2027-01-01T10:00:00Z" }] }),
  );
  await page.goto("/favourites");
  const row = page.getByRole("list", { name: "Favourite songs" }).getByRole("listitem").first();
  await expect(row.getByText("0:03 left")).toBeVisible();
  await expect(row.getByRole("link")).toHaveAttribute("href", "/songs/test-song#at=3");
  await row.getByRole("button", { name: `Play ${testSong.title}` }).click();
  await expect(row.getByRole("button", { name: `Pause ${testSong.title}` })).toBeVisible();
  await expect.poll(() => page.evaluate(() => document.querySelector("audio")!.currentTime)).toBeGreaterThan(2.9);
  await expect(page).toHaveURL(/\/favourites$/);
  expect(await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0);
});

test("a guest logs in from the heart, and the song is added", async ({ page }) => {
  const server = await mockServices(page);
  await page.goto("/songs/test-song");
  await heart(page, testSong.title).click();
  const popup = page.getByRole("dialog");
  await popup.getByRole("button", { name: "Log in" }).click();
  await popup.getByLabel("Email").fill("anas@example.com");
  await popup.getByLabel("Password", { exact: true }).fill("sommer-lied-42");
  await popup.getByRole("button", { name: "Log in", exact: true }).click();

  await expect(popup).toBeHidden();
  await expect(page.getByText("Added to your favourites")).toBeVisible();
  await expect(heart(page, testSong.title)).toHaveAttribute("aria-pressed", "true");
  expect(server.requests).toEqual([`PUT ${testSong.id}`]);
});

test("a guest who closes the popup keeps nothing", async ({ page }) => {
  const server = await mockServices(page);
  await page.goto("/library");
  await heart(page, tree.title).click();
  await page.getByRole("dialog").getByRole("button", { name: "Close" }).click();
  await expect(page.getByRole("dialog")).toBeHidden();
  await expect.poll(() => page.evaluate(() => sessionStorage.getItem("lyricsync.favourite-after-login"))).toBeNull();
  expect(server.requests).toEqual([]);

  await page.goto("/favourites");
  await page.getByRole("main").getByRole("button", { name: "Sign up" }).click();
  await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
});

test("the heart goes back when it can't be saved", async ({ page }) => {
  const server = await mockServices(page, { signedIn: true });
  server.refuse = true;
  await page.goto("/library");
  await heart(page, tree.title).click();
  await expect(page.getByText("We couldn't save that. Try again.")).toBeVisible();
  await expect(heart(page, tree.title)).toHaveAttribute("aria-pressed", "false");
});

test("more than 20 favourites come in pages, and the oldest still has its heart", async ({ page }) => {
  const many = Array.from({ length: 20 }, (_, i) => song(`lied-${i}`, `Lied ${i}`));
  await mockServices(page, { signedIn: true, favourites: [...many, tree] });
  await page.goto("/library");
  await expect(heart(page, tree.title)).toHaveAttribute("aria-pressed", "true"); // it is on the second page

  await page.goto("/favourites");
  const cards = page.getByRole("main").getByRole("listitem");
  await expect(cards).toHaveCount(20);
  await page.getByRole("button", { name: "Show more songs" }).click();
  await expect(cards).toHaveCount(21);
  await expect(page.getByRole("button", { name: "Show more songs" })).toBeHidden();
});
