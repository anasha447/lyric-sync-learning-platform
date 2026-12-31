"use client";

import { ArrowLeft } from "lucide-react";
import Link from "next/link";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { EmptyState } from "@/components/empty-state";
import { SongGrid, SongGridSkeleton, SongsNotLoaded } from "@/components/songs/song-grid";
import { useAccount } from "@/lib/auth/use-session";
import { useFavourites } from "@/lib/favourites/favourites";

/** The learner's own songs, the newest first. */
export function FavouriteSongs() {
  const account = useAccount();
  const { data: songs, isError, refetch } = useFavourites();
  const { openAuth } = useAuthDialog();

  if (account === null) {
    return (
      <EmptyState
        line="Sign up to keep the songs you like in one place."
        action={{ label: "Sign up", onClick: () => openAuth({ name: "sign-up" }) }}
      />
    );
  }
  if (songs?.length) return <SongGrid songs={songs} />;
  if (songs) return <EmptyState line="Press the heart on a song to keep it here." action={{ label: "Browse songs", href: "/library" }} />;
  if (isError) return <SongsNotLoaded line="We couldn't load your favourites." onRetry={() => void refetch()} />;
  return (
    <div aria-busy="true" aria-label="Loading your favourites">
      <SongGridSkeleton />
    </div>
  );
}

/** Phones have no link to this page in their tab bar: it belongs to the library. */
export function BackToLibrary() {
  return (
    <Link
      href="/library"
      aria-label="Back to the library"
      className="-ml-2 inline-flex size-(--size-icon) items-center justify-center rounded-pill text-ink-muted hover:text-ink md:hidden"
    >
      <ArrowLeft size={24} strokeWidth={1.5} aria-hidden />
    </Link>
  );
}
