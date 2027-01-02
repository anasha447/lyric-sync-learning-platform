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
      <LineView line={line} width={12} active={false} distance={1} {...props} />
    </ol>,
  );

describe("LineView", () => {
  it("a line that isn't sung is smaller and quieter, with its translation below", () => {
    renderLine({});
    expect(screen.getByText(line.text).closest("[data-size]")).toHaveClass("text-lyric");
    expect(screen.getByText(line.text).closest<HTMLElement>("[data-line]")!.style.getPropertyValue("--brightness")).toBe("0.78");
    expect(screen.getByText(line.translation!)).toHaveClass("text-meaning", "text-translation");
    expect(screen.getByRole("listitem")).not.toHaveAttribute("aria-current");
  });

  it("the active line is large, ink and marked current", () => {
    renderLine({ active: true, distance: 0 });
    expect(screen.getByText(line.text).closest("[data-size]")).toHaveClass("text-lyric-active", "text-ink");
    expect(screen.getByText(line.translation!)).toHaveClass("text-translation-active");
    expect(screen.getByRole("listitem")).toHaveAttribute("aria-current", "true");
  });

  it("can show its translation though translations are off", () => {
    renderLine({ revealed: true });
    expect(screen.getByText(line.translation!).closest("[data-translation]")).toHaveAttribute("data-translation", "revealed");
  });

  it("has a Play from button for keyboards and screen readers", () => {
    const plays: boolean[] = [];
    renderLine({ onPlay: (_, reveal) => plays.push(reveal) });
    screen.getByRole("button", { name: "Play from: Am Brunnen vor dem Tore" }).click();
    expect(plays).toEqual([false]);
  });

  it("a mouse click on the words is kept for the word card; the translation plays from the line", () => {
    const plays: boolean[] = [];
    renderLine({ onPlay: (_, reveal) => plays.push(reveal) });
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
    return { id: text, index: 0, text, start, end: start + text.length, lemma: text, pos: "ADVERB", gender: null, separableLemma: null, plural: null, present: null, past: null, perfect: null, partnerTokenId: null, meanings: [], ...more };
  };
  const words = [word("Am"), word("Brunnen", { pos: "NOUN", gender: "MASCULINE" }), word("vor", { partnerTokenId: "Tore" }), word("Tore", { partnerTokenId: "vor" })];

  it("every word is a button; a noun has its colour, and screen readers hear its gender", () => {
    renderLine({ line: { ...line, tokens: words } });
    expect(screen.getAllByRole("button")).toHaveLength(4);
    const noun = screen.getByRole("button", { name: /^Brunnen ?, masculine$/ });
    expect(noun).toHaveClass("text-gender-der");
    expect(noun.querySelector("sup")).toBeNull();
    expect(screen.getByRole("button", { name: "Am" }).className).not.toContain("text-gender");
  });

  it("a click on a word looks it up and doesn't play", () => {
    const plays: boolean[] = [];
    const lookups: string[] = [];
    renderLine({ line: { ...line, tokens: words }, onPlay: (_, r) => plays.push(r), onLookUp: (_, w) => lookups.push(w.id) });
    screen.getByRole("button", { name: "Am" }).click();
    expect(lookups).toEqual(["Am"]);
    expect(plays).toEqual([]);
  });

  it("both halves of a split verb are highlighted when either is looked up", () => {
    renderLine({ line: { ...line, tokens: words }, lookedUpId: "Tore" });
    expect(screen.getByRole("button", { name: "vor" })).toHaveClass("bg-ink/12");
    expect(screen.getByRole("button", { name: "Tore" })).toHaveClass("bg-ink/12");
    expect(screen.getByRole("button", { name: "Am" })).not.toHaveClass("bg-ink/12");
  });

  it("an instrumental line shows a note, not text", () => {
    renderLine({ line: { ...line, instrumental: true, text: "", translation: null } });
    expect(screen.getByLabelText("Instrumental")).toHaveTextContent("♪");
  });
});
