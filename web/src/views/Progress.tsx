import { useState } from "react";
import { getStage, stages, totalLessons, vocabulary } from "../lib/content";
import { completedLessons, setGoal, stats } from "../lib/progress";
import {
  brazilianVoices,
  currentVoiceName,
  getRate,
  hasBrazilianVoice,
  selectVoice,
  setRate,
  speak,
} from "../lib/tts";
import { Bar, Section, Stat } from "../components/ui";

export default function ProgressView({ onBack }: { onBack: () => void }) {
  const state = stats();
  const done = completedLessons();
  const total = totalLessons();
  const [goal, setGoalValue] = useState(state.goal);
  const [rate, setRateValue] = useState(getRate());
  const voices = brazilianVoices();

  return (
    <>
      <h1 className="h1">Progresso</h1>

      <div className="grid2">
        <Stat label="Sequência" value={`${state.streak} dias`} />
        <Stat label="Tempo de estudo" value={`${state.minutes} min`} />
        <Stat label="Lições concluídas" value={`${state.done}/${total}`} />
        <Stat label="Palavras no baralho" value={state.learned} />
      </div>

      <Section title="Por etapa">
        {stages.map((ref) => {
          const stage = getStage(ref);
          if (!stage?.lessons.length) return null;
          const complete = stage.lessons.filter((l) => done.has(l.id)).length;
          return (
            <div key={ref.id} style={{ marginBottom: 10 }}>
              <div className="row spread small">
                <span>
                  <span className="badge">{ref.level}</span> Etapa {ref.id} — {ref.title}
                </span>
                <span className="tiny muted mono">
                  {complete}/{stage.lessons.length}
                </span>
              </div>
              <div style={{ marginTop: 4 }}>
                <Bar value={complete} max={stage.lessons.length} />
              </div>
            </div>
          );
        })}
      </Section>

      <Section title="Meta diária">
        <div className="row spread small">
          <span>{goal} minutos</span>
          <span className="tiny muted">{vocabulary.length} palavras disponíveis</span>
        </div>
        <input
          type="range"
          min={5}
          max={60}
          step={5}
          value={goal}
          onChange={(e) => {
            const value = Number(e.target.value);
            setGoalValue(value);
            setGoal(value);
          }}
        />
      </Section>

      <Section title="Voz">
        <p className="small muted" style={{ marginTop: 0 }}>
          {hasBrazilianVoice()
            ? `Voz pt-BR em uso: ${currentVoiceName()}`
            : "Nenhuma voz pt-BR encontrada neste navegador."}
        </p>
        <div className="row spread small">
          <span>Velocidade</span>
          <span className="mono">{rate.toFixed(2)}x</span>
        </div>
        <input
          type="range"
          min={0.4}
          max={1.4}
          step={0.05}
          value={rate}
          onChange={(e) => {
            const value = Number(e.target.value);
            setRateValue(value);
            setRate(value);
          }}
        />
        {voices.length > 0 ? (
          <select
            className="btn ghost"
            style={{ width: "100%", marginTop: 8 }}
            defaultValue={voices[0]?.name}
            onChange={(e) => {
              const voice = voices.find((v) => v.name === e.target.value) ?? null;
              selectVoice(voice);
            }}
          >
            {voices.map((voice) => (
              <option key={voice.name} value={voice.name}>
                {voice.name} ({voice.lang})
              </option>
            ))}
          </select>
        ) : null}
        <button
          className="btn block"
          style={{ marginTop: 10 }}
          onClick={() => speak("Olá! Eu estou aprendendo português brasileiro.")}
        >
          Testar a voz
        </button>
      </Section>

      <button className="btn ghost block" onClick={onBack}>
        Voltar
      </button>
    </>
  );
}
