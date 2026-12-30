import { readStored, writeStored } from "./storage";

export type Hint = "press-and-hold" | "click-a-word";

// a learner's account keeps them too (use-session.ts), for the next device
const KEY = "lyricsync.hints-seen";

export const seenHints = (): unknown[] => {
  const stored = readStored(KEY);
  return Array.isArray(stored) ? stored : [];
};

export const hintSeen = (hint: Hint): boolean => seenHints().includes(hint);

/** The hint was shown: never show it again. */
export function markHintSeen(hint: Hint): void {
  if (!hintSeen(hint)) writeStored(KEY, [...seenHints(), hint]);
}
