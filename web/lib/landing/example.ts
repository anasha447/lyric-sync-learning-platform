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
  /** One round through the lines. Calmer on a phone, where the wave is short. */
  seconds: { wide: 16, phone: 26 },
} as const;

const COUNT = EXAMPLE.lines.length;

/**
 * What stands on the screen after `rounds` rounds (2.5: in the middle of the third): one line above
 * the active one and two below. The active line keeps its place; the lines move through it, for ever.
 * `key` counts on, so a line that comes back at the bottom isn't the one that left at the top.
 */
export function exampleLines(rounds: number) {
  const now = Math.floor(rounds * COUNT);
  return [-1, 0, 1, 2].map((place) => ({ key: now + place, active: place === 0, line: EXAMPLE.lines[(now + place + COUNT) % COUNT] }));
}
