# Voice pipeline

Course audio is generated **offline** into `content/audio/`, then shipped with
both apps. At runtime an app plays the cached clip for a phrase if it exists and
falls back to the device voice otherwise — so the app always speaks, and the
good audio is never a blocking dependency.

```
content/audio/
  manifest.json          { clips: { "<key>": { file, text } } }
  <key>.wav              one clip per unique Portuguese string
```

`key` is FNV-1a 64-bit over the normalised text (NFC, whitespace collapsed),
hex. The same function exists in `generate.py` and `web/src/lib/audio.ts`, so
lookups agree without a build step.

## Why Qwen3-TTS and not VibeVoice

| | Language support for Portuguese |
| --- | --- |
| **VibeVoice-1.5B / Large** (what the ComfyUI wrapper loads) | None. The model card states it is trained on English and Chinese only and that other languages "may be unintelligible or offensive". |
| **VibeVoice-Realtime-0.5B** | Lists Portuguese as experimental ("not extensively tested"). Not supported by that ComfyUI node. |
| **Qwen3-TTS** (this pipeline) | Portuguese is one of its ten supported languages. Apache 2.0, 0.6B ≈ 2.5 GB, 1.7B ≈ 4.5 GB. |

For a pronunciation course, the model has to say Brazilian Portuguese correctly;
fluent-sounding but wrong vowels would teach the wrong thing.

## Running it

```bash
# what needs generating
python tools/voice/generate.py --dry-run

# small batch; CPU works but is slow
python tools/voice/generate.py --limit 20 --speaker Ryan

# everything, on a CUDA machine
python tools/voice/generate.py
```

The script resumes: existing keys in the manifest are skipped, so you can stop
and restart freely, and the manifest is rewritten after every clip.

Model choice (`--model`):

| model | size | notes |
| --- | --- | --- |
| `Qwen/Qwen3-TTS-12Hz-0.6B-CustomVoice` | ~2.5 GB | default; nine built-in voices |
| `Qwen/Qwen3-TTS-12Hz-1.7B-CustomVoice` | ~4.5 GB | better quality, needs ~4 GB VRAM |
| `Qwen/Qwen3-TTS-12Hz-1.7B-VoiceDesign` | ~4.5 GB | invent a voice from a text description |

Voices: pick a speaker whose native language is closest to Portuguese for the
best prosody, and keep **one speaker for the whole course** so the learner is
not re-learning a voice every lesson. Use `--instruct` to slow the delivery:

```bash
python tools/voice/generate.py --speaker Ryan \
  --instruct "Speak slowly and clearly, like a patient teacher."
```

## Where the audio goes

- **Web**: `web/scripts/sync-audio.mjs` copies `content/audio/` into
  `web/public/audio/` before `dev` and `build`.
- **Android**: the Gradle `copyContent` task copies `content/` (including WAVs)
  into `app/src/main/assets/content/`, so clips ship inside the APK.

## Throughput note

On a 4-core 1.6 GHz laptop CPU, expect tens of seconds to a few minutes per
clip. The full course is a few thousand strings, so generate the core stages
locally and run the rest on a GPU box — the script is identical, only `--model`
and the hardware change.
