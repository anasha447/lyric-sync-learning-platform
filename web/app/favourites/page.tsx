import type { Metadata } from "next";
import { PageLights } from "@/components/songs/ambient-glow";
import { FavouriteSongs } from "@/components/favourites/favourite-songs";

export const metadata: Metadata = { title: "Favourites" };

export default function FavouritesPage() {
  return (
    <section className="relative isolate flex flex-col">
      <PageLights />
      <FavouriteSongs />
    </section>
  );
}
