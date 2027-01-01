import { expect, test, type Page } from "@playwright/test";
import { audioTime, goTo, mockApi, silentWav, testSong } from "./fixtures";

const summary = (slug: string, title: string, level: string) => ({ slug, title, artist: "Someone Famous", level, durationMs: 185_000 });
const list = (items: unknown[]) => ({ items, page: 0, size: 20, totalItems: items.length, totalPages: 1 });

async function mockList(page: Page) {
  const items = [summary("test-song", testSong.title, "A2"), summary("am-brunnen", "Am Brunnen", "B1")];
  await page.route(/\/api\/songs\?/, (route) => route.fulfill({ json: list(items) }));
}

test("a first visit shows the song of the day and the songs by level", async ({ page }) => {
  await mockList(page);
  await page.goto("/home");
  await expect(page.getByRole("heading", { level: 1, name: "Learn German with songs." })).toBeVisible();
  await expect(page.getByRole("region", { name: "Song of the day" }).getByRole("link", { name: "Open the song" })).toBeVisible();
  await expect(page.getByText("Continue listening")).toHaveCount(0);
  await expect(page.getByRole("main")).not.toContainText("Someone Famous");
  await expect(page.getByRole("region", { name: "A2 songs" })).toContainText("3:05");

  await page.getByRole("link", { name: "See all B1 songs" }).click();
  await expect(page).toHaveURL(/\/library\?level=B1$/);
  await expect(page.getByRole("tab", { name: "B1" })).toHaveAttribute("aria-selected", "true");
});

test("Continue listening goes on where the learner stopped", async ({ page }) => {
  await mockApi(page);
  await mockList(page);
  await page.goto("/home");
  await page.evaluate(() =>
    localStorage.setItem("lyricsync.last-song", JSON.stringify({ slug: "test-song", title: "Das Testlied", level: "A2", seconds: 3, duration: 12 })),
  );
  await page.reload();
  await expect(page.getByRole("heading", { level: 1, name: "Welcome back" })).toBeVisible();
  await page.getByRole("link", { name: /Continue listening/ }).click();
  await expect(page.getByRole("button", { name: "Pause" }).filter({ visible: true }).first()).toBeVisible();
  expect(await audioTime(page)).toBeGreaterThanOrEqual(3);
});

test("a song that is left halfway waits on Home", async ({ page }) => {
  await mockApi(page);
  await page.route("**/media/audio/test.wav", (route) => route.fulfill({ body: silentWav(30), contentType: "audio/wav" }));
  await mockList(page);
  await page.goto("/songs/test-song");
  await page.getByRole("button", { name: "Play", exact: true }).filter({ visible: true }).first().click();
  await expect.poll(() => audioTime(page)).toBeGreaterThan(5.5);
  await page.getByRole("button", { name: "Pause", exact: true }).filter({ visible: true }).first().click();
  await page.getByRole("link", { name: "Back to the library" }).or(page.getByRole("link", { name: "Library" })).filter({ visible: true }).first().click();
  await expect(page).toHaveURL(/\/library$/);
  await goTo(page, "Home");
  await expect(page.getByRole("link", { name: /Continue listening/ })).toContainText(testSong.title);
});

test("without songs Home offers to try again", async ({ page }) => {
  let down = true;
  await page.route(/\/api\/songs\?/, (route) =>
    down ? route.fulfill({ status: 400, json: {} }) : route.fulfill({ json: list([summary("am-brunnen", "Am Brunnen", "B1")]) }),
  );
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
