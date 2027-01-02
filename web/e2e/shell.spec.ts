import { expect, test, type Page } from "@playwright/test";
import { goTo, mockApi, openMenu } from "./fixtures";

const isPhone = (name: string) => name === "phone";
const sidebarOf = (page: Page) => page.getByRole("complementary");
const widthOf = async (page: Page) => (await sidebarOf(page).boundingBox())!.width;
/** The sidebar listens once the account is known. */
const ready = (page: Page) => expect(sidebarOf(page).getByRole("button", { name: /Guest/ })).toBeVisible();
const away = (page: Page) => page.mouse.move(900, 500);

test("navigates between sections and marks the current one", async ({ page }, testInfo) => {
  await page.goto("/home");
  await expect(page.getByRole("heading", { level: 1, name: "Learn German with songs." })).toBeVisible();
  await goTo(page, "Saved words");
  await expect(page).toHaveURL(/\/vocabulary$/);
  await expect(page.getByRole("heading", { level: 1, name: "Saved words" })).toBeAttached();

  if (isPhone(testInfo.project.name)) await openMenu(page);
  const nav = page.getByRole("navigation", { name: "Main" }).filter({ visible: true });
  await expect(nav.getByRole("link", { name: "Saved words" })).toHaveAttribute("aria-current", "page");
});

test("nothing scrolls sideways", async ({ page }) => {
  for (const path of ["/", "/home", "/library", "/favourites", "/review/cards", "/review/gaps", "/vocabulary", "/profile"]) {
    await page.goto(path);
    await expect(page.getByRole("heading", { level: 1 })).toBeAttached();
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth - window.innerWidth);
    expect(overflow, `horizontal overflow on ${path}`).toBeLessThanOrEqual(0);
  }
});

test("keyboard: skip link first, then every nav item is reachable", async ({ page }, testInfo) => {
  await page.goto("/home");
  await page.keyboard.press("Tab");
  await expect(page.getByRole("link", { name: "Skip to content" })).toBeFocused();
  const phone = isPhone(testInfo.project.name);
  if (phone) {
    await page.keyboard.press("Tab"); // the skip link lies over the button while it has the focus
    await expect(page.getByRole("button", { name: "Menu", exact: true })).toBeFocused();
    await expect(async () => {
      await page.keyboard.press("Enter");
      await expect(page.getByRole("dialog", { name: "Menu" })).toBeVisible({ timeout: 1_000 });
    }).toPass({ timeout: 15_000 });
  }
  const nav = page.getByRole("navigation", { name: "Main" }).filter({ visible: true });
  for (const label of ["Home", "Library", "Favourites", "Review", "Saved words"]) {
    const link = nav.getByRole(label === "Review" ? "button" : "link", { name: label });
    await link.focus();
    await expect(link).toBeFocused();
    const box = await link.boundingBox();
    expect(box!.height, `${label} tap target`).toBeGreaterThanOrEqual(phone ? 44 : 40);
  }
});

test.describe("the sidebar", () => {
  test.beforeEach(async ({ page }, testInfo) => {
    test.skip(isPhone(testInfo.project.name), "phones have a menu");
    await away(page);
    await page.goto("/library");
    await ready(page);
  });

  test("opens when the mouse rests on it, and moves the page aside", async ({ page }) => {
    const heading = page.getByRole("heading", { level: 1 });
    expect(await widthOf(page)).toBe(64);
    const x = (await heading.boundingBox())!.x;

    await page.mouse.move(36, 400);
    await expect.poll(() => widthOf(page)).toBe(240);
    await expect.poll(async () => (await heading.boundingBox())!.x).toBeGreaterThan(Math.max(x, 240));

    // it stays, also without the mouse and after a reload
    await away(page);
    await page.waitForTimeout(500);
    expect(await widthOf(page)).toBe(240);
    await page.reload();
    await expect.poll(() => widthOf(page)).toBe(240);
  });

  test("stays closed when the mouse only passes over it", async ({ page }) => {
    await page.mouse.move(36, 400);
    await away(page);
    await page.waitForTimeout(500);
    expect(await widthOf(page)).toBe(64);
  });

  test("once closed, waits until the mouse has left", async ({ page }) => {
    await page.mouse.move(36, 400);
    await expect.poll(() => widthOf(page)).toBe(240);
    await sidebarOf(page).getByRole("button", { name: "Close the sidebar" }).click();
    await page.mouse.move(30, 300);
    await expect.poll(() => widthOf(page)).toBe(64);
    await page.mouse.move(34, 340);
    await page.waitForTimeout(500);
    expect(await widthOf(page)).toBe(64);

    await away(page);
    await page.mouse.move(36, 400);
    await expect.poll(() => widthOf(page)).toBe(240);
  });

  test("opens and closes with the keyboard, and a guest signs up from it", async ({ page }) => {
    await page.keyboard.press("Control+b");
    await expect.poll(() => widthOf(page)).toBe(240);
    await page.keyboard.press("Control+b");
    await expect.poll(() => widthOf(page)).toBe(64);
    await sidebarOf(page).getByRole("button", { name: "Open the sidebar" }).press("Enter");
    await expect.poll(() => widthOf(page)).toBe(240);
    await sidebarOf(page).getByRole("button", { name: /Guest/ }).click();
    await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
  });
});

test.describe("the phone's menu", () => {
  test.beforeEach(async ({ page }, testInfo) => {
    test.skip(!isPhone(testInfo.project.name), "PCs have the sidebar");
    await page.goto("/library");
    await openMenu(page);
  });

  test("closes with the button, with Escape and beside it, and the focus goes back", async ({ page }) => {
    const button = page.getByRole("button", { name: "Menu", exact: true });
    const menu = page.getByRole("dialog", { name: "Menu" });
    for (const close of [
      () => menu.getByRole("button", { name: "Close the menu" }).click(),
      () => page.keyboard.press("Escape"),
      () => page.touchscreen.tap(370, 600),
    ]) {
      if (!(await menu.isVisible())) await button.click();
      await expect(menu).toBeVisible();
      await close();
      await expect(menu).toHaveCount(0);
      await expect(button).toBeFocused();
    }
  });

  test("is as high as the screen, keeps the focus inside and leads to the sign-up", async ({ page }) => {
    const menu = page.getByRole("dialog", { name: "Menu" });
    await expect.poll(async () => (await menu.boundingBox())!.x).toBe(0);
    const box = (await menu.boundingBox())!;
    expect([box.y, box.width, box.height]).toEqual([0, 280, 844]);
    for (let i = 0; i < 12; i++) await page.keyboard.press("Tab");
    expect(await menu.evaluate((el) => el.contains(document.activeElement))).toBe(true);

    await menu.getByRole("button", { name: /Guest/ }).click();
    await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
    await expect(menu).toHaveCount(0);
    await expect(page.getByRole("dialog", { name: "Sign up" })).toBeVisible();
  });
});

test("the song page has Back in place of the phone's menu", async ({ page }, testInfo) => {
  test.skip(!isPhone(testInfo.project.name), "PCs have the sidebar");
  await mockApi(page);
  await page.goto("/songs/test-song");
  await expect(page.getByRole("link", { name: "Back to the library" })).toBeVisible();
  await expect(page.getByRole("button", { name: "Menu", exact: true })).toHaveCount(0);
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
