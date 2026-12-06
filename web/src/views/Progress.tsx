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
import { setLang, useLang, useT } from "../lib/i18n";
import { Bar, Section, Stat } from "../components/ui";

export default function ProgressView({ onBack }: { onBack: () => void }) {
  const t = useT();
  const lang = useLang();
  const state = stats();
  const done = completedLessons();
  const total = totalLessons();
  const [goal, setGoalValue] = useState(state.goal);
  const [rate, setRateValue] = useState(getRate());
  const voices = brazilianVoices();

  return (
    <>
      <h1 className="h1">{t("progress.title")}</h1>

      <div className="grid2">
        <Stat label={t("progress.streak")} value={t("home.streakValue", { n: state.streak })} />
        <Stat label={t("progress.time")} value={`${state.minutes} min`} />
        <Stat label={t("progress.lessonsDone")} value={`${state.done}/${total}`} />
        <Stat label={t("progress.deck")} value={state.learned} />
      </div>

      <Section title={t("settings.language")}>
        <div className="grid2">
          <button
            className={lang === "en" ? "btn" : "btn ghost"}
            aria-pressed={lang === "en"}
            onClick={() => setLang("en")}
          >
            {t("settings.english")}
          </button>
          <button
            className={lang === "pt" ? "btn" : "btn ghost"}
            aria-pressed={lang === "pt"}
            onClick={() => setLang("pt")}
          >
            {t("settings.portuguese")}
          </button>
        </div>
        <p className="footer-note" style={{ margin: "8px 0 0" }}>
          {t("settings.languageNote")}
        </p>
      </Section>

      <Section title={t("progress.byStage")}>
        {stages.map((ref) => {
          const stage = getStage(ref);
          if (!stage?.lessons.length) return null;
          const complete = stage.lessons.filter((l) => done.has(l.id)).length;
          return (
            <div key={ref.id} style={{ marginBottom: 10 }}>
              <div className="row spread small">
                <span>
                  <span className="badge">{ref.level}</span> {t("common.stage")} {ref.id} — {ref.title}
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

      <Section title={t("progress.dailyGoal")}>
        <div className="row spread small">
          <span>{t("progress.minutesValue", { n: goal })}</span>
          <span className="tiny muted">{t("progress.wordsAvailable", { n: vocabulary.length })}</span>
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

      <Section title={t("progress.voice")}>
        <p className="small muted" style={{ marginTop: 0 }}>
          {hasBrazilianVoice() ? t("progress.voiceInUse", { name: currentVoiceName() }) : t("progress.noVoice")}
        </p>
        <div className="row spread small">
          <span>{t("progress.speed")}</span>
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
          {t("progress.testVoice")}
        </button>
      </Section>

      <button className="btn ghost block" onClick={onBack}>
        {t("progress.back")}
      </button>
    </>
  );
}
