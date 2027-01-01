import { describe, expect, it } from "vitest";
import { completed, continueAt, lineAt, parseGuestSongs, placeIn, played, removed, restored } from "./started-songs";

const song = (id: string) => ({ id, slug: id, title: id, artist: "x", level: "A2" as const, durationMs: 180_000 });
const at = (hours: number) => new Date(Date.UTC(2027, 0, 1, hours));
const ids = (kept: ReturnType<typeof played>) => kept.started.map((s) => s.song.id);
const nothing = parseGuestSongs(null);

describe("a guest's started songs", () => {
  it("has the last played first, each once, with its place", () => {
    let kept = played(nothing, song("a"), 12.7, at(1));
    kept = played(kept, song("b"), 30, at(2));
    kept = played(kept, song("a"), 50.2, at(3));
    expect(ids(kept)).toEqual(["a", "b"]);
    expect(kept.started[0].seconds).toBe(50);
  });

  it("forgets the eleventh", () => {
    let kept = nothing;
    for (let i = 1; i <= 11; i++) kept = played(kept, song(`s${i}`), 20, at(i));
    expect(ids(kept)).toHaveLength(10);
    expect(ids(kept)).not.toContain("s1");
  });

  it("leaves out a finished song, also when it is played again", () => {
    const kept = completed(played(nothing, song("a"), 20, at(1)), "a");
    expect(ids(kept)).toEqual([]);
    expect(ids(played(kept, song("a"), 20, at(2)))).toEqual([]);
  });

  it("a removed song stays away for a day", () => {
    const kept = removed(played(nothing, song("a"), 20, at(1)), "a", at(2));
    expect(ids(kept)).toEqual([]);
    expect(ids(played(kept, song("a"), 20, at(25)))).toEqual([]);
    expect(ids(played(kept, song("a"), 20, at(26)))).toEqual(["a"]);
  });

  it("Undo puts it back in its old place", () => {
    let kept = played(nothing, song("a"), 20, at(1));
    kept = played(kept, song("b"), 20, at(2));
    kept = restored(removed(kept, "a", at(3)), "a");
    expect(ids(kept)).toEqual(["b", "a"]);
    expect(kept.removed).toEqual([]);
  });

  it.each([null, 3, [], { started: "x" }, { started: [null, {}, { song: {} }], removed: [null], completed: [1] }])("ignores what isn't a song: %j", (value) =>
    expect(parseGuestSongs(value)).toEqual(nothing),
  );
});

describe("the place in a song", () => {
  it("travels in the address", () => {
    expect(continueAt({ song: song("a"), seconds: 42.9, playedAt: "" })).toBe("/songs/a#at=42");
    expect(placeIn("#at=42")).toBe(42);
    expect(placeIn("#main")).toBeNull();
  });

  it("is on the sung line heard last", () => {
    const lines = [
      { startMs: 0, instrumental: true },
      { startMs: 5_000, instrumental: false },
      { startMs: 9_000, instrumental: false },
      { startMs: 12_000, instrumental: true },
    ];
    expect(lineAt(lines, 2)).toBe(lines[1]);
    expect(lineAt(lines, 13)).toBe(lines[2]);
    expect(lineAt([], 1)).toBeUndefined();
  });
});
