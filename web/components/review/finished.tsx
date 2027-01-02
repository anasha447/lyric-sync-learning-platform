"use client";

import { useQuery } from "@tanstack/react-query";
import { Check, GalleryVerticalEnd } from "lucide-react";
import Link from "next/link";
import { EmptyState, mainButton } from "@/components/empty-state";
import { LevelBadge } from "@/components/level-badge";
import { SongCover } from "@/components/songs/song-cover";
import { useLearner } from "@/lib/auth/use-session";
import { songsToHearQuery, type Exercise } from "@/lib/review/reviews";
import type { Answer, Recall } from "@/lib/review/session";
import { sentenceOfTheDay } from "@/lib/review/sentences";
import { cn } from "@/lib/utils";

export const quietAction = "-mt-3 inline-flex min-h-11 items-center rounded-pill px-3 text-body text-ink-muted hover:text-ink";

/** Nobody has to play a song first: random words are there at once. */
export function NothingYet({ busy, onRandom }: { busy: boolean; onRandom: () => void }) {
  return (
    <EmptyState
      icon={GalleryVerticalEnd}
      color="text-sound"
      line="Start with a few random words."
      note="Or play a song. Its words come here, with the line you heard them in."
      action={{ label: "Practise random words", disabled: busy, onClick: onRandom }}
    >
      <Link href="/library" className={quietAction}>
        Browse songs
      </Link>
    </EmptyState>
  );
}

type RoundDoneProps = {
  exercise: Exercise;
  answers: Answer[];
  /** How many words still wait today. */
  left: number;
  busy: boolean;
  onMore: () => void;
};

/** The end of a round: what was done, more words, and a song to listen to. */
export function RoundDone({ exercise, answers, left, busy, onMore }: RoundDoneProps) {
  const name = useLearner()?.displayName;
  const count = answers.length;
  const counted = (recall: Recall) => answers.filter((answer) => answer.recall === recall).length;
  const known = counted("KNOWN");
  const helped = counted("HELPED");
  const hard = counted("MISSED");
  const gaps = exercise === "gaps";
  const details = [
    known > 0 && `${known} ${gaps ? "at once" : "easy"}`,
    helped > 0 && `${helped} with a hint`,
    hard > 0 && (gaps ? `${hard} ${hard === 1 ? "comes" : "come"} back tomorrow` : `${hard} hard`),
  ];
  return (
    <div
      role="status"
      className="flex min-h-[calc(100dvh-var(--player-space)-var(--space-bottom)-9rem)] flex-col items-center justify-center pb-[6vh] text-center md:min-h-[calc(100dvh-var(--player-space)-12rem)]"
    >
      <p className="max-w-96 font-display text-headline text-balance text-ink md:text-[1.625rem]">
        {name ? `Nice work, ${name}:` : "Nice work:"}
        <br />
        {gaps ? (count === 1 ? "1 gap filled" : `${count} gaps filled`) : `${count} reviewed`}
      </p>
      <p className="mt-2 text-reading text-ink-muted">{details.filter(Boolean).join(", ")}</p>
      <button type="button" onClick={onMore} disabled={busy} className={cn(mainButton, "mt-8 disabled:opacity-40")}>
        {left > 0 ? "Keep going" : "5 more words"}
      </button>
      <div className="mt-8 max-w-full">
        <SongToHear />
      </div>
    </div>
  );
}

/** Nothing waits today: a kind sentence, and more for those who want it. */
export function AllDone({ busy, onMore }: { busy: boolean; onMore: () => void }) {
  const name = useLearner()?.displayName;
  return (
    <EmptyState
      icon={Check}
      color="text-sound"
      line={sentenceOfTheDay(new Date())}
      note={name ? `You're done for today, ${name}.` : "You're done for today."}
      action={{ label: "5 more words", disabled: busy, onClick: onMore }}
    >
      <SongToHear />
    </EmptyState>
  );
}

/** The song in which rested words wait, or one of the learner's level. */
function SongToHear() {
  const { data } = useQuery(songsToHearQuery);
  const song = data?.again?.song ?? data?.next?.song;
  if (!song) return null;
  const words = data?.again?.words ?? 0;
  return (
    <Link
      href={`/songs/${song.slug}`}
      prefetch={false}
      className="fade-in inline-flex max-w-full items-center gap-3.5 rounded-lg bg-card p-2 pr-4.5 text-left transition-[filter] duration-(--duration-instant) hover:brightness-115"
    >
      <SongCover slug={song.slug} title={song.title} decorative className="size-14 shrink-0 rounded-md" />
      <span className="min-w-0">
        <span className="block text-label text-ink-muted">
          {words === 0 ? "A song for you" : words === 1 ? "1 word waits in this song" : `${words} words wait in this song`}
        </span>
        <span lang="de" className="block truncate font-display text-title text-ink">
          {song.title}
        </span>
      </span>
      {song.level && (
        <span className="ml-4 shrink-0">
          <LevelBadge level={song.level} />
        </span>
      )}
    </Link>
  );
}
