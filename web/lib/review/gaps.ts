import { withoutNotes } from "./short-meaning";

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

/** GLOSSARY: Mistake, as the server remembers it. What was typed is never sent. */
export type Mistake = "SPELLING" | "ARTICLE" | "FORM" | "MEANING" | "OTHER";
export type KnownForms = { lemma: string; meanings: readonly string[]; plural: string | null; present: string | null; past: string | null; perfect: string | null };

const ARTICLE = /^(der|die|das|den|dem|des|ein|eine|einen|einem|einer|eines)\s+/i;
const NOT_THE_WORD = ["der", "die", "das", "er", "es", "sich", "hat", "ist"];

const formsOf = ({ lemma, plural, present, past, perfect }: KnownForms) =>
  [lemma, plural, present, past, perfect].flatMap((form) => form?.split(/[\s,/]+/) ?? []).filter((form) => form && !NOT_THE_WORD.includes(form));

const bareEnglish = (text: string) =>
  text
    .toLowerCase()
    .trim()
    .replace(/^(to|the|an?) /, "");

/** What is wrong with an answer, so that the hint can fit it. Null if it is right. */
export function findMistake(typed: string, { text, article, word }: Gap, known: KnownForms): Mistake | null {
  if (isRight(typed, text)) return null;
  if (!word) return "ARTICLE";
  const bare = typed.trim().replace(ARTICLE, "");
  if (article && isRight(bare, word)) return "ARTICLE";
  if (known.meanings.flatMap((meaning) => withoutNotes(meaning).split(/[;,]/)).some((meaning) => bareEnglish(meaning) === bareEnglish(typed))) return "MEANING";
  if (formsOf(known).some((form) => isRight(bare, form))) return "FORM";
  return compare(bare, word).changes <= (word.length > 6 ? 2 : 1) ? "SPELLING" : "OTHER";
}

const baseLetter = (letter: string) => letter.normalize("NFD")[0];

/** Lines up what was typed with the answer: which letters of the answer are there, and how many changes lie between them.
 * Only a close answer is worth marking: "Sonnenschein" for "sagen" has three right letters by chance. */
export function compare(typed: string, wanted: string): { letters: { letter: string; right: boolean }[]; changes: number; close: boolean } {
  const plain = (text: string) => [...text.normalize("NFC").toLocaleLowerCase("de").trim()].map(baseLetter);
  const from = plain(typed);
  const shown = [...wanted.normalize("NFC")];
  const to = plain(shown.join(""));
  const changes = [[0, ...to.map((_, i) => i + 1)]];
  from.forEach((letter, i) => {
    const row = [i + 1];
    to.forEach((other, j) => row.push(Math.min(changes[i][j + 1] + 1, row[j] + 1, changes[i][j] + (letter === other ? 0 : 1))));
    changes.push(row);
  });
  const right = to.map(() => false);
  for (let i = from.length, j = to.length; i > 0 && j > 0; ) {
    const same = from[i - 1] === to[j - 1];
    if (changes[i][j] === changes[i - 1][j - 1] + (same ? 0 : 1)) {
      right[--j] = same;
      i--;
    } else if (changes[i][j] === changes[i - 1][j] + 1) i--;
    else j--;
  }
  const apart = changes[from.length][to.length];
  return { letters: shown.map((letter, i) => ({ letter, right: right[i] })), changes: apart, close: apart * 2 < to.length };
}
