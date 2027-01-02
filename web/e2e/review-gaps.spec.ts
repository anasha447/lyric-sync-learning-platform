import { expect, test, type Page } from "@playwright/test";
import { goTo, playerBar } from "./fixtures";
import { city, fine, isPhone, mockReviews, stay } from "./review-fixtures";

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
  expect(state.calls).toContain('POST c3/answer?exercise=gaps {"recall":"KNOWN"}');

  await next(page).click();
  await expect(page.getByText("2 of 2")).toBeVisible();
  await expect(page.getByRole("button", { name: "Hear the line", exact: true })).toHaveAttribute("aria-pressed", "false"); // a new gap waits until the learner wants to hear it
});

test("a hint that fits the mistake, then the answer to type, and that comes back tomorrow", async ({ page }) => {
  const state = await mockReviews(page, { cards: [city] });
  await page.goto("/review/gaps");
  await page.waitForTimeout(500);
  const before = await top(page, "Check");
  await field(page).fill("die Statt");
  await check(page).click();
  await expect(page.getByRole("status").getByText("Almost. These letters are right: S\u00a0t\u00a0a\u00a0_\u00a0t")).toBeVisible();
  await expect(page.getByText("English for Stadt")).toHaveCount(0);
  await field(page).fill("die Start");
  await field(page).press("Enter");
  await expect(page.getByText("You typed die Start. It is die Stadt. Type it once.")).toBeVisible();
  expect(await top(page, "Check")).toBe(before); // a long message moves nothing
  await expect(page.getByText("English for Stadt")).toHaveCount(0);
  await expect(field(page)).toHaveValue("");
  await field(page).fill("die stadt");
  await field(page).press("Enter");
  await expect(page.getByText("Right. die Stadt means city, town.")).toBeVisible();
  expect(state.calls).toContain('POST c1/answer?exercise=gaps {"recall":"MISSED","mistake":"SPELLING"}');

  await next(page).click(); // it doesn't come again today
  await expect(page.getByText("Nice work, Ana:1 gap filled")).toBeVisible();
  await expect(page.getByText("1 comes back tomorrow")).toBeVisible();
  expect(state.calls.filter((call) => call.includes("answer"))).toHaveLength(1);
});

test("each mistake has its own hint, and right after a hint is less than right at once", async ({ page }) => {
  const state = await mockReviews(page, { cards: [city, stay] });
  await page.goto("/review/gaps");
  const answer = async (text: string, hint: string) => {
    await page.evaluate(() => localStorage.removeItem("lyricsync.review-opened")); // as if it were the first time
    await page.reload();
    await field(page).fill(text);
    await check(page).click();
    await expect(page.getByText(hint)).toBeVisible();
  };
  await answer("die Städte", "Right word, but another form is sung here.");
  await answer("town", "That's the meaning. Now in German.");
  await answer("der Stadt", "Stadt is right. Look at the article once more.");
  await answer("die Sonne", "That's another word. This one means “city, town”.");
  await expect(page.getByRole("button", { name: "Hear the line", exact: true })).toHaveAttribute("aria-pressed", "true"); // the line once more, slower

  await field(page).fill("die Stadt");
  await check(page).click();
  expect(state.calls).toContain('POST c1/answer?exercise=gaps {"recall":"HELPED","mistake":"OTHER"}');
  await next(page).click();
  await field(page).fill("bleiben");
  await check(page).click();
  await next(page).click();
  await expect(page.getByText("1 at once, 1 with a hint")).toBeVisible();
});

test("the song plays on while the learner types, and only the line stops it", async ({ page }) => {
  await mockReviews(page, { cards: [city, fine], counts: { cards: 0, gaps: 0 }, audioSeconds: 30 });
  await page.goto("/songs/test-song");
  await playerBar(page).getByRole("button", { name: "Play", exact: true }).click();
  if (isPhone()) {
    await page.getByRole("link", { name: /Back|Library/ }).first().click();
    await expect(page.getByRole("button", { name: "Menu", exact: true })).toBeVisible(); // the song page has none
  }
  await goTo(page, "Word cards");
  await page.getByRole("region", { name: "Card, the front" }).locator("div.rounded-xl:not([inert])").click({ position: { x: 60, y: 200 } });
  const song = playerBar(page);
  await expect(song.getByRole("button", { name: "Pause", exact: true })).toBeVisible(); // turning a card doesn't stop it
  await goTo(page, "Fill the gap");
  await field(page).fill("die Sonne");
  await check(page).click();
  await expect(page.getByText(/That's another word/)).toBeVisible();
  await page.getByRole("button", { name: "I don't know" }).click();
  await next(page).click();
  await expect(page.getByText("2 of 2")).toBeVisible();
  await expect(song.getByRole("button", { name: "Pause", exact: true })).toBeVisible();

  await page.getByRole("button", { name: "Hear the line", exact: true }).click();
  await expect(song.getByRole("button", { name: "Play", exact: true })).toBeVisible();
  await expect(page.getByRole("button", { name: "Hear the line", exact: true })).toHaveAttribute("aria-pressed", "false", { timeout: 4_000 });
  await expect(song.getByRole("button", { name: "Play", exact: true })).toBeVisible(); // it waits for Play
});

test("only the article is wrong, the letter buttons, and an empty field", async ({ page }) => {
  await mockReviews(page, { cards: [city, fine] });
  await page.goto("/review/gaps");
  await check(page).click();
  await expect(page.getByText(/Almost/)).toHaveCount(0);
  await expect(page.getByText("Listen once more, then write what you hear.")).toBeVisible(); // nothing typed is no mistake
  await field(page).fill("Stadt");
  await check(page).click();
  await expect(page.getByText("Stadt is right. An article is sung before it.")).toBeVisible();
  await page.getByRole("button", { name: "I don't know" }).click();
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
    await page.getByRole("button", { name: "I don't know" }).click();
    await next(page).click();
  }
  await expect(page.getByText("You've filled today's 2 free gaps.")).toBeVisible();
  await page.goto("/review/cards");
  await expect(page.getByText("You've turned today's 2 free cards.")).toHaveCount(0);
});
