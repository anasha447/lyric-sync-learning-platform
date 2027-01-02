import { describe, expect, it } from "vitest";
import { isActive, navGroups, pageName } from "./nav";

describe("isActive", () => {
  it("matches a section and its sub-pages", () => {
    expect(isActive("/library", "/library")).toBe(true);
    expect(isActive("/library/a2", "/library")).toBe(true);
    expect(isActive("/library-old", "/library")).toBe(false);
  });
});

describe("navigation", () => {
  it("has the same five pages on every screen", () => {
    expect(navGroups.flatMap((group) => group.items.map((i) => i.label))).toEqual(["Home", "Library", "Favourites", "Review", "Saved words"]);
  });

  it("names the page for the phone's top bar", () => {
    expect(pageName("/vocabulary")).toBe("Saved words");
    expect(pageName("/review/gaps")).toBe("Fill the gap");
    expect(pageName("/profile")).toBe("Profile");
    expect(pageName("/does-not-exist")).toBe("Deutify");
  });
});
