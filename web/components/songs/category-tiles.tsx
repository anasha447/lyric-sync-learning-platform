"use client";

import { useQuery } from "@tanstack/react-query";
import Link from "next/link";
import { swipe } from "@/components/home/song-row";
import { categoriesQuery } from "@/lib/songs";
import { cn } from "@/lib/utils";
import { SongCover } from "./song-cover";

/** The categories that have enough songs. Without one there is no row, and nothing waits for it. */
export function CategoryTiles() {
  const { data: categories = [] } = useQuery(categoriesQuery);
  if (categories.length === 0) return null;
  return (
    <nav aria-label="Categories">
      <ul className={cn(swipe, "gap-3 lg:grid lg:grid-cols-4 lg:gap-5")}>
        {categories.map(({ slug, name }) => (
          <li key={slug} className="shrink-0 snap-start lg:min-w-0">
            <Link
              href={`/library?category=${encodeURIComponent(slug)}`}
              className="flex h-13 items-center gap-3 overflow-hidden rounded-md bg-card pr-4 font-display text-title text-ink transition-colors duration-(--duration-instant) hover:bg-card/70 lg:h-15"
            >
              <SongCover slug={slug} title={name} decorative className="h-full shrink-0" />
              <span className="truncate">{name}</span>
            </Link>
          </li>
        ))}
      </ul>
    </nav>
  );
}
