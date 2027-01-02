import { expect, test, type Page } from "@playwright/test";
import { goTo, mockApi, playerBar } from "./fixtures";

// DESIGN.md → Layout → Saved words (FE-5.22)

const isPhone = () => test.info().project.name === "phone";

const line = (text: string, word: string, startMs: number) => ({
  songSlug: "test-song", songTitle: "Das Testlied", text, translation: "In English", audioUrl: "/media/audio/test.wav",
  startMs, endMs: startMs + 800, words: [{ start: text.indexOf(word), end: text.indexOf(word) + word.length, article: null }],
});
const entry = (id: string, lemma: string, partOfSpeech: string, gender: string | null, meaning: string, more = {}) => ({
  id, lemma, partOfSpeech, gender, meanings: [meaning], plural: null, present: null, past: null, perfect: null, sightings: 1,
  savedAt: "2027-01-01T10:00:00Z", heardIn: line(`Hier ist ${lemma} im Lied`, lemma, 1_500), ...more,
});
type Entry = ReturnType<typeof entry>;

const city = entry("w1", "Stadt", "NOUN", "FEMININE", "city, town", { plural: "die Städte", sightings: 3 });
const rain = entry("w2", "Regen", "NOUN", "MASCULINE", "rain");
const stay = entry("w3", "bleiben", "VERB", null, "to stay", { present: "er bleibt", past: "er blieb", perfect: "er ist geblieben" });
const quiet = entry("w4", "leise", "ADJECTIVE", null, "quiet", { heardIn: null });
const KIND: Record<string, (word: Entry) => boolean> = {
  der: (w) => w.gender === "MASCULINE", die: (w) => w.gender === "FEMININE", das: (w) => w.gender === "NEUTER",
  verb: (w) => w.partOfSpeech === "VERB", other: (w) => w.partOfSpeech === "ADJECTIVE",
};

/** A learner with these words, or a guest. */
async function mockWords(page: Page, words: Entry[] | null) {
  const state = { words: words ?? [], deletes: [] as string[], asked: [] as string[], refuse: false };
  await mockApi(page);
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({ json: { items: [], page: 0, size: 20, totalItems: 0, totalPages: 0 } }));
  if (words) await page.addInitScript(() => localStorage.setItem("lyricsync.signed-in", "true"));
  await page.route(/\/api\/(auth|me)\//, (route) => {
    const { pathname } = new URL(route.request().url());
    if (pathname === "/api/auth/options") return route.fulfill({ json: { google: false } });
    if (pathname.startsWith("/api/me/")) return route.fulfill({ json: { displayName: "Ana", level: "A2", hintsSeen: ["press-and-hold", "click-a-word"] } });
    return words ? route.fulfill({ json: { email: "a@example.com", emailVerified: true, role: "LEARNER" } }) : route.fulfill({ status: 401, json: {} });
  });
  await page.route("**/api/favourites/ids", (route) => route.fulfill({ json: [] }));
  await page.route("**/api/vocab**", (route) => {
    const { search, searchParams } = new URL(route.request().url());
    state.asked.push(search);
    if (state.refuse) return route.fulfill({ status: 400, json: {} });
    const text = searchParams.get("q")?.toLowerCase() ?? "";
    const kind = searchParams.get("kind");
    const number = Number(searchParams.get("page"));
    let found = state.words.filter((w) => (!kind || KIND[kind](w)) && `${w.lemma} ${w.meanings.join()}`.toLowerCase().includes(text));
    if (searchParams.get("sort") === "oldest") found = found.toReversed();
    return route.fulfill({ json: { items: found.slice(number * 20, number * 20 + 20), page: number, size: 20, totalItems: found.length, totalPages: Math.ceil(found.length / 20) } });
  });
  await page.route("**/api/vocab/*", (route) => {
    const id = new URL(route.request().url()).pathname.split("/").pop()!;
    state.deletes.push(id);
    state.words = state.words.filter((w) => w.id !== id);
    return route.fulfill({ status: 204 });
  });
  return state;
}

const list = (page: Page) => page.getByRole("list", { name: "Saved words" });
const rows = (page: Page) => list(page).getByRole("listitem");
const row = (page: Page, name: RegExp) => list(page).getByRole("button", { name, expanded: false });
const openWord = (page: Page, name: RegExp) => page.getByRole("region", { name });

test("a word opens with its forms, its line and its song", async ({ page }) => {
  await mockWords(page, [city, rain, stay, quiet]);
  await page.goto("/vocabulary");
  await expect(rows(page)).toHaveCount(4);
  // measured from the heading, because the page itself glides in first
  const secondRow = () =>
    rows(page)
      .nth(1)
      .evaluate((item) => {
        const box = item.getBoundingClientRect();
        const heading = document.querySelector("h1")!.getBoundingClientRect();
        return [box.left - heading.left, box.top - heading.top, box.width, box.height].map(Math.round);
      });
  const before = await secondRow();

  await row(page, /^die Stadt/).click();
  const open = openWord(page, /die Stadt/);
  await expect(open.getByText("city, town")).toBeVisible();
  await expect(open.getByText("die Städte")).toBeVisible();
  await expect(open.getByText("In English")).toBeVisible();
  await expect(open.getByRole("link", { name: /Das Testlied Heard in 3 lines/ })).toHaveAttribute("href", "/songs/test-song");
  if (!isPhone()) expect(await secondRow()).toEqual(before); // nothing jumps

  await row(page, /^bleiben/).click();
  await expect(openWord(page, /bleiben/).getByText("er ist geblieben")).toBeVisible();
  await expect(open).toHaveCount(0);

  await page.keyboard.press("Escape");
  await expect(openWord(page, /bleiben/)).toHaveCount(0);
  await expect(row(page, /^bleiben/)).toBeFocused();

  await row(page, /^leise/).click();
  await expect(openWord(page, /leise/).getByText("The song of this word isn't in the library now.")).toBeVisible();
});

test("search, kinds and orders, and the address keeps them", async ({ page }) => {
  const state = await mockWords(page, [city, rain, stay, quiet]);
  await page.goto("/vocabulary");
  await expect(rows(page)).toHaveCount(4);

  await page.getByRole("searchbox", { name: "Search your words" }).pressSequentially("rain", { delay: 20 });
  await expect(rows(page)).toHaveCount(1);
  await expect(page).toHaveURL(/\?q=rain$/);
  expect(state.asked.filter((search) => search.includes("q="))).toEqual(["?q=rain&page=0"]); // not for every letter

  await page.getByRole("button", { name: "die", exact: true }).click();
  await expect(page.getByText("No saved word for “rain”.")).toBeVisible();
  await page.getByRole("button", { name: "Show all words" }).click();
  await expect(rows(page)).toHaveCount(4);
  await expect(page.getByRole("searchbox", { name: "Search your words" })).toHaveValue("");

  await page.getByRole("button", { name: "Sort by: Newest" }).click();
  await page.getByRole("menuitemradio", { name: "Oldest" }).click();
  await expect(rows(page).first()).toContainText("leise");
  await page.getByRole("button", { name: "Verbs" }).click();
  await expect(rows(page)).toHaveCount(1);
  await page.reload();
  await expect(rows(page)).toHaveCount(1);
  await expect(page.getByRole("button", { name: "Verbs" })).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByRole("button", { name: "Sort by: Oldest" })).toBeVisible();

  await page.getByRole("button", { name: "das", exact: true }).click();
  await expect(page.getByText("No words with das yet.")).toBeVisible();
});

test("the button on the cover plays only the line, and stops the song", async ({ page }) => {
  await mockWords(page, [city, rain]);
  await page.goto("/songs/test-song");
  await playerBar(page).getByRole("button", { name: "Play", exact: true }).click();
  await expect(playerBar(page).getByRole("button", { name: "Pause", exact: true })).toBeVisible();
  if (isPhone()) {
    await page.getByRole("link", { name: /Back|Library/ }).first().click();
    await expect(page.getByRole("button", { name: "Menu", exact: true })).toBeVisible(); // the song page has none
  }
  await goTo(page, "Saved words");
  const song = playerBar(page);
  await expect(song.getByRole("button", { name: "Pause", exact: true })).toBeVisible(); // it plays on

  const hear = page.getByRole("button", { name: "Hear the line with die Stadt" });
  await hear.click();
  await expect(hear).toHaveAttribute("aria-pressed", "true");
  await expect(song.getByRole("button", { name: "Play", exact: true })).toBeVisible();
  await expect(hear).toHaveAttribute("aria-pressed", "false", { timeout: 4_000 }); // the line is over
  await expect(song.getByRole("button", { name: "Play", exact: true })).toBeVisible(); // the song waits

  await song.getByRole("button", { name: "Play", exact: true }).click();
  await expect(song.getByRole("button", { name: "Pause", exact: true })).toBeVisible();
  await row(page, /^der Regen/).click();
  await expect(openWord(page, /der Regen/)).toBeVisible();
  await expect(song.getByRole("button", { name: "Pause", exact: true })).toBeVisible(); // opening a word doesn't stop it
});

test("Saved takes a word out, and Undo brings it back", async ({ page }) => {
  const state = await mockWords(page, [city, rain]);
  await page.goto("/vocabulary");
  await row(page, /^die Stadt/).click();
  await openWord(page, /die Stadt/).getByRole("button", { name: "Saved" }).click();
  await expect(rows(page)).toHaveCount(1);
  await expect(page.getByText("die Stadt is removed")).toBeVisible();
  await page.getByRole("button", { name: "Undo" }).click();
  await expect(rows(page)).toHaveCount(2);

  await row(page, /^der Regen/).click();
  await openWord(page, /der Regen/).getByRole("button", { name: "Saved" }).click();
  await expect(rows(page)).toHaveCount(1);
  expect(state.deletes).toEqual([]); // it can still be undone
  await expect.poll(() => state.deletes, { timeout: 9_000 }).toEqual(["w2"]);
  await expect(rows(page)).toHaveCount(1);
});

test("a word can be taken out from its row", async ({ page }) => {
  const state = await mockWords(page, [city, rain, stay]);
  await page.goto("/vocabulary");
  await row(page, /^bleiben/).click();
  await page.getByRole("button", { name: "Remove der Regen from Saved words" }).click();
  await expect(rows(page)).toHaveCount(2);
  await expect(openWord(page, /bleiben/)).toBeVisible(); // another open word stays
  await page.getByRole("button", { name: "Undo" }).click();
  await expect(rows(page)).toHaveCount(3);
  expect(state.deletes).toEqual([]);
});

test("leaving the site before Undo is over removes the word, too", async ({ page }) => {
  const state = await mockWords(page, [city, rain]);
  await page.goto("/vocabulary");
  await row(page, /^die Stadt/).click();
  await openWord(page, /die Stadt/).getByRole("button", { name: "Saved" }).click();
  await expect(rows(page)).toHaveCount(1);
  // a request from a page that really closes can't be caught here
  await page.evaluate(() => window.dispatchEvent(new PageTransitionEvent("pagehide")));
  await expect.poll(() => state.deletes, { timeout: 2_000 }).toEqual(["w1"]);
});

test("more than 20 words come in pages", async ({ page }) => {
  await mockWords(page, Array.from({ length: 23 }, (_, i) => entry(`n${i}`, `Wort${i}`, "NOUN", "NEUTER", `word ${i}`)));
  await page.goto("/vocabulary");
  await expect(rows(page)).toHaveCount(20);
  await page.getByRole("button", { name: "Show more words" }).click();
  await expect(rows(page)).toHaveCount(23);
  await expect(page.getByRole("button", { name: "Show more words" })).toHaveCount(0);
});

test("before the first word there is one sentence, and a way to the songs", async ({ page }) => {
  await mockWords(page, []);
  await page.goto("/vocabulary");
  await expect(page.getByText("Listen to a song and save the words you like.")).toBeVisible();
  await expect(list(page)).toHaveCount(0);
  await expect(page.getByRole("searchbox")).toHaveCount(0);
  await page.getByRole("link", { name: "Browse songs" }).click();
  await expect(page).toHaveURL(/\/library$/);
});

test("a guest is asked to sign up", async ({ page }) => {
  const state = await mockWords(page, null);
  await page.goto("/vocabulary");
  await page.getByRole("button", { name: "Sign up to save words" }).click();
  await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
  expect(state.asked).toEqual([]);
});

test("a list that can't be loaded can be tried again", async ({ page }) => {
  const state = await mockWords(page, [city]);
  state.refuse = true;
  await page.goto("/vocabulary");
  await expect(page.getByText("We couldn't load your words.")).toBeVisible();
  state.refuse = false;
  await page.getByRole("button", { name: "Try again" }).click();
  await expect(rows(page)).toHaveCount(1);
});

test("everything fits the screen and can be tapped", async ({ page }) => {
  await mockWords(page, [city, entry("long", "Geschwindigkeitsbegrenzung", "NOUN", "FEMININE", "speed limit, maximum speed that is allowed"), stay]);
  await page.goto("/vocabulary");
  await expect(rows(page)).toHaveCount(3);
  for (const open of [/^die Stadt/, /^die Geschwindigkeits/]) {
    await row(page, open).click();
    expect(await page.evaluate(() => document.documentElement.scrollWidth - document.documentElement.clientWidth)).toBe(0);
  }
  for (const name of ["Hear the line with die Stadt", "Remove die Stadt from Saved words"]) {
    const box = (await page.getByRole("button", { name }).boundingBox())!;
    expect(Math.min(box.width, box.height)).toBeGreaterThanOrEqual(isPhone() ? 44 : 36);
  }
});
