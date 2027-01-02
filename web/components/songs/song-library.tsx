"use client";

import { useInfiniteQuery } from "@tanstack/react-query";
import { useSearchParams } from "next/navigation";
import { useState, type KeyboardEvent } from "react";
import { FilterPill, filterRow } from "@/components/filter-pill";
import { SortMenu } from "@/components/sort-menu";
import { choiceIn, libraryAddress, offered, type LibraryChoice } from "@/lib/library";
import { LEVELS, songListQuery, songsOf, type Level } from "@/lib/songs";
import { useStartedSongs } from "@/lib/use-started-songs";
import { PageLights } from "./ambient-glow";
import { CategoryTiles } from "./category-tiles";
import { SearchField } from "./search-field";
import { ShowMoreSongs, SongGrid, SongGridSkeleton, SongsNotLoaded } from "./song-grid";
import { CategorySongs, SearchResults } from "./song-results";

type Tab = Level | "all";
const TABS: Tab[] = ["all", ...LEVELS];

/** The library (DESIGN.md → Layout → Library), or what the address asks for: a search (?q=) or a category (?category=). */
export function SongLibrary() {
  const params = useSearchParams();
  const text = params.get("q")?.trim();
  const category = params.get("category");
  return (
    <div className="relative isolate flex flex-col gap-7 md:gap-10">
      <PageLights />
      <div className="flex items-center justify-between gap-6">
        <h1 className="font-display text-headline text-ink max-md:sr-only">Library</h1>
        <SearchField value={text} className="w-full md:max-w-105" />
      </div>
      {text ? <SearchResults text={text} /> : category ? <CategorySongs slug={category} /> : <AllSongs />}
    </div>
  );
}

const useSongs = (level: Level | undefined, sort: LibraryChoice["sort"]) => useInfiniteQuery(songListQuery(level, sort));

function AllSongs() {
  const [choice, setChoice] = useState<LibraryChoice>(choiceIn(useSearchParams()));
  const query = useSongs(choice.level, choice.sort);
  const started = useStartedSongs();
  // with nothing to go on with there is no such filter, even if the address still has it
  const notCompleted = choice.notCompleted && started?.length !== 0;
  // the list of another order takes a moment, and the menu must not vanish meanwhile
  const named = query.data?.pages[0]?.orders;
  const [lastNamed, setLastNamed] = useState(named);
  if (named && named !== lastNamed) setLastNamed(named);
  const orders = offered(named ?? lastNamed);
  const tab: Tab = choice.level ?? "all";

  // the address follows, so a choice can be shared, and Back from a song returns to it
  const choose = (changed: Partial<LibraryChoice>) => {
    const next = { ...choice, notCompleted, ...changed };
    setChoice(next);
    window.history.replaceState(window.history.state, "", libraryAddress(next));
  };
  const chooseTab = (next: Tab) => choose({ level: next === "all" ? undefined : next });

  // arrow keys move between tabs, as screen-reader users expect from a tab list
  const onTabKey = (event: KeyboardEvent<HTMLButtonElement>, index: number) => {
    const step = event.key === "ArrowRight" ? 1 : event.key === "ArrowLeft" ? -1 : 0;
    if (!step) return;
    event.preventDefault();
    const next = TABS[(index + step + TABS.length) % TABS.length];
    chooseTab(next);
    document.getElementById(`level-tab-${next}`)?.focus();
  };

  return (
    <>
      <CategoryTiles />
      <div className="flex flex-col gap-3 md:gap-5">
        <div className="flex items-center justify-between gap-1 md:-ml-1">
          <div className={filterRow}>
            <div role="tablist" aria-label="Level" className="flex">
              {TABS.map((t, i) => (
                <FilterPill
                  key={t}
                  id={`level-tab-${t}`}
                  role="tab"
                  aria-selected={tab === t}
                  aria-controls="song-grid"
                  aria-label={t === "all" ? "All levels" : undefined}
                  tabIndex={tab === t ? 0 : -1}
                  chosen={tab === t}
                  onClick={() => chooseTab(t)}
                  onKeyDown={(event) => onTabKey(event, i)}
                >
                  {t === "all" ? <>All<span className="whitespace-pre max-md:hidden"> levels</span></> : t}
                </FilterPill>
              ))}
            </div>
            {Boolean(started?.length) && (
              <FilterPill chosen={notCompleted} outlined aria-pressed={notCompleted} onClick={() => choose({ notCompleted: !notCompleted })} className="ml-1.5 md:ml-2">
                Not completed
              </FilterPill>
            )}
          </div>
          {/* these songs have one order: the last played first */}
          {!notCompleted && orders.length > 1 && <SortMenu options={orders} value={choice.sort} onChange={(sort) => choose({ sort })} />}
        </div>

        <section id="song-grid" role="tabpanel" aria-labelledby={`level-tab-${tab}`} aria-busy={notCompleted ? !started : query.isPending}>
          {notCompleted ? <StartedSongs level={choice.level} onAllLevels={() => chooseTab("all")} /> : <Songs query={query} level={choice.level} onAllLevels={() => chooseTab("all")} />}
        </section>
      </div>
    </>
  );
}

type PartProps = { level: Level | undefined; onAllLevels: () => void };

function StartedSongs({ level, onAllLevels }: PartProps) {
  const started = useStartedSongs();
  if (!started) return <SongGridSkeleton />;
  const shown = started.filter(({ song }) => !level || song.level === level);
  if (shown.length === 0) return <NoSongs line={`No ${level} songs to go on with.`} onAllLevels={onAllLevels} />;
  return <SongGrid songs={shown.map(({ song }) => song)} started={shown} />;
}

function Songs({ query, level, onAllLevels }: PartProps & { query: ReturnType<typeof useSongs> }) {
  const songs = songsOf(query.data?.pages);
  if (query.isPending) return <SongGridSkeleton />;
  if (query.isError) return <SongsNotLoaded line="We couldn't load the songs." onRetry={() => void query.refetch()} />;
  if (songs.length === 0) {
    return level ? (
      <NoSongs line={`No ${level} songs yet.`} onAllLevels={onAllLevels} />
    ) : (
      <NoSongs line="Songs appear here as soon as they're published." />
    );
  }
  return (
    <>
      <SongGrid songs={songs} />
      {query.hasNextPage && <ShowMoreSongs busy={query.isFetchingNextPage} onClick={() => void query.fetchNextPage()} />}
    </>
  );
}

function NoSongs({ line, onAllLevels }: { line: string; onAllLevels?: () => void }) {
  return (
    <div className="flex flex-col items-start gap-4 py-4">
      <p className="text-body text-ink-muted">{line}</p>
      {onAllLevels && (
        <button type="button" onClick={onAllLevels} className="inline-flex h-(--size-control) items-center rounded-pill bg-violet px-6 text-label text-ink">
          Show all levels
        </button>
      )}
    </div>
  );
}
