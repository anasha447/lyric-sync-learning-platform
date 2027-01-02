"use client";

import { AlertCircle } from "lucide-react";
import { useCallback, useEffect, useRef, useState } from "react";
import { useToast } from "@/components/toast";
import { usePlayingSong } from "./playing-song";

type Sound = { audioUrl: string; startMs: number; endMs: number };

/**
 * Plays single lines of any song, one at a time, without opening the song. A song that was playing
 * stops, and waits until the learner presses Play; when it plays again, the line stops.
 */
export function useLineSound() {
  const { current } = usePlayingSong();
  const toast = useToast();
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const frame = useRef(0);
  const [playingId, setPlayingId] = useState<string | null>(null);

  const stop = useCallback(() => {
    cancelAnimationFrame(frame.current);
    audioRef.current?.pause();
    setPlayingId(null);
  }, []);
  useEffect(() => stop, [stop]);

  const songPlayer = current?.player;
  useEffect(() => {
    if (!songPlayer) return;
    let before = songPlayer.getState().playing;
    return songPlayer.subscribe(() => {
      const { playing } = songPlayer.getState();
      if (playing && !before) stop();
      before = playing;
    });
  }, [songPlayer, stop]);

  /** The same line again, from its start. `speed` below 1 is slower. */
  const play = (id: string, { audioUrl, startMs, endMs }: Sound, speed = 1) => {
    stop();
    songPlayer?.pause();
    const audio = (audioRef.current ??= new Audio());
    if (audio.getAttribute("src") !== audioUrl) audio.setAttribute("src", audioUrl);
    audio.currentTime = startMs / 1000;
    audio.playbackRate = speed;
    const watch = () => {
      if (audio.ended || audio.currentTime * 1000 >= endMs) stop();
      else frame.current = requestAnimationFrame(watch);
    };
    setPlayingId(id);
    frame.current = requestAnimationFrame(watch);
    audio.play().catch((error: unknown) => {
      if (error instanceof DOMException && error.name === "AbortError") return; // stopped before it began
      stop();
      toast({ icon: AlertCircle, text: "We couldn't play this line. Try again." });
    });
  };
  const toggle = (id: string, sound: Sound) => (playingId === id ? stop() : play(id, sound));
  return { playingId, toggle, play, stop };
}
