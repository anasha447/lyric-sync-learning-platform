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
  const play = await page.getByRole("button", { name: /^(Play|Pause)$/ }).first().boundingBox();
  // everything down to the play button is there without scrolling
  if (testInfo.project.name === "desktop") expect(play!.y + play!.height).toBeLessThan(900);

  await page.getByRole("link", { name: "Start listening" }).first().click();
  await expect(page).toHaveURL(/\/home$/);
  // the app's own navigation is here now
  const way = testInfo.project.name === "phone" ? page.getByRole("button", { name: "Menu", exact: true }) : page.getByRole("complementary");
  await expect(way).toBeVisible();
});

test("four songs of the library, from different categories first", async ({ page }) => {
  await mockSongs(page);
  await page.goto("/");
  const cards = page.getByRole("region", { name: "Pick a song to listen to" }).getByRole("listitem");
  await expect(cards).toHaveCount(5); // and the way to all of them
  await expect(cards.last().getByRole("link", { name: "See more" })).toHaveAttribute("href", "/library");
  for (const category of ["Late night", "Acoustic", "Morning"]) await expect(cards.filter({ hasText: category }).first()).toBeVisible();
  await cards.filter({ hasText: "Acoustic" }).getByRole("link").click();
  await expect(page).toHaveURL(/\/songs\/die-gedanken$/);
});

test("the example runs in a loop: the active line keeps its place, the wave stands still", async ({ page }) => {
  await mockSongs(page);
  await page.goto("/");
  const active = page.locator("[data-active]");
  const amber = page.locator("[data-played]");
  const clip = () => amber.evaluate((element) => (element as HTMLElement).style.clipPath);
  await expect(active).toContainText("Der Abend ist still");
  const place = (await active.boundingBox())!.y;
  const line = await amber.locator("path").first().getAttribute("d");

  await expect(active).toContainText("and the city grows quiet");
  await expect.poll(async () => Math.round((await active.boundingBox())!.y)).toBe(Math.round(place));
  expect(await amber.locator("path").first().getAttribute("d")).toBe(line);

  await page.getByRole("button", { name: "Pause", exact: true }).click();
  await expect(page.getByRole("button", { name: "Play", exact: true })).toBeVisible();
  const still = await clip();
  await page.waitForTimeout(300);
  expect(await clip()).toBe(still);
});

test("with less motion nothing moves until somebody starts it", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await mockSongs(page);
  await page.goto("/");
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect(page.getByRole("button", { name: "Pause", exact: true })).toBeVisible();
});

test("a visitor signs up from the top; the buttons of the examples do nothing", async ({ page }) => {
  await mockSongs(page);
  await page.goto("/");
  for (const name of ["Save word", "Play this line", "Hard", "Easy"]) await page.getByRole("button", { name, exact: true }).click();
  await expect(page).toHaveURL("/");
  await page.getByRole("link", { name: "Sign up" }).click();
  await expect(page.getByRole("dialog")).toBeVisible();
});

test("without the library the page still works", async ({ page }) => {
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({ status: 400, json: {} }));
  await page.goto("/");
  await expect(page.getByText("We couldn't load the songs.")).toBeVisible();
  await expect(page.getByRole("link", { name: "Start listening" }).first()).toBeVisible();
});
