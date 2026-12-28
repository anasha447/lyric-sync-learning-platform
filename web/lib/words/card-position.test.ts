import { describe, expect, it } from "vitest";
import { cardPosition } from "./card-position";

const view = { width: 1000, top: 0, bottom: 800 };
const card = { width: 360, height: 200 };

describe("cardPosition", () => {
  it("sits centred below the word", () => {
    expect(cardPosition({ left: 480, top: 300, width: 40, height: 30 }, card, view)).toEqual({ left: 320, top: 338, side: "below" });
  });

  it("goes above when the player would cover it", () => {
    expect(cardPosition({ left: 480, top: 640, width: 40, height: 30 }, card, view)).toEqual({ left: 320, top: 432, side: "above" });
  });

  it("stays below when there is no room above either", () => {
    expect(cardPosition({ left: 480, top: 100, width: 40, height: 30 }, card, { ...view, bottom: 300 }).side).toBe("below");
  });

  it("never leaves the page at the sides", () => {
    expect(cardPosition({ left: 0, top: 300, width: 40, height: 30 }, card, view).left).toBe(0);
    expect(cardPosition({ left: 960, top: 300, width: 40, height: 30 }, card, view).left).toBe(640);
  });
});
