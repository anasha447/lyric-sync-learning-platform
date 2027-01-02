import { readStored, writeStored } from "@/lib/words/storage";
import type { Exercise } from "./reviews";

const KEY = "lyricsync.review-opened";

/** The last round of an exercise: the word it began with, and whether the learner left without doing anything. */
export type Opened = { first: string; untouched: boolean };

const stored = () => (readStored(KEY) ?? {}) as Partial<Record<Exercise, Opened>>;

export function lastOpened(exercise: Exercise): Opened | null {
  const opened = stored()[exercise];
  return typeof opened?.first === "string" ? { first: opened.first, untouched: opened.untouched === true } : null;
}

export const rememberOpened = (exercise: Exercise, opened: Opened) => writeStored(KEY, { ...stored(), [exercise]: opened });

/** Opened again, a round is mixed anew and never begins with the same word. */
export function inNewOrder<T extends { id: string }>(cards: readonly T[], opened: Opened | null, random: () => number = Math.random): T[] {
  const mixed = [...cards];
  if (!opened) return mixed;
  for (let i = mixed.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1));
    [mixed[i], mixed[j]] = [mixed[j], mixed[i]];
  }
  return mixed[0]?.id === opened.first ? [...mixed.slice(1), mixed[0]] : mixed;
}
