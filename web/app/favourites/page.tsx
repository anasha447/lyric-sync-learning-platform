import type { Metadata } from "next";
import { PageLights } from "@/components/songs/ambient-glow";
import { FavouriteSongs } from "@/components/favourites/favourite-songs";

export const metadata: Metadata = { title: "Favourites" };

export default function FavouritesPage() {
  return (
    <section className="relative isolate flex flex-col gap-6">
      <PageLights />
      <h1 className="font-display text-headline text-ink max-md:sr-only">Favourites</h1>
      <FavouriteSongs />
    </section>
  );
}
