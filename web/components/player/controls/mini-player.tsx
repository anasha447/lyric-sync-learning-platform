"use client";

import { X } from "lucide-react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { usePlayerState, usePlayingSong, type PlayingSong } from "@/lib/player/playing-song";
import { useMediaQuery } from "@/lib/use-media-query";
import { Bar, SongName } from "./bar";
import { PlayButton } from "./play-button";
import { RepeatButton } from "./player-toggles";
import { WaveTimeline } from "./wave-timeline";

/** The player on every page but the song's own: to listen on, and the way back to the lyrics. */
export function MiniPlayer() {
  const pathname = usePathname();
  const { current, close, stageShown } = usePlayingSong();
  if (!current || pathname === `/songs/${current.song.slug}`) return null;
  return <MiniPlayerBar {...current} onClose={close} besideSidebar={pathname !== "/"} away={stageShown} />;
}

function MiniPlayerBar({ song, player, onClose, besideSidebar, away }: PlayingSong & { onClose: () => void; besideSidebar: boolean; away: boolean }) {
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
  const repeat = <RepeatButton player={player} state={state} />;
  const closeButton = (
    <button
      type="button"
      onClick={onClose}
      aria-label="Close the player"
      className="inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted hover:text-ink"
    >
      <X size={wide ? 20 : 16} strokeWidth={1.5} aria-hidden />
    </button>
  );

  if (!wide) {
    return (
      <Bar kind="mini" away={away}>
        <div className="flex h-(--height-mini-player) flex-col pt-2">
          <div className="flex h-12 items-center gap-1 pr-1 pl-3">
            {name}
            {repeat}
            {play}
            {closeButton}
          </div>
          <div className="px-5">{timeline("strip")}</div>
        </div>
      </Bar>
    );
  }
  return (
    <Bar kind="mini" away={away} className={besideSidebar ? "left-(--sidebar-space) h-(--height-mini-player)" : "h-(--height-mini-player)"}>
      {name}
      <div className="flex min-w-0 items-center gap-4">
        {play}
        {timeline("bar")}
      </div>
      <div className="fade-in flex justify-end gap-1">
        {repeat}
        {closeButton}
      </div>
    </Bar>
  );
}
