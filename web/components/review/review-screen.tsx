"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { AlertCircle, GalleryVerticalEnd } from "lucide-react";
import { useState } from "react";
import { SongsNotLoaded } from "@/components/songs/song-grid";
import { useToast } from "@/components/toast";
import { sendJson } from "@/lib/api";
import { useAccount } from "@/lib/auth/use-session";
import { dueQuery, REVIEW_COUNT, type DueReviews, type Exercise } from "@/lib/review/reviews";
import { AllDone, NothingYet, RoundDone } from "./finished";
import { GuestReview } from "./guest-review";
import { ReviewLoading, ReviewPage } from "./review-page";
import { ReviewRound } from "./review-round";

/** Word cards and Fill the gap (DESIGN.md → Pages → Review): each has its own words today, and its own progress. */
export function ReviewScreen({ exercise }: { exercise: Exercise }) {
  const account = useAccount();
  if (account === undefined) return <ReviewLoading exercise={exercise} />;
  return account ? <LearnerReview exercise={exercise} /> : <GuestReview exercise={exercise} />;
}

function LearnerReview({ exercise }: { exercise: Exercise }) {
  const client = useQueryClient();
  const toast = useToast();
  const query = useQuery(dueQuery(exercise));
  const [round, setRound] = useState(0);
  const [busy, setBusy] = useState(false);

  /** What still waits first, then new words. */
  const more = async (left: number) => {
    setBusy(true);
    try {
      if (left > 0) await client.fetchQuery({ ...dueQuery(exercise), staleTime: 0 });
      else {
        const next = await sendJson<DueReviews>("POST", `/api/reviews/more?exercise=${exercise}`);
        client.setQueryData(dueQuery(exercise).queryKey, next);
        if (next.cards.length === 0) toast({ icon: GalleryVerticalEnd, text: "You have every word we have. New songs bring more." });
      }
      setRound((before) => before + 1);
      void client.invalidateQueries({ queryKey: REVIEW_COUNT });
    } catch {
      toast({ icon: AlertCircle, text: "We couldn't load more words. Try again." });
    } finally {
      setBusy(false);
    }
  };

  if (query.isPending) return <ReviewLoading exercise={exercise} />;
  if (query.isError) {
    return (
      <ReviewPage exercise={exercise}>
        <SongsNotLoaded line="We couldn't load your words." onRetry={() => void query.refetch()} />
      </ReviewPage>
    );
  }
  const { cards, due, begun } = query.data;
  const left = due - cards.length;
  if (cards.length === 0) {
    return (
      <ReviewPage exercise={exercise}>
        {begun ? <AllDone busy={busy} onMore={() => void more(0)} /> : <NothingYet busy={busy} onRandom={() => void more(0)} />}
      </ReviewPage>
    );
  }
  return (
    <ReviewRound
      key={round}
      exercise={exercise}
      cards={cards}
      finished={(answers) =>
        answers.length === 0 ? (
          <AllDone busy={busy} onMore={() => void more(left)} />
        ) : (
          <RoundDone exercise={exercise} answers={answers} busy={busy} left={left} onMore={() => void more(left)} />
        )
      }
    />
  );
}
