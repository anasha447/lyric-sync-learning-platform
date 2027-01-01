import { describe, expect, it } from "vitest";
import { heroWave, heroWaveAt, heroWavePath } from "./hero-wave";

describe.each([390, 1440])("the wave on %i px", (width) => {
  const wave = heroWave(width);
  const heightNear = (middle: number) =>
    Math.max(...Array.from({ length: wave.wavelength }, (_, i) => Math.abs(heroWaveAt(middle - wave.wavelength / 2 + i, width, wave, 0) - wave.height / 2)));

  it("is the same on both sides", () => {
    for (const x of [0, 50, 120, 190]) expect(heroWaveAt(x, width, wave, 0)).toBeCloseTo(heroWaveAt(width - x, width, wave, 0));
  });

  it("is calm at the edges and tallest in the middle", () => {
    expect(heightNear(width / 2)).toBeCloseTo(wave.amplitude, 0);
    expect(heightNear(wave.wavelength / 2)).toBeLessThan(wave.amplitude / 3);
  });

  it("stays inside its drawing, with its 3 px line", () => {
    for (let x = 0; x <= width; x++) {
      expect(Math.abs(heroWaveAt(x, width, wave, 1) - wave.height / 2)).toBeLessThanOrEqual(wave.height / 2 - 1.5);
    }
  });
});

it("draws the played part up to where the rest begins", () => {
  const end = heroWavePath(0, 600, 1440, 0).split("L").at(-1);
  expect(heroWavePath(600, 1440, 1440, 0).startsWith(`M${end}`)).toBe(true);
  expect(heroWavePath(0, 0, 1440, 0)).toBe("");
});
