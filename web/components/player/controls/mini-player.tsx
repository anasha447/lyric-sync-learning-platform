"use client";

import { X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { usePlayerState, usePlayingSong, type PlayingSong } from "@/lib/player/playing-song";
import { useMediaQuery } from "@/lib/use-media-query";
import { Bar, SongName } from "./bar";
import { PlayButton } from "./play-button";
import { WaveTimeline } from "./wave-timeline";

/** The player on every page but the song's own: to listen on, and the way back to the lyrics. */
export function MiniPlayer() {
  const pathname = usePathname();
  const { current, close } = usePlayingSong();
  // the review plays its own lines
  if (!current || pathname === `/songs/${current.song.slug}` || pathname === "/review") return null;
  return <MiniPlayerBar {...current} onClose={close} besideSidebar={pathname !== "/"} />;
}

function MiniPlayerBar({ song, player, onClose, besideSidebar }: PlayingSong & { onClose: () => void; besideSidebar: boolean }) {
  const state = usePlayerState(player);
  const wide = useMediaQuery("(min-width: 768px)");
  const name = (
    <Link href={`/songs/${song.slug}`} prefetch={false} className="min-w-0 flex-1 rounded-sm">
      <span className="sr-only">Open the song: </span>
      <SongName song={song} note={state.failed ? "We couldn't play this song." : undefined} />
    </Link>
  );
  const play = <PlayButton playing={state.playing} onToggle={player.toggle} />;
  const timeline = (size: "bar" | "strip") => (
    <WaveTimeline player={player} duration={state.duration} playing={state.playing} onSeek={player.seekTo} size={size} />
  );
  const closeButton = (
    <button
      type="button"
      onClick={onClose}
      aria-label="Close the player"
      className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
    >
      <X size={20} strokeWidth={1.5} aria-hidden />
    </button>
  );

  if (!wide) {
    return (
      <Bar kind="mini">
        <div className="flex h-(--height-mini-player) flex-col pt-1">
          <div className="flex h-12 items-center gap-1 pr-1 pl-3">
            {name}
            {play}
            {closeButton}
          </div>
          <div className="px-4">{timeline("strip")}</div>
        </div>
      </Bar>
    );
  }
  return (
    <Bar kind="mini" className={besideSidebar ? "left-(--sidebar-space) h-(--height-mini-player)" : "h-(--height-mini-player)"}>
      {name}
      <div className="flex min-w-0 items-center gap-4">
        {play}
        {timeline("bar")}
      </div>
      <div className="fade-in flex justify-end">{closeButton}</div>
    </Bar>
  );
}
