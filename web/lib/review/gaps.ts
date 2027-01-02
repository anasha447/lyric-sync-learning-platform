type Range = { start: number; end: number };
export type Place = Range & { article: Range | null };

/** What is typed into one gap: a word, its article, or both. */
export type Gap = { text: string; article: string | null; word: string | null };
export type GapPart = { text: string } | { gap: number; /** The same word again: it isn't typed twice. */ repeated: boolean };

/** Cuts a line where its word stands. An article right before its noun is in the same gap. */
export function cutLine(line: string, places: readonly Place[]): { parts: GapPart[]; gaps: Gap[] } {
  const ranges: (Range & Gap)[] = [];
  for (const { start, end, article } of [...places].sort((a, b) => a.start - b.start)) {
    const word = line.slice(start, end);
    if (!article || ranges.some((range) => range.start === article.start)) ranges.push({ start, end, text: word, article: null, word });
    else if (line.slice(article.end, start).trim() === "")
      ranges.push({ start: article.start, end, text: line.slice(article.start, end), article: line.slice(article.start, article.end), word });
    else {
      const text = line.slice(article.start, article.end);
      ranges.push({ start: article.start, end: article.end, text, article: text, word: null }, { start, end, text: word, article: null, word });
    }
  }
  const parts: GapPart[] = [];
  const gaps: Gap[] = [];
  let position = 0;
  for (const { start, end, text, article, word } of ranges.sort((a, b) => a.start - b.start)) {
    if (start < position || end > line.length) continue;
    if (start > position) parts.push({ text: line.slice(position, start) });
    const same = gaps.findIndex((gap) => isSame(gap.text, text));
    if (same < 0) gaps.push({ text, article, word });
    parts.push({ gap: same < 0 ? gaps.length - 1 : same, repeated: same >= 0 });
    position = end;
  }
  if (position < line.length) parts.push({ text: line.slice(position) });
  return { parts, gaps };
}

const isSame = (a: string, b: string) => a.toLocaleLowerCase("de") === b.toLocaleLowerCase("de");

const SPELLINGS: Record<string, string> = { ä: "(?:ä|ae|a)", ö: "(?:ö|oe|o)", ü: "(?:ü|ue|u)", ß: "(?:ß|ss|s)", "’": "['’]", "'": "['’]" };

/** Many keyboards have no German letters: "schon" is right for "schön". Capitals don't matter. */
export function isRight(typed: string, wanted: string): boolean {
  const pattern = [...wanted.normalize("NFC").toLocaleLowerCase("de").trim()]
    .map((letter) => SPELLINGS[letter] ?? (/\s/.test(letter) ? "\\s+" : letter.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")))
    .join("");
  return new RegExp(`^${pattern}$`, "u").test(typed.normalize("NFC").toLocaleLowerCase("de").trim());
}

export type Check = "right" | "article" | "wrong";

/** "article": the noun is right, only der, die or das isn't, or it is missing. */
export function checkGap(typed: string, { text, article, word }: Gap): Check {
  if (isRight(typed, text)) return "right";
  if (article && word && isRight(typed.trim().replace(/^(der|die|das|den|dem|des|ein|eine|einen|einem|einer|eines)\s+/i, ""), word)) return "article";
  return article && !word ? "article" : "wrong";
}

/** "d… S…" */
export const firstLetters = ({ text }: Gap): string =>
  text
    .split(/\s+/)
    .map((word) => `${word[0]}…`)
    .join(" ");
