/* Brazilian Portuguese speech through the Web Speech API (pt-BR). */

let preferred: SpeechSynthesisVoice | null = null;
let rate = 1;

export function speechSupported(): boolean {
  return typeof window !== "undefined" && "speechSynthesis" in window;
}

function ptVoices(): SpeechSynthesisVoice[] {
  if (!speechSupported()) return [];
  return window.speechSynthesis
    .getVoices()
    .filter((v) => v.lang?.toLowerCase().startsWith("pt"));
}

export function brazilianVoices(): SpeechSynthesisVoice[] {
  const all = ptVoices();
  const br = all.filter((v) => v.lang.toLowerCase().replace("_", "-") === "pt-br");
  return (br.length ? br : all).sort((a, b) => a.name.localeCompare(b.name));
}

export function hasBrazilianVoice(): boolean {
  return ptVoices().some((v) => v.lang.toLowerCase().replace("_", "-") === "pt-br");
}

/** Voices load asynchronously in most browsers. */
export function onVoicesChanged(cb: () => void): () => void {
  if (!speechSupported()) return () => {};
  window.speechSynthesis.addEventListener("voiceschanged", cb);
  return () => window.speechSynthesis.removeEventListener("voiceschanged", cb);
}

export function selectVoice(voice: SpeechSynthesisVoice | null) {
  preferred = voice;
}

export function currentVoiceName(): string {
  return preferred?.name ?? brazilianVoices()[0]?.name ?? "—";
}

export function setRate(value: number) {
  rate = Math.min(1.6, Math.max(0.4, value));
}

export function getRate(): number {
  return rate;
}

export function speak(text: string, slow = false) {
  if (!text || !speechSupported()) return;
  const synth = window.speechSynthesis;
  synth.cancel();
  const utterance = new SpeechSynthesisUtterance(text);
  const voice = preferred ?? brazilianVoices()[0] ?? null;
  if (voice) utterance.voice = voice;
  utterance.lang = voice?.lang ?? "pt-BR";
  utterance.rate = slow ? Math.max(0.3, rate * 0.6) : rate;
  utterance.pitch = 1;
  synth.speak(utterance);
}

export function stopSpeaking() {
  if (speechSupported()) window.speechSynthesis.cancel();
}
