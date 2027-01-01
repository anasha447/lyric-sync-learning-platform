"use client";

import { useInfiniteQuery } from "@tanstack/react-query";
import { ArrowRight, Play } from "lucide-react";
import { motion, useReducedMotion } from "motion/react";
import Link from "next/link";
import type { ReactNode } from "react";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { AmbientGlow } from "@/components/songs/ambient-glow";
import { SongCard, SongCardSkeleton, SongFacts } from "@/components/songs/song-card";
import { SongCover } from "@/components/songs/song-cover";
import { LevelBadge } from "@/components/level-badge";
import { songOfTheDay, songsByLevel } from "@/lib/home";
import { CONTINUE_HASH, type LastSong } from "@/lib/last-song";
import { duration, ease, staggerDelay } from "@/lib/motion";
import { formatTime, spokenTime } from "@/lib/player/controls";
import { songListQuery, type SongSummary } from "@/lib/songs";
import { useLastSong } from "@/lib/use-last-song";

const PER_LEVEL = 5;
const primary =
  "inline-flex h-(--size-control) items-center gap-2 rounded-pill bg-violet px-6 text-label text-ink transition-colors duration-(--duration-instant) hover:bg-violet/90";

/** Home (DESIGN.md → Layout → Home). Reviews due and "for your level" follow with accounts and onboarding. */
export function HomeScreen() {
  const last = useLastSong();
  const query = useInfiniteQuery(songListQuery(undefined));
  const songs = query.data?.pages[0]?.items ?? [];
  const today = songOfTheDay(songs, new Date(), last?.slug);

  return (
    <div className="relative flex flex-col gap-12">
      {today && <AmbientGlow slug={today.slug} />}
      <div className="relative flex flex-col gap-6">
        <div className="flex flex-col gap-1">
          <h1 className="font-display text-headline text-ink">{last ? "Welcome back" : "Learn German with songs."}</h1>
          {!last && <p className="text-body text-ink-muted">Each line lights up as it&apos;s sung, and every word explains itself.</p>}
        </div>
        {last && <ContinueCard song={last} />}
        {query.isPending ? (
          <TodaySkeleton />
        ) : query.isError ? (
          <div role="alert" className="flex flex-col items-start gap-4 rounded-lg border border-hairline bg-frame p-6">
            <p className="text-body text-ink-muted">We couldn&apos;t load the songs.</p>
            <button type="button" onClick={() => void query.refetch()} className={primary}>
              Try again
            </button>
          </div>
        ) : today ? (
          <TodayCard song={today} />
        ) : (
          <p className="text-body text-ink-muted">Songs appear here as soon as they&apos;re published.</p>
        )}
      </div>

      {query.isPending ? (
        <ul aria-hidden className={row}>
          {[0, 1, 2].map((i) => (
            <li key={i} className={cell}>
              <SongCardSkeleton />
            </li>
          ))}
        </ul>
      ) : (
        <div className="relative flex flex-wrap gap-x-6 gap-y-12">
          {songsByLevel(songs, PER_LEVEL).map(({ level, songs: ofLevel }, i) => (
            <Rise key={level} index={i}>
              <section aria-labelledby={`level-${level}`} className="flex flex-col gap-4">
                <div className="flex min-h-11 items-center justify-between gap-6">
                  <h2 id={`level-${level}`} className="font-display text-title text-ink">
                    {level} songs
                  </h2>
                  <Link
                    href={`/library?level=${level}`}
                    className="inline-flex h-(--size-control) items-center gap-1 rounded-pill px-3 text-label text-violet-light hover:bg-card"
                  >
                    See all<span className="sr-only"> {level} songs</span>
                    <ArrowRight size={16} strokeWidth={1.5} aria-hidden />
                  </Link>
                </div>
                <ul className={row}>
                  {ofLevel.map((song) => (
                    <li key={song.slug} className={cell}>
                      <SongCard song={song} />
                    </li>
                  ))}
                </ul>
              </section>
            </Rise>
          ))}
        </div>
      )}
    </div>
  );
}

/** Two cards beside each other on phones; from tablets on, cards of one size in a row that wraps. */
const row = "grid grid-cols-2 gap-4 md:flex md:flex-wrap lg:gap-6";
const cell = "*:h-full md:w-52";

function Rise({ index, children }: { index: number; children: ReactNode }) {
  const reduceMotion = useReducedMotion() ?? false;
  return (
    <motion.div
      initial={reduceMotion ? { opacity: 0 } : { opacity: 0, y: 8 }}
      animate={{ opacity: 1, y: 0, transition: { duration: duration.slow, ease: ease.out, delay: staggerDelay(index) } }}
      className="w-full md:w-auto"
    >
      {children}
    </motion.div>
  );
}

function TodayCard({ song }: { song: SongSummary }) {
  return (
    <section
      aria-label="Song of the day"
      className="flex flex-col gap-6 rounded-lg border border-hairline bg-frame/82 p-4 md:flex-row md:items-center md:gap-8 md:p-6"
    >
      <SongCover slug={song.slug} title={song.title} className="w-full shrink-0 rounded-lg max-md:aspect-[3/2] md:w-[280px]" />
      <div className="flex min-w-0 flex-col items-start gap-4">
        <p className="text-label text-ink-muted">Song of the day</p>
        <h2 lang="de" className="max-w-full font-display text-display text-balance text-ink">
          {song.title}
        </h2>
        <SongFacts song={song} />
        <p className="max-w-[45ch] text-body text-ink-muted">Each line lights up as it&apos;s sung. Look up any word to see what it means.</p>
        <div className="flex items-center gap-2">
          <Link href={`/songs/${song.slug}`} prefetch={false} className={primary}>
            <Play size={18} strokeWidth={1.5} fill="currentColor" aria-hidden />
            Open the song
          </Link>
          <FavouriteButton song={song} />
        </div>
      </div>
    </section>
  );
}

function TodaySkeleton() {
  return (
    <div aria-busy="true" aria-label="Loading the songs" className="flex flex-col gap-6 rounded-lg border border-hairline bg-frame p-4 md:flex-row md:items-center md:gap-8 md:p-6">
      <div className="skeleton aspect-[3/2] w-full shrink-0 rounded-lg md:aspect-square md:w-[280px]" />
      <div className="flex flex-1 flex-col gap-4">
        <div className="skeleton h-12 w-2/3 rounded-md" />
        <div className="skeleton h-5 w-24 rounded-sm" />
        <div className="skeleton h-11 w-40 rounded-pill" />
      </div>
    </div>
  );
}

function ContinueCard({ song }: { song: LastSong }) {
  return (
    <Link
      href={`/songs/${song.slug}${CONTINUE_HASH}`}
      prefetch={false}
      className="group flex items-center gap-4 rounded-lg border border-hairline bg-card p-3 transition-colors duration-(--duration-instant) hover:border-hairline-strong"
    >
      <SongCover slug={song.slug} title={song.title} decorative className="w-20 shrink-0 rounded-md" />
      <span className="flex min-w-0 flex-1 flex-col gap-2">
        <span className="text-label text-ink-muted">Continue listening</span>
        <span className="flex items-center gap-3">
          <span lang="de" className="truncate font-display text-title text-ink">
            {song.title}
          </span>
          <LevelBadge level={song.level} />
        </span>
        <span className="flex items-center gap-3">
          <span aria-hidden className="h-1 flex-1 overflow-hidden rounded-pill bg-hairline-strong">
            <span className="block h-full rounded-pill bg-violet-light" style={{ width: `${(song.seconds / song.duration) * 100}%` }} />
          </span>
          <span className="font-mono text-mono text-ink-muted">
            <span aria-hidden>
              {formatTime(song.seconds)} / {formatTime(song.duration)}
            </span>
            <span className="sr-only">
              {spokenTime(song.seconds)} of {spokenTime(song.duration)}
            </span>
          </span>
        </span>
      </span>
      <span aria-hidden className="mr-1 hidden size-(--size-icon) shrink-0 items-center justify-center rounded-pill bg-page/80 text-ink md:flex">
        <Play size={20} strokeWidth={1.5} fill="currentColor" />
      </span>
    </Link>
  );
}
