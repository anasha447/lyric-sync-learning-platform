"use client";

import { useCallback, useEffect, useMemo, useRef, type MouseEvent, type PointerEvent } from "react";

/** DESIGN.md → Lyric line → Press and hold. */
const HOLD_MS = 500;
/** A resting finger is never perfectly still; more than this is a scroll. */
const SLOP_PX = 10;

/**
 * Press and hold on a word, for touch and pen. The handlers go on the element around all the
 * words (each marked `data-word`), so a song needs one set, not one per word. The held word
 * gets `data-held` for its highlight.
 */
export function usePressAndHold(onHold: (word: HTMLElement) => void) {
  const press = useRef<{ word: HTMLElement; x: number; y: number; timer: number } | null>(null);
  const touching = useRef(false);
  const held = useRef(false);

  const cancel = useCallback(() => {
    if (!press.current) return;
    clearTimeout(press.current.timer);
    press.current.word.removeAttribute("data-held");
    press.current = null;
  }, []);

  useEffect(() => cancel, [cancel]);

  return useMemo(() => {
    const fire = () => {
      const word = press.current?.word;
      cancel();
      if (!word) return;
      held.current = true;
      onHold(word);
    };
    return {
      onPointerDown: (event: PointerEvent) => {
        cancel();
        held.current = false;
        touching.current = event.pointerType === "touch" || event.pointerType === "pen";
        const word = (event.target as HTMLElement).closest<HTMLElement>("[data-word]");
        if (!word || !touching.current || !event.isPrimary) return;
        word.setAttribute("data-held", "");
        press.current = { word, x: event.clientX, y: event.clientY, timer: window.setTimeout(fire, HOLD_MS) };
      },
      onPointerMove: (event: PointerEvent) => {
        const start = press.current;
        if (start && Math.hypot(event.clientX - start.x, event.clientY - start.y) > SLOP_PX) cancel();
      },
      onPointerUp: cancel,
      // the browser took the touch over, to scroll
      onPointerCancel: cancel,
      onContextMenu: (event: MouseEvent) => {
        if (!touching.current) return; // a right click on a PC keeps its menu
        event.preventDefault();
        // the phone's own hold time can be shorter than ours: it counts as held, then
        if (press.current) {
          clearTimeout(press.current.timer);
          fire();
        }
      },
      // letting go after a hold is not a tap: it must not play from the line
      onClickCapture: (event: MouseEvent) => {
        if (!held.current || event.detail === 0) return;
        held.current = false;
        event.stopPropagation();
      },
    };
  }, [cancel, onHold]);
}
