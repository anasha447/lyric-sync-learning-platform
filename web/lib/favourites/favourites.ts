"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { ApiError, getJson, sendJson } from "@/lib/api";
import { LEARNER, useAccount } from "@/lib/auth/use-session";
import type { SongSummary } from "@/lib/songs";

/** Below the learner's key, so it is forgotten with everything else when somebody signs out. */
const FAVOURITES = [...LEARNER, "favourites"] as const;

/** The list after a click. Undefined stays undefined: one song isn't the whole list. */
export function withFavourite(songs: SongSummary[] | undefined, song: SongSummary, wanted: boolean): SongSummary[] | undefined {
  if (!songs) return songs;
  if (!wanted) return songs.filter(({ id }) => id !== song.id);
  return songs.some(({ id }) => id === song.id) ? songs : [song, ...songs];
}

/** The learner's favourites, the newest first. One request for every heart on the page. */
export function useFavourites() {
  const account = useAccount();
  return useQuery({
    queryKey: FAVOURITES,
    enabled: Boolean(account),
    queryFn: ({ signal }) => getJson<SongSummary[]>("/api/favourites", { signal }),
  });
}

/** Adds or removes a song. The heart changes at once, and back if it can't be saved. */
export function useSetFavourite(onProblem: (message: string) => void) {
  const client = useQueryClient();
  const show = (song: SongSummary, wanted: boolean) =>
    client.setQueryData<SongSummary[]>(FAVOURITES, (songs) => withFavourite(songs, song, wanted));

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
