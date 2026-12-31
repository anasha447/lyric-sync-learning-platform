import type { Level } from "@/lib/songs";

/** Quiet violet pill with the CEFR level (DESIGN.md → Components → Level badge). */
export function LevelBadge({ level }: { level: Level }) {
  return (
    <span className="inline-flex items-center rounded-pill border border-level-border bg-level-fill px-[10px] py-px text-label text-violet-light">
      <span className="sr-only">Level </span>
      {level}
    </span>
  );
}
