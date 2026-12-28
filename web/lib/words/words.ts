import type { Gender, Word } from "@/lib/songs";

/** Text of a line, with the word it stands for; punctuation has none. */
export type Piece = { text: string; word?: Word };

/**
 * Cuts a line into its words, grouped by the spaces between them. Punctuation stays in its
 * word's group, so the group can be kept on one row: a comma never starts a new one.
 */
export function wordGroups(text: string, words: readonly Word[]): Piece[][] {
  const groups: Piece[][] = [[]];
  const addText = (part: string) =>
    part.split(/\s+/).forEach((bit, i) => {
      if (i > 0) groups.push([]);
      if (bit) groups[groups.length - 1].push({ text: bit });
    });

  let position = 0;
  for (const word of words) {
    if (word.start < position || word.end > text.length) continue;
    addText(text.slice(position, word.start));
    groups[groups.length - 1].push({ text: text.slice(word.start, word.end), word });
    position = word.end;
  }
  addText(text.slice(position));
  return groups.filter((group) => group.length > 0);
}

/** How a gender looks and reads: always the colour together with the marker (the Marker rule). */
export const GENDERS: Record<Gender, { article: string; marker: string; name: string; color: string }> = {
  MASCULINE: { article: "der", marker: "m", name: "masculine", color: "text-gender-der" },
  FEMININE: { article: "die", marker: "f", name: "feminine", color: "text-gender-die" },
  NEUTER: { article: "das", marker: "n", name: "neuter", color: "text-gender-das" },
};

/** Names have a gender but are learned without an article. */
export function articleFor(word: Word): string | null {
  return word.gender && word.pos === "NOUN" ? GENDERS[word.gender].article : null;
}

/** The word to learn: for either half of a split verb, the whole verb. */
export const headword = (word: Word): string => word.separableLemma ?? word.lemma;

export function partnerOf(word: Word, line: readonly Word[]): Word | null {
  return line.find((other) => other.id === word.partnerTokenId) ?? null;
}

const WORD_TYPES: Record<string, string> = {
  NOUN: "Noun",
  PROPER_NOUN: "Name",
  VERB: "Verb",
  ADJECTIVE: "Adjective",
  ADVERB: "Adverb",
  PREPOSITION: "Preposition",
  CONJUNCTION: "Conjunction",
  PRONOUN: "Pronoun",
  DETERMINER: "Determiner",
  NUMERAL: "Number",
  PARTICLE: "Particle",
  INTERJECTION: "Interjection",
  CONTRACTION: "Short form",
};

export const wordTypeLabel = (pos: string | null): string | null => (pos && WORD_TYPES[pos]) || null;
