"use client";

import { useInfiniteQuery } from "@tanstack/react-query";
import { Heart } from "lucide-react";
import Link from "next/link";
import { useSearchParams } from "next/navigation";
import { useState, type KeyboardEvent } from "react";
import { LEVELS, songListQuery, type Level } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { SongGrid, SongGridSkeleton, SongsNotLoaded } from "./song-grid";

type Tab = Level | "all";
const TABS: Tab[] = ["all", ...LEVELS];
const tabLabel = (tab: Tab) => (tab === "all" ? "All levels" : tab);

/**
 * The library: level tabs and the song grid. The guest's own level becomes the default tab
 * with onboarding (FE-6.1); until then it opens on all levels.
 */
export function SongLibrary() {
  const asked = useSearchParams().get("level");
  const [tab, setTab] = useState<Tab>(LEVELS.find((level) => level === asked) ?? "all");
  const query = useInfiniteQuery(songListQuery(tab === "all" ? undefined : tab));
  const songs = query.data?.pages.flatMap((p) => p.items) ?? [];

  // the address follows, so a level can be shared, and Back from a song returns to it
  const choose = (next: Tab) => {
    setTab(next);
    window.history.replaceState(window.history.state, "", next === "all" ? "/library" : `/library?level=${next}`);
  };

  // arrow keys move between tabs, as screen-reader users expect from a tab list
  const onTabKey = (event: KeyboardEvent<HTMLButtonElement>, index: number) => {
    const step = event.key === "ArrowRight" ? 1 : event.key === "ArrowLeft" ? -1 : 0;
    if (!step) return;
    event.preventDefault();
    const next = (index + step + TABS.length) % TABS.length;
    choose(TABS[next]);
    document.getElementById(`level-tab-${TABS[next]}`)?.focus();
  };

  return (
    <div className="flex flex-col gap-6">
      <div className="flex flex-wrap gap-2">
        <div role="tablist" aria-label="Level" className="flex flex-wrap gap-2">
          {TABS.map((t, i) => (
            <button
              key={t}
              id={`level-tab-${t}`}
              type="button"
              role="tab"
              aria-selected={tab === t}
              aria-controls="song-grid"
              tabIndex={tab === t ? 0 : -1}
              onClick={() => choose(t)}
              onKeyDown={(event) => onTabKey(event, i)}
              className={cn(
                "inline-flex h-(--size-control) items-center rounded-pill px-4 text-label transition-colors duration-(--duration-instant) md:px-5",
                tab === t
                  ? "bg-violet text-ink"
                  : "border border-hairline text-violet-light hover:bg-card",
              )}
            >
              {tabLabel(t)}
            </button>
          ))}
        </div>
        <Link
          href="/favourites"
          className="inline-flex h-(--size-control) items-center gap-2 rounded-pill border border-hairline px-4 text-label text-teal-light transition-colors duration-(--duration-instant) hover:bg-card md:px-5"
        >
          <Heart size={18} strokeWidth={1.5} aria-hidden />
          Favourites
        </Link>
      </div>

      <section id="song-grid" role="tabpanel" aria-labelledby={`level-tab-${tab}`} aria-busy={query.isPending}>
        {query.isPending ? (
          <SongGridSkeleton />
        ) : query.isError ? (
          <SongsNotLoaded line="We couldn't load the songs." onRetry={() => void query.refetch()} />
        ) : songs.length === 0 ? (
          <div className="flex flex-col items-start gap-4 rounded-lg border border-hairline bg-frame p-6">
            <p className="text-body text-ink-muted">
              {tab === "all" ? "Songs appear here as soon as they're published." : `No ${tab} songs yet.`}
            </p>
            {tab !== "all" && (
              <button
                type="button"
                onClick={() => choose("all")}
                className="inline-flex h-(--size-control) items-center rounded-pill bg-violet px-6 text-label text-ink"
              >
                Show all levels
              </button>
            )}
          </div>
        ) : (
          <>
            <SongGrid songs={songs} />
            {query.hasNextPage && (
              <div className="mt-8 flex justify-center">
                <button
                  type="button"
                  onClick={() => void query.fetchNextPage()}
                  disabled={query.isFetchingNextPage}
                  className="inline-flex h-(--size-control) items-center rounded-pill border border-hairline px-6 text-label text-violet-light hover:bg-card disabled:opacity-40"
                >
                  Show more songs
                </button>
              </div>
            )}
          </>
        )}
      </section>
    </div>
  );
}
