import { describe, expect, it } from "vitest";
import { checkGap, cutLine, firstLetters, isRight } from "./gaps";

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

  it("says when only the article is wrong or missing", () => {
    const gap = { text: "die Stadt", article: "die", word: "Stadt" };
    expect(checkGap("die stadt", gap)).toBe("right");
    expect(checkGap("der Stadt", gap)).toBe("article");
    expect(checkGap("Stadt", gap)).toBe("article");
    expect(checkGap("die Statt", gap)).toBe("wrong");
    expect(checkGap("den", { text: "der", article: "der", word: null })).toBe("article");
    expect(firstLetters(gap)).toBe("d… S…");
  });
});
