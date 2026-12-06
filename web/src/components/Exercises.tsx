import { useState } from "react";
import { compareWords, sameText, scoreOf } from "../lib/match";
import { useT } from "../lib/i18n";
import { Section } from "./ui";
import type { Block, Item } from "../lib/types";

/** Titles used by the generic drills; anything else is lesson-specific content. */
const GENERIC_FILL = new Set(["Complete as frases", "Complete", "Complete the sentences"]);
const GENERIC_TRANSLATE = new Set(["Traduza", "Translate"]);

function itemsOf(value: Item[] | string[] | undefined): Item[] {
  if (!value) return [];
  return value.map((entry) => (typeof entry === "string" ? { pt: entry } : entry));
}

function splitBlank(text: string): [string, string] {
  const index = text.indexOf("___");
  if (index < 0) return [text, ""];
  return [text.slice(0, index).trimEnd(), text.slice(index + 3).trimStart()];
}

/** The reasoning behind an answer. Rendered only after the item is checked. */
export function Reason({ text }: { text?: string }) {
  const t = useT();
  if (!text) return null;
  return (
    <div className="tiny muted" style={{ marginTop: 4 }}>
      <strong className="muted">{t("lesson.whyLabel")}:</strong> {text}
    </div>
  );
}

export function Fill({
  block,
  onResult,
}: {
  block: Block;
  onResult?: (itemIndex: number, ok: boolean) => void;
}) {
  const t = useT();
  const items = itemsOf(block.items);
  const [values, setValues] = useState<Record<number, string>>({});
  const [checked, setChecked] = useState<Record<number, boolean>>({});
  const title = block.title && !GENERIC_FILL.has(block.title) ? block.title : t("lesson.fillTitle");

  return (
    <Section title={title}>
      <div className="divide">
        {items.map((item, i) => {
          const value = values[i] ?? "";
          const isChecked = checked[i] === true;
          const accepted = [item.answer ?? "", ...(item.answers ?? [])].filter(Boolean);
          const correct = isChecked && accepted.some((answer) => sameText(answer, value));
          const choices = item.choices ?? [];
          const [before, after] = splitBlank(item.pt ?? "");

          return (
            <div key={i} style={{ padding: "10px 0" }}>
              <div className="pt-line">
                {before}{" "}
                {choices.length > 0 ? (
                  <span className="blank">{value || "___"}</span>
                ) : (
                  <input
                    className="blank-input"
                    value={value}
                    disabled={isChecked}
                    placeholder="___"
                    onChange={(event) => setValues({ ...values, [i]: event.target.value })}
                  />
                )}{" "}
                {after}
              </div>
              {item.en ? <div className="tiny muted">{item.en}</div> : null}

              {choices.length > 0 ? (
                <div className="row" style={{ gap: 6, marginTop: 6, flexWrap: "wrap" }}>
                  {choices.map((choice) => (
                    <button
                      key={choice}
                      className={`btn small${isChecked && sameText(choice, item.answer ?? "") ? " correct" : ""}`}
                      disabled={isChecked}
                      onClick={() => setValues({ ...values, [i]: choice })}
                    >
                      {choice}
                    </button>
                  ))}
                </div>
              ) : null}

              <div className="row" style={{ gap: 8, marginTop: 6, alignItems: "center" }}>
                <button
                  className="btn small"
                  disabled={isChecked || !value.trim()}
                  onClick={() => {
                    const answered = accepted.some((answer) => sameText(answer, value));
                    setChecked({ ...checked, [i]: true });
                    onResult?.(i, answered);
                  }}
                >
                  {t("common.check")}
                </button>
                {isChecked ? (
                  <span className={`tiny ${correct ? "ok-text" : "miss-text"}`}>
                    {correct ? t("lesson.correctShort") : t("lesson.answerIs", { answer: item.answer ?? "" })}
                  </span>
                ) : null}
              </div>
              {isChecked ? <Reason text={item.why} /> : null}
              {item.note ? <div className="tiny muted">{item.note}</div> : null}
            </div>
          );
        })}
      </div>
    </Section>
  );
}

export function Translate({
  block,
  onResult,
}: {
  block: Block;
  onResult?: (itemIndex: number, ok: boolean) => void;
}) {
  const t = useT();
  const items = itemsOf(block.items);
  const [drafts, setDrafts] = useState<Record<number, string>>({});
  const [checked, setChecked] = useState<Record<number, boolean>>({});
  // "Show answer" fills in the expected text; it must still read as a miss.
  const [revealed, setRevealed] = useState<Record<number, boolean>>({});
  const title =
    block.title && !GENERIC_TRANSLATE.has(block.title) ? block.title : t("lesson.translateTitle");

  return (
    <Section title={title}>
      <div className="divide">
        {items.map((item, i) => {
          const toPortuguese = item.direction === "en-pt";
          const prompt = toPortuguese ? item.en : item.pt;
          const expected = toPortuguese ? item.pt : item.en;
          const draft = drafts[i] ?? "";
          const isChecked = checked[i] === true;
          const matches = isChecked ? compareWords(expected ?? "", draft) : [];
          const score = scoreOf(matches);
          const isPassed =
            !revealed[i] && score.total > 0 && score.matched / score.total >= 0.6;
          const placeholder = t(toPortuguese ? "lesson.writePlaceholder" : "lesson.writePlaceholderEn");

          return (
            <div key={i} style={{ padding: "10px 0" }}>
              <div className="tiny muted">
                {toPortuguese ? t("lesson.translateToPt") : t("lesson.translateToEn")}
              </div>
              <div className="pt-line">{prompt}</div>
              <textarea
                rows={2}
                value={draft}
                disabled={isChecked}
                placeholder={placeholder}
                onChange={(event) => setDrafts({ ...drafts, [i]: event.target.value })}
              />
              <div className="row" style={{ gap: 6, marginTop: 6 }}>
                <button
                  className="btn small"
                  disabled={isChecked || !draft.trim()}
                  onClick={() => {
                    const result = scoreOf(compareWords(expected ?? "", draft));
                    setChecked({ ...checked, [i]: true });
                    onResult?.(i, result.total > 0 && result.matched / result.total >= 0.6);
                  }}
                >
                  {t("common.check")}
                </button>
                                  <button
                    className="btn ghost small"
                    onClick={() => {
                      setDrafts({ ...drafts, [i]: expected ?? "" });
                      setChecked({ ...checked, [i]: true });
                      setRevealed({ ...revealed, [i]: true });
                      // Revealing the answer is not a correct attempt.
                      onResult?.(i, false);
                    }}
                  >
                  {t("lesson.showAnswerBtn")}
                </button>
              </div>
              {isChecked ? (
                <>
                  <div
                    className={`small ${isPassed ? "ok-text" : "miss-text"}`}
                    style={{ marginTop: 4 }}
                  >
                    {isPassed ? t("lesson.correctShort") : t("lesson.notQuite")}
                  </div>
                  <div className="practice-words">
                    {matches.map((match, j) => (
                      <span key={j} className={`word ${match.ok ? "ok" : "miss"}`}>
                        {match.word}
                      </span>
                    ))}
                  </div>
                  <div className="tiny muted">
                    {t("lesson.wordsExpected", {
                      matched: score.matched,
                      total: score.total,
                      answer: expected ?? "",
                    })}
                  </div>
                  <Reason text={item.why} />
                </>
              ) : null}
            </div>
          );
        })}
      </div>
    </Section>
  );
}
