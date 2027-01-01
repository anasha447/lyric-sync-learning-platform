"use client";

import type { SongPlayer, SongPlayerState } from "@/lib/player/song-player";
import type { PublicSong } from "@/lib/songs";
import { useMediaQuery } from "@/lib/use-media-query";
import { Bar, SongName } from "./bar";
import { PlayButton } from "./play-button";
import { LoopButton, RepeatButton, SpeedButton, TranslationsButton, type Translations } from "./player-toggles";
import { WaveTimeline } from "./wave-timeline";

type Props = {
  song: PublicSong;
  player: SongPlayer;
  state: SongPlayerState;
  onToggle: () => void;
  onSeek: (seconds: number) => void;
  /** Null for a song without translations. */
  translations: Translations | null;
};

/**
 * The player on the song page, for learning with the song. Only one layout is mounted, so there's
 * one timeline drawing and one slider for screen readers.
 */
export function SongPlayerBar({ song, player, state, onToggle, onSeek, translations }: Props) {
  const wide = useMediaQuery("(min-width: 768px)");
  const play = <PlayButton playing={state.playing} onToggle={onToggle} />;
  const timeline = <WaveTimeline player={player} duration={state.duration} playing={state.playing} onSeek={onSeek} />;
  const loop = <LoopButton player={player} state={state} />;
  const speed = <SpeedButton player={player} state={state} />;

  if (!wide) {
    return (
      <Bar kind="song">
        <div className="flex h-(--height-player-bar) flex-col px-4 pt-1.5">
          <div className="flex h-12 items-center justify-center gap-4">
            {speed}
            {loop}
            {play}
            {translations ? <TranslationsButton {...translations} /> : <span className="w-(--size-icon)" />}
            <span className="flex w-12 justify-center">
              <RepeatButton player={player} state={state} />
            </span>
          </div>
          <WaveTimeline player={player} duration={state.duration} playing={state.playing} onSeek={onSeek} size="finger" />
        </div>
      </Bar>
    );
  }
  return (
    <Bar kind="song" className="left-(--sidebar-space) h-(--height-player-bar)">
      <SongName song={song} />
      <div className="flex min-w-0 items-center gap-4">
        {play}
        {timeline}
      </div>
      <div className="fade-in flex items-center justify-end gap-1">
        {loop}
        {speed}
        <RepeatButton player={player} state={state} />
        {translations && <TranslationsButton {...translations} />}
      </div>
    </Bar>
  );
}
