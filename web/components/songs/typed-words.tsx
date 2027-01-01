"use client";

import { useEffect, useState } from "react";
import { useMediaQuery } from "@/lib/use-media-query";

const TYPE_MS = 90;
const DELETE_MS = 45;
const READ_MS = 2_500;
const NEXT_MS = 350;

/** Words that are typed and deleted, one after the other. With reduced motion they stand side by side. */
export function TypedWords({ words }: { words: readonly string[] }) {
  const still = useMediaQuery("(prefers-reduced-motion: reduce)");
  const [{ word, letters, deleting }, setState] = useState({ word: 0, letters: 0, deleting: false });
  const text = words[word];

  useEffect(() => {
    if (still) return;
    const whole = letters === text.length;
    const wait = deleting ? (letters === 0 ? NEXT_MS : DELETE_MS) : whole ? READ_MS : TYPE_MS;
    const timer = setTimeout(() => {
      if (!deleting) setState({ word, letters: whole ? letters : letters + 1, deleting: whole });
      else if (letters > 0) setState({ word, letters: letters - 1, deleting: true });
      else setState({ word: (word + 1) % words.length, letters: 0, deleting: false });
    }, wait);
    return () => clearTimeout(timer);
  }, [deleting, letters, still, text, word, words.length]);

  return still ? `${words.slice(0, -1).join(", ")} or ${words.at(-1)}` : text.slice(0, letters);
}
