#!/usr/bin/env python3
"""
Generate Brazilian Portuguese audio for the course.

Every Portuguese string in content/ is collected, hashed to a stable key, and
synthesised to content/audio/<key>.wav. A manifest maps text -> clip so both
the web app and the Android app can look up a clip for any phrase and fall
back to device TTS when none exists.

    # what would be generated, without loading a model
    python tools/voice/generate.py --dry-run

    # a small batch (CPU is slow; start here)
    python tools/voice/generate.py --limit 20

    # the whole course (use a CUDA GPU)
    python tools/voice/generate.py

Run with the Python 3.12 environment that has qwen-tts installed:

    D:/voice/venv/Scripts/python.exe tools/voice/generate.py --limit 20
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import time
import unicodedata
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
CONTENT = ROOT / "content"
AUDIO_DIR = CONTENT / "audio"
MANIFEST = AUDIO_DIR / "manifest.json"

LANGUAGE = "Portuguese"
DEFAULT_MODEL = "Qwen/Qwen3-TTS-12Hz-0.6B-CustomVoice"
DEFAULT_SPEAKER = "Ryan"

# WAV is lossless but ~40x larger; the whole course as WAV would add roughly
# 130 MB to the APK, so ship OGG for the app and keep WAV for inspection.
FORMATS = {
    "wav": ("WAV", "PCM_16", "wav"),
    "ogg": ("OGG", "VORBIS", "ogg"),
}


# --- stable keys -----------------------------------------------------------

def normalize(text: str) -> str:
    return re.sub(r"\s+", " ", unicodedata.normalize("NFC", text)).strip()


def key_for(text: str) -> str:
    """FNV-1a 64 bit over UTF-8 — must match keyFor() in web/src/lib/audio.ts."""
    value = 0xCBF29CE484222325
    for byte in normalize(text).encode("utf-8"):
        value ^= byte
        value = (value * 0x100000001B3) & 0xFFFFFFFFFFFFFFFF
    return f"{value:016x}"


# --- collect speaking text -------------------------------------------------

def add_text(out: list[str], seen: set[str], value) -> None:
    if not isinstance(value, str):
        return
    text = normalize(value)
    if not text or not any(c.isalpha() for c in text):
        return
    if len(text) > 400:            # long passages belong in their own pass
        return
    key = key_for(text)
    if key in seen:
        return
    seen.add(key)
    out.append(text)


def collect() -> list[str]:
    out: list[str] = []
    seen: set[str] = set()

    course = json.loads((CONTENT / "course.json").read_text(encoding="utf-8"))
    for stage_ref in course.get("stages", []):
        path = CONTENT / stage_ref.get("file", "")
        if not path.exists():
            continue
        stage = json.loads(path.read_text(encoding="utf-8"))
        for lesson in stage.get("lessons", []):
            for lesson_block in lesson.get("blocks", []):
                block = lesson_block
                # Only Portuguese fields: a note's "text" is the English
                # explanation, and teaching the app to say that would be wrong.
                add_text(out, seen, block.get("pt"))
                for item in block.get("items") or []:
                    if isinstance(item, dict):
                        add_text(out, seen, item.get("pt"))
                        add_text(out, seen, item.get("word"))
                        add_text(out, seen, item.get("example"))
                    else:
                        add_text(out, seen, item)
                for pair in block.get("pairs") or []:
                    add_text(out, seen, pair.get("a"))
                    add_text(out, seen, pair.get("b"))
                for table_row in (block.get("table") or {}).get("rows", []):
                    for cell in table_row:
                        add_text(out, seen, cell)

    pron_path = CONTENT / "pronunciation.json"
    if pron_path.exists():
        pron = json.loads(pron_path.read_text(encoding="utf-8"))
        for section in pron.get("sections", []):
            for group in section.get("groups", []):
                for row in group.get("rows", []):
                    add_text(out, seen, row.get("word"))
                    add_text(out, seen, row.get("pt"))
        for pair in pron.get("minimalPairs", []):
            add_text(out, seen, pair.get("a"))
            add_text(out, seen, pair.get("b"))

    reading_path = CONTENT / "reading.json"
    if reading_path.exists():
        reading = json.loads(reading_path.read_text(encoding="utf-8"))
        for text in reading.get("texts", []):
            pt = text.get("pt") or ""
            if 0 < len(pt) <= 400:
                add_text(out, seen, pt)

    return out


# --- manifest --------------------------------------------------------------

def load_manifest() -> dict:
    if MANIFEST.exists():
        try:
            return json.loads(MANIFEST.read_text(encoding="utf-8"))
        except json.JSONDecodeError:
            pass
    return {"version": 1, "voice": "", "clips": {}}


def save_manifest(manifest: dict) -> None:
    AUDIO_DIR.mkdir(parents=True, exist_ok=True)
    MANIFEST.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")


# --- synthesis -------------------------------------------------------------

def load_model(model_id: str):
    import torch
    from qwen_tts import Qwen3TTSModel

    use_cuda = torch.cuda.is_available()
    device = "cuda:0" if use_cuda else "cpu"
    dtype = torch.bfloat16 if use_cuda else torch.float32
    print(f"loading {model_id} on {device} ({dtype})", flush=True)

    kwargs = {"device_map": device, "dtype": dtype}
    if use_cuda:
        kwargs["attn_implementation"] = "flash_attention_2"
    return Qwen3TTSModel.from_pretrained(model_id, **kwargs)


def synthesise(model, text: str, speaker: str, instruct: str | None):
    kwargs = {"text": text, "language": LANGUAGE, "speaker": speaker}
    if instruct:
        kwargs["instruct"] = instruct
    return model.generate_custom_voice(**kwargs)


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate pt-BR clips for Fala Brasil")
    parser.add_argument("--model", default=DEFAULT_MODEL)
    parser.add_argument("--speaker", default=DEFAULT_SPEAKER)
    parser.add_argument("--instruct", default="Speak clearly and warmly, at a natural pace.")
    parser.add_argument("--limit", type=int, default=0, help="stop after N new clips")
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--force", action="store_true", help="regenerate existing clips")
    parser.add_argument("--format", choices=sorted(FORMATS), default="wav",
                        help="wav for inspection, ogg to keep the APK small")
    parser.add_argument("--list", action="store_true", help="print the texts and exit")
    args = parser.parse_args()

    texts = collect()
    manifest = load_manifest()
    clips = manifest.setdefault("clips", {})
    sf_format, sf_subtype, extension = FORMATS[args.format]

    pending = [t for t in texts if args.force or key_for(t) not in clips]
    print(f"{len(texts)} unique strings, {len(texts) - len(pending)} already generated, {len(pending)} to do")

    if args.list or args.dry_run:
        for text in pending[: args.limit or len(pending)]:
            print(f"  {key_for(text)}  {text}")
        return 0

    if not pending:
        print("nothing to do")
        return 0

    if args.limit:
        pending = pending[: args.limit]

    import soundfile as sf

    model = load_model(args.model)
    manifest["voice"] = args.model
    AUDIO_DIR.mkdir(parents=True, exist_ok=True)

    started = time.time()
    for index, text in enumerate(pending, start=1):
        key = key_for(text)
        target = AUDIO_DIR / f"{key}.{extension}"
        t0 = time.time()
        try:
            wavs, sample_rate = synthesise(model, text, args.speaker, args.instruct)
            sf.write(target, wavs[0], sample_rate, format=sf_format, subtype=sf_subtype)
        except Exception as error:                      # keep going on a bad line
            print(f"[{index}/{len(pending)}] FAILED {text[:60]!r}: {error}", flush=True)
            continue

        clips[key] = {"file": f"audio/{key}.{extension}", "text": text}
        save_manifest(manifest)
        elapsed = time.time() - t0
        print(f"[{index}/{len(pending)}] {elapsed:5.1f}s  {text[:70]}", flush=True)

    total = time.time() - started
    print(f"done: {len(pending)} clips in {total / 60:.1f} min -> {MANIFEST}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
