"use client";

import { Languages, Repeat, RotateCcw } from "lucide-react";
import type { ReactNode } from "react";
import { cn } from "@/lib/utils";
import type { SongPlayer, SongPlayerState } from "@/lib/player/song-player";

export type Translations = { shown: boolean; toggle: () => void };

/** A pressed toggle gets a filled card pill as well as the violet-light colour, so its state never depends on colour alone. */
export function TranslationsButton({ shown, toggle }: Translations) {
  return (
    <ToggleButton label="Show translations" pressed={shown} onClick={toggle}>
      <Languages size={20} strokeWidth={1.5} aria-hidden />
    </ToggleButton>
  );
}

type ControlProps = { player: SongPlayer; state: SongPlayerState };

export function RepeatButton({ player, state }: ControlProps) {
  return (
    <ToggleButton label="Repeat this song" pressed={state.repeat} onClick={player.toggleRepeat}>
      <Repeat size={20} strokeWidth={1.5} aria-hidden />
    </ToggleButton>
  );
}

/** For a line somebody missed, where the lyrics can't be tapped. */
export function BackButton({ player }: { player: SongPlayer }) {
  return (
    <button
      type="button"
      onClick={() => player.seekTo(Math.max(0, player.time - 5))}
      aria-label="Back 5 seconds"
      title="Back 5 seconds"
      className="relative inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill text-ink-muted transition-[color,background-color,rotate] duration-(--duration-instant) hover:bg-card/50 hover:text-ink motion-safe:active:-rotate-20"
    >
      <RotateCcw size={24} strokeWidth={1.5} aria-hidden />
      <span aria-hidden className="absolute inset-0 flex items-center justify-center pt-px font-mono text-[0.625rem] font-bold">
        5
      </span>
    </button>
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
