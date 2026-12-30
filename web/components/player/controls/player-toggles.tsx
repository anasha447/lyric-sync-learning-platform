"use client";

import { Languages, Repeat1 } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import type { SongPlayer, SongPlayerState } from "@/lib/player/song-player";

export type Translations = { shown: boolean; toggle: () => void };

/**
 * Loop line, speed and translations. A pressed toggle gets a filled plum pill as well as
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
  const looping = state.loopLine !== null;
  return (
    <div className="flex items-center gap-1">
      <ToggleButton
        label="Loop this line"
        pressed={looping}
        disabled={!looping && state.lastLine === -1}
        onClick={player.toggleLoop}
      >
        <Repeat1 size={20} strokeWidth={1.5} aria-hidden />
      </ToggleButton>
      <button
        type="button"
        onClick={player.cycleSpeed}
        aria-label={`Speed ${state.speed} times. Change speed`}
        className={cn(
          "inline-flex h-11 min-w-14 items-center justify-center rounded-pill px-3 font-mono text-mono transition-colors duration-(--duration-instant)",
          state.speed === 1 ? "text-ink-muted hover:bg-plum/50 hover:text-ink" : "bg-plum text-violet-light",
        )}
      >
        {state.speed}×
      </button>
      {translations && (
        <ToggleButton label="Show translations" pressed={translations.shown} onClick={translations.toggle}>
          <Languages size={20} strokeWidth={1.5} aria-hidden />
        </ToggleButton>
      )}
    </div>
  );
}

function ToggleButton({
  label,
  pressed,
  disabled,
  onClick,
  children,
}: {
  label: string;
  pressed: boolean;
  disabled?: boolean;
  onClick: () => void;
  children: ReactNode;
}) {
  return (
    <button
      type="button"
      aria-label={label}
      aria-pressed={pressed}
      title={label}
      disabled={disabled}
      onClick={onClick}
      className={cn(
        "inline-flex size-11 items-center justify-center rounded-pill transition-colors duration-(--duration-instant) disabled:opacity-40",
        pressed ? "bg-plum text-violet-light" : "text-ink-muted enabled:hover:bg-plum/50 enabled:hover:text-ink",
      )}
    >
      {children}
    </button>
  );
}
