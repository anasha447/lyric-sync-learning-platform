"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useEffect, useMemo, useRef, useSyncExternalStore } from "react";
import { getJson, sendJson } from "./api";
import { LEARNER, useAccount } from "./auth/use-session";
import type { SongPlayer } from "./player/song-player";
import { rememberHeard } from "./review/guest-words";
import { REVIEW_COUNT } from "./review/reviews";
import type { PublicSong, SongSummary } from "./songs";
import {
  changeGuestSongs,
  completed,
  GUEST_SONGS_CHANGED,
  GUEST_SONGS_KEY,
  lastPlayedFirst,
  parseGuestSongs,
  placeIn,
  played,
  removed,
  restored,
  summaryOf,
  type StartedSong,
} from "./started-songs";

/** Below the learner's key, so it is forgotten with everything else when somebody signs out. */
export const STARTED = [...LEARNER, "started"] as const;

const onGuestChange = (changed: () => void) => {
  window.addEventListener("storage", changed); // another tab
  window.addEventListener(GUEST_SONGS_CHANGED, changed);
  return () => {
    window.removeEventListener("storage", changed);
    window.removeEventListener(GUEST_SONGS_CHANGED, changed);
  };
};
const storedText = () => {
  try {
    return localStorage.getItem(GUEST_SONGS_KEY);
  } catch {
    return null;
  }
};
const parsed = (text: string | null) => {
  try {
    return parseGuestSongs(JSON.parse(text ?? "null")).started;
  } catch {
    return [];
  }
};

/** What is under "Continue listening", the last played first; undefined while we don't know yet. */
export function useStartedSongs(): StartedSong[] | undefined {
  const account = useAccount();
  const text = useSyncExternalStore(onGuestChange, storedText, () => null);
  const ofGuest = useMemo(() => parsed(text), [text]);
  const { data, isError } = useQuery({
    queryKey: STARTED,
    enabled: Boolean(account),
    queryFn: async ({ signal }) => {
      const started = await getJson<{ song: SongSummary; positionMs: number; playedAt: string }[]>("/api/continue-listening", { signal });
      return started.map(({ song, positionMs, playedAt }) => ({ song, seconds: positionMs / 1000, playedAt }));
    },
  });
  if (account === undefined) return undefined;
  if (account === null) return ofGuest;
  return data ?? (isError ? [] : undefined); // without it, Home still has its other songs
}

/** Takes a song out of "Continue listening", and back in ("Undo"). The page changes at once. */
export function useRemoveStarted(onProblem: () => void) {
  const account = useAccount();
  const client = useQueryClient();
  const show = (change: (songs: StartedSong[]) => StartedSong[]) =>
    client.setQueryData<StartedSong[]>(STARTED, (songs) => songs && change(songs));
  const takeOut = (entry: StartedSong) => show((songs) => songs.filter(({ song }) => song.id !== entry.song.id));
  const putBack = (entry: StartedSong) => show((songs) => lastPlayedFirst([...songs.filter(({ song }) => song.id !== entry.song.id), entry]));

  return {
    remove: async (entry: StartedSong) => {
      if (!account) return changeGuestSongs((kept) => removed(kept, entry.song.id, new Date()));
      await client.cancelQueries({ queryKey: STARTED });
      takeOut(entry);
      await sendJson("DELETE", `/api/continue-listening/${entry.song.id}`).catch(() => {
        putBack(entry);
        onProblem();
      });
    },
    restore: async (entry: StartedSong) => {
      if (!account) return changeGuestSongs((kept) => restored(kept, entry.song.id));
      await client.cancelQueries({ queryKey: STARTED });
      putBack(entry);
      await sendJson("DELETE", `/api/continue-listening/${entry.song.id}/removal`).catch(() => {
        takeOut(entry);
        onProblem();
      });
    },
  };
}

/** Before that, somebody only looked in. */
const COUNTS_AFTER_SECONDS = 10;
/** The last seconds are often silent, and many people stop there. */
const OVER_BEFORE_END_SECONDS = 5;
/** A finished song that plays from here is listened to again. */
const STARTS_AGAIN_SECONDS = 5;
const GUEST_SAVES_EVERY_SECONDS = 5;

/**
 * Remembers how far the song has played and when it is finished, and goes on from the place in the
 * address (#at=42). Call it after the player is attached to its <audio>. `onFinished` is for learners,
 * once the server knows.
 */
export function useRememberSong(song: PublicSong, player: SongPlayer, onFinished: () => void): void {
  const client = useQueryClient();
  const account = useAccount();
  const who = useRef(account);
  useEffect(() => void (who.current = account), [account]);
  const finishedRef = useRef(onFinished);
  useEffect(() => void (finishedRef.current = onFinished));

  useEffect(() => {
    const place = placeIn(window.location.hash);
    if (place !== null) {
      player.seekTo(place);
      // the click on "Continue" is the learner's own Play; after a reload the browser may refuse it
      player.resume();
    }
  }, [song, player]);

  useEffect(() => {
    let now = player.time;
    let playedFor = 0;
    let savedAt: number | null = null;
    let finished = false;

    const report = (method: "PUT" | "POST", path: string, body?: unknown) =>
      // a lost report costs at most a little of the song: nothing to tell the learner
      void sendJson(method, path, body, { keepalive: true }).then(
        () => {
          void client.invalidateQueries({ queryKey: STARTED });
          void client.invalidateQueries({ queryKey: REVIEW_COUNT }); // the song has brought words
          if (method === "POST") finishedRef.current();
        },
        () => {},
      );
    const save = () => {
      if (playedFor < COUNTS_AFTER_SECONDS || finished || savedAt === now) return;
      if (savedAt === null && who.current === null) rememberHeard(song.slug);
      savedAt = now;
      if (who.current) report("PUT", `/api/continue-listening/${song.id}`, { positionMs: Math.round(now * 1000) });
      else if (who.current === null) changeGuestSongs((kept) => played(kept, summaryOf(song), now, new Date()));
    };
    const finish = () => {
      finished = true;
      if (who.current) report("POST", `/api/progress/songs/${song.id}/complete`);
      else if (who.current === null) {
        rememberHeard(song.slug);
        changeGuestSongs((kept) => completed(kept, song.id));
      }
    };

    const stopTicks = player.onTick((seconds) => {
      const step = seconds - now;
      now = seconds;
      if (!player.getState().playing) return;
      if (step > 0 && step < 2) playedFor += step; // a jump isn't listening
      if (finished && seconds < STARTS_AGAIN_SECONDS) [finished, playedFor, savedAt] = [false, 0, null];
      if (playedFor < COUNTS_AFTER_SECONDS || finished) return;
      if (seconds >= player.getState().duration - OVER_BEFORE_END_SECONDS) finish();
      // the browser's own storage is cheap; the server hears the first time, on pause and at the end
      else if (savedAt === null || (!who.current && Math.abs(seconds - savedAt) >= GUEST_SAVES_EVERY_SECONDS)) save();
    });
    let playing = false;
    const stopStates = player.subscribe(() => {
      if (playing && !player.getState().playing) save();
      playing = player.getState().playing;
    });
    window.addEventListener("pagehide", save);
    return () => {
      stopTicks();
      stopStates();
      window.removeEventListener("pagehide", save);
      save();
    };
  }, [song, player, client]);
}
