"use client";

import { useInfiniteQuery } from "@tanstack/react-query";
import { SongCard, SongCardSkeleton } from "@/components/songs/song-card";
import { SongsNotLoaded } from "@/components/songs/song-grid";
import { pickSongs } from "@/lib/landing/pick-songs";
import { songListQuery } from "@/lib/songs";

const SONGS = 4;
/** Phones swipe and see a part of the next card; from tablets on all four stand side by side. */
const row =
  "flex snap-x snap-mandatory scroll-px-5 gap-4 overflow-x-auto px-5 pt-1 pb-2 [scrollbar-width:none] md:grid md:grid-cols-4 md:overflow-visible md:px-0 lg:gap-8";
const cell = "w-67 shrink-0 snap-start text-left md:w-auto";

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
    </ul>
  );
}
