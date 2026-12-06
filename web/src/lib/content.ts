import courseJson from "../../../content/course.json";
import pronJson from "../../../content/pronunciation.json";
import musicJson from "../../../content/music.json";
import filmsJson from "../../../content/films.json";
import readingJson from "../../../content/reading.json";
import assignmentsJson from "../../../content/assignments.json";
import type { Assignment, AssignmentLibrary, AssignmentWord } from "./types";
import type {
  Course,
  FilmLibrary,
  Item,
  Lesson,
  MusicLibrary,
  PronLibrary,
  ReadingLibrary,
  Stage,
  StageRef,
  VocabEntry,
} from "./types";

/* Stage files are globbed so adding a stage needs no code change. */
const stageModules = import.meta.glob("../../../content/stages/*.json", { eager: true }) as Record<
  string,
  { default: Stage }
>;

const stageByFile: Record<string, Stage> = {};
for (const [path, mod] of Object.entries(stageModules)) {
  const name = path.split("/").pop() ?? "";
  stageByFile[`stages/${name}`] = mod.default;
}

export const course = courseJson as unknown as Course;
export const pronunciation = pronJson as unknown as PronLibrary;
export const music = musicJson as unknown as MusicLibrary;
export const films = filmsJson as unknown as FilmLibrary;
export const reading = readingJson as unknown as ReadingLibrary;
export const assignmentLibrary = assignmentsJson as unknown as AssignmentLibrary;
export const assignments: Assignment[] = assignmentLibrary.assignments ?? [];

export function assignmentForStage(stageId: number): Assignment | undefined {
  return assignments.find((assignment) => assignment.stage === stageId);
}

export const stages: StageRef[] = course.stages ?? [];

export function getStage(ref: StageRef): Stage | undefined {
  return stageByFile[ref.file];
}

export function stageById(id: number): { ref?: StageRef; stage?: Stage } {
  const ref = stages.find((s) => s.id === id);
  return { ref, stage: ref ? getStage(ref) : undefined };
}

export function lessonById(stageId: number, lessonId: string): { stage?: Stage; lesson?: Lesson } {
  const { stage } = stageById(stageId);
  return { stage, lesson: stage?.lessons.find((l) => l.id === lessonId) };
}

export function totalLessons(): number {
  return stages.reduce((sum, ref) => sum + (getStage(ref)?.lessons.length ?? 0), 0);
}

function itemsOf(value: Item[] | string[] | undefined): Item[] {
  if (!value) return [];
  return value.map((entry) => (typeof entry === "string" ? { pt: entry } : entry));
}

/** Vocabulary for the review deck, collected from every vocab block. */
export const vocabulary: VocabEntry[] = (() => {
  const out: VocabEntry[] = [];
  for (const ref of stages) {
    const stage = getStage(ref);
    if (!stage) continue;
    for (const lesson of stage.lessons) {
      for (const block of lesson.blocks) {
        if (block.type !== "vocab") continue;
        for (const item of itemsOf(block.items)) {
          if (!item.pt || !item.en) continue;
          out.push({
            key: `${stage.id}/${lesson.id}/${item.pt}`,
            pt: item.pt,
            en: item.en,
            pos: item.pos ?? "",
            gender: item.gender ?? "",
            example: item.example ?? "",
            exampleEn: item.exampleEn ?? "",
            stage: stage.id,
            level: stage.level,
          });
        }
      }
    }
  }
  return out;
})();

/** Words from homework checks. They join the review deck when a question is missed. */
export const assignmentWords: VocabEntry[] = assignments.flatMap((assignment) =>
  (assignment.questions ?? [])
    .map((question) => question.word)
    .filter((word): word is AssignmentWord => Boolean(word?.pt && word?.en))
    .map((word) => ({
      key: `hw:${word.pt}`,
      pt: word.pt,
      en: word.en,
      pos: "",
      gender: "",
      example: word.example ?? "",
      exampleEn: "",
      stage: assignment.stage,
      level: assignment.level,
    })),
);
