import { infiniteQueryOptions, queryOptions } from "@tanstack/react-query";
import { ApiError, getJson } from "./api";
import { songKeys } from "./query-client";

export type Level = "A1" | "A2" | "B1" | "B2";

export type Gender = "MASCULINE" | "FEMININE" | "NEUTER";

/** A word of a line (GLOSSARY: Token), with everything its word card shows. */
export type Word = {
  id: string;
  index: number;
  text: string;
  /** Its place in the line's text; `end` is exclusive. */
  start: number;
  end: number;
  lemma: string;
  /** The word type; null when the dictionary doesn't have the word, and then it has no meanings. */
  pos: string | null;
  /** Only nouns have one. */
  gender: Gender | null;
  /** For either half of a split separable verb: the whole verb, and the other half's id. */
  separableLemma: string | null;
  partnerTokenId: string | null;
  meanings: string[];
  /** Key forms, ready to read (GLOSSARY): "die Bäume"; "er geht", "er ging", "er ist gegangen". Null if unknown. */
  plural: string | null;
  present: string | null;
  past: string | null;
  perfect: string | null;
};

/** One timed line (GLOSSARY: Line), as GET /api/songs/{slug} returns it. */
export type Line = {
  index: number;
  text: string;
  startMs: number;
  endMs: number;
  instrumental: boolean;
  /** GLOSSARY: Line translation. Not every line has one yet. */
  translation: string | null;
  tokens: Word[];
};

export type PublicSong = {
  id: string;
  slug: string;
  title: string;
  artist: string;
  level: Level;
  durationMs: number;
  audioUrl: string;
  /** Null when the song uses generated artwork. */
  coverUrl: string | null;
  lines: Line[];
};

export const LEVELS: readonly Level[] = ["A1", "A2", "B1", "B2"];

/** One song in the library, as GET /api/songs lists it. */
export type SongSummary = {
  id: string;
  slug: string;
  title: string;
  artist: string;
  level: Level | null;
  durationMs: number;
  /** By name, at most three. A copy of the list from before they existed, in a cache, has none. */
  categories?: { slug: string; name: string }[];
};

/** The songs of all loaded pages. One published meanwhile moves the others down, so the last of a page can come again. */
export const songsOf = (pages: readonly SongPage[] | undefined): SongSummary[] => [
  ...new Map(pages?.flatMap(({ items }) => items).map((song) => [song.id, song])).values(),
];

export type SongPage = {
  items: SongSummary[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
};

// a 404 won't fix itself; a network or server failure might
const retryUnlessClientError = (failures: number, error: Error) =>
  !(error instanceof ApiError && error.status < 500) && failures < 2;

/** Published songs never go stale in a session, so going back to a song costs no request (ADR-0011). */
export const songQuery = (slug: string) =>
  queryOptions({
    queryKey: songKeys.detail(slug),
    queryFn: ({ signal }) => getJson<PublicSong>(`/api/songs/${encodeURIComponent(slug)}`, { signal }),
    retry: retryUnlessClientError,
  });

export const nextPage = (last: SongPage) => (last.page + 1 < last.totalPages ? last.page + 1 : undefined);

/** The library names the orders worth offering now; a copy from before they existed, in a cache, doesn't. */
export type LibraryPage = SongPage & { orders?: string[] };

/** The library, a page at a time ("Show more songs"), optionally for one level and in another order. */
export const songListQuery = (level: Level | undefined, sort = "latest") =>
  infiniteQueryOptions({
    queryKey: songKeys.list(level, sort),
    queryFn: ({ pageParam, signal }) => {
      const params = new URLSearchParams({ page: String(pageParam) });
      if (level) params.set("level", level);
      if (sort !== "latest") params.set("sort", sort);
      return getJson<LibraryPage>(`/api/songs?${params}`, { signal });
    },
    initialPageParam: 0,
    getNextPageParam: nextPage,
    retry: retryUnlessClientError,
  });

/** A page of what was found; `similar` is what the person may have meant when that is nothing. */
export type SearchPage = SongPage & { similar: SongSummary[] };

/** Songs by title, artist and level (docs/PROJECT_SPEC.md → Finding songs). */
export const searchQuery = (text: string) =>
  infiniteQueryOptions({
    queryKey: songKeys.search(text),
    queryFn: ({ pageParam, signal }) => getJson<SearchPage>(`/api/search?${new URLSearchParams({ q: text, page: String(pageParam) })}`, { signal }),
    initialPageParam: 0,
    getNextPageParam: nextPage,
    retry: retryUnlessClientError,
  });

export type Category = { slug: string; name: string; songs: number };
export type CategoryPage = { slug: string; name: string; songs: SongPage };

/** The categories with enough songs for a row of their own. */
export const categoriesQuery = queryOptions({
  queryKey: songKeys.categories(),
  queryFn: ({ signal }) => getJson<Category[]>("/api/categories", { signal }),
  retry: retryUnlessClientError,
});

/** One category with its songs, the newest first. */
export const categoryQuery = (slug: string) =>
  infiniteQueryOptions({
    queryKey: songKeys.category(slug),
    queryFn: ({ pageParam, signal }) => getJson<CategoryPage>(`/api/categories/${encodeURIComponent(slug)}?page=${pageParam}`, { signal }),
    initialPageParam: 0,
    getNextPageParam: (last) => nextPage(last.songs),
    retry: retryUnlessClientError,
  });
