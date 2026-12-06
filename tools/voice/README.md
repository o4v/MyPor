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

## Where to run it

Not on a low-power laptop. The full set is 3,219 clips; on a 4-core 1.6 GHz CPU
that is days of compute, and the model alone is a 2.5 GB download. A GPU host
does it in roughly an hour or two. A free Colab notebook is enough:

```bash
apt-get -y install sox                 # qwen-tts depends on the SoX binary
git clone https://github.com/o4v/MyPor && cd MyPor
pip install -q qwen-tts                # pinned transformers==4.57.3
export HF_HOME=/content/hf

python tools/voice/generate.py --model Qwen/Qwen3-TTS-12Hz-1.7B-CustomVoice \
  --speaker Ryan --format ogg

git add content/audio && git commit -m "Add generated pt-BR narration" && git push
git push
```

The clips are then committed alongside the curriculum: the web app copies them
into `public/audio` on the next `bun run dev`/`bun run build`, and the Android
CI run rebuilds the APK with them in assets. Nothing else changes.

### Format

`--format wav` (default) is lossless and convenient to inspect;
`--format ogg` is about a tenth the size and is what you want for the APK.
Both apps read the file name from the manifest, so they follow whatever you
choose.

### Notes on the package

- `qwen-tts` hard-pins `transformers==4.57.3` and `accelerate==1.12.0`, so give
  it its own environment.
- It needs the system SoX binary (`apt-get install sox`); without it the import
  warns "SoX could not be found".
- Its licence is Apache-2.0 and the weights are downloaded from Hugging Face on
  first use.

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
