import { useMemo, useSyncExternalStore } from "react";
import { cn } from "@/lib/utils";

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

/** How many em fit into a row at the smallest size, on a phone 320 px and 360 px wide. */
const FITS_320 = 26;
const FITS_360 = 29.5;

/** Text that fits may never break, not even for a moment while its font loads. */
export const rowWrap = (width: number) =>
  cn("text-balance", width <= FITS_320 ? "whitespace-nowrap" : width <= FITS_360 && "min-[360px]:whitespace-nowrap");

/**
 * The font size that keeps a text of `width` em on one row of its container: the token's size, or
 * smaller for a long text. It has a smallest size, so a very long one still takes two rows.
 */
export const fitOneRow = (sizeToken: string, width: number, taken = "0px"): string =>
  `max(var(--size-lyrics-min), min(var(${sizeToken}), (100cqw - ${taken}) / ${Math.max(width, 1).toFixed(2)}))`;
