import { expect, test } from "@playwright/test";
import { audioTime, mockApi, playerBar, testSong } from "./fixtures";

test.beforeEach(async ({ page }) => {
  await mockApi(page);
  await page.goto("/songs/test-song");
  await expect(page.getByRole("heading", { level: 1, name: "Das Testlied" })).toBeVisible();
});

test("play, pause and the space bar", async ({ page }) => {
  const play = page.getByRole("button", { name: "Play", exact: true });
  await play.click();
  await expect(page.getByRole("button", { name: "Pause", exact: true })).toBeVisible();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.1);

  // Space toggles anywhere on the page, but not while a control has focus
  await page.locator("h1").click();
  await page.keyboard.press("Space");
  await expect(play).toBeVisible();
  expect(await page.evaluate(() => document.querySelector("audio")!.paused)).toBe(true);
});

test("the timeline seeks with the keyboard and tells screen readers where it is", async ({ page }) => {
  const controls = playerBar(page);
  const slider = controls.getByRole("slider", { name: "Song position" });
  await slider.focus();
  await expect(slider).toBeFocused();

  await page.keyboard.press("ArrowRight");
  await expect.poll(() => audioTime(page)).toBeCloseTo(5, 0);
  await expect(slider).toHaveAttribute("aria-valuetext", /^5 seconds of 6 seconds$/);

  await page.keyboard.press("Home");
  await expect.poll(() => audioTime(page)).toBe(0);
  await expect(slider).toHaveAttribute("aria-valuetext", /^0 seconds of/);
});

test("clicking the timeline seeks", async ({ page }) => {
  const controls = playerBar(page);
  const box = (await controls.getByRole("slider", { name: "Song position" }).boundingBox())!;
  await page.mouse.click(box.x + box.width / 2, box.y + box.height / 2);
  await expect.poll(() => audioTime(page)).toBeCloseTo(3, 0);
});

test("speed cycles 1, 0.85, 0.75 with the pitch kept", async ({ page }) => {
  const controls = playerBar(page);
  const speed = controls.getByRole("button", { name: /^Speed/ });
  await expect(speed).toHaveText("1×");
  await speed.click();
  await expect(speed).toHaveText("0.85×");
  expect(await page.evaluate(() => [document.querySelector("audio")!.playbackRate, document.querySelector("audio")!.preservesPitch])).toEqual([0.85, true]);
  await speed.click();
  await expect(speed).toHaveText("0.75×");
  await speed.click();
  await expect(speed).toHaveText("1×");
});

test("translations can be hidden", async ({ page }) => {
  const lyrics = page.getByRole("list", { name: "Lyrics" });
  await expect(lyrics.getByText("First line")).toBeVisible();
  const controls = playerBar(page);
  const toggle = controls.getByRole("button", { name: "Show translations" });
  await expect(toggle).toHaveAttribute("aria-pressed", "true");
  await toggle.click();
  await expect(toggle).toHaveAttribute("aria-pressed", "false");
  await expect(lyrics.getByText("First line")).toHaveCount(0);
});

test("looping a line plays it again instead of moving on", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.1);
  const controls = playerBar(page);
  const loop = controls.getByRole("button", { name: "Loop this line" });
  await loop.click();
  await expect(loop).toHaveAttribute("aria-pressed", "true");

  // whichever line was playing when Loop was pressed: the audio must stay inside it
  const looped = page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").filter({ hasText: "(looping)" });
  await expect(looped).toHaveCount(1);
  const index = await looped.evaluate((li) => Array.from(li.parentElement!.children).indexOf(li));
  const line = testSong.lines[index];
  // the jump back happens on the next frame or timeupdate after the end, so allow a little overshoot
  for (let i = 0; i < 6; i++) {
    await page.waitForTimeout(500);
    const t = await audioTime(page);
    expect(t).toBeGreaterThanOrEqual(line.startMs / 1000 - 0.05);
    expect(t).toBeLessThan(line.endMs / 1000 + 0.3);
  }
});

test("the wave eases into a straight line on pause", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(1.5);
  await page.waitForTimeout(500); // the wave has risen to its full height

  const heights = await page.evaluate(async () => {
    const wave = document.querySelector<SVGPathElement>("[role='slider'] path")!;
    document.querySelector<HTMLButtonElement>("button[aria-label='Pause']")!.click();
    const start = performance.now();
    const seen: { ms: number; height: number }[] = [];
    while (performance.now() - start < 700) {
      await new Promise(requestAnimationFrame);
      seen.push({ ms: performance.now() - start, height: wave.getBBox().height });
    }
    return seen;
  });
  const between = heights.filter(({ height }) => height > 0.2 && height < 5);
  expect(between.length).toBeGreaterThan(3);
  expect(heights.at(-1)!.height).toBeLessThan(0.05);
});

test("Loop works before the song has started, and takes the first line", async ({ page }) => {
  const loop = page.getByRole("region", { name: "Player" }).getByRole("button", { name: "Loop this line" });
  await loop.click();
  await expect(page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").first()).toContainText("(looping)");
});

test("phone: every control is large enough for a finger, and nothing overlaps", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "two rows are the phone layout");
  const bar = playerBar(page);
  const parts = [
    bar.getByRole("button", { name: "Loop this line" }),
    bar.getByRole("button", { name: /^Speed/ }), bar.getByRole("button", { name: "Play", exact: true }), bar.getByRole("slider"), bar.getByRole("button", { name: "Show translations" }),
  ];
  const boxes = await Promise.all(parts.map(async (part) => (await part.boundingBox())!));
  for (const [i, a] of boxes.entries()) {
    expect(Math.min(a.width, a.height)).toBeGreaterThanOrEqual(44);
    for (const b of boxes.slice(i + 1)) {
      const apart = a.x + a.width <= b.x + 0.5 || b.x + b.width <= a.x + 0.5 || a.y + a.height <= b.y + 0.5 || b.y + b.height <= a.y + 0.5;
      expect(apart).toBe(true);
    }
  }
  await bar.getByRole("button", { name: /^Speed/ }).click();
  await expect(bar.getByRole("button", { name: /^Speed/ })).toHaveText("0.85×");
});
