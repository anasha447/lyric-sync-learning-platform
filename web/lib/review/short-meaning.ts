const MOST = 3;
const LONGEST = 32;

/**
 * The dictionary lists everything a word can mean, and explains it. To remember a word, the first ones
 * are enough: "to understand, to consider". The song's word card has them all.
 */
export function shortMeaning(meanings: readonly string[]): string {
  const all = meanings.flatMap((meaning) => meaning.split(";")).map((meaning) => meaning.replace(/\s*\([^)]*\)/g, "").replace(/^[\s,]+|[\s.,]+$/g, ""));
  const [first, ...others] = new Set(all.filter(Boolean));
  if (!first) return meanings[0] ?? "";
  let short = first;
  for (const other of others.slice(0, MOST - 1)) {
    if (`${short}, ${other}`.length > LONGEST) break;
    short += `, ${other}`;
  }
  return short;
}
