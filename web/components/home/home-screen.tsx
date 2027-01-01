"use client";

import { useInfiniteQuery, useQuery } from "@tanstack/react-query";
import { SearchField } from "@/components/songs/search-field";
import { SongsNotLoaded } from "@/components/songs/song-grid";
import { useAccount, useLearner } from "@/lib/auth/use-session";
import { songOfTheDay } from "@/lib/home";
import { categoriesQuery, categoryQuery, songListQuery, songsOf } from "@/lib/songs";
import { useStartedSongs } from "@/lib/use-started-songs";
import { cn } from "@/lib/utils";
import { SongRow, SongRowSkeleton } from "./song-row";
import { ContinueStage, StageSkeleton, TodayStage } from "./stage";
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
  const today = songOfTheDay(songs, new Date());

  return (
    <div className="relative flex flex-col gap-10 md:gap-12">
      <div className="relative z-10 flex items-center justify-between gap-6">
        {/* who is here isn't known in the first moment: no wrong welcome */}
        <div className={cn("flex flex-col gap-1", !known && "invisible")}>
          <h1 className="font-display text-headline text-ink">
            {!knowsUs ? "Learn German with songs." : name ? `Welcome back, ${name}` : "Welcome back"}
          </h1>
          {!knowsUs && <p className="text-body text-ink-muted">Each line lights up as it&apos;s sung, and every word explains itself.</p>}
        </div>
        <SearchField className="w-75 shrink-0 max-md:hidden" />
      </div>

      {!known || (started.length === 0 && query.isPending) ? (
        <StageSkeleton />
      ) : started.length > 0 ? (
        <div className="flex flex-col gap-8">
          <ContinueStage key={started[0].song.id} entry={started[0]} />
          {started.length > 1 && <StartedTiles entries={started.slice(1)} />}
        </div>
      ) : (
        today && <TodayStage song={today} />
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
