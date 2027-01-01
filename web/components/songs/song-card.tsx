import { Play } from "lucide-react";
import Link from "next/link";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { LevelBadge } from "@/components/level-badge";
import { formatTime, spokenTime } from "@/lib/player/controls";
import type { SongSummary } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { SongCover } from "./song-cover";

/**
 * Cover, title, level and length; deliberately no artist (DESIGN.md → Components → Song card).
 * The whole card is one link; the heart lies above it, because a button can't be inside a link. Hover lifts the cover 4 px, zooms it 1.03 inside its frame,
 * and strengthens the border.
 */
export function SongCard({ song, category }: { song: SongSummary; category?: string }) {
  return (
    <div className="group relative h-full">
      <Link
        href={`/songs/${song.slug}`}
        prefetch={false} // a click asks for the page again anyway, and every page counts (docs/TRAFFIC.md)
        className="flex h-full flex-col gap-3 rounded-lg border border-hairline bg-card p-3 transition-colors duration-(--duration-instant) hover:border-hairline-strong"
      >
        <div className="transition-transform duration-(--duration-instant) ease-out group-hover:-translate-y-1">
          <div className="relative overflow-hidden rounded-md">
            <SongCover
              slug={song.slug}
              title={song.title}
              decorative
              className="transition-transform duration-(--duration-instant) ease-out group-hover:scale-[1.03]"
            />
            <span
              aria-hidden
              className="absolute right-2 bottom-2 flex size-(--size-icon) items-center justify-center rounded-pill bg-page/80 text-ink opacity-0 transition-opacity duration-(--duration-instant) group-hover:opacity-100 group-focus-visible:opacity-100"
            >
              <Play size={20} strokeWidth={1.5} fill="currentColor" />
            </span>
          </div>
        </div>
        <p lang="de" className="line-clamp-2 font-display text-title text-ink">
          {song.title}
        </p>
        <SongFacts song={song} category={category} className="mt-auto" />
      </Link>
      <FavouriteButton
        song={song}
        onCover
        // its circle lies 8 px inside the cover, however large the button around it is: 13 px card edge + 8 px + half the circle
        className="absolute top-[calc(37px-var(--size-icon)/2)] right-[calc(37px-var(--size-icon)/2)] transition-transform duration-(--duration-instant) ease-out group-hover:-translate-y-1"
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
    <div aria-hidden className="flex flex-col gap-3 rounded-lg border border-hairline bg-card p-3">
      <div className="skeleton aspect-square rounded-md" />
      <div className="skeleton h-5 w-3/4 rounded-sm" />
      <div className="skeleton h-5 w-10 rounded-pill" />
    </div>
  );
}
