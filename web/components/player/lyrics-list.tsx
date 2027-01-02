"use client";

import { Component, type ComponentProps, type ReactNode, type RefObject } from "react";
import { duration, ease } from "@/lib/motion";
import { freeSpace } from "@/lib/player/scroll";

type Props = {
  /** For the <ol> itself. */
  list: ComponentProps<"ol"> & Record<`data-${string}`, unknown>;
  children: ReactNode;
  listRef: RefObject<HTMLOListElement | null>;
  /** A new value: lines get more or less room now, because translations come or go. */
  layout: string;
  /** Ends a scroll to the sung line at its place, if one is under way. */
  finishScroll: () => boolean;
  reduceMotion: boolean;
};

type Before = Map<HTMLElement, { top: number; brightness: string; translated: boolean }>;

const easing = `cubic-bezier(${ease.out.join(",")})`;
const translationOf = (line: Element) => line.querySelector<HTMLElement>("[data-translation]");
const isShown = (element: HTMLElement | null) => element !== null && getComputedStyle(element).visibility === "visible";
const isOnScreen = (top: number, height = 0) => top + height > 0 && top < window.innerHeight;

/**
 * The lines. When every line gets its translation at once, they are laid out a single time; then the
 * lines on the screen glide from their old places and the translations fade in. Only transforms and
 * opacity move, so it stays smooth with a hundred lines on a phone. The line somebody looks at (the sung
 * one, or the first on the screen after they scrolled) doesn't move at all.
 */
export class LyricsList extends Component<Props> {
  private running: Animation[] = [];

  private get lines() {
    return [...(this.props.listRef.current?.children ?? [])] as HTMLElement[];
  }

  getSnapshotBeforeUpdate(previous: Props): Before | null {
    if (previous.layout === this.props.layout) return null;
    const before: Before = new Map();
    for (const line of this.lines) {
      const { top } = line.getBoundingClientRect();
      // some more than what can be seen: less room brings lines in from below
      if (top < -window.innerHeight || top > window.innerHeight * 2) continue;
      before.set(line, { top, brightness: getComputedStyle(line.querySelector("[data-line]")!).opacity, translated: isShown(translationOf(line)) });
    }
    return before;
  }

  componentDidUpdate(_previous: Props, _state: unknown, before: Before | null) {
    const list = this.props.listRef.current;
    if (!before || !list) return;
    this.running.forEach((animation) => animation.cancel());
    this.running = [];
    list.dataset.still = ""; // no transitions: the new places at once

    const free = freeSpace();
    const canBeSeen = (line: HTMLElement | null) => {
      const top = line && before.get(line)?.top;
      return typeof top === "number" && top > free.top - 1 && top < free.bottom;
    };
    const sung = list.querySelector<HTMLElement>(":scope > [aria-current]");
    const kept = canBeSeen(sung) ? sung : this.lines.find(canBeSeen);
    if (!this.props.finishScroll() && kept) window.scrollBy({ top: kept.getBoundingClientRect().top - before.get(kept)!.top, behavior: "instant" });

    const places = [...before].map(([line, was]) => ({ line, was, rect: line.getBoundingClientRect() }));
    for (const { line, was, rect } of places) {
      if (!isOnScreen(was.top, rect.height) && !isOnScreen(rect.top, rect.height)) continue;
      const text = line.querySelector<HTMLElement>("[data-line]")!;
      const translation = translationOf(line);
      const brightness = getComputedStyle(text).opacity;
      const translated = isShown(translation);
      const fade = (this.props.reduceMotion ? duration.instant : duration.slow) * 1000;
      if (!this.props.reduceMotion) this.run(line, [{ transform: `translateY(${was.top - rect.top}px)` }, { transform: "none" }], fade);
      if (brightness !== was.brightness) this.run(text, [{ opacity: was.brightness }, { opacity: brightness }], fade);
      if (translation && translated && !was.translated) this.run(translation, [{ opacity: 0 }, { opacity: 1 }], fade);
    }
    void list.offsetHeight;
    delete list.dataset.still;
  }

  private run(element: HTMLElement, frames: Keyframe[], ms: number) {
    this.running.push(element.animate(frames, { duration: ms, easing }));
  }

  render() {
    return (
      <ol {...this.props.list} ref={this.props.listRef}>
        {this.props.children}
      </ol>
    );
  }
}
