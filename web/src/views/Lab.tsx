import { pronunciation } from "../lib/content";
import { speak } from "../lib/tts";
import { Section, SpeakButtons } from "../components/ui";

export default function Lab() {
  return (
    <>
      <div>
        <h1 className="h1">Laboratório de sons</h1>
        <p className="muted small" style={{ margin: "4px 0 0" }}>
          {pronunciation.intro}
        </p>
      </div>

      {pronunciation.sections.map((section) => (
        <Section key={section.id} title={section.title}>
          <p className="small muted" style={{ marginTop: 0 }}>
            {section.blurb}
          </p>

          {section.groups.map((group, gi) => (
            <div key={gi} style={{ marginTop: gi === 0 ? 0 : 14 }}>
              <div className="tiny muted" style={{ fontWeight: 700, textTransform: "uppercase", letterSpacing: "0.04em" }}>
                {group.title}
              </div>
              <div className="divide" style={{ marginTop: 6 }}>
                {group.rows.map((row, ri) => {
                  const word = row.word || row.pt || "";
                  return (
                    <div key={ri} className="speak-row">
                      <div style={{ flex: 1 }}>
                        <div>
                          <span className="sound-word">{word}</span>
                          {row.label ? <span className="tiny muted"> · {row.label}</span> : null}
                        </div>
                        {row.ipa ? <div className="tiny muted mono">/{row.ipa}/</div> : null}
                        {row.tip ? <div className="tiny muted">{row.tip}</div> : null}
                      </div>
                      <SpeakButtons text={word} />
                    </div>
                  );
                })}
              </div>
            </div>
          ))}
        </Section>
      ))}

      <Section title="Pares mínimos">
        <p className="small muted" style={{ marginTop: 0 }}>
          Duas palavras que diferem em um único som. Ouça as duas em sequência e reproduza a
          diferença — é o exercício que mais rápido corrige a pronúncia.
        </p>
        <div className="divide">
          {pronunciation.minimalPairs.map((pair, i) => (
            <div key={i}>
              <div className="row">
                <button className="btn ghost small" onClick={() => speak(pair.a)}>
                  {pair.a}
                </button>
                <button className="btn ghost small" onClick={() => speak(pair.b)}>
                  {pair.b}
                </button>
              </div>
              {pair.hint ? <div className="tiny muted" style={{ marginTop: 4 }}>{pair.hint}</div> : null}
            </div>
          ))}
        </div>
      </Section>
    </>
  );
}
