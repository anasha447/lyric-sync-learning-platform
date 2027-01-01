import { describe, expect, it } from "vitest";
import { returnPath } from "./return-path";

describe("returnPath", () => {
  it("keeps pages of our site", () => {
    expect(returnPath("/songs/sowieso")).toBe("/songs/sowieso");
    expect(returnPath("/library?level=A2")).toBe("/library?level=A2");
  });

  it.each([null, "", "https://evil.example", "//evil.example", "/\\evil.example", "/\t/evil.example", "songs", "/api/auth/google"])(
    "goes home instead of to %j",
    (path) => expect(returnPath(path)).toBe("/home"),
  );

  it.each(["/login", "/login?google=failed", "/signup", "/reset-password", "/verify-email"])("doesn't open the popup again for %s", (path) =>
    expect(returnPath(path)).toBe("/home"),
  );
});
