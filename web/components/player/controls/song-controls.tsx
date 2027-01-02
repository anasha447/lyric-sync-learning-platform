"use client";

import { SoftEdge } from "@/components/songs/soft-edge";
import type { SongPlayer, SongPlayerState } from "@/lib/player/song-player";
import { PlayButton } from "./play-button";
import { BackButton, RepeatButton, SpeedButton, TranslationsButton, type Translations } from "./player-toggles";
import { WaveTimeline } from "./wave-timeline";

export type SongControlsProps = {
  player: SongPlayer;
  state: SongPlayerState;
  onToggle: () => void;
  onSeek: (seconds: number) => void;
  /** Null for a song without translations. */
  translations: Translations | null;
};

function Buttons({ player, state, onToggle, translations }: Omit<SongControlsProps, "onSeek">) {
  return (
    <div className="grid grid-cols-[1fr_auto_1fr] items-center gap-4 lg:gap-5">
      <span className="flex items-center justify-end gap-2">
        <RepeatButton player={player} state={state} />
        <BackButton player={player} />
      </span>
      <PlayButton playing={state.playing} onToggle={onToggle} large />
      <span className="flex items-center gap-2">
        <SpeedButton player={player} state={state} />
        {translations && <TranslationsButton {...translations} />}
      </span>
    </div>
  );
}

/** On a PC: under the cover, beside the lyrics. */
export function SongControls({ onSeek, ...controls }: SongControlsProps) {
  const { player, state } = controls;
  return (
    <section aria-label="Player" data-player="song" className="flex flex-col gap-5">
      <WaveTimeline player={player} duration={state.duration} playing={state.playing} onSeek={onSeek} size="wide" />
      <Buttons {...controls} />
    </section>
  );
}

/** Below 1024 px: along the bottom edge, without a box. */
export function SongPlayerBar({ onSeek, ...controls }: SongControlsProps) {
  const { player, state } = controls;
  return (
    <section
      aria-label="Player"
      data-player="song"
      data-covers="bottom"
      className="fixed inset-x-0 bottom-0 z-30 pb-(--space-bottom) transition-[left] duration-(--duration-standard) ease-out md:left-(--sidebar-space)"
    >
      <SoftEdge at="bottom" />
      <div className="mx-auto h-(--height-player-bar) max-w-140 px-5">
        <WaveTimeline player={player} duration={state.duration} playing={state.playing} onSeek={onSeek} size="wide-finger" />
        <Buttons {...controls} />
      </div>
    </section>
  );
}
