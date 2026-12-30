"use client";

import { useState, useSyncExternalStore } from "react";
import type { TimedLine } from "./lines";
import { SongPlayer } from "./song-player";

/** One player for as long as the component lives: give the component the song as its `key`. */
export function useSongPlayer(lines: readonly TimedLine[], durationMs: number) {
  const [player] = useState(() => new SongPlayer(lines, durationMs));
  const state = useSyncExternalStore(player.subscribe, player.getState, player.getState);
  return { player, state };
}
