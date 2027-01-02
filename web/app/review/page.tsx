import type { Metadata } from "next";
import { EmptyState } from "@/components/empty-state";

export const metadata: Metadata = { title: "Review" };

export default function ReviewPage() {
  return (
    <section className="flex flex-col gap-6">
      <h1 className="font-display text-headline text-ink max-md:sr-only">Review</h1>
      <EmptyState line="Play a song and save words you like. They come back here, with the line you heard them in." action={{ label: "Browse songs", href: "/library" }} />
    </section>
  );
}
