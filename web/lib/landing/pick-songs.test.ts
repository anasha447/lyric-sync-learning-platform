import { describe, expect, it } from "vitest";
import { artworkFor } from "@/lib/artwork";
import type { SongSummary } from "@/lib/songs";
import { pickSongs } from "./pick-songs";

const song = (slug: string, ...categories: string[]): SongSummary => ({
  id: slug, slug, title: slug, artist: "x", level: "A1", durationMs: 1, categories: categories.map((name) => ({ slug: name.toLowerCase(), name })),
});
const shown = (songs: SongSummary[], atMost = 4) => pickSongs(songs, atMost).map((p) => `${p.song.slug}: ${p.category ?? "-"}`);

describe("pickSongs", () => {
  it("takes each category once before a second song of the same", () => {
    const songs = [song("a", "Calm"), song("b", "Calm"), song("c", "Party"), song("d"), song("e", "Morning"), song("f", "Rain")];
    expect(shown(songs).sort()).toEqual(["a: Calm", "c: Party", "e: Morning", "f: Rain"]);
  });

  it("shows a song's other category when the first is taken", () => {
    expect(shown([song("a", "Calm"), song("b", "Calm", "Rain")])).toEqual(["a: Calm", "b: Rain"]);
  });

  it("fills the row with the other songs, and never shows one twice", () => {
    expect(shown([song("a"), song("b", "Calm"), song("c", "Calm")]).sort()).toEqual(["a: -", "b: Calm", "c: Calm"]);
    expect(shown([])).toEqual([]);
  });

  it("prefers covers that look different", () => {
    const songs = Array.from({ length: 30 }, (_, i) => song(`song-${i}`, "Calm"));
    expect(new Set(pickSongs(songs, 4).map((p) => artworkFor(p.song.slug).shape)).size).toBe(4);
  });
});
