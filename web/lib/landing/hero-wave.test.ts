import { describe, expect, it } from "vitest";
import { heroWaveAt, heroWavePath, PHONE_WAVE, WIDE_WAVE } from "./hero-wave";

describe.each([["phone", PHONE_WAVE], ["wide", WIDE_WAVE]])("the %s wave", (_, wave) => {
  const { width, height, wavelength, amplitude } = wave;
  const heightAround = (middle: number) =>
    Math.max(...Array.from({ length: wavelength }, (_, i) => Math.abs(heroWaveAt(middle - wavelength / 2 + i, wave) - height / 2)));

  it("is the same on both sides", () => {
    for (const x of [0, 50, 120, 190]) expect(heroWaveAt(x, wave)).toBeCloseTo(heroWaveAt(width - x, wave));
  });

  it("is calm at the edges and tallest in the middle", () => {
    expect(heightAround(width / 2)).toBeCloseTo(amplitude, 0);
    expect(heightAround(wavelength / 2)).toBeLessThan(amplitude / 3);
  });

  it("stays inside its drawing, with its 3 px line", () => {
    for (let x = 0; x <= width; x++) expect(Math.abs(heroWaveAt(x, wave) - height / 2)).toBeLessThanOrEqual(height / 2 - 1.5);
  });

  it("goes from edge to edge", () => {
    expect(heroWavePath(wave)).toMatch(new RegExp(`^M0 .*L${width} [\\d.]+$`));
  });
});
