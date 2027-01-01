import { describe, expect, it } from "vitest";
import { EXAMPLE, exampleLines } from "./example";

const [evening, city, song, home] = EXAMPLE.lines;
const seen = (rounds: number) => exampleLines(rounds).filter(({ place }) => place >= -1 && place <= 2).map(({ line }) => line);

describe("exampleLines", () => {
  it("moves the lines through the active place and starts again", () => {
    expect(seen(0)).toEqual([home, evening, city, song]);
    expect(seen(0.25)).toEqual([evening, city, song, home]);
    expect(seen(0.99)).toEqual([song, home, evening, city]);
    expect(seen(1)).toEqual(seen(0));
  });

  it("moves each line by one place, so none of them jumps", () => {
    const before = new Map(exampleLines(0.99).map(({ key, place }) => [key, place]));
    for (const { key, place } of exampleLines(1)) if (before.has(key)) expect(place).toBe(before.get(key)! - 1);
  });
});
