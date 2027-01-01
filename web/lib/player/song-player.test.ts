import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { SongPlayer } from "./song-player";

/** Behaves like an <audio> element, but its time only moves when a test says so. */
class FakeAudio extends EventTarget {
  private time = 0;
  get currentTime() {
    return this.time;
  }
  // like the real one: a jump away from the end isn't the end any more
  set currentTime(seconds: number) {
    this.time = seconds;
    this.ended = false;
  }
  duration = Number.NaN;
  playbackRate = 1;
  preservesPitch = false;
  paused = true;
  ended = false;
  error: object | null = null;
  loads = 0;

  play() {
    if (this.error) return Promise.reject(new DOMException("no source", "NotSupportedError"));
    this.paused = false;
    this.ended = false;
    this.dispatchEvent(new Event("play"));
    return Promise.resolve();
  }
  pause() {
    if (this.paused) return;
    this.paused = true;
    this.dispatchEvent(new Event("pause"));
  }
  // like the real one: the speed goes back to normal
  load() {
    this.loads++;
    this.error = null;
    this.paused = true;
    this.playbackRate = 1;
  }
  reach(seconds: number) {
    this.currentTime = seconds;
    this.dispatchEvent(new Event("timeupdate"));
  }
  finish(seconds: number) {
    this.currentTime = seconds;
    this.paused = true;
    this.ended = true;
    this.dispatchEvent(new Event("pause"));
    this.dispatchEvent(new Event("ended"));
  }
  fail() {
    this.error = { code: 2 };
    this.dispatchEvent(new Event("error"));
  }
}

// a gap from 3 s to 4 s
const lines = [
  { startMs: 1_000, endMs: 2_000 },
  { startMs: 2_000, endMs: 3_000 },
  { startMs: 4_000, endMs: 6_000 },
];

let audio: FakeAudio;
let player: SongPlayer;
let detach: () => void;

beforeEach(() => {
  audio = new FakeAudio();
  player = new SongPlayer(lines, 6_000);
  detach = player.attach(audio as unknown as HTMLAudioElement)!;
});
afterEach(() => detach());

const state = () => player.getState();

describe("repeating the song", () => {
  it("starts again at the end, only while it's on", () => {
    player.toggle();
    audio.finish(6);
    expect(state().playing).toBe(false);
    player.toggleRepeat();
    player.toggle();
    audio.finish(6);
    expect(audio.currentTime).toBe(0);
    expect(state().playing).toBe(true);
  });

  it("leaves a replayed last line alone", () => {
    player.toggleRepeat();
    player.replayLine(2);
    audio.finish(6);
    expect(state().playing).toBe(false);
    expect(audio.currentTime).toBeCloseTo(5.98);
  });
});

describe("pausing for a word", () => {
  it("plays on from the same moment, even after the line was replayed", () => {
    player.toggle();
    audio.reach(2.5);
    player.pauseForWord();
    expect(state().playing).toBe(false);
    player.replayLine(1);
    audio.reach(3);
    expect(state().playing).toBe(false);
    player.resumeAfterWord();
    expect(audio.currentTime).toBe(2.5);
    expect(state().playing).toBe(true);
  });

  it("stays paused when the song was paused before, and ends a replay", () => {
    audio.reach(1.5);
    player.pauseForWord();
    player.replayLine(2);
    player.resumeAfterWord();
    expect(audio.currentTime).toBe(1.5);
    expect(state().playing).toBe(false);
  });

  it("keeps the first moment when a second word follows", () => {
    player.toggle();
    audio.reach(1.2);
    player.pauseForWord();
    player.pauseForWord();
    player.resumeAfterWord();
    expect(state().playing).toBe(true);
    expect(audio.currentTime).toBe(1.2);
  });

  it("is over once the learner plays, pauses, seeks or chooses a line", () => {
    for (const choose of [() => player.toggle(), () => player.seekTo(5), () => player.playFromLine(2)]) {
      player.pauseForWord();
      choose();
      const { currentTime, paused } = audio;
      player.resumeAfterWord();
      expect([audio.currentTime, audio.paused]).toEqual([currentTime, paused]);
      player.pause();
    }
  });
});

describe("following the song", () => {
  it("knows the line being sung, and the last one that started", () => {
    expect(state()).toMatchObject({ activeLine: -1, lastLine: -1 });
    audio.reach(1.5);
    expect(state()).toMatchObject({ activeLine: 0, lastLine: 0 });
    audio.reach(3.5);
    expect(state()).toMatchObject({ activeLine: -1, lastLine: 1 });
  });

  it("lowers the last line when the song goes back", () => {
    audio.reach(5);
    audio.reach(0.5);
    expect(state().lastLine).toBe(-1);
  });

  it("tells subscribers about a new line, not about every moment", () => {
    const changed = vi.fn();
    player.subscribe(changed);
    audio.reach(1.2);
    audio.reach(1.4);
    audio.reach(1.6);
    expect(changed).toHaveBeenCalledTimes(1);
  });

  it("tells listeners every moment", () => {
    const tick = vi.fn();
    const stop = player.onTick(tick);
    audio.reach(1.25);
    expect(tick).toHaveBeenLastCalledWith(1.25);
    stop();
    audio.reach(1.5);
    expect(tick).toHaveBeenCalledTimes(1);
  });

  it("uses the file's real length once it is known", () => {
    expect(state().duration).toBe(6);
    audio.duration = 6.4;
    audio.dispatchEvent(new Event("durationchange"));
    expect(state().duration).toBe(6.4);
  });

  it("stops listening when the element goes away", () => {
    detach();
    audio.reach(1.5);
    expect(state().activeLine).toBe(-1);
  });
});

describe("playing", () => {
  it("plays and pauses", () => {
    player.toggle();
    expect(state().playing).toBe(true);
    player.toggle();
    expect(state().playing).toBe(false);
  });

  it("plays from a line's exact start", () => {
    player.playFromLine(2);
    expect(audio.currentTime).toBe(4);
    expect(state()).toMatchObject({ playing: true, activeLine: 2 });
  });

  it("slows down with the pitch kept", () => {
    player.cycleSpeed();
    expect(state().speed).toBe(0.85);
    expect(audio).toMatchObject({ playbackRate: 0.85, preservesPitch: true });
  });
});

describe("looping a line", () => {
  beforeEach(() => {
    player.playFromLine(0);
    player.toggleLoop();
  });

  it("starts the line again at its end", () => {
    audio.reach(2.01);
    expect(audio.currentTime).toBe(1);
    expect(state()).toMatchObject({ loopLine: 0, activeLine: 0 });
  });

  it("moves to a line the learner plays from", () => {
    player.playFromLine(2);
    audio.reach(4.5);
    expect(audio.currentTime).toBe(4.5);
    expect(state().loopLine).toBe(2);
  });

  it("ends when the learner seeks out of the line, not inside it", () => {
    player.seekTo(1.5);
    expect(state().loopLine).toBe(0);
    player.seekTo(5);
    expect(state().loopLine).toBeNull();
  });

  it("goes on after a pause", () => {
    player.toggle();
    player.toggle();
    audio.reach(2.01);
    expect(audio.currentTime).toBe(1);
  });

  it("keeps playing when the looped line ends with the file", () => {
    player.playFromLine(2);
    audio.finish(6);
    expect(audio.currentTime).toBe(4);
    expect(state().playing).toBe(true);
  });

  it("before the first line, takes the first line", () => {
    player.toggleLoop();
    player.seekTo(0);
    player.toggleLoop();
    expect(state().loopLine).toBe(0);
    audio.reach(0.5); // the intro still plays
    expect(audio.currentTime).toBe(0.5);
    audio.reach(2.01);
    expect(audio.currentTime).toBe(1);
  });
});

describe("replaying a line", () => {
  it("plays it once and stays on it", () => {
    player.replayLine(1);
    audio.reach(3.01);
    expect(state()).toMatchObject({ playing: false, activeLine: 1 });
    // playing on afterwards doesn't stop again
    player.toggle();
    audio.reach(3.5);
    expect(state().playing).toBe(true);
  });

  it("ends the loop of another line, and stops even if its own line is looped", () => {
    player.playFromLine(0);
    player.toggleLoop();
    player.replayLine(0);
    audio.reach(2.01);
    expect(state()).toMatchObject({ playing: false, loopLine: 0 });
    player.replayLine(1);
    expect(state().loopLine).toBeNull();
  });

  it("is forgotten when the learner seeks", () => {
    player.replayLine(0);
    player.seekTo(1.5);
    audio.reach(2.5);
    expect(state().playing).toBe(true);
  });
});

describe("audio that can't load", () => {
  it("says so, and isn't playing", () => {
    player.toggle();
    audio.fail();
    expect(state()).toMatchObject({ failed: true, playing: false });
  });

  it("notices an error from before it was attached", () => {
    const broken = new FakeAudio();
    broken.error = { code: 4 };
    const late = new SongPlayer(lines, 6_000);
    late.attach(broken as unknown as HTMLAudioElement);
    expect(late.getState().failed).toBe(true);
  });

  it("tries again at the same place and speed, and plays on", () => {
    player.cycleSpeed();
    player.playFromLine(1);
    audio.fail();
    player.retry();
    expect(audio).toMatchObject({ loads: 1, currentTime: 2, playbackRate: 0.85, paused: false });
    expect(state()).toMatchObject({ failed: false, playing: true });
  });

  it("only loads when nobody had pressed Play", () => {
    audio.fail();
    player.retry();
    expect(audio).toMatchObject({ loads: 1, paused: true });
  });

  it("tries again when the learner presses Play", () => {
    audio.fail();
    player.toggle();
    expect(audio).toMatchObject({ loads: 1, paused: false });
  });
});
