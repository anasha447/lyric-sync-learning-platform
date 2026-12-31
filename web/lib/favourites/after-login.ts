import type { SongSummary } from "@/lib/songs";

/*
 * The song a guest wanted to keep. It is added once they are signed in.
 * In sessionStorage, because Continue with Google leaves the page in between.
 */
const KEY = "lyricsync.favourite-after-login";

export const favouriteAfterLogin = {
  keep({ id, slug, title, artist, level, durationMs }: SongSummary): void {
    try {
      sessionStorage.setItem(KEY, JSON.stringify({ id, slug, title, artist, level, durationMs }));
    } catch {
      // then they press the heart again
    }
  },
  /** Returns it once. */
  take(): SongSummary | null {
    try {
      const song = sessionStorage.getItem(KEY);
      sessionStorage.removeItem(KEY);
      return JSON.parse(song ?? "null") as SongSummary | null;
    } catch {
      return null;
    }
  },
};
