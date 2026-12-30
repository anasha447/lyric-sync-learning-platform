import { expect, test, type Locator, type Page } from "@playwright/test";
import { audioTime, mockApi } from "./fixtures";

// DESIGN.md → Components → Gender token, Lyric line, Word card and Toasts (FE-4.8)

const lyrics = (page: Page) => page.getByRole("list", { name: "Lyrics" });
const word = (page: Page, text: string) => lyrics(page).locator(`[data-word$="/${text}"]`);
const card = (page: Page, title: string | RegExp) => page.getByRole("dialog", { name: title });
const hint = (page: Page) => page.getByText("Press and hold a word to see what it means.");
const isPaused = (page: Page) => page.evaluate(() => document.querySelector("audio")!.paused);
const isPhone = () => test.info().project.name === "phone";

/** A finger on the word for `ms`, moving `dy` before it lifts. */
async function hold(page: Page, target: Locator, ms = 700, dy = 0) {
  await target.scrollIntoViewIfNeeded();
  const box = (await target.boundingBox())!;
  const [x, y] = [box.x + box.width / 2, box.y + box.height / 2];
  const cdp = await page.context().newCDPSession(page);
  await cdp.send("Input.dispatchTouchEvent", { type: "touchStart", touchPoints: [{ x, y }] });
  if (dy) await cdp.send("Input.dispatchTouchEvent", { type: "touchMove", touchPoints: [{ x, y: y + dy }] });
  await page.waitForTimeout(ms);
  await cdp.send("Input.dispatchTouchEvent", { type: "touchEnd", touchPoints: [] });
}

/** The device's own way to look up a word. */
const lookUp = (page: Page, text: string) => (isPhone() ? hold(page, word(page, text)) : word(page, text).click());

test.beforeEach(async ({ page }) => {
  await mockApi(page);
  await page.goto("/songs/words-song");
  await expect(word(page, "Brunnen")).toBeVisible();
});

test("nouns have their gender's colour; der die das explains it and can show the letters", async ({ page }) => {
  await expect(word(page, "Brunnen")).toHaveCSS("color", "rgb(110, 168, 254)");
  await expect(word(page, "Linde")).toHaveCSS("color", "rgb(255, 122, 138)");
  await expect(word(page, "Tore")).toHaveCSS("color", "rgb(139, 214, 107)");
  await expect(lyrics(page).getByRole("button", { name: /^Brunnen ?, masculine$/ })).toHaveCount(1);
  await expect(word(page, "Brunnen").locator("sup")).toBeHidden();
  await expect(word(page, "vor").locator("sup")).toHaveCount(0);

  await page.getByRole("button", { name: /der.*die.*das/ }).click();
  await expect(page.getByText("feminine", { exact: true })).toBeVisible();
  const letters = page.getByRole("switch", { name: "Show m, f, n on the nouns" });
  await expect(letters).toHaveAttribute("aria-checked", "false");
  await letters.click();
  await expect(word(page, "Brunnen").locator("sup")).toBeVisible();
  await expect(word(page, "Brunnen").locator("sup")).toHaveText("m");
  await page.keyboard.press("Escape");
  await expect(letters).toHaveCount(0);

  await page.reload();
  await expect(word(page, "Brunnen").locator("sup")).toBeVisible();
});

test("the active line lights up word by word", async ({ page }) => {
  await page.getByRole("button", { name: "Play from: Am Brunnen, vor dem Tore" }).focus();
  await page.keyboard.press("Enter");
  // stops inside the page, so a slow computer can't miss the 1.5 s that this line lasts
  await page.evaluate(() => new Promise<void>((resolve) => {
    const audio = document.querySelector("audio")!;
    const check = () => {
      if (audio.currentTime <= 0.5) return void requestAnimationFrame(check);
      audio.pause();
      resolve();
    };
    check();
  }));
  const look = await word(page, "Brunnen").evaluate((button) => {
    const style = getComputedStyle(button.querySelector(".sung")!);
    return { clip: style.backgroundClip, image: style.backgroundImage, progress: Number(style.getPropertyValue("--line-progress")) };
  });
  expect(look.clip).toBe("text");
  expect(look.image).toContain("rgb(110, 168, 254)");
  expect(look.progress).toBeGreaterThan(0.2);
  // no pink under the words any more
  expect(await lyrics(page).locator('li[aria-current="true"] *').evaluateAll((all) => all.some((e) => getComputedStyle(e).backgroundImage.includes("238, 27, 108")))).toBe(false);
});

test("looking up a word pauses the song and shows what it means", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page)).toBeGreaterThan(0.1);
  await lookUp(page, "Tore");

  const open = card(page, /das Tor/);
  await expect(open).toBeVisible();
  await expect(open).toContainText("Tore");
  await expect(open).toContainText("Noun, neuter");
  await expect(open.getByRole("listitem")).toHaveText(["gate"]);
  expect(await isPaused(page)).toBe(true);

  // letting go didn't count as a tap on the line
  const paused = await audioTime(page);
  await page.waitForTimeout(300);
  expect(await audioTime(page)).toBe(paused);
});

test("either half of a split verb shows the whole verb and highlights both", async ({ page }) => {
  await lookUp(page, "an");
  await expect(card(page, "anrufen")).toContainText("rufe … an");
  const plum = "rgb(65, 20, 103)";
  await expect(word(page, "rufe")).toHaveCSS("background-color", plum);
  await expect(word(page, "an")).toHaveCSS("background-color", plum);
  await expect(word(page, "dich")).not.toHaveCSS("background-color", plum);
});

test("Replay line plays the line once and stops at its end", async ({ page }) => {
  await lookUp(page, "rufe");
  await page.getByRole("button", { name: "Replay line" }).click();
  await expect.poll(() => isPaused(page)).toBe(false);
  await expect.poll(() => isPaused(page), { timeout: 10_000 }).toBe(true);
  expect(await audioTime(page)).toBeGreaterThan(2.9);
  expect(await audioTime(page)).toBeLessThan(3);
  await expect(card(page, "anrufen")).toBeVisible();
  await expect(lyrics(page).locator('li[aria-current="true"]')).toContainText("Ich");
});

test("the keyboard opens a word, and Escape brings focus back to it", async ({ page }) => {
  await word(page, "Brunnen").focus();
  await page.keyboard.press("Enter");
  await expect(card(page, /der Brunnen/)).toBeFocused();
  await page.keyboard.press("Tab");
  await expect(page.getByRole("button", { name: "Close the word card" })).toBeFocused();
  await page.keyboard.press("Escape");
  await expect(card(page, /der Brunnen/)).toHaveCount(0);
  await expect(word(page, "Brunnen")).toBeFocused();
});

test("a guest gets five words a day; the sixth card asks to sign up", async ({ page }) => {
  for (const text of ["Am", "Brunnen", "vor", "dem", "Tore", "Brunnen"]) {
    await word(page, text).focus();
    await page.keyboard.press("Enter");
    await expect(page.getByRole("dialog").getByRole("button", { name: "Replay line" })).toBeVisible();
    await page.keyboard.press("Escape");
    await expect(page.getByRole("dialog")).toHaveCount(0);
  }
  await lookUp(page, "Linde");
  const limit = card(page, "Linde");
  await expect(limit).toContainText("You've used today's 5 free words.");
  await expect(limit).not.toContainText("lime tree");
  await expect(limit.getByRole("link", { name: "I already have an account" })).toBeVisible();
  await limit.getByRole("link", { name: "Sign up" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Sign up" })).toBeVisible();
});

test("PC: the card stays on screen at its word, and a press elsewhere closes it", async ({ page }) => {
  test.skip(isPhone(), "the popover is the tablet and small PC layout");
  await page.setViewportSize({ width: 1200, height: 900 });
  for (const text of ["Brunnen", "Linde"]) {
    await word(page, text).click();
    const open = card(page, new RegExp(text));
    await expect(open).toBeVisible();
    await expect(page.getByRole("dialog")).toHaveCount(1);
    await page.waitForTimeout(500); // the pop has settled
    const [box, at] = [(await open.boundingBox())!, (await word(page, text).boundingBox())!];
    const gap = box.y > at.y ? box.y - (at.y + at.height) : at.y - (box.y + box.height);
    expect(gap).toBeGreaterThanOrEqual(7);
    expect(gap).toBeLessThan(10);
    expect(box.y).toBeGreaterThanOrEqual(0);
    expect(box.y + box.height).toBeLessThanOrEqual(900 - 88);
    await page.keyboard.press("Escape");
    await expect(page.getByRole("dialog")).toHaveCount(0);
  }
  // another word's card replaces this one
  await word(page, "Brunnen").click();
  await word(page, "Am").click();
  await expect(page.getByRole("dialog")).toHaveCount(1);
  await expect(card(page, "Am")).toBeVisible();
  await page.getByRole("heading", { level: 1 }).click();
  await expect(page.getByRole("dialog")).toHaveCount(0);
});

test("phone: a tap plays from the line, and a moving finger scrolls instead of opening a card", async ({ page }) => {
  test.skip(!isPhone(), "touch");
  await hold(page, word(page, "Tore"), 700, -40);
  await expect(page.getByRole("dialog")).toHaveCount(0);

  await word(page, "dich").tap();
  await expect.poll(() => audioTime(page)).toBeGreaterThanOrEqual(1.5);
  expect(await isPaused(page)).toBe(false);
  await expect(page.getByRole("dialog")).toHaveCount(0);
});

test("phone: the card stays after the finger lifts, and a tap beside it closes it", async ({ page }) => {
  test.skip(!isPhone(), "the sheet is the phone layout");
  await lookUp(page, "Brunnen");
  await page.waitForTimeout(700); // longer than the closing animation
  await expect(card(page, /der Brunnen/)).toBeVisible();
  await page.touchscreen.tap(195, 100);
  await expect(page.getByRole("dialog")).toHaveCount(0);
  expect(await isPaused(page)).toBe(true);
});

test("phone: a card never covers the word that was held", async ({ page }) => {
  test.skip(!isPhone(), "the sheet is the phone layout");
  await page.setViewportSize({ width: 390, height: 560 });
  await word(page, "Linde").evaluate((e) => window.scrollBy(0, e.getBoundingClientRect().bottom - 400));
  await word(page, "Linde").focus();
  await page.keyboard.press("Enter");
  const open = card(page, /die Linde/);
  await expect(open).toBeVisible();
  await page.waitForTimeout(700); // slid in and scrolled
  const [line, sheet] = [(await lyrics(page).getByRole("listitem").last().boundingBox())!, (await open.boundingBox())!];
  expect(line.y + line.height).toBeLessThanOrEqual(sheet.y);
  expect(line.y).toBeGreaterThan(0);
});

test("wide PC: the card opens in a panel beside the lyrics and covers no word", async ({ page }) => {
  test.skip(isPhone(), "the panel is the wide layout");
  for (const width of [1440, 1320]) {
    await page.setViewportSize({ width, height: 900 });
    await word(page, "Tore").click();
    const open = card(page, /das Tor/);
    await expect(open).toBeVisible();
    await page.waitForTimeout(600);
    const [panel, column] = [(await open.boundingBox())!, (await lyrics(page).boundingBox())!];
    expect(panel.x + panel.width).toBeGreaterThan(width - 20);
    expect(column.x + column.width).toBeLessThanOrEqual(panel.x);
    expect(column.x).toBeGreaterThanOrEqual(264);
    await page.keyboard.press("Escape");
    await expect(page.getByRole("dialog")).toHaveCount(0);
    await expect(word(page, "Tore")).toBeFocused();
  }
});

test("the hint shows once, in the words of the device, and never again", async ({ page }) => {
  const mine = isPhone() ? hint(page) : page.getByText("Click a word to see what it means.");
  const other = isPhone() ? page.getByText("Click a word to see what it means.") : hint(page);
  await expect(mine).toBeVisible();
  await expect(other).toHaveCount(0);
  await page.waitForTimeout(3_000);
  await expect(mine).toBeVisible();
  await expect(mine).toHaveCount(0, { timeout: 6_000 });
  await page.reload();
  await expect(word(page, "Brunnen")).toBeVisible();
  await page.waitForTimeout(500);
  await expect(mine).toHaveCount(0);
});

test("the hint goes away when it's dismissed or when a word is looked up", async ({ page }) => {
  const mine = page.getByRole("status").getByRole("button");
  await mine.click();
  await expect(mine).toHaveCount(0);

  await page.evaluate(() => localStorage.clear());
  await page.reload();
  await expect(mine).toBeVisible();
  await lookUp(page, "Brunnen");
  await expect(card(page, /der Brunnen/)).toBeVisible();
  await expect(mine).toHaveCount(0);
});
