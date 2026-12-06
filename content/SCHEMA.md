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
| `checkpoint` | `items: string[]` | what the learner must demonstrate |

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

## music.json / films.json / reading.json

Three flat lists plus small filter vocabularies. Every entry carries the rights note where relevant.
Keep original descriptive text; do not paste full copyrighted lyrics or film dialogue.
