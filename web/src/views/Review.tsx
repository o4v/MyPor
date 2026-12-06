import { useState } from "react";
import { assignmentWords, vocabulary } from "../lib/content";
import { dueOrNew, grade } from "../lib/progress";
import { useT } from "../lib/i18n";
import { Section, SpeakButtons } from "../components/ui";
import type { VocabEntry } from "../lib/types";

/** Course words plus homework words, so a missed homework card can be shown. */
const deckEntries = new Map<string, VocabEntry>();
for (const entry of [...vocabulary, ...assignmentWords]) {
  if (!deckEntries.has(entry.key)) deckEntries.set(entry.key, entry);
}

export default function Review() {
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
      <>
        <h1 className="h1">{t("review.title")}</h1>
        <Section title={t("review.emptyTitle")}>
          <p className="small muted" style={{ margin: 0 }}>
            {t("review.emptyBody")}
          </p>
        </Section>
      </>
    );
  }

  if (!current) {
    return (
      <>
        <h1 className="h1">{t("review.title")}</h1>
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
      </>
    );
  }

  return (
    <>
      <div className="row spread">
        <h1 className="h1">{t("review.title")}</h1>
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
