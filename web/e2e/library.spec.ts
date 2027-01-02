import { expect, test, type Page } from "@playwright/test";
import { startSongs } from "./fixtures";

const summary = (slug: string, title: string, level: string) => ({ id: slug, slug, title, artist: "Someone Famous", level, durationMs: 180_000 });
const songs = [
  summary("am-brunnen", "Am Brunnen vor dem Tore", "A2"),
  summary("die-gedanken", "Die Gedanken sind frei", "B1"),
  summary("kuckuck", "Kuckuck, Kuckuck, ruft's aus dem Wald", "A1"),
];

async function mockList(page: Page) {
  await page.route(/\/api\/songs\?/, (route) => {
    const params = new URL(route.request().url()).searchParams;
    const level = params.get("level");
    const found = level ? songs.filter((s) => s.level === level) : songs;
    const items = params.get("sort") === "shortest" ? [...found].reverse() : found;
    return route.fulfill({ json: { items, page: 0, size: 20, totalItems: items.length, totalPages: 1, orders: ["latest", "shortest"] } });
  });
  await page.route(/\/api\/categories$/, (route) => route.fulfill({ json: categories }));
}
const categories: object[] = [
  { slug: "before-sleep", name: "Before sleep", songs: 3 },
  { slug: "on-the-way", name: "On the way", songs: 4 },
];
const titles = (page: Page) => page.getByRole("tabpanel").getByRole("listitem").locator("p");

test("the categories lie above the songs and open their own list", async ({ page }) => {
  await mockList(page);
  await page.goto("/library");
  const row = page.getByRole("navigation", { name: "Categories" });
  await expect(row.getByRole("link")).toHaveText(["Before sleep", "On the way"]);
  await expect(row.getByRole("link", { name: "On the way" })).toHaveAttribute("href", "/library?category=on-the-way");
});

test("without a category that has enough songs there is no row", async ({ page }) => {
  await mockList(page);
  await page.route(/\/api\/categories$/, (route) => route.fulfill({ json: [] }));
  await page.goto("/library");
  await expect(titles(page)).toHaveCount(3);
  await expect(page.getByRole("navigation", { name: "Categories" })).toHaveCount(0);
});

test("the songs can be sorted, and Back from a song returns to that order", async ({ page }) => {
  await mockList(page);
  await page.goto("/library");
  await expect(titles(page).first()).toHaveText("Am Brunnen vor dem Tore");
  await page.getByRole("button", { name: "Sort by: Latest" }).click();
  const menu = page.getByRole("menu", { name: "Sort by" });
  // only what the backend offers
  await expect(menu.getByRole("menuitemradio")).toHaveText(["Latest", "Shortest first"]);
  await expect(menu.getByRole("menuitemradio", { name: "Latest" })).toBeFocused();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  await expect(menu).toBeHidden();
  await expect(page.getByRole("button", { name: "Sort by: Shortest first" })).toBeFocused();
  await expect(titles(page).first()).toHaveText(/^Kuckuck/);
  await expect(page).toHaveURL(/\/library\?sort=shortest$/);

  await page.getByRole("tabpanel").getByRole("link").first().click();
  await expect(page).toHaveURL(/\/songs\/kuckuck$/);
  await page.goBack();
  await expect(page.getByRole("button", { name: "Sort by: Shortest first" })).toBeVisible();
  await expect(titles(page).first()).toHaveText(/^Kuckuck/);
});

test("Escape and a press elsewhere close the order menu", async ({ page }) => {
  await mockList(page);
  await page.goto("/library");
  const opener = page.getByRole("button", { name: "Sort by: Latest" });
  const menu = page.getByRole("menu", { name: "Sort by" });
  await opener.click();
  await page.keyboard.press("Escape");
  await expect(menu).toBeHidden();
  await expect(opener).toBeFocused();
  await opener.click();
  await expect(menu).toBeVisible();
  await page.mouse.click(5, 300);
  await expect(menu).toBeHidden();
});

test("a guest finds the songs they didn't complete, and goes on where they stopped", async ({ page }) => {
  await mockList(page);
  await startSongs(page, [{ song: songs[1], seconds: 42 }, { song: songs[0], seconds: 90 }]);
  await page.goto("/library");
  await expect(titles(page)).toHaveCount(3);
  const filter = page.getByRole("button", { name: "Not completed" });
  await filter.click();
  await expect(filter).toHaveAttribute("aria-pressed", "true");
  await expect(titles(page)).toHaveText(["Die Gedanken sind frei", "Am Brunnen vor dem Tore"]); // the last played first
  await expect(page.getByRole("tabpanel").getByRole("link").first()).toHaveAttribute("href", "/songs/die-gedanken#at=42");
  await expect(page.getByRole("button", { name: /^Sort by/ })).toHaveCount(0);

  await page.getByRole("tab", { name: "A2" }).click();
  await expect(titles(page)).toHaveText(["Am Brunnen vor dem Tore"]);
  await page.getByRole("tab", { name: "A1" }).click();
  await expect(page.getByRole("tabpanel")).toContainText("No A1 songs to go on with.");
  await page.reload();
  await expect(page.getByRole("button", { name: "Not completed" })).toHaveAttribute("aria-pressed", "true");
});

test("who has started nothing sees all songs and no such filter", async ({ page }) => {
  await mockList(page);
  await page.goto("/library?show=not-completed");
  await expect(titles(page)).toHaveCount(3);
  await expect(page.getByRole("button", { name: "Not completed" })).toHaveCount(0);
});

test("the filters stand in one row and every control is large enough", async ({ page }, testInfo) => {
  await mockList(page);
  await startSongs(page, [{ song: songs[1], seconds: 42 }]);
  await page.goto("/library");
  await expect(titles(page)).toHaveCount(3);
  const controls = [page.getByRole("tab", { name: "All levels" }), page.getByRole("button", { name: "Not completed" }), page.getByRole("button", { name: "Sort by: Latest" })];
  const boxes = await Promise.all(controls.map(async (control) => (await control.boundingBox())!));
  expect(new Set(boxes.map(({ y }) => Math.round(y))).size).toBe(1);
  for (const { height } of boxes) expect(Math.round(height)).toBeGreaterThanOrEqual(testInfo.project.name === "phone" ? 44 : 36);
  expect(await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)).toBeLessThanOrEqual(0);
});

test("the library shows song cards that open the song", async ({ page }) => {
  await mockList(page);
  await page.goto("/library");
  const grid = page.getByRole("tabpanel");
  const card = grid.getByRole("link", { name: /Am Brunnen vor dem Tore/ });
  await expect(card).toBeVisible();
  await expect(grid.getByRole("link")).toHaveCount(3);
  // cards show the level but never the artist (DESIGN.md → Song card)
  await expect(card).toContainText("A2");
  await expect(grid).not.toContainText("Someone Famous");
  await expect(card).toHaveAttribute("href", "/songs/am-brunnen");
});

test("level tabs filter the songs and work with arrow keys", async ({ page }) => {
  await mockList(page);
  await page.goto("/library");
  const tabs = page.getByRole("tablist", { name: "Level" });
  await expect(tabs.getByRole("tab", { name: "All levels" })).toHaveAttribute("aria-selected", "true");
  // the songs arrive only once the page is hydrated: a click before that would go nowhere
  const grid = page.getByRole("tabpanel");
  await expect(grid.getByRole("link")).toHaveCount(3);

  await tabs.getByRole("tab", { name: "B1" }).click();
  await expect(grid.getByRole("link")).toHaveCount(1);
  await expect(grid).toContainText("Die Gedanken sind frei");

  await page.keyboard.press("ArrowRight");
  await expect(tabs.getByRole("tab", { name: "B2" })).toBeFocused();
  await expect(tabs.getByRole("tab", { name: "B2" })).toHaveAttribute("aria-selected", "true");
  await expect(grid).toContainText("No B2 songs yet.");
  await grid.getByRole("button", { name: "Show all levels" }).click();
  await expect(grid.getByRole("link")).toHaveCount(3);
});

test("/songs leads to the library", async ({ page }) => {
  await mockList(page);
  await page.goto("/songs");
  await expect(page).toHaveURL(/\/library$/);
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeVisible();
});

// Cloudflare's free plan counts every page request (docs/TRAFFIC.md). Only a built app loads links in advance.
test("the library doesn't load the pages of its songs in advance", async ({ page }) => {
  const songPages: string[] = [];
  page.on("request", (request) => {
    const { pathname } = new URL(request.url());
    if (pathname.startsWith("/songs/")) songPages.push(pathname);
  });
  await mockList(page);
  await page.goto("/library");
  await expect(page.getByRole("tabpanel").getByRole("link")).toHaveCount(3);
  await page.waitForLoadState("networkidle");
  expect(songPages).toEqual([]);
});

test("a long title doesn't make its card longer than the others, and the heart keeps its distance", async ({ page }) => {
  const titles = ["Sowieso", "Ich verstehe deine schöne alte Sprache noch immer nicht", "Kuckuck", "Der Lindenbaum"];
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({
    json: { items: titles.map((title, i) => summary(`song-${i}`, title, "A2")), page: 0, size: 20, totalItems: 4, totalPages: 1 },
  }));
  await page.goto("/library");
  const cards = page.getByRole("tabpanel").getByRole("link");
  await expect(cards).toHaveCount(4);
  await page.waitForTimeout(700); // they fade in one after the other
  const boxes = await cards.evaluateAll((all) => all.map((card) => {
    const { top, bottom } = card.getBoundingClientRect();
    return { top: Math.round(top), bottom: Math.round(bottom) };
  }));
  const row = boxes.filter(({ top }) => top === boxes[1].top);
  expect(row.length).toBeGreaterThan(1);
  expect(new Set(row.map(({ bottom }) => bottom)).size).toBe(1);

  // the round heart lies inside the cover, with the same gap to the top and to the right
  const circle = (await page.getByRole("button", { name: "Favourite: Sowieso" }).locator("span").boundingBox())!;
  const cover = (await cards.first().locator("svg").first().boundingBox())!;
  expect(circle.width).toBe(32);
  expect(circle.y - cover.y).toBeCloseTo(8, 0);
  expect(cover.x + cover.width - circle.x - circle.width).toBeCloseTo(8, 0);
});
