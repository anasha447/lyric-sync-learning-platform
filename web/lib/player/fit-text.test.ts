import { renderHook } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { lyricRoom, lyricSize, useTextWidths } from "./fit-text";

afterEach(() => vi.restoreAllMocks());

describe("useTextWidths", () => {
  it("measures each text in em", () => {
    const context = { font: "", measureText: (text: string) => ({ width: text.length * 50 }) };
    vi.spyOn(HTMLCanvasElement.prototype, "getContext").mockReturnValue(context as never);
    const texts = ["Herz", "Ja"];
    const { result } = renderHook(() => useTextWidths(texts, "--font-display", 600));
    expect(result.current[0]).toBeCloseTo(2.04);
    expect(result.current[1]).toBeCloseTo(1.02);
    expect(context.font).toMatch(/^600 100px/);
  });

  it("guesses when the browser can't measure", () => {
    vi.spyOn(HTMLCanvasElement.prototype, "getContext").mockReturnValue(null);
    const texts = ["Herz"];
    expect(renderHook(() => useTextWidths(texts, "--font-display", 600)).result.current[0]).toBeGreaterThan(2);
  });
});

/** What CSS makes of it, for a row of `cqw` px. */
function pixels(css: string, cqw: number) {
  const tokens: Record<string, number> = { "--size-lyrics-min": 15, "--text-lyric": 16, "--text-lyric-active": 21 };
  const js = css
    .replace(/var\((--[\w-]+)\)/g, (_, name: string) => String(tokens[name]))
    .replace(/100cqw/g, String(cqw))
    .replace(/px/g, "")
    .replace(/\b(min|max)\(/g, "Math.$1(");
  return new Function(`return ${js}`)() as number;
}

describe("lyrics on a row of 340 px", () => {
  const size = (width: number, token = "--text-lyric-active") => pixels(lyricSize(token, width), 340);
  const rows = (width: number) => pixels(lyricRoom(width), 340) / (21 * 1.3);

  it("a short line gets its full size on one row", () => {
    expect(size(12)).toBe(21);
    expect(rows(12)).toBe(1);
  });

  it("a longer line gets smaller, so it stays on one row", () => {
    expect(size(20)).toBe(17);
    expect(rows(20)).toBe(1);
  });

  it("a line that would go below 15 px takes two rows at its full size", () => {
    expect(size(24)).toBe(21);
    expect(size(24, "--text-lyric")).toBe(16);
    expect(rows(24)).toBe(2);
  });

  it("a very long line gets smaller again, so two rows are enough", () => {
    expect(size(36)).toBeCloseTo(17.5, 1);
    expect(size(60)).toBe(15);
  });
});
