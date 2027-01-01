"use client";

import type { SongPlayer, SongPlayerState } from "@/lib/player/song-player";
import type { PublicSong } from "@/lib/songs";
import { useMediaQuery } from "@/lib/use-media-query";
import { Bar, SongName } from "./bar";
import { PlayButton } from "./play-button";
import { RepeatButton, SpeedButton, TranslationsButton, type Translations } from "./player-toggles";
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
  const repeat = <RepeatButton player={player} state={state} />;
  const speed = <SpeedButton player={player} state={state} />;

  if (!wide) {
    return (
      <Bar kind="song">
        <div className="flex h-(--height-player-bar) flex-col px-4 pt-1.5">
          <div className="grid h-12 grid-cols-[1fr_auto_1fr] items-center gap-5">
            <span className="flex justify-end gap-2">
              {speed}
              {repeat}
            </span>
            {play}
            <span className="flex">{translations && <TranslationsButton {...translations} />}</span>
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
        {speed}
        {repeat}
        {translations && <TranslationsButton {...translations} />}
      </div>
    </Bar>
  );
}
