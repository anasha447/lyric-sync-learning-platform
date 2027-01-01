"use client";

import { useInfiniteQuery } from "@tanstack/react-query";
import Link from "next/link";
import type { ReactNode } from "react";
import { isNotFound } from "@/lib/api";
import { categoryQuery, searchQuery, songsOf } from "@/lib/songs";
import { ShowMoreSongs, SongGrid, SongGridSkeleton, SongsNotLoaded } from "./song-grid";

/** What a search found, or the closest titles. */
export function SearchResults({ text }: { text: string }) {
  const query = useInfiniteQuery(searchQuery(text));
  const songs = songsOf(query.data?.pages);
  const similar = query.data?.pages[0]?.similar ?? [];
  const title = songs.length > 0 || query.isPending || query.isError ? `Songs for “${text}”` : `No songs for “${text}”`;
  return (
    <Results title={title} query={query}>
      {songs.length > 0 ? (
        <SongGrid songs={songs} />
      ) : similar.length > 0 ? (
        <>
          <p className="text-body text-ink-muted">Did you mean one of these?</p>
          <SongGrid songs={similar} />
        </>
      ) : (
        <p className="text-body text-ink-muted">Try another title, an artist or a level like A2.</p>
      )}
    </Results>
  );
}

export function CategorySongs({ slug }: { slug: string }) {
  const query = useInfiniteQuery(categoryQuery(slug));
  const songs = songsOf(query.data?.pages.map((page) => page.songs));
  const gone = query.isError && isNotFound(query.error);
  return (
    <Results title={query.data?.pages[0]?.name ?? (gone ? "This category doesn’t exist any more" : "Songs")} query={gone ? { ...query, isError: false } : query}>
      {songs.length > 0 && <SongGrid songs={songs} />}
    </Results>
  );
}

type Loaded = { isPending: boolean; isError: boolean; refetch: () => unknown; hasNextPage: boolean; isFetchingNextPage: boolean; fetchNextPage: () => unknown };

function Results({ title, query, children }: { title: string; query: Loaded; children: ReactNode }) {
  return (
    <section aria-labelledby="results" aria-busy={query.isPending} className="flex flex-col gap-5">
      <div className="flex flex-wrap items-center justify-between gap-x-6 gap-y-1">
        <h2 id="results" className="min-w-0 font-display text-title break-words text-ink">
          {title}
        </h2>
        <Link href="/library" className="inline-flex h-(--size-control) items-center rounded-pill px-3 text-label text-violet-light hover:text-ink">
          All songs
        </Link>
      </div>
      {query.isPending ? <SongGridSkeleton /> : query.isError ? <SongsNotLoaded line="We couldn't load the songs." onRetry={() => void query.refetch()} /> : children}
      {query.hasNextPage && <ShowMoreSongs busy={query.isFetchingNextPage} onClick={() => void query.fetchNextPage()} />}
    </section>
  );
}
