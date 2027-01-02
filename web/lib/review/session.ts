/** GLOSSARY: Review. HELPED is a gap that was solved after a hint. */
export type Recall = "KNOWN" | "HELPED" | "MISSED";
export type Answer = { id: string; recall: Recall };

/** One round of an exercise: words leave it when they are answered. A hard one comes back on another day. */
export type Session<T extends { id: string }> = {
  queue: T[];
  index: number;
  answers: Answer[];
};

export const startSession = <T extends { id: string }>(cards: readonly T[]): Session<T> => ({ queue: [...cards], index: 0, answers: [] });

/** Without the words that were just taken out. They are back in their place when that is undone. */
export function without<T extends { id: string }>({ queue, index, answers }: Session<T>, gone: readonly string[]): Session<T> {
  const left = queue.filter(({ id }) => !gone.includes(id));
  const before = queue.slice(0, index).filter(({ id }) => !gone.includes(id)).length;
  return { queue: left, index: Math.min(before, Math.max(0, left.length - 1)), answers: answers.filter(({ id }) => !gone.includes(id)) };
}

export function answer<T extends { id: string }>(session: Session<T>, id: string, recall: Recall): Session<T> {
  const at = session.queue.findIndex((card) => card.id === id);
  if (at < 0) return session;
  const queue = session.queue.toSpliced(at, 1);
  // what was skipped before the last word comes next
  return { queue, index: session.index < queue.length ? session.index : 0, answers: [...session.answers, { id, recall }] };
}

export const moved = <T extends { id: string }>(session: Session<T>, step: 1 | -1): Session<T> => ({
  ...session,
  index: Math.min(Math.max(session.index + step, 0), Math.max(0, session.queue.length - 1)),
});

/** "3 of 7" */
export const placeIn = <T extends { id: string }>({ queue, index, answers }: Session<T>): { place: number; total: number } => ({
  place: Math.min(answers.length + index + 1, answers.length + queue.length),
  total: answers.length + queue.length,
});
