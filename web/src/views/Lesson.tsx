import { useEffect, useState } from "react";
import { lessonById } from "../lib/content";
import {
  getDraft,
  isComplete,
  lessonResults,
  clearLessonResults,
  markComplete,
  recordResult,
  saveDraft,
} from "../lib/progress";
import { say } from "../lib/audio";
import { Bar, Section, SpeakButtons } from "../components/ui";
import { PracticeRow } from "../components/Practice";
import { Fill, Translate } from "../components/Exercises";
import { recognitionSupported } from "../lib/speech";
import { useT } from "../lib/i18n";
import type { Block, Item, Lesson, Question } from "../lib/types";

/** Generic drill titles come from the curriculum in Portuguese; localise them. */
const GENERIC_SPEAK = new Set(["Fale em voz alta", "Read aloud"]);

function itemsOf(value: Item[] | string[] | undefined): Item[] {
  if (!value) return [];
  return value.map((entry) => (typeof entry === "string" ? { pt: entry } : entry));
}

function PhraseRow({ pt, en, note }: { pt?: string; en?: string; note?: string }) {
  if (!pt) return null;
  return (
    <div style={{ padding: "8px 0" }}>
      <div className="speak-row">
        <div style={{ flex: 1 }}>
          <div className="pt-line">{pt}</div>
          {en ? <div className="small muted">{en}</div> : null}
          {note ? <div className="tiny muted">{note}</div> : null}
        </div>
        <SpeakButtons text={pt} />
      </div>
    </div>
  );
}

function Phrases({ block }: { block: Block }) {
  const t = useT();
  return (
    <Section title={block.title ?? t("section.phrases")}>
      <div className="divide">
        {itemsOf(block.items).map((item, i) => (
          <PhraseRow key={i} pt={item.pt} en={item.en} note={item.note} />
        ))}
      </div>
    </Section>
  );
}

function Vocab({ block }: { block: Block }) {
  const t = useT();
  return (
    <Section title={block.title ?? t("section.vocab")}>
      <div className="divide">
        {itemsOf(block.items).map((item, i) => (
          <div key={i}>
            <div className="speak-row">
              <div style={{ flex: 1 }}>
                <div className="pt-line">{item.pt}</div>
                <div className="small muted">
                  {item.en}
                  {item.pos ? ` · ${item.pos}` : ""}
                  {item.gender ? ` (${item.gender})` : ""}
                </div>
              </div>
              {item.pt ? <SpeakButtons text={item.pt} /> : null}
            </div>
            {item.example ? (
              <div style={{ marginTop: 6 }}>
                <div className="small">{item.example}</div>
                <div className="tiny muted">{item.exampleEn}</div>
              </div>
            ) : null}
            {item.note ? <div className="tiny muted">{item.note}</div> : null}
          </div>
        ))}
      </div>
    </Section>
  );
}

function Grammar({ block }: { block: Block }) {
  return (
    <Section title={block.title}>
      {block.explain ? <p className="small" style={{ margin: 0 }}>{block.explain}</p> : null}
      {block.table ? (
        <div style={{ overflowX: "auto", marginTop: 10 }}>
          <table className="grammar">
            <thead>
              <tr>
                {block.table.head.map((h, i) => (
                  <th key={i}>{h}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {block.table.rows.map((row, i) => (
                <tr key={i}>
                  {row.map((cell, j) => (
                    <td key={j}>{cell}</td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : null}
      {itemsOf(block.items).length > 0 ? (
        <div className="divide" style={{ marginTop: 10 }}>
          {itemsOf(block.items).map((item, i) => (
            <PhraseRow key={i} pt={item.pt} en={item.en} />
          ))}
        </div>
      ) : null}
      {block.text ? <p className="small muted" style={{ marginTop: 8 }}>{block.text}</p> : null}
    </Section>
  );
}

function Sounds({ block }: { block: Block }) {
  const t = useT();
  return (
    <Section title={block.title ?? t("section.sounds")}>
      {block.note ? <p className="small muted" style={{ marginTop: 0 }}>{block.note}</p> : null}
      <div className="divide">
        {itemsOf(block.items).map((item, i) => {
          const word = item.word || item.pt || "";
          return (
            <div key={i} className="speak-row">
              <div style={{ flex: 1 }}>
                <div>
                  <span className="sound-word">{word}</span>
                  {item.label ? <span className="tiny muted"> — {item.label}</span> : null}
                </div>
                {item.ipa ? <div className="tiny muted mono">/{item.ipa}/</div> : null}
                {item.tip ? <div className="tiny muted">{item.tip}</div> : null}
              </div>
              <SpeakButtons text={word} />
            </div>
          );
        })}
      </div>
    </Section>
  );
}

function Pairs({ block }: { block: Block }) {
  const t = useT();
  return (
    <Section title={block.title ?? t("section.pairs")}>
      <div className="divide">
        {(block.pairs ?? []).map((pair, i) => (
          <div key={i}>
            <div className="row">
              <button className="btn ghost small" onClick={() => say(pair.a)}>
                {pair.a}
              </button>
              <button className="btn ghost small" onClick={() => say(pair.b)}>
                {pair.b}
              </button>
            </div>
            {pair.hint ? <div className="tiny muted" style={{ marginTop: 4 }}>{pair.hint}</div> : null}
          </div>
        ))}
      </div>
    </Section>
  );
}

function Listen({ block }: { block: Block }) {
  const t = useT();
  const [revealed, setRevealed] = useState(false);
  return (
    <Section
      title={block.title ?? t("type.listening")}
      actions={
        <button className="btn ghost small" onClick={() => setRevealed((v) => !v)}>
          {revealed ? t("common.hide") : t("common.show")}
        </button>
      }
    >
      <div className="divide">
        {itemsOf(block.items).map((item, i) => (
          <div key={i} className="speak-row">
            <div style={{ flex: 1 }}>
              {revealed ? (
                <>
                  <div className="pt-line">{item.pt}</div>
                  <div className="small muted">{item.en}</div>
                </>
              ) : (
                <div className="small muted">{t("lesson.transcriptHidden")}</div>
              )}
            </div>
            <SpeakButtons text={item.pt ?? ""} />
          </div>
        ))}
      </div>
    </Section>
  );
}

function Speak({
  block,
  onResult,
}: {
  block: Block;
  onResult?: (itemIndex: number, ok: boolean) => void;
}) {
  const t = useT();
  const title = block.title && !GENERIC_SPEAK.has(block.title) ? block.title : t("lesson.speakTitle");
  return (
    <Section title={title}>
      <div className="divide">
        {itemsOf(block.items).map((item, i) => (
          <PracticeRow
            key={i}
            pt={item.pt ?? ""}
            en={item.en}
            onResult={(ok) => onResult?.(i, ok)}
          />
        ))}
      </div>
      <p className="footer-note" style={{ marginBottom: 0 }}>
        {recognitionSupported() ? t("lesson.recognitionNote") : t("lesson.noSpeechBrowser")}
      </p>
    </Section>
  );
}

function Read({ block }: { block: Block }) {
  const t = useT();
  return (
    <Section title={block.title ?? t("library.reading")}>
      <p style={{ margin: 0 }}>{block.pt}</p>
      <div style={{ marginTop: 8 }}>
        <SpeakButtons text={block.pt ?? ""} />
      </div>
      {block.en ? (
        <>
          <hr style={{ border: 0, borderTop: "1px solid var(--line)", margin: "10px 0" }} />
          <p className="small muted" style={{ margin: 0 }}>
            {block.en}
          </p>
        </>
      ) : null}
      {(block.glossary ?? []).length > 0 ? (
        <div style={{ marginTop: 10 }}>
          <div className="tiny muted" style={{ fontWeight: 700, textTransform: "uppercase" }}>
            {t("lesson.glossary")}
          </div>
          {(block.glossary ?? []).map((g, i) => (
            <div key={i} className="small">
              <strong>{g.pt}</strong> — {g.en}
            </div>
          ))}
        </div>
      ) : null}
      {(block.questions ?? []).map((q, i) => (
        <div key={i} className="small" style={{ marginTop: 8 }}>
          <strong>{q.q}</strong>
          {q.why ? <div className="tiny muted">{q.why}</div> : null}
        </div>
      ))}
    </Section>
  );
}

function Write({ block, lessonId }: { block: Block; lessonId: string }) {
  const t = useT();
  const [text, setText] = useState(() => getDraft(lessonId));
  const words = text.trim().split(/\s+/).filter(Boolean).length;
  return (
    <Section title={block.title ?? t("lesson.writeTitle")}>
      <p className="small" style={{ marginTop: 0 }}>
        {block.prompt}
      </p>
      {block.hint ? <p className="tiny muted">{block.hint}</p> : null}
      <textarea
        value={text}
        onChange={(e) => {
          setText(e.target.value);
          saveDraft(lessonId, e.target.value);
        }}
        placeholder={t("lesson.writePlaceholder")}
      />
      <div className="row spread tiny muted" style={{ marginTop: 6 }}>
        <span className="mono">{t("lesson.wordsCount", { n: words })}</span>
        {block.minWords ? <span>{t("lesson.minWords", { n: block.minWords })}</span> : null}
      </div>
    </Section>
  );
}

function QuestionCard({
  question,
  index,
  chosen,
  onChoose,
}: {
  question: Question;
  index: number;
  chosen?: number;
  onChoose: (i: number) => void;
}) {
  const t = useT();
  const answered = chosen !== undefined;
  return (
    <div style={{ marginBottom: 14 }}>
      <div className="h3" style={{ fontWeight: 650 }}>
        {index + 1}. {question.q}
      </div>
      {(question.choices ?? []).map((choice, i) => {
        const isAnswer = i === question.answer;
        const className = !answered
          ? "option"
          : isAnswer
            ? "option correct"
            : i === chosen
              ? "option wrong"
              : "option";
        return (
          <button key={i} className={className} disabled={answered} onClick={() => onChoose(i)}>
            {answered ? (isAnswer ? "✓ " : i === chosen ? "✗ " : "· ") : ""}
            {choice}
          </button>
        );
      })}
      {answered && question.why ? (
        <div className="tiny muted">
          {t("lesson.whyLabel")}: {question.why}
        </div>
      ) : null}
    </div>
  );
}

function Quiz({
  block,
  onResult,
}: {
  block: Block;
  onResult?: (itemIndex: number, ok: boolean) => void;
}) {
  const t = useT();
  const [answers, setAnswers] = useState<Record<number, number>>({});
  return (
    <Section title={block.title ?? t("lesson.quiz")}>
      {(block.questions ?? []).map((question, i) => (
        <QuestionCard
          key={i}
          question={question}
          index={i}
          chosen={answers[i]}
          onChoose={(choice) => {
            setAnswers((prev) => ({ ...prev, [i]: choice }));
            onResult?.(i, choice === question.answer);
          }}
        />
      ))}
    </Section>
  );
}

function Checkpoint({ block }: { block: Block }) {
  const t = useT();
  const criteria = block.items ? itemsOf(block.items).map((i) => i.pt ?? "") : [];
  return (
    <Section title={block.title ?? t("lesson.checkpoint")}>
      <ul className="small" style={{ margin: 0, paddingLeft: 18 }}>
        {criteria.filter(Boolean).map((c, i) => (
          <li key={i}>{c}</li>
        ))}
      </ul>
    </Section>
  );
}

function Note({ block }: { block: Block }) {
  return (
    <Section title={block.title}>
      <p className="small" style={{ margin: 0 }}>
        {block.text}
      </p>
      {block.text ? (
        <div style={{ marginTop: 8 }}>
          <SpeakButtons text={block.text} />
        </div>
      ) : null}
    </Section>
  );
}

function BlockView({
  block,
  lessonId,
  blockIndex,
  onResult,
}: {
  block: Block;
  lessonId: string;
  blockIndex: number;
  onResult: (blockIndex: number, itemIndex: number, ok: boolean) => void;
}) {
  switch (block.type) {
    case "note":
      return <Note block={block} />;
    case "phrases":
      return <Phrases block={block} />;
    case "vocab":
      return <Vocab block={block} />;
    case "grammar":
      return <Grammar block={block} />;
    case "sounds":
      return <Sounds block={block} />;
    case "minimalPairs":
      return <Pairs block={block} />;
    case "listen":
      return <Listen block={block} />;
    case "speak":
      return <Speak block={block} onResult={(itemIndex, ok) => onResult(blockIndex, itemIndex, ok)} />;
    case "read":
      return <Read block={block} />;
    case "write":
      return <Write block={block} lessonId={lessonId} />;
    case "quiz":
      return <Quiz block={block} onResult={(itemIndex, ok) => onResult(blockIndex, itemIndex, ok)} />;
    case "fill":
      return <Fill block={block} onResult={(itemIndex, ok) => onResult(blockIndex, itemIndex, ok)} />;
    case "translate":
      return (
        <Translate block={block} onResult={(itemIndex, ok) => onResult(blockIndex, itemIndex, ok)} />
      );
    case "checkpoint":
      return <Checkpoint block={block} />;
    default:
      return (
        <Section title={block.title}>
          <p className="small" style={{ margin: 0 }}>
            {block.text || block.explain || ""}
          </p>
        </Section>
      );
  }
}

export default function LessonView({
  stageId,
  lessonId,
  onDone,
}: {
  stageId: number;
  lessonId: string;
  onDone: () => void;
}) {
  const t = useT();
  const { stage, lesson }: { stage?: { title: string }; lesson?: Lesson } = lessonById(stageId, lessonId);
  const complete = isComplete(lessonId);
  const speech = recognitionSupported();
  const [, setTick] = useState(0);
  const [attempt, setAttempt] = useState(0);
  const [completedNow, setCompletedNow] = useState(false);

  // Every item the learner has to get through before the lesson can be earned.
  const expectedKeys: string[] = [];
  (lesson?.blocks ?? []).forEach((block, blockIndex) => {
    const count =
      block.type === "quiz"
        ? (block.questions ?? []).length
        : block.type === "fill" || block.type === "translate"
          ? itemsOf(block.items).length
          : block.type === "speak" && speech
            ? itemsOf(block.items).length
            : 0;
    for (let itemIndex = 0; itemIndex < count; itemIndex += 1) {
      expectedKeys.push(`${blockIndex}|${itemIndex}`);
    }
  });

  const results = lesson ? lessonResults(lesson.id) : {};
  const expected = expectedKeys.length;
  const answered = expectedKeys.filter((key) => results[key] !== undefined).length;
  const correct = expectedKeys.filter((key) => results[key]?.ok === true).length;
  const need = Math.ceil(expected * 0.8);
  const passed = expected > 0 && answered >= expected && correct >= need;
  const done = complete || completedNow;
  const speakItems = (lesson?.blocks ?? []).reduce(
    (sum, block) => sum + (block.type === "speak" ? itemsOf(block.items).length : 0),
    0,
  );

  useEffect(() => {
    if (!lesson || !passed || done) return;
    markComplete(lesson.id);
    setCompletedNow(true);
  }, [lesson, passed, done]);

  if (!lesson) {
    return (
      <Section title={t("lesson.unavailable")}>
        <p className="small" style={{ margin: 0 }}>
          {t("lesson.notWritten")}
        </p>
      </Section>
    );
  }

  const handleResult = (blockIndex: number, itemIndex: number, ok: boolean) => {
    recordResult(lesson.id, blockIndex, itemIndex, ok);
    setTick((n) => n + 1);
  };

  return (
    <>
      <div>
        <div className="tiny muted">
          {stage?.title} · {t(`type.${lesson.type}`)} · {lesson.minutes} {t("common.minutesShort")}
        </div>
        <h1 className="h1" style={{ fontSize: 23, marginTop: 2 }}>
          {lesson.title}
        </h1>
      </div>

      {(lesson.objectives ?? []).length > 0 ? (
        <Section title={t("lesson.objectives")}>
          <ul className="small" style={{ margin: 0, paddingLeft: 18 }}>
            {(lesson.objectives ?? []).map((objective, i) => (
              <li key={i}>{objective}</li>
            ))}
          </ul>
        </Section>
      ) : null}

      <div key={attempt}>
        {lesson.blocks.map((block, i) => (
          <BlockView
            key={i}
            block={block}
            lessonId={lesson.id}
            blockIndex={i}
            onResult={handleResult}
          />
        ))}
      </div>

      {expected === 0 ? (
        <button
          className="btn block"
          onClick={() => {
            markComplete(lesson.id);
            setCompletedNow(true);
            onDone();
          }}
        >
          {done ? t("lesson.completedBack") : t("lesson.markComplete")}
        </button>
      ) : (
        <Section title={t("lesson.score")}>
          <div className="row spread small">
            <span>{t("lesson.scoreOf", { c: correct, t: expected })}</span>
            <span className="muted mono">{Math.round((correct / expected) * 100)}%</span>
          </div>
          <div style={{ marginTop: 8 }}>
            <Bar value={correct} max={expected} />
          </div>
          <p className="tiny muted" style={{ marginTop: 8 }}>
            {t("lesson.passMark", { n: need, t: expected })}
          </p>
          {!speech && speakItems > 0 ? (
            <p className="tiny muted" style={{ margin: "0 0 8px" }}>
              {t("lesson.speakUnscored")}
            </p>
          ) : null}

          {done ? (
            <>
              <p className="small ok-text" style={{ margin: "4px 0 8px" }}>
                {t("lesson.passed")}
              </p>
              <button className="btn block" onClick={onDone}>
                {t("lesson.passedBack")}
              </button>
            </>
          ) : (
            <>
              <button className="btn block" disabled>
                {t("lesson.markComplete")}
              </button>
              <p className="small muted" style={{ margin: "6px 0" }}>
                {answered < expected
                  ? t("lesson.answerAll")
                  : t("lesson.notPassed", { n: need, t: expected })}
              </p>
              <button
                className="btn ghost small"
                onClick={() => {
                  // Same as Android: drop the stored answers, then remount the
                  // drills, so the score and the visible answers reset together.
                  clearLessonResults(lesson.id);
                  setAttempt((n) => n + 1);
                  setTick((n) => n + 1);
                }}
              >
                {t("lesson.tryAgain")}
              </button>
            </>
          )}
        </Section>
      )}
    </>
  );
}
