import { describe, expect, it } from "vitest";
import { fullName, markedParts, wordChoiceIn, wordsAddress, wordsOf, type SavedWord } from "./word-list";

const word = (id: string) => ({ id }) as SavedWord;

describe("the address of the list", () => {
  it("keeps what was chosen", () => {
    const choice = { text: "Straße", kind: "die", sort: "most-heard" } as const;
    const address = wordsAddress(choice);
    expect(wordChoiceIn(new URL(address, "http://x").searchParams)).toEqual(choice);
  });

  it("is short for the whole list", () => {
    expect(wordsAddress({ text: "", kind: undefined, sort: "newest" })).toBe("/vocabulary");
  });

  it("forgets what we don't know", () => {
    expect(wordChoiceIn(new URLSearchParams("kind=den&sort=a-z&q=%20"))).toEqual({ text: "", kind: undefined, sort: "newest" });
  });
});

describe("the words", () => {
  it("come once, without the removed ones", () => {
    const pages = [{ items: [word("a"), word("b")] }, { items: [word("b"), word("c")] }].map((page) => ({ ...page, page: 0, totalItems: 3, totalPages: 2 }));
    expect(wordsOf(pages, ["a"]).map(({ id }) => id)).toEqual(["b", "c"]);
    expect(wordsOf(undefined, [])).toEqual([]);
  });

  it("have an article only as nouns", () => {
    expect(fullName({ lemma: "Stadt", partOfSpeech: "NOUN", gender: "FEMININE" })).toBe("die Stadt");
    expect(fullName({ lemma: "Anna", partOfSpeech: "PROPER_NOUN", gender: "FEMININE" })).toBe("Anna");
    expect(fullName({ lemma: "gehen", partOfSpeech: "VERB", gender: null })).toBe("gehen");
  });
});

describe("the word in its line", () => {
  it("is marked wherever it stands", () => {
    expect(markedParts("Ich rufe dich an", [{ start: 14, end: 16 }, { start: 4, end: 8 }])).toEqual([
      { text: "Ich ", marked: false },
      { text: "rufe", marked: true },
      { text: " dich ", marked: false },
      { text: "an", marked: true },
    ]);
  });

  it("can be missing, or stand where the text has ended", () => {
    expect(markedParts("Am Tor", [])).toEqual([{ text: "Am Tor", marked: false }]);
    expect(markedParts("Am Tor", [{ start: 3, end: 9 }])).toEqual([{ text: "Am Tor", marked: false }]);
  });
});
