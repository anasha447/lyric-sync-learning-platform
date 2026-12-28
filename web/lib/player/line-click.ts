/*
 * A line has two jobs, time and meaning (DESIGN.md → Components → Lyric line). On a phone a
 * finger can't aim between words, so a tap anywhere plays from the line and words open their
 * card by press and hold (use-press-and-hold.ts). A mouse can aim, so a click on a word opens its card,
 * and the empty space and the translation play from the line.
 */

const isTouch = (pointerType: string | undefined) => pointerType === "touch" || pointerType === "pen";

/** Whether a click on a line plays from it. `onWordText`: the click landed on the lyric's words. */
export function lineClickPlays(pointerType: string | undefined, onWordText: boolean): boolean {
  return isTouch(pointerType) || !onWordText;
}

/**
 * Whether a click on a word opens its card. A finger's tap plays from the line instead, except
 * when it isn't one: a screen reader activates the button, and that click has no `detail`.
 */
export function wordClickLooksUp(pointerType: string | undefined, detail: number): boolean {
  return !isTouch(pointerType) || detail === 0;
}

/** A tap on the words with translations off shows that line's translation until the next line. */
export function lineClickRevealsTranslation(pointerType: string | undefined, onWordText: boolean): boolean {
  return isTouch(pointerType) && onWordText;
}
