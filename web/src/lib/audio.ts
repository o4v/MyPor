import manifest from "../../../content/audio/manifest.json";
import { speak } from "./tts";

type Clip = { file: string; text: string };

const clips: Record<string, Clip> = (manifest as { clips?: Record<string, Clip> }).clips ?? {};

/** FNV-1a 64-bit — must match key_for() in tools/voice/generate.py. */
export function keyFor(text: string): string {
  const normalised = text.normalize("NFC").replace(/\s+/g, " ").trim();
  let hash = 0xcbf29ce484222325n;
  const bytes = new TextEncoder().encode(normalised);
  for (const byte of bytes) {
    hash ^= BigInt(byte);
    hash = (hash * 0x100000001b3n) & 0xffffffffffffffffn;
  }
  return hash.toString(16).padStart(16, "0");
}

export function clipUrl(text: string): string | null {
  if (!text) return null;
  const clip = clips[keyFor(text)];
  if (!clip) return null;
  // The manifest owns the file name; clips may be .wav or .ogg.
  return `/audio/${clip.file.split("/").pop()}`;
}

export function clipCount(): number {
  return Object.keys(clips).length;
}

let current: HTMLAudioElement | null = null;

/** Play a generated clip. Returns false when there is none, so callers can fall back. */
export function playClip(text: string): boolean {
  const url = clipUrl(text);
  if (!url) return false;
  if (current) {
    current.pause();
    current = null;
  }
  const audio = new Audio(url);
  current = audio;
  void audio.play().catch(() => {
    /* autoplay may be blocked; the button that triggered this counts as a gesture */
  });
  return true;
}

/** Clip if available, device voice otherwise. */
export function say(text: string, slow = false) {
  if (!slow && playClip(text)) return;
  speak(text, slow);
}
