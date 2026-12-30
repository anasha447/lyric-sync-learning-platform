import { describe, expect, it } from "vitest";
import { lastLineStarted, lineProgress, type TimedLine } from "./lines";

// 1 s gap between the second and third line, like a short instrumental break.
const lines: TimedLine[] = [
  { startMs: 1_000, endMs: 3_000 },
  { startMs: 3_000, endMs: 5_000 },
  { startMs: 6_000, endMs: 8_000 },
];

describe("lastLineStarted", () => {
  it("is -1 before the first line, and in a song without lines", () => {
    expect(lastLineStarted(lines, 999)).toBe(-1);
    expect(lastLineStarted([], 1_000)).toBe(-1);
  });

  it("changes exactly at a line's start time", () => {
    expect(lastLineStarted(lines, 1_000)).toBe(0);
    expect(lastLineStarted(lines, 2_999)).toBe(0);
    expect(lastLineStarted(lines, 3_000)).toBe(1);
  });

  it("stays the same through a gap and after the end", () => {
    expect(lastLineStarted(lines, 5_500)).toBe(1);
    expect(lastLineStarted(lines, 120_000)).toBe(2);
  });

  it("finds the right line in a long song", () => {
    const many = Array.from({ length: 500 }, (_, i) => ({ startMs: i * 2_000, endMs: i * 2_000 + 1_500 }));
    expect(lastLineStarted(many, 777_200)).toBe(388);
  });
});

describe("lineProgress", () => {
  it("runs from 0 at the start to 1 at the end", () => {
    expect(lineProgress(lines[0], 1_000)).toBe(0);
    expect(lineProgress(lines[0], 2_000)).toBe(0.5);
    expect(lineProgress(lines[0], 3_000)).toBe(1);
  });

  it("stays between 0 and 1 outside the line", () => {
    expect(lineProgress(lines[0], 0)).toBe(0);
    expect(lineProgress(lines[0], 9_000)).toBe(1);
  });
});
