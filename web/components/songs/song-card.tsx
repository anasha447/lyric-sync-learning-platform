import Link from "next/link";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { LevelBadge } from "@/components/level-badge";
import { ProgressBar } from "@/components/home/progress-bar";
import { formatTime, spokenTime } from "@/lib/player/controls";
import type { SongSummary } from "@/lib/songs";
import { continueAt, type StartedSong } from "@/lib/started-songs";
import { cn } from "@/lib/utils";
import { CoverPlayButton } from "./cover-play-button";
import { SongCover } from "./song-cover";

/**
 * Cover, title, level and length; deliberately no artist (DESIGN.md → Components → Song card).
 * The card leads to the song page; Play and the heart lie above that link, because a button can't be inside one. A `started` song goes on where somebody stopped. Hover lifts the cover 4 px, zooms it 1.03 inside its frame.
 */
export function SongCard({ song, category, started }: { song: SongSummary; category?: string; started?: StartedSong }) {
  return (
    <div className="group relative h-full">
      <Link
        href={started ? continueAt(started) : `/songs/${song.slug}`}
        prefetch={false} // a click asks for the page again anyway, and every page counts (docs/TRAFFIC.md)
        className="flex h-full flex-col gap-3 rounded-lg bg-card p-3"
      >
        <div className="transition-transform duration-(--duration-instant) ease-out group-hover:-translate-y-1">
          <div className="relative overflow-hidden rounded-md">
            <SongCover
              slug={song.slug}
              title={song.title}
              decorative
              className="transition-transform duration-(--duration-instant) ease-out group-hover:scale-[1.03]"
            />
          </div>
        </div>
        <p lang="de" className="line-clamp-2 font-display text-title text-ink">
          {song.title}
        </p>
        {started && <ProgressBar entry={started} className="mt-auto h-[3px]" />}
        <SongFacts song={song} category={category} className={started ? undefined : "mt-auto"} />
      </Link>
      {/* as high as the cover, so the button sits in its corner */}
      <div className="pointer-events-none absolute inset-x-3 top-3 flex aspect-square items-end justify-end p-2 transition-transform duration-(--duration-instant) ease-out group-hover:-translate-y-1">
        <CoverPlayButton song={song} seconds={started?.seconds} />
      </div>
      <FavouriteButton
        song={song}
        onCover
        // its circle lies 8 px inside the cover, however large the button around it is: 12 px card edge + 8 px + half the circle
        className="absolute top-[calc(36px-var(--size-icon)/2)] right-[calc(36px-var(--size-icon)/2)] transition-transform duration-(--duration-instant) ease-out group-hover:-translate-y-1"
      />
    </div>
  );
}

/** The level, how long the song is, and between them a category where a page shows one. */
export function SongFacts({ song, category, className }: { song: Pick<SongSummary, "level" | "durationMs">; category?: string; className?: string }) {
  const seconds = song.durationMs / 1000;
  return (
    <span className={cn("flex items-center gap-3", className)}>
      {song.level && <LevelBadge level={song.level} />}
      {category && <span className="min-w-0 flex-1 truncate text-label text-ink-muted">{category}</span>}
      <span className="font-mono text-mono text-ink-muted">
        <span aria-hidden>{formatTime(seconds)}</span>
        <span className="sr-only">{spokenTime(seconds)}</span>
      </span>
    </span>
  );
}

export function SongCardSkeleton() {
  return (
    <div aria-hidden className="flex flex-col gap-3 rounded-lg bg-card p-3">
      <div className="skeleton aspect-square rounded-md" />
      <div className="skeleton h-5 w-3/4 rounded-sm" />
      <div className="skeleton h-5 w-10 rounded-pill" />
    </div>
  );
}
