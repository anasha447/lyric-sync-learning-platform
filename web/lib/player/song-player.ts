import { nextSpeed, type Speed } from "./controls";
import { lastLineStarted, lineProgress, type TimedLine } from "./lines";

export type SongPlayerState = {
  playing: boolean;
  /** The audio can't load, or stopped loading halfway. */
  failed: boolean;
  /** The line being sung; -1 before the first line and in gaps. */
  activeLine: number;
  /** The last line that started, kept through gaps; -1 before the first. */
  lastLine: number;
  /** The line that is looped, if any. */
  loopLine: number | null;
  speed: Speed;
  /** In seconds. */
  duration: number;
};

/** Called for every moment of the song: the time in seconds, and how far through the line we are (0 to 1). */
type TickListener = (seconds: number, progress: number) => void;

// just before the end, so a replayed line stays the current one
const STOP_BEFORE_END_MS = 20;

/**
 * The one place that touches the <audio> element: playing, seeking, speed, looping and replaying
 * a line, and which line is being sung. It knows nothing about React; use-song-player.ts connects it.
 *
 * `subscribe` tells about a new state, such as the next line. `onTick` tells about every moment, up
 * to 60 times a second, for what is drawn without React.
 */
export class SongPlayer {
  private audio: HTMLAudioElement | null = null;
  private frame = 0;
  /** Where a replayed line ends, while one plays. */
  private stopAtMs: number | null = null;
  /** The learner pressed Play and didn't pause since; an error doesn't change that. */
  private wanted = false;
  private state: SongPlayerState;
  private readonly subscribers = new Set<() => void>();
  private readonly tickListeners = new Set<TickListener>();

  constructor(
    private readonly lines: readonly TimedLine[],
    /** Until the file tells its real length. */
    fallbackDurationMs: number,
  ) {
    this.state = {
      playing: false, failed: false, activeLine: -1, lastLine: -1, loopLine: null, speed: 1, duration: fallbackDurationMs / 1000,
    };
  }

  /** Connects the <audio> element; returns what to do when it goes away. */
  readonly attach = (audio: HTMLAudioElement | null) => {
    if (!audio) return;
    this.audio = audio;
    const events: Record<string, () => void> = {
      play: this.onPlayingChanged,
      pause: this.onPlayingChanged,
      ended: this.onPlayingChanged,
      error: this.onPlayingChanged,
      durationchange: this.readDuration,
      loadedmetadata: this.update,
      seeked: this.update,
      // Animation frames stop in background tabs, but the audio plays on. This event (about 4 times
      // a second) keeps the line and the loop correct even then.
      timeupdate: this.update,
    };
    for (const [name, listener] of Object.entries(events)) audio.addEventListener(name, listener);
    this.readDuration();
    this.onPlayingChanged();
    return () => {
      cancelAnimationFrame(this.frame);
      for (const [name, listener] of Object.entries(events)) audio.removeEventListener(name, listener);
      this.audio = null;
    };
  };

  readonly getState = () => this.state;

  readonly subscribe = (listener: () => void) => {
    this.subscribers.add(listener);
    return () => void this.subscribers.delete(listener);
  };

  readonly onTick = (listener: TickListener) => {
    this.tickListeners.add(listener);
    return () => void this.tickListeners.delete(listener);
  };

  /** Now, in seconds. */
  get time(): number {
    return this.audio?.currentTime ?? 0;
  }

  readonly toggle = () => {
    this.stopAtMs = null;
    if (this.state.playing) this.pause();
    else this.play();
  };

  readonly pause = () => {
    this.wanted = false;
    this.audio?.pause();
  };

  readonly seekTo = (seconds: number) => {
    this.stopAtMs = null;
    // seeking away from the looped line ends the loop
    const looped = this.loopedLine();
    if (looped && (seconds * 1000 < looped.startMs || seconds * 1000 >= looped.endMs)) this.set({ loopLine: null });
    this.jump(seconds * 1000);
    this.update();
  };

  /** Plays from a line's exact start. With Loop on, the loop moves to that line (DESIGN.md → Song page). */
  readonly playFromLine = (index: number) => {
    const line = this.lines[index];
    if (!line) return;
    this.stopAtMs = null;
    if (this.state.loopLine !== null) this.set({ loopLine: index });
    this.playFrom(line);
  };

  /** Plays a line once, then pauses (DESIGN.md → Word card). Replaying another line ends the loop. */
  readonly replayLine = (index: number) => {
    const line = this.lines[index];
    if (!line) return;
    if (this.state.loopLine !== index) this.set({ loopLine: null });
    this.stopAtMs = line.endMs;
    this.playFrom(line);
  };

  /** Loops the line being sung, the last one sung, or before the song the first one; or stops looping. */
  readonly toggleLoop = () => {
    const { loopLine, lastLine } = this.state;
    this.set({ loopLine: loopLine === null && this.lines.length > 0 ? Math.max(0, lastLine) : null });
  };

  readonly cycleSpeed = () => {
    this.set({ speed: nextSpeed(this.state.speed) });
    this.applySpeed();
  };

  /** Loads the audio again, and plays on if the learner wanted to hear it. */
  readonly retry = () => {
    const audio = this.audio;
    if (!audio) return;
    const seconds = audio.currentTime;
    this.set({ failed: false });
    // load() starts at the beginning and at normal speed
    audio.load();
    audio.currentTime = seconds;
    this.applySpeed();
    if (this.wanted) this.play();
  };

  private play() {
    if (!this.audio) return;
    this.wanted = true;
    if (this.state.failed) {
      this.retry();
      return;
    }
    // refused when the audio can't load, which its error event reports, or when a pause came first
    this.audio.play().catch(() => {});
  }

  private playFrom(line: TimedLine) {
    this.jump(line.startMs);
    this.update();
    if (!this.state.playing) this.play();
  }

  private jump(ms: number) {
    if (this.audio) this.audio.currentTime = ms / 1000;
  }

  private applySpeed() {
    if (!this.audio) return;
    // slower without a deep voice
    this.audio.preservesPitch = true;
    this.audio.playbackRate = this.state.speed;
  }

  private loopedLine(): TimedLine | null {
    return this.state.loopLine === null ? null : this.lines[this.state.loopLine];
  }

  private readonly readDuration = () => {
    const seconds = this.audio?.duration ?? 0;
    if (Number.isFinite(seconds) && seconds > 0) this.set({ duration: seconds });
  };

  private readonly onPlayingChanged = () => {
    const audio = this.audio;
    if (!audio) return;
    const failed = audio.error !== null;
    this.set({ failed, playing: !audio.paused && !failed });
    this.update();
    cancelAnimationFrame(this.frame);
    if (this.state.playing) this.frame = requestAnimationFrame(this.everyFrame);
  };

  private readonly everyFrame = () => {
    this.update();
    this.frame = requestAnimationFrame(this.everyFrame);
  };

  /** Stops a replayed line, restarts a looped one, and finds the line being sung. */
  private readonly update = () => {
    const audio = this.audio;
    if (!audio) return;
    const ms = () => audio.currentTime * 1000;
    if (this.stopAtMs !== null && (ms() >= this.stopAtMs || audio.ended)) {
      const end = this.stopAtMs;
      this.stopAtMs = null;
      this.pause();
      this.jump(end - STOP_BEFORE_END_MS);
    }
    const looped = this.loopedLine();
    if (looped && (ms() >= looped.endMs || audio.ended)) {
      const { ended } = audio;
      this.jump(looped.startMs);
      if (ended) this.play();
    }
    const lastLine = lastLineStarted(this.lines, ms());
    const line = this.lines[lastLine];
    const sung = line !== undefined && ms() < line.endMs;
    this.set({ lastLine, activeLine: sung ? lastLine : -1 });
    const progress = sung ? lineProgress(line, ms()) : 0;
    for (const listener of this.tickListeners) listener(audio.currentTime, progress);
  };

  private set(change: Partial<SongPlayerState>) {
    const keys = Object.keys(change) as (keyof SongPlayerState)[];
    if (keys.every((key) => this.state[key] === change[key])) return;
    this.state = { ...this.state, ...change };
    for (const listener of this.subscribers) listener();
  }
}
