import { describe, expect, it } from "vitest";
import type { Word } from "@/lib/songs";
import { articleFor, headword, keyForms, partnerOf, wordGroups, wordTypeLabel } from "./words";

const word = (text: string, start: number, more: Partial<Word> = {}): Word => ({
  id: `${text}-${start}`,
  index: 0,
  text,
  start,
  end: start + text.length,
  lemma: text,
  pos: "NOUN",
  gender: null,
  separableLemma: null,
  partnerTokenId: null,
  meanings: ["a meaning"],
  plural: null,
  present: null,
  past: null,
  perfect: null,
  ...more,
});

/** Groups as plain text, words in brackets. */
const shown = (text: string, words: Word[]) =>
  wordGroups(text, words).map((group) => group.map((piece) => (piece.word ? `[${piece.text}]` : piece.text)).join(""));

describe("wordGroups", () => {
  it("keeps punctuation with its word, so a comma never starts a new row", () => {
    expect(shown("Ach, »Liebste« mein!", [word("Ach", 0), word("Liebste", 6), word("mein", 15)])).toEqual(["[Ach],", "»[Liebste]«", "[mein]!"]);
  });

  it("keeps words without a space between them together", () => {
    expect(shown("Wie geht's dir", [word("Wie", 0), word("geht", 4), word("'s", 8), word("dir", 11)])).toEqual(["[Wie]", "[geht]['s]", "[dir]"]);
  });

  it("counts like the API does, so an emoji doesn't shift the words after it", () => {
    expect(shown("🌙 Mond", [word("Mond", 3)])).toEqual(["🌙", "[Mond]"]);
  });

  it("never loses text: the groups joined by spaces are the line", () => {
    const text = "Da steht ein Lindenbaum";
    expect(wordGroups(text, [word("steht", 3)]).map((g) => g.map((p) => p.text).join("")).join(" ")).toBe(text);
    expect(shown(text, [])).toEqual(["Da", "steht", "ein", "Lindenbaum"]);
  });

  it("skips a word that doesn't fit the text instead of showing it twice", () => {
    expect(shown("Der See", [word("Der See", 0), word("See", 4), word("weg", 20)])).toEqual(["[Der See]"]);
  });
});

describe("what the card says", () => {
  it("a noun's article comes from its gender; a name and a verb have none", () => {
    expect(articleFor(word("Tor", 0, { gender: "NEUTER" }))).toBe("das");
    expect(articleFor(word("Quelle", 0, { gender: "FEMININE" }))).toBe("die");
    expect(articleFor(word("Baum", 0, { gender: "MASCULINE" }))).toBe("der");
    expect(articleFor(word("Anna", 0, { pos: "PROPER_NOUN", gender: "FEMININE" }))).toBeNull();
    expect(articleFor(word("Leute", 0))).toBeNull();
  });

  it("both halves of a split verb lead to the whole verb", () => {
    const rufe = word("rufe", 4, { lemma: "rufen", separableLemma: "anrufen", partnerTokenId: "an-14" });
    const an = word("an", 14, { separableLemma: "anrufen", partnerTokenId: rufe.id });
    expect(headword(rufe)).toBe("anrufen");
    expect(headword(an)).toBe("anrufen");
    expect(partnerOf(rufe, [rufe, an])).toBe(an);
    expect(partnerOf(word("See", 0), [rufe, an])).toBeNull();
  });

  it("lists the forms to learn, without those the dictionary doesn't know", () => {
    expect(keyForms(word("Baum", 0, { plural: "die Bäume" }))).toEqual([{ name: "Plural", text: "die Bäume" }]);
    expect(keyForms(word("bewegt", 0, { pos: "VERB", present: "er bewegt" }))).toEqual([{ name: "Present", text: "er bewegt" }]);
    expect(keyForms(word("vor", 0, { pos: "PREPOSITION" }))).toEqual([]);
  });

  it("names the word type in words a learner knows", () => {
    expect(wordTypeLabel("PROPER_NOUN")).toBe("Name");
    expect(wordTypeLabel("VERB")).toBe("Verb");
    expect(wordTypeLabel(null)).toBeNull();
    expect(wordTypeLabel("SOMETHING_NEW")).toBeNull();
  });
});
