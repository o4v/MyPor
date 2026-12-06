import { useState } from "react";
import { listen, recognitionSupported, SpeechError } from "../lib/speech";
import { compareWords, scoreOf, type WordMatch } from "../lib/match";
import { SpeakButtons } from "./ui";

type Phase = "idle" | "listening" | "done" | "error";

export function PracticeRow({ pt, en }: { pt: string; en?: string }) {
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
        setMessage("Não ouvi nada. Tente de novo mais perto do microfone.");
        return;
      }
      setHeard(text);
      setMatches(compareWords(pt, text));
      setPhase("done");
    } catch (error) {
      setPhase("error");
      setMessage(error instanceof SpeechError ? error.message : "Não foi possível reconhecer a fala.");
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
          {phase === "listening" ? "Ouvindo…" : "Praticar"}
        </button>
      </div>

      {phase === "listening" ? <div className="tiny muted">Fale a frase inteira.</div> : null}

      {phase === "done" ? (
        <>
          <div className="practice-words">
            {matches.map((match, i) => (
              <span key={i} className={`word ${match.ok ? "ok" : "miss"}`}>
                {match.word}
              </span>
            ))}
          </div>
          <div className="tiny muted">
            {score.matched} de {score.total} palavras reconhecidas · ouvi: “{heard}”
          </div>
        </>
      ) : null}

      {phase === "error" ? <div className="tiny muted">{message}</div> : null}
      {!supported ? (
        <div className="tiny muted">
          Este navegador não oferece reconhecimento de fala. Chrome ou Edge no computador funcionam; no celular, use
          o app Android.
        </div>
      ) : null}
    </div>
  );
}
