"use client";

import { useMutation, useQuery, useQueryClient, type QueryClient } from "@tanstack/react-query";
import { ApiError, sendJson } from "@/lib/api";
import { LEARNER } from "@/lib/auth/use-session";
import type { Word } from "@/lib/songs";
import { REVIEW_COUNT } from "@/lib/review/reviews";
import { WORD_LIST } from "./word-list";
import { headword } from "./words";

/** Below the learner's key, so it is forgotten when somebody signs out. */
const SAVED = [...LEARNER, "saved-here"] as const;

/** Words saved since the page was opened, with their id in the learner's list. */
type Saved = Record<string, string>;

/** One saved word covers every place it stands at. */
const keyOf = (word: Word) => `${headword(word)}/${word.pos}`;

/** The word was taken out of the list: its card offers to save it again. */
export const forgetSavedHere = (client: QueryClient, id: string) =>
  client.setQueryData<Saved>(SAVED, (saved = {}) => Object.fromEntries(Object.entries(saved).filter(([, savedId]) => savedId !== id)));

/** Saves a word for Review and Saved words, or takes it out again. Saving twice does no harm. */
export function useSavedWord(word: Word, onProblem: (message: string) => void) {
  const client = useQueryClient();
  const { data: saved } = useQuery<Saved>({ queryKey: SAVED, queryFn: () => ({}), enabled: false, initialData: {}, gcTime: Infinity });
  const id = saved[keyOf(word)];

  const { mutate, isPending } = useMutation({
    mutationFn: async (wanted: boolean) => {
      if (wanted) return (await sendJson<{ word: { id: string } }>("POST", "/api/vocab", { tokenId: word.id })).word.id;
      await sendJson("DELETE", `/api/vocab/${id}`);
      return null;
    },
    onSuccess: (newId) => {
      void client.invalidateQueries({ queryKey: WORD_LIST });
      void client.invalidateQueries({ queryKey: REVIEW_COUNT });
      client.setQueryData<Saved>(SAVED, (before = {}) => {
        const others = Object.entries(before).filter(([key]) => key !== keyOf(word));
        return Object.fromEntries(newId ? [...others, [keyOf(word), newId]] : others);
      });
    },
    onError: (error) => {
      const noEntry = error instanceof ApiError && error.status === 422;
      onProblem(noEntry ? "We don't have this word in our dictionary yet." : "We couldn't save that. Try again.");
    },
  });
  return { saved: id !== undefined, saving: isPending, setSaved: mutate };
}
