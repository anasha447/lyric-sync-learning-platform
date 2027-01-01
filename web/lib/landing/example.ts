/**
 * The example in the hero. We wrote these lines ourselves; they have no sound yet.
 * Before the launch a real song that we may use takes their place.
 */
export const EXAMPLE = {
  title: "Stille Stadt",
  lines: [
    { text: ["Der ", "Abend", " ist still"], colour: "text-gender-der", translation: "The evening is quiet" },
    { text: ["und die ", "Stadt", " wird leise"], colour: "text-gender-die", translation: "and the city grows quiet" },
    { text: ["Ich höre dein ", "Lied", ""], colour: "text-gender-das", translation: "I hear your song" },
    { text: ["auf dem ", "Weg", " nach Hause"], colour: "text-gender-der", translation: "on the way home" },
  ],
  seconds: 16,
  /** Where it waits: in the second line, so the wave shows a played part and a rest. */
  startAt: 0.42,
} as const;

/** The line at this part (0 to 1) of the example. */
export const exampleLine = (at: number) => Math.min(EXAMPLE.lines.length - 1, Math.floor(at * EXAMPLE.lines.length));
