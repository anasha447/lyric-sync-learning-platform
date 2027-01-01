"use client";

import type { ReactNode } from "react";
import { GenderLegend } from "@/components/songs/gender-legend";
import { SoftEdge } from "@/components/songs/soft-edge";
import type { SongPlayer, SongPlayerState } from "@/lib/player/song-player";
import { PlayButton } from "./play-button";
import { RepeatButton, SpeedButton, TranslationsButton, type Translations } from "./player-toggles";
import { WaveTimeline } from "./wave-timeline";

export type SongControlsProps = {
  player: SongPlayer;
  state: SongPlayerState;
  onToggle: () => void;
  onSeek: (seconds: number) => void;
  /** Null for a song without translations. */
  translations: Translations | null;
};

function Buttons({ player, state, onToggle, translations, children }: Omit<SongControlsProps, "onSeek"> & { children?: ReactNode }) {
  return (
    <div className="grid grid-cols-[1fr_auto_1fr] items-center gap-5 lg:gap-7">
      <span className="flex justify-end gap-2 lg:gap-3">
        <SpeedButton player={player} state={state} />
        <RepeatButton player={player} state={state} />
      </span>
      <PlayButton playing={state.playing} onToggle={onToggle} large />
      <span className="flex gap-2 lg:gap-3">
        {translations && <TranslationsButton {...translations} />}
        {children}
      </span>
    </div>
  );
}

/** On a PC: under the cover, beside the lyrics. */
export function SongControls({ onSeek, hasGenders, ...controls }: SongControlsProps & { hasGenders: boolean }) {
  const { player, state } = controls;
  return (
    <section aria-label="Player" data-player="song" className="flex flex-col gap-5">
      <WaveTimeline player={player} duration={state.duration} playing={state.playing} onSeek={onSeek} size="wide" />
      <Buttons {...controls}>{hasGenders && <GenderLegend above />}</Buttons>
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
