"use client";

import { useReducedMotion } from "motion/react";
import { useEffect, useRef, useState } from "react";
import { PlayButton } from "@/components/player/controls/play-button";
import { EXAMPLE, exampleLine } from "@/lib/landing/example";
import { heroWavePath } from "@/lib/landing/hero-wave";
import { cn } from "@/lib/utils";

/** How fast the wave flows, in radians a second. */
const FLOW = 3;

/** The example song: its lines light up one after another over the large wave. */
export function HeroSong() {
  const reduceMotion = useReducedMotion() ?? false;
  const [playing, setPlaying] = useState(false);
  const [line, setLine] = useState(exampleLine(EXAMPLE.startAt));
  const wave = useRef<SVGSVGElement>(null);
  const played = useRef<SVGPathElement>(null);
  const rest = useRef<SVGPathElement>(null);
  // outlives the effect, so a pause keeps the place
  const now = useRef<{ at: number; phase: number }>({ at: EXAMPLE.startAt, phase: 0 });

  useEffect(() => {
    const svg = wave.current;
    if (!svg) return;
    const draw = () => {
      const width = svg.clientWidth;
      const { at, phase } = now.current;
      played.current?.setAttribute("d", heroWavePath(0, width * at, width, phase));
      rest.current?.setAttribute("d", heroWavePath(width * at, width, width, phase));
    };
    const observer = new ResizeObserver(draw);
    observer.observe(svg);
    let frame = 0;
    let last = performance.now();
    const tick = (time: number) => {
      const seconds = Math.min(time - last, 100) / 1000; // a hidden tab doesn't jump ahead
      last = time;
      const at = now.current.at + seconds / EXAMPLE.seconds;
      const over = at >= 1;
      now.current = { at: over ? EXAMPLE.startAt : at, phase: reduceMotion ? 0 : now.current.phase + seconds * FLOW };
      setLine(exampleLine(now.current.at));
      draw();
      if (over) setPlaying(false);
      else frame = requestAnimationFrame(tick);
    };
    if (playing) frame = requestAnimationFrame(tick);
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
    };
  }, [playing, reduceMotion]);

  return (
    <>
      <div className="flex flex-col items-center gap-2.5 pt-4 md:gap-3 md:pt-6.5">
        {EXAMPLE.lines.map(({ text: [before, noun, after], colour, translation }, i) => {
          const active = i === line;
          return (
            <div key={translation} data-active={active || undefined} className="flex flex-col gap-1">
              <p lang="de" className={cn("font-display", active ? "text-lyric-active text-ink" : "text-lyric text-ink-muted")}>
                {before}
                <span className={active ? colour : undefined}>{noun}</span>
                {after}
              </p>
              {active && <p className="text-translation text-teal-light">{translation}</p>}
            </div>
          );
        })}
      </div>
      <svg ref={wave} aria-hidden className="mt-1.5 block h-16 w-full md:h-21">
        <path ref={rest} fill="none" strokeWidth={3} strokeLinejoin="round" className="stroke-ink/20" />
        <path ref={played} fill="none" strokeWidth={3} strokeLinejoin="round" strokeLinecap="round" className="stroke-sound" />
      </svg>
      <div className="-mt-0.5 flex flex-col items-center gap-3 [--size-play:56px] [&_svg]:size-6.5">
        <PlayButton playing={playing} onToggle={() => setPlaying(!playing)} />
        <p lang="de" className="text-label text-ink-muted">
          {EXAMPLE.title}
        </p>
      </div>
    </>
  );
}
