import { readStored, removeStored, writeStored } from "./storage";

/** GLOSSARY: Guest lookup limit. A nudge to sign up, not a paywall (PRODUCT.md), so the browser counts. */
export const GUEST_LOOKUPS_PER_DAY = 5;

const KEY = "lyricsync.lookups";

const localDay = (now: Date) => `${now.getFullYear()}-${now.getMonth() + 1}-${now.getDate()}`;

/** Learners have no limit, so the count goes with the guest. */
export const forgetLookups = () => removeStored(KEY);

/**
 * Counts a guest's word lookup; false once today's words are used up. A word counts once a
 * day, so opening its card again is free.
 */
export function guestLookUp(word: string, now = new Date()): boolean {
  const day = localDay(now);
  const stored = readStored(KEY) as { day?: unknown; words?: unknown } | null;
  const words: unknown[] = stored?.day === day && Array.isArray(stored.words) ? stored.words : [];
  if (words.includes(word)) return true;
  if (words.length >= GUEST_LOOKUPS_PER_DAY) return false;
  writeStored(KEY, { day, words: [...words, word] });
  return true;
}
