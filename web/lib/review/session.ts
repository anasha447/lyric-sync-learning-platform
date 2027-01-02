/** One round of an exercise: words leave it when they are answered, and a hard one comes once more at the end. */
export type Session<T extends { id: string }> = {
  queue: { card: T; again: boolean }[];
  index: number;
  /** The first answer to each word, in order: true is "Easy". */
  answers: { id: string; known: boolean }[];
};

export const startSession = <T extends { id: string }>(cards: readonly T[]): Session<T> => ({
  queue: cards.map((card) => ({ card, again: false })),
  index: 0,
  answers: [],
});

/** Without the words that were just taken out. They are back in their place when that is undone. */
export function without<T extends { id: string }>({ queue, index, answers }: Session<T>, gone: readonly string[]): Session<T> {
  const left = queue.filter(({ card }) => !gone.includes(card.id));
  const before = queue.slice(0, index).filter(({ card }) => !gone.includes(card.id)).length;
  return { queue: left, index: Math.min(before, Math.max(0, left.length - 1)), answers: answers.filter(({ id }) => !gone.includes(id)) };
}

/** @param repeat whether a hard word comes once more */
export function answer<T extends { id: string }>({ queue, index, answers }: Session<T>, id: string, known: boolean, repeat: boolean): Session<T> {
  const at = queue.findIndex(({ card }) => card.id === id);
  if (at < 0) return { queue, index, answers };
  const { card, again } = queue[at];
  const left = queue.toSpliced(at, 1);
  if (!known && !again && repeat) left.push({ card, again: true });
  return {
    queue: left,
    // what was skipped before the last word comes next
    index: index < left.length && !(left[index].again && left.some((item, i) => i < index && !item.again)) ? index : 0,
    answers: again ? answers : [...answers, { id, known }],
  };
}

export const moved = <T extends { id: string }>(session: Session<T>, step: 1 | -1): Session<T> => ({
  ...session,
  index: Math.min(Math.max(session.index + step, 0), Math.max(0, session.queue.length - 1)),
});

/** "3 of 7". A word that comes again isn't counted again. */
export function placeIn<T extends { id: string }>({ queue, index, answers }: Session<T>): { place: number; total: number; again: boolean } {
  const total = answers.length + queue.filter(({ again }) => !again).length;
  const again = queue[index]?.again ?? false;
  return { place: again ? total : Math.min(answers.length + index + 1, total), total, again };
}
