// Copies generated curriculum audio into web/public so Vite serves it.
// Generated clips live in content/audio/ (shared with the Android app).
import { cp, mkdir, rm } from "node:fs/promises";
import { existsSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const source = join(here, "..", "..", "content", "audio");
const target = join(here, "..", "public", "audio");

if (!existsSync(source)) {
  console.log("[audio] no content/audio yet — skipping");
  process.exit(0);
}

await rm(target, { recursive: true, force: true });
await mkdir(target, { recursive: true });
await cp(source, target, { recursive: true, filter: (src) => !src.endsWith("manifest.json") });

console.log("[audio] synced content/audio -> web/public/audio");
