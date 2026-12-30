/*
 * Small values a guest's browser remembers. Storage can be blocked, full or edited by hand;
 * none of that may break the song page, so reading falls back to null and writing is best effort.
 */

export function readStored(key: string): unknown {
  try {
    return JSON.parse(localStorage.getItem(key) ?? "null");
  } catch {
    return null;
  }
}

export function removeStored(key: string): void {
  try {
    localStorage.removeItem(key);
  } catch {
    // blocked storage has nothing to remove
  }
}

export function writeStored(key: string, value: unknown): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // remembered only until the page closes, then
  }
}
