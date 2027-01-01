import type { Metadata } from "next";
import { PauseSong } from "@/components/player/pause-song";
import { EmptyState } from "@/components/empty-state";
import { Example } from "@/components/example";

export const metadata: Metadata = { title: "Review" };

export default function ReviewPage() {
  return (
    <section className="flex flex-col gap-6">
      <PauseSong />
      <h1 className="font-display text-headline text-ink max-md:sr-only">Review</h1>
      <EmptyState line="Saving words is on its way. Saved words come back here, with the line you heard them in." action={{ label: "Find a song", href: "/library" }} />
      <Example>
        <p lang="de" className="font-display text-headline text-gender-das">
          das Herz<span lang="en" className="sr-only">, neuter</span>
        </p>
        <p className="mt-1 text-body text-ink">heart</p>
        <p lang="de" className="mt-6 text-body text-ink-muted">
          Mein <strong className="text-ink">Herz</strong> schlägt laut.
        </p>
        <ul className="mt-6 grid grid-cols-4 gap-2 text-center text-label text-ink-muted">
          {["Again", "Hard", "Good", "Easy"].map((grade) => (
            <li key={grade} className="rounded-md bg-frame py-3">
              {grade}
            </li>
          ))}
        </ul>
      </Example>
    </section>
  );
}
