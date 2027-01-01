import { expect, test, type Page } from "@playwright/test";

const song = (slug: string, title: string, ...categories: string[]) => ({
  id: slug, slug, title, artist: "Someone", level: "A2", durationMs: 185_000, categories: categories.map((name) => ({ slug: name.toLowerCase().replace(" ", "-"), name })),
});
const songs = [
  song("am-brunnen", "Am Brunnen", "Late night"),
  song("guter-mond", "Guter Mond", "Late night"),
  song("die-gedanken", "Die Gedanken sind frei", "Acoustic"),
  song("sowieso", "Sowieso"),
  song("der-mai", "Der Mai", "Morning"),
];

const mockSongs = (page: Page, items: unknown[] = songs) =>
  page.route(/\/api\/songs\?/, (route) => route.fulfill({ json: { items, page: 0, size: 20, totalItems: items.length, totalPages: 1 } }));

test("a first visitor sees what Deutify is, without the app around it", async ({ page }, testInfo) => {
  await mockSongs(page);
  await page.goto("/");
  await expect(page.getByRole("heading", { level: 1, name: "Learn German with songs." })).toBeVisible();
  await expect(page.getByRole("link", { name: "Library" })).toHaveCount(0);
  const play = await page.getByRole("button", { name: "Play", exact: true }).boundingBox();
  // everything down to the play button is there without scrolling
  if (testInfo.project.name === "desktop") expect(play!.y + play!.height).toBeLessThan(900);

  await page.getByRole("link", { name: "Start listening" }).first().click();
  await expect(page).toHaveURL(/\/home$/);
  await expect(page.getByRole("navigation", { name: "Main" }).filter({ visible: true }).getByRole("link", { name: "Home" })).toHaveAttribute("aria-current", "page");
});

test("four songs of the library, from different categories first", async ({ page }) => {
  await mockSongs(page);
  await page.goto("/");
  const cards = page.getByRole("region", { name: "Pick a song to listen to" }).getByRole("listitem");
  await expect(cards).toHaveCount(4);
  for (const category of ["Late night", "Acoustic", "Morning"]) await expect(cards.filter({ hasText: category }).first()).toBeVisible();
  await cards.filter({ hasText: "Acoustic" }).getByRole("link").click();
  await expect(page).toHaveURL(/\/songs\/die-gedanken$/);
});

test("the example plays and stops", async ({ page }) => {
  await mockSongs(page);
  await page.goto("/");
  await expect(page.getByText("and the city grows quiet")).toBeVisible();
  const wave = page.locator("svg path.stroke-sound");
  await expect(wave).toHaveAttribute("d", /^M/); // drawn by the browser: the page is ready for a click
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect(page.getByText("I hear your song")).toBeVisible();
  await page.getByRole("button", { name: "Pause", exact: true }).click();
  const still = await wave.getAttribute("d");
  await page.waitForTimeout(300);
  expect(await wave.getAttribute("d")).toBe(still);
});

test("without the library the page still works", async ({ page }) => {
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({ status: 400, json: {} }));
  await page.goto("/");
  await expect(page.getByText("We couldn't load the songs.")).toBeVisible();
  await expect(page.getByRole("link", { name: "Start listening" }).first()).toBeVisible();
});
