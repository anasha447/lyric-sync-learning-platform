import { LEVELS, type Level } from "./songs";
import { readStored, writeStored } from "./words/storage";

/** The song a learner can go on with (DESIGN.md → Home → Continue listening). Only this browser knows it. */
export type LastSong = { slug: string; title: string; level: Level; seconds: number; duration: number };

export const LAST_SONG_KEY = "lyricsync.last-song";

/** Added to a song's address: go on where the learner stopped. */
export const CONTINUE_HASH = "#continue";

// before that the learner only looked in; after that there is nothing left to go on with
const FROM_SECONDS = 5;
const NEARLY_OVER_SECONDS = 5;

export function rememberSong(song: Pick<LastSong, "slug" | "title" | "level">, seconds: number, duration: number): void {
  if (seconds < FROM_SECONDS) return;
  if (seconds >= duration - NEARLY_OVER_SECONDS) {
    forgetSong(song.slug);
    return;
  }
  const { slug, title, level } = song;
  writeStored(LAST_SONG_KEY, { slug, title, level, seconds: Math.floor(seconds), duration });
}

export function forgetSong(slug: string): void {
  if (readLastSong()?.slug === slug) writeStored(LAST_SONG_KEY, null);
}

export const readLastSong = (): LastSong | null => check(readStored(LAST_SONG_KEY));

export function parseLastSong(raw: string | null): LastSong | null {
  try {
    return check(JSON.parse(raw ?? "null"));
  } catch {
    return null;
  }
}

function check(value: unknown): LastSong | null {
  const song = value as Partial<LastSong> | null;
  const valid =
    typeof song?.slug === "string" &&
    typeof song.title === "string" &&
    LEVELS.includes(song.level as Level) &&
    typeof song.seconds === "number" &&
    typeof song.duration === "number" &&
    song.seconds >= 0 &&
    song.seconds < song.duration;
  return valid ? (song as LastSong) : null;
}
