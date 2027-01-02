import { describe, expect, it } from "vitest";
import { answer, moved, placeIn, startSession, without } from "./session";

const cards = ["a", "b", "c"].map((id) => ({ id }));
const ids = (session: { queue: { card: { id: string } }[] }) => session.queue.map(({ card }) => card.id).join("");

describe("a round", () => {
  it("lets an easy word go and shows the next one", () => {
    const session = answer(startSession(cards), "a", true, true);
    expect(ids(session)).toBe("bc");
    expect(placeIn(session)).toEqual({ place: 2, total: 3, again: false });
  });

  it("brings a hard word once more at the end, and counts its first answer", () => {
    let session = answer(startSession(cards), "a", false, true);
    expect(ids(session)).toBe("bca");
    session = answer(answer(session, "b", true, true), "c", true, true);
    expect(placeIn(session)).toEqual({ place: 3, total: 3, again: true });
    session = answer(session, "a", false, true);
    expect(session.queue).toEqual([]);
    expect(session.answers).toEqual([{ id: "a", known: false }, { id: "b", known: true }, { id: "c", known: true }]);
  });

  it("brings nothing again for guests", () => {
    expect(ids(answer(startSession(cards), "a", false, false))).toBe("bc");
  });

  it("moves without answering, and comes back to what was skipped", () => {
    let session = moved(moved(startSession(cards), 1), 1);
    expect(placeIn(session).place).toBe(3);
    expect(moved(session, 1).index).toBe(2);
    session = answer(session, "c", false, true);
    expect(session.queue[session.index].card.id).toBe("a");
    expect(placeIn(session)).toEqual({ place: 2, total: 3, again: false });
  });

  it("goes on without a word that was taken out, and has it back after Undo", () => {
    const session = moved(startSession(cards), 1);
    const left = without(session, ["b"]);
    expect(ids(left)).toBe("ac");
    expect(left.queue[left.index].card.id).toBe("c");
    expect(placeIn(left)).toEqual({ place: 2, total: 2, again: false });
    expect(without(session, []).queue[1].card.id).toBe("b");
    expect(without(session, ["a", "b", "c"])).toEqual({ queue: [], index: 0, answers: [] });
  });
});
