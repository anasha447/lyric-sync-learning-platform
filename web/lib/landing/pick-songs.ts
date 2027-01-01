import { artworkFor } from "@/lib/artwork";
import type { SongSummary } from "@/lib/songs";

/** A song for the landing page, with the category it was chosen for. */
export type PickedSong = { song: SongSummary; category?: string };

/**
 * Songs that differ as much as the library allows: first by category, then by the shape on their cover.
 * Among equals the order of the library decides.
 */
export function pickSongs(songs: readonly SongSummary[], atMost: number): PickedSong[] {
  const left = [...songs];
  const picked: PickedSong[] = [];
  const categories = new Set<string>();
  const shapes = new Set<string>();
  const newCategory = (song: SongSummary) => song.categories?.find(({ slug }) => !categories.has(slug));
  const score = (song: SongSummary) => (newCategory(song) ? 2 : 0) + (shapes.has(artworkFor(song.slug).shape) ? 0 : 1);

  while (left.length > 0 && picked.length < atMost) {
    const best = left.reduce((a, b) => (score(b) > score(a) ? b : a));
    const category = newCategory(best) ?? best.categories?.[0];
    picked.push({ song: best, category: category?.name });
    if (category) categories.add(category.slug);
    shapes.add(artworkFor(best.slug).shape);
    left.splice(left.indexOf(best), 1);
  }
  return picked;
}
