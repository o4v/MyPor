import { useState } from "react";
import { films, music, reading } from "../lib/content";
import { Section, SpeakButtons } from "../components/ui";

type Tab = "music" | "films" | "reading";

export default function LibraryView() {
  const [tab, setTab] = useState<Tab>("music");

  return (
    <>
      <div>
        <h1 className="h1">Bibliotecas</h1>
        <p className="muted small" style={{ margin: "4px 0 0" }}>
          Música, filmes e leitura para ouvir português de verdade.
        </p>
      </div>

      <div className="tabbar" role="tablist">
        {(
          [
            ["music", "Música"],
            ["films", "Filmes"],
            ["reading", "Leitura"],
          ] as [Tab, string][]
        ).map(([id, label]) => (
          <button key={id} role="tab" aria-selected={tab === id} onClick={() => setTab(id)}>
            {label}
          </button>
        ))}
      </div>

      {tab === "music" && (
        <>
          <Section title="Como usar">
            <p className="small" style={{ margin: 0 }}>
              {music.intro}
            </p>
          </Section>
          {music.tracks.map((track) => (
            <div key={track.id} className="card">
              <div className="row spread">
                <div>
                  <div className="pt-line">{track.song}</div>
                  <div className="small muted">
                    {track.artist}
                    {track.year ? ` · ${track.year}` : ""}
                  </div>
                </div>
                <span className="badge">{track.difficulty ?? "—"}</span>
              </div>
              <div className="row wrap" style={{ marginTop: 8, gap: 6 }}>
                {track.genre ? <span className="chip">{track.genre}</span> : null}
                {track.tempo ? <span className="chip">{track.tempo}</span> : null}
                {track.lyricComplexity ? <span className="chip">{track.lyricComplexity}</span> : null}
              </div>
              {track.focus ? <p className="small" style={{ margin: "8px 0 0" }}>{track.focus}</p> : null}
              {track.note ? <p className="tiny muted" style={{ margin: "4px 0 0" }}>{track.note}</p> : null}
              {track.contentNote ? (
                <p className="tiny" style={{ margin: "6px 0 0", color: "var(--accent)" }}>
                  {track.contentNote}
                </p>
              ) : null}
            </div>
          ))}
        </>
      )}

      {tab === "films" && (
        <>
          <Section title="Método de estudo">
            <ol className="small" style={{ margin: 0, paddingLeft: 18 }}>
              {films.method.map((step, i) => (
                <li key={i}>{step}</li>
              ))}
            </ol>
          </Section>
          {films.films.map((film) => (
            <div key={film.id} className="card">
              <div className="row spread">
                <div>
                  <div className="pt-line">{film.title}</div>
                  <div className="small muted">
                    {film.year}
                    {film.director ? ` · ${film.director}` : ""}
                  </div>
                </div>
                <span className="badge">{film.difficulty ?? "—"}</span>
              </div>
              <div className="row wrap" style={{ marginTop: 8, gap: 6 }}>
                {film.genre ? <span className="chip">{film.genre}</span> : null}
                {film.accent ? <span className="chip">{film.accent}</span> : null}
              </div>
              {film.note ? <p className="small" style={{ margin: "8px 0 0" }}>{film.note}</p> : null}
              {film.themes?.length ? (
                <p className="tiny muted" style={{ margin: "4px 0 0" }}>
                  Temas: {film.themes.join(", ")}
                </p>
              ) : null}
              {film.subtitles ? (
                <p className="tiny muted" style={{ margin: "4px 0 0" }}>
                  Legendas: {film.subtitles}
                </p>
              ) : null}
            </div>
          ))}
        </>
      )}

      {tab === "reading" && (
        <>
          <Section title="Como usar">
            <p className="small" style={{ margin: 0 }}>
              {reading.intro}
            </p>
          </Section>
          {reading.texts.map((text) => (
            <div key={text.id} className="card">
              <div className="row spread">
                <div>
                  <div className="pt-line">{text.title}</div>
                  <div className="tiny muted">
                    {text.level} · {text.kind}
                    {text.minutes ? ` · ${text.minutes} min` : ""}
                  </div>
                </div>
                <span className="badge">{text.mode}</span>
              </div>

              {text.pt ? (
                <>
                  <p className="small" style={{ margin: "10px 0 0", whiteSpace: "pre-wrap" }}>
                    {text.pt}
                  </p>
                  <div style={{ marginTop: 8 }}>
                    <SpeakButtons text={text.pt} />
                  </div>
                </>
              ) : (
                <p className="small muted" style={{ margin: "10px 0 0" }}>
                  Texto protegido por direitos autorais — leia na sua edição e use as notas abaixo.
                </p>
              )}

              {text.notes?.length ? (
                <ul className="tiny muted" style={{ margin: "8px 0 0", paddingLeft: 16 }}>
                  {text.notes.map((note, i) => (
                    <li key={i}>{note}</li>
                  ))}
                </ul>
              ) : null}

              {text.en ? (
                <details style={{ marginTop: 10 }}>
                  <summary className="small muted">Tradução</summary>
                  <p className="small muted" style={{ margin: "6px 0 0", whiteSpace: "pre-wrap" }}>
                    {text.en}
                  </p>
                </details>
              ) : null}

              {text.glossary?.length ? (
                <details style={{ marginTop: 8 }}>
                  <summary className="small muted">Glossário ({text.glossary.length})</summary>
                  <div style={{ marginTop: 6 }}>
                    {text.glossary.map((g, i) => (
                      <div key={i} className="small">
                        <strong>{g.pt}</strong> — {g.en}
                      </div>
                    ))}
                  </div>
                </details>
              ) : null}

              {text.questions?.length ? (
                <details style={{ marginTop: 8 }}>
                  <summary className="small muted">Perguntas ({text.questions.length})</summary>
                  <div style={{ marginTop: 6 }}>
                    {text.questions.map((q, i) => (
                      <div key={i} className="small">
                        <strong>{q.q}</strong>
                        {q.a ? <div className="tiny muted">{q.a}</div> : null}
                      </div>
                    ))}
                  </div>
                </details>
              ) : null}

              {text.source ? <p className="tiny muted" style={{ margin: "8px 0 0" }}>Fonte: {text.source}</p> : null}
              {text.rights ? <p className="tiny muted" style={{ margin: "2px 0 0" }}>{text.rights}</p> : null}
            </div>
          ))}
        </>
      )}
    </>
  );
}
