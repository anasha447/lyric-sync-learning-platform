import { beforeEach, describe, expect, it, vi } from "vitest";
import type { PublicSong, Word } from "@/lib/songs";
import { cardOf, changeGuestDay, exchangeOne, guestDay, heardSongs, pickWords, rememberHeard } from "./guest-words";

const word = (id: string, text: string, start: number, more: Partial<Word> = {}): Word => ({
  id, index: 0, text, start, end: start + text.length, lemma: text, pos: "NOUN", gender: null, separableLemma: null, partnerTokenId: null,
  meanings: ["meaning"], plural: null, present: null, past: null, perfect: null, ...more,
});
const song = (slug: string, text: string, tokens: Word[]): PublicSong => ({
  id: slug, slug, title: slug, artist: "", level: "A2", durationMs: 9_000, audioUrl: `/${slug}.mp3`, coverUrl: null,
  lines: [{ index: 0, text, startMs: 0, endMs: 2_000, instrumental: false, translation: "English", tokens }],
});
const night = song("night", "in der stillen Nacht", [
  word("in", "in", 0, { pos: "PREPOSITION" }), word("der", "der", 3, { pos: "DETERMINER" }), word("still", "stillen", 7, { pos: "ADJECTIVE", lemma: "still" }),
  word("nacht", "Nacht", 15, { gender: "FEMININE" }),
]);
const rain = song("rain", "Regen ist da", [word("regen", "Regen", 0), word("ist", "ist", 6, { pos: "VERB", lemma: "sein" }), word("da", "da", 10, { pos: "ADVERB" })]);

beforeEach(() => {
  const store = new Map<string, string>();
  vi.stubGlobal("localStorage", {
    getItem: (key: string) => store.get(key) ?? null,
    setItem: (key: string, value: string) => void store.set(key, value),
    removeItem: (key: string) => void store.delete(key),
  });
});

describe("a guest's words", () => {
  it("come from all songs in turn, without helping verbs and small words", () => {
    const picks = pickWords([rain, night], 2, [], () => 0);
    expect(picks).toEqual([{ slug: "rain", tokenId: "regen", word: "Regen" }, { slug: "night", tokenId: "still", word: "still" }]);
    expect(pickWords([rain, night], 2, ["Regen", "still"]).map(({ word }) => word)).toEqual(["Nacht"]); // not those of the other exercise
    expect(pickWords([rain], 2)).toHaveLength(1);
    expect(pickWords([], 2)).toEqual([]);
  });

  it("make room for one other word of the song, but not when it was answered", () => {
    const picks = [{ slug: "night", tokenId: "still", word: "still" }, { slug: "rain", tokenId: "regen", word: "Regen" }];
    const words = (answered: string[], without: string[] = []) => exchangeOne([night, rain], { picks, answered }, without, () => 0).map(({ word }) => word);
    expect(words([])).toEqual(["Nacht", "Regen"]);
    expect(words(["still"])).toEqual(["still", "Regen"]); // the rain song has no other word
    expect(words([], ["Nacht"])).toEqual(["still", "Regen"]); // it is in the other exercise
    expect(words(["still", "regen"])).toEqual(["still", "Regen"]);
  });

  it("make the same card as the backend, with the article before the adjective", () => {
    expect(cardOf(night, "nacht")).toMatchObject({ lemma: "Nacht", line: { songSlug: "night", words: [{ start: 15, end: 20, article: { start: 3, end: 6 } }] } });
    expect(cardOf(rain, "regen")?.line.words[0].article).toBeNull();
    expect(cardOf(rain, "nacht")).toBeNull();
  });

  it("are counted for each exercise and start again the next day", () => {
    const today = new Date(2027, 0, 2, 12);
    changeGuestDay("cards", (day) => ({ ...day, answered: ["a", "b"] }), today);
    expect(guestDay("cards", today).answered).toHaveLength(2);
    expect(guestDay("gaps", today).answered).toEqual([]);
    expect(guestDay("cards", new Date(2027, 0, 3, 0, 1)).answered).toEqual([]);
  });

  it("remember the last three songs, and survive nonsense in the storage", () => {
    ["a", "b", "c", "b", "d"].forEach(rememberHeard);
    expect(heardSongs()).toEqual(["d", "b", "c"]);
    localStorage.setItem("lyricsync.heard-songs", "{broken");
    localStorage.setItem("lyricsync.guest-review", '{"day":5}');
    expect(heardSongs()).toEqual([]);
    expect(guestDay("cards").picks).toEqual([]);
  });
});
