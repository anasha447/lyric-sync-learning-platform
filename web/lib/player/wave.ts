import { duration } from "@/lib/motion";

/** The wave timeline's numbers (DESIGN.md → Motion → The wave timeline). */
export const WAVE = { wavelength: 24, amplitude: 3, secondsPerWavelength: 1.2 } as const;

const STEP = 2;
const round = (n: number) => Math.round(n * 100) / 100;

/**
 * The played part of the timeline as an SVG path: a sine wave from x = 0 to `width`,
 * centred on `midY`. `phase` (px) shifts it right so the wave flows; amplitude 0 is a
 * straight line, which is what the wave flattens into on pause.
 */
export function wavePath(width: number, midY: number, amplitude: number, phase: number): string {
  if (width <= 0) return "";
  const y = (x: number) => round(midY - amplitude * Math.sin((2 * Math.PI * (x - phase)) / WAVE.wavelength));
  const parts: string[] = [];
  for (let x = 0; x < width; x += STEP) parts.push(`${parts.length === 0 ? "M" : "L"}${round(x)} ${y(x)}`);
  parts.push(`L${round(width)} ${y(width)}`);
  return parts.join(" ");
}

/** How high the wave is and how far it has flowed, at one moment. */
export type WaveMotion = { amplitude: number; phase: number; at: number; rise: { from: number; to: number; since: number } };

export function startWave(flowing: boolean, now: number): WaveMotion {
  const amplitude = flowing ? WAVE.amplitude : 0;
  return { amplitude, phase: 0, at: now, rise: { from: amplitude, to: amplitude, since: now } };
}

/** ease-out cubic-bezier(0.22, 1, 0.36, 1) is close to this curve, which is cheap per frame. */
const easeOut = (t: number) => 1 - Math.pow(1 - t, 3);

/** The wave at `now` (ms): it flows while playing, and rises or flattens over duration-slow. */
export function moveWave(wave: WaveMotion, flowing: boolean, now: number): WaveMotion {
  const to = flowing ? WAVE.amplitude : 0;
  const rise = to === wave.rise.to ? wave.rise : { from: wave.amplitude, to, since: now };
  const t = Math.min(1, (now - rise.since) / 1000 / duration.slow);
  const flowed = flowing ? (((now - wave.at) / 1000) * WAVE.wavelength) / WAVE.secondsPerWavelength : 0;
  return {
    amplitude: rise.from + (to - rise.from) * easeOut(t),
    phase: (wave.phase + flowed) % WAVE.wavelength,
    at: now,
    rise,
  };
}

export const isStill = (wave: WaveMotion) => wave.rise.to === 0 && wave.amplitude === 0;
