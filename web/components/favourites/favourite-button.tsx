"use client";

import { Heart, HeartOff } from "lucide-react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { useToast } from "@/components/toast";
import { useAccount } from "@/lib/auth/use-session";
import { favouriteAfterLogin } from "@/lib/favourites/after-login";
import { useFavourites, useSetFavourite } from "@/lib/favourites/favourites";
import type { SongSummary } from "@/lib/songs";
import { cn } from "@/lib/utils";

/**
 * The heart (DESIGN.md → Components → Favourite button): keeps a song in Favourites or takes it out.
 * A guest signs in first; then FavouriteAfterLogin adds the song.
 */
export function FavouriteButton({ song, onCover, className }: { song: SongSummary; onCover?: boolean; className?: string }) {
  const account = useAccount();
  const { data: favourites } = useFavourites();
  const { openAuth } = useAuthDialog();
  const toast = useToast();
  const setFavourite = useSetFavourite((text) => toast({ icon: HeartOff, text }));
  const isFavourite = Boolean(account && favourites?.some(({ id }) => id === song.id));

  const onClick = () => {
    if (account) return setFavourite.mutate({ song, wanted: !isFavourite });
    favouriteAfterLogin.keep(song);
    openAuth({ name: "sign-up" });
  };

  return (
    <button
      type="button"
      aria-pressed={isFavourite}
      aria-label={`Favourite: ${song.title}`}
      title={isFavourite ? "Remove from Favourites" : "Add to Favourites"}
      // who is here, and what they have, isn't known yet: a click could do the opposite
      disabled={account === undefined || Boolean(account && !favourites)}
      onClick={onClick}
      className={cn("group/heart inline-flex size-(--size-icon) shrink-0 items-center justify-center rounded-pill", className)}
    >
      <span
        className={cn(
          "inline-flex items-center justify-center rounded-pill transition-colors duration-(--duration-instant)",
          onCover ? "size-8 bg-page/80" : "size-9 group-hover/heart:bg-card",
          isFavourite ? "text-teal-light" : "text-ink group-hover/heart:text-teal-light",
        )}
      >
        <Heart size={onCover ? 18 : 20} strokeWidth={1.5} fill={isFavourite ? "currentColor" : "none"} aria-hidden />
      </span>
    </button>
  );
}
