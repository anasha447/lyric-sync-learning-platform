"use client";

import { useQuery } from "@tanstack/react-query";
import { useLayoutEffect } from "react";
import NotFound from "@/app/not-found";
import { isNotFound } from "@/lib/api";
import { usePlayingSong } from "@/lib/player/playing-song";
import { songQuery } from "@/lib/songs";
import { LyricsPlayer } from "./lyrics-player";

/** The song page. Data is fetched in the browser, so the Worker's render stays light (ADR-0012). */
export function SongScreen({ slug }: { slug: string }) {
  const { data: song, error, isPending, refetch, isRefetching } = useQuery(songQuery(slug));
  const { current, open } = usePlayingSong();
  useLayoutEffect(() => {
    if (song) open(song);
  }, [song, open]);

  if (isPending) return <SongSkeleton />;
  if (error && isNotFound(error)) return <NotFound />;
  if (error) {
    return (
      <div role="alert" className="mx-auto flex max-w-160 flex-col items-center gap-4 py-16 text-center">
        <p className="text-body text-ink-muted">We couldn&apos;t load this song.</p>
        <button
          type="button"
          onClick={() => void refetch()}
          disabled={isRefetching}
          className="inline-flex h-(--size-control) items-center rounded-pill bg-violet px-6 text-label text-ink disabled:opacity-60"
        >
          Try again
        </button>
      </div>
    );
  }

  if (current?.song.id !== song.id) return <SongSkeleton />; // for a moment, until it is loaded

  return (
    <article className="relative">
      <LyricsPlayer key={song.id} {...current} />
    </article>
  );
}

function SongSkeleton() {
  return (
    <div
      aria-busy="true"
      aria-label="Loading the song"
      className="flex flex-col items-center gap-10 pt-11 lg:grid lg:min-h-[80dvh] lg:grid-cols-[var(--width-song)_minmax(0,1fr)] lg:gap-x-[clamp(56px,7vw,112px)] lg:pt-0"
    >
      <div className="flex w-[clamp(150px,min(60vw,28dvh),300px)] flex-col gap-4 max-lg:items-center lg:w-full">
        <div className="skeleton aspect-square w-full rounded-[28px]" />
        <div className="skeleton h-6 w-2/3 rounded-md" />
      </div>
      <div className="flex w-full max-w-160 flex-col gap-10">
        {[80, 65, 90, 70, 55].map((w) => (
          <div key={w} className="skeleton h-7 rounded-md" style={{ width: `${w}%` }} />
        ))}
      </div>
    </div>
  );
}
