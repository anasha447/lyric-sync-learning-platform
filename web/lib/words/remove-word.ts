"use client";

import { useQueryClient, type InfiniteData } from "@tanstack/react-query";
import { Bookmark } from "lucide-react";
import { useRemoveLater } from "@/lib/use-remove-later";
import { forgetSavedHere } from "./saved-words";
import { fullName, WORD_LIST, type SavedWord, type WordPage } from "./word-list";

/** Takes a word out of the list. The server forgets it with everything learned about it. */
export function useRemoveWord() {
  const client = useQueryClient();
  const { gone, remove } = useRemoveLater("words");
  return {
    gone,
    remove: (word: SavedWord) =>
      remove({
        id: word.id,
        path: `/api/vocab/${word.id}`,
        name: fullName(word),
        icon: Bookmark,
        onRemoved: () => {
          forgetSavedHere(client, word.id);
          client.setQueriesData<InfiniteData<WordPage>>(
            { queryKey: WORD_LIST },
            (data) => data && { ...data, pages: data.pages.map((page) => ({ ...page, items: page.items.filter(({ id }) => id !== word.id) })) },
          );
          void client.invalidateQueries({ queryKey: WORD_LIST });
        },
      }),
  };
}
