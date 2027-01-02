"use client";

import { animate, useReducedMotion, type AnimationPlaybackControls } from "motion/react";
import { useCallback, useEffect, useRef, useState, type RefObject } from "react";
import { duration, ease } from "@/lib/motion";
import { distanceFromMiddle, freeSpace, meets, SCROLL_KEYS, scrollPageTo, scrollTargetFor } from "./scroll";

/** How long the page rests before it may follow the song again by itself. */
const REST_MS = 1500;
/** Who has come back to the sung line stops about there, not exactly. */
const CLOSE_BY = 100;

const sungLine = (listRef: RefObject<HTMLElement | null>) => listRef.current?.querySelector<HTMLElement>(":scope > [aria-current]") ?? null;

/** Where it is in the page, also while it still glides there (lyrics-list.tsx). */
function placeOf(line: HTMLElement) {
  const list = line.parentElement!;
  const top = list.getBoundingClientRect().top + line.offsetTop - (line.offsetParent === list ? 0 : list.offsetTop);
  return { top, bottom: top + line.offsetHeight };
}

function targetFor(line: HTMLElement): number {
  const { top, bottom } = placeOf(line);
  return scrollTargetFor(top + window.scrollY, bottom - top, freeSpace());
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
        // looks for the line again on every frame: a cover or a word card may still be on its way.
        // With reduced motion it jumps there at once, and stays there while that happens.
        onUpdate: (share) => scrollPageTo(reduceMotion ? target() : from + (target() - from) * share),
      });
    },
    [listRef, reduceMotion],
  );

  // the song begins, or is followed again. From line to line the lines glide themselves: see `centre`
  const begun = activeIndex !== -1;
  useEffect(() => {
    if (following && begun) scrollToActive();
  }, [begun, following, scrollToActive]);

  // Somebody has scrolled ahead: the page waits, and goes on with the song once it gets there (see `meets`).
  // Somebody who has scrolled back is left alone, until they have come down to the sung line again.
  const now = useRef({ following, playing });
  useEffect(() => void (now.current = { following, playing }));
  const hand = useRef({ touching: false, movedAt: 0, scrollY: 0, mayMeet: false });
  const meetAgain = useCallback(() => {
    const { touching, movedAt, mayMeet } = hand.current;
    if (now.current.following || !now.current.playing || !mayMeet || touching || performance.now() - movedAt < REST_MS) return false;
    const line = sungLine(listRef);
    const met = line !== null && meets(placeOf(line), freeSpace());
    if (met) setFollowing(true);
    return met;
  }, [listRef]);

  /** The lines have new places (lyrics-list.tsx): puts the sung one in the middle at once, if the page follows it. */
  const centre = useCallback((linesMove: boolean) => {
    const line = sungLine(listRef);
    const onItsWay = animation.current?.state === "running";
    if (!line || !(linesMove || onItsWay) || !(following || meetAgain())) return false;
    animation.current?.stop();
    scrollPageTo(targetFor(line));
    return true;
  }, [following, listRef, meetAgain]);

  useEffect(() => {
    let rest: ReturnType<typeof setTimeout> | undefined;
    const moved = () => {
      hand.current.movedAt = performance.now();
      const down = window.scrollY > hand.current.scrollY;
      hand.current.scrollY = window.scrollY;
      const line = sungLine(listRef);
      const fromMiddle = line ? distanceFromMiddle(placeOf(line), freeSpace()) : 0;
      hand.current.mayMeet = line !== null && (fromMiddle < 0 || (down && fromMiddle < CLOSE_BY));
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
  }, [meetAgain, listRef]);

  const backToSong = useCallback(() => {
    setFollowing(true);
    scrollToActive();
  }, [scrollToActive]);

  /** The learner chose a line or a time: follow the song again from there. */
  const follow = useCallback(() => setFollowing(true), []);

  return { following, backToSong, follow, centre };
}
