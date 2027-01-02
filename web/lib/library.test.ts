import { describe, expect, it } from "vitest";
import { choiceIn, libraryAddress, offered } from "./library";

const read = (address: string) => choiceIn(new URLSearchParams(address.split("?")[1]));

describe("the library's address", () => {
  it("says nothing while nothing is chosen, so everybody shares one cached list", () => {
    expect(libraryAddress({ level: undefined, sort: "latest", notCompleted: false })).toBe("/library");
  });

  it("keeps every choice", () => {
    const choice = { level: "A2", sort: "most-listened", notCompleted: true } as const;
    expect(read(libraryAddress(choice))).toEqual(choice);
  });

  it("ignores what doesn't exist", () => {
    expect(read("/library?level=C9&sort=a-z&show=everything")).toEqual({ level: undefined, sort: "latest", notCompleted: false });
  });
});

describe("the orders on offer", () => {
  it("are those the backend names, and only the ones we have words for", () => {
    expect(offered(["latest", "shortest", "by-magic"]).map(({ label }) => label)).toEqual(["Latest", "Shortest first"]);
  });

  it("are none before the songs are there", () => {
    expect(offered(undefined)).toEqual([]);
  });
});
