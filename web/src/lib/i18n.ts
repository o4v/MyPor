import { useEffect, useState } from "react";
import strings from "../../../content/ui-strings.json";

/**
 * Interface language. The course is Portuguese; the *interface* starts in
 * English and only switches when the learner asks for it.
 */
export type Lang = "en" | "pt";

type Entry = { en: string; pt: string };

const table = strings as Record<string, Entry>;
const STORAGE_KEY = "fala-brasil:ui-lang";

function load(): Lang {
  try {
    return window.localStorage.getItem(STORAGE_KEY) === "pt" ? "pt" : "en";
  } catch {
    return "en";
  }
}

/** Keep the document language in step with the interface language. */
function applyDocumentLang(lang: Lang) {
  if (typeof document !== "undefined") {
    document.documentElement.lang = lang === "pt" ? "pt-BR" : "en";
  }
}

let current: Lang = typeof window === "undefined" ? "en" : load();
applyDocumentLang(current);
const listeners = new Set<() => void>();

export function getLang(): Lang {
  return current;
}

export function setLang(next: Lang) {
  if (next === current) return;
  current = next;
  applyDocumentLang(next);
  try {
    window.localStorage.setItem(STORAGE_KEY, next);
  } catch {
    /* private mode: the choice lasts for this session */
  }
  listeners.forEach((listener) => listener());
}

export function onLangChange(listener: () => void): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

/** Look up a UI string for the current language, with {name} interpolation. */
export function t(key: string, vars?: Record<string, string | number>): string {
  const entry = table[key];
  let text = entry ? entry[current] : key;
  if (vars) {
    for (const [name, value] of Object.entries(vars)) {
      text = text.split(`{${name}}`).join(String(value));
    }
  }
  return text;
}

/** Re-renders the calling component when the language changes. */
export function useT(): (key: string, vars?: Record<string, string | number>) => string {
  const [, bump] = useState(0);
  useEffect(() => onLangChange(() => bump((n) => n + 1)), []);
  return t;
}

export function useLang(): Lang {
  const [, bump] = useState(0);
  useEffect(() => onLangChange(() => bump((n) => n + 1)), []);
  return current;
}
