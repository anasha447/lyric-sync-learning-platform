const pill =
  "inline-flex h-(--size-control) w-full items-center justify-center gap-3 rounded-pill px-6 text-label text-ink transition-colors duration-(--duration-instant) disabled:opacity-40";
export const filled = `${pill} bg-violet hover:bg-violet/90`;
export const outlined = `${pill} border border-hairline-strong hover:bg-card/50`;
/** A link in a sentence that is a button; the padding makes room for a finger. */
export const textButton = "-my-3 inline-flex min-h-11 items-center text-label text-violet-light hover:text-ink";
