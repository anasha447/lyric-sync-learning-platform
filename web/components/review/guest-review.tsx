"use client";

import { useQuery, useQueryClient, type QueryClient } from "@tanstack/react-query";
import { GalleryVerticalEnd } from "lucide-react";
import { useState } from "react";
import { useAuthDialog } from "@/components/auth/auth-dialog";
import { EmptyState } from "@/components/empty-state";
import { SongsNotLoaded } from "@/components/songs/song-grid";
import { getJson, isNotFound } from "@/lib/api";
import { cardOf, changeGuestDay, exchangeOne, FREE_A_DAY, guestDay, heardSongs, pickWords } from "@/lib/review/guest-words";
import { inNewOrder, lastOpened } from "@/lib/review/opened";
import type { Exercise, ReviewCard } from "@/lib/review/reviews";
import { songQuery, type PublicSong, type SongPage } from "@/lib/songs";
import { NothingYet, quietAction } from "./finished";
import { ReviewLoading, ReviewPage } from "./review-page";
import { ReviewRound } from "./review-round";

/** Without those that aren't in the library any more. */
async function loadSongs(client: QueryClient, slugs: readonly string[]): Promise<PublicSong[]> {
  const songs = await Promise.all(
    [...new Set(slugs)].map((slug) =>
      client.fetchQuery(songQuery(slug)).catch((error) => {
        if (isNotFound(error)) return null;
        throw error;
      }),
    ),
  );
  return songs.filter((song) => song !== null);
}

/** Today's words, one of them another one if the guest left without doing anything: from the songs the guest played or else from the most listened one. */
async function loadCards(client: QueryClient, exercise: Exercise): Promise<ReviewCard[]> {
  const { picks, answered } = guestDay(exercise);
  const cardsOf = (songs: PublicSong[], from: typeof picks) =>
    from
      .filter(({ tokenId }) => !answered.includes(tokenId))
      .flatMap(({ slug, tokenId }) => {
        const song = songs.find((other) => other.slug === slug);
        return (song && cardOf(song, tokenId)) ?? [];
      });

  const others = guestDay(exercise === "cards" ? "gaps" : "cards").picks.flatMap(({ word }) => word ?? []);
  const opened = lastOpened(exercise);
  const pickedFrom = await loadSongs(client, picks.map(({ slug }) => slug));
  const today = opened?.untouched ? exchangeOne(pickedFrom, { picks, answered }, others) : picks;
  const known = cardsOf(pickedFrom, today);
  if (known.length > 0) {
    changeGuestDay(exercise, (day) => ({ ...day, picks: today }));
    return inNewOrder(known, opened);
  }

  const count = FREE_A_DAY - answered.length;
  let songs = await loadSongs(client, heardSongs());
  let fresh = pickWords(songs, count, others);
  if (fresh.length === 0) {
    const { items } = await getJson<SongPage>("/api/songs?sort=most-listened");
    songs = await loadSongs(client, items.slice(0, 1).map(({ slug }) => slug));
    fresh = pickWords(songs, count, others);
  }
  changeGuestDay(exercise, (day) => ({ ...day, picks: fresh }));
  return cardsOf(songs, fresh);
}

/** Two words a day in each exercise, without an account. */
export function GuestReview({ exercise }: { exercise: Exercise }) {
  const client = useQueryClient();
  const [before] = useState(() => guestDay(exercise).answered.length);
  const [wantsWords, setWantsWords] = useState(() => heardSongs().length > 0 || guestDay(exercise).picks.length > 0);
  const over = before >= FREE_A_DAY;
  const {
    data: cards,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["guest-review", exercise],
    queryFn: () => loadCards(client, exercise),
    enabled: wantsWords && !over,
    staleTime: Infinity,
    gcTime: 0,
  });

  if (!over && wantsWords && !isError && !cards) return <ReviewLoading exercise={exercise} />;
  if (!over && cards && cards.length > 0) {
    return (
      <ReviewRound
        exercise={exercise}
        cards={cards}
        finished={() => <FreeWordsUsed exercise={exercise} />}
        guest={{
          before,
          note: "free today",
          onAnswer: (id) => changeGuestDay(exercise, (day) => ({ ...day, answered: [...new Set([...day.answered, id])] })),
          onUndo: (id) => changeGuestDay(exercise, (day) => ({ ...day, answered: day.answered.filter((other) => other !== id) })),
        }}
      />
    );
  }
  return (
    <ReviewPage exercise={exercise}>
      {over ? (
        <FreeWordsUsed exercise={exercise} />
      ) : !wantsWords ? (
        <NothingYet busy={false} onRandom={() => setWantsWords(true)} />
      ) : isError ? (
        <SongsNotLoaded line="We couldn't load the words." onRetry={() => void refetch()} />
      ) : (
        <EmptyState
          icon={GalleryVerticalEnd}
          color="text-sound"
          line="There are no words to practise yet."
          note="They come with the songs you play."
          action={{ label: "Browse songs", href: "/library" }}
        />
      )}
    </ReviewPage>
  );
}

function FreeWordsUsed({ exercise }: { exercise: Exercise }) {
  const { openAuth } = useAuthDialog();
  return (
    <EmptyState
      icon={GalleryVerticalEnd}
      color="text-sound"
      line={exercise === "cards" ? "You've turned today's 2 free cards." : "You've filled today's 2 free gaps."}
      note="Sign up to go on with the words from your songs."
      action={{ label: "Sign up", onClick: () => openAuth({ name: "sign-up" }) }}
    >
      <button type="button" onClick={() => openAuth({ name: "log-in" })} className={quietAction}>
        I already have an account
      </button>
    </EmptyState>
  );
}
