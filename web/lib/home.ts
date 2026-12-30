import { LEVELS, type Level, type SongSummary } from "./songs";

/** One song for everybody, the same all day in the visitor's own time; never the one they are already in. */
export function songOfTheDay(songs: readonly SongSummary[], today: Date, exceptSlug?: string): SongSummary | undefined {
  const others = songs.filter((song) => song.slug !== exceptSlug);
  const choice = others.length > 0 ? others : songs;
  const day = Math.floor(Date.UTC(today.getFullYear(), today.getMonth(), today.getDate()) / 86_400_000);
  return choice[day % choice.length];
}

/** From easy to hard, without empty levels. */
export function songsByLevel(songs: readonly SongSummary[], atMost: number): { level: Level; songs: SongSummary[] }[] {
  return LEVELS.map((level) => ({ level, songs: songs.filter((song) => song.level === level).slice(0, atMost) })).filter(
    (group) => group.songs.length > 0,
  );
}
