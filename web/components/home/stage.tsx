"use client";

import { useQuery } from "@tanstack/react-query";
import { Play } from "lucide-react";
import Link from "next/link";
import { useState, type MouseEvent, type ReactNode } from "react";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { SongFacts } from "@/components/songs/song-card";
import { SongCover } from "@/components/songs/song-cover";
import { useIsLoaded } from "@/lib/player/playing-song";
import { formatTime, spokenTime } from "@/lib/player/controls";
import { WAVE, wavePath } from "@/lib/player/wave";
import { songQuery, type Line, type SongSummary } from "@/lib/songs";
import { continueAt, lineAt, type StartedSong } from "@/lib/started-songs";
import { cn } from "@/lib/utils";
import { GENDERS, wordGroups } from "@/lib/words/words";
import { ProgressBar } from "./progress-bar";
import { RemoveStarted } from "./remove-started";

/** The song somebody left, with the line where they stopped. */
export function ContinueStage({ entry }: { entry: StartedSong }) {
  const { song, seconds } = entry;
  // the same answer as on the song page, so "Continue" opens without asking again
  const { data, isPending } = useQuery(songQuery(song.slug));
  const line = data && lineAt(data.lines, seconds);
  const loaded = useIsLoaded(song.id);
  const left = Math.max(0, song.durationMs / 1000 - seconds);
  return (
    <Stage song={song} label="Continue listening">
      {line ? <HeardLine line={line} /> : isPending && <LineSkeleton />}
      <div className="flex w-full max-w-115 items-center gap-4">
        <ProgressBar entry={entry} className="h-1 flex-1" />
        <span className="font-mono text-mono text-ink-muted">
          <span aria-hidden>{formatTime(left)}</span>
          <span className="sr-only">{spokenTime(left)} left</span>
        </span>
      </div>
      <Actions>
        {loaded ? (
          <OpenSong href={`/songs/${song.slug}`} playing={loaded.playing} onOpen={loaded.resume}>
            {loaded.playing ? "Open" : "Continue"}
          </OpenSong>
        ) : (
          <OpenSong href={continueAt(entry)}>Continue</OpenSong>
        )}
        <FavouriteButton song={song} />
        <RemoveStarted entry={entry} />
      </Actions>
    </Stage>
  );
}

/** Nobody left a song: one for everybody, all day. */
export function TodayStage({ song }: { song: SongSummary }) {
  return (
    <Stage song={song} label="Song of the day">
      <SongFacts song={song} />
      <Actions>
        <OpenSong href={`/songs/${song.slug}`}>Start listening</OpenSong>
        <FavouriteButton song={song} />
      </Actions>
    </Stage>
  );
}

const stage = "relative flex flex-col gap-5 md:flex-row md:items-center md:gap-8 lg:gap-12";
const cover = "aspect-[1.35] w-full shrink-0 rounded-[20px] md:aspect-square md:w-60 md:rounded-xl lg:w-80";

function Stage({ song, label, children }: { song: SongSummary; label: string; children: ReactNode }) {
  return (
    <section aria-label={label} className={stage}>
      <Light className="-top-50 -left-30 h-200 w-full max-w-250 from-violet/30" />
      <Light className="-top-20 -right-10 h-175 w-3/4 max-w-190 from-teal/20" />
      <SongCover slug={song.slug} title={song.title} className={cn("relative", cover)} />
      <div className="relative flex min-w-0 flex-1 flex-col items-start gap-4 md:gap-5">
        <div className="flex max-w-full flex-col gap-1">
          <p className="text-label text-ink-muted">{label}</p>
          <h2 lang="de" className="font-display text-display text-balance break-words text-ink">
            {song.title}
          </h2>
        </div>
        {children}
      </div>
    </section>
  );
}

/** Wide, soft light behind the song. */
function Light({ className }: { className: string }) {
  return <div aria-hidden className={cn("pointer-events-none absolute bg-radial-[closest-side] to-transparent", className)} />;
}

function Actions({ children }: { children: ReactNode }) {
  return <div className="flex w-full items-center gap-2">{children}</div>;
}

/** `playing`: this song is heard right now, so the button is calm and shows the wave instead of ▶. */
function OpenSong({ href, playing = false, onOpen, children }: { href: string; playing?: boolean; onOpen?: () => void; children: ReactNode }) {
  const [opening, setOpening] = useState(false);
  const onClick = (event: MouseEvent) => {
    if (event.ctrlKey || event.metaKey || event.shiftKey) return; // a new tab
    setOpening(true);
    onOpen?.();
  };
  return (
    <Link
      href={href}
      prefetch={false}
      onClick={onClick}
      className={cn(
        "inline-flex h-(--size-control) min-w-36 items-center justify-center gap-2 rounded-pill px-6 text-label text-ink transition-[filter,scale] duration-(--duration-instant) hover:brightness-107 active:scale-[0.97] active:brightness-90 max-md:flex-1",
        playing ? "bg-card" : "bg-violet",
      )}
    >
      {opening ? (
        <>
          <span className="sr-only">{children}</span>
          <span aria-hidden className="flex gap-1">
            {[0, 1, 2].map((i) => (
              <span key={i} className="size-1.5 rounded-pill bg-ink motion-safe:animate-pulse" style={{ animationDelay: `${i * 150}ms` }} />
            ))}
          </span>
        </>
      ) : (
        <>
          {playing ? <SmallWave /> : <Play size={16} strokeWidth={1.5} fill="currentColor" aria-hidden />}
          {children}
        </>
      )}
    </Link>
  );
}

/** The player's wave, flowing in its place. */
function SmallWave() {
  return (
    <svg width="24" height="12" viewBox="0 0 24 12" className="overflow-hidden rounded-pill" aria-hidden>
      <path d={wavePath(48, 6, WAVE.amplitude, 0)} className="small-wave stroke-sound" fill="none" strokeWidth="2.5" strokeLinecap="round" />
    </svg>
  );
}

function HeardLine({ line }: { line: Line }) {
  return (
    <div className="flex min-h-14 flex-col gap-1">
      <p lang="de" className="font-display text-lyric-active text-balance text-ink">
        {wordGroups(line.text, line.tokens).map((group, i) => (
          <span key={i}>
            {i > 0 && " "}
            {group.map(({ text, word }, j) => (
              <span key={j} className={word?.gender ? GENDERS[word.gender].color : undefined}>
                {text}
              </span>
            ))}
          </span>
        ))}
      </p>
      {line.translation && <p className="text-translation text-teal-light">{line.translation}</p>}
    </div>
  );
}

const LineSkeleton = () => (
  <div aria-hidden className="flex min-h-14 w-full flex-col justify-center gap-2">
    <div className="skeleton h-6 w-3/4 max-w-90 rounded-sm" />
    <div className="skeleton h-4 w-1/2 max-w-60 rounded-sm" />
  </div>
);

export function StageSkeleton() {
  return (
    <div aria-busy="true" aria-label="Loading the songs" className={stage}>
      <div className={cn("skeleton", cover)} />
      <div className="flex flex-1 flex-col gap-5">
        <div className="skeleton h-9 w-2/3 max-w-90 rounded-md" />
        <LineSkeleton />
        <div className="skeleton h-(--size-control) w-full rounded-pill md:w-36" />
      </div>
    </div>
  );
}
