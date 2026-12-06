# Fala Brasil

Brazilian Portuguese (pt-BR) course app, A1 → C2. One curriculum dataset, two clients.

```
content/            shared curriculum — the single source of truth
  SCHEMA.md         block format used by both apps
  course.json       course meta + the 12 stages
  stages/*.json     lessons and exercises
  pronunciation.json, music.json, films.json, reading.json
android/            Kotlin + Jetpack Compose app (MVVM-ish, no content in code)
web/                Vite + React + TypeScript app
.github/workflows/  CI that assembles the debug APK on GitHub's runners
```

Both clients read the same JSON. The Android build copies `content/` into
`app/src/main/assets/content/` at build time, so there is exactly one place to edit
curriculum.

## Build the APK

The APK is built by GitHub Actions (`.github/workflows/android.yml`) — no Android SDK
needed locally.

1. Push this repository to GitHub (branch `main`).
2. Open the **Actions** tab → **Android APK** → the run for your push.
3. Download the `fala-brasil-debug-apk` artifact and install `app-debug.apk`
   (enable "install unknown apps" for your file manager or browser).

To build it by hand instead, with JDK 17 and the Android SDK installed:

```bash
cd android && gradle assembleDebug
# → android/app/build/outputs/apk/debug/app-debug.apk
```

## Run the web app

```bash
cd web
bun install
bun run dev     # http://127.0.0.1:5180
bun run build   # static build in web/dist
```

## Editing the curriculum

Read `content/SCHEMA.md`. A lesson is a list of typed blocks (`note`, `phrases`,
`vocab`, `grammar`, `sounds`, `minimalPairs`, `listen`, `speak`, `read`, `write`,
`quiz`, `checkpoint`). Adding a stage means adding a file and an entry in
`course.json` — no app code changes.

Vocabulary for the spaced-repetition deck is collected automatically from every
`vocab` block, so new words only need to be written once.

## Content status

- Stage 1 — complete (sounds, greetings, gender, articles, numbers, checkpoint).
- Stages 3–12 — written lessons with grammar, vocabulary, audio practice and quizzes.
- Stage 2 — outlined in `course.json`, lessons being written.
