"use client";

import { animate, useReducedMotion, type AnimationPlaybackControls } from "motion/react";
import { useCallback, useEffect, useRef, useState, type RefObject } from "react";
import { duration, ease } from "@/lib/motion";
import { freeSpace, meets, SCROLL_KEYS, scrollTargetFor } from "./scroll";

/** How long the page rests before it may follow the song again by itself. */
const REST_MS = 1500;

const sungLine = (listRef: RefObject<HTMLElement | null>) => listRef.current?.querySelector(":scope > [aria-current]") ?? null;

function targetFor(line: Element): number {
  const rect = line.getBoundingClientRect();
  return scrollTargetFor(rect.top + window.scrollY, rect.height, freeSpace());
}

/**
 * Keeps the active line in the middle of the free space, gliding over duration-slow.
 * As soon as the learner scrolls themselves (wheel, touch, scroll keys) it lets go and
 * reports `following = false`, so the page can offer "Back to line". Only real input
 * counts: our own scrolling fires scroll events too, so those can't be used.
 */
export function useAutoScroll(activeIndex: number, playing: boolean, listRef: RefObject<HTMLElement | null>) {
  const [following, setFollowing] = useState(true);
  const reduceMotion = useReducedMotion() ?? false;
  const animation = useRef<AnimationPlaybackControls | null>(null);

  const scrollToActive = useCallback(
    () => {
      const line = sungLine(listRef);
      if (!line) return;
      const target = () => targetFor(line);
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
    [listRef, reduceMotion],
  );

  // a new line starts: follow it, unless the learner is looking elsewhere
  useEffect(() => {
    if (following && activeIndex !== -1) scrollToActive();
  }, [activeIndex, following, scrollToActive]);

  /** The lines get new places (lyrics-list.tsx): a scroll that is under way ends at the sung line's new one. */
  const finishScroll = useCallback(() => {
    if (animation.current?.state !== "running") return false;
    animation.current.stop();
    window.scrollTo({ top: targetFor(sungLine(listRef)!), behavior: "instant" });
    scrollToActive(); // its text may still be growing
    return true;
  }, [listRef, scrollToActive]);

  // While the learner looks elsewhere, the page waits for them: see `meets`.
  const now = useRef({ following, playing });
  useEffect(() => void (now.current = { following, playing }));
  const hand = useRef({ touching: false, movedAt: 0 });
  const meetAgain = useCallback(() => {
    const { touching, movedAt } = hand.current;
    if (now.current.following || !now.current.playing || touching || performance.now() - movedAt < REST_MS) return;
    const line = sungLine(listRef);
    if (line && meets(line.getBoundingClientRect(), freeSpace())) setFollowing(true);
  }, [listRef]);
  useEffect(() => {
    const frame = requestAnimationFrame(meetAgain); // once the new line has its place
    return () => cancelAnimationFrame(frame);
  }, [activeIndex, meetAgain]);

  useEffect(() => {
    let rest: ReturnType<typeof setTimeout> | undefined;
    const moved = () => {
      hand.current.movedAt = performance.now();
      clearTimeout(rest);
      rest = setTimeout(meetAgain, REST_MS + 20);
    };
    const takeOver = () => {
      animation.current?.stop();
      moved();
      setFollowing(false);
    };
    // the page also moves on after the finger has left it
    const onScroll = () => {
      if (!now.current.following) moved();
    };
    // a finger on the timeline seeks, it doesn't scroll
    const onTouchMove = (event: TouchEvent) => {
      if (!(event.target as HTMLElement | null)?.closest("[role='slider']")) takeOver();
    };
    const onTouch = (event: TouchEvent) => {
      hand.current.touching = event.touches.length > 0;
      onScroll();
    };
    const onKey = (event: KeyboardEvent) => {
      const target = event.target as HTMLElement | null;
      const typing = target?.closest("input, textarea, select, button, [contenteditable]");
      if (!typing && SCROLL_KEYS.has(event.key)) takeOver();
    };
    const passive = { passive: true };
    window.addEventListener("wheel", takeOver, passive);
    window.addEventListener("scroll", onScroll, passive);
    window.addEventListener("touchstart", onTouch, passive);
    window.addEventListener("touchmove", onTouchMove, passive);
    window.addEventListener("touchend", onTouch, passive);
    window.addEventListener("touchcancel", onTouch, passive);
    window.addEventListener("keydown", onKey);
    return () => {
      clearTimeout(rest);
      window.removeEventListener("wheel", takeOver);
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("touchstart", onTouch);
      window.removeEventListener("touchmove", onTouchMove);
      window.removeEventListener("touchend", onTouch);
      window.removeEventListener("touchcancel", onTouch);
      window.removeEventListener("keydown", onKey);
      animation.current?.stop();
    };
  }, [meetAgain]);

  const backToSong = useCallback(() => {
    setFollowing(true);
    scrollToActive();
  }, [scrollToActive]);

  /** The learner chose a line or a time: follow the song again from there (it scrolls on the next line change). */
  const follow = useCallback(() => setFollowing(true), []);

  return { following, backToSong, follow, finishScroll };
}
