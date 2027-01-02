import { expect, test, type Page } from "@playwright/test";
import { audioTime, goTo, mockApi, playerBar, silentWav, testSong, wordsSong } from "./fixtures";

const summary = (slug: string, title: string, level: string, id = slug) => ({ id, slug, title, artist: "Someone Famous", level, durationMs: 185_000 });
const list = (items: unknown[]) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: 1 });
const test1 = summary("test-song", testSong.title, "A2", testSong.id);
const words = summary("words-song", wordsSong.title, "B1", wordsSong.id);
const well = summary("am-brunnen", "Am Brunnen", "B1");
const all = [test1, words, well];

async function mockLibrary(page: Page) {
  await mockApi(page);
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({ json: list(all) }));
  await page.route(/\/api\/categories$/, (route) => route.fulfill({ json: [{ slug: "before-sleep", name: "Before sleep", songs: 3 }] }));
  await page.route(/\/api\/categories\/before-sleep/, (route) => route.fulfill({ json: { slug: "before-sleep", name: "Before sleep", songs: list([well]) } }));
}

/** What a guest's browser keeps: the first was played last. */
async function startSongs(page: Page, songs: { song: object; seconds: number }[]) {
  const started = songs.map((entry, i) => ({ ...entry, playedAt: new Date(Date.UTC(2027, 0, 1, 12 - i)).toISOString() }));
  await page.addInitScript((value) => {
    if (!localStorage.getItem("lyricsync.guest-songs")) localStorage.setItem("lyricsync.guest-songs", value);
  }, JSON.stringify({ started, removed: [], completed: [] }));
}

const stage = (page: Page) => page.getByRole("region", { name: /^(Continue listening|Now playing)$/ });
const tiles = (page: Page) => page.getByRole("list", { name: "More songs you started" }).getByRole("listitem");

test("a first visit shows the song of the day, new songs and a category", async ({ page }) => {
  await mockLibrary(page);
  await page.goto("/home");
  await expect(page.getByRole("heading", { level: 1, name: "Learn German with songs." })).toBeVisible();
  await expect(page.getByRole("region", { name: "Song of the day" }).getByRole("button", { name: "Start listening" })).toBeVisible();
  await expect(stage(page)).toHaveCount(0);
  await expect(page.getByRole("region", { name: "New songs" }).getByRole("listitem")).toHaveCount(3);
  await expect(page.getByRole("main")).not.toContainText("Someone Famous");

  await page.getByRole("link", { name: /^See all.*Before sleep$/ }).click();
  await expect(page).toHaveURL(/\/library\?category=before-sleep$/);
  const category = page.getByRole("region", { name: "Before sleep" });
  await expect(category.getByRole("listitem")).toHaveCount(1);
  await category.getByRole("link", { name: "All songs" }).click();
  await expect(page.getByRole("tab", { name: "All levels" })).toBeVisible();
});

test("the song somebody left waits with its line and goes on from there", async ({ page }) => {
  await mockLibrary(page);
  await startSongs(page, [{ song: words, seconds: 4 }]);
  await page.goto("/home");
  await expect(page.getByRole("heading", { level: 1, name: "Welcome back" })).toBeVisible();
  await expect(stage(page)).toContainText("Die alte Linde");
  await expect(stage(page)).toContainText("The old lime tree");
  await expect(stage(page).getByText("Linde", { exact: true })).toHaveClass(/text-gender-die/);
  await expect(page.getByRole("region", { name: "Song of the day" })).toHaveCount(0);

  await stage(page).getByRole("link", { name: "All lyrics" }).click();
  await expect(page).toHaveURL(/\/songs\/words-song#at=4$/);
  await expect(page.getByRole("button", { name: "Pause" }).filter({ visible: true }).first()).toBeVisible();
  expect(await audioTime(page)).toBeGreaterThanOrEqual(4);
});

test("Continue plays here: the line, the time and both players are one song", async ({ page }) => {
  await page.setViewportSize({ width: page.viewportSize()!.width, height: 560 }); // low enough to scroll the stage away
  await mockLibrary(page);
  await startSongs(page, [{ song: test1, seconds: 2 }, { song: words, seconds: 1 }]);
  await page.goto("/home");
  await expect(stage(page)).toContainText("Second line"); // the song has arrived
  await stage(page).getByRole("button", { name: "Continue", exact: true }).click();
  await expect(page.getByRole("region", { name: "Now playing" }).getByRole("button", { name: "Pause", exact: true })).toBeVisible();
  await expect(page).toHaveURL(/\/home$/);
  expect(await audioTime(page)).toBeGreaterThanOrEqual(2);
  await expect(stage(page)).toContainText("Letzte Zeile", { timeout: 15_000 }); // it moved on with the sound

  // at the top there is one player; below it the bar takes over, at the same moment
  await expect(playerBar(page)).toHaveCount(0);
  await page.mouse.move(200, 400);
  await page.mouse.wheel(0, 1_500);
  await expect(playerBar(page)).toBeVisible();
  await playerBar(page).getByRole("slider").focus();
  await page.keyboard.press("Home");
  await page.evaluate(() => document.querySelector("audio")!.pause());
  await expect(playerBar(page).getByRole("slider")).toHaveAttribute("aria-valuenow", "0");
  await stage(page).getByRole("button", { name: "Continue", exact: true }).scrollIntoViewIfNeeded();
  await expect(playerBar(page)).toHaveCount(0);
  await expect(stage(page)).toContainText("Erste Zeile");
  await expect(stage(page).getByRole("slider")).toHaveAttribute("aria-valuenow", "0");

  // a tile plays here as well, and the two songs change places
  await tiles(page).first().getByRole("button", { name: /^Continue/ }).click();
  await expect(stage(page)).toContainText(wordsSong.lines[0].text);
  await expect(tiles(page).first()).toContainText(testSong.title);
  await expect(page).toHaveURL(/\/home$/);
});

test("Space starts and pauses the song at the top of Home", async ({ page }) => {
  await mockLibrary(page);
  await startSongs(page, [{ song: test1, seconds: 1 }]); // the song of the day depends on the date
  await page.goto("/home");
  await expect(page.getByRole("button", { name: "Continue", exact: true })).toBeVisible();
  await page.keyboard.press("Space");
  const pause = page.getByRole("main").getByRole("button", { name: "Pause", exact: true }).first();
  await expect(pause).toBeVisible();
  await expect(page).toHaveURL(/\/home$/);
  await page.keyboard.press("Space");
  await expect(page.getByRole("button", { name: "Continue", exact: true })).toBeVisible();
  expect(await page.evaluate(() => document.querySelector("audio")!.paused)).toBe(true);
});

test("Play on a new song's card starts it on the stage, and the translation can be hidden", async ({ page }) => {
  await mockLibrary(page);
  await page.goto("/home");
  const card = page.getByRole("region", { name: "New songs" }).getByRole("listitem").filter({ hasText: testSong.title }).first();
  await card.scrollIntoViewIfNeeded();
  await card.getByRole("link").hover();
  await card.getByRole("button", { name: /^Play/ }).click();
  await expect(card.getByRole("button", { name: /^Pause/ })).toBeVisible();
  await expect(page).toHaveURL(/\/home$/);
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.1);
  const now = page.getByRole("region", { name: "Now playing" });
  await expect(now.getByRole("heading")).toHaveText(testSong.title);
  await expect(now).toContainText(/(First|Second) line/);
  await now.getByRole("button", { name: "Show translations" }).click();
  await expect(now).not.toContainText(/(First|Second) line/);
  await expect(now).toContainText("Zeile");
});

test("a started song can be removed, and Undo brings it back", async ({ page }) => {
  await mockLibrary(page);
  await startSongs(page, [{ song: words, seconds: 4 }, { song: test1, seconds: 90 }, { song: well, seconds: 20 }]);
  await page.goto("/home");
  await expect(tiles(page)).toHaveCount(2);
  await tiles(page).first().getByRole("button", { name: /^Remove/ }).click();
  await expect(tiles(page)).toHaveCount(1);
  await page.getByRole("button", { name: "Undo" }).click();
  await expect(tiles(page)).toHaveCount(2);
  await expect(tiles(page).first()).toContainText(testSong.title);

  // without the song on the stage, the next one takes its place
  await stage(page).getByRole("button", { name: /^Remove/ }).click();
  await expect(stage(page)).toContainText(testSong.title);
  await page.reload();
  await expect(stage(page)).toContainText(testSong.title);
  await expect(tiles(page)).toHaveCount(1);
});

test("a song that is left halfway waits on Home", async ({ page }) => {
  test.slow();
  await mockLibrary(page);
  await page.route("**/media/audio/test.wav", (route) => route.fulfill({ body: silentWav(30), contentType: "audio/wav" }));
  await page.goto("/songs/test-song");
  await page.getByRole("button", { name: "Play", exact: true }).filter({ visible: true }).first().click();
  await expect.poll(() => audioTime(page), { timeout: 25_000 }).toBeGreaterThan(11);
  // left while it still plays
  await page.getByRole("link", { name: "Back to the library" }).or(page.getByRole("link", { name: "Library" })).filter({ visible: true }).first().click();
  await expect(page).toHaveURL(/\/library$/);
  await goTo(page, "Home");
  await expect(stage(page)).toContainText(testSong.title);
});

test("a learner's songs come from the account, and the player reports to it", async ({ page }) => {
  test.slow();
  const sent: string[] = [];
  await page.addInitScript(() => localStorage.setItem("lyricsync.signed-in", "true"));
  await mockLibrary(page);
  await page.route("**/media/audio/test.wav", (route) => route.fulfill({ body: silentWav(18), contentType: "audio/wav" }));
  await page.route(/\/api\/(auth|me|favourites)\//, (route) => {
    const { pathname } = new URL(route.request().url());
    if (pathname === "/api/favourites/ids") return route.fulfill({ json: [] });
    if (pathname.startsWith("/api/me/")) return route.fulfill({ json: { displayName: "Anas", level: null, hintsSeen: [] } });
    return route.fulfill({ json: { email: "anas@example.com", emailVerified: true, role: "LEARNER" } });
  });
  let started = [{ song: test1, positionMs: 2_000, playedAt: "2027-01-01T10:00:00Z" }];
  await page.route(/\/api\/(continue-listening|progress)/, (route) => {
    const request = route.request();
    if (request.method() === "GET") return route.fulfill({ json: started });
    const { pathname } = new URL(request.url());
    sent.push(`${request.method()} ${pathname}`);
    if (pathname.endsWith("/complete")) started = [];
    return route.fulfill({ status: 204 });
  });
  await page.goto("/home");
  await expect(page.getByRole("heading", { level: 1, name: "Welcome back, Anas" })).toBeVisible();
  await stage(page).getByRole("button", { name: "Continue", exact: true }).click();
  // ten seconds of listening count; the last five belong to the end
  await expect.poll(() => sent, { timeout: 30_000 }).toEqual([
    `PUT /api/continue-listening/${testSong.id}`,
    `POST /api/progress/songs/${testSong.id}/complete`,
  ]);
});

test("search leads to the songs, and suggests others when nothing is found", async ({ page }, testInfo) => {
  await mockLibrary(page);
  await page.route(/\/api\/search\?/, (route) => {
    const found = new URL(route.request().url()).searchParams.get("q") === "brunnen";
    return route.fulfill({ json: { ...list(found ? [well] : []), similar: found ? [] : [well] } });
  });
  await page.goto("/home");
  await expect(page.getByRole("region", { name: "New songs" })).toBeVisible();
  const field = page.getByRole("searchbox", { name: "Search songs" }).filter({ visible: true });
  if (testInfo.project.name === "phone") {
    await page.getByRole("link", { name: "Search songs" }).click();
    await expect(field).toBeFocused();
  }
  await field.fill("brunnen");
  await field.press("Enter");
  await expect(page).toHaveURL(/\/library\?q=brunnen$/);
  await expect(page.getByRole("region", { name: "Songs for “brunnen”" }).getByRole("listitem")).toHaveCount(1);

  await field.fill("brunen");
  await field.press("Enter");
  await expect(page.getByRole("region", { name: "No songs for “brunen”" })).toContainText("Did you mean one of these?");
});

test("the search field types what can be searched, until somebody writes", async ({ page }, testInfo) => {
  test.slow();
  await mockLibrary(page);
  await page.goto(testInfo.project.name === "phone" ? "/library" : "/home");
  const search = page.getByRole("search").filter({ visible: true });
  for (const word of ["song", "artist", "level"]) await expect(search.getByText(`Search ${word}`, { exact: true })).toBeVisible({ timeout: 15_000 }); // one round takes about 11 s
  await search.getByRole("searchbox").fill("A2");
  await expect(search.getByText(/^Search/)).toBeHidden();
});

test("with reduced motion the search words stand still", async ({ page }) => {
  await mockLibrary(page);
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/library");
  await expect(page.getByText("Search song, artist or level")).toBeVisible();
});

test("without songs Home offers to try again", async ({ page }) => {
  let down = true;
  await page.route(/\/api\/songs\?/, (route) => (down ? route.fulfill({ status: 400, json: {} }) : route.fulfill({ json: list([well]) })));
  await page.goto("/home");
  await expect(page.getByText("We couldn't load the songs.")).toBeVisible();
  down = false;
  await page.getByRole("button", { name: "Try again" }).click();
  await expect(page.getByRole("region", { name: "Song of the day" })).toContainText("Am Brunnen");
});

test("every colour of the design exists on the page", async ({ page }) => {
  await page.goto("/home");
  const missing = await page.evaluate(() =>
    ["page", "frame", "card", "violet", "violet-light", "sound", "teal", "teal-light", "ink", "ink-muted"].filter(
      (name) => !getComputedStyle(document.documentElement).getPropertyValue(`--color-${name}`),
    ),
  );
  expect(missing).toEqual([]);
});
