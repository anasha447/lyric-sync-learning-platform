import { LEVELS, type Level } from "./songs";

const ORDERS = [
  { value: "latest", label: "Latest" },
  { value: "most-listened", label: "Most listened" },
  { value: "most-favourited", label: "Most favourited" },
  { value: "shortest", label: "Shortest first" },
] as const;

export type SongSort = (typeof ORDERS)[number]["value"];

/** What the learner chose above the songs. It stands in the address, so Back from a song returns to it. */
export type LibraryChoice = { level: Level | undefined; sort: SongSort; notCompleted: boolean };

const NOT_COMPLETED = "not-completed";

export const choiceIn = (params: Pick<URLSearchParams, "get">): LibraryChoice => ({
  level: LEVELS.find((level) => level === params.get("level")),
  sort: ORDERS.find(({ value }) => value === params.get("sort"))?.value ?? "latest",
  notCompleted: params.get("show") === NOT_COMPLETED,
});

export function libraryAddress({ level, sort, notCompleted }: LibraryChoice): string {
  const params = new URLSearchParams();
  if (level) params.set("level", level);
  if (sort !== "latest") params.set("sort", sort);
  if (notCompleted) params.set("show", NOT_COMPLETED);
  return params.size > 0 ? `/library?${params}` : "/library";
}

/** The backend leaves out an order that makes no sense yet, like "most listened" while hardly anybody listened. */
export const offered = (orders: readonly string[] | undefined) => ORDERS.filter(({ value }) => orders?.includes(value));
