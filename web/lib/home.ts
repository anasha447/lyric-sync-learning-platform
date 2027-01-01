import type { SongSummary } from "./songs";

/** One song for everybody, the same all day in the visitor's own time. */
export function songOfTheDay(songs: readonly SongSummary[], today: Date): SongSummary | undefined {
  const day = Math.floor(Date.UTC(today.getFullYear(), today.getMonth(), today.getDate()) / 86_400_000);
  return songs[day % songs.length];
}
