import type { Line } from "@/lib/songs";
import { GENDERS, wordGroups } from "@/lib/words/words";

/** A line to look at: its nouns have their colours, but the words can't be pressed. */
export function ColouredLine({ line }: { line: Line }) {
  return wordGroups(line.text, line.tokens).map((group, i) => (
    <span key={i}>
      {i > 0 && " "}
      {group.map(({ text, word }, j) => (
        <span key={j} className={word?.gender ? GENDERS[word.gender].color : undefined}>
          {text}
        </span>
      ))}
    </span>
  ));
}
