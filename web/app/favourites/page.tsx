import type { Metadata } from "next";
import { BackToLibrary, FavouriteSongs } from "@/components/favourites/favourite-songs";

export const metadata: Metadata = { title: "Favourites" };

export default function FavouritesPage() {
  return (
    <section className="flex flex-col gap-6">
      <div className="flex items-center gap-1">
        <BackToLibrary />
        <h1 className="font-display text-headline text-ink">Favourites</h1>
      </div>
      <FavouriteSongs />
    </section>
  );
}
