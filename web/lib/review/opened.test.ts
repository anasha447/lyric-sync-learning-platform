import { beforeEach, describe, expect, it, vi } from "vitest";
import { inNewOrder, lastOpened, rememberOpened } from "./opened";

beforeEach(() => {
  const store = new Map<string, string>();
  vi.stubGlobal("localStorage", { getItem: (key: string) => store.get(key) ?? null, setItem: (key: string, value: string) => void store.set(key, value) });
});

const cards = ["a", "b", "c", "d"].map((id) => ({ id }));
const ids = (all: { id: string }[]) => all.map(({ id }) => id).join("");

describe("a round that is opened again", () => {
  it("keeps the server's order the first time", () => expect(ids(inNewOrder(cards, null))).toBe("abcd"));

  it("never begins with the same word, and loses none", () => {
    for (let i = 0; i < 50; i++) {
      const order = ids(inNewOrder(cards, { first: "a", untouched: true }));
      expect(order[0]).not.toBe("a");
      expect([...order].sort().join("")).toBe("abcd");
    }
    expect(ids(inNewOrder(cards.slice(0, 2), { first: "a", untouched: true }))).toBe("ba");
    expect(ids(inNewOrder(cards.slice(0, 1), { first: "a", untouched: true }))).toBe("a");
  });

  it("is remembered for each exercise", () => {
    expect(lastOpened("cards")).toBeNull();
    rememberOpened("cards", { first: "a", untouched: true });
    rememberOpened("gaps", { first: "b", untouched: false });
    expect(lastOpened("cards")).toEqual({ first: "a", untouched: true });
    expect(lastOpened("gaps")).toEqual({ first: "b", untouched: false });
  });
});
