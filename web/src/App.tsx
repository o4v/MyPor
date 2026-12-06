import { useEffect, useState } from "react";
import Home from "./views/Home";
import CourseMap, { StageView } from "./views/Course";
import LessonView from "./views/Lesson";
import Review from "./views/Review";
import Lab from "./views/Lab";
import LibraryView from "./views/Library";
import ProgressView from "./views/Progress";
import { lessonById, stageById } from "./lib/content";
import { onVoicesChanged } from "./lib/tts";

export type Screen =
  | { name: "home" }
  | { name: "course" }
  | { name: "stage"; stageId: number }
  | { name: "lesson"; stageId: number; lessonId: string }
  | { name: "review" }
  | { name: "lab" }
  | { name: "library" }
  | { name: "progress" };

const TABS: { screen: Screen; label: string; icon: string }[] = [
  { screen: { name: "home" }, label: "Início", icon: "◆" },
  { screen: { name: "course" }, label: "Curso", icon: "▤" },
  { screen: { name: "review" }, label: "Revisar", icon: "↻" },
  { screen: { name: "lab" }, label: "Sons", icon: "◉" },
  { screen: { name: "library" }, label: "Extra", icon: "✦" },
];

function titleFor(screen: Screen): string {
  switch (screen.name) {
    case "stage": {
      const { ref } = stageById(screen.stageId);
      return ref ? `Etapa ${ref.id}` : "Etapa";
    }
    case "lesson": {
      const { lesson } = lessonById(screen.stageId, screen.lessonId);
      return lesson?.title ?? "Lição";
    }
    case "progress":
      return "Progresso";
    default:
      return "";
  }
}

export default function App() {
  const [stack, setStack] = useState<Screen[]>([{ name: "home" }]);
  // voices arrive asynchronously; a bump re-renders anything that reads them
  const [, setVoiceTick] = useState(0);

  useEffect(() => onVoicesChanged(() => setVoiceTick((n) => n + 1)), []);

  const current = stack[stack.length - 1];
  const push = (screen: Screen) => setStack((prev) => [...prev, screen]);
  const back = () => setStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : prev));
  const root = (screen: Screen) => setStack([screen]);

  useEffect(() => {
    window.scrollTo({ top: 0, behavior: "instant" as ScrollBehavior });
  }, [stack.length, current.name]);

  const nested = stack.length > 1;

  return (
    <div className="shell">
      <header className="header">
        {nested ? (
          <>
            <button className="btn ghost small" onClick={back} aria-label="Voltar">
              ←
            </button>
            <h1>{titleFor(current)}</h1>
          </>
        ) : (
          <div className="brand">
            <span className="brand-dot">FB</span>
            Fala Brasil
          </div>
        )}
      </header>

      <main className="main">
        {current.name === "home" && <Home onOpen={push} />}
        {current.name === "course" && (
          <CourseMap onOpenStage={(id) => push({ name: "stage", stageId: id })} />
        )}
        {current.name === "stage" && (
          <StageView
            stageId={current.stageId}
            onOpenLesson={(lessonId) => push({ name: "lesson", stageId: current.stageId, lessonId })}
            onBack={back}
          />
        )}
        {current.name === "lesson" && (
          <LessonView stageId={current.stageId} lessonId={current.lessonId} onDone={back} />
        )}
        {current.name === "review" && <Review />}
        {current.name === "lab" && <Lab />}
        {current.name === "library" && <LibraryView />}
        {current.name === "progress" && <ProgressView onBack={back} />}
      </main>

      {!nested && (
        <nav className="nav">
          <div className="nav-inner">
            {TABS.map((tab) => (
              <button
                key={tab.label}
                onClick={() => root(tab.screen)}
                aria-current={current.name === tab.screen.name ? "page" : undefined}
              >
                <span className="nav-icon">{tab.icon}</span>
                {tab.label}
              </button>
            ))}
          </div>
        </nav>
      )}
    </div>
  );
}
