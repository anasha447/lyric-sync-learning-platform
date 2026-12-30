import { describe, expect, it } from "vitest";
import { isStill, moveWave, startWave, WAVE, wavePath } from "./wave";

const points = (d: string) =>
  [...d.matchAll(/-?\d+(?:\.\d+)?/g)].map(Number).reduce<number[][]>((acc, n, i) => {
    if (i % 2 === 0) acc.push([n]);
    else acc[acc.length - 1].push(n);
    return acc;
  }, []);

describe("wavePath", () => {
  it("uses the DESIGN.md wave: 24 px wavelength, 3 px amplitude", () => {
    expect(WAVE).toEqual({ wavelength: 24, amplitude: 3, secondsPerWavelength: 1.2 });
  });

  it("is a straight line at amplitude 0 (paused)", () => {
    const ys = points(wavePath(100, 4, 0, 0)).map(([, y]) => y);
    expect(new Set(ys)).toEqual(new Set([4]));
  });

  it("swings 3 px either side of the middle while playing", () => {
    const ys = points(wavePath(240, 4, 3, 0)).map(([, y]) => y);
    expect(Math.min(...ys)).toBeCloseTo(1, 1);
    expect(Math.max(...ys)).toBeCloseTo(7, 1);
  });

  it("starts at x = 0 and ends exactly at the given width", () => {
    const xs = points(wavePath(97, 4, 3, 0)).map(([x]) => x);
    expect(xs[0]).toBe(0);
    expect(xs.at(-1)).toBe(97);
  });

  it("draws nothing for a zero width (nothing played yet)", () => {
    expect(wavePath(0, 4, 3, 0)).toBe("");
  });
});

describe("moveWave", () => {
  it("flattens over 450 ms on pause instead of at once", () => {
    const playing = startWave(true, 0);
    const paused = moveWave(playing, false, 0);
    expect(paused.amplitude).toBe(3);
    const halfway = moveWave(paused, false, 150);
    expect(halfway.amplitude).toBeGreaterThan(0.5);
    expect(halfway.amplitude).toBeLessThan(2.5);
    expect(isStill(halfway)).toBe(false);
    expect(isStill(moveWave(halfway, false, 451))).toBe(true);
  });

  it("rises from where it is when play comes back early", () => {
    const falling = moveWave(moveWave(startWave(true, 0), false, 0), false, 100);
    expect(moveWave(falling, true, 100).amplitude).toBeCloseTo(falling.amplitude);
  });

  it("flows one wavelength in 1.2 s, only while playing", () => {
    expect(moveWave(startWave(true, 0), true, 600).phase).toBeCloseTo(12);
    expect(moveWave(startWave(false, 0), false, 600).phase).toBe(0);
  });
});
