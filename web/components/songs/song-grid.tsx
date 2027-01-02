"use client";

import { motion, useReducedMotion } from "motion/react";
import { duration, ease, staggerDelay } from "@/lib/motion";
import type { SongSummary } from "@/lib/songs";
import type { StartedSong } from "@/lib/started-songs";
import { SongCard, SongCardSkeleton } from "./song-card";

/** 2 columns on phones, 3 on tablets, 4 on desktop, 5 above 1440 px (DESIGN.md → Layout). */
const grid = "grid grid-cols-2 gap-4 md:grid-cols-3 lg:grid-cols-4 lg:gap-6 xl:grid-cols-5";
/** A few songs get larger cards, so the page doesn't look empty. */
const FEW = 3;
const wideGrid = "grid grid-cols-2 gap-4 md:grid-cols-3 lg:gap-6";

/** With `started`, the cards go on where somebody stopped. */
export function SongGrid({ songs, started }: { songs: readonly SongSummary[]; started?: readonly StartedSong[] }) {
  const reduceMotion = useReducedMotion() ?? false;
  return (
    <ul className={songs.length <= FEW ? wideGrid : grid}>
      {songs.map((song, i) => (
        <motion.li
          key={song.slug}
          initial={reduceMotion ? { opacity: 0 } : { opacity: 0, y: 8 }}
          animate={{
            opacity: 1,
            y: 0,
            transition: { duration: duration.slow, ease: ease.out, delay: staggerDelay(i % 20) },
          }}
        >
          <SongCard song={song} started={started?.find((entry) => entry.song.id === song.id)} />
        </motion.li>
      ))}
    </ul>
  );
}

export function SongGridSkeleton() {
  return (
    <div className={grid}>
      {Array.from({ length: 8 }, (_, i) => (
        <SongCardSkeleton key={i} />
      ))}
    </div>
  );
}

type MoreProps = { busy: boolean; onClick: () => void };

export const ShowMoreSongs = (props: MoreProps) => <ShowMore label="Show more songs" {...props} />;

export function ShowMore({ label, busy, onClick }: MoreProps & { label: string }) {
  return (
    <div className="mt-8 flex justify-center">
      <button
        type="button"
        onClick={onClick}
        disabled={busy}
        className="inline-flex h-(--size-control) items-center rounded-pill border border-hairline px-6 text-label text-violet-light hover:bg-card disabled:opacity-40"
      >
        {label}
      </button>
    </div>
  );
}

export function SongsNotLoaded({ line, onRetry }: { line: string; onRetry: () => void }) {
  return (
    <div role="alert" className="flex flex-col items-start gap-4 rounded-lg border border-hairline bg-frame p-6">
      <p className="text-body text-ink-muted">{line}</p>
      <button type="button" onClick={onRetry} className="inline-flex h-(--size-control) items-center rounded-pill bg-violet px-6 text-label text-ink">
        Try again
      </button>
    </div>
  );
}
