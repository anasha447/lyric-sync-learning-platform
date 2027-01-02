/** For somebody who has done everything for today. True also on a slow day, and never about a streak (PRODUCT.md → Voice). */
const SENTENCES = [
  "Every word you know makes the next song clearer.",
  "These words will find you again in a song.",
  "You heard them, you knew them. That stays.",
  "A few words today, a whole verse soon.",
  "Now listen again. It sounds different already.",
];

/** One for the whole day, in the learner's own time. */
export const sentenceOfTheDay = (today: Date): string =>
  SENTENCES[Math.floor(Date.UTC(today.getFullYear(), today.getMonth(), today.getDate()) / 86_400_000) % SENTENCES.length];
