import { test, type Page } from "@playwright/test";
import { mockApi, wordsSong } from "./fixtures";

type Card = { id: string; lemma: string } & Record<string, unknown>;

export const isPhone = () => test.info().project.name === "phone";

/** A word in a line of the test song. An article in the line is hidden with its noun. */
export function card(id: string, lemma: string, text: string, { article, ...more }: { article?: string } & Record<string, unknown> = {}): Card {
  const start = text.indexOf(lemma);
  const before = article ? text.indexOf(article) : -1;
  return {
    id, lemma, partOfSpeech: "NOUN", gender: null, meanings: [`meaning of ${lemma}`], plural: null, present: null, past: null, perfect: null, saved: false, daysIfKnown: 3,
    line: {
      songSlug: "test-song", songTitle: "Das Testlied", text, translation: `English for ${lemma}`, audioUrl: "/media/audio/test.wav", startMs: 1_500, endMs: 2_300,
      words: [{ start, end: start + lemma.length, article: article ? { start: before, end: before + article.length } : null }],
    },
    ...more,
  };
}

export const city = card("c1", "Stadt", "und die Stadt wird leise", { article: "die", gender: "FEMININE", meanings: ["city", "town"], plural: "die Städte" });
export const stay = card("c2", "bleiben", "wir bleiben hier", { partOfSpeech: "VERB", meanings: ["to stay"], present: "er bleibt", past: "er blieb", perfect: "er ist geblieben" });
export const fine = card("c3", "schön", "das ist schön", { partOfSpeech: "ADJECTIVE", meanings: ["beautiful"] });

type Options = { cards?: Card[]; more?: Card[]; again?: Card[]; begun?: boolean; guest?: boolean; counts?: { cards: number; gaps: number }; audioSeconds?: number };

/** A learner with these words due, or a guest. `calls` holds what the page told the server. */
export async function mockReviews(page: Page, { cards = [], more = [], again, begun = true, guest = false, counts, audioSeconds }: Options = {}) {
  const state = { calls: [] as string[], refuse: false };
  await mockApi(page, audioSeconds);
  const song = { id: "s1", slug: "words-song", title: "Am Brunnen", artist: "", level: "A2", durationMs: 6_000, coverUrl: null };
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({ json: { items: [{ ...song, title: wordsSong.title }], page: 0, size: 20, totalItems: 1, totalPages: 1 } }));
  if (!guest) await page.addInitScript(() => localStorage.setItem("lyricsync.signed-in", "true"));
  await page.route(/\/api\/(auth|me|favourites|continue-listening|progress|vocab)\b/, (route) => {
    const { pathname } = new URL(route.request().url());
    if (pathname === "/api/auth/options") return route.fulfill({ json: { google: false } });
    if (pathname === "/api/me/learner") {
      if (route.request().method() === "PATCH") state.calls.push(`PATCH ${route.request().postData()}`);
      return route.fulfill({ json: { displayName: "Ana", level: "A2", timezone: "UTC", hintsSeen: ["press-and-hold", "click-a-word"] } });
    }
    if (pathname.startsWith("/api/auth/")) {
      return guest ? route.fulfill({ status: 401, json: {} }) : route.fulfill({ json: { email: "a@example.com", emailVerified: true, role: "LEARNER" } });
    }
    return route.fulfill({ json: [] });
  });
  await page.route("**/api/reviews/**", (route) => {
    const request = route.request();
    const { pathname, search } = new URL(request.url());
    const path = pathname.replace("/api/reviews/", "");
    if (path === "count") return route.fulfill({ json: counts ?? { cards: cards.length, gaps: cards.length } });
    if (path === "songs") return route.fulfill({ json: { again: null, next: { song, finished: false } } });
    if (path === "due") return route.fulfill({ json: { due: cards.length, more: true, begun, cards } });
    state.calls.push(`${request.method()} ${path}${search} ${(request.postData() ?? "").replace("{}", "")}`.trim());
    if (state.refuse) return route.fulfill({ status: 500, json: {} });
    if (path === "again") return route.fulfill({ json: { due: cards.length, more: true, begun, cards: again ?? cards } });
    if (path === "more") return route.fulfill({ json: { due: more.length, more: true, begun: true, cards: more } });
    return route.fulfill({ status: 204 });
  });
  return state;
}
