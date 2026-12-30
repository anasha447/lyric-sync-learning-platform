/**
 * The page scroll position that puts the middle of a line in the middle of the free space: what the
 * bar at the top and the player at the bottom leave (DESIGN.md → Layout → Song page).
 * `lineTop` is the line's distance from the top of the document.
 */
export function scrollTargetFor(lineTop: number, lineHeight: number, free: { top: number; bottom: number }): number {
  return Math.max(0, Math.round(lineTop + lineHeight / 2 - (free.top + free.bottom) / 2));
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
