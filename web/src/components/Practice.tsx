import { useState } from "react";
import { listen, recognitionSupported, SpeechError } from "../lib/speech";
import { compareWords, scoreOf, type WordMatch } from "../lib/match";
import { useT } from "../lib/i18n";
import { SpeakButtons } from "./ui";

type Phase = "idle" | "listening" | "done" | "error";

export function PracticeRow({
  pt,
  en,
  onResult,
}: {
  pt: string;
  en?: string;
  /** Called once per recognition result; true when most words matched. */
  onResult?: (ok: boolean) => void;
}) {
  const t = useT();
  const [phase, setPhase] = useState<Phase>("idle");
  const [heard, setHeard] = useState("");
  const [matches, setMatches] = useState<WordMatch[]>([]);
  const [message, setMessage] = useState("");

  if (!pt) return null;
  const supported = recognitionSupported();
  const score = scoreOf(matches);

  async function record() {
    setPhase("listening");
    setHeard("");
    setMatches([]);
    setMessage("");
    try {
      const text = await listen();
      if (!text) {
        setPhase("error");
        setMessage(t("lesson.nothingHeard"));
        return;
      }
      const heardMatches = compareWords(pt, text);
      setHeard(text);
      setMatches(heardMatches);
      setPhase("done");
      const spoken = scoreOf(heardMatches);
      onResult?.(spoken.total > 0 && spoken.matched / spoken.total >= 0.6);
    } catch (error) {
      setPhase("error");
      setMessage(error instanceof SpeechError ? error.message : t("lesson.recognitionFailed"));
    }
  }

  return (
    <div style={{ padding: "8px 0" }}>
      <div className="pt-line">{pt}</div>
      {en ? <div className="small muted">{en}</div> : null}

      <div className="row" style={{ marginTop: 6, gap: 6 }}>
        <SpeakButtons text={pt} />
        <button
          className={`btn small${phase === "listening" ? " live" : ""}`}
          onClick={record}
          disabled={!supported || phase === "listening"}
        >
          {phase === "listening" ? t("lesson.listening") : t("lesson.practice")}
        </button>
      </div>

      {phase === "listening" ? <div className="tiny muted">{t("lesson.sayWholePhrase")}</div> : null}

      {phase === "done" ? (
        <>
          <div className={`small ${score.matched === score.total && score.total > 0 ? "ok-text" : "miss-text"}`}>
            {score.matched === score.total && score.total > 0
              ? t("lesson.speakAllHeard")
              : t("lesson.speakMissing")}
          </div>
          <div className="practice-words">
            {matches.map((match, i) => (
              <span key={i} className={`word ${match.ok ? "ok" : "miss"}`}>
                {match.word}
              </span>
            ))}
          </div>
          <div className="tiny muted">
            {t("lesson.recognised", { matched: score.matched, total: score.total })} ·{" "}
            {t("lesson.heard", { text: heard })}
          </div>
        </>
      ) : null}

      {phase === "error" ? <div className="tiny muted">{message}</div> : null}
      {!supported ? <div className="tiny muted">{t("lesson.noSpeechBrowser")}</div> : null}
    </div>
  );
}
