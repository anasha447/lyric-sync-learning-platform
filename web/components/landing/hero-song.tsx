"use client";

import { AnimatePresence, motion, useInView } from "motion/react";
import { useEffect, useRef, useState } from "react";
import { PlayButton } from "@/components/player/controls/play-button";
import { EXAMPLE, exampleLines } from "@/lib/landing/example";
import { heroWavePath, PHONE_WAVE, WIDE_WAVE } from "@/lib/landing/hero-wave";
import { duration, ease } from "@/lib/motion";
import { useMediaQuery } from "@/lib/use-media-query";
import { cn } from "@/lib/utils";

const glide = { duration: duration.slow, ease: ease.out };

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
      <div className="relative flex flex-col items-center gap-2.5 pt-4 md:gap-3 md:pt-6.5">
        <AnimatePresence mode="popLayout" initial={false}>
          {lines.map(({ key, active, line: { text: [before, noun, after], colour, translation } }) => (
            <motion.div
              key={key}
              layout={reduceMotion ? false : "position"}
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={glide}
              data-active={active || undefined}
              className="flex flex-col gap-1"
            >
              <p
                lang="de"
                className={cn("font-display transition-colors duration-(--duration-slow)", active ? "text-lyric-active text-ink" : "text-lyric text-ink-muted")}
              >
                {before}
                <span className={active ? colour : undefined}>{noun}</span>
                {after}
              </p>
              {active && (
                <motion.p initial={{ opacity: 0 }} animate={{ opacity: 1 }} transition={glide} className="text-translation text-teal-light">
                  {translation}
                </motion.p>
              )}
            </motion.div>
          ))}
        </AnimatePresence>
      </div>
      <div ref={wave} aria-hidden className="relative mt-1.5 h-16 w-full md:h-21">
        <Wave className="stroke-ink/20" />
        <div ref={played} data-played className="absolute inset-0" style={{ clipPath: "inset(0 100% 0 0)" }}>
          <Wave className="stroke-sound" />
        </div>
      </div>
      <div className="-mt-0.5 flex flex-col items-center gap-3 [--size-play:56px] [&_svg]:size-6.5">
        <PlayButton playing={playing} onToggle={() => setStopped(playing)} />
        <p lang="de" className="text-label text-ink-muted">
          {EXAMPLE.title}
        </p>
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
