"use client";

import { useReducedMotion } from "motion/react";
import { useEffect, useRef, useState, type KeyboardEvent, type PointerEvent } from "react";
import { formatTime, seekForKey, spokenTime, timeAtPointer } from "@/lib/player/controls";
import type { SongPlayer } from "@/lib/player/song-player";
import { isStill, moveWave, startWave, wavePath, type WaveMotion } from "@/lib/player/wave";
import { cn } from "@/lib/utils";

const DRAW_HEIGHT = 12; // 8 px drawing area plus room for the 3 px stroke
const MID = DRAW_HEIGHT / 2;

/**
 * The timeline (DESIGN.md → Motion → signature 3 and Components → Wave timeline): the
 * played part is a flowing sine wave while playing that flattens into a straight line on
 * pause; the rest is a faint straight line. Drawn straight into the SVG on animation
 * frames, and only while something moves.
 */
export function WaveTimeline({
  player,
  duration,
  playing,
  onSeek,
  size = "bar",
}: {
  player: SongPlayer;
  duration: number;
  playing: boolean;
  onSeek: (seconds: number) => void;
  /**
   * "finger": with room for a finger. "strip": the phone's mini player, without times.
   * "wide" and "wide-finger": the song page, a taller wave with the times below it.
   */
  size?: "bar" | "finger" | "strip" | "wide" | "wide-finger";
}) {
  const showTimes = size !== "strip";
  const wide = size === "wide" || size === "wide-finger";
  const height = wide ? 1.5 : 1;
  const reduceMotion = useReducedMotion() ?? false;
  const trackRef = useRef<HTMLDivElement>(null);
  const playedRef = useRef<SVGPathElement>(null);
  const restRef = useRef<SVGLineElement>(null);
  const thumbRef = useRef<HTMLSpanElement>(null);
  const elapsedRef = useRef<HTMLSpanElement>(null);
  // outlives the effect below, so the wave eases out on pause instead of starting again flat
  const waveRef = useRef<WaveMotion | null>(null);
  const [width, setWidth] = useState(0);
  const [dragging, setDragging] = useState(false);

  useEffect(() => {
    const track = trackRef.current;
    if (!track) return;
    const observer = new ResizeObserver(([entry]) => setWidth(entry.contentRect.width));
    observer.observe(track);
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    let frame = 0;
    let shownSecond = -1;
    const flowing = playing && !reduceMotion;

    const render = () => {
      const now = performance.now();
      // with reduced motion the wave is always a straight line, at once
      const wave = reduceMotion || !waveRef.current ? startWave(flowing, now) : moveWave(waveRef.current, flowing, now);
      waveRef.current = wave;

      const current = player.time;
      const x = duration > 0 ? Math.min(width, (current / duration) * width) : 0;
      playedRef.current?.setAttribute("d", wavePath(x, MID, wave.amplitude * height, wave.phase));
      restRef.current?.setAttribute("x1", String(x));
      if (thumbRef.current) thumbRef.current.style.transform = `translateX(${x}px)`;

      const second = Math.floor(current);
      if (second !== shownSecond) {
        shownSecond = second;
        if (elapsedRef.current) elapsedRef.current.textContent = formatTime(current);
        trackRef.current?.setAttribute("aria-valuenow", String(second));
        trackRef.current?.setAttribute("aria-valuetext", `${spokenTime(current)} of ${spokenTime(duration)}`);
      }
      return playing || !isStill(wave);
    };

    const loop = () => {
      frame = render() ? requestAnimationFrame(loop) : 0;
    };
    // (re)start drawing: on mount, on play/pause, and when paused but seeked
    const wake = () => {
      if (!frame) frame = requestAnimationFrame(loop);
    };
    wake();
    const stopListening = player.onTick(wake);
    return () => {
      cancelAnimationFrame(frame);
      stopListening();
    };
  }, [player, duration, playing, reduceMotion, width, height]);

  const seekToPointer = (event: PointerEvent<HTMLDivElement>) => {
    const rect = event.currentTarget.getBoundingClientRect();
    onSeek(timeAtPointer(event.clientX, rect, duration));
  };

  const onKeyDown = (event: KeyboardEvent<HTMLDivElement>) => {
    const target = seekForKey(event.key, player.time, duration);
    if (target === null) return;
    event.preventDefault();
    onSeek(target);
  };

  return (
    <div className={cn("w-full min-w-0 items-center", wide ? "grid grid-cols-2" : "flex gap-3")}>
      {showTimes && (
        <span ref={elapsedRef} className={cn("w-10 shrink-0 font-mono text-mono text-ink", wide ? "order-1" : "text-right")}>
          0:00
        </span>
      )}
      <div
        ref={trackRef}
        role="slider"
        tabIndex={0}
        aria-label="Song position"
        aria-valuemin={0}
        aria-valuemax={Math.floor(duration)}
        aria-valuenow={0}
        aria-valuetext={`0 seconds of ${spokenTime(duration)}`}
        data-dragging={dragging || undefined}
        onPointerDown={(event) => {
          event.currentTarget.setPointerCapture(event.pointerId);
          setDragging(true);
          seekToPointer(event);
        }}
        onPointerMove={(event) => dragging && seekToPointer(event)}
        onPointerUp={() => setDragging(false)}
        onPointerCancel={() => setDragging(false)}
        onKeyDown={onKeyDown}
        className={cn(
          "group relative flex min-w-0 flex-1 cursor-pointer touch-none items-center rounded-sm",
          { bar: "h-8", finger: "h-11", strip: "h-6", wide: "h-8", "wide-finger": "h-11" }[size],
          wide && "col-span-2",
        )}
      >
        <svg width="100%" height={DRAW_HEIGHT} className="overflow-visible" aria-hidden>
          <line ref={restRef} x1={0} x2={width} y1={MID} y2={MID} className="stroke-ink/20" strokeWidth={2} strokeLinecap="round" />
          <path ref={playedRef} fill="none" className="stroke-sound" strokeWidth={3} strokeLinecap="round" strokeLinejoin="round" />
        </svg>
        <span
          ref={thumbRef}
          aria-hidden
          className="pointer-events-none absolute top-1/2 left-0 -mt-1.25 -ml-1.25 size-2.5 rounded-pill bg-sound opacity-0 transition-opacity duration-(--duration-instant) group-hover:opacity-100 group-focus-visible:opacity-100 group-data-dragging:opacity-100"
        />
      </div>
      {showTimes && <span className={cn("w-10 shrink-0 font-mono text-mono text-ink-muted", wide && "order-1 justify-self-end text-right")}>{formatTime(duration)}</span>}
    </div>
  );
}
