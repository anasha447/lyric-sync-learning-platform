import { describe, expect, it } from "vitest";
import { compare, cutLine, findMistake, isRight } from "./gaps";

const at = (line: string, word: string, article?: string, from = 0) => {
  const start = line.indexOf(word, from);
  const before = article ? line.lastIndexOf(article, start) : -1;
  return { start, end: start + word.length, article: article ? { start: before, end: before + article.length } : null };
};

describe("cutLine", () => {
  it("hides the article with its noun", () => {
    const line = "und die Stadt wird leise";
    expect(cutLine(line, [at(line, "Stadt", "die")])).toEqual({
      parts: [{ text: "und " }, { gap: 0, repeated: false }, { text: " wird leise" }],
      gaps: [{ text: "die Stadt", article: "die", word: "Stadt" }],
    });
  });

  it("has a gap of its own for an article that stands further away", () => {
    const line = "in der stillen Nacht";
    const { parts, gaps } = cutLine(line, [at(line, "Nacht", "der")]);
    expect(gaps.map(({ text }) => text)).toEqual(["der", "Nacht"]);
    expect(parts).toEqual([{ text: "in " }, { gap: 0, repeated: false }, { text: " stillen " }, { gap: 1, repeated: false }]);
  });

  it("has two gaps for a split verb, and one for a word that is sung twice", () => {
    const call = "Ich rufe dich an";
    expect(cutLine(call, [at(call, "rufe"), at(call, "an")]).gaps.map(({ text }) => text)).toEqual(["rufe", "an"]);
    const twice = "Regen, nur Regen";
    const { parts, gaps } = cutLine(twice, [at(twice, "Regen"), at(twice, "Regen", undefined, 4)]);
    expect(gaps).toHaveLength(1);
    expect(parts.at(-1)).toEqual({ gap: 0, repeated: true });
  });
});

describe("typing", () => {
  it.each([
    ["schon", "schön"], ["schoen", "schön"], ["SCHÖN", "schön"], ["strasse", "Straße"], ["Strase", "Straße"], [" die  stadt ", "die Stadt"],
    ["scho\u0308n", "schön"], ["geht's", "geht’s"],
  ])("takes %s for %s", (typed, wanted) => expect(isRight(typed, wanted)).toBe(true));

  it.each([["Statt", "Stadt"], ["", "Stadt"], ["schün", "schön"], ["Stadt", "die Stadt"]])("doesn't take %s for %s", (typed, wanted) =>
    expect(isRight(typed, wanted)).toBe(false));

  const city = { lemma: "Stadt", meanings: ["city (a large town)", "town"], plural: "die Städte", present: null, past: null, perfect: null };
  const stay = { lemma: "bleiben", meanings: ["to stay; to remain"], plural: null, present: "er bleibt", past: "er blieb", perfect: "er ist geblieben" };
  const inLine = { text: "die Stadt", article: "die", word: "Stadt" };
  const verb = { text: "bleibe", article: null, word: "bleibe" };

  it.each([
    ["die stadt", null], ["der Stadt", "ARTICLE"], ["Stadt", "ARTICLE"], ["die Statt", "SPELLING"], ["Stat", "SPELLING"], ["die Städte", "FORM"],
    ["city", "MEANING"], ["the town", "MEANING"], ["die Sonne", "OTHER"], ["x", "OTHER"],
  ])("finds out what is wrong with %s", (typed, mistake) => expect(findMistake(typed, inLine, city)).toBe(mistake));

  it.each([["bleiben", "FORM"], ["geblieben", "FORM"], ["to stay", "MEANING"], ["remain", "MEANING"], ["bleipe", "SPELLING"], ["ist", "OTHER"]])(
    "finds out what is wrong with %s for a verb",
    (typed, mistake) => expect(findMistake(typed, verb, stay)).toBe(mistake),
  );

  it("finds only the article wrong when it stands alone", () => expect(findMistake("den", { text: "der", article: "der", word: null }, city)).toBe("ARTICLE"));

  it("shows which letters are right", () => {
    const shown = (typed: string, wanted: string) => compare(typed, wanted).letters.map(({ letter, right }) => (right ? letter : "_")).join("");
    expect(shown("Statt", "Stadt")).toBe("Sta_t");
    expect(shown("Stat", "Stadt")).toBe("Sta_t");
    expect(shown("Staddt", "Stadt")).toBe("Stadt");
    expect(shown("schn", "schön")).toBe("sch_n");
    expect(shown("shon", "schön")).toBe("s_hön"); // many keyboards have no ö
    expect(shown("", "Stadt")).toBe("_____");
  });

  it("marks the difference only when the answers are close", () => {
    expect(compare("Nackt", "Nacht").close).toBe(true);
    expect(compare("Der Nacht", "Die Nacht").close).toBe(true);
    expect(compare("Sonnenschein", "sagen").close).toBe(false);
    expect(compare("Die Sonne", "Die Nacht").close).toBe(false);
  });
});
