import { describe, expect, it } from "vitest";
import { EXAMPLE, exampleLines } from "./example";

const [evening, city, song, home] = EXAMPLE.lines;
const shown = (rounds: number) => exampleLines(rounds).map(({ line }) => line);

describe("exampleLines", () => {
  it("keeps the active line in the second place", () => {
    for (const rounds of [0, 0.3, 0.99, 7.5]) expect(exampleLines(rounds).map(({ active }) => active)).toEqual([false, true, false, false]);
  });

  it("moves the lines through it and starts again", () => {
    expect(shown(0)).toEqual([home, evening, city, song]);
    expect(shown(0.25)).toEqual([evening, city, song, home]);
    expect(shown(0.99)).toEqual([song, home, evening, city]);
    expect(shown(1)).toEqual(shown(0));
  });

  it("never gives a line that comes back the key of the one that left", () => {
    expect(exampleLines(0.25)[3].key).not.toBe(exampleLines(0)[0].key);
  });
});
