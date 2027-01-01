"use client";

import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState, useSyncExternalStore, type ReactNode } from "react";
import type { PublicSong } from "@/lib/songs";
import { useRememberSong } from "@/lib/use-started-songs";
import { SongPlayer, type SongPlayerState } from "./song-player";
import { useLockScreen } from "./use-lock-screen";

export type PlayingSong = { song: PublicSong; player: SongPlayer };

type Value = {
  /** The one song that is loaded, playing or paused. */
  current: PlayingSong | null;
  /** Loads a song without playing it, and stops another one. The same song just stays. */
  open: (song: PublicSong) => void;
  close: () => void;
};

const Context = createContext<Value>({ current: null, open: () => {}, close: () => {} });

export const usePlayingSong = () => useContext(Context);

/** One song and one <audio> for the whole site, so the song plays on between pages (DESIGN.md → The two players). */
export function PlayingSongProvider({ children }: { children: ReactNode }) {
  const [current, setCurrent] = useState<PlayingSong | null>(null);
  const open = useCallback(
    (song: PublicSong) =>
      setCurrent((now) => (now?.song.id === song.id ? now : { song, player: new SongPlayer(song.lines, song.durationMs) })),
    [],
  );
  const close = useCallback(() => setCurrent(null), []);
  const value = useMemo(() => ({ current, open, close }), [current, open, close]);
  return (
    <Context value={value}>
      {children}
      {current && <Sound key={current.song.id} {...current} />}
    </Context>
  );
}

/** What is heard; the players are only its controls. */
function Sound({ song, player }: PlayingSong) {
  const audioRef = useRef<HTMLAudioElement>(null);
  useEffect(() => player.attach(audioRef.current), [player]);
  useRememberSong(song, player);
  useLockScreen(song, player);
  return <audio ref={audioRef} src={song.audioUrl} preload="metadata" />;
}

const nothing = () => () => {};

export function usePlayerState(player: SongPlayer): SongPlayerState {
  return useSyncExternalStore(player.subscribe, player.getState, player.getState);
}

/** Whether this song is the loaded one, and how to play it on. */
export function useIsLoaded(songId: string): { playing: boolean; resume: () => void } | null {
  const { current } = usePlayingSong();
  const player = current?.song.id === songId ? current.player : null;
  const playing = useSyncExternalStore(
    player?.subscribe ?? nothing,
    () => player?.getState().playing ?? false,
    () => false,
  );
  return player && { playing, resume: player.resume };
}
