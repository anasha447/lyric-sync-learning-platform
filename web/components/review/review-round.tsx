"use client";

import { useQueryClient } from "@tanstack/react-query";
import { AlertCircle, Check, GalleryVerticalEnd } from "lucide-react";
import { useRef, useState, type ReactNode } from "react";
import { useToast } from "@/components/toast";
import { ApiError, sendJson } from "@/lib/api";
import { REVIEW_COUNT, type Exercise, type ReviewCard } from "@/lib/review/reviews";
import { answer, moved, placeIn, startSession, without } from "@/lib/review/session";
import { useRemoveLater } from "@/lib/use-remove-later";
import { fullName } from "@/lib/words/word-list";
import { GapTask } from "./gap-task";
import { ReviewPage } from "./review-page";
import { WordCard } from "./word-card";

type Props = {
  exercise: Exercise;
  cards: ReviewCard[];
  finished: (answers: { id: string; known: boolean }[]) => ReactNode;
  /** A guest's answers stay in the browser. `before` were answered earlier today. */
  guest?: { before: number; note: string; onAnswer: (id: string) => void; onUndo: (id: string) => void };
};

/** One round of cards or gaps. The server hears every answer at once, so leaving in between loses nothing. */
export function ReviewRound({ exercise, cards, finished, guest }: Props) {
  const client = useQueryClient();
  const toast = useToast();
  const [session, setSession] = useState(() => startSession(cards));
  const [first, setFirst] = useState(true);
  const { gone, remove } = useRemoveLater(`review-${exercise}`);
  /** Undo waits for its answer to arrive. */
  const sent = useRef(new Map<string, Promise<unknown>>());

  const shown = without(session, gone);
  const item = shown.queue[shown.index];
  if (!item) return <ReviewPage exercise={exercise}>{finished(shown.answers)}</ReviewPage>;
  const { card, again } = item;
  const name = fullName(card);
  const path = `/api/reviews/${card.id}`;
  const count = () => void client.invalidateQueries({ queryKey: REVIEW_COUNT });

  const tell = (known: boolean) => {
    if (again) return; // it counts once a day
    if (guest) return guest.onAnswer(card.id);
    const answered = sendJson("POST", `${path}/answer?exercise=${exercise}`, { known }, { keepalive: true });
    sent.current.set(card.id, answered);
    answered.then(count, (error) => {
      if (error instanceof ApiError && error.status === 404) return; // another tab took the word out
      toast({ icon: AlertCircle, text: "We couldn't save that. The word comes again." });
    });
  };
  const goOn = (known: boolean) => {
    setFirst(false);
    setSession((now) => answer(now, card.id, known, !guest));
  };
  const undo = () => {
    setSession(session);
    if (again) return;
    if (guest) return guest.onUndo(card.id);
    (sent.current.get(card.id) ?? Promise.resolve())
      .then(() => sendJson("DELETE", `${path}/answer?exercise=${exercise}`))
      .then(count, () => {});
  };
  const move = (step: 1 | -1) => {
    setFirst(false);
    setSession(moved(shown, step));
  };

  const { place, total } = placeIn(shown);
  const before = guest?.before ?? 0;
  return (
    <ReviewPage exercise={exercise} progress={{ place: place + before, total: total + before, again, note: guest?.note }}>
      {exercise === "cards" ? (
        <WordCard
          key={`${card.id}/${again}`}
          card={card}
          first={first}
          onBack={shown.index > 0 ? () => move(-1) : undefined}
          onNext={shown.index < shown.queue.length - 1 ? () => move(1) : undefined}
          onAnswer={(known) => {
            tell(known);
            goOn(known);
            toast({ icon: Check, text: `${name}: ${known ? "easy" : "hard"}`, action: { label: "Undo", onClick: undo } });
          }}
          onRemove={
            guest
              ? undefined
              : () =>
                  remove({
                    id: card.id,
                    path: `${path}?exercise=${exercise}`,
                    name,
                    icon: GalleryVerticalEnd,
                    onRemoved: () => {
                      setSession((now) => without(now, [card.id])); // for good: it is no longer in `gone`
                      count();
                    },
                  })
          }
        />
      ) : (
        <GapTask key={`${card.id}/${again}`} card={card} playAtOnce={!first} onSolved={tell} onNext={goOn} />
      )}
    </ReviewPage>
  );
}
