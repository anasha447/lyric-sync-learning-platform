"use client";

import { useInfiniteQuery } from "@tanstack/react-query";
import { ArrowRight } from "lucide-react";
import Link from "next/link";
import { SongCard, SongCardSkeleton } from "@/components/songs/song-card";
import { SongsNotLoaded } from "@/components/songs/song-grid";
import { pickSongs } from "@/lib/landing/pick-songs";
import { songListQuery } from "@/lib/songs";

const SONGS = 4;
/** Phones and tablets swipe and see a part of the next card; on a PC all stand side by side, the way to the library narrower. */
const row =
  "flex snap-x snap-mandatory scroll-px-5 gap-4 overflow-x-auto px-5 pt-1 pb-2 [scrollbar-width:none] md:scroll-px-0 md:px-0 lg:grid lg:grid-cols-[repeat(4,minmax(0,1fr))_9rem] lg:gap-6 lg:overflow-visible";
const cell = "w-67 shrink-0 snap-start text-left md:w-56 lg:w-auto";

/** Real songs out of the library, from different categories. */
export function LandingSongs() {
  const { data, isPending, isError, refetch } = useInfiniteQuery(songListQuery(undefined));
  if (isPending) {
    return (
      <div aria-busy="true" aria-label="Loading the songs" className={row}>
        {Array.from({ length: SONGS }, (_, i) => (
          <div key={i} className={cell}>
            <SongCardSkeleton />
          </div>
        ))}
      </div>
    );
  }
  if (isError) {
    return (
      <div className="mx-5 text-left md:mx-0">
        <SongsNotLoaded line="We couldn't load the songs." onRetry={() => void refetch()} />
      </div>
    );
  }
  const picked = pickSongs(data.pages[0].items, SONGS);
  if (picked.length === 0) return <p className="text-body text-ink-muted">Songs appear here as soon as they&apos;re published.</p>;
  return (
    <ul className={row}>
      {picked.map(({ song, category }) => (
        <li key={song.slug} className={cell}>
          <SongCard song={song} category={category} />
        </li>
      ))}
      <li className="w-40 shrink-0 snap-start lg:w-auto">
        <Link
          href="/library"
          prefetch={false}
          className="group flex h-full flex-col items-center justify-center gap-3 rounded-lg border border-hairline bg-card p-3 font-display text-title text-ink transition-colors duration-(--duration-instant) hover:border-hairline-strong"
        >
          <span aria-hidden className="inline-flex size-11 items-center justify-center rounded-pill bg-level-fill text-violet-light">
            <ArrowRight size={20} strokeWidth={1.5} className="transition-transform duration-(--duration-instant) group-hover:translate-x-0.5" />
          </span>
          See more
        </Link>
      </li>
    </ul>
  );
}
