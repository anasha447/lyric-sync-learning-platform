import { GalleryVerticalEnd } from "lucide-react";
import type { Metadata } from "next";
import { EmptyState } from "@/components/empty-state";
import { PageLights } from "@/components/songs/ambient-glow";

export const metadata: Metadata = { title: "Review" };

export default function ReviewPage() {
  return (
    <section className="relative isolate flex flex-col gap-6">
      <PageLights />
      <h1 className="font-display text-headline text-ink max-md:sr-only">Review</h1>
      <EmptyState icon={GalleryVerticalEnd} color="text-sound" line="Play a song and save the words you like." note="They come back here, with the line you heard them in." action={{ label: "Browse songs", href: "/library" }} />
    </section>
  );
}
