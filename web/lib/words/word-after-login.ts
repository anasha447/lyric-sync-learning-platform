/*
 * The word a guest wanted when the lookup limit stopped them. The card opens again after signing in.
 * In sessionStorage, because Continue with Google leaves the page in between.
 */
const KEY = "lyricsync.word-after-login";

export const wordAfterLogin = {
  keep(tokenId: string): void {
    try {
      sessionStorage.setItem(KEY, tokenId);
    } catch {
      // then the card doesn't open again
    }
  },
  /** Returns it once. */
  take(): string | null {
    try {
      const tokenId = sessionStorage.getItem(KEY);
      sessionStorage.removeItem(KEY);
      return tokenId;
    } catch {
      return null;
    }
  },
};
