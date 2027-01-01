import type { PublicSong, SongSummary } from "./songs";
import { readStored, writeStored } from "./words/storage";

/** A song somebody started but didn't finish (docs/PROJECT_SPEC.md → Continue listening). */
export type StartedSong = { song: SongSummary; seconds: number; playedAt: string };

/** What a guest's browser keeps. For a learner the backend does, by the same rules. */
export type GuestSongs = {
  /** The last played first. */
  started: StartedSong[];
  /** Taken out by hand; they may come back a day later. */
  removed: { entry: StartedSong; at: string }[];
  completed: string[];
};

export const GUEST_SONGS_KEY = "lyricsync.guest-songs";
export const GUEST_SONGS_CHANGED = "lyricsync:guest-songs";
const AT_MOST = 10;
const STAYS_AWAY_MS = 24 * 60 * 60_000;
const NOTHING: GuestSongs = { started: [], removed: [], completed: [] };

const without = (songs: StartedSong[], id: string) => songs.filter(({ song }) => song.id !== id);

export function played(kept: GuestSongs, song: SongSummary, seconds: number, now: Date): GuestSongs {
  const removed = kept.removed.filter(({ at }) => now.getTime() - Date.parse(at) < STAYS_AWAY_MS);
  if (kept.completed.includes(song.id) || removed.some(({ entry }) => entry.song.id === song.id)) return { ...kept, removed };
  const entry = { song, seconds: Math.floor(seconds), playedAt: now.toISOString() };
  return { ...kept, removed, started: [entry, ...without(kept.started, song.id)].slice(0, AT_MOST) };
}

export function completed(kept: GuestSongs, id: string): GuestSongs {
  return { ...kept, started: without(kept.started, id), completed: [...new Set([...kept.completed, id])] };
}

export function removed(kept: GuestSongs, id: string, now: Date): GuestSongs {
  const entry = kept.started.find(({ song }) => song.id === id);
  if (!entry) return kept;
  return { ...kept, started: without(kept.started, id), removed: [{ entry, at: now.toISOString() }, ...kept.removed] };
}

/** "Undo": back to its old place. */
export function restored(kept: GuestSongs, id: string): GuestSongs {
  const entry = kept.removed.find((other) => other.entry.song.id === id)?.entry;
  if (!entry) return kept;
  return {
    ...kept,
    removed: kept.removed.filter((other) => other.entry.song.id !== id),
    started: lastPlayedFirst([...without(kept.started, id), entry]).slice(0, AT_MOST),
  };
}

export const lastPlayedFirst = (songs: StartedSong[]) => [...songs].sort((a, b) => Date.parse(b.playedAt) - Date.parse(a.playedAt));

/** Anything can be in the storage: what isn't a song is left out. */
export function parseGuestSongs(value: unknown): GuestSongs {
  const kept = value as Partial<GuestSongs> | null;
  if (typeof kept !== "object" || kept === null) return NOTHING;
  const list = <T>(from: T[] | undefined, valid: (item: T) => boolean) => (Array.isArray(from) ? from.filter(valid) : []);
  return {
    started: list(kept.started, isStarted),
    removed: list(kept.removed, (item) => isStarted(item?.entry) && !Number.isNaN(Date.parse(item.at))),
    completed: list(kept.completed, (id) => typeof id === "string"),
  };
}

function isStarted(entry: StartedSong | undefined): boolean {
  const song = entry?.song;
  return (
    typeof song?.id === "string" &&
    typeof song.slug === "string" &&
    typeof song.title === "string" &&
    typeof song.durationMs === "number" &&
    typeof entry?.seconds === "number" &&
    entry.seconds >= 0 &&
    !Number.isNaN(Date.parse(entry.playedAt))
  );
}

export const readGuestSongs = (): GuestSongs => parseGuestSongs(readStored(GUEST_SONGS_KEY));

export function changeGuestSongs(change: (kept: GuestSongs) => GuestSongs): void {
  writeStored(GUEST_SONGS_KEY, change(readGuestSongs()));
  window.dispatchEvent(new Event(GUEST_SONGS_CHANGED));
}

export const summaryOf = ({ id, slug, title, artist, level, durationMs }: PublicSong): SongSummary => ({ id, slug, title, artist, level, durationMs });

/** The address of a song that goes on where somebody stopped. */
export const continueAt = ({ song, seconds }: StartedSong) => `/songs/${song.slug}#at=${Math.floor(seconds)}`;

/** The place in the address, in seconds. */
export function placeIn(hash: string): number | null {
  const match = /^#at=(\d{1,5})$/.exec(hash);
  return match ? Number(match[1]) : null;
}

/** The sung line somebody heard last; before the first one, the first. */
export function lineAt<T extends { startMs: number; instrumental: boolean }>(lines: readonly T[], seconds: number): T | undefined {
  const sung = lines.filter((line) => !line.instrumental);
  return sung.findLast((line) => line.startMs <= seconds * 1000) ?? sung[0];
}
