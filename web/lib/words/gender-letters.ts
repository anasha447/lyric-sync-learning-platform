import { useSyncExternalStore } from "react";
import { readStored, writeStored } from "./storage";

// moves to the learner's account on sign-up (FE-5.6)
const KEY = "lyricsync.gender-letters";

const listeners = new Set<() => void>();
const subscribe = (listener: () => void) => {
  listeners.add(listener);
  return () => void listeners.delete(listener);
};
const shown = () => readStored(KEY) === true;

const toggle = () => {
  writeStored(KEY, !shown());
  for (const listener of listeners) listener();
};

/** Whether nouns show m, f or n, for learners who can't tell the colours apart (DESIGN.md → The Marker Rule). */
export function useGenderLetters() {
  return [useSyncExternalStore(subscribe, shown, () => false), toggle] as const;
}
