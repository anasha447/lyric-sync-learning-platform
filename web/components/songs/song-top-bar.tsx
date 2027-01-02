"use client";

import { ArrowLeft } from "lucide-react";
import { animate, motion, useMotionValue, useMotionValueEvent, useTransform } from "motion/react";
import Link from "next/link";
import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { LevelBadge } from "@/components/level-badge";
import { duration, ease } from "@/lib/motion";
import { SCROLL_KEYS, scrollPageTo, takeOwnWay } from "@/lib/player/scroll";
import type { PublicSong } from "@/lib/songs";
import { Lights } from "./ambient-glow";
import { GenderLegend } from "./gender-legend";
import { SongCover } from "./song-cover";

const BAR = 64;
const SMALL = 48;
const SMALL_TOP = (BAR - SMALL) / 2;
/** Between the bar and the large cover. */
const GAP = 12;
/** Where the lyrics fade out below it. */
const EDGE = 24;

/**
 * The song below 1024 px (DESIGN.md → Layout → Song page). A large cover stays at the top, and the
 * lyrics move in the space under it. Somebody who scrolls pushes the cover up into a row, and the
 * lyrics get the whole page. At the top of the page, or with a press on the small cover, it is large again.
 */
export function SongTopBar({
  song,
  hasGenders,
  started,
  following,
  needsRoom,
  onLarge,
  reduceMotion,
}: {
  song: PublicSong;
  hasGenders: boolean;
  /** False until the song has played: then no line is sung yet. */
  started: boolean;
  /** False while the learner scrolls: then the page moves with their finger, not with the song. */
  following: boolean;
  /** A word is open: its card needs the space. */
  needsRoom: boolean;
  /** The cover is large again: the sung line belongs under it. */
  onLarge: () => void;
  reduceMotion: boolean;
}) {
  const barRef = useRef<HTMLElement>(null);
  const coverRef = useRef<HTMLDivElement>(null);
  const blockRef = useRef<HTMLDivElement>(null);
  const smallRef = useRef<HTMLButtonElement>(null);
  const coveredRef = useRef<HTMLDivElement>(null);
  const place = useMotionValue({ size: 0, left: 0, smallLeft: 0, height: BAR });
  /** 0: the large cover; 1: the row. */
  const progress = useMotionValue(0);
  const [inRow, setInRow] = useState(false);
  useMotionValueEvent(progress, "change", (value) => setInRow(value > 0.95));

  const between = (from: number, to: number, share = progress.get()) => from + (to - from) * share;
  const way = () => GAP + place.get().size + SMALL_TOP; // how far the lower edge of the cover moves
  const height = useTransform(() => between(place.get().height, BAR));
  /** What the lyrics must keep clear of (lib/player/scroll.ts); after a press it's there before the movement is. */
  const cover = useCallback((px: number) => void (coveredRef.current!.style.height = `${px}px`), []);
  useMotionValueEvent(height, "change", cover);

  useLayoutEffect(() => {
    const [bar, block] = [barRef.current!, blockRef.current!];
    const measure = () => {
      const size = coverRef.current!.offsetWidth;
      place.set({ size, left: (bar.offsetWidth - size) / 2, smallLeft: smallRef.current!.offsetLeft, height: BAR + block.offsetHeight });
      cover(BAR + block.offsetHeight + (BAR - BAR - block.offsetHeight) * progress.get());
    };
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(bar);
    observer.observe(block);
    return () => observer.disconnect();
  }, [place, progress, cover]);

  const glide = useCallback(
    (to: number) => {
      const running = animate(progress, to, { duration: reduceMotion ? 0 : duration.slow, ease: ease.out });
      cover(place.get().height + (BAR - place.get().height) * to);
      return running;
    },
    [progress, place, cover, reduceMotion],
  );

  const latest = useRef({ onLarge, following, started });
  useEffect(() => void (latest.current = { onLarge, following, started }));

  // the learner's own scrolling moves the cover; the song's scrolling doesn't
  const byHand = useRef(false);
  useEffect(() => {
    if (following) byHand.current = false;
  }, [following]);
  useEffect(() => {
    let last = window.scrollY;
    let rest: ReturnType<typeof setTimeout> | undefined;
    let touching = false;
    let down = false;
    const onInput = (event: Event) => {
      const target = event.target instanceof Element ? event.target : null;
      if (target?.closest("[role='slider'], input, textarea")) return;
      if (event instanceof KeyboardEvent && !SCROLL_KEYS.has(event.key)) return;
      byHand.current = true;
      waitForRest(); // the scrolling it causes may already be over
    };
    const wholeWay = () => GAP + (coverRef.current?.offsetWidth ?? 0) + SMALL_TOP;
    const onScroll = () => {
      const now = Math.max(0, window.scrollY);
      const moved = now - last - takeOwnWay();
      last = now;
      if (moved !== 0) down = moved > 0;
      if (!byHand.current || Math.abs(moved) < 0.5) return;
      const whole = wholeWay();
      // up, it only comes back at the top of the page: on the way there somebody reads
      const share = Math.min(1, progress.get() + Math.max(0, moved) / whole, now / whole);
      progress.stop();
      progress.set(share);
      waitForRest();
    };
    const waitForRest = () => {
      clearTimeout(rest);
      if (!touching) rest = setTimeout(settle, 200);
    };
    /** Never left half way, except at the top, where it belongs to the page. The lyrics stay where they are. */
    const settle = () => {
      const share = progress.get();
      if (!byHand.current || share === 0 || share === 1) return;
      if (down) glide(share >= 0.1 ? 1 : 0); // a short way is enough for the whole page
      else if (window.scrollY > wholeWay()) glide(share >= 0.5 ? 1 : 0);
    };
    const onTouch = (event: TouchEvent) => {
      touching = event.touches.length > 0;
      if (byHand.current) waitForRest();
    };
    for (const type of ["touchstart", "touchend", "touchcancel"] as const) window.addEventListener(type, onTouch, { passive: true });
    window.addEventListener("wheel", onInput, { passive: true });
    window.addEventListener("touchmove", onInput, { passive: true });
    window.addEventListener("keydown", onInput);
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => {
      clearTimeout(rest);
      for (const type of ["touchstart", "touchend", "touchcancel"] as const) window.removeEventListener(type, onTouch);
      window.removeEventListener("wheel", onInput);
      window.removeEventListener("touchmove", onInput);
      window.removeEventListener("keydown", onInput);
      window.removeEventListener("scroll", onScroll);
    };
  }, [progress, glide]);

  useLayoutEffect(() => {
    if (!needsRoom) return;
    const before = progress.get();
    if (before === 1) return;
    const at = window.scrollY;
    glide(1);
    return () => {
      glide(before);
      // the page as it was, or the song if it has gone on
      requestAnimationFrame(() => {
        if (latest.current.following && latest.current.started) latest.current.onLarge();
        else animate(window.scrollY, at, { duration: reduceMotion ? 0 : duration.slow, ease: ease.out, onUpdate: scrollPageTo });
      });
    };
  }, [needsRoom, progress, glide, reduceMotion]);

  const x = useTransform(() => between(place.get().left, place.get().smallLeft));
  const y = useTransform(() => between(BAR + GAP, SMALL_TOP));
  const scale = useTransform(() => between(1, SMALL / (place.get().size || SMALL)));
  const width = useTransform(() => place.get().size);
  const behind = useTransform(() => height.get() + EDGE);
  const title = useTransform(progress, [0.3, 0.75], [1, 0]);
  const titleTop = useTransform(() => BAR - progress.get() * way());
  const row = useTransform(progress, [0.92, 1], [0, 1]);

  const block = (
    <>
      <p lang="de" className="line-clamp-2 font-display text-headline text-balance text-ink">
        {song.title}
      </p>
      <p className="flex max-w-full items-center gap-2.5 text-reading text-ink-muted">
        <span className="truncate">{song.artist}</span>
        <LevelBadge level={song.level} />
      </p>
    </>
  );
  const blockClass = "flex flex-col items-center gap-1 px-4 pb-3 text-center";

  return (
    <>
      <header ref={barRef} className="sticky top-0 z-20 -mx-4 flex h-16 items-center gap-1 pr-1.5 pl-1 md:-mx-6 md:px-4">
        <div ref={coveredRef} data-covers="top" className="pointer-events-none absolute inset-x-0 top-0" />
        {/* the page and its light once more, so lyrics disappear behind it without a box */}
        <motion.div
          aria-hidden
          style={{ height: behind, maskImage: `linear-gradient(to top, transparent, black ${EDGE}px)` }}
          className="absolute inset-x-0 top-0 -z-10 overflow-hidden bg-page"
        >
          <div className="absolute inset-x-4 top-0 md:inset-x-6">
            <Lights slug={song.slug} />
          </div>
        </motion.div>
        <motion.div aria-hidden style={{ opacity: title, y: titleTop }} className="pointer-events-none absolute inset-x-0 top-0">
          <div className={blockClass}>
            <motion.div style={{ height: width, marginTop: GAP, marginBottom: 8 }} />
            {block}
          </div>
        </motion.div>
        <motion.div style={{ x, y, scale, width }} className="pointer-events-none absolute top-0 left-0 origin-top-left">
          <SongCover slug={song.slug} title={song.title} className="w-full rounded-[28px]" />
        </motion.div>

        <Link
          href="/library"
          aria-label="Back to the library"
          className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
        >
          <ArrowLeft size={22} strokeWidth={1.5} aria-hidden />
        </Link>
        <button
          ref={smallRef}
          type="button"
          aria-label="Show the large cover"
          onClick={() => {
            byHand.current = false;
            glide(0);
            if (started) onLarge();
          }}
          className={`relative size-12 shrink-0 rounded-md ${inRow ? "" : "invisible"}`}
        />
        <motion.div style={{ opacity: row }} className="min-w-0 flex-1 pl-2">
          <h1 lang="de" className="truncate font-display text-title text-ink">
            {song.title}
          </h1>
          <p className="truncate text-label text-ink-muted">{song.artist}</p>
        </motion.div>
        <FavouriteButton song={song} />
        {hasGenders && <GenderLegend />}
      </header>

      {/* keeps the large cover's space in the page, above the first line */}
      <div ref={blockRef} aria-hidden className={`invisible ${blockClass}`}>
        <div ref={coverRef} className="aspect-square w-[clamp(150px,min(60vw,28dvh),300px)]" style={{ marginTop: GAP, marginBottom: 8 }} />
        {block}
      </div>
    </>
  );
}
