"use client";

import { useQuery } from "@tanstack/react-query";
import { ArrowRight, Pause, Play, X } from "lucide-react";
import Link from "next/link";
import { useRef } from "react";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { LevelBadge } from "@/components/level-badge";
import { TranslationsButton } from "@/components/player/controls/player-toggles";
import { WaveTimeline } from "@/components/player/controls/wave-timeline";
import { StartingDots } from "@/components/songs/cover-play-button";
import { SongCover } from "@/components/songs/song-cover";
import { formatTime, spokenTime } from "@/lib/player/controls";
import { useIsStage, usePlayerState, usePlayingSong, usePlaySong, type PlayingSong } from "@/lib/player/playing-song";
import { songQuery, type Line, type SongSummary } from "@/lib/songs";
import { continueAt, lineAt, type StartedSong } from "@/lib/started-songs";
import { useMediaQuery } from "@/lib/use-media-query";
import { cn } from "@/lib/utils";
import { GENDERS, wordGroups } from "@/lib/words/words";
import { RemoveStarted } from "./remove-started";

/**
 * The player at the top of Home (DESIGN.md → Layout → Home). It shows the loaded song with the line
 * that is sung right now; without one, the song somebody left (`entry`), or the song of the day.
 */
export function Stage({ song, entry, today = false }: { song: SongSummary; /** Where it was left. */ entry?: StartedSong; today?: boolean }) {
  const { current, close, translations } = usePlayingSong();
  const loaded = current?.song.id === song.id ? current : null;
  const seconds = entry?.seconds ?? 0;
  const { playing, starting, toggle } = usePlaySong(song, seconds);
  // the same answer as on the song page; with it here, a press on the button is heard at once
  const { data, isPending } = useQuery({ ...songQuery(song.slug), enabled: !loaded });
  const lines = loaded?.song.lines ?? data?.lines;
  const hasTranslations = lines?.some((line) => line.translation && !line.instrumental) ?? true;
  const controls = useRef<HTMLDivElement>(null);
  useIsStage(controls);

  const label = playing ? "Now playing" : today && !entry ? "Song of the day" : "Continue listening";
  // a song that was left goes on from there on its page too
  const page = entry && !loaded ? continueAt(entry) : `/songs/${song.slug}`;
  const Icon = playing ? Pause : Play;

  return (
    <section aria-label={label} className={stage}>
      <Light className="-top-50 -left-30 h-200 w-full max-w-250 from-violet/30" />
      <Light className="-top-20 -right-10 h-175 w-3/4 max-w-190 from-teal/20" />
      <Link href={page} prefetch={false} tabIndex={-1} aria-hidden className={cn("relative block overflow-hidden", cover)}>
        <SongCover slug={song.slug} title={song.title} decorative className="aspect-auto size-full" />
      </Link>
      <div className="relative flex min-w-0 flex-1 flex-col items-start gap-4 md:gap-5">
        <div className="flex w-full max-w-115 flex-col gap-1">
          <div className="flex min-h-(--size-icon) items-center gap-3">
            <p className="text-label text-ink-muted">{label}</p>
            {song.level && <LevelBadge level={song.level} />}
            <Link
              href={page}
              prefetch={false}
              className="group ml-auto inline-flex min-h-(--size-icon) items-center gap-1 text-label text-violet-light transition-colors duration-(--duration-instant) hover:text-ink"
            >
              All lyrics
              <ArrowRight size={16} strokeWidth={1.5} aria-hidden className="transition-transform duration-(--duration-instant) group-hover:translate-x-0.5" />
            </Link>
          </div>
          <h2 lang="de" className="font-display text-headline break-words text-ink">
            {song.title}
          </h2>
        </div>
        {loaded ? (
          <LiveSong {...loaded} showTranslation={translations.shown} />
        ) : (
          <>
            {lines ? <HeardLine line={lineAt(lines, seconds)} showTranslation={translations.shown} /> : isPending && <LineSkeleton />}
            <StillTimeline seconds={seconds} duration={song.durationMs / 1000} />
          </>
        )}
        <div ref={controls} className="flex w-full items-center gap-2">
          <button
            type="button"
            onClick={toggle}
            className="inline-flex h-(--size-control) min-w-40 items-center justify-center gap-2 rounded-pill bg-violet px-6 text-label text-ink transition-[filter,scale] duration-(--duration-instant) hover:brightness-107 active:scale-[0.97] active:brightness-90 max-md:flex-1"
          >
            {starting ? <StartingDots /> : <Icon size={16} strokeWidth={1.5} fill="currentColor" aria-hidden />}
            {playing ? "Pause" : today && !entry && !loaded ? "Start listening" : "Continue"}
          </button>
          {hasTranslations && <TranslationsButton {...translations} />}
          <FavouriteButton song={song} />
          {entry ? (
            <RemoveStarted entry={entry} />
          ) : (
            loaded && (
              <button
                type="button"
                onClick={close}
                aria-label="Close the player"
                className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted transition-colors duration-(--duration-instant) hover:text-ink"
              >
                <X size={18} strokeWidth={1.5} aria-hidden />
              </button>
            )
          )}
        </div>
      </div>
    </section>
  );
}

/** The line and the time of the sound itself, the same as in every other player. */
function LiveSong({ song, player, showTranslation }: PlayingSong & { showTranslation: boolean }) {
  const state = usePlayerState(player); // changes with every line
  const finger = useMediaQuery("(pointer: coarse)");
  return (
    <>
      {state.failed ? (
        <p role="alert" className="min-h-14 text-body text-ink">
          We couldn&apos;t play this song. Try again.
        </p>
      ) : (
        <HeardLine line={song.lines.findLast((line, i) => i <= state.lastLine && !line.instrumental) ?? lineAt(song.lines, 0)} showTranslation={showTranslation} />
      )}
      <div className="w-full max-w-115">
        <WaveTimeline player={player} duration={state.duration} playing={state.playing} onSeek={player.seekTo} size={finger ? "finger" : "bar"} />
      </div>
    </>
  );
}

/** Looks like the paused timeline, before the song is loaded. */
function StillTimeline({ seconds, duration }: { seconds: number; duration: number }) {
  const part = `${Math.min(1, seconds / duration) * 100}%`;
  return (
    <div className="flex h-8 w-full max-w-115 items-center gap-3 font-mono text-mono pointer-coarse:h-11">
      <span aria-hidden className="w-10 shrink-0 text-right text-ink">
        {formatTime(seconds)}
      </span>
      <span aria-hidden className="relative h-[3px] flex-1">
        <span className="absolute inset-x-0 top-px h-0.5 rounded-pill bg-ink/20" />
        <span className="absolute inset-y-0 left-0 rounded-pill bg-sound" style={{ width: part }} />
      </span>
      <span aria-hidden className="w-10 shrink-0 text-ink-muted">
        {formatTime(duration)}
      </span>
      <span className="sr-only">
        {spokenTime(seconds)} of {spokenTime(duration)}
      </span>
    </div>
  );
}

const stage = "relative flex flex-col gap-5 md:flex-row md:items-center md:gap-8 lg:gap-12";
const cover = "aspect-[1.35] w-full shrink-0 rounded-[20px] md:aspect-square md:w-60 md:rounded-xl lg:w-80";

/** Wide, soft light behind the song. */
function Light({ className }: { className: string }) {
  return <div aria-hidden className={cn("pointer-events-none absolute bg-radial-[closest-side] to-transparent", className)} />;
}

function HeardLine({ line, showTranslation }: { line: Line | undefined; showTranslation: boolean }) {
  if (!line) return null;
  return (
    <div className="flex min-h-15 w-full flex-col gap-1 max-md:min-h-24">
      <p lang="de" className="font-display text-display text-balance text-ink">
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
      {showTranslation && line.translation && <p className="text-translation text-teal-light">{line.translation}</p>}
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
