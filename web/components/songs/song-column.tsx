"use client";

import { AnimatePresence } from "motion/react";
import type { ReactNode } from "react";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import { LevelBadge } from "@/components/level-badge";
import type { PublicSong } from "@/lib/songs";
import { SongCover } from "./song-cover";

/**
 * The left side of the song page on a PC: cover, title and player (`children`). It stays while the
 * lyrics scroll. An opened word takes the cover's place, so it covers no lyrics.
 */
export function SongColumn({ song, card, children }: { song: PublicSong; card: ReactNode; children: ReactNode }) {
  return (
    <div className="sticky top-0 -mt-8 flex h-dvh flex-col justify-center gap-5">
      <div className="relative aspect-square w-full">
        <SongCover slug={song.slug} title={song.title} className="w-full rounded-[28px]" />
        <FavouriteButton song={song} onCover className="absolute top-3 right-3" />
        <AnimatePresence>{card}</AnimatePresence>
      </div>
      <div className="flex items-center gap-3">
        <div className="min-w-0 flex-1">
          <h1 lang="de" className="line-clamp-2 font-display text-headline text-ink">
            {song.title}
          </h1>
          <p className="truncate text-reading text-ink-muted">{song.artist}</p>
        </div>
        <LevelBadge level={song.level} />
      </div>
      {children}
    </div>
  );
}
