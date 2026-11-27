# BeAst — Android APK

**BeAst** (the Psychological Assistant App, renamed) for Guruvu garu — Realme Narzo 80 Pro, Android 16.

App name: **BeAst** — "Be" + "st" in gold, the capital "A" in glowing steel.
Package: `com.njkworkz.beast` · Version **1.2** (versionCode 2) · Debug APK.

> **Same package as v1.1 — upgrades over it, no uninstall needed.** (Only
> the very old v1.0 "Psychology Assistant", package
> `com.njkworkz.psychassistant`, was a different package — uninstall that one
> first if it is still on the phone.)

## What is new in v1.2 (2026-11-27)
- **Top safe-area fix:** the header (BeAst logo + language buttons) no longer overlaps the phone status bar / notch — sticky header and main content both start below `env(safe-area-inset-top)`, `theme-color #0a0a0b`, `viewport-fit=cover`.
- **Real native voice (Talk Live actually talks now):** a local Capacitor plugin `@njkworkz/beast-voice` (`plugins/beast-voice/`) wires Android TextToSpeech (answers spoken aloud) and SpeechRecognizer (Listen button with mic permission) into the app. Web Speech does not work in Android WebView, so the plugin is the voice — if TTS/STT is unavailable on a device, the app says so plainly instead of silently showing text.
- **Free AI in the APK (backend, no key from the user):** Talk, Ask, Analyse, lessons and Control plans call the free BeAst AI backend (Google Gemini `gemini-2.0-flash`, free tier) via `backend/worker.js` (Cloudflare Worker). The Gemini key lives server-side as a Cloudflare secret — never in the APK or the repo, and the user never types a key. The APK reads the backend URL from `backend-config.json` in this repo (cached on the phone). Until the backend is deployed, the card shows "backend not set up yet" and the full offline Beast engine works. See `backend/DEPLOY.md`.
- **Multitasking fix:** "confused over multi tasking" now maps to Scattered Mind (ADHD-style overwhelm), not Procrastination — pattern matching is scored now (most + longest key wins) instead of first-match, and the generic key "task" was removed from Procrastination.

## What is in the APK (v1.2 — fresh from the live BeAst web app, 2026-11-27)
- Home hero — **BeAst**, short line: "Any behaviour. Any situation. I tear it apart and hand you the exact steps. No sugar-coating. No excuses." Hero carries **Talk Live** only.
- **Talk Live** — speak (mic where the browser offers it) or type; the Beast answers aloud (voice) + text from the built-in library. Crisis words switch the tough voice off and route to Tele MANAS 14416.
- Courses tab — **18 subjects / 73 topics** (degree + masters), including Problem Solving & Decision Science and Forensic & Criminal Psychology; Beast lessons with key points, example and check question.
- Analyse tab — Behaviour Analyser, 6 lenses, patterns with confidence, alternatives, scripts, 7-day plan; Ask the Beast; saves to My Analyses on the phone.
- Library tab — 28 landmark theories, 12 classic experiments, 28 therapy techniques, 12 behaviour patterns, **17 free PDF books/papers** (public domain / Creative Commons — James, Freud, Jung, Skinner, Pavlov, Sun Tzu, OpenStax Psychology 2e and more, each with a real link to its free source).
- Control tab — Problem Solving (6-step solver), Crime Solving (forensic thinking, education only), Anxiety control (4-7-8 breathing timer, grounding 5-4-3-2-1), ADHD control (25-min focus blocks), calm-in-any-situation protocol.
- Tests — 10 questions drawn from the **38-question** bank, scores saved on the phone.
- Support — Tele MANAS **14416** first, plus KIRAN, Vandrevala, iCall, AASRA.
- Language — English / Telugu Roman / Telugu script UI.
- The Beast teaches. It never diagnoses. Crisis content switches the tough voice off and routes to Tele MANAS 14416.

## Cloud Muse AI — how the AI works in this APK (read this)
The full Cloud Muse AI (unlimited live classes, deep analysis with live sources) runs in the Muse web app (slug `psychological-assistant-app`, named BeAst) — a fullstack artifact with server AI actions, no public URL and no public Muse API. It cannot run inside a standalone APK directly, and no Muse API key exists to call. So this APK is built the honest way:
- Everything above runs on the phone from the built-in library (same counts as the web app).
- The home page has a **Cloud Muse AI** panel: it checks internet, and explains how to open the real Cloud Muse AI — open the Muse app on the phone → BeAst app → same account. That is where the full AI lives.
- No Firebase is used. No data leaves the phone except when the user opens the Muse web app themselves.

## Build (free, GitHub Actions)
Repo: **bakenekowild-oss/beAst_Psy** — see `PUSH_TO_GITHUB.md` for the exact push steps.
Repo > Actions > Build APK > Run workflow → download `beast-app-debug-apk` → install `app-debug.apk`.
Package: `com.njkworkz.beast` · Version 1.2 · Debug APK.

## Rebuilding locally (VM notes, 2026-11-27)
Local Gradle build needs these fixes that are NOT in the stock template:
1. **Use the workspace Gradle home:** `GRADLE_USER_HOME=$HOME/workspace/.gradle` — that cache (metadata-2.107) holds AGP 8.7.2 / google-services 4.4.2. The default `~/.gradle` cache is a stale VM-image cache (metadata-2.106, only AGP 8.2.1) and offline builds fail against it. Do NOT downgrade AGP to 8.2.1 to match the stale cache.
2. **No daemon, no network:** the sandbox mangles Java TCP (Gradle daemon handshake fails; Gradle's HTTP client gets "The server failed to respond with a valid HTTP response" through the proxy, while curl works). Build offline, in-process: `~/workspace/gradle-8.11.1/bin/gradle --offline --no-daemon assembleDebug` with `JAVA_HOME=/home/hatch/jdk-21`, `ANDROID_HOME=~/workspace/android-sdk`, and `GRADLE_OPTS` set to exactly the `org.gradle.jvmargs` from `~/.gradle/gradle.properties` (so no single-use daemon is forked). Do NOT set `JAVA_TOOL_OPTIONS` for the build.
3. The egress proxy MITMs with the "Hatch Sandbox Egress CA" — this project keeps a combined truststore (`hatch-combined.jks`, JDK cacerts + Hatch CA, password `changeit`) for any online step; offline builds do not need it. Also `@capacitor/assets` (sharp) does not run in this VM — launcher icons were generated with PIL instead.
4. `npx cap sync` fails in this VM ("could not determine executable to run") — run the CLI directly: `node node_modules/@capacitor/cli/bin/capacitor sync android`. The `android/` folder is gitignored; on GitHub the workflow runs `npx cap add android` + `cap sync` and regenerates it from `capacitor.config.json` (appId `com.njkworkz.beast`, appName `BeAst`) and `package.json` (version 1.2.0). The local plugin `@njkworkz/beast-voice` is a `file:./plugins/beast-voice` dependency — it is installed by `npm ci` and picked up by `cap sync` (check `android/app/src/main/assets/capacitor.plugins.json`).

## Free AI backend (deploy once, then the APK just works)
- Code: `backend/worker.js` (Cloudflare Worker, no dependencies) + `backend/wrangler.toml` + `backend/DEPLOY.md`.
- Needs: a free Gemini API key (Google AI Studio, no card) stored as a Cloudflare secret, and a free Cloudflare account. The key is NEVER in the APK or the repo.
- After deploy, put the workers.dev URL in `backend-config.json` in this repo and push — installed APKs fetch it on start, no reinstall needed.

## Critical fix in v1.1 (2026-11-27)
The v1.0 `android/` folder was copied from the AI Doctor project: its only
`MainActivity` class was `com.njkworkz.aidoctor.MainActivity` while the manifest
resolved the launchable activity to `com.njkworkz.psychassistant.MainActivity`
— a class that did not exist in the APK, so v1.0 would crash on launch. Fixed
in v1.1: `MainActivity` moved to package `com.njkworkz.beast`, Gradle
`namespace` set to `com.njkworkz.beast`, verified with aapt2 + dexdump that the
declared activity and the dex class now match. On GitHub this cannot recur:
`cap add android` generates the activity from `capacitor.config.json`.
