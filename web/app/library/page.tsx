import type { Metadata } from "next";
import { Suspense } from "react";
import { SongLibrary } from "@/components/songs/song-library";

export const metadata: Metadata = { title: "Library" };

export default function LibraryPage() {
  return (
    // what the address asks for is known only in the browser
    <Suspense fallback={<h1 className="sr-only">Library</h1>}>
      <SongLibrary />
    </Suspense>
  );
}
