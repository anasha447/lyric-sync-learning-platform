import type { StartedSong } from "@/lib/started-songs";
import { cn } from "@/lib/utils";

/** How much of the song was heard. The time beside it says it in words. */
export function ProgressBar({ entry, className }: { entry: StartedSong; className?: string }) {
  const part = Math.min(1, (entry.seconds * 1000) / entry.song.durationMs);
  return (
    <span aria-hidden className={cn("block overflow-hidden rounded-pill bg-hairline-strong", className)}>
      <span className="block h-full rounded-pill bg-violet-light" style={{ width: `${part * 100}%` }} />
    </span>
  );
}
