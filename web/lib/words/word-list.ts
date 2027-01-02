import { infiniteQueryOptions, keepPreviousData } from "@tanstack/react-query";
import { getJson } from "@/lib/api";
import { LEARNER } from "@/lib/auth/use-session";
import type { Gender } from "@/lib/songs";
import { GENDERS } from "./words";

/** A place in a line's text; `end` is exclusive. */
type Place = { start: number; end: number };

/** The line a saved word was heard in, with what is needed to play it. */
export type HeardIn = {
  songSlug: string;
  songTitle: string;
  text: string;
  translation: string | null;
  audioUrl: string;
  startMs: number;
  endMs: number;
  /** Where the word stands: twice for a split verb, and nowhere if a new analysis lost it. */
  words: Place[];
};

/** GLOSSARY: Saved word, as GET /api/vocab lists it. */
export type SavedWord = {
  id: string;
  lemma: string;
  partOfSpeech: string;
  gender: Gender | null;
  meanings: string[];
  plural: string | null;
  present: string | null;
  past: string | null;
  perfect: string | null;
  /** In how many lines it was heard. */
  sightings: number;
  /** Null when its song isn't in the library now. */
  heardIn: HeardIn | null;
};

export type WordPage = { items: SavedWord[]; page: number; totalItems: number; totalPages: number };

export const KINDS = [
  { value: "der", label: "der", color: GENDERS.MASCULINE.color },
  { value: "die", label: "die", color: GENDERS.FEMININE.color },
  { value: "das", label: "das", color: GENDERS.NEUTER.color },
  { value: "verb", label: "Verbs", color: undefined },
  { value: "other", label: "Other", color: undefined },
] as const;
export type Kind = (typeof KINDS)[number]["value"];

export const WORD_ORDERS = [
  { value: "newest", label: "Newest" },
  { value: "oldest", label: "Oldest" },
  { value: "most-heard", label: "Most heard" },
] as const;
export type WordOrder = (typeof WORD_ORDERS)[number]["value"];

/** What somebody looks for in the list. */
export type WordChoice = { text: string; kind: Kind | undefined; sort: WordOrder };

export const MAX_SEARCH = 80;

/** The choice an address asks for; what we don't know is left out. */
export function wordChoiceIn(params: Pick<URLSearchParams, "get">): WordChoice {
  return {
    text: (params.get("q") ?? "").trim().slice(0, MAX_SEARCH),
    kind: KINDS.find(({ value }) => value === params.get("kind"))?.value,
    sort: WORD_ORDERS.find(({ value }) => value === params.get("sort"))?.value ?? "newest",
  };
}

/** Only what differs from the whole list, the newest first. */
function asParams({ text, kind, sort }: WordChoice): URLSearchParams {
  const params = new URLSearchParams();
  if (text) params.set("q", text);
  if (kind) params.set("kind", kind);
  if (sort !== "newest") params.set("sort", sort);
  return params;
}

export function wordsAddress(choice: WordChoice): string {
  const params = asParams(choice).toString();
  return params ? `/vocabulary?${params}` : "/vocabulary";
}

export const WORD_LIST = [...LEARNER, "words"] as const;

/** The learner's words, a page at a time. The last list stays until the next one is there. */
export const wordListQuery = (choice: WordChoice) =>
  infiniteQueryOptions({
    queryKey: [...WORD_LIST, choice.text, choice.kind ?? "all", choice.sort] as const,
    queryFn: ({ pageParam, signal }) => {
      const params = asParams(choice);
      params.set("page", String(pageParam));
      return getJson<WordPage>(`/api/vocab?${params}`, { signal });
    },
    initialPageParam: 0,
    getNextPageParam: (last) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined),
    placeholderData: keepPreviousData,
  });

/** The words of all loaded pages, without those taken out a moment ago. A word can come twice when the list moved meanwhile. */
export const wordsOf = (pages: readonly WordPage[] | undefined, gone: readonly string[]): SavedWord[] =>
  [...new Map(pages?.flatMap(({ items }) => items).map((word) => [word.id, word])).values()].filter(({ id }) => !gone.includes(id));

/** "die Stadt"; names and other words have no article. */
export const fullName = (word: Pick<SavedWord, "lemma" | "partOfSpeech" | "gender">): string => {
  const article = articleOf(word);
  return article ? `${article} ${word.lemma}` : word.lemma;
};

export const articleOf = ({ partOfSpeech, gender }: Pick<SavedWord, "partOfSpeech" | "gender">): string | null =>
  gender && partOfSpeech === "NOUN" ? GENDERS[gender].article : null;

/** A line cut where the word stands in it. */
export function markedParts(text: string, places: readonly Place[]): { text: string; marked: boolean }[] {
  const parts: { text: string; marked: boolean }[] = [];
  let position = 0;
  for (const { start, end } of [...places].sort((a, b) => a.start - b.start)) {
    if (start < position || end > text.length) continue;
    if (start > position) parts.push({ text: text.slice(position, start), marked: false });
    parts.push({ text: text.slice(start, end), marked: true });
    position = end;
  }
  if (position < text.length) parts.push({ text: text.slice(position), marked: false });
  return parts;
}
