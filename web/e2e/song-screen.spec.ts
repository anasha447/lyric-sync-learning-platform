import { expect, test } from "@playwright/test";
import { audioTime, mockApi, wordsSong } from "./fixtures";

// DESIGN.md → Layout → Song page (FE-5.10)

const long = "Ich träumt in seinem Schatten so manchen süßen Traum";
const song = {
  ...wordsSong,
  slug: "long-song",
  lines: Array.from({ length: 12 }, (_, index) => ({
    index, text: index % 2 ? long : "Am Brunnen vor dem Tore", startMs: index * 500, endMs: (index + 1) * 500,
    instrumental: false, translation: index % 2 ? "In its shade I dreamed so many a sweet dream" : "By the well", tokens: [],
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

test("PC: the header becomes a thin bar when the song starts, and stays readable", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "desktop", "phones have a small header from the start");
  const cover = page.getByRole("img", { name: /^Cover of/ });
  expect((await cover.boundingBox())!.width).toBe(190);
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await page.getByRole("heading", { level: 1 }).click(); // Space belongs to the page again
  await expect.poll(async () => (await cover.boundingBox())!.width).toBe(40);
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(3);
  await page.keyboard.press("Space");
  await expect(page.getByRole("button", { name: "Play", exact: true })).toBeVisible();
  await expect(page.getByRole("heading", { level: 1 })).toBeInViewport();
  expect((await page.getByRole("heading", { level: 1 }).boundingBox())!.y).toBeLessThan(64);
});

test("with reduced motion, the page doesn't stay 8 px too low", async ({ page }) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.reload();
  await expect(page.getByRole("list", { name: "Lyrics" })).toBeVisible();
  const top = () => page.locator("article").evaluate((article) => article.getBoundingClientRect().top);
  await expect.poll(top).toBeCloseTo(32, 0);
});

test("lines are on one row on a PC; on a phone a long one takes two, never below 15 px", async ({ page }, testInfo) => {
  const rows = () => page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").evaluateAll((all) => all.map((line) => {
    // how many rows of its own size the text is high
    const rowsOf = (element: HTMLElement) => {
      const range = document.createRange();
      range.selectNodeContents(element);
      return Math.round(range.getBoundingClientRect().height / parseFloat(getComputedStyle(element).fontSize) / 1.3);
    };
    const words = line.querySelector<HTMLElement>("[data-words]")!;
    return { rows: rowsOf(words), size: parseFloat(getComputedStyle(words).fontSize), height: Math.round(line.getBoundingClientRect().height) };
  }));
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(500); // the sizes glide
  const all = await rows();
  expect(Math.max(...all.map((line) => line.rows))).toBeLessThanOrEqual(testInfo.project.name === "phone" ? 2 : 1);
  expect(Math.min(...all.map((line) => line.size))).toBeGreaterThanOrEqual(15);
  if (testInfo.project.name === "phone") return;
  const heights = all.map((line) => line.height);
  expect(Math.max(...heights) - Math.min(...heights)).toBeLessThanOrEqual(4);
});

test("the active line rests in the middle, from the first to the last, until the learner scrolls", async ({ page }) => {
  const offMiddle = () => page.evaluate(() => {
    const line = document.querySelector('li[aria-current="true"]')?.getBoundingClientRect();
    if (!line) return 999;
    const bars = [...document.querySelectorAll("[data-covers]")]
      .filter((bar) => bar.getClientRects().length && getComputedStyle(bar).position !== "relative")
      .map((bar) => ({ edge: bar.getAttribute("data-covers"), rect: bar.getBoundingClientRect() }));
    const top = Math.max(...bars.filter(({ edge }) => edge === "top").map(({ rect }) => rect.bottom));
    const bottom = Math.min(...bars.filter(({ edge }) => edge === "bottom").map(({ rect }) => rect.top));
    return Math.abs(line.top + line.height / 2 - (top + bottom) / 2);
  });
  // stops on a line, so the check doesn't race the song
  const stopAt = (index: number) => page.evaluate((i) => {
    const audio = document.querySelector("audio")!;
    audio.pause();
    audio.currentTime = i * 0.5 + 0.1;
  }, index);
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.05);
  const lines = page.getByRole("list", { name: "Lyrics" }).getByRole("listitem");
  for (const index of [0, 5, 11]) {
    await stopAt(index);
    await expect(lines.nth(index)).toHaveAttribute("aria-current", "true");
    await expect.poll(offMiddle).toBeLessThan(3);
  }
  await page.evaluate(() => {
    window.dispatchEvent(new WheelEvent("wheel", { deltaY: -400 }));
    window.scrollTo(0, 0);
  });
  await stopAt(3);
  await page.waitForTimeout(700);
  expect(await page.evaluate(() => window.scrollY)).toBe(0);
});
