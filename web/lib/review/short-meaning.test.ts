import { expect, it } from "vitest";
import { shortMeaning } from "./short-meaning";

it.each([
  [["city", "town"], "city, town"],
  [["to understand", "to consider", "to take", "to hear and interpret (speech)"], "to understand, to consider"],
  [["to be able (to do or be something)", "to have the possibility of", "can."], "to be able"],
  [["rain; rain", "shower"], "rain, shower"],
  [["a very long explanation that stands alone in the dictionary"], "a very long explanation that stands alone in the dictionary"],
  [["to say, to tell (something (to someone) verbally)"], "to say, to tell"],
  [["to tell (to inform; to report)", "to say"], "to tell, to say"],
  [["(only explained)"], "(only explained)"],
  [[], ""],
])("%j becomes %s", (meanings, short) => expect(shortMeaning(meanings)).toBe(short));
