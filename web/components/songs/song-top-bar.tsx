import { ArrowLeft } from "lucide-react";
import Link from "next/link";
import { FavouriteButton } from "@/components/favourites/favourite-button";
import type { PublicSong } from "@/lib/songs";
import { GenderLegend } from "./gender-legend";
import { SoftEdge } from "./soft-edge";
import { SongCover } from "./song-cover";

/** The top of the song page below 1024 px. It stays, and the lyrics fade out under it. */
export function SongTopBar({ song, hasGenders }: { song: PublicSong; hasGenders: boolean }) {
  return (
    <header data-covers="top" className="sticky top-0 z-20 -mx-4 -mt-8 flex h-16 items-center gap-1 pr-1.5 pl-1 md:-mx-6 md:px-4">
      <SoftEdge at="top" />
      <Link
        href="/library"
        aria-label="Back to the library"
        className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
      >
        <ArrowLeft size={22} strokeWidth={1.5} aria-hidden />
      </Link>
      <SongCover slug={song.slug} title={song.title} className="w-12 shrink-0 rounded-md" />
      <div className="min-w-0 flex-1 pl-2">
        <h1 lang="de" className="truncate font-display text-title text-ink">
          {song.title}
        </h1>
        <p className="truncate text-label text-ink-muted">{song.artist}</p>
      </div>
      <FavouriteButton song={song} />
      {hasGenders && <GenderLegend />}
    </header>
  );
}
