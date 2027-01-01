import type { Metadata } from "next";
import { EmptyState } from "@/components/empty-state";
import { Example } from "@/components/example";
import { cn } from "@/lib/utils";

export const metadata: Metadata = { title: "Saved words" };

const WORDS = [
  { word: "das Herz", gender: "neuter", color: "text-gender-das", meaning: "heart" },
  { word: "die Nacht", gender: "feminine", color: "text-gender-die", meaning: "page" },
  { word: "der Weg", gender: "masculine", color: "text-gender-der", meaning: "way, path" },
];

export default function SavedWordsPage() {
  return (
    <section className="flex flex-col gap-6">
      <h1 className="font-display text-headline text-ink max-md:sr-only">Saved words</h1>
      <EmptyState line="Look up a word in any song. Saving it is on its way; saved words are listed here." action={{ label: "Find a song", href: "/library" }} />
      <Example>
        <ul className="flex flex-col divide-y divide-hairline">
          {WORDS.map(({ word, gender, color, meaning }) => (
            <li key={word} className="flex items-baseline justify-between gap-4 py-3 first:pt-0 last:pb-0">
              <span lang="de" className={cn("font-display text-title", color)}>
                {word}
                <span lang="en" className="sr-only">, {gender}</span>
              </span>
              <span className="text-body text-ink-muted">{meaning}</span>
            </li>
          ))}
        </ul>
      </Example>
    </section>
  );
}
