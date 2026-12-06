import manifest from "../../../content/audio/manifest.json";
import { speak } from "./tts";

type Clip = { file: string; text: string };
type Manifest = { clips?: Record<string, Clip>; slow?: Record<string, Clip> };

const data = manifest as Manifest;
const clips: Record<string, Clip> = data.clips ?? {};
const slowClips: Record<string, Clip> = data.slow ?? {};

/** FNV-1a 64-bit — must match key_for() in tools/voice/edge_generate.py. */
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

export function clipUrl(text: string, slow = false): string | null {
  if (!text) return null;
  const key = keyFor(text);
  // A slow request only uses a slow clip; falling back to the normal one
  // would teach the wrong pace, so the caller drops to device TTS instead.
  const clip = slow ? slowClips[key] : clips[key];
  if (!clip) return null;
  return `/audio/${clip.file.split("/").pop()}`;
}

export function clipCount(): number {
  return Object.keys(clips).length;
}

let current: HTMLAudioElement | null = null;

/** Play a generated clip. Returns false when there is none, so callers can fall back. */
export function playClip(text: string, slow = false): boolean {
  const url = clipUrl(text, slow);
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
  if (playClip(text, slow)) return;
  speak(text, slow);
}
