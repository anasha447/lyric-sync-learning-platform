import { beforeEach, expect, it } from "vitest";
import { hintSeen, markHintSeen } from "./hints";

beforeEach(() => localStorage.clear());

it("a hint is seen once it's marked, and stays seen", () => {
  expect(hintSeen("press-and-hold")).toBe(false);
  markHintSeen("press-and-hold");
  markHintSeen("press-and-hold");
  expect(hintSeen("press-and-hold")).toBe(true);
  expect(localStorage.getItem("lyricsync.hints-seen")).toBe('["press-and-hold"]');
});

it("each hint counts on its own", () => {
  markHintSeen("press-and-hold");
  expect(hintSeen("click-a-word")).toBe(false);
});

it("damaged storage counts as not seen", () => {
  localStorage.setItem("lyricsync.hints-seen", "7");
  expect(hintSeen("press-and-hold")).toBe(false);
});
