"use client";

import { Pause, Play } from "lucide-react";
import { usePlaySong } from "@/lib/player/playing-song";
import type { SongSummary } from "@/lib/songs";
import { cn } from "@/lib/utils";

/**
 * Plays a song from its card, without leaving the page. With a mouse it shows on hover and on focus;
 * fingers always see it, and so does everybody while the song plays. Amber means: this one is heard.
 */
export function CoverPlayButton({ song, seconds }: { song: SongSummary; seconds?: number }) {
  const { playing, starting, toggle } = usePlaySong(song, seconds);
  const Icon = playing ? Pause : Play;
  return (
    <button
      type="button"
      onClick={toggle}
      aria-label={`${playing ? "Pause" : "Play"} ${song.title}`}
      className={cn(
        "pointer-events-auto flex size-(--size-play) items-center justify-center rounded-pill transition-[opacity,scale] duration-(--duration-instant) active:scale-94",
        playing ? "bg-sound text-on-sound" : "bg-page/80 text-ink",
        !playing && !starting && "pointer-fine:opacity-0 pointer-fine:group-hover:opacity-100 pointer-fine:focus-visible:opacity-100",
      )}
    >
      {starting ? <StartingDots /> : <Icon size={20} strokeWidth={1.5} fill="currentColor" aria-hidden />}
    </button>
  );
}

export function StartingDots() {
  return (
    <span aria-hidden className="flex gap-1">
      {[0, 1, 2].map((i) => (
        <span key={i} className="size-1.5 rounded-pill bg-current motion-safe:animate-pulse" style={{ animationDelay: `${i * 150}ms` }} />
      ))}
    </span>
  );
}
