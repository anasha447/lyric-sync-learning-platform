"use client";

import { Languages, Repeat1 } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import type { SongPlayer, SongPlayerState } from "@/lib/player/song-player";

export type Translations = { shown: boolean; toggle: () => void };

/**
 * Loop line, speed and translations. A pressed toggle gets a filled card pill as well as
 * the violet-light colour, so its state never depends on colour alone.
 */
export function PlayerToggles({
  player,
  state,
  translations,
}: {
  player: SongPlayer;
  state: SongPlayerState;
  /** Null for a song without translations. */
  translations: Translations | null;
}) {
  return (
    <div className="flex items-center gap-1">
      <LoopButton player={player} state={state} />
      <SpeedButton player={player} state={state} />
      {translations && (
        <ToggleButton label="Show translations" pressed={translations.shown} onClick={translations.toggle}>
          <Languages size={20} strokeWidth={1.5} aria-hidden />
        </ToggleButton>
      )}
    </div>
  );
}

type ControlProps = { player: SongPlayer; state: SongPlayerState };

export function LoopButton({ player, state }: ControlProps) {
  return (
    <ToggleButton label="Loop this line" pressed={state.loopLine !== null} onClick={player.toggleLoop}>
      <Repeat1 size={20} strokeWidth={1.5} aria-hidden />
    </ToggleButton>
  );
}

export function SpeedButton({ player, state }: ControlProps) {
  return (
    <button
      type="button"
      onClick={player.cycleSpeed}
      aria-label={`Speed ${state.speed} times. Change speed`}
      className={cn(
        "inline-flex h-(--size-icon) w-12 shrink-0 items-center justify-center rounded-pill font-mono text-mono transition-colors duration-(--duration-instant)",
        state.speed === 1 ? "text-ink-muted hover:bg-card/50 hover:text-ink" : "bg-card text-violet-light",
      )}
    >
      {state.speed}×
    </button>
  );
}

function ToggleButton({
  label,
  pressed,
  onClick,
  children,
}: {
  label: string;
  pressed: boolean;
  onClick: () => void;
  children: ReactNode;
}) {
  return (
    <button
      type="button"
      aria-label={label}
      aria-pressed={pressed}
      title={label}
      onClick={onClick}
      className={cn(
        "inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill transition-colors duration-(--duration-instant)",
        pressed ? "bg-card text-violet-light" : "text-ink-muted hover:bg-card/50 hover:text-ink",
      )}
    >
      {children}
    </button>
  );
}
