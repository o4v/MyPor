import { course, getStage, stages, totalLessons, vocabulary } from "../lib/content";
import { completedLessons, stats } from "../lib/progress";
import { hasBrazilianVoice } from "../lib/tts";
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
  const state = stats();
  const total = totalLessons();
  const next = nextLesson();

  return (
    <>
      <div>
        <h1 className="h1">{course.title}</h1>
        <p className="muted small" style={{ margin: "4px 0 0" }}>
          {course.subtitle}
        </p>
      </div>

      <div className="grid3">
        <Stat label="Sequência" value={`${state.streak}d`} />
        <Stat label="Minutos" value={state.minutes} />
        <Stat label="Palavras" value={state.learned} />
      </div>

      <Section title="Seu progresso">
        <div className="row spread small">
          <span>
            {state.done} de {total} lições
          </span>
          <span className="muted mono">{total ? Math.round((state.done / total) * 100) : 0}%</span>
        </div>
        <div style={{ marginTop: 8 }}>
          <Bar value={state.done} max={total} />
        </div>
        <p className="footer-note" style={{ marginTop: 10, marginBottom: 0 }}>
          {vocabulary.length} palavras no baralho de revisão · meta de {state.goal} min por dia
        </p>
      </Section>

      {next ? (
        <button
          className="card tap"
          style={{ textAlign: "left", border: "1px solid var(--line)" }}
          onClick={() => onOpen({ name: "lesson", stageId: next.stageId, lessonId: next.lessonId })}
        >
          <div className="row spread">
            <span className="badge soft">Continuar</span>
            <span className="tiny muted">Etapa {next.stageId}</span>
          </div>
          <div className="h2" style={{ marginTop: 8 }}>
            {next.title}
          </div>
          <div className="small muted">{next.stageTitle}</div>
        </button>
      ) : (
        <Section title="Tudo em dia">
          <p className="small muted" style={{ margin: 0 }}>
            Você concluiu todas as lições disponíveis. As próximas etapas estão sendo escritas.
          </p>
        </Section>
      )}

      <div className="grid2">
        <button className="btn ghost" onClick={() => onOpen({ name: "review" })}>
          Revisar palavras
        </button>
        <button className="btn ghost" onClick={() => onOpen({ name: "progress" })}>
          Ver progresso
        </button>
      </div>

      {!hasBrazilianVoice() && (
        <Section title="Voz pt-BR não encontrada">
          <p className="small" style={{ margin: 0 }}>
            Este navegador não expôs nenhuma voz de português do Brasil. Instale uma voz em
            Configurações do sistema → Idioma e voz, ou use o Chrome, que traz vozes do Google.
          </p>
        </Section>
      )}

      <Section title="Como usar">
        <ul className="small" style={{ margin: 0, paddingLeft: 18 }}>
          <li>Toque em Ouvir para cada frase em português; use 0.6x quando um som parecer rápido.</li>
          <li>Faça a revisão todos os dias — é ela que move as palavras para a memória longa.</li>
          <li>Leia em voz alta. O curso é sobre produzir som, não só reconhecer texto.</li>
        </ul>
      </Section>
    </>
  );
}
