import { beforeEach, describe, expect, it } from "vitest";
import type { SongSummary } from "@/lib/songs";
import { favouriteAfterLogin } from "./after-login";
import { withFavourite } from "./favourites";

const song = (id: string): SongSummary => ({ id, slug: id, title: id, artist: "x", level: "A1", durationMs: 1_000 });

describe("withFavourite", () => {
  it("puts a new song first", () => {
    expect(withFavourite([song("a")], song("b"), true)?.map((s) => s.id)).toEqual(["b", "a"]);
  });

  it("keeps the place of a song that is already there", () => {
    expect(withFavourite([song("a"), song("b")], song("b"), true)?.map((s) => s.id)).toEqual(["a", "b"]);
  });

  it("takes a song out, also when it isn't there", () => {
    expect(withFavourite([song("a"), song("b")], song("a"), false)?.map((s) => s.id)).toEqual(["b"]);
    expect(withFavourite([song("b")], song("a"), false)?.map((s) => s.id)).toEqual(["b"]);
  });

  it("doesn't pretend to know a list that hasn't loaded", () => {
    expect(withFavourite(undefined, song("a"), true)).toBeUndefined();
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
