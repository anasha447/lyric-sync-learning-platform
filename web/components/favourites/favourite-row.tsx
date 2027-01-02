"use client";

import { Heart, Pause, Play } from "lucide-react";
import Link from "next/link";
import { ProgressBar } from "@/components/home/progress-bar";
import { LevelBadge } from "@/components/level-badge";
import { StartingDots } from "@/components/songs/cover-play-button";
import { SongCover } from "@/components/songs/song-cover";
import { formatTime, spokenTime } from "@/lib/player/controls";
import { usePlaySong } from "@/lib/player/playing-song";
import type { SongSummary } from "@/lib/songs";
import { continueAt, type StartedSong } from "@/lib/started-songs";
import { cn } from "@/lib/utils";

/** A favourite: its cover plays it here, its name opens the lyrics. A `started` song goes on where the learner stopped. */
export function FavouriteRow({ song, started, onRemove }: { song: SongSummary; started?: StartedSong; onRemove: () => void }) {
  const { loaded, playing, starting, toggle } = usePlaySong(song, started?.seconds);
  const Icon = playing ? Pause : Play;
  const category = song.categories?.[0]?.name;
  const seconds = song.durationMs / 1000;
  const left = started && Math.max(0, seconds - started.seconds);
  const time = (
    <span className="font-mono text-mono whitespace-nowrap text-ink-muted">
      <span aria-hidden>{left === undefined ? formatTime(seconds) : `${formatTime(left)} left`}</span>
      <span className="sr-only">{left === undefined ? spokenTime(seconds) : `${spokenTime(left)} left`}</span>
    </span>
  );

  return (
    <div
      className={cn(
        "group flex items-center gap-3.5 rounded-lg py-2 transition-colors duration-(--duration-instant) md:gap-5 md:px-4",
        loaded ? "md:bg-card" : "md:hover:bg-card/60",
      )}
    >
      <button type="button" onClick={toggle} aria-label={`${playing ? "Pause" : "Play"} ${song.title}`} className="relative size-14 shrink-0 overflow-hidden rounded-md md:size-16">
        <SongCover slug={song.slug} title={song.title} decorative className="size-full transition-transform duration-(--duration-standard) ease-out group-hover:scale-105" />
        <span
          aria-hidden
          className={cn(
            "absolute inset-0 m-auto flex size-8 items-center justify-center rounded-pill transition-[background-color,scale] duration-(--duration-instant) group-active:scale-94",
            playing ? "bg-sound text-on-sound" : "bg-page/80 text-ink",
          )}
        >
          {starting ? <StartingDots /> : <Icon size={14} fill="currentColor" strokeWidth={1.5} />}
        </span>
      </button>

      <Link
        href={started ? continueAt(started) : `/songs/${song.slug}`}
        prefetch={false} // as on the song cards
        className="flex min-h-14 min-w-0 flex-1 flex-col justify-center gap-1.5 rounded-md md:grid md:grid-cols-[minmax(0,1fr)_2.75rem_6.5rem] md:items-center md:gap-5 lg:grid-cols-[minmax(0,1fr)_9rem_2.75rem_6.5rem]"
      >
        <span lang="de" className="truncate font-display text-[1.0625rem] leading-6 font-semibold text-ink">
          {song.title}
        </span>
        <span className="truncate text-label text-ink-muted max-lg:hidden">{category}</span>
        {/* phones: one line under the name; from a tablet on, columns of their own */}
        <span className="flex items-center gap-3 md:contents">
          <span>{song.level && <LevelBadge level={song.level} />}</span>
          <span className="flex items-center gap-3 md:flex-col md:items-end md:gap-1.5">
            {time}
            {started && <ProgressBar entry={started} className="h-[3px] w-16 md:w-full" />}
          </span>
        </span>
      </Link>

      <button
        type="button"
        aria-pressed
        aria-label={`Favourite: ${song.title}`}
        title="Remove from Favourites"
        onClick={onRemove}
        className="group/heart -mr-2.5 inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-heart transition-colors duration-(--duration-instant) hover:bg-ink/8 md:-mr-1.5"
      >
        <Heart size={20} strokeWidth={1.5} fill="currentColor" aria-hidden className="group-hover/heart:fill-none" />
      </button>
    </div>
  );
}

export function FavouriteRowsSkeleton() {
  return (
    <div aria-hidden className="flex flex-col gap-1">
      {[52, 36, 44, 30, 48, 40].map((width, i) => (
        <div key={i} className="flex items-center gap-3.5 py-2 motion-safe:animate-pulse md:gap-5 md:px-4">
          <span className="size-14 shrink-0 rounded-md bg-card md:size-16" />
          <span className="flex flex-1 flex-col gap-2.5">
            <span className="h-4 rounded-sm bg-card" style={{ width: `${width}%` }} />
            <span className="h-3 w-20 rounded-sm bg-card md:hidden" />
          </span>
        </div>
      ))}
    </div>
  );
}
