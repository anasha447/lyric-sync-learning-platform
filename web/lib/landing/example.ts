/**
 * The example in the hero. We wrote these lines ourselves; they have no sound yet.
 * Before the launch a real song that we may use takes their place.
 */
export const EXAMPLE = {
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

/** Where a line can stand: 0 is the active one. The first and the last place are invisible: there lines leave and arrive. */
const PLACES = [-2, -1, 0, 1, 2, 3] as const;
export type Place = (typeof PLACES)[number];

/**
 * Who stands where after `rounds` rounds (2.5: in the middle of the third). The active line keeps its
 * place; the lines move through it, for ever. `key` counts on, so each line can glide to its next place.
 */
export function exampleLines(rounds: number) {
  const now = Math.floor(rounds * COUNT);
  return PLACES.map((place) => ({ key: now + place, place, line: EXAMPLE.lines[(now + place + COUNT) % COUNT] }));
}
