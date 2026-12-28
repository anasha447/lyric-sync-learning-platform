type Box = { left: number; top: number; width: number; height: number };

const GAP = 8;

/**
 * Where the word card goes on tablet and desktop: centred below its word, or above when it
 * wouldn't fit below. Everything is measured from the same corner; `view` is what's visible.
 */
export function cardPosition(
  word: Box,
  card: { width: number; height: number },
  view: { width: number; top: number; bottom: number },
): { left: number; top: number; side: "above" | "below" } {
  const centred = word.left + word.width / 2 - card.width / 2;
  const left = Math.max(0, Math.min(centred, view.width - card.width));
  const below = word.top + word.height + GAP;
  const above = word.top - GAP - card.height;
  if (below + card.height > view.bottom && above >= view.top) return { left, top: above, side: "above" };
  return { left, top: below, side: "below" };
}
