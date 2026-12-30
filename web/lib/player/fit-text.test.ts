import { renderHook } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { fitOneRow, rowWrap, useTextWidths } from "./fit-text";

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

it("a line gets its token's size, or what fits into the row, but never less than the smallest size", () => {
  expect(fitOneRow("--text-lyric", 20)).toBe("max(var(--size-lyrics-min), min(var(--text-lyric), (100cqw - 0px) / 20.00))");
});

it("only a line too long for the phone may take two rows", () => {
  expect(rowWrap(20).split(" ")).toContain("whitespace-nowrap");
  expect(rowWrap(28).split(" ")).toContain("min-[360px]:whitespace-nowrap");
  expect(rowWrap(40)).toBe("text-balance");
});
