import { expect, test } from "@playwright/test";

test("navigates between sections and marks the current one", async ({ page }, testInfo) => {
  await page.goto("/home");
  await expect(page.getByRole("heading", { level: 1, name: "Learn German with songs." })).toBeVisible();

  const nav = page.getByRole("navigation", { name: "Main" }).filter({ visible: true });
  await nav.getByRole("link", { name: "Library" }).click();

  await expect(page).toHaveURL(/\/library$/);
  await expect(page.getByRole("heading", { level: 1, name: "Library" })).toBeVisible();
  await expect(nav.getByRole("link", { name: "Library" })).toHaveAttribute("aria-current", "page");

  if (testInfo.project.name === "phone") {
    await expect(nav.getByRole("link", { name: "Profile" })).toBeVisible();
  } else {
    await expect(nav.getByRole("link", { name: "Vocabulary" })).toBeVisible();
  }
});

test("nothing scrolls sideways", async ({ page }) => {
  for (const path of ["/", "/home", "/library", "/favourites", "/review", "/vocabulary", "/profile"]) {
    await page.goto(path);
    await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    expect(overflow, `horizontal overflow on ${path}`).toBeLessThanOrEqual(0);
  }
});

test("keyboard: skip link first, then every nav item is reachable", async ({ page }, testInfo) => {
  await page.goto("/home");
  await page.keyboard.press("Tab");
  await expect(page.getByRole("link", { name: "Skip to content" })).toBeFocused();
  const nav = page.getByRole("navigation", { name: "Main" }).filter({ visible: true });
  const labels = testInfo.project.name === "phone" ? ["Home", "Library", "Review", "Profile"] : ["Home", "Library", "Favourites", "Review", "Vocabulary"];
  for (const label of labels) {
    const link = nav.getByRole("link", { name: label });
    await link.focus();
    await expect(link).toBeFocused();
    const box = await link.boundingBox();
    expect(box!.height, `${label} tap target`).toBeGreaterThanOrEqual(testInfo.project.name === "phone" ? 44 : 40);
  }
});

test("the sidebar opens under the mouse, over the page, and can stay open", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name === "phone", "phones have the tab bar");
  await page.goto("/library");
  const sidebar = page.getByRole("complementary");
  const heading = page.getByRole("heading", { level: 1 });
  const width = async () => (await sidebar.boundingBox())!.width;
  await expect(sidebar.getByRole("button", { name: /Guest/ })).toBeVisible();
  expect(await width()).toBe(64);
  const x = (await heading.boundingBox())!.x;

  await sidebar.getByRole("link", { name: "Review" }).hover();
  await expect.poll(width).toBe(240);
  expect((await heading.boundingBox())!.x).toBe(x);
  await page.mouse.move(900, 500);
  await expect.poll(width).toBe(64);

  await sidebar.getByRole("link", { name: "Library" }).hover();
  await sidebar.getByRole("button", { name: "Keep the sidebar open" }).click();
  await page.mouse.move(900, 500);
  await page.reload();
  await expect.poll(width).toBe(240);
  expect((await heading.boundingBox())!.x).toBeGreaterThan(264);
});

test("the sidebar opens when the mouse was already on it while the page loaded", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name === "phone", "phones have the tab bar");
  await page.mouse.move(36, 500);
  await page.goto("/library");
  const sidebar = page.getByRole("complementary");
  await expect(sidebar.getByRole("button", { name: /Guest/ })).toBeVisible();
  await page.mouse.move(36, 250);
  await expect.poll(async () => (await sidebar.boundingBox())!.width).toBe(240);
});

test("the sidebar opens for the keyboard, and a guest signs up from it", async ({ page }, testInfo) => {
  test.skip(testInfo.project.name === "phone", "phones have the tab bar");
  await page.goto("/library");
  const sidebar = page.getByRole("complementary");
  await expect(sidebar.getByRole("button", { name: /Guest/ })).toBeVisible();
  await page.keyboard.press("Tab");
  await page.keyboard.press("Tab");
  await expect.poll(async () => (await sidebar.boundingBox())!.width).toBe(240);
  await sidebar.getByRole("button", { name: /Guest/ }).click();
  await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
});

test("the page background is page from the first paint", async ({ page }) => {
  await page.goto("/home");
  const bg = await page.evaluate(() => getComputedStyle(document.body).backgroundColor);
  expect(bg).toBe("rgb(18, 8, 31)");
});

test("unknown pages show the 404 with a way home", async ({ page }) => {
  const response = await page.goto("/does-not-exist");
  expect(response?.status()).toBe(404);
  await expect(page.getByRole("heading", { name: "This page isn't playing." })).toBeVisible();
  await page.getByRole("link", { name: "Go home" }).click();
  await expect(page).toHaveURL(/\/home$/);
});
