"use client";

import { Hand, MousePointerClick } from "lucide-react";
import { AnimatePresence, motion } from "motion/react";
import { useEffect, useState } from "react";
import { sendJson } from "@/lib/api";
import { mayBeSignedIn } from "@/lib/auth/guest";
import { duration, ease, springSoft } from "@/lib/motion";
import { hintSeen, markHintSeen, type Hint } from "@/lib/words/hints";

/** DESIGN.md → Toasts → Hint. */
const HINT_MS = 7_000;

const HINTS = {
  "press-and-hold": { icon: Hand, text: "Press and hold a word to see what it means." },
  "click-a-word": { icon: MousePointerClick, text: "Click a word to see what it means." },
} as const;

/**
 * Tells people how to look up a word, in the way of their device and only once: showing it counts
 * as seen. It leaves after 7 s, when it's dismissed, or when they have looked up a word.
 * Render it only in the browser: it asks the device right away.
 */
export function WordHint({ lookedUp }: { lookedUp: boolean }) {
  const [hint] = useState<Hint>(() => (window.matchMedia("(pointer: coarse)").matches ? "press-and-hold" : "click-a-word"));
  const [visible, setVisible] = useState(() => !hintSeen(hint));
  if (visible && lookedUp) setVisible(false);
  const { icon: Icon, text } = HINTS[hint];

  useEffect(() => {
    if (!visible) return;
    markHintSeen(hint);
    // for the learner's other devices; without it, the hint shows there once more
    if (mayBeSignedIn()) sendJson("PATCH", "/api/me/learner", { hintsSeen: [hint] }).catch(() => {});
    const timer = setTimeout(() => setVisible(false), HINT_MS);
    return () => clearTimeout(timer);
  }, [visible, hint]);

  return (
    <div role="status">
      <AnimatePresence>
        {visible && (
          <motion.button
            type="button"
            onClick={() => setVisible(false)}
            initial={{ opacity: 0, y: 8 }}
            animate={{ opacity: 1, y: 0, transition: springSoft }}
            exit={{ opacity: 0, transition: { duration: duration.exit, ease: ease.in } }}
            className="pointer-events-auto flex min-h-11 items-center gap-3 rounded-md border border-hairline bg-plum px-4 py-3 text-left text-label text-ink shadow-overlay"
          >
            <Icon size={20} strokeWidth={1.5} aria-hidden className="shrink-0 text-violet-light" />
            {text}
            <span className="sr-only"> Dismiss</span>
          </motion.button>
        )}
      </AnimatePresence>
    </div>
  );
}
