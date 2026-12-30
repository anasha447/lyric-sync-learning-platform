/** Generated artwork for songs without a cover (DESIGN.md → Shapes → Generated artwork). */
export type ArtworkColour = "violet" | "violet-light" | "teal" | "teal-light" | "amber";

/** The first colour also lights the song page. No karaoke pink, it means sound; no plum, a cover would melt into its card. */
export const ARTWORK_PAIRS: readonly (readonly [ArtworkColour, ArtworkColour])[] = [
  ["violet", "amber"],
  ["teal", "violet"],
  ["amber", "violet-light"],
  ["violet", "teal-light"],
  ["violet-light", "violet"],
  ["teal-light", "violet"],
  ["amber", "violet"],
  ["teal", "teal-light"],
];
export const ARTWORK_SHAPES = ["circle", "arc", "wave", "bloom", "stripe", "orbit"] as const;

export type ArtworkShape = (typeof ARTWORK_SHAPES)[number];
export type Artwork = { from: ArtworkColour; to: ArtworkColour; angle: number; shape: ArtworkShape };

/** FNV-1a: a small, stable string hash, so the same slug always draws the same art. */
function hash(text: string): number {
  let h = 0x811c9dc5;
  for (let i = 0; i < text.length; i++) {
    h ^= text.charCodeAt(i);
    h = Math.imul(h, 0x01000193);
  }
  return h >>> 0;
}

export function artworkFor(slug: string): Artwork {
  const h = hash(slug);
  const [from, to] = ARTWORK_PAIRS[h % ARTWORK_PAIRS.length];
  return {
    from,
    to,
    angle: (Math.floor(h / 20) % 24) * 15,
    shape: ARTWORK_SHAPES[Math.floor(h / 480) % ARTWORK_SHAPES.length],
  };
}
