import { describe, expect, it } from "vitest";
import { nextPage, songsOf, type SongPage, type SongSummary } from "./songs";

const song = (id: string): SongSummary => ({ id, slug: id, title: id, artist: "x", level: "A1", durationMs: 1_000 });
const page = (number: number, ...ids: string[]): SongPage => ({ items: ids.map(song), page: number, size: 2, totalItems: 3, totalPages: 2 });

describe("songsOf", () => {
  it("shows a song once when it moved to the next page meanwhile", () => {
    expect(songsOf([page(0, "a", "b"), page(1, "b", "c")]).map(({ id }) => id)).toEqual(["a", "b", "c"]);
  });

  it("is empty before something is loaded", () => {
    expect(songsOf(undefined)).toEqual([]);
  });
});

describe("nextPage", () => {
  it("stops after the last page", () => {
    expect(nextPage(page(0))).toBe(1);
    expect(nextPage(page(1))).toBeUndefined();
  });
});
