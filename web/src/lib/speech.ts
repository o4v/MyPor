/* Brazilian Portuguese microphone practice through the Web Speech API.
 *
 * The recogniser returns a transcript, not a pronunciation score; the word
 * comparison that turns it into feedback lives in ./match.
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
