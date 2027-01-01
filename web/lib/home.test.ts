import { describe, expect, it } from "vitest";
import { songOfTheDay } from "./home";
import type { SongSummary } from "./songs";

const song = (slug: string): SongSummary => ({ id: slug, slug, title: slug, artist: "x", level: "A2", durationMs: 1 });
const songs = [song("a"), song("b"), song("c")];

describe("songOfTheDay", () => {
  it("stays the same all day and changes the next day", () => {
    const morning = songOfTheDay(songs, new Date(2027, 0, 5, 7));
    expect(songOfTheDay(songs, new Date(2027, 0, 5, 23))).toBe(morning);
    expect(songOfTheDay(songs, new Date(2027, 0, 6, 0, 1))).not.toBe(morning);
  });

  it("is nothing without songs", () => expect(songOfTheDay([], new Date())).toBeUndefined());
});
