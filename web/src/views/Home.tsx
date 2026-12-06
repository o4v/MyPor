import { assignments, course, getStage, stages, totalLessons, vocabulary } from "../lib/content";
import { completedLessons, isAssignmentDone, stats } from "../lib/progress";
import { hasBrazilianVoice } from "../lib/tts";
import { useT } from "../lib/i18n";
import { Bar, Section, Stat } from "../components/ui";
import type { Screen } from "../App";

function nextLesson(): { stageId: number; lessonId: string; title: string; stageTitle: string } | null {
  const done = completedLessons();
  for (const ref of stages) {
    const stage = getStage(ref);
    if (!stage) continue;
    for (const lesson of stage.lessons) {
      if (!done.has(lesson.id)) {
        return {
          stageId: stage.id,
          lessonId: lesson.id,
          title: lesson.title,
          stageTitle: stage.title,
        };
      }
    }
  }
  return null;
}

export default function Home({ onOpen }: { onOpen: (screen: Screen) => void }) {
  const t = useT();
  const state = stats();
  const total = totalLessons();
  const next = nextLesson();
  const homework = assignments.find((assignment) => !isAssignmentDone(assignment.id));

  return (
    <>
      <div>
        <h1 className="h1">{course.title}</h1>
        <p className="muted small" style={{ margin: "4px 0 0" }}>
          {course.subtitle}
        </p>
      </div>

      <div className="grid3">
        <Stat label={t("home.streak")} value={t("home.streakValue", { n: state.streak })} />
        <Stat label={t("home.minutes")} value={state.minutes} />
        <Stat label={t("home.words")} value={state.learned} />
      </div>

      <Section title={t("home.progress")}>
        <div className="row spread small">
          <span>{t("home.progressLine", { done: state.done, total })}</span>
          <span className="muted mono">{total ? Math.round((state.done / total) * 100) : 0}%</span>
        </div>
        <div style={{ marginTop: 8 }}>
          <Bar value={state.done} max={total} />
        </div>
        <p className="footer-note" style={{ marginTop: 10, marginBottom: 0 }}>
          {t("home.deckLine", { count: vocabulary.length, goal: state.goal })}
        </p>
      </Section>

      {next ? (
        <button
          className="card tap"
          style={{ textAlign: "left", border: "1px solid var(--line)" }}
          onClick={() => onOpen({ name: "lesson", stageId: next.stageId, lessonId: next.lessonId })}
        >
          <div className="row spread">
            <span className="badge soft">{t("home.continue")}</span>
            <span className="tiny muted">{t("course.stageFallback", { id: next.stageId })}</span>
          </div>
          <div className="h2" style={{ marginTop: 8 }}>
            {next.title}
          </div>
          <div className="small muted">{next.stageTitle}</div>
        </button>
      ) : (
        <Section title={t("home.allDone")}>
          <p className="small muted" style={{ margin: 0 }}>
            {t("home.allDoneBody")}
          </p>
        </Section>
      )}

      <Section title={t("hw.title")}>
        {homework ? (
          <>
            <div className="row spread">
              <div>
                <div className="pt-line">{homework.title}</div>
                <div className="small muted">{homework.by}</div>
              </div>
              <span className="badge">{t("hw.stage", { n: homework.stage })}</span>
            </div>
            <button
              className="btn block"
              style={{ marginTop: 10 }}
              onClick={() => onOpen({ name: "assignment", id: homework.id })}
            >
              {t("hw.start")}
            </button>
          </>
        ) : (
          <p className="small muted" style={{ margin: 0 }}>
            {t("hw.empty")}
          </p>
        )}
      </Section>

      <div className="grid2">
        <button className="btn ghost" onClick={() => onOpen({ name: "review" })}>
          {t("home.reviewWords")}
        </button>
        <button className="btn ghost" onClick={() => onOpen({ name: "progress" })}>
          {t("home.viewProgress")}
        </button>
      </div>

      {!hasBrazilianVoice() && (
        <Section title={t("home.noVoiceTitle")}>
          <p className="small" style={{ margin: 0 }}>
            {t("home.noVoiceBody")}
          </p>
        </Section>
      )}

      <Section title={t("home.howTo")}>
        <ul className="small" style={{ margin: 0, paddingLeft: 18 }}>
          <li>{t("home.howTo1")}</li>
          <li>{t("home.howTo2")}</li>
          <li>{t("home.howTo3")}</li>
        </ul>
      </Section>
    </>
  );
}
