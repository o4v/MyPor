/* ---------------------------------------------------------------------------
 * Types mirror the shared content schema in content/SCHEMA.md.
 * Both this app and the Android app render the same JSON.
 * ------------------------------------------------------------------------- */

export type Item = {
  pt?: string;
  en?: string;
  pos?: string;
  gender?: string;
  example?: string;
  exampleEn?: string;
  note?: string;
  label?: string;
  word?: string;
  ipa?: string;
  tip?: string;
  /* fill and translate */
  answer?: string;
  answers?: string[];
  choices?: string[];
  direction?: string;
  /* why the answer is what it is; shown after the item is checked */
  why?: string;
};

export type Question = { q: string; choices?: string[]; answer?: number; why?: string };

export type Pair = { a: string; b: string; hint?: string };

export type Block = {
  type: string;
  title?: string;
  text?: string;
  explain?: string;
  note?: string;
  items?: Item[] | string[];
  questions?: Question[];
  pairs?: Pair[];
  table?: { head: string[]; rows: string[][] };
  pt?: string;
  en?: string;
  glossary?: Item[];
  prompt?: string;
  hint?: string;
  minWords?: number;
};

export type Lesson = {
  id: string;
  title: string;
  type: string;
  minutes: number;
  objectives?: string[];
  blocks: Block[];
};

export type Stage = {
  id: number;
  level: string;
  title: string;
  goal: string;
  lessons: Lesson[];
};

export type StageRef = {
  id: number;
  level: string;
  title: string;
  blurb: string;
  goal: string;
  file: string;
  status: string;
};

export type Course = {
  title: string;
  subtitle: string;
  levels: { id: string; name: string; stages: number[]; blurb: string }[];
  stages: StageRef[];
};

export type PronSection = {
  id: string;
  title: string;
  blurb: string;
  groups: { title: string; rows: Item[] }[];
};

export type PronLibrary = {
  intro: string;
  sections: PronSection[];
  minimalPairs: Pair[];
};

export type Track = {
  id: string;
  artist: string;
  song: string;
  year?: number;
  genre?: string;
  genreId?: string;
  difficulty?: string;
  tempo?: string;
  lyricComplexity?: string;
  focus?: string;
  note?: string;
  contentNote?: string;
  rights?: string;
};

export type MusicLibrary = {
  intro: string;
  genres: { id: string; name: string; blurb?: string; difficulty?: string }[];
  tracks: Track[];
};

export type Film = {
  id: string;
  title: string;
  titleEn?: string;
  year?: number;
  genre?: string;
  difficulty?: string;
  accent?: string;
  themes?: string[];
  note?: string;
  subtitles?: string;
  rights?: string;
  director?: string;
};

export type FilmLibrary = { intro: string; method: string[]; films: Film[] };

export type ReadingText = {
  id: string;
  title: string;
  level: string;
  mode: string;
  kind: string;
  minutes?: number;
  pt?: string;
  en?: string;
  glossary?: Item[];
  notes?: string[];
  questions?: { q: string; a?: string }[];
  writingPrompt?: string;
  source?: string;
  rights?: string;
};

export type ReadingLibrary = { intro: string; texts: ReadingText[] };

export type AssignmentWord = { pt: string; en: string; example?: string };

export type AssignmentQuestion = {
  q: string;
  choices?: string[];
  answer: number;
  why?: string;
  word: AssignmentWord;
};

export type AssignmentSource = { kind: "link" | "app"; label: string; url?: string };

export type Assignment = {
  id: string;
  stage: number;
  level: string;
  kind: "song" | "film" | "reading";
  ref: string;
  title: string;
  by: string;
  minutes: number;
  task: string;
  focus?: string;
  source: AssignmentSource;
  questions: AssignmentQuestion[];
};

export type AssignmentLibrary = { intro: string; rights?: string; assignments: Assignment[] };

export type VocabEntry = {
  key: string;
  pt: string;
  en: string;
  pos: string;
  gender: string;
  example: string;
  exampleEn: string;
  stage: number;
  level: string;
};
