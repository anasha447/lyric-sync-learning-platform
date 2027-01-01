import { beforeEach, expect, it } from "vitest";
import { keepForReload, takeAfterReload } from "./after-reload";
import type { PlayingSong } from "./playing-song";

const playing = { song: { id: "1", slug: "a-song" }, player: { time: 12.5, getState: () => ({ playing: true }) } } as unknown as PlayingSong;

beforeEach(() => sessionStorage.clear());

it("gives the song back once, at its moment", () => {
  keepForReload(playing, 1_000);
  expect(takeAfterReload(2_000)).toEqual({ id: "1", slug: "a-song", seconds: 12.5, playing: true });
  expect(takeAfterReload(2_000)).toBeNull();
});

it("waits for Play after a longer time away", () => {
  keepForReload(playing, 1_000);
  expect(takeAfterReload(60_000)).toMatchObject({ seconds: 12.5, playing: false });
});

it("keeps nothing without a song, and survives broken storage", () => {
  keepForReload(playing);
  keepForReload(null);
  expect(takeAfterReload()).toBeNull();
  sessionStorage.setItem("lyricsync.playing", "{broken");
  expect(takeAfterReload()).toBeNull();
});
