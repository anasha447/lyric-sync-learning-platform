import type { PlayingSong } from "./playing-song";

const KEY = "lyricsync.playing";
/** Longer away than this, and sound would come as a surprise: then the song waits for Play. */
const PLAYS_ON_MS = 15_000;

export type LeftSong = { id: string; slug: string; seconds: number; playing: boolean };

/** Loading a page anew ends every sound. This keeps the song and its moment for the next page in this tab. */
export function keepForReload(current: PlayingSong | null, now = Date.now()): void {
  try {
    if (!current) sessionStorage.removeItem(KEY);
    else {
      const { song, player } = current;
      sessionStorage.setItem(KEY, JSON.stringify({ id: song.id, slug: song.slug, seconds: player.time, playing: player.getState().playing, at: now }));
    }
  } catch {
    // without storage the next page starts without a song
  }
}

/** What played before this page was loaded, once. */
export function takeAfterReload(now = Date.now()): LeftSong | null {
  try {
    const left = JSON.parse(sessionStorage.getItem(KEY) ?? "null");
    sessionStorage.removeItem(KEY);
    if (typeof left?.id !== "string" || typeof left.slug !== "string" || typeof left.seconds !== "number") return null;
    return { id: left.id, slug: left.slug, seconds: left.seconds, playing: left.playing === true && now - left.at < PLAYS_ON_MS };
  } catch {
    return null;
  }
}
