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

test("while the song plays only the sung line is translated; paused, every line is, and the sung one keeps its place", async ({ page }) => {
  await page.goto("/songs/test-song");
  const shown = () => page.locator("[data-translation='shown']").count();
  await expect.poll(shown).toBe(2); // before the start, to read
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(1.7);
  await expect.poll(shown).toBe(1);
  const sung = page.locator("li[aria-current='true']");
  await expect(sung).toContainText("Second line");
  await page.waitForTimeout(500); // the line has arrived
  const tops = await page.evaluate(async () => {
    const line = document.querySelector("li[aria-current='true']")!;
    const seen = [line.getBoundingClientRect().top];
    document.querySelector<HTMLButtonElement>("button[aria-label='Pause']")!.click();
    const start = performance.now();
    while (performance.now() - start < 700) {
      // after the frame is drawn: before that, the page hasn't followed the line yet
      await new Promise<void>((drawn) => requestAnimationFrame(() => setTimeout(drawn)));
      seen.push(line.getBoundingClientRect().top);
    }
    return seen;
  });
  expect(await shown()).toBe(2);
  expect(Math.max(...tops) - Math.min(...tops)).toBeLessThanOrEqual(2);
});

test("phone: the large cover shrinks into the row at the top while the page scrolls", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "on a PC the cover stays");
  await page.waitForTimeout(600);
  const cover = page.getByRole("img", { name: /^Cover of/ });
  await expect(cover).toHaveCount(1);
  const large = (await cover.boundingBox())!;
  expect(large.width).toBeGreaterThan(200);
  expect(large.x + large.width / 2).toBeCloseTo(195, 0);

  await page.evaluate(() => window.scrollTo(0, 100));
  await expect.poll(async () => Math.round((await cover.boundingBox())!.y + (await cover.boundingBox())!.height)).toBe(Math.round(large.y + large.height) - 100); // it moves with the page
  await page.evaluate(() => window.scrollTo(0, 400));
  await expect.poll(async () => Math.round((await cover.boundingBox())!.width)).toBe(48);
  const [small, title] = [(await cover.boundingBox())!, (await page.getByRole("heading", { level: 1 }).boundingBox())!];
  expect(small.y).toBeCloseTo(8, 0);
  expect(small.x + small.width).toBeLessThanOrEqual(title.x);

  await page.evaluate(() => window.scrollTo(0, 0));
  await expect.poll(async () => Math.round((await cover.boundingBox())!.width)).toBe(Math.round(large.width));
});

test("phone: Back leads to the library, and the title is there once", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "PCs have the sidebar");
  await page.evaluate(() => window.scrollTo(0, 500));
  await page.getByRole("link", { name: "Back to the library" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeVisible();
});


test("PC: the song and its player stay beside the lyrics, also in a low window", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "desktop", "phones have bars at the top and bottom");
  for (const [width, height] of [[1440, 900], [1024, 640]]) {
    await page.setViewportSize({ width, height });
    await page.evaluate(() => window.scrollTo(0, 400));
    await page.waitForTimeout(600);
    const player = page.getByRole("region", { name: "Player" });
    await expect(page.getByRole("img", { name: /^Cover of/ })).toBeInViewport({ ratio: 1 });
    await expect(player).toBeInViewport({ ratio: 1 });
    const [left, right] = [(await player.boundingBox())!, (await page.getByRole("list", { name: "Lyrics" }).boundingBox())!];
    expect(left.x + left.width).toBeLessThan(right.x);
  }
});
test("with reduced motion, the page doesn't stay 8 px too low", async ({ page }, testInfo) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.reload();
  await expect(page.getByRole("list", { name: "Lyrics" })).toBeVisible();
  const top = () => page.locator("article").evaluate((article) => article.getBoundingClientRect().top);
  await expect.poll(top).toBeCloseTo(testInfo.project.name === "phone" ? 0 : 32, 0); // a phone's bar reaches the edge
});

test("lines are on one row on a PC; on a phone a long one takes two, never below 20 px", async ({ page }, testInfo) => {
  const rows = () => page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").evaluateAll((all) => all.map((line) => {
    // how many rows of its own size the text is high
    const rowsOf = (element: HTMLElement) => {
      const range = document.createRange();
      range.selectNodeContents(element);
      return Math.round(range.getBoundingClientRect().height / parseFloat(getComputedStyle(element).fontSize) / 1.3);
    };
    const words = line.querySelector<HTMLElement>("[data-words]")!;
    return { rows: rowsOf(words), size: parseFloat(getComputedStyle(words).fontSize) };
  }));
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(500); // the sizes glide
  const all = await rows();
  expect(Math.max(...all.map((line) => line.rows))).toBeLessThanOrEqual(testInfo.project.name === "phone" ? 2 : 1);
  expect(Math.min(...all.map((line) => line.size))).toBeGreaterThanOrEqual(20);
});

test("the active line rests in the middle, from the first to the last, until the learner scrolls", async ({ page }) => {
  const offMiddle = () => page.evaluate(() => {
    const line = document.querySelector('li[aria-current="true"]')?.getBoundingClientRect();
    if (!line) return 999;
    const bars = [...document.querySelectorAll("[data-covers]")]
      .filter((bar) => bar.getClientRects().length && getComputedStyle(bar).position !== "relative")
      .map((bar) => ({ edge: bar.getAttribute("data-covers"), rect: bar.getBoundingClientRect() }));
    const top = Math.max(0, ...bars.filter(({ edge }) => edge === "top").map(({ rect }) => rect.bottom));
    const bottom = Math.min(window.innerHeight, ...bars.filter(({ edge }) => edge === "bottom").map(({ rect }) => rect.top));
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
