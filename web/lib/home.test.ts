import { describe, expect, it } from "vitest";
import { songOfTheDay, songsByLevel } from "./home";
import type { SongSummary } from "./songs";

const song = (slug: string, level: SongSummary["level"]): SongSummary => ({ id: slug, slug, title: slug, artist: "x", level, durationMs: 1 });
const songs = [song("a", "A2"), song("b", "B1"), song("c", "A2"), song("d", null)];

describe("songOfTheDay", () => {
  it("stays the same all day and changes the next day", () => {
    const morning = songOfTheDay(songs, new Date(2027, 0, 5, 7));
    expect(songOfTheDay(songs, new Date(2027, 0, 5, 23))).toBe(morning);
    expect(songOfTheDay(songs, new Date(2027, 0, 6, 0, 1))).not.toBe(morning);
  });

  it("isn't the song the learner is already in, unless it's the only one", () => {
    for (let day = 1; day < 9; day++) expect(songOfTheDay(songs, new Date(2027, 0, day), "a")?.slug).not.toBe("a");
    expect(songOfTheDay([songs[0]], new Date(), "a")?.slug).toBe("a");
  });

  it("is nothing without songs", () => expect(songOfTheDay([], new Date())).toBeUndefined());
});

describe("songsByLevel", () => {
  it("goes from easy to hard and leaves out empty levels", () => {
    expect(songsByLevel(songs, 5).map((g) => [g.level, g.songs.map((s) => s.slug)])).toEqual([["A2", ["a", "c"]], ["B1", ["b"]]]);
  });

  it("shows at most so many of each", () => expect(songsByLevel(songs, 1)[0].songs).toHaveLength(1));
});
