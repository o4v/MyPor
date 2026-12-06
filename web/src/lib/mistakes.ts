/* Missed lesson items, rebuilt from the per-item results stored in progress.
 *
 * The results map holds `${lessonId}|${blockIndex}|${itemIndex}` -> { ok }.
 * Everything with ok === false is a mistake the learner can retry in Review;
 * answering it correctly records true there, which removes it from this list.
 */

import { getStage, stages } from "./content";
import { loadState } from "./progress";
import type { Item, Lesson } from "./types";

export type MistakeKind = "quiz" | "fill" | "translate";

export type Mistake = {
  /** Same key the result is stored under: `lessonId|blockIndex|itemIndex`. */
  key: string;
  kind: MistakeKind;
  stageId: number;
  lessonId: string;
  lessonTitle: string;
  prompt: string;
  hint?: string;
  choices?: string[];
  answer: string;
  accepted?: string[];
  direction?: string;
  why?: string;
};

function itemsOf(value: Item[] | string[] | undefined): Item[] {
  if (!value) return [];
  return value.map((entry) => (typeof entry === "string" ? { pt: entry } : entry));
}

type Located = { stageId: number; stageOrder: number; lesson: Lesson; lessonOrder: number };

function locate(lessonId: string): Located | null {
  for (let stageOrder = 0; stageOrder < stages.length; stageOrder += 1) {
    const ref = stages[stageOrder];
    const stage = getStage(ref);
    if (!stage) continue;
    const lessonOrder = stage.lessons.findIndex((lesson) => lesson.id === lessonId);
    if (lessonOrder >= 0) {
      return {
        stageId: stage.id,
        stageOrder,
        lesson: stage.lessons[lessonOrder],
        lessonOrder,
      };
    }
  }
  return null;
}

type Ordered = { mistake: Mistake; order: [number, number, number, number] };

/** Every quiz, fill and translate item the learner last answered wrongly. */
export function mistakes(): Mistake[] {
  const results = loadState().results;
  const ordered: Ordered[] = [];

  for (const [key, result] of Object.entries(results)) {
    if (result.ok) continue;

    const [lessonId, blockRaw, itemRaw] = key.split("|");
    const blockIndex = Number(blockRaw);
    const itemIndex = Number(itemRaw);
    if (!lessonId || !Number.isInteger(blockIndex) || !Number.isInteger(itemIndex)) continue;

    const found = locate(lessonId);
    if (!found) continue;
    const block = found.lesson.blocks[blockIndex];
    if (!block) continue;

    const base = {
      key,
      stageId: found.stageId,
      lessonId,
      lessonTitle: found.lesson.title,
    };

    if (block.type === "quiz") {
      const question = (block.questions ?? [])[itemIndex];
      if (!question) continue;
      const choices = question.choices ?? [];
      const answer = Number.isInteger(question.answer) ? choices[question.answer as number] : undefined;
      if (answer === undefined) continue;
      ordered.push({
        mistake: { ...base, kind: "quiz", prompt: question.q, choices, answer, why: question.why },
        order: [found.stageOrder, found.lessonOrder, blockIndex, itemIndex],
      });
      continue;
    }

    if (block.type === "fill" || block.type === "translate") {
      const item = itemsOf(block.items)[itemIndex];
      if (!item) continue;

      if (block.type === "fill") {
        const accepted = [item.answer ?? "", ...(item.answers ?? [])].filter(Boolean);
        if (!accepted.length) continue;
        ordered.push({
          mistake: {
            ...base,
            kind: "fill",
            prompt: item.pt ?? "",
            hint: item.en,
            choices: item.choices,
            answer: accepted[0],
            accepted,
            why: item.why,
          },
          order: [found.stageOrder, found.lessonOrder, blockIndex, itemIndex],
        });
      } else {
        const toPortuguese = item.direction === "en-pt";
        const prompt = toPortuguese ? item.en : item.pt;
        const answer = toPortuguese ? item.pt : item.en;
        if (!prompt || !answer) continue;
        ordered.push({
          mistake: {
            ...base,
            kind: "translate",
            prompt,
            answer,
            direction: item.direction,
            why: item.why,
          },
          order: [found.stageOrder, found.lessonOrder, blockIndex, itemIndex],
        });
      }
    }
  }

  ordered.sort((a, b) => {
    for (let i = 0; i < a.order.length; i += 1) {
      if (a.order[i] !== b.order[i]) return a.order[i] - b.order[i];
    }
    return 0;
  });

  return ordered.map((entry) => entry.mistake);
}

export function mistakeCount(): number {
  return mistakes().length;
}
