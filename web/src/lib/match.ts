/* Text comparison for exercises. Pure functions, no browser APIs, so both the
 * microphone practice and the written drills can use them. */

export type WordMatch = { word: string; ok: boolean };

/** Accent- and punctuation-insensitive word list, used only for comparison. */
export function tokens(text: string): string[] {
  return text
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, " ")
    .trim()
    .split(/\s+/)
    .filter(Boolean);
}

/** The words as written, without surrounding punctuation. */
function displayWords(text: string): string[] {
  return text
    .split(/\s+/)
    .map((word) => word.replace(/^[^\p{L}\p{N}]+|[^\p{L}\p{N}]+$/gu, ""))
    .filter(Boolean);
}

/**
 * Pairs each word of the target with whether the other text contained it.
 * A word counts once, so a repetition cannot cover for a missing one.
 */
export function compareWords(target: string, other: string): WordMatch[] {
  const remaining = new Map<string, number>();
  for (const token of tokens(other)) {
    remaining.set(token, (remaining.get(token) ?? 0) + 1);
  }

  const words = displayWords(target);
  const keys = tokens(target);

  return words.map((word, index) => {
    const key = keys[index] ?? "";
    const left = remaining.get(key) ?? 0;
    if (left > 0) remaining.set(key, left - 1);
    return { word, ok: left > 0 };
  });
}

export function scoreOf(matches: WordMatch[]): { matched: number; total: number } {
  return { matched: matches.filter((match) => match.ok).length, total: matches.length };
}

/** Whole-text equality that ignores case, accents, punctuation and spacing. */
export function sameText(a: string, b: string): boolean {
  const left = tokens(a).join(" ");
  const right = tokens(b).join(" ");
  return left.length > 0 && left === right;
}
