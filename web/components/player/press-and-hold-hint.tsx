"use client";

import { Hand } from "lucide-react";
import { AnimatePresence, motion } from "motion/react";
import { useEffect, useState, useSyncExternalStore } from "react";
import { duration, ease, springSoft } from "@/lib/motion";
import { useMediaQuery } from "@/lib/player/use-player-controls";
import { hintSeen, markHintSeen } from "@/lib/words/hints";

/** DESIGN.md → Toasts → Hint. */
const HINT_MS = 7_000;

const neverChanges = () => () => {};

/** Tells touch users once how to look up a word: until they dismiss it or do it. */
export function PressAndHoldHint() {
  const touch = useMediaQuery("(pointer: coarse)");
  const seen = useSyncExternalStore(neverChanges, () => hintSeen("press-and-hold"), () => true);
  const [over, setOver] = useState(false);
  const visible = touch && !seen && !over;

  useEffect(() => {
    if (!visible) return;
    const timer = setTimeout(() => setOver(true), HINT_MS);
    return () => clearTimeout(timer);
  }, [visible]);

  return (
    <div role="status">
      <AnimatePresence>
        {visible && (
          <motion.button
            type="button"
            onClick={() => {
              markHintSeen("press-and-hold");
              setOver(true);
            }}
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0, transition: springSoft }}
            exit={{ opacity: 0, transition: { duration: duration.exit, ease: ease.in } }}
            className="pointer-events-auto flex min-h-11 items-center gap-3 rounded-md border border-hairline bg-plum px-4 py-3 text-left text-label text-ink shadow-overlay"
          >
            <Hand size={20} strokeWidth={1.5} aria-hidden className="shrink-0 text-violet-light" />
            Press and hold a word to see what it means.
            <span className="sr-only"> Dismiss</span>
          </motion.button>
        )}
      </AnimatePresence>
    </div>
  );
}
