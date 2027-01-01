"use client";

import { useEffect } from "react";
import { usePlayingSong } from "@/lib/player/playing-song";

/** On a page with its own sound: the song pauses, and waits at the same moment. */
export function PauseSong() {
  const player = usePlayingSong().current?.player;
  useEffect(() => player?.pause(), [player]);
  return null;
}
