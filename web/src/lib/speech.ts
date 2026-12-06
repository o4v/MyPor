/* Brazilian Portuguese microphone practice through the Web Speech API.
 *
 * The recogniser returns a transcript, not a pronunciation score. We compare
 * the words it heard with the words of the target phrase and show which ones
 * matched — that is honest: it measures whether the recogniser understood you,
 * not how good your accent is.
 */

type RecognitionLike = {
  lang: string;
  continuous: boolean;
  interimResults: boolean;
  maxAlternatives: number;
  start(): void;
  stop(): void;
  abort(): void;
  onresult: ((event: SpeechResultEvent) => void) | null;
  onerror: ((event: { error: string }) => void) | null;
  onend: (() => void) | null;
};

type SpeechResultEvent = {
  resultIndex: number;
  results: {
    length: number;
    [index: number]: { isFinal: boolean; [alt: number]: { transcript: string } };
  };
};

type RecognitionCtor = new () => RecognitionLike;

function recognitionCtor(): RecognitionCtor | null {
  if (typeof window === "undefined") return null;
  const scope = window as unknown as {
    SpeechRecognition?: RecognitionCtor;
    webkitSpeechRecognition?: RecognitionCtor;
  };
  return scope.SpeechRecognition ?? scope.webkitSpeechRecognition ?? null;
}

export function recognitionSupported(): boolean {
  return recognitionCtor() !== null;
}

export class SpeechError extends Error {}

function messageFor(code: string): string {
  switch (code) {
    case "not-allowed":
    case "service-not-allowed":
      return "Permissão do microfone negada. Autorize o microfone no navegador e tente de novo.";
    case "no-speech":
      return "Não ouvi nada. Tente de novo mais perto do microfone.";
    case "audio-capture":
      return "Nenhum microfone encontrado neste aparelho.";
    case "network":
      return "Este navegador reconhece fala pela internet e a conexão falhou.";
    default:
      return "Não foi possível reconhecer a fala.";
  }
}

/** Records one utterance in pt-BR and resolves with what was heard. */
export function listen(onInterim?: (text: string) => void): Promise<string> {
  const Ctor = recognitionCtor();
  if (!Ctor) return Promise.reject(new SpeechError("Este navegador não oferece reconhecimento de fala."));

  return new Promise((resolve, reject) => {
    const recogniser = new Ctor();
    recogniser.lang = "pt-BR";
    recogniser.continuous = false;
    recogniser.interimResults = true;
    recogniser.maxAlternatives = 1;

    let settled = false;
    const finish = (action: () => void) => {
      if (settled) return;
      settled = true;
      action();
    };

    recogniser.onresult = (event) => {
      let finalText = "";
      let interim = "";
      for (let i = event.resultIndex; i < event.results.length; i += 1) {
        const result = event.results[i];
        const text = result[0]?.transcript ?? "";
        if (result.isFinal) finalText += `${text} `;
        else interim += `${text} `;
      }
      if (interim.trim()) onInterim?.(interim.trim());
      if (finalText.trim()) finish(() => resolve(finalText.trim()));
    };

    recogniser.onerror = (event) => finish(() => reject(new SpeechError(messageFor(event.error))));
    recogniser.onend = () => finish(() => resolve(""));

    try {
      recogniser.start();
    } catch {
      finish(() => reject(new SpeechError("Não foi possível abrir o microfone.")));
    }
  });
}

export type WordMatch = { word: string; ok: boolean };

/** Accent- and punctuation-insensitive word list, used only for comparison. */
function tokens(text: string): string[] {
  return text
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .toLowerCase()
    .replace(/[^a-z0-9]+/g, " ")
    .trim()
    .split(/\s+/)
    .filter(Boolean);
}

/** The target words as written, without surrounding punctuation. */
function displayWords(text: string): string[] {
  return text
    .split(/\s+/)
    .map((word) => word.replace(/^[^\p{L}\p{N}]+|[^\p{L}\p{N}]+$/gu, ""))
    .filter(Boolean);
}

/**
 * Pairs each word of the target with whether the transcript contained it.
 * A word counts once, so repeating it in the transcript cannot cover for
 * a missing one.
 */
export function compareWords(target: string, heard: string): WordMatch[] {
  const remaining = new Map<string, number>();
  for (const token of tokens(heard)) {
    remaining.set(token, (remaining.get(token) ?? 0) + 1);
  }

  const words = displayWords(target);
  const tokensOfTarget = tokens(target);

  return words.map((word, index) => {
    const key = tokensOfTarget[index] ?? "";
    const left = remaining.get(key) ?? 0;
    if (left > 0) remaining.set(key, left - 1);
    return { word, ok: left > 0 };
  });
}

export function scoreOf(matches: WordMatch[]): { matched: number; total: number } {
  return { matched: matches.filter((match) => match.ok).length, total: matches.length };
}
