"use client";

import { createContext, useContext, useEffect, useLayoutEffect, useRef, type RefObject } from "react";

/** What Space does on the page that is open, when that is more than play and pause. */
export const SpaceKeyContext = createContext<RefObject<(() => void) | null>>({ current: null });

const WRITING = "input, textarea, select, [contenteditable]";
const CONTROLS = "button, [role='slider'], [role='tab'], summary";
const POPUP = "dialog[open], [aria-modal='true']";

/**
 * Space plays and pauses on every page (DESIGN.md → Play button). It stays a space while somebody
 * writes, and belongs to the popup while one is open. Somebody who walks through the page with Tab
 * presses the focused button with it; after a click with the mouse it's the song's again.
 */
export function useSpaceKey(toggleSong: (() => void) | null): RefObject<(() => void) | null> {
  const ofPageRef = useRef<(() => void) | null>(null);
  const ofSongRef = useRef(toggleSong);
  useLayoutEffect(() => void (ofSongRef.current = toggleSong));

  useEffect(() => {
    let byPointer = true;
    let taken = false;
    const onPointer = () => void (byPointer = true);
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key !== " ") {
        byPointer = false;
        return;
      }
      if (event.ctrlKey || event.altKey || event.metaKey || event.shiftKey || event.defaultPrevented) return;
      const target = event.target instanceof Element ? event.target : null;
      if (target?.closest(WRITING) || document.querySelector(POPUP)) return;
      if (!byPointer && target?.closest(CONTROLS)) return;
      const toggle = ofPageRef.current ?? ofSongRef.current;
      if (!toggle) return; // no song: Space scrolls, as everywhere
      event.preventDefault();
      taken = true;
      if (!event.repeat) toggle();
    };
    // some browsers press a focused button when the key comes up
    const onKeyUp = (event: KeyboardEvent) => {
      if (event.key !== " " || !taken) return;
      taken = false;
      event.preventDefault();
    };
    window.addEventListener("pointerdown", onPointer, true);
    window.addEventListener("keydown", onKeyDown);
    window.addEventListener("keyup", onKeyUp);
    return () => {
      window.removeEventListener("pointerdown", onPointer, true);
      window.removeEventListener("keydown", onKeyDown);
      window.removeEventListener("keyup", onKeyUp);
    };
  }, []);
  return ofPageRef;
}

/** While this page is open, Space does this. Null leaves it to the loaded song. */
export function usePageSpaceKey(toggle: (() => void) | null): void {
  const ofPageRef = useContext(SpaceKeyContext);
  useLayoutEffect(() => {
    ofPageRef.current = toggle;
    return () => void (ofPageRef.current = null);
  }, [ofPageRef, toggle]);
}
