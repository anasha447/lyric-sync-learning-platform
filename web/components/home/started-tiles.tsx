import Link from "next/link";
import { SongCover } from "@/components/songs/song-cover";
import { spokenTime } from "@/lib/player/controls";
import { useIsLoaded } from "@/lib/player/playing-song";
import { continueAt, type StartedSong } from "@/lib/started-songs";
import { cn } from "@/lib/utils";
import { ProgressBar } from "./progress-bar";
import { RemoveStarted } from "./remove-started";
import { swipe } from "./song-row";

/** The other songs somebody started. Phones swipe. */
export function StartedTiles({ entries }: { entries: readonly StartedSong[] }) {
  return (
    <ul aria-label="More songs you started" className={cn(swipe, "gap-3 lg:grid lg:grid-cols-3 lg:gap-5")}>
      {entries.map((entry) => (
        <Tile key={entry.song.id} entry={entry} />
      ))}
    </ul>
  );
}

function Tile({ entry }: { entry: StartedSong }) {
  const { song, seconds } = entry;
  const loaded = useIsLoaded(song.id);
  return (
    <li className="flex w-64 shrink-0 snap-start items-center gap-1 rounded-lg bg-card p-2 lg:w-auto lg:min-w-0">
      <Link
        href={loaded ? `/songs/${song.slug}` : continueAt(entry)}
        prefetch={false}
        onClick={loaded?.resume}
        className="flex min-w-0 flex-1 items-center gap-3 rounded-sm"
      >
        <SongCover slug={song.slug} title={song.title} decorative className="w-14 shrink-0 rounded-sm" />
        <span className="flex min-w-0 flex-1 flex-col gap-2.5">
          <span lang="de" className="truncate font-display text-title text-ink">
            {song.title}
          </span>
          <ProgressBar entry={entry} className="h-[3px]" />
          <span className="sr-only">{spokenTime(Math.max(0, song.durationMs / 1000 - seconds))} left</span>
        </span>
      </Link>
      <RemoveStarted entry={entry} />
    </li>
  );
}
