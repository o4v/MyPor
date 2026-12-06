import { useState } from "react";
import { compareWords, sameText, scoreOf } from "../lib/match";
import { Section } from "./ui";
import type { Block, Item } from "../lib/types";

function itemsOf(value: Item[] | string[] | undefined): Item[] {
  if (!value) return [];
  return value.map((entry) => (typeof entry === "string" ? { pt: entry } : entry));
}

function splitBlank(text: string): [string, string] {
  const index = text.indexOf("___");
  if (index < 0) return [text, ""];
  return [text.slice(0, index).trimEnd(), text.slice(index + 3).trimStart()];
}

export function Fill({ block }: { block: Block }) {
  const items = itemsOf(block.items);
  const [values, setValues] = useState<Record<number, string>>({});
  const [checked, setChecked] = useState<Record<number, boolean>>({});

  return (
    <Section title={block.title ?? "Complete as frases"}>
      <div className="divide">
        {items.map((item, i) => {
          const value = values[i] ?? "";
          const isChecked = checked[i] === true;
          const accepted = [item.answer ?? "", ...(item.answers ?? [])].filter(Boolean);
          const correct = isChecked && accepted.some((answer) => sameText(answer, value));
          const choices = item.choices ?? [];
          const [before, after] = splitBlank(item.pt ?? "");

          return (
            <div key={i} style={{ padding: "10px 0" }}>
              <div className="pt-line">
                {before}{" "}
                {choices.length > 0 ? (
                  <span className="blank">{value || "___"}</span>
                ) : (
                  <input
                    className="blank-input"
                    value={value}
                    disabled={isChecked}
                    placeholder="___"
                    onChange={(event) => setValues({ ...values, [i]: event.target.value })}
                  />
                )}{" "}
                {after}
              </div>
              {item.en ? <div className="tiny muted">{item.en}</div> : null}

              {choices.length > 0 ? (
                <div className="row" style={{ gap: 6, marginTop: 6, flexWrap: "wrap" }}>
                  {choices.map((choice) => (
                    <button
                      key={choice}
                      className={`btn small${isChecked && sameText(choice, item.answer ?? "") ? " correct" : ""}`}
                      disabled={isChecked}
                      onClick={() => setValues({ ...values, [i]: choice })}
                    >
                      {choice}
                    </button>
                  ))}
                </div>
              ) : null}

              <div className="row" style={{ gap: 8, marginTop: 6, alignItems: "center" }}>
                <button
                  className="btn small"
                  disabled={isChecked || !value.trim()}
                  onClick={() => setChecked({ ...checked, [i]: true })}
                >
                  Conferir
                </button>
                {isChecked ? (
                  <span className={`tiny ${correct ? "ok-text" : "miss-text"}`}>
                    {correct ? "Certo!" : `Resposta: ${item.answer}`}
                  </span>
                ) : null}
              </div>
              {item.note ? <div className="tiny muted">{item.note}</div> : null}
            </div>
          );
        })}
      </div>
    </Section>
  );
}

export function Translate({ block }: { block: Block }) {
  const items = itemsOf(block.items);
  const [drafts, setDrafts] = useState<Record<number, string>>({});
  const [checked, setChecked] = useState<Record<number, boolean>>({});

  return (
    <Section title={block.title ?? "Traduza"}>
      <div className="divide">
        {items.map((item, i) => {
          const toPortuguese = item.direction === "en-pt";
          const prompt = toPortuguese ? item.en : item.pt;
          const expected = toPortuguese ? item.pt : item.en;
          const draft = drafts[i] ?? "";
          const isChecked = checked[i] === true;
          const matches = isChecked ? compareWords(expected ?? "", draft) : [];
          const score = scoreOf(matches);

          return (
            <div key={i} style={{ padding: "10px 0" }}>
              <div className="tiny muted">{toPortuguese ? "Traduza para o português" : "Traduza para o inglês"}</div>
              <div className="pt-line">{prompt}</div>
              <textarea
                rows={2}
                value={draft}
                disabled={isChecked}
                placeholder={toPortuguese ? "Escreva em português…" : "Write in English…"}
                onChange={(event) => setDrafts({ ...drafts, [i]: event.target.value })}
              />
              <div className="row" style={{ gap: 6, marginTop: 6 }}>
                <button
                  className="btn small"
                  disabled={isChecked || !draft.trim()}
                  onClick={() => setChecked({ ...checked, [i]: true })}
                >
                  Conferir
                </button>
                <button
                  className="btn ghost small"
                  onClick={() => {
                    setDrafts({ ...drafts, [i]: expected ?? "" });
                    setChecked({ ...checked, [i]: true });
                  }}
                >
                  Ver resposta
                </button>
              </div>
              {isChecked ? (
                <>
                  <div className="practice-words">
                    {matches.map((match, j) => (
                      <span key={j} className={`word ${match.ok ? "ok" : "miss"}`}>
                        {match.word}
                      </span>
                    ))}
                  </div>
                  <div className="tiny muted">
                    {score.matched} de {score.total} palavras esperadas · resposta: “{expected}”
                  </div>
                </>
              ) : null}
            </div>
          );
        })}
      </div>
    </Section>
  );
}
