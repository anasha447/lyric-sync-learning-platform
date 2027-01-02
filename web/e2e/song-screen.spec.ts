import { expect, test } from "@playwright/test";
import { audioTime, mockApi, wordsSong } from "./fixtures";

// DESIGN.md → Layout → Song page (FE-5.10)

const long = "Ich träumt in seinem Schatten so manchen süßen Traum";
const song = {
  ...wordsSong,
  slug: "long-song",
  lines: Array.from({ length: 12 }, (_, index) => ({
    index, text: index % 2 ? long : "Am Brunnen vor dem Tore", startMs: index * 500, endMs: (index + 1) * 500,
    instrumental: false, translation: index % 2 ? "In its shade I dreamed so many a sweet dream" : "By the well", tokens: [],
  })),
};

test.beforeEach(async ({ page }) => {
  await mockApi(page);
  await page.route("**/api/songs/long-song", (route) => route.fulfill({ json: song }));
  await page.goto("/songs/long-song");
  await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
});

test("phone: at least three lines are readable at the start", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "the phone layout");
  await page.waitForTimeout(600);
  const player = (await page.getByRole("region", { name: "Player" }).boundingBox())!;
  const lines = await page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").all();
  const boxes = await Promise.all(lines.map(async (line) => (await line.boundingBox())!));
  expect(boxes.filter((box) => box.y + box.height <= player.y).length).toBeGreaterThanOrEqual(3);
});

test("while the song plays only the sung line is translated; paused, every line is, and the sung one keeps its place", async ({ page }) => {
  await page.goto("/songs/test-song");
  const shown = () => page.locator("[data-translation]").filter({ visible: true }).count();
  await expect.poll(shown).toBe(2); // before the start, to read
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(1.7);
  await page.evaluate(() => (document.querySelector("audio")!.playbackRate = 0.1)); // no other line until the end
  await expect.poll(shown).toBe(1);
  const sung = page.locator("li[aria-current='true']");
  await expect(sung).toContainText("Second line");
  await page.waitForTimeout(100); // the line has begun to grow
  await page.getByRole("list", { name: "Lyrics" }).evaluate((list) => Promise.all(list.getAnimations({ subtree: true }).map((each) => each.finished)));
  await page.waitForTimeout(300); // and has arrived
  const tops = await page.evaluate(async () => {
    const line = document.querySelector("li[aria-current='true']")!;
    const seen = [line.getBoundingClientRect().top];
    document.querySelector<HTMLButtonElement>("button[aria-label='Pause']")!.click();
    const start = performance.now();
    while (performance.now() - start < 700) {
      // after the frame is drawn: before that, the page hasn't followed the line yet
      await new Promise<void>((drawn) => requestAnimationFrame(() => setTimeout(drawn)));
      seen.push(line.getBoundingClientRect().top);
    }
    return seen;
  });
  expect(await shown()).toBe(2);
  expect(Math.max(...tops) - Math.min(...tops)).toBeLessThanOrEqual(2);
});

test("phone: the large cover shrinks into the row at the top while the page scrolls", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "on a PC the cover stays");
  await page.waitForTimeout(600);
  const cover = page.getByRole("img", { name: /^Cover of/ });
  await expect(cover).toHaveCount(1);
  const large = (await cover.boundingBox())!;
  expect(large.width).toBeGreaterThan(200);
  expect(large.x + large.width / 2).toBeCloseTo(195, 0);

  await page.mouse.move(195, 600);
  await page.mouse.wheel(0, 100);
  await expect.poll(async () => Math.round((await cover.boundingBox())!.y + (await cover.boundingBox())!.height)).toBe(Math.round(large.y + large.height) - 100); // it moves with the page
  await page.mouse.wheel(0, 300);
  await expect.poll(async () => Math.round((await cover.boundingBox())!.width)).toBe(48);
  const [small, title] = [(await cover.boundingBox())!, (await page.getByRole("heading", { level: 1 }).boundingBox())!];
  expect(small.y).toBeCloseTo(8, 0);
  expect(small.x + small.width).toBeLessThanOrEqual(title.x);

  await page.mouse.wheel(0, -900);
  await expect.poll(async () => Math.round((await cover.boundingBox())!.width)).toBe(Math.round(large.width));
});

test("phone: the lyrics move under the large cover; scrolling gives them the page, and back at the top the cover is there", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "on a PC the cover is beside the lyrics");
  const cover = page.getByRole("img", { name: /^Cover of/ });
  const coverWidth = async () => Math.round((await cover.boundingBox())!.width);
  const large = await coverWidth();
  const sungLineIsUnderTheCover = async () => {
    const [line, image, player] = await Promise.all([
      page.locator("li[aria-current='true']").boundingBox(), cover.boundingBox(), page.getByRole("region", { name: "Player" }).boundingBox(),
    ]);
    return line!.y > image!.y + image!.height && line!.y + line!.height < player!.y;
  };
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(2);
  await page.evaluate(() => document.querySelector("audio")!.pause());
  await expect.poll(sungLineIsUnderTheCover).toBe(true);
  expect(await coverWidth()).toBe(large);

  await page.mouse.move(195, 600);
  await page.mouse.wheel(0, 300);
  await expect.poll(coverWidth).toBe(48);
  await page.mouse.wheel(0, -3_000);
  await expect.poll(coverWidth).toBe(large);
  const firstLine = (await page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").first().boundingBox())!;
  expect(firstLine.y + firstLine.height).toBeLessThan((await page.getByRole("region", { name: "Player" }).boundingBox())!.y); // never an empty page
  await page.getByRole("button", { name: "Back to line" }).click();
  await expect.poll(sungLineIsUnderTheCover).toBe(true);
  expect(await coverWidth()).toBe(large);

  await page.waitForTimeout(600); // the page has arrived there
  await page.mouse.wheel(0, 300);
  await page.getByRole("button", { name: "Show the large cover" }).click();
  await expect.poll(coverWidth).toBe(large);
  await expect.poll(sungLineIsUnderTheCover).toBe(true);
});

test("scrolling up while the song plays is free: nothing pulls the learner back", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(3.1);
  await page.evaluate(() => (document.querySelector("audio")!.playbackRate = 0.25)); // a line takes 2 s
  await page.waitForTimeout(600);
  await page.mouse.move(195, 600);
  for (const way of [-120, -150]) {
    await page.mouse.wheel(0, way);
    await page.waitForTimeout(400);
    // the first line in sight stays where it is, for longer than the page waits for somebody who is ahead
    const moved = await page.evaluate(async () => {
      const top = document.querySelector("[data-covers='top']")?.getBoundingClientRect().bottom ?? 0;
      const first = [...document.querySelectorAll("ol.lyrics > li")].find((line) => line.getBoundingClientRect().top >= top)!;
      const before = first.getBoundingClientRect().top;
      await new Promise((passed) => setTimeout(passed, 1_900));
      return first.getBoundingClientRect().top - before;
    });
    expect(Math.abs(moved)).toBeLessThanOrEqual(2);
  }
  await expect(page.getByRole("button", { name: "Back to line" })).toBeVisible();
});

for (const looking of [false, true]) {
  test(`no line shakes when the song goes on${looking ? " while somebody looks elsewhere" : ""}`, async ({ page }) => {
    await page.getByRole("button", { name: "Play", exact: true }).click();
    await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(1.1);
    await page.evaluate(() => (document.querySelector("audio")!.playbackRate = 0.25)); // a line takes 2 s
    if (looking) {
      await page.mouse.move(195, 500);
      await page.mouse.wheel(0, 60);
    }
    await page.waitForTimeout(600);
    const back = await page.evaluate(async () => {
      const lines = [...document.querySelectorAll("ol.lyrics > li")];
      const sung = lines.findIndex((line) => line.ariaCurrent);
      const tops: number[][] = [];
      let until = Infinity;
      while (performance.now() < until) {
        await new Promise<void>((drawn) => requestAnimationFrame(() => setTimeout(drawn)));
        tops.push(lines.slice(sung, sung + 5).map((line) => line.getBoundingClientRect().top));
        if (until === Infinity && lines.findIndex((line) => line.ariaCurrent) !== sung) until = performance.now() + 700;
      }
      // how far each line went against its own way
      return tops[0].map((first, i) => {
        const way = Math.sign(tops.at(-1)![i] - first);
        return Math.max(...tops.slice(1).map((now, t) => way === 0 ? Math.abs(now[i] - tops[t][i]) : -way * (now[i] - tops[t][i])));
      });
    });
    expect(Math.max(...back)).toBeLessThan(1);
  });
}

test("a pause in the middle of a line change still leaves the sung line in the middle", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(1.1);
  const off = await page.evaluate(async () => {
    const sung = () => document.querySelector("ol.lyrics > [aria-current]");
    const before = sung();
    while (sung() === before) await new Promise(requestAnimationFrame);
    await new Promise((passed) => setTimeout(passed, 80));
    document.querySelector("audio")!.pause();
    await new Promise((passed) => setTimeout(passed, 900));
    const [line, top, bottom] = [sung()!.getBoundingClientRect(), document.querySelector("[data-covers='top']"), document.querySelector("[data-covers='bottom']")];
    const edge = (bar: Element | null, side: "top" | "bottom", none: number) => (bar?.getClientRects().length ? bar.getBoundingClientRect()[side] : none);
    return line.top + line.height / 2 - (edge(top, "bottom", 0) + edge(bottom, "top", innerHeight)) / 2;
  });
  expect(Math.abs(off)).toBeLessThan(3);
});

test("phone: the small cover stays small while the song goes on behind it", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "on a PC the cover stays");
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.6);
  await page.mouse.move(195, 600);
  await page.mouse.wheel(0, 700); // the sung line is above the screen now
  const cover = page.getByRole("img", { name: /^Cover of/ });
  await expect.poll(async () => Math.round((await cover.boundingBox())!.width)).toBe(48);
  const widest = await cover.evaluate(async (image) => {
    let width = 0;
    const end = performance.now() + 2_500; // some lines
    while (performance.now() < end) {
      await new Promise(requestAnimationFrame);
      width = Math.max(width, image.getBoundingClientRect().width);
    }
    return width;
  });
  expect(widest).toBeLessThan(48.5);
});

test("who scrolls ahead isn't pulled back, and the page goes on with the song once it gets there", async ({ page }) => {
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.6);
  await page.evaluate(() => (document.querySelector("audio")!.playbackRate = 0.5)); // time to scroll
  await page.mouse.move(195, 500);
  await page.mouse.wheel(0, 250);
  const back = page.getByRole("button", { name: "Back to line" });
  await expect(back).toBeVisible();
  const ahead = await page.evaluate(() => window.scrollY);
  await expect(back).toHaveCount(0, { timeout: 12_000 }); // nobody pressed it
  expect(await page.evaluate(() => window.scrollY)).toBeGreaterThanOrEqual(ahead - 35); // the line before loses its translation above it
  await expect.poll(() => page.evaluate(() => window.scrollY)).toBeGreaterThan(ahead + 20);
});

test("phone: Back leads to the library, and the title is there once", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "phone", "PCs have the sidebar");
  await page.evaluate(() => window.scrollTo(0, 500));
  await page.getByRole("link", { name: "Back to the library" }).click();
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeVisible();
});


test("PC: the song and its player stay beside the lyrics, also in a low window", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name !== "desktop", "phones have bars at the top and bottom");
  for (const [width, height] of [[1440, 900], [1024, 640]]) {
    await page.setViewportSize({ width, height });
    await page.evaluate(() => window.scrollTo(0, 400));
    await page.waitForTimeout(600);
    const player = page.getByRole("region", { name: "Player" });
    await expect(page.getByRole("img", { name: /^Cover of/ })).toBeInViewport({ ratio: 1 });
    await expect(player).toBeInViewport({ ratio: 1 });
    const [left, right] = [(await player.boundingBox())!, (await page.getByRole("list", { name: "Lyrics" }).boundingBox())!];
    expect(left.x + left.width).toBeLessThan(right.x);
  }
});
test("with reduced motion, the page doesn't stay 8 px too low", async ({ page }, testInfo) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.reload();
  await expect(page.getByRole("list", { name: "Lyrics" })).toBeVisible();
  const top = () => page.locator("article").evaluate((article) => article.getBoundingClientRect().top);
  await expect.poll(top).toBeCloseTo(testInfo.project.name === "phone" ? 0 : 32, 0); // a phone's bar reaches the edge
});

test("lines are on one row on a PC; on a phone a long one takes two, in the same size", async ({ page }, testInfo) => {
  const rows = () => page.getByRole("list", { name: "Lyrics" }).getByRole("listitem").evaluateAll((all) => all.map((line) => {
    // how many rows of its own size the text is high
    const rowsOf = (element: HTMLElement) => {
      const range = document.createRange();
      range.selectNodeContents(element);
      return Math.round(range.getBoundingClientRect().height / parseFloat(getComputedStyle(element).fontSize) / 1.3);
    };
    const words = line.querySelector<HTMLElement>("[data-words]")!;
    return { rows: rowsOf(words), size: parseFloat(getComputedStyle(words).fontSize) };
  }));
  await page.evaluate(() => document.fonts.ready);
  await page.waitForTimeout(500); // the sizes glide
  const all = await rows();
  expect(Math.max(...all.map((line) => line.rows))).toBeLessThanOrEqual(testInfo.project.name === "phone" ? 2 : 1);
  expect(Math.min(...all.map((line) => line.size))).toBeGreaterThanOrEqual(20);
  if (testInfo.project.name === "phone") expect(new Set(all.map((line) => line.size)).size).toBe(1);
});

test("the active line rests in the middle, from the first to the last, until the learner scrolls", async ({ page }) => {
  const offMiddle = () => page.evaluate(() => {
    const line = document.querySelector('li[aria-current="true"]')?.getBoundingClientRect();
    if (!line) return 999;
    const bars = [...document.querySelectorAll("[data-covers]")]
      .filter((bar) => bar.getClientRects().length && getComputedStyle(bar).position !== "relative")
      .map((bar) => ({ edge: bar.getAttribute("data-covers"), rect: bar.getBoundingClientRect() }));
    const top = Math.max(0, ...bars.filter(({ edge }) => edge === "top").map(({ rect }) => rect.bottom));
    const bottom = Math.min(window.innerHeight, ...bars.filter(({ edge }) => edge === "bottom").map(({ rect }) => rect.top));
    return Math.abs(line.top + line.height / 2 - (top + bottom) / 2);
  });
  // stops on a line, so the check doesn't race the song
  const stopAt = (index: number) => page.evaluate((i) => {
    const audio = document.querySelector("audio")!;
    audio.pause();
    audio.currentTime = i * 0.5 + 0.1;
  }, index);
  await page.getByRole("button", { name: "Play", exact: true }).click();
  await expect.poll(() => audioTime(page), { timeout: 10_000 }).toBeGreaterThan(0.05);
  const lines = page.getByRole("list", { name: "Lyrics" }).getByRole("listitem");
  for (const index of [0, 5, 11]) {
    await stopAt(index);
    await expect(lines.nth(index)).toHaveAttribute("aria-current", "true");
    await expect.poll(offMiddle).toBeLessThan(3);
  }
  await page.evaluate(() => {
    window.dispatchEvent(new WheelEvent("wheel", { deltaY: -400 }));
    window.scrollTo(0, 30);
  });
  await stopAt(3);
  await page.waitForTimeout(700);
  expect(Math.abs((await page.evaluate(() => window.scrollY)) - 30)).toBeLessThanOrEqual(2);
});
