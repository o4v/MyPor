import { useState } from "react";
import { assignmentWords, vocabulary } from "../lib/content";
import { dueOrNew, grade, recordResult } from "../lib/progress";
import { mistakes, type Mistake } from "../lib/mistakes";
import { compareWords, scoreOf, sameText } from "../lib/match";
import { useT } from "../lib/i18n";
import { Section, SpeakButtons } from "../components/ui";
import { Reason } from "../components/Exercises";
import type { VocabEntry } from "../lib/types";

/** Course words plus homework words, so a missed homework card can be shown. */
const deckEntries = new Map<string, VocabEntry>();
for (const entry of [...vocabulary, ...assignmentWords]) {
  if (!deckEntries.has(entry.key)) deckEntries.set(entry.key, entry);
}

type Tab = "words" | "mistakes";

export default function Review() {
  const t = useT();
  const [tab, setTab] = useState<Tab>("words");
  const [mistakeTotal, setMistakeTotal] = useState(() => mistakes().length);

  const tabs: [Tab, string][] = [
    ["words", t("review.tabWords")],
    [
      "mistakes",
      mistakeTotal > 0 ? `${t("review.tabMistakes")} (${mistakeTotal})` : t("review.tabMistakes"),
    ],
  ];

  return (
    <>
      <h1 className="h1">{t("review.title")}</h1>

      <div className="tabbar" role="tablist">
        {tabs.map(([id, label]) => (
          <button key={id} role="tab" aria-selected={tab === id} onClick={() => setTab(id)}>
            {label}
          </button>
        ))}
      </div>

      {tab === "words" ? <Words /> : <MistakeSession onTotalChange={setMistakeTotal} />}
    </>
  );
}

/* --- vocabulary --------------------------------------------------------- */

function Words() {
  const t = useT();
  const [keys] = useState<string[]>(() => dueOrNew(vocabulary.map((v) => v.key), 20));
  const [index, setIndex] = useState(0);
  const [revealed, setRevealed] = useState(false);
  const [tally, setTally] = useState({ good: 0, again: 0 });

  const entries: VocabEntry[] = keys
    .map((key) => deckEntries.get(key))
    .filter((entry): entry is VocabEntry => Boolean(entry));

  const current = entries[index];

  function answer(quality: 0 | 1 | 2 | 3) {
    if (!current) return;
    grade(current.key, quality);
    setTally((tally) => ({
      good: quality > 0 ? tally.good + 1 : tally.good,
      again: quality === 0 ? tally.again + 1 : tally.again,
    }));
    setRevealed(false);
    setIndex((i) => i + 1);
  }

  if (!entries.length) {
    return (
      <Section title={t("review.emptyTitle")}>
        <p className="small muted" style={{ margin: 0 }}>
          {t("review.emptyBody")}
        </p>
      </Section>
    );
  }

  if (!current) {
    return (
      <Section title={t("review.doneTitle")}>
        <div className="grid2">
          <div>
            <div className="stat-value mono">{tally.good}</div>
            <div className="tiny muted">{t("review.correct")}</div>
          </div>
          <div>
            <div className="stat-value mono">{tally.again}</div>
            <div className="tiny muted">{t("review.toRepeat")}</div>
          </div>
        </div>
        <p className="footer-note" style={{ marginBottom: 0 }}>
          {t("review.doneBody")}
        </p>
      </Section>
    );
  }

  return (
    <>
      <div className="row spread">
        <span className="tiny muted">
          {t("review.tabWords")}
        </span>
        <span className="tiny muted mono">
          {index + 1} / {entries.length}
        </span>
      </div>
      <div className="progress">
        <i style={{ width: `${((index + 1) / entries.length) * 100}%` }} />
      </div>

      <section className="card" style={{ textAlign: "center", padding: 24 }}>
        <div className="h1" style={{ fontSize: 28 }}>
          {current.pt}
        </div>
        {current.gender ? <div className="tiny muted">({current.gender})</div> : null}
        <div className="row" style={{ justifyContent: "center", marginTop: 10 }}>
          <SpeakButtons text={current.pt} />
        </div>

        {revealed ? (
          <div style={{ marginTop: 18 }}>
            <hr style={{ border: 0, borderTop: "1px solid var(--line)", margin: "0 0 14px" }} />
            <div className="h2">{current.en}</div>
            {current.example ? (
              <div style={{ marginTop: 10 }}>
                <div className="small">{current.example}</div>
                <div className="tiny muted">{current.exampleEn}</div>
                <div style={{ marginTop: 6 }}>
                  <SpeakButtons text={current.example} />
                </div>
              </div>
            ) : null}
          </div>
        ) : null}
      </section>

      {revealed ? (
        <div className="grid3">
          <button className="btn ghost" onClick={() => answer(0)}>
            {t("review.again")}
          </button>
          <button className="btn ghost" onClick={() => answer(2)}>
            {t("review.good")}
          </button>
          <button className="btn" onClick={() => answer(3)}>
            {t("review.easy")}
          </button>
        </div>
      ) : (
        <button className="btn block" onClick={() => setRevealed(true)}>
          {t("common.showAnswer")}
        </button>
      )}

      <p className="footer-note">
        {t("review.meta", { level: current.level, stage: current.stage })}
        {current.pos ? ` · ${current.pos}` : ""}
      </p>
    </>
  );
}

/* --- mistakes ----------------------------------------------------------- */

/** How many missed items one session puts in front of the learner. */
const SESSION_LIMIT = 20;

function MistakeSession({ onTotalChange }: { onTotalChange: (total: number) => void }) {
  const t = useT();
  const [items, setItems] = useState<Mistake[]>(() => mistakes().slice(0, SESSION_LIMIT));
  const [flash, setFlash] = useState<"fixed" | "wrong" | null>(null);

  function fixed(mistake: Mistake) {
    const [lessonId, blockRaw, itemRaw] = mistake.key.split("|");
    recordResult(lessonId, Number(blockRaw), Number(itemRaw), true);
    const next = items.filter((entry) => entry.key !== mistake.key);
    setItems(next);
    onTotalChange(next.length);
    setFlash("fixed");
  }

  if (!items.length) {
    return (
      <Section title={t("review.mistakesTitle")}>
        <p className="small muted" style={{ margin: 0 }}>
          {flash === "fixed" ? t("review.mistakeDone") : t("review.mistakesEmpty")}
        </p>
      </Section>
    );
  }

  return (
    <>
      <Section title={t("review.mistakesTitle")}>
        <p className="small muted" style={{ margin: 0 }}>
          {t("review.mistakesNote")}
        </p>
        {flash ? (
          <p className="tiny" style={{ margin: "8px 0 0", color: flash === "fixed" ? "var(--ok)" : "var(--accent)" }}>
            {flash === "fixed" ? t("review.fixed") : t("review.stillWrong")}
          </p>
        ) : null}
      </Section>

      {items.map((mistake) => (
        <MistakeCard
          key={mistake.key}
          mistake={mistake}
          onFixed={() => fixed(mistake)}
          onWrong={() => setFlash("wrong")}
        />
      ))}
    </>
  );
}

function MistakeCard({
  mistake,
  onFixed,
  onWrong,
}: {
  mistake: Mistake;
  onFixed: () => void;
  onWrong: () => void;
}) {
  const t = useT();
  const [draft, setDraft] = useState("");
  const [answered, setAnswered] = useState(false);
  const [correct, setCorrect] = useState(false);

  function settle(ok: boolean) {
    setAnswered(true);
    setCorrect(ok);
    if (ok) onFixed();
    else onWrong();
  }

  return (
    <section className="card">
      <div className="tiny muted">
        {t("course.stageFallback", { id: mistake.stageId })} · {mistake.lessonTitle}
      </div>
      <div className="pt-line" style={{ marginTop: 6 }}>
        {mistake.prompt}
      </div>
      {mistake.hint ? <div className="tiny muted">{mistake.hint}</div> : null}

      {mistake.kind === "quiz" ? (
        <div style={{ marginTop: 8 }}>
          {(mistake.choices ?? []).map((choice, i) => {
            const isAnswer = choice === mistake.answer;
            const className = !answered
              ? "option"
              : isAnswer
                ? "option correct"
                : "option";
            return (
              <button
                key={i}
                className={className}
                disabled={answered}
                onClick={() => settle(isAnswer)}
              >
                {answered ? (isAnswer ? "✓ " : "· ") : ""}
                {choice}
              </button>
            );
          })}
          {answered ? <Reason text={mistake.why} /> : null}
        </div>
      ) : mistake.kind === "fill" ? (
        <div style={{ marginTop: 8 }}>
          {(mistake.choices ?? []).length > 0 ? (
            <div className="row" style={{ gap: 6, flexWrap: "wrap" }}>
              {(mistake.choices ?? []).map((choice) => (
                <button
                  key={choice}
                  className={`btn small${answered && choice === mistake.answer ? " correct" : ""}`}
                  disabled={answered}
                  onClick={() => {
                    setDraft(choice);
                    const accepted = mistake.accepted ?? [mistake.answer];
                    settle(accepted.some((answer) => sameText(answer, choice)));
                  }}
                >
                  {choice}
                </button>
              ))}
            </div>
          ) : (
            <div className="row" style={{ gap: 8, alignItems: "center" }}>
              <input
                className="blank-input"
                value={draft}
                disabled={answered}
                placeholder="___"
                onChange={(event) => setDraft(event.target.value)}
              />
              <button
                className="btn small"
                disabled={answered || !draft.trim()}
                onClick={() => {
                  const accepted = mistake.accepted ?? [mistake.answer];
                  settle(accepted.some((answer) => sameText(answer, draft)));
                }}
              >
                {t("common.check")}
              </button>
            </div>
          )}
          {answered ? (
            <div className={`tiny ${correct ? "ok-text" : "miss-text"}`}>
              {correct
                ? t("lesson.correctShort")
                : t("lesson.answerIs", { answer: mistake.answer })}
            </div>
          ) : null}
          {answered ? <Reason text={mistake.why} /> : null}
        </div>
      ) : (
        <div style={{ marginTop: 8 }}>
          <div className="tiny muted">
            {mistake.direction === "en-pt"
              ? t("lesson.translateToPt")
              : t("lesson.translateToEn")}
          </div>
          <textarea
            rows={2}
            value={draft}
            disabled={answered}
            placeholder={t(
              mistake.direction === "en-pt" ? "lesson.writePlaceholder" : "lesson.writePlaceholderEn",
            )}
            onChange={(event) => setDraft(event.target.value)}
          />
          <button
            className="btn small"
            style={{ marginTop: 6 }}
            disabled={answered || !draft.trim()}
            onClick={() => {
              const score = scoreOf(compareWords(mistake.answer, draft));
              settle(score.total > 0 && score.matched / score.total >= 0.6);
            }}
          >
            {t("common.check")}
          </button>
          {answered ? (
            <div className={`tiny ${correct ? "ok-text" : "miss-text"}`}>
              {correct
                ? t("lesson.correctShort")
                : t("lesson.answerIs", { answer: mistake.answer })}
            </div>
          ) : null}
          {answered ? <Reason text={mistake.why} /> : null}
        </div>
      )}

      {answered && !correct ? (
        <button
          className="btn ghost small"
          style={{ marginTop: 8 }}
          onClick={() => {
            setAnswered(false);
            setCorrect(false);
            setDraft("");
          }}
        >
          {t("lesson.tryAgain")}
        </button>
      ) : null}
    </section>
  );
}
