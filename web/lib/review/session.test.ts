import { describe, expect, it } from "vitest";
import { answer, moved, placeIn, startSession, without } from "./session";

const cards = ["a", "b", "c"].map((id) => ({ id }));
const ids = (session: { queue: { id: string }[] }) => session.queue.map(({ id }) => id).join("");

describe("a round", () => {
  it("lets an easy word go and shows the next one", () => {
    const session = answer(startSession(cards), "a", "KNOWN");
    expect(ids(session)).toBe("bc");
    expect(placeIn(session)).toEqual({ place: 2, total: 3 });
  });

  it("doesn't bring a hard word again today", () => {
    let session = answer(startSession(cards), "a", "MISSED");
    expect(ids(session)).toBe("bc");
    session = answer(answer(session, "b", "HELPED"), "c", "KNOWN");
    expect(session.queue).toEqual([]);
    expect(session.answers).toEqual([{ id: "a", recall: "MISSED" }, { id: "b", recall: "HELPED" }, { id: "c", recall: "KNOWN" }]);
  });

  it("moves without answering, and comes back to what was skipped", () => {
    let session = moved(moved(startSession(cards), 1), 1);
    expect(placeIn(session).place).toBe(3);
    expect(moved(session, 1).index).toBe(2);
    session = answer(session, "c", "MISSED");
    expect(session.queue[session.index].id).toBe("a");
    expect(placeIn(session)).toEqual({ place: 2, total: 3 });
  });

  it("goes on without a word that was taken out, and has it back after Undo", () => {
    const session = moved(startSession(cards), 1);
    const left = without(session, ["b"]);
    expect(ids(left)).toBe("ac");
    expect(left.queue[left.index].id).toBe("c");
    expect(placeIn(left)).toEqual({ place: 2, total: 2 });
    expect(without(session, []).queue[1].id).toBe("b");
    expect(without(session, ["a", "b", "c"])).toEqual({ queue: [], index: 0, answers: [] });
  });
});
