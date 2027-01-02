import { expect, test, type Page } from "@playwright/test";
import { audioTime, goTo, mockApi, playerBar, testSong, wordsSong } from "./fixtures";

// DESIGN.md → Components → The two players (FE-5.16)

const isPaused = (page: Page) => page.evaluate(() => document.querySelector("audio")!.paused);
const summary = ({ id, slug, title, artist, level, durationMs }: typeof testSong) => ({ id, slug, title, artist, level, durationMs });

const songList = (items: unknown[]) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: 1 });

/** The test song, playing on its page; the audio is longer than its lines. */
async function playTestSong(page: Page) {
  await mockApi(page, 60);
  await page.route(/\/api\/songs(\?.*)?$/, (route) => route.fulfill({ json: songList([summary(testSong), { ...summary(testSong), id: wordsSong.id, slug: "words-song", title: "Das Wortlied" }]) }));
  await page.goto("/songs/test-song");
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.3);
}
const toLibrary = (page: Page) => page.getByRole("link", { name: /^(Library|Back to the library)$/ }).filter({ visible: true }).first().click();

test("the song plays on between pages, with the mini player leading back to its line", async ({ page }) => {
  await playTestSong(page);
  await page.evaluate(() => Object.assign(window, { sound: document.querySelector("audio") }));
  await toLibrary(page);
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeAttached();

  const mini = playerBar(page);
  await expect(mini.getByRole("button", { name: "Close the player" })).toBeVisible();
  await expect(mini.getByRole("button", { name: /Speed|translations/ })).toHaveCount(0);
  const before = await audioTime(page);
  expect(await page.evaluate(() => document.querySelector("audio") === (window as unknown as { sound: Element }).sound)).toBe(true);
  expect(await isPaused(page)).toBe(false);
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(Math.max(before, 1.6));

  await mini.getByRole("button", { name: "Pause" }).click();
  expect(await isPaused(page)).toBe(true);
  await mini.getByRole("link", { name: /Das Testlied/ }).click();
  await expect(page.getByRole("list", { name: "Lyrics" })).toBeVisible();
  await expect(playerBar(page)).toHaveCount(1);
  await expect(page.locator('li[aria-current="true"]')).toBeInViewport();
  expect(await audioTime(page)).toBeGreaterThan(1.6);
});

test("Close stops the song and gives the space back", async ({ page }) => {
  await playTestSong(page);
  await toLibrary(page);
  const space = () => page.evaluate(() => parseFloat(getComputedStyle(document.getElementById("main")!).paddingBottom));
  await expect(playerBar(page).getByRole("button", { name: "Close the player" })).toBeVisible();
  await page.waitForTimeout(400); // the bar changed its height
  const empty = await page.evaluate(() => {
    const style = getComputedStyle(document.getElementById("main")!);
    return parseFloat(style.paddingBottom) - parseFloat(style.getPropertyValue("--height-mini-player"));
  });
  await playerBar(page).getByRole("button", { name: "Close the player" }).click();
  await expect(playerBar(page)).toHaveCount(0);
  await expect(page.locator("audio")).toHaveCount(0);
  await expect.poll(space).toBeCloseTo(empty, 0); // it glides
});

test("another song stops the first one and waits for Play", async ({ page }) => {
  await playTestSong(page);
  await toLibrary(page);
  await page.getByRole("link", { name: /Das Wortlied/ }).click();
  await expect(page.getByRole("list", { name: "Lyrics" })).toContainText("Brunnen");
  await expect(page.locator("audio")).toHaveCount(1);
  expect(await isPaused(page)).toBe(true);
  expect(await audioTime(page)).toBe(0);
});

test("Review and Saved words let the song play on", async ({ page }) => {
  await playTestSong(page);
  await toLibrary(page);
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeAttached();
  for (const name of ["Word cards", "Saved words"]) {
    await expect(page.getByRole("dialog")).toHaveCount(0); // the phone's menu has closed
    await goTo(page, name);
    await expect(page.getByRole("heading", { level: 1, name })).toBeAttached();
    await expect(playerBar(page).getByRole("button", { name: "Pause" })).toBeVisible();
    expect(await isPaused(page)).toBe(false);
  }
});

test("the song is back at its moment after the page is loaded anew, on the landing page and on Home", async ({ page }) => {
  await playTestSong(page);
  await page.evaluate(() => void (document.querySelector("audio")!.currentTime = 30));
  await page.goto("/");
  await expect(playerBar(page)).toContainText("Das Testlied");
  await expect.poll(() => audioTime(page)).toBeGreaterThanOrEqual(30);
  await page.goto("/home");
  await expect(page.getByRole("region", { name: /^(Now playing|Continue listening|Song of the day)$/ })).toContainText("Das Testlied");
  await expect.poll(() => audioTime(page)).toBeGreaterThanOrEqual(30);
  expect(await audioTime(page)).toBeLessThan(60);
});

test("Back 5 seconds, in the mini player and on Home", async ({ page }) => {
  await playTestSong(page);
  await toLibrary(page);
  const back = (at: number) => page.evaluate((seconds) => void (document.querySelector("audio")!.currentTime = seconds), at);
  const button = page.getByRole("button", { name: "Back 5 seconds" });
  await back(30);
  await button.click();
  expect(await audioTime(page)).toBeGreaterThanOrEqual(25);
  expect(await audioTime(page)).toBeLessThan(28);
  expect(await isPaused(page)).toBe(false);
  await playerBar(page).getByRole("button", { name: "Pause" }).click();
  await back(2);
  await button.click();
  expect(await audioTime(page)).toBe(0); // never before the start
  expect(await isPaused(page)).toBe(true);

  await goTo(page, "Home");
  await expect(page.getByRole("main").getByRole("button", { name: "Continue", exact: true })).toBeVisible();
  await expect(playerBar(page)).toHaveCount(0); // it has made room for the song at the top
  await back(20);
  await page.getByRole("main").getByRole("button", { name: "Back 5 seconds" }).click();
  expect(await audioTime(page)).toBe(15);
});

test("Repeat plays the song again from the start", async ({ page }) => {
  await playTestSong(page);
  const repeat = playerBar(page).getByRole("button", { name: "Repeat this song" });
  await repeat.click();
  await expect(repeat).toHaveAttribute("aria-pressed", "true");
  await toLibrary(page); // it stays on, though only the song page has the button
  await expect(playerBar(page).getByRole("button", { name: "Close the player" })).toBeVisible();
  await expect(repeat).toHaveCount(0);
  await page.evaluate(() => void (document.querySelector("audio")!.currentTime = 59.5));
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeLessThan(5);
  await expect.poll(() => isPaused(page)).toBe(false);
});

test("the lock screen gets the title, the cover and the controls", async ({ page }) => {
  await page.addInitScript(() => {
    const actions: Record<string, MediaSessionActionHandler | null> = {};
    Object.assign(window, { actions });
    navigator.mediaSession.setActionHandler = (action, handler) => void (actions[action] = handler);
  });
  await playTestSong(page);
  await expect.poll(() => page.evaluate(() => navigator.mediaSession.metadata?.artwork[0]?.src.slice(0, 22))).toBe("data:image/png;base64,");
  expect(await page.evaluate(() => [navigator.mediaSession.metadata?.title, navigator.mediaSession.metadata?.artist, navigator.mediaSession.playbackState])).toEqual(["Das Testlied", "Test Artist", "playing"]);

  const press = (action: string, details = {}) =>
    page.evaluate(([name, more]) => (window as unknown as { actions: Record<string, (d: object) => void> }).actions[name as string](more as object), [action, details] as const);
  await press("pause");
  await expect.poll(() => isPaused(page)).toBe(true);
  await press("seekto", { seekTime: 4 });
  expect(await audioTime(page)).toBe(4);
  await press("play");
  await expect.poll(() => isPaused(page)).toBe(false);
});

test("Space plays and pauses on every page, also after a click, but not while writing or with Tab", async ({ page }) => {
  await playTestSong(page);
  await toLibrary(page);
  await expect(playerBar(page).getByRole("button", { name: "Pause" })).toBeVisible();
  const space = async (paused: boolean) => {
    const before = await page.evaluate(() => window.scrollY);
    await page.keyboard.press("Space");
    await expect.poll(() => isPaused(page)).toBe(paused);
    expect(await page.evaluate(() => window.scrollY)).toBe(before);
  };
  await expect.poll(() => page.evaluate(() => window.scrollY)).toBe(0); // the new page starts at its top
  await space(true);
  await space(false);

  // a clicked button doesn't keep the key for itself
  const back = playerBar(page).getByRole("button", { name: "Back 5 seconds" });
  await page.evaluate(() => void (document.querySelector("audio")!.currentTime = 30));
  await back.click();
  await space(true);
  const time = await audioTime(page);
  expect(time).toBeGreaterThanOrEqual(25);

  // somebody who walks with Tab presses the focused button
  await page.keyboard.press("Shift+Tab");
  await page.keyboard.press("Tab");
  await expect(back).toBeFocused();
  await page.keyboard.press("Space");
  expect(await audioTime(page)).toBeCloseTo(time - 5, 1);
  expect(await isPaused(page)).toBe(true);

  const search = page.getByRole("searchbox");
  await search.click();
  await page.keyboard.type("a b");
  await expect(search).toHaveValue("a b");
  expect(await isPaused(page)).toBe(true);

  await goTo(page, "Saved words");
  await expect(page.getByRole("dialog")).toHaveCount(0);
  await space(false);
});

test("phone: the mini player's buttons fit a finger and don't overlap", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "the phone layout");
  await playTestSong(page);
  await toLibrary(page);
  const bar = playerBar(page);
  const parts = [bar.getByRole("link"), bar.getByRole("button", { name: "Back 5 seconds" }), bar.getByRole("button", { name: "Pause" }), bar.getByRole("button", { name: "Close the player" }), bar.getByRole("slider")];
  await expect(parts[3]).toBeVisible();
  const boxes = await Promise.all(parts.map(async (part) => (await part.boundingBox())!));
  for (const box of boxes.slice(0, 4)) expect(Math.min(box.width, box.height)).toBeGreaterThanOrEqual(44);
  for (const box of boxes.slice(0, 4)) expect(box.y).toBeGreaterThanOrEqual(boxes[4].y + boxes[4].height); // the timeline is on top
  for (const [i, a] of boxes.entries())
    for (const b of boxes.slice(i + 1))
      expect(a.x + a.width <= b.x + 0.5 || b.x + b.width <= a.x + 0.5 || a.y + a.height <= b.y + 0.5 || b.y + b.height <= a.y + 0.5).toBe(true);
});
