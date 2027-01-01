/** The large wave of the landing page (DESIGN.md → Layout → Landing page). It stretches with the page. */
export type HeroWave = { width: number; height: number; wavelength: number; amplitude: number };

export const PHONE_WAVE: HeroWave = { width: 390, height: 64, wavelength: 39, amplitude: 28 };
export const WIDE_WAVE: HeroWave = { width: 1440, height: 84, wavelength: 72, amplitude: 38 };

/** What is left of the full height at the edges of the page. */
const CALM = 0.16;
/** Short enough to look round. */
const STEP = 3;

/** How high the line is at `x`: calm at both edges, tallest in the middle, above the play button. */
export function heroWaveAt(x: number, { width, height, wavelength, amplitude }: HeroWave): number {
  const size = CALM + (1 - CALM) * Math.sin((Math.PI * x) / width) ** 1.6;
  return height / 2 - amplitude * size * Math.cos(((2 * Math.PI) / wavelength) * (x - width / 2));
}

/** The whole wave as an SVG path. */
export function heroWavePath(wave: HeroWave): string {
  const points = Array.from({ length: wave.width / STEP + 1 }, (_, i) => `${i * STEP} ${heroWaveAt(i * STEP, wave).toFixed(1)}`);
  return `M${points.join("L")}`;
}
