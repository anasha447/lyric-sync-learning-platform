"use client";

import { useQueryClient } from "@tanstack/react-query";
import { AlertCircle } from "lucide-react";
import {
  createContext, useCallback, useContext, useEffect, useLayoutEffect, useMemo, useRef, useState, useSyncExternalStore,
  type ReactNode, type RefObject,
} from "react";
import { flushSync } from "react-dom";
import { useToast } from "@/components/toast";
import { useOfferReview } from "@/lib/review/reviews";
import { songQuery, type PublicSong, type SongSummary } from "@/lib/songs";
import { useRememberSong } from "@/lib/use-started-songs";
import { keepForReload, takeAfterReload } from "./after-reload";
import { SongPlayer, type SongPlayerState } from "./song-player";
import { useLockScreen } from "./use-lock-screen";
import { SpaceKeyContext, useSpaceKey } from "./use-space-key";

export type PlayingSong = { song: PublicSong; player: SongPlayer };

type Value = {
  /** The one song that is loaded, playing or paused. Every page shows this one, at its own moment. */
  current: PlayingSong | null;
  /** Loads a song without playing it, and stops another one. The same song just stays. */
  open: (song: PublicSong) => void;
  /** Plays a song where the learner is, without leaving the page; `seconds` is where it starts. */
  play: (song: Pick<SongSummary, "id" | "slug">, seconds?: number) => void;
  /** The song that is being fetched to play it. */
  startingId: string | null;
  close: () => void;
  /** One setting for the song page and Home. */
  translations: { shown: boolean; toggle: () => void };
  /** Home's stage is the player while its controls are on the screen: a second one would only repeat it. */
  stageShown: boolean;
  setStageShown: (shown: boolean) => void;
};

const Context = createContext<Value | null>(null);

export function usePlayingSong(): Value {
  const value = useContext(Context);
  if (!value) throw new Error("usePlayingSong needs a PlayingSongProvider");
  return value;
}

/** One song and one <audio> for the whole site, so the song plays on between pages (DESIGN.md → The two players). */
export function PlayingSongProvider({ children }: { children: ReactNode }) {
  const client = useQueryClient();
  const toast = useToast();
  const audioRef = useRef<HTMLAudioElement>(null);
  const [current, setCurrent] = useState<PlayingSong | null>(null);
  const [startingId, setStartingId] = useState<string | null>(null);
  const [translationsShown, setTranslationsShown] = useState(true);
  const [stageShown, setStageShown] = useState(false);
  const currentRef = useRef<PlayingSong | null>(null);
  /** Counts what the learner asked for: a song that arrives late doesn't interrupt the next one. */
  const wish = useRef(0);

  const load = useCallback((song: PublicSong) => {
    if (currentRef.current?.song.id !== song.id) {
      currentRef.current?.player.pause(); // they share one <audio>, and the next song waits for Play
      currentRef.current = { song, player: new SongPlayer(song.lines, song.durationMs) };
      setCurrent(currentRef.current);
    }
    return currentRef.current!.player;
  }, []);

  const open = useCallback(
    (song: PublicSong) => {
      wish.current++;
      setStartingId(null);
      load(song);
    },
    [load],
  );

  const play = useCallback<Value["play"]>(
    (wanted, seconds) => {
      const mine = ++wish.current;
      setStartingId(null);
      if (currentRef.current?.song.id === wanted.id) {
        currentRef.current.player.resume();
        return;
      }
      const start = (song: PublicSong) => {
        // at once, so the sound still belongs to the learner's own click
        let player!: SongPlayer;
        flushSync(() => void (player = load(song)));
        if (seconds) player.seekTo(seconds);
        player.resume();
      };
      const query = songQuery(wanted.slug);
      const known = client.getQueryData(query.queryKey);
      if (known) {
        start(known);
        return;
      }
      currentRef.current?.player.pause();
      setStartingId(wanted.id);
      client.fetchQuery(query).then(
        (song) => {
          if (mine !== wish.current) return;
          setStartingId(null);
          start(song);
        },
        () => {
          if (mine !== wish.current) return;
          setStartingId(null);
          toast({ icon: AlertCircle, text: "We couldn't play this song. Try again." });
        },
      );
    },
    [client, load, toast],
  );

  const close = useCallback(() => {
    wish.current++;
    currentRef.current = null;
    setStartingId(null);
    setCurrent(null);
  }, []);

  useEffect(() => {
    const keep = () => keepForReload(currentRef.current);
    window.addEventListener("pagehide", keep);
    const left = takeAfterReload();
    const mine = wish.current;
    if (left) {
      client.fetchQuery(songQuery(left.slug)).then(
        (song) => {
          // the song's own page may have loaded it already; anything else the learner chose goes first
          const same = currentRef.current?.song.id === song.id && !currentRef.current.player.getState().playing && currentRef.current.player.time === 0;
          if (mine !== wish.current && !same) return;
          let player!: SongPlayer;
          flushSync(() => void (player = load(song)));
          player.seekTo(left.seconds);
          if (left.playing) player.resume(); // some browsers want a press first: then it waits, paused at its moment
        },
        () => {},
      );
    }
    return () => window.removeEventListener("pagehide", keep);
  }, [client, load]);
  const toggleTranslations = useCallback(() => setTranslationsShown((shown) => !shown), []);

  const value = useMemo<Value>(
    () => ({ current, open, play, startingId, close, translations: { shown: translationsShown, toggle: toggleTranslations }, stageShown, setStageShown }),
    [current, open, play, startingId, close, translationsShown, toggleTranslations, stageShown],
  );
  const spaceKey = useSpaceKey(current && current.player.toggle);
  return (
    <Context value={value}>
      <SpaceKeyContext value={spaceKey}>{children}</SpaceKeyContext>
      {current && (
        <>
          {/* the same element for the next song: some phones only let one play that was pressed before */}
          <audio ref={audioRef} src={current.song.audioUrl} preload="metadata" />
          <Sound key={current.song.id} audioRef={audioRef} {...current} />
        </>
      )}
    </Context>
  );
}

/** What belongs to the sound, whatever page is open. */
function Sound({ song, player, audioRef }: PlayingSong & { audioRef: RefObject<HTMLAudioElement | null> }) {
  useLayoutEffect(() => player.attach(audioRef.current), [player, audioRef]);
  useRememberSong(song, player, useOfferReview());
  useLockScreen(song, player);
  return null;
}

const nothing = () => () => {};

export function usePlayerState(player: SongPlayer): SongPlayerState {
  return useSyncExternalStore(player.subscribe, player.getState, player.getState);
}

/** What a Play button for this song needs, wherever it is: all of them agree. */
export function usePlaySong(song: Pick<SongSummary, "id" | "slug">, seconds?: number) {
  const { current, play, startingId } = usePlayingSong();
  const player = current?.song.id === song.id ? current.player : null;
  const playing = useSyncExternalStore(
    player?.subscribe ?? nothing,
    () => player?.getState().playing ?? false,
    () => false,
  );
  return {
    loaded: player !== null,
    playing,
    starting: startingId === song.id,
    toggle: () => (player ? player.toggle() : play(song, seconds)),
  };
}

/** Tells the site that this element is on the screen, so the bar at the bottom can wait (DESIGN.md → Home). */
export function useIsStage(ref: RefObject<HTMLElement | null>): void {
  const { setStageShown } = usePlayingSong();
  useLayoutEffect(() => {
    const element = ref.current;
    if (!element) return;
    const { top, bottom } = element.getBoundingClientRect();
    setStageShown(top < window.innerHeight && bottom > 0); // before the first picture, so the bar doesn't flash
    const observer = new IntersectionObserver(([entry]) => setStageShown(entry.isIntersecting), { threshold: 0.5 });
    observer.observe(element);
    return () => {
      observer.disconnect();
      setStageShown(false);
    };
  }, [ref, setStageShown]);
}
