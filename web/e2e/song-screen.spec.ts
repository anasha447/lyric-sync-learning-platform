import { expect, test } from "@playwright/test";
import { audioTime, mockApi, wordsSong } from "./fixtures";

// DESIGN.md → Layout → Song page (FE-5.10)

const long = "Ich träumt in seinem Schatten so manchen süßen Traum";
const song = {
  ...wordsSong,
  slug: "long-song",
  lines: Array.from({ length: 12 }, (_, index) => ({
    index, text: index % 2 ? long : "Am Brunnen vor dem Tore", startMs: index * 500, endMs: (index + 1) * 500,
    instrumental: false, translation: "A line in English", tokens: [],
  })),
};

test.beforeEach(async ({ page }) => {
  await mockApi(page);
  await page.route("**/api/songs/long-song", (route) => route.fulfill({ json: song }));
  await page.goto("/songs/long-song");
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
});

test("phone: at least three lines are readable at the start", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "the phone layout");
  await page.waitForTimeout(600);
  const player = (await page.getByRole("region", { name: "Player" }).boundingBox())!;
  const lines = await page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").all();
  const boxes = await Promise.all(lines.map(async (line) => (await line.boundingBox())!));
  expect(boxes.filter((box) => box.y + box.height <= player.y).length).toBeGreaterThanOrEqual(3);
});

test("no line changes its height while the song plays", async ({ page }) => {
  const lines = page.getByRole("list", { name: "Lyrics" }).getByRole("listitem");
  const heights = () => lines.evaluateAll((all) => all.map((line) => Math.round(line.getBoundingClientRect().height)));
  await page.evaluate(() => document.fonts.ready);
  const before = await heights();
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.1);
  for (let i = 0; i < 12; i++) {
    expect(await heights()).toEqual(before);
    await page.waitForTimeout(150);
  }
});

test("phone: Back leads to the library, and the title is there once", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "PCs have the sidebar");
  await page.evaluate(() => window.scrollTo(0, 500));
  await page.getByRole("link", { name: "Back to the library" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeVisible();
});

test("PC: the header becomes a thin bar when the song starts, and the active line rests at its place", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "desktop", "phones have a small header from the start");
  const cover = page.getByRole("img", { name: /^Cover of/ });
  expect((await cover.boundingBox())!.width).toBe(280);
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await page.getByRole("heading", { level: 1 }).click(); // Space belongs to the page again
  await expect.poll(async () => (await cover.boundingBox())!.width).toBe(40);
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(3);
  await page.keyboard.press("Space");
  await expect(page.getByRole("button", { name: "Play", exact: true })).toBeVisible();
  await expect(page.getByRole("heading", { level: 1 })).toBeInViewport();
  expect((await page.getByRole("heading", { level: 1 }).boundingBox())!.y).toBeLessThan(64);
  await page.waitForTimeout(700); // the scrolling has settled
  const active = (await page.locator('li[aria-current="true"]').boundingBox())!;
  expect(Math.abs(active.y + active.height / 2 - 360)).toBeLessThan(10);
});

test("with reduced motion, the page doesn't stay 8 px too low", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.reload();
  await expect(page.getByRole("list", { name: "Lyrics" })).toBeVisible();
  // plus the scroll: this song's first line starts at 0 s, so the page may already have moved to it
  const top = () => page.locator("article").evaluate((article) => article.getBoundingClientRect().top + window.scrollY);
  await expect.poll(top).toBeCloseTo(32, 0);
});
