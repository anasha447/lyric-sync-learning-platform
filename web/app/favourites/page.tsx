import type { Metadata } from "next";
import { FavouriteSongs } from "@/components/favourites/favourite-songs";

export const metadata: Metadata = { title: "Favourites" };

export default function FavouritesPage() {
  return (
    <section className="flex flex-col gap-6">
      <h1 className="font-display text-headline text-ink max-md:sr-only">Favourites</h1>
      <FavouriteSongs />
    </section>
  );
}
