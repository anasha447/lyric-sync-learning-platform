import { beforeEach, describe, expect, it } from "vitest";
import { guestLookUp } from "@/lib/words/lookup-limit";
import { markHintSeen } from "@/lib/words/hints";
import { guestAnswers, mayBeSignedIn, rememberSignIn, forgetSignIn } from "./guest";

beforeEach(() => localStorage.clear());

describe("what the browser knows about the login", () => {
  it("doesn't ask the server for guests", () => {
    expect(mayBeSignedIn()).toBe(false);
    rememberSignIn();
    expect(mayBeSignedIn()).toBe(true);
    forgetSignIn();
    expect(mayBeSignedIn()).toBe(false);
  });

  it("sends the guest's answers once", () => {
    markHintSeen("press-and-hold");
    guestLookUp("Herz");
    rememberSignIn({ displayName: " Anas " });
    const answers = guestAnswers.waiting();
    expect(answers).toMatchObject({ displayName: "Anas", hintsSeen: ["press-and-hold"] });
    expect(answers?.timezone).toBeTruthy();
    guestAnswers.sent();
    expect(guestAnswers.waiting()).toBeNull();
    expect(localStorage.getItem("lyricsync.lookups")).toBeNull();
  });

  it("leaves out a name that wasn't given", () => {
    rememberSignIn({ displayName: "  " });
    expect(guestAnswers.waiting()).not.toHaveProperty("displayName");
  });

  it("doesn't send a name to the account of somebody who logs out", () => {
    rememberSignIn({ displayName: "Anas" });
    forgetSignIn();
    expect(guestAnswers.waiting()).toBeNull();
  });
});
