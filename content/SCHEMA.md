# Content schema — Fala Brasil

Every screen in both the web app and the Android app is rendered from these JSON files.
Nothing about the curriculum is hardcoded in UI code.

```
content/
  SCHEMA.md            this file
  course.json          course meta + the 12 stages index
  stages/stage-01.json … stage-12.json
  pronunciation.json   pronunciation laboratory (alphabet, vowels, consonants, pairs)
  vocabulary.json      extra standalone vocabulary decks (optional)
  reading.json         reading library
  music.json           music library
  films.json           film library
```

Course content is **Brazilian Portuguese (pt-BR)**. Glosses are English.

## course.json

```jsonc
{
  "title": "Fala Brasil",
  "subtitle": "Brazilian Portuguese from A1 to C2",
  "levels": [
    { "id": "A1", "name": "Beginner", "stages": [1, 2], "blurb": "…" },
    …
  ],
  "stages": [
    {
      "id": 1,
      "level": "A1",
      "title": "The sounds of Portuguese",
      "blurb": "one sentence shown on the course map",
      "goal": "what the learner can do at the end",
      "file": "stages/stage-01.json",
      "lessons": 12,            // informational only; the stage file is authoritative
      "status": "ready" | "outline"
    }
  ]
}
```

## stages/stage-XX.json

```jsonc
{
  "id": 1,
  "level": "A1",
  "title": "The sounds of Portuguese",
  "goal": "…",
  "lessons": [
    {
      "id": "s1-l1",              // stable id, used for progress
      "title": "Olá! Tudo bem?",
      "type": "lesson" | "pronunciation" | "grammar" | "listening" | "speaking"
            | "reading" | "writing" | "review" | "checkpoint",
      "minutes": 12,
      "objectives": ["…"],
      "blocks": [ …Block ]
    }
  ]
}
```

## Block types

All blocks are `{ "type": "...", ... }`. Rendered top to bottom.

| type | fields | purpose |
| --- | --- | --- |
| `note` | `title?`, `text` | short explanation / cultural note |
| `phrases` | `title?`, `items: {pt, en, note?}[]` | tap-to-play sentences |
| `vocab` | `title?`, `items: {pt, en, pos?, gender?("m"\|"f"), example?, exampleEn?, note?}[]` | vocabulary; **every vocab block automatically feeds the SRS deck** |
| `grammar` | `id`, `title`, `explain`, `table?: {head[], rows[][]}`, `examples?: {pt,en}[]`, `mistakes?: {wrong,right,why}[]` | grammar reference; scraped into the Grammar screen by `id` |
| `sounds` | `title?`, `note?`, `items: {label, word, ipa?, tip?}[]` | pronunciation drill rows |
| `minimalPairs` | `title?`, `pairs: {a,b,hint?}[]` | contrast practice |
| `listen` | `title?`, `items: {pt,en}[]` | audio hidden until reveal |
| `speak` | `title?`, `items: {pt,en}[]` | record + speech recognition |
| `read` | `title`, `pt`, `en`, `glossary?: {pt,en}[]`, `questions?: {q,a}[]` | reading passage |
| `write` | `prompt`, `hint?`, `minWords?` | free-writing task saved locally |
| `quiz` | `title?`, `questions: {q, choices[], answer, why?}[]` | multiple choice, `answer` is an index |
| `fill` | `title?`, `items: {pt (with ___), en?, answer, answers?, choices?, note?}[]` | fill in the blank; with `choices` it becomes a cloze MCQ |
| `translate` | `title?`, `items: {pt, en, direction?}` where direction is `pt-en` (default) or `en-pt` | typed translation, checked word by word |
| `checkpoint` | `items: string[]` | what the learner must demonstrate |

### Exercise blocks

`fill` and `translate` are the hands-on drills. Both store their rows in
`items`, so they reuse the same item parser as vocab and phrases.

```jsonc
{
  "type": "fill",
  "title": "Complete com ser ou estar",
  "items": [
    { "pt": "Eu ___ americano, mas hoje eu ___ no Brasil.", "en": "I am American, but today I am in Brazil.",
      "answer": "sou", "note": "Nationality takes ser." },
    { "pt": "Ela ___ cansada hoje.", "en": "She is tired today.",
      "answer": "está", "choices": ["é", "está", "tem"] }
  ]
}

{
  "type": "translate",
  "title": "Traduza",
  "items": [
    { "pt": "Eu tenho dois irmãos.", "en": "I have two brothers.", "direction": "en-pt" },
    { "pt": "A gente mora perto do centro.", "en": "We live near the centre.", "direction": "pt-en" }
  ]
}
```

One blank per item, written as three underscores. `answer` is required;
`answers` lists acceptable alternatives. Checking ignores case, accents and
punctuation, and translation is graded by how many expected words appear — it
reports which words were missing instead of pretending to be a score.

## pronunciation.json

```jsonc
{
  "sections": [
    {
      "id": "alphabet",
      "title": "O alfabeto",
      "blurb": "…",
      "groups": [
        { "title": "Vogais", "rows": [ { "label": "a", "word": "água", "ipa": "a", "tip": "…" } ] }
      ]
    }
  ],
  "minimalPairs": [ { "a": "avó", "b": "avô", "hint": "grandmother / grandfather — o is open then closed" } ]
}
```

## audio/manifest.json

Generated audio, shared by both apps. Keys are FNV-1a 64-bit hashes of the
normalised text (`key_for()` in tools/voice/edge_generate.py, `keyFor()` in
web/src/lib/audio.ts, `Content.keyFor` on Android — they must stay identical).

```jsonc
{
  "version": 2,
  "voice": "pt-BR-FranciscaNeural",
  "clips": { "170d68b47383e6ca": { "file": "audio/170d68b47383e6ca.mp3", "text": "olá" } },
  "slow":  { "170d68b47383e6ca": { "file": "audio/170d68b47383e6ca-slow.mp3", "text": "olá" } }
}
```

`clips` is the normal pace; `slow` holds slower variants of single words for
the Slow button. A slow request only uses a slow clip — playing a normal clip
at the wrong pace is worse than letting the device voice slow down. Regenerate
with `python tools/voice/edge_generate.py` (resumable) or the GPU path in
tools/voice/generate.py. `web/scripts/sync-audio.mjs` copies the mp3s into
web/public/audio on dev and build; Gradle's `copyContent` ships them in assets.

## music.json / films.json / reading.json

Three flat lists plus small filter vocabularies. Every entry carries the rights note where relevant.
Keep original descriptive text; do not paste full copyrighted lyrics or film dialogue.
