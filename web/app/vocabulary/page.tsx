import type { Metadata } from "next";
import { Suspense } from "react";
import { SavedWords } from "@/components/vocabulary/saved-words";

export const metadata: Metadata = { title: "Saved words" };

export default function SavedWordsPage() {
  return (
    // the address says what to show, and only the browser knows it
    <Suspense fallback={<h1 className="sr-only">Saved words</h1>}>
      <SavedWords />
    </Suspense>
  );
}
