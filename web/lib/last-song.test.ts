import { beforeEach, describe, expect, it } from "vitest";
import { forgetSong, parseLastSong, readLastSong, rememberSong } from "./last-song";

const song = { slug: "mondlied", title: "Mondlied", level: "A2" as const };

describe("the last song", () => {
  beforeEach(() => localStorage.clear());

  it("is remembered with its place", () => {
    rememberSong(song, 42.7, 180);
    expect(readLastSong()).toEqual({ ...song, seconds: 42, duration: 180 });
  });

  it("isn't remembered from its first seconds: the learner only looked in", () => {
    rememberSong(song, 2, 180);
    expect(readLastSong()).toBeNull();
  });

  it("is forgotten once it is nearly over: there is nothing to continue", () => {
    rememberSong(song, 42, 180);
    rememberSong(song, 177, 180);
    expect(readLastSong()).toBeNull();
  });

  it("another song's end doesn't forget it", () => {
    rememberSong(song, 42, 180);
    forgetSong("sowieso");
    expect(readLastSong()?.slug).toBe("mondlied");
  });

  it.each(["", "null", "{", "[]", '{"slug":"x"}', '{"slug":"x","title":"X","level":"C1","seconds":9,"duration":20}', '{"slug":"x","title":"X","level":"A2","seconds":-1,"duration":20}'])(
    "ignores what isn't a song: %s",
    (raw) => expect(parseLastSong(raw)).toBeNull(),
  );
});
