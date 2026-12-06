import { getStage, stages } from "../lib/content";
import { completedLessons } from "../lib/progress";
import { Bar } from "../components/ui";

export default function CourseMap({ onOpenStage }: { onOpenStage: (id: number) => void }) {
  const done = completedLessons();

  return (
    <>
      <div>
        <h1 className="h1">O curso</h1>
        <p className="muted small" style={{ margin: "4px 0 0" }}>
          12 etapas, de A1 a C2. Cada etapa termina em um checkpoint.
        </p>
      </div>

      {stages.map((ref) => {
        const stage = getStage(ref);
        const lessons = stage?.lessons ?? [];
        const complete = lessons.filter((l) => done.has(l.id)).length;
        return (
          <button
            key={ref.id}
            className="card tap"
            style={{ textAlign: "left", opacity: lessons.length ? 1 : 0.75 }}
            onClick={() => onOpenStage(ref.id)}
          >
            <div className="row spread">
              <span className="row" style={{ gap: 8 }}>
                <span className="badge">{ref.level}</span>
                <span className="h3">
                  {ref.id}. {ref.title}
                </span>
              </span>
              <span className="tiny muted mono">{lessons.length || "—"}</span>
            </div>
            <p className="small muted" style={{ margin: "6px 0 0" }}>
              {ref.blurb}
            </p>
            {lessons.length > 0 ? (
              <div style={{ marginTop: 10 }}>
                <Bar value={complete} max={lessons.length} />
                <div className="tiny muted" style={{ marginTop: 4 }}>
                  {complete} / {lessons.length} lições
                </div>
              </div>
            ) : (
              <div className="tiny muted" style={{ marginTop: 8 }}>
                Roteiro pronto — conteúdo em produção
              </div>
            )}
          </button>
        );
      })}
    </>
  );
}

export function StageView({
  stageId,
  onOpenLesson,
  onBack,
}: {
  stageId: number;
  onOpenLesson: (lessonId: string) => void;
  onBack: () => void;
}) {
  const ref = stages.find((s) => s.id === stageId);
  const stage = ref ? getStage(ref) : undefined;
  const done = completedLessons();

  if (!stage || !stage.lessons.length) {
    return (
      <>
        <h1 className="h1">{ref?.title ?? `Etapa ${stageId}`}</h1>
        <section className="card">
          <p className="small" style={{ margin: 0 }}>
            {ref?.goal ?? "Esta etapa está sendo escrita."}
          </p>
        </section>
        <button className="btn ghost block" onClick={onBack}>
          Voltar ao mapa
        </button>
      </>
    );
  }

  return (
    <>
      <div>
        <div className="row" style={{ gap: 8 }}>
          <span className="badge">{stage.level}</span>
          <h1 className="h1" style={{ fontSize: 22 }}>
            {stage.title}
          </h1>
        </div>
        <p className="muted small" style={{ margin: "6px 0 0" }}>
          {stage.goal}
        </p>
      </div>

      {stage.lessons.map((lesson) => {
        const complete = done.has(lesson.id);
        return (
          <button
            key={lesson.id}
            className="card tap"
            style={{ textAlign: "left" }}
            onClick={() => onOpenLesson(lesson.id)}
          >
            <div className="row spread">
              <div>
                <div className="pt-line">{lesson.title}</div>
                <div className="tiny muted">
                  {lesson.type} · {lesson.minutes} min · {lesson.blocks.length} blocos
                </div>
              </div>
              <span className="tiny" style={{ color: complete ? "var(--ok)" : "var(--muted)" }}>
                {complete ? "✓" : "○"}
              </span>
            </div>
          </button>
        );
      })}
    </>
  );
}
