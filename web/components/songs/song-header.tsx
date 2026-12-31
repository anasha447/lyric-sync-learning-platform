"use client";

import { ArrowLeft } from "lucide-react";
import Link from "next/link";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { LevelBadge } from "@/components/level-badge";
import type { PublicSong } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { AmbientGlow } from "./ambient-glow";
import { GenderLegend } from "./gender-legend";
import { SongCover } from "./song-cover";

const glide = "transition-all duration-(--duration-slow) ease-out";
const bar = "border-b border-hairline bg-frame/82 backdrop-blur-[20px]";

/**
 * The top of the song page (DESIGN.md → Layout → Song page), with the ambient glow behind it.
 * Phones: a bar that stays, with Back and the legend, then a small cover beside the title.
 * PCs: a 190 px cover beside the title; once the song has `started`, it glides into a thin bar that
 * stays, so the lyrics get the room. It doesn't grow back on pause: the lyrics would jump.
 */
export function SongHeader({ song, started }: { song: PublicSong; started: boolean }) {
  const hasGenders = song.lines.some((line) => line.tokens.some((word) => word.gender));
  return (
    <>
      <AmbientGlow slug={song.slug} />

      <div data-covers="top" className={cn("sticky top-0 z-20 -mx-4 -mt-8 flex h-14 items-center justify-between px-2 md:hidden", bar)}>
        <Link
          href="/library"
          aria-label="Back to the library"
          className="inline-flex size-(--size-icon) items-center justify-center rounded-pill text-ink-muted hover:text-ink"
        >
          <ArrowLeft size={24} strokeWidth={1.5} aria-hidden />
        </Link>
        <div className="flex items-center gap-1">
          <FavouriteButton song={song} />
          {hasGenders && <GenderLegend />}
        </div>
      </div>

      <header
        data-covers="top"
        className={cn(
          "relative flex items-center gap-4 md:gap-8",
          glide,
          started
            ? "md:sticky md:top-0 md:z-20 md:-mx-6 md:-mt-8 md:gap-4 md:border-b md:border-hairline md:bg-frame/82 md:px-6 md:py-3 md:backdrop-blur-[20px] lg:-mx-8 lg:px-8"
            : "md:items-end",
        )}
      >
        <SongCover
          slug={song.slug}
          title={song.title}
          className={cn("w-[76px] shrink-0 rounded-lg", glide, started ? "md:w-10 md:rounded-sm" : "md:w-[190px]")}
        />
        <div className="flex min-w-0 flex-1 flex-col items-start gap-2">
          <h1
            lang="de"
            className={cn("max-w-full font-display text-headline text-ink", glide, started ? "md:truncate md:text-title" : "md:text-display")}
          >
            {song.title}
          </h1>
          <div className={cn("flex flex-col items-start gap-2", started && "md:hidden")}>
            <p className="font-display text-title text-ink-muted">{song.artist}</p>
            <LevelBadge level={song.level} />
          </div>
        </div>
        <div className="hidden items-center gap-2 md:flex">
          <FavouriteButton song={song} />
          {hasGenders && <GenderLegend />}
        </div>
      </header>
    </>
  );
}
