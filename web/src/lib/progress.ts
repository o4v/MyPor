/* Local progress: completed lessons, streak, study minutes, SM-2 vocabulary. */

type Card = { key: string; interval: number; ease: number; due: number; reps: number };

/** One answer, kept per lesson block and item for weakness tracking. */
type ItemResult = { ok: boolean; at: number };

type State = {
  done: string[];
  results: Record<string, ItemResult>;
  assignments: string[];
  streak: number;
  lastDay: string;
  minutes: number;
  goal: number;
  cards: Record<string, Card>;
  drafts: Record<string, string>;
};

const KEY = "fala-brasil-v1";

const empty: State = {
  done: [],
  results: {},
  assignments: [],
  streak: 0,
  lastDay: "",
  minutes: 0,
  goal: 15,
  cards: {},
  drafts: {},
};

function today(): string {
  return new Date().toISOString().slice(0, 10);
}

function yesterday(): string {
  const d = new Date();
  d.setDate(d.getDate() - 1);
  return d.toISOString().slice(0, 10);
}

export function loadState(): State {
  try {
    const raw = localStorage.getItem(KEY);
    if (!raw) return { ...empty };
    const parsed = JSON.parse(raw) as Partial<State>;
    return {
      ...empty,
      ...parsed,
      done: parsed.done ?? [],
      results: parsed.results ?? {},
      assignments: parsed.assignments ?? [],
      cards: parsed.cards ?? {},
      drafts: parsed.drafts ?? {},
    };
  } catch {
    return { ...empty };
  }
}

function save(state: State) {
  localStorage.setItem(KEY, JSON.stringify(state));
}

export function completedLessons(): Set<string> {
  return new Set(loadState().done);
}

export function isComplete(lessonId: string): boolean {
  return completedLessons().has(lessonId);
}

/** One activity per day counts, whether it was a lesson or the homework. */
function touchStreak(state: State) {
  if (state.lastDay === today()) return;
  state.streak = state.lastDay === yesterday() ? state.streak + 1 : 1;
  state.lastDay = today();
}

export function markComplete(lessonId: string) {
  const state = loadState();
  if (state.done.includes(lessonId)) return;
  state.done.push(lessonId);
  state.minutes += 12;
  touchStreak(state);
  save(state);
}

/* --- per-item results -------------------------------------------------- */

/** A drill answer is stored under "lessonId|blockIndex|itemIndex"; the latest wins. */
export function recordResult(lessonId: string, blockIndex: number, itemIndex: number, ok: boolean) {
  const state = loadState();
  state.results[`${lessonId}|${blockIndex}|${itemIndex}`] = { ok, at: Date.now() };
  save(state);
}

/** Starting a lesson over drops its answers so the score and the drills reset together. */
export function clearLessonResults(lessonId: string) {
  const state = loadState();
  const prefix = `${lessonId}|`;
  const keys = Object.keys(state.results).filter((key) => key.startsWith(prefix));
  if (!keys.length) return;
  for (const key of keys) delete state.results[key];
  save(state);
}

export function lessonResults(lessonId: string): Record<string, ItemResult> {
  const prefix = `${lessonId}|`;
  const out: Record<string, ItemResult> = {};
  for (const [key, value] of Object.entries(loadState().results)) {
    if (!key.startsWith(prefix)) continue;
    out[key.slice(prefix.length)] = value;
  }
  return out;
}

/* --- homework ---------------------------------------------------------- */

export function assignmentsDone(): Set<string> {
  return new Set(loadState().assignments);
}

export function isAssignmentDone(id: string): boolean {
  return assignmentsDone().has(id);
}

export function markAssignmentDone(id: string, minutes: number) {
  const state = loadState();
  if (state.assignments.includes(id)) return;
  state.assignments.push(id);
  state.minutes += Math.max(1, Math.round(minutes));
  touchStreak(state);
  save(state);
}

/**
 * A missed homework word becomes a card that is due immediately, so it shows up
 * in the next review session instead of waiting for its first sighting.
 */
export function seedWord(word: { pt: string; en: string }, stage?: number, level?: string) {
  // Cards stay flat; stage and level live in the content, not in the schedule.
  void stage;
  void level;
  const key = `hw:${word.pt}`;
  const state = loadState();
  state.cards[key] = { key, interval: 0, ease: 2.5, due: Date.now(), reps: 0 };
  save(state);
}

export function stats() {
  const state = loadState();
  return {
    streak: state.streak,
    minutes: state.minutes,
    done: state.done.length,
    learned: Object.keys(state.cards).length,
    goal: state.goal,
  };
}

export function setGoal(minutes: number) {
  const state = loadState();
  state.goal = Math.min(120, Math.max(5, Math.round(minutes)));
  save(state);
}

export function dueKeys(): string[] {
  const state = loadState();
  const now = Date.now();
  return Object.values(state.cards)
    .filter((card) => card.due <= now)
    .map((card) => card.key);
}

/** Cards never seen before are due too — they are the new words of the day. */
export function dueOrNew(allKeys: string[], limit = 20): string[] {
  const state = loadState();
  const now = Date.now();
  const due = Object.values(state.cards)
    .filter((c) => c.due <= now)
    .map((c) => c.key);
  const unseen = allKeys.filter((k) => !state.cards[k]);
  return [...due, ...unseen].slice(0, limit);
}

/** quality: 0 again, 1 hard, 2 good, 3 easy */
export function grade(key: string, quality: 0 | 1 | 2 | 3) {
  const state = loadState();
  const card: Card = state.cards[key] ?? { key, interval: 0, ease: 2.5, due: 0, reps: 0 };

  let { interval, ease } = card;
  if (quality === 0) {
    interval = 0;
    ease = Math.max(1.3, ease - 0.2);
  } else if (quality === 1) {
    interval = interval === 0 ? 1 : Math.max(1, Math.round(interval * 1.2));
    ease = Math.max(1.3, ease - 0.15);
  } else if (quality === 2) {
    interval = interval === 0 ? 1 : Math.max(1, Math.round(interval * ease));
  } else {
    interval = interval === 0 ? 2 : Math.max(2, Math.round(interval * ease * 1.3));
    ease += 0.15;
  }

  state.cards[key] = {
    key,
    interval,
    ease,
    due: Date.now() + interval * 24 * 60 * 60 * 1000,
    reps: card.reps + 1,
  };
  state.minutes += 1;
  save(state);
}

export function saveDraft(lessonId: string, text: string) {
  const state = loadState();
  state.drafts[lessonId] = text;
  save(state);
}

export function getDraft(lessonId: string): string {
  return loadState().drafts[lessonId] ?? "";
}
