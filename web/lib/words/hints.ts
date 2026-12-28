import { readStored, writeStored } from "./storage";

export type Hint = "press-and-hold";

// moves to the learner's account on sign-up (FE-5.6)
const KEY = "lyricsync.hints-seen";

const seenHints = (): unknown[] => {
  const stored = readStored(KEY);
  return Array.isArray(stored) ? stored : [];
};

export const hintSeen = (hint: Hint): boolean => seenHints().includes(hint);

/** The person dismissed the hint or did what it teaches: never show it again. */
export function markHintSeen(hint: Hint): void {
  if (!hintSeen(hint)) writeStored(KEY, [...seenHints(), hint]);
}
