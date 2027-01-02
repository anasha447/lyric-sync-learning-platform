import { expect, test, type Page } from "@playwright/test";
import { goTo } from "./fixtures";
import { city, fine, isPhone, mockReviews, stay } from "./review-fixtures";

// DESIGN.md → Pages → Review: Word cards (FE-5.7)

const region = (page: Page, side: "front" | "back") => page.getByRole("region", { name: `Card, the ${side}` });
/** Only the side that is shown: Playwright doesn't leave out what is `inert`. */
const front = (page: Page) => region(page, "front").locator("div.rounded-xl:not([inert])");
const back = (page: Page) => region(page, "back").locator("div.rounded-xl:not([inert])");
const turn = (page: Page) => front(page).click({ position: { x: 60, y: 200 } });
const easy = (page: Page) => back(page).getByRole("button", { name: "Easy" });
const hard = (page: Page) => back(page).getByRole("button", { name: "Hard" });
/** The card has stopped turning. */
const settled = (page: Page) => page.waitForTimeout(600);

test("a card turns, and the word stays where it is", async ({ page }) => {
  await mockReviews(page, { cards: [city, stay] });
  await page.goto("/review/cards");
  await expect(front(page).getByRole("heading", { name: /die Stadt/ })).toBeVisible();
  await expect(page.getByText("1 of 2")).toBeVisible();
  await expect(front(page).getByText("city, town")).toHaveCount(0); // not for a screen reader either
  await settled(page);
  const before = (await front(page).getByRole("heading").boundingBox())!;
  const height = (await front(page).boundingBox())!.height;

  await turn(page);
  await settled(page);
  await expect(back(page).getByText("city, town")).toBeVisible();
  await expect(back(page).getByText("Noun, feminine")).toBeVisible();
  await expect(back(page).getByText("die Städte")).toBeVisible();
  await expect(back(page).getByText("English for Stadt")).toBeVisible();
  const after = (await back(page).getByRole("heading").boundingBox())!;
  expect(Math.abs(after.y - before.y)).toBeLessThanOrEqual(1);
  expect(Math.abs(after.x - before.x)).toBeLessThanOrEqual(1);
  expect((await back(page).boundingBox())!.height).toBe(height);
  await expect(easy(page)).toHaveText("Easy"); // no days
  await expect(hard(page)).toHaveText("Hard");
});

test("Easy and Hard are saved at once, a hard word comes once more, and the end offers more", async ({ page }) => {
  const state = await mockReviews(page, { cards: [city, stay], more: [fine] });
  await page.goto("/review/cards");
  await turn(page);
  await hard(page).click();
  await expect(page.getByText("die Stadt: hard")).toBeVisible();
  await expect(front(page).getByRole("heading", { name: "bleiben" })).toBeVisible();
  await expect(page.getByText("2 of 2")).toBeVisible();

  await turn(page);
  await expect(back(page).getByText("er ist geblieben")).toBeVisible();
  await easy(page).click();
  await expect(page.getByText("once more")).toBeVisible();
  await turn(page);
  await easy(page).click();

  await expect(page.getByText("Nice work, Ana:2 reviewed")).toBeVisible();
  await expect(page.getByText("1 easy, 1 hard")).toBeVisible();
  await expect(page.getByRole("link", { name: /A song for you Am Brunnen/ })).toHaveAttribute("href", "/songs/words-song");
  expect(state.calls.filter((call) => !call.startsWith("PATCH"))).toEqual(['POST c1/answer?exercise=cards {"known":false}', 'POST c2/answer?exercise=cards {"known":true}']);

  await page.getByRole("button", { name: "5 more words" }).click();
  await expect(front(page).getByRole("heading", { name: "schön" })).toBeVisible();
  expect(state.calls.at(-1)).toBe("POST more?exercise=cards");
});

test("Undo brings the card back, and the arrows move without an answer", async ({ page }) => {
  const state = await mockReviews(page, { cards: [city, stay] });
  await page.goto("/review/cards");
  await expect(page.getByRole("button", { name: "Previous word" })).toBeDisabled();
  await page.getByRole("button", { name: "Next word" }).click();
  await expect(front(page).getByRole("heading", { name: "bleiben" })).toBeVisible();
  await page.getByRole("button", { name: "Previous word" }).click();

  await turn(page);
  await easy(page).click();
  await page.getByRole("button", { name: "Undo" }).click();
  await expect(front(page).getByRole("heading", { name: /die Stadt/ })).toBeVisible();
  await expect(page.getByText("1 of 2")).toBeVisible();
  await expect.poll(() => state.calls.at(-1)).toBe("DELETE c1/answer?exercise=cards");
});

test("the menu: English first is remembered, and a word can go", async ({ page }) => {
  const state = await mockReviews(page, { cards: [city, stay] });
  await page.goto("/review/cards");
  const more = page.getByRole("button", { name: "More for this word" });
  await more.click();
  await expect(page.getByRole("menuitemradio", { name: "German first" })).toBeFocused();
  await page.keyboard.press("ArrowDown");
  await page.keyboard.press("Enter");
  await expect(front(page).getByRole("heading", { name: "city, town" })).toBeVisible();
  await expect(front(page).getByText("English for Stadt")).toBeVisible();
  await expect(front(page).getByRole("button", { name: /Hear the line/ })).toHaveCount(0); // it would say the word
  await page.reload();
  await expect(front(page).getByRole("heading", { name: "city, town" })).toBeVisible();

  await more.click();
  await page.getByRole("menuitem", { name: "Remove this word" }).click();
  await expect(front(page).getByRole("heading", { name: "to stay" })).toBeVisible();
  await expect(page.getByText("1 of 1")).toBeVisible();
  await expect.poll(() => state.calls, { timeout: 9_000 }).toContain("DELETE c1?exercise=cards");
  await page.waitForTimeout(300);
  await expect(page.getByText("1 of 1")).toBeVisible(); // it doesn't come back into the round
});

test("with the keyboard alone", async ({ page }) => {
  test.skip(isPhone(), "PCs have a keyboard");
  await mockReviews(page, { cards: [city, stay] });
  await page.goto("/review/cards");
  await expect(front(page)).toBeVisible();
  await page.keyboard.press("ArrowRight");
  await expect(front(page).getByRole("heading", { name: "bleiben" })).toBeVisible();
  await page.keyboard.press("ArrowLeft");
  await page.keyboard.press("Space");
  await expect(back(page)).toBeVisible();
  await page.keyboard.press("Enter");
  await expect(front(page)).toBeVisible();
  await page.keyboard.press("Enter");
  await easy(page).focus();
  await page.keyboard.press("Enter");
  await expect(front(page).getByRole("heading", { name: "bleiben" })).toBeVisible();
  await expect(region(page, "front")).toBeFocused();
});

test("an answer that isn't saved is said", async ({ page }) => {
  const state = await mockReviews(page, { cards: [city, stay] });
  await page.goto("/review/cards");
  await turn(page);
  state.refuse = true;
  await easy(page).click();
  await expect(page.getByText("We couldn't save that. The word comes again.")).toBeVisible();
});

test("done for today, and nothing played yet", async ({ page }) => {
  const state = await mockReviews(page, { more: [fine] });
  await page.goto("/review/cards");
  await expect(page.getByText("You're done for today, Ana.")).toBeVisible();
  await expect(page.getByRole("button", { name: "5 more words" })).toBeVisible();

  await page.unroute("**/api/reviews/**");
  await mockReviews(page, { begun: false, more: [fine] });
  await page.goto("/review/gaps");
  await expect(page.getByText("Start with a few random words.")).toBeVisible();
  await expect(page.getByRole("link", { name: "Browse songs" })).toHaveAttribute("href", "/library");
  await page.getByRole("button", { name: "Practise random words" }).click();
  await expect(page.getByRole("textbox", { name: "The missing word" })).toBeVisible();
  expect(state.calls.filter((call) => call.includes("more"))).toEqual([]);
});

test("a guest has two cards a day, and then the sign-up", async ({ page }) => {
  await mockReviews(page, { guest: true });
  await page.goto("/review/cards");
  await page.getByRole("button", { name: "Practise random words" }).click();
  await expect(page.getByText("1 of 2 free today")).toBeVisible();
  const first = await front(page).getByRole("heading").textContent();
  await page.reload();
  await expect(front(page).getByRole("heading")).toHaveText(first!); // the same words all day

  await turn(page);
  await easy(page).click();
  await page.reload();
  await expect(page.getByText("2 of 2 free today")).toBeVisible();
  await page.getByRole("button", { name: "More for this word" }).click();
  await expect(page.getByRole("menuitem", { name: "Remove this word" })).toHaveCount(0);
  await page.keyboard.press("Escape");
  await turn(page);
  await hard(page).click();
  await expect(page.getByText("You've turned today's 2 free cards.")).toBeVisible();
  await page.reload();
  await page.getByRole("button", { name: "Sign up", exact: true }).last().click();
  await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
});

test("the menu opens the two exercises and shows what waits", async ({ page }) => {
  await mockReviews(page, { cards: [city], counts: { cards: 5, gaps: 3 } });
  await page.goto("/library");
  if (isPhone()) {
    await page.getByRole("button", { name: "Menu, 8 reviews due" }).click();
    await expect(page.getByRole("dialog", { name: "Menu" })).toBeVisible();
  } else {
    await expect(page.getByRole("complementary").getByRole("link", { name: /Ana/ })).toBeVisible();
    await page.keyboard.press("Control+b");
  }
  const nav = page.getByRole("navigation", { name: "Main" }).filter({ visible: true });
  const review = nav.getByRole("button", { name: "Review, 8 due" });
  await expect(review).toHaveAttribute("aria-expanded", "false");
  await review.click();
  await expect(nav.getByRole("link", { name: "Word cards 5 due" })).toBeVisible();
  await nav.getByRole("link", { name: "Fill the gap 3 due" }).click();
  await expect(page).toHaveURL(/\/review\/gaps$/);
  if (isPhone()) return;
  await expect(nav.getByRole("link", { name: /Fill the gap/ })).toHaveAttribute("aria-current", "page"); // it stays open
  await review.click();
  await expect(nav.getByRole("link", { name: /Word cards/ })).toHaveCount(0);
});

test("the old address leads to the cards, and the navigation finds them", async ({ page }) => {
  await mockReviews(page, { cards: [city] });
  await page.goto("/review");
  await expect(page).toHaveURL(/\/review\/cards$/);
  await page.goto("/home");
  if (isPhone()) return;
  await goTo(page, "Word cards"); // one click, also with only the icons
  await expect(page).toHaveURL(/\/review\/cards$/);
});

test("a finished song offers its words", async ({ page }) => {
  await mockReviews(page, { cards: [city, stay], audioSeconds: 16 });
  await page.goto("/songs/test-song");
  await page.getByRole("button", { name: "Play", exact: true }).first().click();
  await expect.poll(() => page.evaluate(() => document.querySelector("audio")!.paused)).toBe(false);
  await expect(page.getByText("2 words are ready to review.")).toBeVisible({ timeout: 30_000 });
  await page.getByRole("button", { name: "Review now" }).click();
  await expect(page).toHaveURL(/\/review\/cards$/);
});

test("the browser tells its timezone once", async ({ browser }) => {
  const context = await browser.newContext({ timezoneId: "Europe/Berlin" });
  const page = await context.newPage();
  const state = await mockReviews(page, { cards: [city] });
  await page.goto("/review/cards");
  await expect.poll(() => state.calls).toContain('PATCH {"timezone":"Europe/Berlin"}');
  await context.close();
});
