import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import type { Line, Word } from "@/lib/songs";
import { LineView } from "./line-view";

const line: Line = {
  index: 0,
  text: "Am Brunnen vor dem Tore",
  startMs: 0,
  endMs: 2_000,
  instrumental: false,
  translation: "By the well before the gate",
  tokens: [],
};

const renderLine = (props: Partial<Parameters<typeof LineView>[0]>) =>
  render(
    <ol>
      <LineView line={line} state="upcoming" showTranslation {...props} />
    </ol>,
  );

describe("LineView", () => {
  it("an upcoming line is muted, with its translation below", () => {
    renderLine({});
    expect(screen.getByText(line.text).closest("[data-size]")).toHaveClass("text-lyric", "text-ink-muted");
    expect(screen.getByText(line.translation!)).toHaveClass("text-teal-light");
    expect(screen.getByRole("listitem")).not.toHaveAttribute("aria-current");
  });

  it("the active line is large, ink and marked current", () => {
    renderLine({ state: "active" });
    expect(screen.getByText(line.text).closest("[data-size]")).toHaveClass("text-lyric-active", "text-ink");
    expect(screen.getByRole("listitem")).toHaveAttribute("aria-current", "true");
  });

  it("each word knows its share of the line, so it lights up when it's sung", () => {
    renderLine({ state: "active", line: { ...line, text: "Ja, nun", tokens: [
      { ...word("Am"), id: "Ja", text: "Ja", start: 0, end: 2 },
      { ...word("Am"), id: "nun", text: "nun", start: 4, end: 7 },
    ] } });
    const share = (text: string) => {
      const style = screen.getByText(text).style;
      return [style.getPropertyValue("--from"), style.getPropertyValue("--share")].map(Number);
    };
    // six letters and signs; spaces take no time
    expect(share("Ja")).toEqual([0, 2 / 6]);
    expect(share(",")).toEqual([2 / 6, 1 / 6]);
    expect(share("nun")).toEqual([3 / 6, 3 / 6]);
  });

  it("hides the translation when asked", () => {
    renderLine({ showTranslation: false });
    expect(screen.queryByText(line.translation!)).toBeNull();
  });

  it("has a Play from button for keyboards and screen readers", () => {
    const plays: boolean[] = [];
    renderLine({ onPlay: (reveal) => plays.push(reveal) });
    screen.getByRole("button", { name: "Play from: Am Brunnen vor dem Tore" }).click();
    expect(plays).toEqual([false]);
  });

  it("a mouse click on the words is kept for the word card; the translation plays from the line", () => {
    const plays: boolean[] = [];
    renderLine({ onPlay: (reveal) => plays.push(reveal) });
    screen.getByText(line.text).click();
    expect(plays).toEqual([]);
    screen.getByText(line.translation!).click();
    expect(plays).toEqual([false]);
  });

  it("without a way to play, a line has no Play from button", () => {
    renderLine({});
    expect(screen.queryByRole("button")).toBeNull();
  });

  const word = (text: string, more: Partial<Word> = {}): Word => {
    const start = line.text.indexOf(text);
    return { id: text, index: 0, text, start, end: start + text.length, lemma: text, pos: "ADVERB", gender: null, separableLemma: null, partnerTokenId: null, meanings: [], ...more };
  };
  const words = [word("Am"), word("Brunnen", { pos: "NOUN", gender: "MASCULINE" }), word("vor", { partnerTokenId: "Tore" }), word("Tore", { partnerTokenId: "vor" })];

  it("every word is a button; a noun has its colour and its letter, and screen readers hear its gender", () => {
    renderLine({ line: { ...line, tokens: words } });
    expect(screen.getAllByRole("button")).toHaveLength(4);
    const noun = screen.getByRole("button", { name: /^Brunnen ?, masculine$/ });
    expect(noun).toHaveClass("text-gender-der");
    expect(noun.querySelector("sup")).toHaveTextContent("m");
    expect(screen.getByRole("button", { name: "Am" }).className).not.toContain("text-gender");
  });

  it("a click on a word looks it up and doesn't play", () => {
    const plays: boolean[] = [];
    const lookups: string[] = [];
    renderLine({ line: { ...line, tokens: words }, onPlay: (r) => plays.push(r), onLookUp: (w) => lookups.push(w.id) });
    screen.getByRole("button", { name: "Am" }).click();
    expect(lookups).toEqual(["Am"]);
    expect(plays).toEqual([]);
  });

  it("both halves of a split verb are highlighted when either is looked up", () => {
    renderLine({ line: { ...line, tokens: words }, lookedUpId: "Tore" });
    expect(screen.getByRole("button", { name: "vor" })).toHaveClass("bg-plum");
    expect(screen.getByRole("button", { name: "Tore" })).toHaveClass("bg-plum");
    expect(screen.getByRole("button", { name: "Am" })).not.toHaveClass("bg-plum");
  });

  it("an instrumental line shows a note, not text", () => {
    renderLine({ line: { ...line, instrumental: true, text: "", translation: null } });
    expect(screen.getByLabelText("Instrumental")).toHaveTextContent("♪");
  });
});
