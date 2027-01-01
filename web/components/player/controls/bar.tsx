import type { ReactNode } from "react";
import { SongCover } from "@/components/songs/song-cover";
import type { PublicSong } from "@/lib/songs";
import { cn } from "@/lib/utils";

/**
 * The bar along the bottom edge. Both players have the same places for the song, Play and the
 * timeline, so on a PC they seem to be one bar when the page changes (DESIGN.md → The two players).
 */
export function Bar({
  kind,
  away = false,
  className,
  children,
}: {
  kind: "song" | "mini";
  /** Waits below the edge, and slides in when it's needed. */
  away?: boolean;
  className?: string;
  children: ReactNode;
}) {
  return (
    <section
      aria-label="Player"
      data-player={away ? undefined : kind}
      data-covers={away ? undefined : "bottom"}
      className={cn(
        "fixed inset-x-0 bottom-0 z-30 border-t border-hairline bg-frame/82 pb-(--space-bottom) backdrop-blur-[20px] transition-[left,translate,visibility] duration-(--duration-standard) ease-out",
        "md:grid md:grid-cols-[minmax(0,1fr)_minmax(0,2fr)_minmax(0,1fr)] md:items-center md:gap-6 md:px-6",
        away && "invisible translate-y-full",
        className,
      )}
    >
      {children}
    </section>
  );
}

export function SongName({ song, note, className }: { song: PublicSong; /** In place of the artist. */ note?: string; className?: string }) {
  return (
    <span className={cn("flex min-w-0 items-center gap-3", className)}>
      <SongCover slug={song.slug} title={song.title} decorative className="w-11 shrink-0 rounded-sm" />
      <span className="flex min-w-0 flex-col">
        <span lang="de" className="truncate font-display text-title text-ink">
          {song.title}
        </span>
        <span className="truncate text-label text-ink-muted">{note ?? song.artist}</span>
      </span>
    </span>
  );
}
