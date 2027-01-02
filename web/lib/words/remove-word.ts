"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { Bookmark } from "lucide-react";
import { useToast } from "@/components/toast";
import { ApiError, sendJson } from "@/lib/api";
import { LEARNER } from "@/lib/auth/use-session";
import { forgetSavedHere } from "./saved-words";
import { fullName, WORD_LIST, type SavedWord } from "./word-list";

const GONE = [...LEARNER, "removed-words"] as const;
/** As long as the toast with Undo is there. */
const UNDO_MS = 7_000;

/**
 * Takes a word out of the list. The server hears of it only when Undo is over: it forgets a word
 * with everything learned about it, and that couldn't be brought back.
 */
export function useRemoveWord() {
  const client = useQueryClient();
  const toast = useToast();
  const { data: gone } = useQuery<string[]>({ queryKey: GONE, queryFn: () => [], enabled: false, initialData: [], gcTime: Infinity });

  const remove = (word: SavedWord) => {
    const bringBack = () => client.setQueryData<string[]>(GONE, (ids = []) => ids.filter((id) => id !== word.id));
    const send = () => {
      stopWaiting();
      // keepalive: the page may be closing
      sendJson("DELETE", `/api/vocab/${word.id}`, {}, { keepalive: true })
        .catch((error) => {
          if (!(error instanceof ApiError) || error.status !== 404) throw error; // 404: another tab was faster
        })
        .then(
          () => {
            forgetSavedHere(client, word.id);
            void client.invalidateQueries({ queryKey: WORD_LIST });
          },
          () => {
            bringBack();
            toast({ icon: Bookmark, text: "We couldn't remove that. Try again." });
          },
        );
    };
    const timer = setTimeout(send, UNDO_MS);
    window.addEventListener("pagehide", send);
    const stopWaiting = () => {
      clearTimeout(timer);
      window.removeEventListener("pagehide", send);
    };

    client.setQueryData<string[]>(GONE, (ids = []) => [...ids, word.id]);
    toast({
      icon: Bookmark,
      text: `${fullName(word)} is removed`,
      action: {
        label: "Undo",
        onClick: () => {
          stopWaiting();
          bringBack();
        },
      },
    });
  };
  return { gone, remove };
}
