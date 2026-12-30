"use client";

import { useEffect, useState, useSyncExternalStore, type FocusEvent, type PointerEvent } from "react";
import { readStored, writeStored } from "@/lib/words/storage";

const KEY = "lyricsync.sidebar-pinned";
const CHANGED = "lyricsync:sidebar";

const subscribe = (changed: () => void) => {
  window.addEventListener(CHANGED, changed);
  return () => window.removeEventListener(CHANGED, changed);
};

/** What only the open sidebar shows. It stays in the page, so screen readers always hear it. */
export const whenOpen =
  "opacity-0 transition-opacity duration-(--duration-instant) group-data-open/sidebar:opacity-100 group-data-open/sidebar:duration-(--duration-standard)";

/**
 * The sidebar is closed until the mouse or the keyboard is in it; then it opens over the page.
 * Pinned, it stays open and the page makes room (globals.css → --sidebar-space).
 */
export function useSidebar() {
  const pinned = useSyncExternalStore(subscribe, () => readStored(KEY) === true, () => false);
  const [inside, setInside] = useState(false);

  useEffect(() => {
    document.documentElement.toggleAttribute("data-sidebar-pinned", pinned);
  }, [pinned]);

  return {
    open: pinned || inside,
    pinned,
    togglePin: () => {
      writeStored(KEY, !pinned);
      window.dispatchEvent(new Event(CHANGED));
    },
    handlers: {
      // a finger has no hover: a tap on an icon goes to its page
      // over, not enter: the mouse may have come in before the page listened
      onPointerOver: (event: PointerEvent) => event.pointerType === "mouse" && setInside(true),
      onPointerLeave: () => setInside(false),
      onFocus: (event: FocusEvent<HTMLElement>) => event.target.matches(":focus-visible") && setInside(true),
      onBlur: (event: FocusEvent<HTMLElement>) => !event.currentTarget.contains(event.relatedTarget) && setInside(false),
    },
  };
}
