import type { Word } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { GENDERS } from "@/lib/words/words";

/**
 * A word in the lyrics. A noun has its gender's colour (DESIGN.md → Gender token). The line handles
 * the click: what it means depends on the device.
 */
export function WordButton({ word, highlighted }: { word: Word; highlighted: boolean }) {
  const gender = word.gender && GENDERS[word.gender];
  return (
    <button
      type="button"
      data-word={word.id}
      aria-haspopup="dialog"
      className={cn(
        "cursor-pointer rounded-sm transition-colors duration-(--duration-instant) data-held:bg-ink/12 md:hover:bg-ink/8",
        gender && gender.color,
        highlighted && "bg-ink/12 md:hover:bg-ink/12",
      )}
    >
      {word.text}
      {gender && <GenderName word={word} />}
    </button>
  );
}

/** What the colour says, for screen readers: "masculine", "feminine" or "neuter". */
export function GenderName({ word }: { word: Word }) {
  if (!word.gender) return null;
  return (
    <span lang="en" className="sr-only">
      , {GENDERS[word.gender].name}
    </span>
  );
}
