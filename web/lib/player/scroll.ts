/**
 * The page scroll position that puts the middle of a line in the middle of the free space: what the
 * bar at the top and the player at the bottom leave (DESIGN.md → Layout → Song page).
 * `lineTop` is the line's distance from the top of the document.
 */
export function scrollTargetFor(lineTop: number, lineHeight: number, free: { top: number; bottom: number }): number {
  return Math.max(0, Math.round(lineTop + lineHeight / 2 - (free.top + free.bottom) / 2));
}

type Edges = { top: number; bottom: number };

/**
 * Somebody has scrolled away while the song plays. Does the sung line meet them, so that the page can
 * follow it again? Yes once it has come down to the middle of what they see, or is below that: then the
 * page only ever goes on. Who has scrolled ahead waits for the song, and is never pulled back.
 */
export function meets(line: Edges, free: Edges): boolean {
  return distanceFromMiddle(line, free) >= 0 && line.top < free.bottom;
}

/** Below 0: the line is above the middle. */
export function distanceFromMiddle(line: Edges, free: Edges): number {
  return (line.top + line.bottom - free.top - free.bottom) / 2;
}

let ownWay = 0;

/** Every scroll of the page itself goes through here, so that it isn't taken for the learner's. */
export function scrollPageTo(top: number) {
  const before = window.scrollY;
  window.scrollTo({ top, behavior: "instant" });
  ownWay += window.scrollY - before;
}

/** How far the page has scrolled by itself since the last call. */
export function takeOwnWay(): number {
  const way = ownWay;
  ownWay = 0;
  return way;
}

/** The part of the screen that no bar covers. A bar says so with `data-covers="top"` or `"bottom"`. */
export function freeSpace(): { top: number; bottom: number } {
  const bars = (edge: string) =>
    [...document.querySelectorAll(`[data-covers="${edge}"]`)]
      // hidden at this screen size, or not a bar yet
      .filter((bar) => bar.getClientRects().length > 0 && getComputedStyle(bar).position !== "relative")
      .map((bar) => bar.getBoundingClientRect());
  return {
    top: Math.max(0, ...bars("top").map((bar) => bar.bottom)),
    bottom: Math.min(window.innerHeight, ...bars("bottom").map((bar) => bar.top)),
  };
}

/**
 * Keys that scroll the page: pressing one means the learner took over scrolling.
 * Space isn't one: on the song page it plays and pauses (DESIGN.md → Play button).
 */
export const SCROLL_KEYS = new Set(["ArrowUp", "ArrowDown", "PageUp", "PageDown", "Home", "End"]);
