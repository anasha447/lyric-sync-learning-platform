"use client";

import { queryOptions, useQuery, useQueryClient } from "@tanstack/react-query";
import { GalleryVerticalEnd } from "lucide-react";
import { useRouter } from "next/navigation";
import { useToast } from "@/components/toast";
import { getJson, sendJson } from "@/lib/api";
import { LEARNER, useAccount } from "@/lib/auth/use-session";
import type { Level } from "@/lib/songs";
import type { HeardIn, SavedWord } from "@/lib/words/word-list";
import type { Place } from "./gaps";
import { inNewOrder, lastOpened } from "./opened";

export type Exercise = "cards" | "gaps";

/** GLOSSARY: Review card, as GET /api/reviews/due lists it. */
export type ReviewCard = Omit<SavedWord, "sightings" | "heardIn"> & { line: Omit<HeardIn, "words"> & { words: Place[] } };

/** `due` counts all words that wait today; `begun` is false for somebody who never had one. */
export type DueReviews = { due: number; more: boolean; begun: boolean; cards: ReviewCard[] };

/**
 * A round keeps its words: they are asked for again only for the next one. Somebody who left without
 * doing anything gets another order, and the server exchanges one or two new words.
 */
export const dueQuery = (exercise: Exercise) =>
  queryOptions({
    queryKey: [...LEARNER, "reviews", exercise] as const,
    queryFn: async ({ signal }) => {
      const opened = lastOpened(exercise);
      const due = opened?.untouched
        ? await sendJson<DueReviews>("POST", `/api/reviews/again?exercise=${exercise}`)
        : await getJson<DueReviews>(`/api/reviews/due?exercise=${exercise}`, { signal });
      return { ...due, cards: inNewOrder(due.cards, opened) };
    },
    staleTime: Infinity,
    gcTime: 0,
  });

export const REVIEW_COUNT = [...LEARNER, "review-count"] as const;
export type ReviewCounts = Record<Exercise, number>;
export const loadReviewCounts = () => getJson<ReviewCounts>("/api/reviews/count");

/** How many words wait, for the menu. Nothing for guests. */
export function useReviewCounts(): ReviewCounts {
  const account = useAccount();
  const { data } = useQuery({ queryKey: REVIEW_COUNT, queryFn: loadReviewCounts, enabled: Boolean(account), staleTime: 60_000 });
  return (account && data) || { cards: 0, gaps: 0 };
}

/** After a song: its words are ready. Not for somebody who is reviewing already. */
export function useOfferReview(): () => void {
  const client = useQueryClient();
  const router = useRouter();
  const toast = useToast();
  return async () => {
    const counts = await client.fetchQuery({ queryKey: REVIEW_COUNT, queryFn: loadReviewCounts, staleTime: 0 }).catch(() => null);
    const words = counts ? counts.cards + counts.gaps : 0;
    if (!counts || words === 0 || window.location.pathname.startsWith("/review")) return;
    toast({
      icon: GalleryVerticalEnd,
      text: words === 1 ? "1 word is ready to review." : `${words} words are ready to review.`,
      action: { label: "Review now", onClick: () => router.push(counts.cards > 0 ? "/review/cards" : "/review/gaps") },
    });
  };
}

type Song = { id: string; slug: string; title: string; level: Level | null };
export type SongsToHear = { again: { song: Song; words: number } | null; next: { song: Song; finished: boolean } | null };

export const songsToHearQuery = queryOptions({
  queryKey: [...LEARNER, "songs-to-hear"] as const,
  queryFn: ({ signal }) => getJson<SongsToHear>("/api/reviews/songs", { signal }),
  staleTime: 0,
});
