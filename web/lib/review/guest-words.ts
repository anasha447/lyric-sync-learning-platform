import type { PublicSong, Word } from "@/lib/songs";
import { readGuestSongs } from "@/lib/started-songs";
import { readStored, writeStored } from "@/lib/words/storage";
import { headword } from "@/lib/words/words";
import type { Exercise, ReviewCard } from "./reviews";

/** GLOSSARY: Guest. An invitation to sign up, not a wall, so the browser counts (docs/PROJECT_SPEC.md → Guests). */
export const FREE_A_DAY = 2;
const SONGS_AT_ONCE = 3;
const HEARD_KEY = "lyricsync.heard-songs";
const DAY_KEY = "lyricsync.guest-review";

type Pick = { slug: string; tokenId: string; /** Its dictionary form, so that the other exercise takes other words. */ word?: string };
/** Today's words of an exercise, and those already answered. */
export type GuestDay = { picks: Pick[]; answered: string[] };
const NOTHING: GuestDay = { picks: [], answered: [] };

const localDay = (now: Date) => `${now.getFullYear()}-${now.getMonth() + 1}-${now.getDate()}`;
const strings = (value: unknown): string[] => (Array.isArray(value) ? value.filter((item) => typeof item === "string") : []);

/** The songs somebody played for ten seconds or more, the last one first; also those they finished. */
export function heardSongs(): string[] {
  return [...new Set([...strings(readStored(HEARD_KEY)), ...readGuestSongs().started.map(({ song }) => song.slug)])].slice(0, SONGS_AT_ONCE);
}

export const rememberHeard = (slug: string) =>
  writeStored(HEARD_KEY, [slug, ...strings(readStored(HEARD_KEY)).filter((other) => other !== slug)].slice(0, SONGS_AT_ONCE));

function stored(now: Date): Partial<Record<Exercise, unknown>> & { day?: unknown } {
  const value = readStored(DAY_KEY) as { day?: unknown } | null;
  return value?.day === localDay(now) ? value : {};
}

export function guestDay(exercise: Exercise, now = new Date()): GuestDay {
  const value = stored(now)[exercise] as Partial<GuestDay> | undefined;
  const picks = Array.isArray(value?.picks) ? value.picks.filter((pick) => typeof pick?.slug === "string" && typeof pick.tokenId === "string") : [];
  return value ? { picks, answered: strings(value.answered) } : NOTHING;
}

export function changeGuestDay(exercise: Exercise, change: (day: GuestDay) => GuestDay, now = new Date()): void {
  writeStored(DAY_KEY, { ...stored(now), day: localDay(now), [exercise]: change(guestDay(exercise, now)) });
}

const WORTH_LEARNING = ["NOUN", "VERB", "ADJECTIVE"];
const HELPERS = ["sein", "haben", "werden"];
const ARTICLES = ["der", "die", "das", "den", "dem", "des"];
const BEFORE_A_NOUN = ["ADJECTIVE", "ADVERB", "NUMERAL"];

const worthLearning = (word: Word) => WORTH_LEARNING.includes(word.pos ?? "") && word.meanings.length > 0 && !HELPERS.includes(headword(word));

/** Random words, each once. The songs take turns. @param without words of today's other exercise */
export function pickWords(songs: readonly PublicSong[], count: number, without: readonly string[] = [], random: () => number = Math.random): Pick[] {
  const candidates = songs.map(({ slug, lines }) => ({ slug, words: lines.flatMap(({ tokens }) => tokens).filter(worthLearning) }));
  const taken = new Set(without);
  const picks: Pick[] = [];
  for (let found = true; found && picks.length < count; ) {
    found = false;
    for (const { slug, words } of candidates) {
      const left = words.filter((word) => !taken.has(headword(word)));
      if (left.length === 0 || picks.length >= count) continue;
      const word = left[Math.floor(random() * left.length)];
      taken.add(headword(word));
      picks.push({ slug, tokenId: word.id, word: headword(word) });
      found = true;
    }
  }
  return picks;
}

/** One word that wasn't answered makes room for another one of its song. Without another one they stay. */
export function exchangeOne(songs: readonly PublicSong[], { picks, answered }: GuestDay, without: readonly string[], random: () => number = Math.random): Pick[] {
  const waiting = picks.filter(({ tokenId }) => !answered.includes(tokenId));
  const old = waiting[Math.floor(random() * waiting.length)];
  const known = [...without, ...picks.flatMap(({ word }) => word ?? [])];
  const [other] = old ? pickWords(songs.filter(({ slug }) => slug === old.slug), 1, known, random) : [];
  return other ? picks.map((pick) => (pick === old ? other : pick)) : picks;
}

/** The same card the backend makes for a learner. Null if the song doesn't have this word any more. */
export function cardOf(song: PublicSong, tokenId: string): ReviewCard | null {
  const line = song.lines.find(({ tokens }) => tokens.some(({ id }) => id === tokenId));
  const word = line?.tokens.find(({ id }) => id === tokenId);
  if (!line || !word) return null;
  const places = line.tokens.filter((other) => other.pos === word.pos && headword(other) === headword(word));
  return {
    id: word.id,
    lemma: headword(word),
    partOfSpeech: word.pos ?? "",
    gender: word.gender,
    meanings: word.meanings,
    plural: word.plural,
    present: word.present,
    past: word.past,
    perfect: word.perfect,
    line: {
      songSlug: song.slug,
      songTitle: song.title,
      text: line.text,
      translation: line.translation,
      audioUrl: song.audioUrl,
      startMs: line.startMs,
      endMs: line.endMs,
      words: places.map((place) => ({ start: place.start, end: place.end, article: articleBefore(place, line.tokens) })),
    },
  };
}

/** The der, die or das of a noun, also with adjectives in between. */
function articleBefore(noun: Word, tokens: readonly Word[]): { start: number; end: number } | null {
  if (noun.pos !== "NOUN") return null;
  const before = tokens.filter(({ end }) => end <= noun.start).toReversed();
  const nearest = before.find(({ pos }) => !BEFORE_A_NOUN.includes(pos ?? ""));
  return nearest && ARTICLES.includes(nearest.text.toLowerCase()) ? { start: nearest.start, end: nearest.end } : null;
}
