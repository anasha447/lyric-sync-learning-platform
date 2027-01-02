import { describe, expect, it } from "vitest";
import { scrollTargetFor, meets } from "./scroll";

describe("scrollTargetFor", () => {
  it("puts the middle of the line in the middle of the free space", () => {
    // line centre at 1 000 + 20 = 1 020; the middle between 60 and 700 is 380
    expect(scrollTargetFor(1_000, 40, { top: 60, bottom: 700 })).toBe(640);
  });

  it("never scrolls above the top of the page", () => {
    expect(scrollTargetFor(100, 40, { top: 60, bottom: 700 })).toBe(0);
  });
});

describe("meeting the sung line again", () => {
  const free = { top: 64, bottom: 716 }; // the middle is at 390
  const lineAt = (top: number) => ({ top, bottom: top + 60 });

  it("follows a line that is in the middle or below it", () => {
    expect(meets(lineAt(360), free)).toBe(true);
    expect(meets(lineAt(650), free)).toBe(true);
  });

  it("waits while the song is still above: somebody scrolled ahead", () => {
    expect(meets(lineAt(200), free)).toBe(false);
    expect(meets(lineAt(355), free)).toBe(false); // nearly there
    expect(meets(lineAt(-500), free)).toBe(false);
  });

  it("doesn't jump to a line far below: somebody scrolled back", () => {
    expect(meets(lineAt(900), free)).toBe(false);
  });
});
