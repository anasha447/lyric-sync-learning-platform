import { beforeEach, describe, expect, it } from "vitest";
import type { SongSummary } from "@/lib/songs";
import { favouriteAfterLogin } from "./after-login";
import { withFavourite, withFavouriteSong } from "./favourites";

const song = (id: string): SongSummary => ({ id, slug: id, title: id, artist: "x", level: "A1", durationMs: 1_000 });

describe("withFavourite", () => {
  it("puts a new song first", () => {
    expect(withFavourite(["a"], "b", true)).toEqual(["b", "a"]);
  });

  it("keeps the place of a song that is already there", () => {
    expect(withFavourite(["a", "b"], "b", true)).toEqual(["a", "b"]);
  });

  it("takes a song out, also when it isn't there", () => {
    expect(withFavourite(["a", "b"], "a", false)).toEqual(["b"]);
    expect(withFavourite(["b"], "a", false)).toEqual(["b"]);
  });

  it("doesn't pretend to know a list that hasn't loaded", () => {
    expect(withFavourite(undefined, "a", true)).toBeUndefined();
  });
});

describe("withFavouriteSong", () => {
  const page = (number: number, ...ids: string[]) => ({ items: ids.map(song), page: number, size: 2, totalItems: 3, totalPages: 2 });
  const data = { pages: [page(0, "a", "b"), page(1, "c")], pageParams: [0, 1] };
  const ids = (changed: typeof data | undefined) => changed?.pages.map(({ items }) => items.map(({ id }) => id));

  it("puts a new song first and takes one out of any page", () => {
    expect(ids(withFavouriteSong(data, song("n"), true))).toEqual([["n", "a", "b"], ["c"]]);
    expect(ids(withFavouriteSong(data, song("c"), false))).toEqual([["a", "b"], []]);
  });

  it("keeps the place of a song that is already there", () => {
    expect(withFavouriteSong(data, song("c"), true)).toBe(data);
  });

  it("doesn't pretend to know a list that hasn't loaded", () => {
    expect(withFavouriteSong(undefined, song("a"), true)).toBeUndefined();
  });
});

describe("favouriteAfterLogin", () => {
  beforeEach(() => sessionStorage.clear());

  it("gives the song back once, without its lyrics", () => {
    favouriteAfterLogin.keep({ ...song("a"), lines: ["long"] } as SongSummary);
    expect(favouriteAfterLogin.take()).toEqual(song("a"));
    expect(favouriteAfterLogin.take()).toBeNull();
  });

  it("survives something else in the storage", () => {
    sessionStorage.setItem("lyricsync.favourite-after-login", "{broken");
    expect(favouriteAfterLogin.take()).toBeNull();
  });
});
