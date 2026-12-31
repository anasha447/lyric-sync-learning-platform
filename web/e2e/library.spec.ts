import { expect, test, type Page } from "@playwright/test";

const summary = (slug: string, title: string, level: string) => ({ id: slug, slug, title, artist: "Someone Famous", level, durationMs: 180_000 });
const songs = [
  summary("am-brunnen", "Am Brunnen vor dem Tore", "A2"),
  summary("die-gedanken", "Die Gedanken sind frei", "B1"),
  summary("kuckuck", "Kuckuck, Kuckuck, ruft's aus dem Wald", "A1"),
];

async function mockList(page: Page) {
  await page.route(/\/api\/songs\?/, (route) => {
    const level = new URL(route.request().url()).searchParams.get("level");
    const items = level ? songs.filter((s) => s.level === level) : songs;
    return route.fulfill({ json: { items, page: 0, size: 20, totalItems: items.length, totalPages: 1 } });
  });
}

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
