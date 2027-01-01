import { seenHints } from "@/lib/words/hints";
import { forgetLookups } from "@/lib/words/lookup-limit";
import { changeGuestSongs, readGuestSongs } from "@/lib/started-songs";
import { readStored, removeStored, writeStored } from "@/lib/words/storage";

/*
 * The tokens are in httpOnly cookies, which no script can read. So the browser remembers that
 * somebody signed in here; without it, every guest's visit would start with a refused request.
 */
const SIGNED_IN = "lyricsync.signed-in";
const TO_SEND = "lyricsync.guest-answers";

export type GuestAnswers = {
  displayName?: string;
  hintsSeen: unknown[];
  timezone: string;
  completedSongs: string[];
  startedSongs: { songId: string; positionMs: number; playedAt: string }[];
};

/** Call it right before leaving for Google, too: the answer comes back as a new page. */
export function rememberSignIn({ displayName }: { displayName?: string } = {}): void {
  const name = displayName?.trim();
  writeStored(TO_SEND, name ? { displayName: name } : {});
  writeStored(SIGNED_IN, true);
}

export const mayBeSignedIn = (): boolean => readStored(SIGNED_IN) === true;

export function forgetSignIn(): void {
  removeStored(SIGNED_IN);
  removeStored(TO_SEND);
}

/** GLOSSARY: Guest. What they chose without an account; the backend takes it over once. */
export const guestAnswers = {
  waiting(): GuestAnswers | null {
    const stored = readStored(TO_SEND) as { displayName?: string } | null;
    if (!stored) return null;
    const { started, completed } = readGuestSongs();
    return {
      ...stored,
      hintsSeen: seenHints(),
      timezone: Intl.DateTimeFormat().resolvedOptions().timeZone,
      completedSongs: completed,
      startedSongs: started.map(({ song, seconds, playedAt }) => ({ songId: song.id, positionMs: seconds * 1000, playedAt })),
    };
  },
  sent(): void {
    removeStored(TO_SEND);
    forgetLookups();
    changeGuestSongs(() => ({ started: [], removed: [], completed: [] }));
  },
};
