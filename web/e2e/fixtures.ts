import { expect, type Page } from "@playwright/test";

/** A silent 16-bit mono WAV, so tests play real audio without shipping a file. */
export function silentWav(seconds: number, sampleRate = 8_000): Buffer {
  const samples = seconds * sampleRate;
  const buffer = Buffer.alloc(44 + samples * 2);
  buffer.write("RIFF", 0);
  buffer.writeUInt32LE(36 + samples * 2, 4);
  buffer.write("WAVEfmt ", 8);
  buffer.writeUInt32LE(16, 16);
  buffer.writeUInt16LE(1, 20); // PCM
  buffer.writeUInt16LE(1, 22); // mono
  buffer.writeUInt32LE(sampleRate, 24);
  buffer.writeUInt32LE(sampleRate * 2, 28);
  buffer.writeUInt16LE(2, 32);
  buffer.writeUInt16LE(16, 34);
  buffer.write("data", 36);
  buffer.writeUInt32LE(samples * 2, 40);
  return buffer;
}

export const testSong = {
  id: "10000000-0000-0000-0000-000000000001",
  slug: "test-song",
  title: "Das Testlied",
  artist: "Test Artist",
  level: "A2",
  durationMs: 6_000,
  audioUrl: "/media/audio/test.wav",
  coverUrl: null,
  lines: [
    { index: 0, text: "Erste Zeile", startMs: 0, endMs: 1_500, instrumental: false, translation: "First line", tokens: [] },
    { index: 1, text: "Zweite Zeile", startMs: 1_500, endMs: 3_000, instrumental: false, translation: "Second line", tokens: [] },
    { index: 2, text: "", startMs: 3_000, endMs: 4_500, instrumental: true, translation: null, tokens: [] },
    { index: 3, text: "Letzte Zeile", startMs: 4_500, endMs: 6_000, instrumental: false, translation: null, tokens: [] },
  ],
};

type TestWord = [text: string, more?: Record<string, unknown>];

/** The line's words, placed where they stand in the text. */
function tokens(line: string, words: TestWord[]) {
  let from = 0;
  return words.map(([text, more], index) => {
    const start = line.indexOf(text, from);
    from = start + text.length;
    return {
      id: `${line}/${text}`, index, text, start, end: from, lemma: text, pos: "ADVERB", gender: null,
      separableLemma: null, partnerTokenId: null, meanings: [`meaning of ${text}`],
      plural: null, present: null, past: null, perfect: null, ...more,
    };
  });
}

const well = "Am Brunnen, vor dem Tore";
const call = "Ich rufe dich an";
const callForms = { present: "er ruft an", past: "er rief an", perfect: "er hat angerufen" };
const tree = "Die alte Linde";
const noun = (gender: string, more = {}) => ({ pos: "NOUN", gender, ...more });

/** The test song with words: every gender, a comma, and a split verb. */
export const wordsSong = {
  ...testSong,
  id: "10000000-0000-0000-0000-000000000002",
  slug: "words-song", audioUrl: "/media/audio/words.wav",
  lines: [
    { index: 0, text: well, startMs: 0, endMs: 1_500, instrumental: false, translation: "By the well, before the gate",
      tokens: tokens(well, [["Am"], ["Brunnen", noun("MASCULINE", { meanings: ["well", "fountain"], plural: "die Brunnen" })], ["vor"], ["dem"], ["Tore", noun("NEUTER", { lemma: "Tor", meanings: ["gate"] })]]) },
    { index: 1, text: call, startMs: 1_500, endMs: 3_000, instrumental: false, translation: "I call you",
      tokens: tokens(call, [
        ["Ich", { pos: null, meanings: [] }],
        ["rufe", { lemma: "rufen", pos: "VERB", separableLemma: "anrufen", partnerTokenId: `${call}/an`, meanings: ["to call"], ...callForms }],
        ["dich"],
        ["an", { pos: "VERB", separableLemma: "anrufen", partnerTokenId: `${call}/rufe`, meanings: ["to call"], ...callForms }],
      ]) },
    { index: 2, text: tree, startMs: 3_000, endMs: 6_000, instrumental: false, translation: "The old lime tree",
      tokens: tokens(tree, [["Die"], ["alte"], ["Linde", noun("FEMININE", { meanings: ["lime tree"] })]]) },
  ],
};

/** Serves the test song, a 404 for "missing", and the audio; returns how often the song was fetched. */
export async function mockApi(page: Page, audioSeconds = 6) {
  let songRequests = 0;
  await page.route("**/api/songs/test-song", (route) => {
    songRequests++;
    return route.fulfill({ json: testSong });
  });
  await page.route("**/api/songs/words-song", (route) => route.fulfill({ json: wordsSong }));
  await page.route("**/api/songs/missing", (route) => route.fulfill({ status: 404, json: { status: 404 } }));
  const audio = silentWav(audioSeconds);
  await page.route("**/media/audio/*.wav", (route) => route.fulfill(rangeResponse(audio, route.request().headers().range)));
  return () => songRequests;
}

/**
 * Answers Range requests with 206, as R2 and our /media do. Without it a browser can't
 * seek into the part of the file it hasn't downloaded yet.
 */
function rangeResponse(body: Buffer, range: string | undefined) {
  const headers = { "Accept-Ranges": "bytes", "Content-Type": "audio/wav" };
  const match = range && /^bytes=(\d+)-(\d*)$/.exec(range);
  if (!match) return { status: 200, headers, body };
  const start = Number(match[1]);
  const end = match[2] ? Math.min(Number(match[2]), body.length - 1) : body.length - 1;
  return {
    status: 206,
    headers: { ...headers, "Content-Range": `bytes ${start}-${end}/${body.length}` },
    body: body.subarray(start, end + 1),
  };
}

/** The audio's current time in seconds. */
export const audioTime = (page: Page) => page.evaluate(() => document.querySelector("audio")!.currentTime);

/** The player along the bottom: the song player on the song page, the mini player elsewhere. */
export const playerBar = (page: Page) => page.getByRole("region", { name: "Player" });

/** Phones: opens the menu. A tap does nothing until the page has started, so it is tried again. */
export async function openMenu(page: Page) {
  const menu = page.getByRole("dialog", { name: "Menu" });
  await expect(async () => {
    if (!(await menu.isVisible())) await page.getByRole("button", { name: "Menu", exact: true }).click({ timeout: 1_000 });
    await expect(menu).toBeVisible({ timeout: 1_000 });
  }).toPass({ timeout: 15_000 });
}

/** Goes to a page of the navigation: in the sidebar, or on a phone in the menu. */
export async function goTo(page: Page, name: string) {
  const nav = page.getByRole("navigation", { name: "Main" }).filter({ visible: true });
  if (await page.getByRole("button", { name: "Menu", exact: true }).isVisible()) await openMenu(page);
  const link = nav.getByRole("link", { name });
  if (name === "Word cards") {
    // below Review: in the small sidebar Review leads there itself. Nothing happens until the page has started
    await expect(async () => {
      if (!page.url().endsWith("/review/cards") && !(await link.isVisible())) await nav.getByRole("button", { name: /^Review/ }).click({ timeout: 1_000 });
      if (await link.isVisible()) await link.click({ timeout: 1_000 });
      await expect(page).toHaveURL(/\/review\/cards$/, { timeout: 1_500 });
    }).toPass({ timeout: 15_000 });
    return;
  }
  await link.click();
}

/** What a guest's browser keeps: the first was played last. */
export async function startSongs(page: Page, songs: { song: object; seconds: number }[]) {
  const started = songs.map((entry, i) => ({ ...entry, playedAt: new Date(Date.UTC(2027, 0, 1, 12 - i)).toISOString() }));
  await page.addInitScript((value) => {
    if (!localStorage.getItem("lyricsync.guest-songs")) localStorage.setItem("lyricsync.guest-songs", value);
  }, JSON.stringify({ started, removed: [], completed: [] }));
}
