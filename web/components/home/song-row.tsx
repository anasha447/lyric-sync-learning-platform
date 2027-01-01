import { ArrowRight } from "lucide-react";
import Link from "next/link";
import { useId } from "react";
import { SongCard, SongCardSkeleton } from "@/components/songs/song-card";
import type { SongSummary } from "@/lib/songs";

const SONGS = 5;
/** Phones and tablets swipe and see a part of the next card; on a PC five stand side by side. `relative` keeps what only screen readers see inside. */
export const swipe = "relative -mx-4 flex snap-x scroll-px-4 gap-4 overflow-x-auto px-4 pt-1 [scrollbar-width:none] md:-mx-6 md:scroll-px-6 md:px-6 lg:mx-0 lg:overflow-visible lg:px-0";
const row = `${swipe} lg:grid lg:grid-cols-5 lg:gap-5`;
const cell = "w-41 shrink-0 snap-start md:w-52 lg:w-auto lg:min-w-0";

export function SongRow({ title, href, songs }: { title: string; href: string; songs: readonly SongSummary[] }) {
  const id = useId();
  return (
    <section aria-labelledby={id} className="flex flex-col gap-3">
      <div className="flex items-center justify-between gap-6">
        <h2 id={id} className="truncate font-display text-headline text-ink">
          {title}
        </h2>
        <Link
          href={href}
          className="group inline-flex h-(--size-control) shrink-0 items-center gap-1 text-label text-violet-light transition-colors duration-(--duration-instant) hover:text-ink"
        >
          See all<span className="sr-only">: {title}</span>
          <ArrowRight size={16} strokeWidth={1.5} aria-hidden className="transition-transform duration-(--duration-instant) group-hover:translate-x-0.5" />
        </Link>
      </div>
      <ul className={row}>
        {songs.slice(0, SONGS).map((song) => (
          <li key={song.id} className={cell}>
            <SongCard song={song} />
          </li>
        ))}
      </ul>
    </section>
  );
}

export function SongRowSkeleton() {
  return (
    <div aria-hidden className="flex flex-col gap-3">
      <div className="flex h-(--size-control) items-center">
        <div className="skeleton h-6 w-32 rounded-sm" />
      </div>
      <div className={row}>
        {Array.from({ length: SONGS }, (_, i) => (
          <div key={i} className={cell}>
            <SongCardSkeleton />
          </div>
        ))}
      </div>
    </div>
  );
}
