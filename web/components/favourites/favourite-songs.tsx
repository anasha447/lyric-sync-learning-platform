"use client";

import { Heart } from "lucide-react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { EmptyState } from "@/components/empty-state";
import { ShowMoreSongs, SongGrid, SongGridSkeleton, SongsNotLoaded } from "@/components/songs/song-grid";
import { useAccount } from "@/lib/auth/use-session";
import { useFavouriteSongs } from "@/lib/favourites/favourites";
import { songsOf } from "@/lib/songs";

/** The learner's own songs, the newest first. */
export function FavouriteSongs() {
  const account = useAccount();
  const { data, isError, refetch, hasNextPage, isFetchingNextPage, fetchNextPage } = useFavouriteSongs();
  const songs = songsOf(data?.pages);
  const { openAuth } = useAuthDialog();

  if (account === null) {
    return (
      <EmptyState
        icon={Heart}
        color="text-heart"
        line="Sign up to keep the songs you like in one place."
        action={{ label: "Sign up", onClick: () => openAuth({ name: "sign-up" }) }}
      />
    );
  }
  if (songs.length || hasNextPage) {
    return (
      <div>
        <SongGrid songs={songs} />
        {hasNextPage && <ShowMoreSongs busy={isFetchingNextPage} onClick={() => void fetchNextPage()} />}
      </div>
    );
  }
  if (data) return <EmptyState icon={Heart} color="text-heart" line="Press the heart on a song to keep it here." action={{ label: "Browse songs", href: "/library" }} />;
  if (isError) return <SongsNotLoaded line="We couldn't load your favourites." onRetry={() => void refetch()} />;
  return (
    <div aria-busy="true" aria-label="Loading your favourites">
      <SongGridSkeleton />
    </div>
  );
}
