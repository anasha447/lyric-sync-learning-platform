"use client";

import { Component, type ComponentProps, type ReactNode, type RefObject } from "react";
import { duration, ease } from "@/lib/motion";
import { freeSpace } from "@/lib/player/scroll";

type Props = {
  /** For the <ol> itself. */
  list: ComponentProps<"ol"> & Record<`data-${string}`, unknown>;
  children: ReactNode;
  listRef: RefObject<HTMLOListElement | null>;
  /** A new value: lines get more or less room, or another line is sung. */
  layout: string;
  /** The line that is sung, or -1. */
  sung: number;
  /** Puts the sung line in the middle at once; false when it should stay where it is. */
  centre: (linesMove: boolean) => boolean;
  reduceMotion: boolean;
};

type Look = { top: number; size: number; brightness: number; translated: boolean };

const easing = `cubic-bezier(${ease.out.join(",")})`;
const textOf = (line: Element) => line.querySelector<HTMLElement>("[data-size]")!;
const brightOf = (line: Element) => line.querySelector<HTMLElement>("[data-line]")!;
const translationOf = (line: Element) => line.querySelector<HTMLElement>("[data-translation]");

function lookOf(line: HTMLElement): Look {
  const translation = translationOf(line);
  return {
    top: line.getBoundingClientRect().top,
    size: parseFloat(getComputedStyle(textOf(line)).fontSize),
    brightness: Number(getComputedStyle(brightOf(line)).opacity),
    translated: translation !== null && getComputedStyle(translation).visibility === "visible",
  };
}

/**
 * The lyrics. When the song goes on to another line, or translations come or go, all lines get their new
 * places a single time, and the page its new scroll position. Then the lines on the screen glide from
 * where they were. Only transforms and opacity move: no height changes little by little, so nothing
 * shakes, also with a hundred lines on a phone.
 */
export class LyricsList extends Component<Props> {
  private running: Animation[] = [];

  private get lines() {
    return [...(this.props.listRef.current?.children ?? [])] as HTMLElement[];
  }

  getSnapshotBeforeUpdate(previous: Props): Map<HTMLElement, Look> | null {
    return previous.layout === this.props.layout ? null : new Map(this.lines.map((line) => [line, lookOf(line)]));
  }

  componentDidUpdate(previous: Props, _state: unknown, before: Map<HTMLElement, Look> | null) {
    const list = this.props.listRef.current;
    if (!before || !list) return;
    const onTheirWay = this.running.some((animation) => animation.playState === "running");
    this.running.forEach((animation) => animation.cancel());
    this.running = [];
    list.dataset.still = ""; // the new brightness at once, to read it

    const anotherLine = previous.sung !== this.props.sung;
    // a pause right after a line change: the lines still go where they were going
    if (!this.props.centre(anotherLine || onTheirWay)) {
      // what somebody looks at keeps its place: the line they stopped at, or the first on the screen
      const free = freeSpace();
      const isSeen = (line?: HTMLElement) => line !== undefined && before.get(line)!.top > free.top - 1 && before.get(line)!.top < free.bottom;
      const sung = this.lines[this.props.sung];
      const kept = !anotherLine && isSeen(sung) ? sung : this.lines.find(isSeen);
      const moved = kept ? kept.getBoundingClientRect().top - before.get(kept)!.top : 0;
      if (Math.abs(moved) >= 1) window.scrollBy({ top: moved, behavior: "instant" });
    }

    const screen = window.innerHeight;
    const near = (top: number) => top > -screen / 2 && top < screen;
    const changes = this.lines.map((line) => ({ line, was: before.get(line)!, is: lookOf(line) })).filter(({ was, is }) => near(was.top) || near(is.top));
    const { reduceMotion } = this.props;
    const ms = (reduceMotion ? duration.instant : duration.slow) * 1000;
    for (const { line, was, is } of changes) {
      const way = Math.max(-screen, Math.min(screen, was.top - is.top)); // after a jump, no further than a screen
      if (!reduceMotion && way !== 0) this.run(line, [{ transform: `translateY(${way}px)` }, { transform: "none" }], ms);
      if (!reduceMotion && was.size !== is.size) this.run(textOf(line), [{ transform: `scale(${was.size / is.size})` }, { transform: "none" }], ms);
      if (was.brightness !== is.brightness) this.run(brightOf(line), [{ opacity: was.brightness }, { opacity: is.brightness }], ms);
      if (was.translated === is.translated) continue;
      if (is.translated) this.run(translationOf(line)!, [{ opacity: 0 }, { opacity: 1 }], ms);
      else this.run(translationOf(line)!, [{ opacity: 1, visibility: "visible" }, { opacity: 0, visibility: "visible" }], duration.instant * 1000);
    }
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
