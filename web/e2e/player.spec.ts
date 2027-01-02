import { expect, test } from "@playwright/test";
import { audioTime, mockApi } from "./fixtures";

test("the lines light up in time with the song", async ({ page }) => {
  await mockApi(page);
  await page.goto("/songs/test-song");
  const lyrics = page.getByRole("list", { name: "Lyrics" });
  await expect(page.getByRole("heading", { level: 1, name: "Das Testlied" })).toBeVisible();
  await expect(lyrics.getByText("First line")).toBeVisible();

  await page.getByRole("button", { name: "Play", exact: true }).click();
  const current = lyrics.locator('li[aria-current="true"]');
  await expect(current).toContainText("Erste Zeile");
  // Playback can start a few seconds after the click while the browser loads the file;
  // measure the song from when the audio actually runs.
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.1);
  await expect(current).toContainText("Zweite Zeile", { timeout: 4_000 });
  await expect(lyrics.getByRole("listitem").first()).not.toHaveAttribute("aria-current");
});

test("scrolling away pauses auto-scroll until Back to line", async ({ page }) => {
  await mockApi(page);
  await page.goto("/songs/test-song");
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect(page.locator('li[aria-current="true"]')).toContainText("Erste Zeile");

  const back = page.getByRole("button", { name: "Back to line" });
  await expect(back).toHaveCount(0);
  await page.waitForTimeout(600); // the line has arrived
  await page.mouse.move(200, 400);
  await page.evaluate(() => (document.querySelector("audio")!.playbackRate = 0.1)); // or the song gets there by itself
  await page.mouse.wheel(0, 400);
  await expect(back).toBeVisible();
  await back.click();
  await expect(back).toHaveCount(0);
});

test("going back to a song costs no second request", async ({ page }) => {
  const songRequests = await mockApi(page);
  await page.goto("/songs/test-song");
  await expect(page.getByRole("heading", { level: 1, name: "Das Testlied" })).toBeVisible();

  await page.getByRole("link", { name: /^(Library|Back to the library)$/ }).filter({ visible: true }).first().click();
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeVisible();
  await page.goBack();
  await expect(page.getByRole("heading", { level: 1, name: "Das Testlied" })).toBeVisible();
  expect(songRequests()).toBe(1);
});

test("a song that doesn't exist shows the 404 page, not Try again", async ({ page }) => {
  await mockApi(page);
  await page.goto("/songs/missing");
  await expect(page.getByRole("heading", { name: "This page isn't playing." })).toBeVisible();
  await expect(page.getByRole("button", { name: "Try again" })).toHaveCount(0);
});

test("dragging the timeline with a finger keeps following the song", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "only a finger can be taken for scrolling");
  await mockApi(page);
  await page.goto("/songs/test-song");
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect(page.locator('li[aria-current="true"]')).toBeVisible();

  const box = (await page.getByRole("slider", { name: "Song position" }).boundingBox())!;
  const touch = await page.context().newCDPSession(page);
  const y = box.y + box.height / 2;
  await touch.send("Input.dispatchTouchEvent", { type: "touchStart", touchPoints: [{ x: box.x + 10, y }] });
  for (const share of [0.1, 0.2, 0.3]) {
    await touch.send("Input.dispatchTouchEvent", { type: "touchMove", touchPoints: [{ x: box.x + box.width * share, y }] });
  }
  await touch.send("Input.dispatchTouchEvent", { type: "touchEnd", touchPoints: [] });

  await expect.poll(() => audioTime(page)).toBeGreaterThan(1.7);
  // looks once: a check that waits would pass at the end of the song, where the button goes away
  await page.waitForTimeout(300);
  expect(await page.getByRole("button", { name: "Back to line" }).count()).toBe(0);
});

test("audio that can't load says so, and Try again plays it", async ({ page }) => {
  await mockApi(page);
  let broken = true;
  await page.route("**/media/audio/test.wav", (route) => (broken ? route.abort() : route.fallback()));
  await page.goto("/songs/test-song");

  const message = page.getByRole("alert").filter({ hasText: "We couldn't play this song." });
  await expect(message).toBeVisible();
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect(message).toBeVisible();
  await expect(page.getByRole("button", { name: "Pause", exact: true })).toHaveCount(0);

  broken = false;
  await message.getByRole("button", { name: "Try again" }).click();
  await expect(message).toHaveCount(0);
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.1);
});
