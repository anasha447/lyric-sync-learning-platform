"use client";

import { useEffect, useMemo, useSyncExternalStore } from "react";
import { CONTINUE_HASH, LAST_SONG_KEY, parseLastSong, readLastSong, rememberSong, type LastSong } from "./last-song";
import type { SongPlayer } from "./player/song-player";
import type { PublicSong } from "./songs";

const onOtherTab = (changed: () => void) => {
  window.addEventListener("storage", changed);
  return () => window.removeEventListener("storage", changed);
};

const stored = () => {
  try {
    return localStorage.getItem(LAST_SONG_KEY);
  } catch {
    return null;
  }
};

/** The song to go on with; null on the server and on a first visit. */
export function useLastSong(): LastSong | null {
  const raw = useSyncExternalStore(onOtherTab, stored, () => null);
  return useMemo(() => parseLastSong(raw), [raw]);
}

const SAVE_EVERY_SECONDS = 5;

/**
 * Remembers how far the song has played, and with #continue in the address goes on from there.
 * Call it after the player is attached to its <audio>.
 */
export function useRememberSong(song: PublicSong, player: SongPlayer): void {
  useEffect(() => {
    const last = readLastSong();
    if (window.location.hash === CONTINUE_HASH && last?.slug === song.slug) {
      player.seekTo(last.seconds);
      // the click on "Continue" is the learner's own Play; after a reload the browser may refuse it
      player.toggle();
    }

    let savedAt = 0;
    const save = () => rememberSong(song, player.time, player.getState().duration);
    const stopTicks = player.onTick((seconds) => {
      if (!player.getState().playing || Math.abs(seconds - savedAt) < SAVE_EVERY_SECONDS) return;
      savedAt = seconds;
      save();
    });
    let playing = false;
    const stopStates = player.subscribe(() => {
      if (playing && !player.getState().playing) save();
      playing = player.getState().playing;
    });
    return () => {
      stopTicks();
      stopStates();
    };
  }, [song, player]);
}
