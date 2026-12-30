import { describe, expect, it } from "vitest";
import { scrollTargetFor } from "./scroll";

describe("scrollTargetFor", () => {
  it("puts the middle of the line in the middle of the free space", () => {
    // line centre at 1 000 + 20 = 1 020; the middle between 60 and 700 is 380
    expect(scrollTargetFor(1_000, 40, { top: 60, bottom: 700 })).toBe(640);
  });

  it("never scrolls above the top of the page", () => {
    expect(scrollTargetFor(100, 40, { top: 60, bottom: 700 })).toBe(0);
  });
});
