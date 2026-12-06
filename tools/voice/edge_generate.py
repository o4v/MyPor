#!/usr/bin/env python3
"""
Generate Brazilian Portuguese clips with edge-tts.

No API key, no GPU, no model download: edge-tts talks to Microsoft's neural
voices over the network and writes mp3. It is a complement to generate.py
(the local Qwen3-TTS path), and it writes the same manifest shape plus slow
variants:

    content/audio/<key>.mp3        normal pace
    content/audio/<key>-slow.mp3   slower, for the "Slow" button
    content/audio/manifest.json    { clips: {...}, slow: {...} }

    # how many clips the default scope would produce
    python tools/voice/edge_generate.py --dry-run

    # a quick smoke test
    python tools/voice/edge_generate.py --limit 5

    # the shipping run: short vocabulary and drill answers + slow words
    python tools/voice/edge_generate.py

Resumable: clips already in the manifest are skipped unless --force.
"""

from __future__ import annotations

import argparse
import asyncio
import json
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

import generate  # noqa: E402  (collect(), normalize(), key_for())

try:
    import edge_tts
except ImportError:  # pragma: no cover
    sys.exit("edge-tts is not installed: python -m pip install edge-tts")

ROOT = Path(__file__).resolve().parents[2]
AUDIO_DIR = ROOT / "content" / "audio"
MANIFEST = AUDIO_DIR / "manifest.json"

DEFAULT_VOICE = "pt-BR-FranciscaNeural"
SHORT_MAX_CHARS = 25
SLOW_RATE = "-30%"


def load_manifest() -> dict:
    if MANIFEST.exists():
        try:
            data = json.loads(MANIFEST.read_text(encoding="utf-8"))
            data.setdefault("clips", {})
            data.setdefault("slow", {})
            return data
        except json.JSONDecodeError:
            pass
    return {"version": 2, "voice": "", "clips": {}, "slow": {}}


def save_manifest(manifest: dict) -> None:
    AUDIO_DIR.mkdir(parents=True, exist_ok=True)
    MANIFEST.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")


def plan(tier: str, with_slow: bool) -> tuple[list[str], list[str]]:
    """Return (normal texts, slow texts). Slow is a subset: single words."""
    texts = generate.collect()
    normal = texts if tier == "all" else [t for t in texts if len(t) <= SHORT_MAX_CHARS]
    slow = [t for t in normal if " " not in t] if with_slow else []
    return normal, slow


async def synthesise(voice: str, text: str, target: Path, rate: str | None, sem: asyncio.Semaphore) -> None:
    async with sem:
        last: Exception | None = None
        for attempt in range(3):
            try:
                communicate = edge_tts.Communicate(text, voice, rate=rate) if rate else edge_tts.Communicate(text, voice)
                await communicate.save(str(target))
                if target.exists() and target.stat().st_size > 0:
                    return
                raise RuntimeError("empty clip")
            except Exception as error:  # network hiccups are normal; retry
                last = error
                await asyncio.sleep(0.8 * (attempt + 1))
        raise RuntimeError(f"failed after 3 attempts: {last}")


async def run(args) -> int:
    AUDIO_DIR.mkdir(parents=True, exist_ok=True)
    manifest = load_manifest()
    clips = manifest["clips"]
    slow = manifest["slow"]

    normal_texts, slow_texts = plan(args.tier, args.slow)
    todo_normal = [
        t for t in normal_texts
        if args.force or generate.key_for(t) not in clips
    ]
    todo_slow = [
        t for t in slow_texts
        if args.force or generate.key_for(t) not in slow
    ]

    print(
        f"{len(normal_texts)} short strings, {len(slow_texts)} slow words | "
        f"{len(todo_normal)} normal + {len(todo_slow)} slow to generate",
        flush=True,
    )
    if args.dry_run:
        est = (len(todo_normal) * 0.011) + (len(todo_slow) * 0.012)
        print(f"estimated output: ~{est:.1f} MB")
        return 0

    if args.limit:
        todo_normal = todo_normal[: args.limit]
        todo_slow = todo_slow[: args.limit]

    sem = asyncio.Semaphore(args.concurrency)
    started = time.time()
    done = 0
    failed: list[str] = []

    async def one(text: str, is_slow: bool) -> None:
        nonlocal done
        key = generate.key_for(text)
        name = f"{key}-slow.mp3" if is_slow else f"{key}.mp3"
        target = AUDIO_DIR / name
        try:
            await synthesise(args.voice, text, target, SLOW_RATE if is_slow else args.rate, sem)
        except Exception as error:
            failed.append(f"{text}: {error}")
            print(f"FAIL {text[:60]!r}: {error}", flush=True)
            return
        (slow if is_slow else clips)[key] = {"file": f"audio/{name}", "text": text}
        done += 1
        if done % 25 == 0:
            save_manifest(manifest)
            elapsed = time.time() - started
            rate = done / elapsed if elapsed else 0
            print(f"[{done}] {rate:.1f}/s  {text[:50]}", flush=True)

    await asyncio.gather(
        *(one(t, False) for t in todo_normal),
        *(one(t, True) for t in todo_slow),
    )

    manifest["version"] = 2
    manifest["voice"] = args.voice
    manifest["generated_at"] = time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
    save_manifest(manifest)

    total_bytes = sum(f.stat().st_size for f in AUDIO_DIR.glob("*.mp3"))
    print(
        f"done in {(time.time() - started) / 60:.1f} min: {done} clips, "
        f"{len(failed)} failed, {total_bytes / 1024 / 1024:.1f} MB on disk",
        flush=True,
    )
    return 0 if not failed else 1


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate pt-BR clips with edge-tts")
    parser.add_argument("--voice", default=DEFAULT_VOICE)
    parser.add_argument("--tier", choices=("short", "all"), default="short")
    parser.add_argument("--slow", dest="slow", action="store_true", default=True,
                        help="also generate slow variants of single words (default)")
    parser.add_argument("--no-slow", dest="slow", action="store_false")
    parser.add_argument("--rate", default=None, help="edge-tts rate for normal clips, e.g. '-10%%'")
    parser.add_argument("--limit", type=int, default=0)
    parser.add_argument("--concurrency", type=int, default=8)
    parser.add_argument("--force", action="store_true")
    parser.add_argument("--dry-run", action="store_true")
    return asyncio.run(run(parser.parse_args()))


if __name__ == "__main__":
    sys.exit(main())
