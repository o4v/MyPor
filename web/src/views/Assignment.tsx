import { useState } from "react";
import { assignments } from "../lib/content";
import { isAssignmentDone, markAssignmentDone, seedWord } from "../lib/progress";
import { useT } from "../lib/i18n";
import { Section } from "../components/ui";
import type { AssignmentQuestion } from "../lib/types";
import type { Screen } from "../App";

function QuestionCard({
  question,
  index,
  chosen,
  onChoose,
}: {
  question: AssignmentQuestion;
  index: number;
  chosen?: number;
  onChoose: (choice: number) => void;
}) {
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
      {answered && question.why ? <div className="tiny muted">{question.why}</div> : null}
    </div>
  );
}

export default function AssignmentView({
  id,
  onOpen,
  onDone,
}: {
  id: string;
  onOpen: (screen: Screen) => void;
  onDone: () => void;
}) {
  const t = useT();
  const [answers, setAnswers] = useState<Record<number, number>>({});

  const assignment = assignments.find((entry) => entry.id === id);
  if (!assignment) {
    return (
      <Section title={t("hw.title")}>
        <p className="small muted" style={{ margin: 0 }}>
          {t("hw.empty")}
        </p>
      </Section>
    );
  }

  const assignmentId = assignment.id;
  const stage = assignment.stage;
  const level = assignment.level;
  const questions = assignment.questions ?? [];
  const total = questions.length;
  const done = isAssignmentDone(assignmentId);
  const answeredCount = questions.filter((_, i) => answers[i] !== undefined).length;
  const correct = questions.filter((question, i) => answers[i] === question.answer).length;
  const missed = answeredCount - correct;
  const complete = total > 0 && answeredCount === total;

  function choose(index: number, choice: number) {
    const question = questions[index];
    if (!question || answers[index] !== undefined) return;
    setAnswers((prev) => ({ ...prev, [index]: choice }));
    if (choice !== question.answer) seedWord(question.word, stage, level);
  }

  return (
    <>
      <div>
        <h1 className="h1">{assignment.title}</h1>
        <p className="muted small" style={{ margin: "4px 0 0" }}>
          {assignment.by}
        </p>
        <div className="row wrap" style={{ gap: 6, marginTop: 8 }}>
          <span className="badge soft">{t("hw.stage", { n: stage })}</span>
          <span className="badge">{done ? t("hw.done") : t("hw.new")}</span>
        </div>
      </div>

      <Section title={t("hw.task")}>
        <p className="small" style={{ margin: 0 }}>
          {assignment.task}
        </p>
        {assignment.focus ? (
          <p className="tiny muted" style={{ margin: "8px 0 0" }}>
            {t("hw.focus")}: {assignment.focus}
          </p>
        ) : null}
        <div style={{ marginTop: 12 }}>
          {assignment.source.kind === "link" ? (
            <a
              className="btn block"
              href={assignment.source.url}
              target="_blank"
              rel="noopener noreferrer"
            >
              {t("hw.open")}
            </a>
          ) : (
            <button className="btn block" onClick={() => onOpen({ name: "library" })}>
              {assignment.source.label}
            </button>
          )}
          {assignment.source.kind === "link" ? (
            <p className="tiny muted" style={{ margin: "6px 0 0" }}>
              {assignment.source.label}
            </p>
          ) : null}
          <p className="tiny muted" style={{ margin: "6px 0 0" }}>
            {t("hw.rights")}
          </p>
        </div>
      </Section>

      {done ? (
        <Section title={t("hw.finished")}>
          <p className="small muted" style={{ margin: 0 }}>
            {t("hw.streak")}
          </p>
          <button
            className="btn block"
            style={{ marginTop: 10 }}
            onClick={() => onOpen({ name: "review" })}
          >
            {t("hw.reviewWords")}
          </button>
        </Section>
      ) : (
        <Section title={t("hw.check")}>
          <p className="tiny muted" style={{ marginTop: 0 }}>
            {t("hw.checkHint")}
          </p>
          {questions.map((question, i) => (
            <QuestionCard
              key={i}
              question={question}
              index={i}
              chosen={answers[i]}
              onChoose={(choice) => choose(i, choice)}
            />
          ))}
          {complete ? (
            <div style={{ marginTop: 6 }}>
              <div className="h2">{t("hw.result", { n: correct, total })}</div>
              <p className="small muted">
                {missed > 0 ? t("hw.missed", { n: missed }) : t("hw.perfect")}
              </p>
              <p className="small muted">{t("hw.streak")}</p>
              <button
                className="btn block"
                onClick={() => {
                  markAssignmentDone(assignmentId, assignment.minutes);
                  onDone();
                }}
              >
                {t("hw.finish")}
              </button>
            </div>
          ) : null}
        </Section>
      )}
    </>
  );
}
