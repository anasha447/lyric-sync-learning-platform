"use client";

import { ArrowLeft } from "lucide-react";
import { motion, useMotionValue, useReducedMotion, useScroll, useTransform } from "motion/react";
import Link from "next/link";
import { useLayoutEffect, useRef } from "react";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { LevelBadge } from "@/components/level-badge";
import type { PublicSong } from "@/lib/songs";
import { GenderLegend } from "./gender-legend";
import { SoftEdge } from "./soft-edge";
import { SongCover } from "./song-cover";

const BAR = 64;
const SMALL = 48;
/** Between the bar and the large cover. */
const GAP = 12;

/**
 * The song below 1024 px: a large cover with the title. Scrolling shrinks the cover into the row at
 * the top, which stays while the lyrics fade out under it (DESIGN.md → Layout → Song page).
 */
export function SongTopBar({ song, hasGenders }: { song: PublicSong; hasGenders: boolean }) {
  const reduceMotion = useReducedMotion() ?? false;
  const barRef = useRef<HTMLElement>(null);
  const largeRef = useRef<HTMLDivElement>(null);
  const smallRef = useRef<HTMLDivElement>(null);
  const place = useMotionValue({ size: 0, left: 0, smallLeft: 0 });

  useLayoutEffect(() => {
    const [bar, large, small] = [barRef.current, largeRef.current, smallRef.current];
    if (!bar || !large || !small) return;
    const measure = () =>
      place.set({ size: large.offsetWidth, left: (bar.offsetWidth - large.offsetWidth) / 2, smallLeft: small.offsetLeft });
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(bar);
    observer.observe(large);
    return () => observer.disconnect();
  }, [place]);

  // the lower edge of the cover moves exactly with the page, so it seems to be pushed into the row
  const { scrollY } = useScroll();
  const progress = useTransform(() => Math.min(1, Math.max(0, scrollY.get() / (GAP + place.get().size + (BAR - SMALL) / 2))));
  const between = (from: number, to: number) => from + (to - from) * progress.get();
  const x = useTransform(() => (reduceMotion ? place.get().left : between(place.get().left, place.get().smallLeft)));
  const y = useTransform(() => (reduceMotion ? BAR + GAP - scrollY.get() : between(BAR + GAP, (BAR - SMALL) / 2)));
  const scale = useTransform(() => (reduceMotion ? 1 : between(1, SMALL / (place.get().size || SMALL))));
  const inRow = useTransform(progress, [0.92, 1], [0, 1]);
  const below = useTransform(progress, [0.6, 0.95], [1, 0]);

  return (
    <>
      <header ref={barRef} data-covers="top" className="sticky top-0 z-20 -mx-4 -mt-8 flex h-16 items-center gap-1 pr-1.5 pl-1 md:-mx-6 md:px-4">
        <motion.div style={{ opacity: inRow }} className="pointer-events-none absolute inset-0 -z-10">
          <SoftEdge at="top" />
        </motion.div>
        <motion.div
          style={{ x, y, scale, width: useTransform(() => place.get().size) }}
          className={`pointer-events-none absolute top-0 left-0 origin-top-left ${reduceMotion ? "-z-20" : ""}`}
        >
          <SongCover slug={song.slug} title={song.title} className="w-full rounded-[28px]" />
        </motion.div>
        <Link
          href="/library"
          aria-label="Back to the library"
          className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
        >
          <ArrowLeft size={22} strokeWidth={1.5} aria-hidden />
        </Link>
        <div ref={smallRef} className="size-12 shrink-0">
          {reduceMotion && (
            <motion.div style={{ opacity: inRow }}>
              <SongCover slug={song.slug} title={song.title} decorative className="rounded-md" />
            </motion.div>
          )}
        </div>
        <motion.div style={{ opacity: inRow }} className="min-w-0 flex-1 pl-2">
          <h1 lang="de" className="truncate font-display text-title text-ink">
            {song.title}
          </h1>
          <p className="truncate text-label text-ink-muted">{song.artist}</p>
        </motion.div>
        <FavouriteButton song={song} />
        {hasGenders && <GenderLegend />}
      </header>

      {/* the same title for the eyes only: screen readers have the one in the row */}
      <div aria-hidden className="flex flex-col items-center gap-3 text-center" style={{ paddingTop: GAP }}>
        <div ref={largeRef} className="aspect-square w-[clamp(150px,min(60vw,28dvh),300px)]" />
        <motion.div style={{ opacity: below }} className="flex w-full flex-col items-center gap-1">
          <p lang="de" className="line-clamp-2 font-display text-headline text-balance text-ink">
            {song.title}
          </p>
          <p className="flex max-w-full items-center gap-2.5 text-reading text-ink-muted">
            <span className="truncate">{song.artist}</span>
            <LevelBadge level={song.level} />
          </p>
        </motion.div>
      </div>
    </>
  );
}
