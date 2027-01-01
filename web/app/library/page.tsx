import type { Metadata } from "next";
import { Suspense } from "react";
import { SongLibrary } from "@/components/songs/song-library";

export const metadata: Metadata = { title: "Library" };

export default function LibraryPage() {
  return (
    <section className="flex flex-col gap-6">
      <h1 className="font-display text-headline text-ink max-md:sr-only">Library</h1>
      {/* the level in the address is known only in the browser */}
      <Suspense>
        <SongLibrary />
      </Suspense>
    </section>
  );
}
