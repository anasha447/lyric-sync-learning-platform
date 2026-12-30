import type { CSSProperties } from "react";
import type { Word } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { GENDERS } from "@/lib/words/words";

/**
 * A word in the lyrics. A noun has its gender's colour (DESIGN.md → Gender token and marker). The line handles the click: what it means depends on the device.
 */
export function WordButton({
  word,
  highlighted,
  sung,
}: {
  word: Word;
  highlighted: boolean;
  /** Its share of the line: when it lights up (globals.css → .sung). */
  sung: CSSProperties;
}) {
  const gender = word.gender && GENDERS[word.gender];
  return (
    <button
      type="button"
      data-word={word.id}
      aria-haspopup="dialog"
      className={cn(
        "cursor-pointer rounded-sm transition-colors duration-(--duration-instant) data-held:bg-plum md:hover:bg-plum/60",
        gender && gender.color,
        highlighted && "bg-plum md:hover:bg-plum",
      )}
    >
      <span className="sung" style={sung}>
        {word.text}
      </span>
      {gender && <GenderMarker word={word} />}
    </button>
  );
}

/** The small m, f or n after a noun, if the learner wants it; "masculine", "feminine" or "neuter" for screen readers. */
export function GenderMarker({ word }: { word: Word }) {
  if (!word.gender) return null;
  const { marker, name } = GENDERS[word.gender];
  return (
    <>
      <sup aria-hidden className="ml-px hidden font-body text-[0.625em] leading-none font-semibold group-data-letters/letters:inline">
        {marker}
      </sup>
      <span lang="en" className="sr-only">
        , {name}
      </span>
    </>
  );
}
