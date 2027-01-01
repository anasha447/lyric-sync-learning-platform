"use client";

import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { SearchField } from "@/components/songs/search-field";
import { SongsNotLoaded } from "@/components/songs/song-grid";
import { useAccount, useLearner } from "@/lib/auth/use-session";
import { songOfTheDay } from "@/lib/home";
import { categoriesQuery, categoryQuery, songListQuery, songsOf } from "@/lib/songs";
import { usePlayingSong } from "@/lib/player/playing-song";
import { summaryOf } from "@/lib/started-songs";
import { useStartedSongs } from "@/lib/use-started-songs";
import { cn } from "@/lib/utils";
import { SongRow, SongRowSkeleton } from "./song-row";
import { Stage, StageSkeleton } from "./stage";
import { StartedTiles } from "./started-tiles";

/** More rows would only repeat the library. */
const CATEGORY_ROWS = 2;

/** Home (DESIGN.md → Layout → Home): the song somebody left, or the song of the day, then songs to discover. */
export function HomeScreen() {
  const account = useAccount();
  const name = useLearner()?.displayName;
  const started = useStartedSongs();
  const query = useInfiniteQuery(songListQuery(undefined));
  const songs = songsOf(query.data?.pages);
  const { data: categories = [] } = useQuery(categoriesQuery);

  const known = started !== undefined;
  const knowsUs = Boolean(account) || Boolean(started?.length);
  // what is heard comes first, wherever it was started: the whole page shows one song
  const { current } = usePlayingSong();
  const today = songOfTheDay(songs, new Date());
  const song = current ? summaryOf(current.song) : (started?.[0]?.song ?? today);
  const others = started?.filter((entry) => entry.song.id !== song?.id) ?? [];

  return (
    <div className="relative flex flex-col gap-10 md:gap-12">
      <div className="relative z-10 flex items-center justify-between gap-6">
        {/* who is here isn't known in the first moment: no wrong welcome */}
        <h1 className={cn("font-display text-headline text-ink", !known && "invisible")}>
          {!knowsUs ? "Learn German with songs." : name ? `Welcome back, ${name}` : "Welcome back"}
        </h1>
        <SearchField className="w-75 shrink-0 max-md:hidden" />
      </div>

      {!known || (!song && query.isPending) ? (
        <StageSkeleton />
      ) : (
        song && (
          <div className="flex flex-col gap-8">
            <Stage song={song} entry={started.find((entry) => entry.song.id === song.id)} today={song.id === today?.id} />
            {others.length > 0 && <StartedTiles entries={others} />}
          </div>
        )
      )}

      {query.isPending ? (
        <SongRowSkeleton />
      ) : query.isError ? (
        <SongsNotLoaded line="We couldn't load the songs." onRetry={() => void query.refetch()} />
      ) : songs.length === 0 ? (
        <p className="text-body text-ink-muted">Songs appear here as soon as they&apos;re published.</p>
      ) : (
        <>
          <SongRow title="New songs" href="/library" songs={songs} />
          {categories.slice(0, CATEGORY_ROWS).map(({ slug, name: title }) => (
            <CategoryRow key={slug} slug={slug} title={title} />
          ))}
        </>
      )}
    </div>
  );
}

function CategoryRow({ slug, title }: { slug: string; title: string }) {
  const { data, isError } = useInfiniteQuery(categoryQuery(slug));
  if (isError) return null; // the library still has these songs
  if (!data) return <SongRowSkeleton />;
  return <SongRow title={title} href={`/library?category=${encodeURIComponent(slug)}`} songs={songsOf(data.pages.map((page) => page.songs))} />;
}
