import { expect, test, type Page } from "@playwright/test";
import { city, fine, mockReviews } from "./review-fixtures";

// DESIGN.md → Pages → Review: Fill the gap (FE-5.7, FE-5.18)

const field = (page: Page) => page.getByRole("textbox", { name: /The missing word/ });
const check = (page: Page) => page.getByRole("button", { name: "Check" });
const next = (page: Page) => page.getByRole("button", { name: "Next" });
const top = async (page: Page, name: string) => Math.round((await page.getByRole("button", { name, exact: true }).boundingBox())!.y);

test("the word is typed, also without German letters, and only then comes the translation", async ({ page }) => {
  const state = await mockReviews(page, { cards: [fine, city] });
  await page.goto("/review/gaps");
  await expect(field(page)).toBeVisible();
  await expect(page.getByText("English for schön")).toHaveCount(0);
  await page.waitForTimeout(500); // the page glides in
  const before = [await top(page, "Hear the line"), await top(page, "Check")];

  await field(page).fill("SCHON");
  await check(page).click();
  await expect(page.getByText("Right. schön means beautiful.")).toBeVisible();
  await expect(page.getByText("das ist schön")).toBeVisible(); // as it is written
  await expect(page.getByText("English for schön")).toBeVisible();
  await expect(next(page)).toBeFocused();
  expect([await top(page, "Hear the line"), await top(page, "Next")]).toEqual(before); // nothing jumps
  expect(state.calls).toContain('POST c3/answer?exercise=gaps {"known":true}');

  await next(page).click();
  await expect(page.getByText("2 of 2")).toBeVisible();
  await expect(page.getByRole("button", { name: "Hear the line", exact: true })).toHaveAttribute("aria-pressed", "true"); // the next line sounds by itself
});

test("first a hint, then the answer to type, and that counts as hard", async ({ page }) => {
  const state = await mockReviews(page, { cards: [city] });
  await page.goto("/review/gaps");
  await field(page).fill("die Statt");
  await check(page).click();
  await expect(page.getByText("Not yet. It starts with d… S…")).toBeVisible();
  await expect(page.getByText("English for Stadt")).toHaveCount(0);
  await field(page).fill("die Start");
  await field(page).press("Enter");
  await expect(page.getByText("It is die Stadt. Type it once.")).toBeVisible();
  await expect(page.getByText("English for Stadt")).toHaveCount(0);
  await expect(field(page)).toHaveValue("");
  await field(page).fill("die stadt");
  await field(page).press("Enter");
  await expect(page.getByText("Right. die Stadt means city, town.")).toBeVisible();
  expect(state.calls).toContain('POST c1/answer?exercise=gaps {"known":false}');

  // once more at the end, and then it is enough for today
  await next(page).click();
  await expect(page.getByText("once more")).toBeVisible();
  await page.getByRole("button", { name: "Skip" }).click();
  await expect(page.getByText("die Stadt means city, town. It comes back.")).toBeVisible();
  await next(page).click();
  await expect(page.getByText("Nice work, Ana:1 gap filled")).toBeVisible();
  await expect(page.getByText("1 comes back tomorrow")).toBeVisible();
  expect(state.calls.filter((call) => call.includes("answer"))).toHaveLength(1);
});

test("only the article is wrong, the letter buttons, and an empty field", async ({ page }) => {
  await mockReviews(page, { cards: [city, fine] });
  await page.goto("/review/gaps");
  await check(page).click();
  await expect(page.getByText(/Not yet/)).toHaveCount(0); // nothing typed is no mistake
  await field(page).fill("Stadt");
  await check(page).click();
  await expect(page.getByText("Stadt is right. Only the article isn't.")).toBeVisible();
  await page.getByRole("button", { name: "Skip" }).click();
  await next(page).click();

  await field(page).fill("schn");
  await field(page).evaluate((input: HTMLInputElement) => input.setSelectionRange(3, 3));
  await page.getByRole("button", { name: "ö", exact: true }).click();
  await expect(field(page)).toHaveValue("schön");
  await expect(field(page)).toBeFocused();
});

test("Slower plays the line slower", async ({ page }) => {
  await page.addInitScript(() => {
    const play = HTMLMediaElement.prototype.play;
    HTMLMediaElement.prototype.play = function () {
      (window as unknown as { speed: number }).speed = this.playbackRate;
      return play.call(this);
    };
  });
  await mockReviews(page, { cards: [city] });
  await page.goto("/review/gaps");
  const speed = () => page.evaluate(() => (window as unknown as { speed?: number }).speed);
  await page.getByRole("button", { name: "Hear the line slower" }).click();
  await expect.poll(speed).toBe(0.7);
  await page.getByRole("button", { name: "Hear the line slower" }).click();
  await expect(page.getByRole("button", { name: "Hear the line", exact: true })).toHaveAttribute("aria-pressed", "true");
});

test("a guest has two gaps a day, apart from the cards", async ({ page }) => {
  await mockReviews(page, { guest: true });
  await page.goto("/review/gaps");
  await page.getByRole("button", { name: "Practise random words" }).click();
  for (const place of ["1 of 2 free today", "2 of 2 free today"]) {
    await expect(page.getByText(place)).toBeVisible();
    await page.getByRole("button", { name: "Skip" }).click();
    await next(page).click();
  }
  await expect(page.getByText("You've filled today's 2 free gaps.")).toBeVisible();
  await page.goto("/review/cards");
  await expect(page.getByText("You've turned today's 2 free cards.")).toHaveCount(0);
});
