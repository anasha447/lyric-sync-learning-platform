import { beforeEach, describe, expect, it, vi } from "vitest";
import { GUEST_LOOKUPS_PER_DAY, guestLookUp } from "./lookup-limit";

const today = new Date(2026, 11, 28, 23, 59);
const afterMidnight = new Date(2026, 11, 29, 0, 0);
const useUp = () => ["der", "alte", "Baum", "am", "Tor"].forEach((w) => guestLookUp(w, today));

beforeEach(() => localStorage.clear());

// PRODUCT.md → Guest lookup limit
describe("guestLookUp", () => {
  it("allows five words a day, not a sixth", () => {
    expect(GUEST_LOOKUPS_PER_DAY).toBe(5);
    expect(["der", "alte", "Baum", "am", "Tor"].map((w) => guestLookUp(w, today))).toEqual([true, true, true, true, true]);
    expect(guestLookUp("Brunnen", today)).toBe(false);
  });

  it("a word looked up today stays open, and counts once", () => {
    for (let i = 0; i < 10; i++) expect(guestLookUp("Baum", today)).toBe(true);
    useUp();
    expect(guestLookUp("Baum", today)).toBe(true);
  });

  it("starts again at the guest's local midnight", () => {
    useUp();
    expect(guestLookUp("Brunnen", today)).toBe(false);
    expect(guestLookUp("Brunnen", afterMidnight)).toBe(true);
  });

  it("damaged or blocked storage never locks a guest out", () => {
    localStorage.setItem("lyricsync.lookups", "{oops");
    expect(guestLookUp("Baum", today)).toBe(true);
    const blocked = vi.spyOn(Storage.prototype, "getItem").mockImplementation(() => {
      throw new Error("blocked");
    });
    expect(guestLookUp("Tor", today)).toBe(true);
    blocked.mockRestore();
  });
});
