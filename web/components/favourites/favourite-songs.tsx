"use client";

import { Heart } from "lucide-react";
import { AnimatePresence, motion } from "motion/react";
import type { ReactNode } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { EmptyState } from "@/components/empty-state";
import { SongCover } from "@/components/songs/song-cover";
import { ShowMoreSongs, SongsNotLoaded } from "@/components/songs/song-grid";
import { useAccount } from "@/lib/auth/use-session";
import { useFavouriteSongs, useRemoveFavourite } from "@/lib/favourites/favourites";
import { duration, ease } from "@/lib/motion";
import { songsOf, type SongSummary } from "@/lib/songs";
import { useStartedSongs } from "@/lib/use-started-songs";
import { cn } from "@/lib/utils";
import { FavouriteRow, FavouriteRowsSkeleton } from "./favourite-row";

/** The learner's own songs, the newest first (DESIGN.md → Layout → Favourites). */
export function FavouriteSongs() {
  const account = useAccount();
  const { data, isError, refetch, hasNextPage, isFetchingNextPage, fetchNextPage } = useFavouriteSongs();
  const { gone, remove } = useRemoveFavourite();
  const started = useStartedSongs();
  const { openAuth } = useAuthDialog();
  const loaded = songsOf(data?.pages);
  const songs = loaded.filter(({ id }) => !gone.includes(id));

  if (account === null) {
    return (
      <Titled>
        <EmptyState
          icon={Heart}
          color="text-heart"
          line="Sign up to keep the songs you like in one place."
          action={{ label: "Sign up", onClick: () => openAuth({ name: "sign-up" }) }}
        />
      </Titled>
    );
  }
  if (songs.length || hasNextPage) {
    const total = (data?.pages[0]?.totalItems ?? loaded.length) - (loaded.length - songs.length);
    return (
      <div className="flex flex-col gap-6 md:gap-9">
        <Header newest={songs.slice(0, 3)} total={total} />
        <div>
          <ul aria-label="Favourite songs" className="flex flex-col md:-mx-4 md:gap-1">
            <AnimatePresence initial={false}>
              {songs.map((song) => (
                <motion.li
                  key={song.id}
                  initial={{ height: 0, opacity: 0 }}
                  animate={{ height: "auto", opacity: 1, transition: { duration: duration.standard, ease: ease.out } }}
                  exit={{ height: 0, opacity: 0, transition: { duration: duration.standard, ease: ease.out } }}
                  className="overflow-hidden"
                >
                  <FavouriteRow song={song} started={started?.find((entry) => entry.song.id === song.id)} onRemove={() => remove(song)} />
                </motion.li>
              ))}
            </AnimatePresence>
          </ul>
          {hasNextPage && <ShowMoreSongs busy={isFetchingNextPage} onClick={() => void fetchNextPage()} />}
        </div>
      </div>
    );
  }
  if (data) {
    return (
      <Titled>
        <EmptyState
          icon={Heart}
          color="text-heart"
          line="Press the heart on a song to keep it here."
          note="Then the songs you love are only one step away."
          action={{ label: "Browse songs", href: "/library" }}
        />
      </Titled>
    );
  }
  if (isError) {
    return (
      <Titled>
        <SongsNotLoaded line="We couldn't load your favourites." onRetry={() => void refetch()} />
      </Titled>
    );
  }
  return (
    <div aria-busy="true" aria-label="Loading your favourites" className="flex flex-col gap-6 md:gap-9">
      <Header newest={[]} />
      <FavouriteRowsSkeleton />
    </div>
  );
}

const Titled = ({ children }: { children: ReactNode }) => (
  <div className="flex flex-col gap-6">
    <h1 className="font-display text-headline text-ink max-md:sr-only">Favourites</h1>
    {children}
  </div>
);

/** From the back to the front: the newest lies on top, in the middle. */
const PLACES = ["z-2", "z-1 -translate-x-[34%] scale-88 -rotate-9", "translate-x-[34%] scale-88 rotate-9"];

/** The newest covers, like records on a table, in the heart's light. */
function Header({ newest, total }: { newest: SongSummary[]; total?: number }) {
  return (
    <div className="flex items-center gap-10 max-md:flex-col max-md:gap-5 max-md:pt-3 md:pt-2">
      <div aria-hidden className="relative flex h-32 w-56 shrink-0 items-center justify-center md:h-40 md:w-68">
        <span className="absolute -inset-10 rounded-pill bg-[radial-gradient(closest-side,var(--color-heart),transparent)] opacity-20" />
        {newest.length === 0 && <span className="size-32 rounded-xl bg-card motion-safe:animate-pulse md:size-40" />}
        {newest.map((song, i) => (
          <motion.span
            key={song.id}
            initial={{ opacity: 0 }}
            animate={{ opacity: 1, transition: { duration: duration.slow, ease: ease.out } }}
            className={cn("absolute size-32 md:size-40", PLACES[i])}
          >
            <SongCover slug={song.slug} title={song.title} decorative className="size-full rounded-xl shadow-overlay" />
          </motion.span>
        ))}
      </div>
      <div className="max-md:text-center">
        <h1 className="font-display text-display text-ink max-md:sr-only md:text-[2.5rem]">Favourites</h1>
        <p className="flex items-center gap-2 text-reading text-ink-muted max-md:justify-center md:mt-2">
          <Heart size={16} strokeWidth={1.5} fill="currentColor" aria-hidden className="text-heart" />
          {total === undefined ? "…" : total === 1 ? "1 song" : `${total} songs`}
        </p>
      </div>
    </div>
  );
}
