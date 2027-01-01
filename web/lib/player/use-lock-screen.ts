"use client";

import { useEffect } from "react";
import type { PublicSong } from "@/lib/songs";
import type { SongPlayer } from "./song-player";

const COVER_PX = 512;
/** A larger step than playing makes: the learner jumped. */
const JUMP_SECONDS = 1.5;

/**
 * Shows the song on the lock screen and on the keyboard's media keys, with play, pause and the
 * timeline (Media Session). Browsers without it, or without one of the actions, leave it out.
 */
export function useLockScreen(song: PublicSong, player: SongPlayer): void {
  useEffect(() => {
    if (!("mediaSession" in navigator)) return;
    const session = navigator.mediaSession;
    let over = false;
    const show = (artwork: MediaImage[]) => {
      if (!over) session.metadata = new MediaMetadata({ title: song.title, artist: song.artist, album: "Deutify", artwork });
    };
    show([]);
    void coverPicture(song).then((src) => src && show([{ src, sizes: `${COVER_PX}x${COVER_PX}`, type: "image/png" }]));

    const actions: [MediaSessionAction, MediaSessionActionHandler][] = [
      ["play", player.resume],
      ["pause", () => player.getState().playing && player.toggle()],
      ["seekto", ({ seekTime }) => seekTime !== undefined && player.seekTo(seekTime)],
      ["seekbackward", ({ seekOffset }) => player.seekTo(Math.max(0, player.time - (seekOffset ?? 10)))],
      ["seekforward", ({ seekOffset }) => player.seekTo(Math.min(player.getState().duration, player.time + (seekOffset ?? 10)))],
    ];
    const handle = (action: MediaSessionAction, handler: MediaSessionActionHandler | null) => {
      try {
        session.setActionHandler(action, handler);
      } catch {
        // this browser doesn't know the action
      }
    };
    for (const [action, handler] of actions) handle(action, handler);

    let shown = 0;
    const tell = () => {
      const { playing, duration, speed } = player.getState();
      shown = player.time;
      session.playbackState = playing ? "playing" : "paused";
      if (duration > 0) session.setPositionState?.({ duration, playbackRate: speed, position: Math.min(shown, duration) });
    };
    tell();
    const stopStates = player.subscribe(tell);
    const stopTicks = player.onTick((seconds) => {
      if (Math.abs(seconds - shown) > JUMP_SECONDS && !player.getState().playing) tell();
      else if (seconds < shown) tell();
    });
    return () => {
      over = true;
      stopStates();
      stopTicks();
      for (const [action] of actions) handle(action, null);
      session.metadata = null;
      session.playbackState = "none";
    };
  }, [song, player]);
}

/** The cover as a picture file: the lock screen can't draw our generated ones (song-cover.tsx). */
async function coverPicture(song: PublicSong): Promise<string | null> {
  const drawn = document.querySelector(`[data-cover="${CSS.escape(song.slug)}"] svg`);
  if (!drawn) return null;
  const styles = getComputedStyle(document.documentElement);
  const svg = drawn.cloneNode(true) as SVGElement;
  svg.setAttribute("width", String(COVER_PX));
  svg.setAttribute("height", String(COVER_PX));
  const text = new XMLSerializer().serializeToString(svg).replace(/var\((--[\w-]+)\)/g, (_, name: string) => styles.getPropertyValue(name).trim());
  const image = new Image();
  image.src = `data:image/svg+xml,${encodeURIComponent(text)}`;
  try {
    await image.decode();
    const canvas = document.createElement("canvas");
    canvas.width = canvas.height = COVER_PX;
    canvas.getContext("2d")?.drawImage(image, 0, 0);
    return canvas.toDataURL("image/png");
  } catch {
    return null; // title and artist are enough
  }
}
