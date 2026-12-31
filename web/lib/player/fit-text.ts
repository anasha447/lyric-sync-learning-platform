import { useMemo, useSyncExternalStore } from "react";

/** Without a way to measure: a cautious guess of how wide a letter is, in em. */
const GUESSED_LETTER = 0.6;
/** Room for what measuring misses, such as rounding. */
const SLACK = 1.02;

let fontsLoaded = 0;
const subscribe = (listener: () => void) => {
  const onLoaded = () => {
    fontsLoaded++;
    listener();
  };
  document.fonts?.addEventListener("loadingdone", onLoaded);
  return () => document.fonts?.removeEventListener("loadingdone", onLoaded);
};
const NOT_IN_BROWSER = -1;

/**
 * How wide each text is, in em, set in a font token such as `--font-display`. Measured again when
 * a font has loaded, since every font has its own width.
 */
export function useTextWidths(texts: readonly string[], fontToken: string, weight: number): number[] {
  const version = useSyncExternalStore(subscribe, () => fontsLoaded, () => NOT_IN_BROWSER);
  return useMemo(() => {
    const context = version === NOT_IN_BROWSER ? null : document.createElement("canvas").getContext("2d");
    if (context) context.font = `${weight} 100px ${getComputedStyle(document.documentElement).getPropertyValue(fontToken)}`;
    return texts.map((text) => (context ? context.measureText(text).width / 100 : text.length * GUESSED_LETTER) * SLACK);
  }, [texts, fontToken, weight, version]);
}

/** One row, taken as wide as it gets, in the units of `width`: how large the text could be. */
const fit = (width: number, taken: string) => `(100cqw - ${taken}) / ${Math.max(width, 1).toFixed(2)}`;
/** Far more than any size when the text is too wide even at the smallest size, otherwise nothing or less. */
const ifTooWide = (width: number, taken: string) => `(var(--size-lyrics-min) - ${fit(width, taken)}) * 9999`;

/**
 * The font size of a lyric that is `width` em wide. It gets the token's size, or what fits on one
 * row of its container, but nothing below the smallest size. A text too wide for that gets two rows
 * and with them its large size again, as far as both rows hold it (1.85: they are never equally long).
 */
export const lyricSize = (sizeToken: string, width: number, taken = "0px"): string =>
  `max(min(var(${sizeToken}), ${fit(width, taken)}), min(var(${sizeToken}), max(var(--size-lyrics-min), ${fit(width, taken)} * 1.85), ${ifTooWide(width, taken)}))`;

/** The room for one or two rows of the active size, so nothing below moves when the line grows. */
export const lyricRoom = (width: number): string =>
  `max(var(--text-lyric-active) * 1.3, min(var(--text-lyric-active) * 2.6, ${ifTooWide(width, "0px")}))`;
