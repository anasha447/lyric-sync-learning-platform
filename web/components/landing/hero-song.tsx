"use client";

import { useInView } from "motion/react";
import { useEffect, useRef, useState } from "react";
import { PlayButton } from "@/components/player/controls/play-button";
import { EXAMPLE, exampleLines, type Place } from "@/lib/landing/example";
import { heroWavePath, PHONE_WAVE, WIDE_WAVE } from "@/lib/landing/hero-wave";
import { useMediaQuery } from "@/lib/use-media-query";
import { cn } from "@/lib/utils";

/** Place, size and colour change together, as on the song page. */
const glide = "duration-(--duration-slow) ease-out";

/**
 * The track the lines glide on. --row: a small line and its gap; --active: the active line with its
 * translation and gap; --small: how much smaller the other lines are (Lyric against Lyric Active).
 */
const track =
  "relative mt-4 h-[calc(3*var(--row)+var(--active))] w-full [--active:calc(1.3*var(--text-example-active)+4px+1.4*var(--text-translation)+var(--gap))] [--gap:10px] [--row:calc(1.4*var(--text-example)+var(--gap))] [--small:0.762] md:mt-6.5 md:[--gap:12px] md:[--small:0.72]";

const heightOf = (place: Place) => (place <= 0 ? `calc(${place + 1} * var(--row))` : `calc(${place} * var(--row) + var(--active))`);

/**
 * The example song. It runs in a loop from the start: the amber moves over the wave, which stands
 * still, and the lines move through the active one. The button stops it (WCAG 2.2.2).
 */
export function HeroSong() {
  // not useReducedMotion: the server renders this page too, and must agree with the first render here
  const reduceMotion = useMediaQuery("(prefers-reduced-motion: reduce)");
  const [stopped, setStopped] = useState<boolean>();
  const playing = !(stopped ?? reduceMotion); // who wants less motion starts it themself
  const [lines, setLines] = useState(() => exampleLines(0));
  const seconds = useMediaQuery("(min-width: 768px)") ? EXAMPLE.seconds.wide : EXAMPLE.seconds.phone;
  const wave = useRef<HTMLDivElement>(null);
  const played = useRef<HTMLDivElement>(null);
  const rounds = useRef(0); // outlives the effect, so it goes on where it stopped
  const moving = useInView(wave) && playing;

  useEffect(() => {
    if (!moving) return;
    let last = performance.now();
    const tick = (time: number) => {
      rounds.current += Math.min(time - last, 100) / 1000 / seconds; // a hidden tab doesn't jump ahead
      last = time;
      if (played.current) played.current.style.clipPath = `inset(0 ${100 - (rounds.current % 1) * 100}% 0 0)`;
      const next = exampleLines(rounds.current);
      setLines((shown) => (shown[0].key === next[0].key ? shown : next));
      frame = requestAnimationFrame(tick);
    };
    let frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [moving, seconds]);

  return (
    <>
      <div className={track}>
        {lines.map(({ key, place, line: { text: [before, noun, after], colour, translation } }) => {
          const active = place === 0;
          return (
            <div
              key={key}
              aria-hidden={!active}
              data-active={active || undefined}
              style={{ transform: `translateY(${heightOf(place)})` }}
              className={cn("absolute inset-x-0 top-0 transition-[transform,opacity]", glide, (place === -2 || place === 3) && "opacity-0")}
            >
              <p
                lang="de"
                className={cn(
                  "origin-top font-display text-example-active transition-[scale,color,font-weight]",
                  glide,
                  active ? "text-ink" : "scale-(--small) font-medium text-ink-muted",
                )}
              >
                {before}
                <span className={cn("transition-colors", glide, active && colour)}>{noun}</span>
                {after}
              </p>
              <p className={cn("mt-1 text-translation text-meaning transition-opacity", glide, !active && "opacity-0")}>{translation}</p>
            </div>
          );
        })}
      </div>
      <div ref={wave} aria-hidden className="relative mt-1.5 h-16 w-full md:h-21">
        <Wave className="stroke-ink/20" />
        <div ref={played} data-played className="absolute inset-0" style={{ clipPath: "inset(0 100% 0 0)" }}>
          <Wave className="stroke-sound" />
        </div>
      </div>
      <div className="-mt-0.5 [--size-play:56px] [&_svg]:size-6.5">
        <PlayButton playing={playing} onToggle={() => setStopped(playing)} />
      </div>
    </>
  );
}

/** Drawn for two widths and stretched between them, so it is there before any script runs. */
function Wave({ className }: { className: string }) {
  return [PHONE_WAVE, WIDE_WAVE].map((wave) => (
    <svg
      key={wave.width}
      viewBox={`0 0 ${wave.width} ${wave.height}`}
      preserveAspectRatio="none"
      className={cn("absolute inset-0 size-full", wave === PHONE_WAVE ? "md:hidden" : "max-md:hidden")}
    >
      <path d={heroWavePath(wave)} fill="none" strokeWidth={3} strokeLinejoin="round" vectorEffect="non-scaling-stroke" className={className} />
    </svg>
  ));
}
