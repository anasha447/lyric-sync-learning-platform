/** The large wave of the landing page (DESIGN.md → Layout → Landing page). */
export type HeroWave = { wavelength: number; amplitude: number; height: number };

export const heroWave = (width: number): HeroWave =>
  width < 768 ? { wavelength: 39, amplitude: 28, height: 64 } : { wavelength: 72, amplitude: 38, height: 84 };

/** What is left of the full height at the edges of the page. */
const CALM = 0.16;

/** How high the line is at `x`: calm at both edges, tallest in the middle, above the play button. */
export function heroWaveAt(x: number, width: number, wave: HeroWave, phase: number): number {
  const place = Math.min(Math.max(x / width, 0), 1);
  const size = CALM + (1 - CALM) * Math.sin(Math.PI * place) ** 1.6;
  return wave.height / 2 - wave.amplitude * size * Math.cos(((2 * Math.PI) / wave.wavelength) * (x - width / 2) - phase);
}

/** The wave from `from` to `to` (px) as an SVG path. */
export function heroWavePath(from: number, to: number, width: number, phase: number): string {
  if (to <= from) return "";
  const wave = heroWave(width);
  const steps = Math.ceil((to - from) / 3); // short enough to look round
  return Array.from({ length: steps + 1 }, (_, i) => {
    const x = from + ((to - from) * i) / steps;
    return `${i === 0 ? "M" : "L"}${x.toFixed(1)} ${heroWaveAt(x, width, wave, phase).toFixed(2)}`;
  }).join("");
}
