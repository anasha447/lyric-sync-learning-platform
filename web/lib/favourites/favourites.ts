"use client";

import { useInfiniteQuery, useMutation, useQuery, useQueryClient, type InfiniteData } from "@tanstack/react-query";
import { HeartOff } from "lucide-react";
import { ApiError, getJson, sendJson } from "@/lib/api";
import { LEARNER, useAccount } from "@/lib/auth/use-session";
import { nextPage, songsOf, type SongPage, type SongSummary } from "@/lib/songs";
import { useRemoveLater } from "@/lib/use-remove-later";

/** Below the learner's key, so it is forgotten with everything else when somebody signs out. */
const FAVOURITES = [...LEARNER, "favourites"] as const;
const IDS = [...FAVOURITES, "ids"] as const;
const SONGS = [...FAVOURITES, "songs"] as const;

type Pages = InfiniteData<SongPage, number>;

/** The ids after a click. Undefined stays undefined: one song isn't the whole list. */
export function withFavourite(ids: string[] | undefined, id: string, wanted: boolean): string[] | undefined {
  if (!ids) return ids;
  if (!wanted) return ids.filter((other) => other !== id);
  return ids.includes(id) ? ids : [id, ...ids];
}

/** The loaded pages after a click. The server cuts them anew a moment later. */
export function withFavouriteSong(data: Pages | undefined, song: SongSummary, wanted: boolean): Pages | undefined {
  if (!data || (wanted && songsOf(data.pages).some(({ id }) => id === song.id))) return data;
  return {
    ...data,
    pages: data.pages.map((page, i) => {
      const others = page.items.filter(({ id }) => id !== song.id);
      return { ...page, items: wanted && i === 0 ? [song, ...others] : others };
    }),
  };
}

/** The ids of all favourites. One request for every heart on the page. */
export function useFavouriteIds() {
  const account = useAccount();
  return useQuery({
    queryKey: IDS,
    enabled: Boolean(account),
    queryFn: ({ signal }) => getJson<string[]>("/api/favourites/ids", { signal }),
  });
}

/** The songs themselves for the Favourites page, the newest first, a page at a time. */
export function useFavouriteSongs() {
  const account = useAccount();
  return useInfiniteQuery({
    queryKey: SONGS,
    enabled: Boolean(account),
    queryFn: ({ pageParam, signal }) => getJson<SongPage>(`/api/favourites?page=${pageParam}`, { signal }),
    initialPageParam: 0,
    getNextPageParam: nextPage,
  });
}

/** Takes a song out of the Favourites page, with Undo. */
export function useRemoveFavourite() {
  const client = useQueryClient();
  const { gone, remove } = useRemoveLater("favourites");
  return {
    gone,
    remove: (song: SongSummary) =>
      remove({
        id: song.id,
        path: `/api/favourites/${song.id}`,
        name: song.title,
        icon: HeartOff,
        onRemoved: () => {
          client.setQueryData<string[]>(IDS, (ids) => withFavourite(ids, song.id, false));
          client.setQueryData<Pages>(SONGS, (data) => withFavouriteSong(data, song, false));
          void client.invalidateQueries({ queryKey: FAVOURITES });
        },
      }),
  };
}

/** Adds or removes a song. The heart changes at once, and back if it can't be saved. */
export function useSetFavourite(onProblem: (message: string) => void) {
  const client = useQueryClient();
  const show = (song: SongSummary, wanted: boolean) => {
    client.setQueryData<string[]>(IDS, (ids) => withFavourite(ids, song.id, wanted));
    client.setQueryData<Pages>(SONGS, (data) => withFavouriteSong(data, song, wanted));
  };

  return useMutation({
    mutationKey: FAVOURITES,
    scope: { id: "favourites" }, // one after another, so the last click wins
    mutationFn: ({ song, wanted }: { song: SongSummary; wanted: boolean }) =>
      sendJson(wanted ? "PUT" : "DELETE", `/api/favourites/${song.id}`),
    onMutate: async ({ song, wanted }) => {
      await client.cancelQueries({ queryKey: FAVOURITES });
      show(song, wanted);
    },
    onError: (error, { song, wanted }) => {
      show(song, !wanted);
      const gone = error instanceof ApiError && error.status === 404;
      onProblem(gone ? "This song isn't in the library any more." : "We couldn't save that. Try again.");
    },
    onSettled: () => {
      // with another click on its way, the server's list would be older than the page
      if (client.isMutating({ mutationKey: FAVOURITES }) <= 1) void client.invalidateQueries({ queryKey: FAVOURITES });
    },
  });
}
