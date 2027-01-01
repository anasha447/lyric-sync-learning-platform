"use client";

import { useCallback, useEffect, useRef, useSyncExternalStore, type PointerEvent } from "react";
import { readStored, writeStored } from "@/lib/words/storage";

const KEY = "lyricsync.sidebar-open";
const CHANGED = "lyricsync:sidebar";
/** Passing over the sidebar on the way to something else doesn't open it. */
const REST_MS = 200;

const subscribe = (changed: () => void) => {
  window.addEventListener(CHANGED, changed);
  return () => window.removeEventListener(CHANGED, changed);
};
const isOpen = () => readStored(KEY) === true;

/** What only the open sidebar shows. It stays in the page, so screen readers always hear it. */
export const whenOpen =
  "opacity-0 transition-opacity duration-(--duration-instant) group-data-open/sidebar:opacity-100 group-data-open/sidebar:duration-(--duration-standard)";

/**
 * The sidebar opens when the mouse rests on it, with its button or with Ctrl+B, and stays open until
 * the learner closes it; the browser remembers that. Closed under the mouse, it waits until the mouse
 * has left, or it would open again at once.
 */
export function useSidebar() {
  const open = useSyncExternalStore(subscribe, isOpen, () => false);
  const mouse = useRef({ inside: false, mustLeave: false, timer: 0 });

  const setOpen = useCallback((next: boolean) => {
    window.clearTimeout(mouse.current.timer);
    mouse.current.timer = 0;
    mouse.current.mustLeave = !next && mouse.current.inside;
    writeStored(KEY, next);
    window.dispatchEvent(new Event(CHANGED));
  }, []);
  const toggle = useCallback(() => setOpen(!isOpen()), [setOpen]);

  useEffect(() => {
    document.documentElement.toggleAttribute("data-sidebar-open", open);
  }, [open]);

  useEffect(() => {
    const onKey = (event: KeyboardEvent) => {
      if (!(event.ctrlKey || event.metaKey) || event.altKey || event.shiftKey || event.key.toLowerCase() !== "b") return;
      event.preventDefault();
      toggle();
    };
    const state = mouse.current;
    window.addEventListener("keydown", onKey);
    return () => {
      window.removeEventListener("keydown", onKey);
      window.clearTimeout(state.timer);
    };
  }, [toggle]);

  return {
    open,
    toggle,
    handlers: {
      // a finger has no hover: a tap on an icon goes to its page
      // over, not enter: the mouse may have come in before the page listened
      onPointerOver: (event: PointerEvent) => {
        const state = mouse.current;
        if (event.pointerType !== "mouse") return;
        state.inside = true;
        if (!state.timer && !state.mustLeave && !isOpen()) state.timer = window.setTimeout(() => setOpen(true), REST_MS);
      },
      onPointerLeave: () => {
        window.clearTimeout(mouse.current.timer);
        mouse.current = { inside: false, mustLeave: false, timer: 0 };
      },
    },
  };
}
