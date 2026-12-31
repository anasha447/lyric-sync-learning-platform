import { describe, expect, it } from "vitest";
import { ARTWORK_PAIRS, ARTWORK_SHAPES, artworkFor } from "./artwork";

const slugs = Array.from({ length: 200 }, (_, i) => `song-${i}-${(i * 7919) % 101}`);

describe("artworkFor", () => {
  it("has six shapes, and pairs of two different colours", () => {
    expect(ARTWORK_SHAPES).toEqual(["circle", "arc", "wave", "bloom", "stripe", "orbit"]);
    for (const [from, to] of ARTWORK_PAIRS) expect(from).not.toBe(to);
  });

  it("leaves amber to sound and the dark surface to the cards", () => {
    expect(ARTWORK_PAIRS.flat()).not.toContain("sound");
    expect(ARTWORK_PAIRS.flat()).not.toContain("card");
  });

  it("is the same every time for the same song", () => {
    expect(artworkFor("der-lindenbaum")).toEqual(artworkFor("der-lindenbaum"));
  });

  it("uses every pair and every shape", () => {
    const art = slugs.map(artworkFor);
    expect(new Set(art.map((a) => `${a.from}/${a.to}`)).size).toBe(ARTWORK_PAIRS.length);
    expect(new Set(art.map((a) => a.shape)).size).toBe(ARTWORK_SHAPES.length);
    for (const { angle } of art) {
      expect(angle).toBeGreaterThanOrEqual(0);
      expect(angle).toBeLessThan(360);
    }
  });
});
