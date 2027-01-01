/*
 * The word a guest wanted when they had to sign in: to look it up, or to save it. Its card opens
 * again afterwards. In sessionStorage, because Continue with Google leaves the page in between.
 */
const KEY = "lyricsync.word-after-login";

type Wanted = { tokenId: string; save: boolean };

export const wordAfterLogin = {
  keep(wanted: Wanted): void {
    try {
      sessionStorage.setItem(KEY, JSON.stringify(wanted));
    } catch {
      // then the card doesn't open again
    }
  },
  /** Returns it once. */
  take(): Wanted | null {
    try {
      const wanted = sessionStorage.getItem(KEY);
      sessionStorage.removeItem(KEY);
      return JSON.parse(wanted ?? "null") as Wanted | null;
    } catch {
      return null;
    }
  },
};
