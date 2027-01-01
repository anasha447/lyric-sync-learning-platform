"use client";

import { animate, useReducedMotion, type AnimationPlaybackControls } from "motion/react";
import { useCallback, useEffect, useLayoutEffect, useRef, useState, type RefObject } from "react";
import { duration, ease } from "@/lib/motion";
import { freeSpace, SCROLL_KEYS, scrollTargetFor } from "./scroll";

/**
 * Keeps the active line in the middle of the free space, gliding over duration-slow.
 * As soon as the learner scrolls themselves (wheel, touch, scroll keys) it lets go and
 * reports `following = false`, so the page can offer "Back to the song". Only real input
 * counts: our own scrolling fires scroll events too, so those can't be used.
 *
 * When `layout` changes, translations come or go around the lines. The line somebody looks at (the
 * active one, or the first on screen after they scrolled) then keeps its place.
 */
export function useAutoScroll(activeIndex: number, activeLineRef: RefObject<HTMLElement | null>, listRef: RefObject<HTMLElement | null>, layout: unknown) {
  const [following, setFollowing] = useState(true);
  const reduceMotion = useReducedMotion() ?? false;
  const animation = useRef<AnimationPlaybackControls | null>(null);

  const scrollToActive = useCallback(
    () => {
      const line = activeLineRef.current;
      if (!line) return;
      const target = () => {
        const rect = line.getBoundingClientRect();
        return scrollTargetFor(rect.top + window.scrollY, rect.height, freeSpace());
      };
      animation.current?.stop();
      const from = window.scrollY;
      animation.current = animate(0, 1, {
        duration: duration.slow,
        ease: ease.out,
        // looks for the line again on every frame: when the song starts, the page above it changes too.
        // With reduced motion it jumps there at once, and stays there while that happens.
        onUpdate: (share) => window.scrollTo(0, reduceMotion ? target() : from + (target() - from) * share),
      });
    },
    [activeLineRef, reduceMotion],
  );

  // a new line starts: follow it, unless the learner is looking elsewhere
  useEffect(() => {
    if (following && activeIndex !== -1) scrollToActive();
  }, [activeIndex, following, scrollToActive]);

  const laidOut = useRef(layout);
  useLayoutEffect(() => {
    if (laidOut.current === layout) return;
    laidOut.current = layout;
    if (animation.current?.state === "running") return; // it looks for its line on every frame
    const free = freeSpace();
    const onScreen = (line: Element | null) => {
      const rect = line?.getBoundingClientRect();
      return rect && rect.bottom > free.top && rect.top < free.bottom;
    };
    const active = activeLineRef.current;
    const line = onScreen(active) ? active : [...(listRef.current?.children ?? [])].find(onScreen);
    if (!line) return;
    const place = line.getBoundingClientRect().top;
    animation.current = animate(0, 1, {
      duration: reduceMotion ? duration.instant + 0.05 : duration.slow + 0.05,
      onUpdate: () => window.scrollBy(0, line.getBoundingClientRect().top - place),
    });
  }, [layout, activeLineRef, listRef, reduceMotion]);

  useEffect(() => {
    const takeOver = () => {
      animation.current?.stop();
      setFollowing(false);
    };
    // a finger on the timeline seeks, it doesn't scroll
    const onTouchMove = (event: TouchEvent) => {
      if (!(event.target as HTMLElement | null)?.closest("[role='slider']")) takeOver();
    };
    const onKey = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null;
      const typing = target?.closest("input, textarea, select, button, [contenteditable]");
      if (!typing && SCROLL_KEYS.has(event.key)) takeOver();
    };
    window.addEventListener("wheel", takeOver, { passive: true });
    window.addEventListener("touchmove", onTouchMove, { passive: true });
    window.addEventListener("keydown", onKey);
    return () => {
      window.removeEventListener("wheel", takeOver);
      window.removeEventListener("touchmove", onTouchMove);
      window.removeEventListener("keydown", onKey);
      animation.current?.stop();
    };
  }, []);

  const backToSong = useCallback(() => {
    setFollowing(true);
    scrollToActive();
  }, [scrollToActive]);

  /** The learner chose a line or a time: follow the song again from there (it scrolls on the next line change). */
  const follow = useCallback(() => setFollowing(true), []);

  return { following, backToSong, follow };
}
