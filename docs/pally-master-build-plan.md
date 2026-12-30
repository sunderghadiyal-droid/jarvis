# PALLY — Master Build Plan

Phase 0 (discovery) + Milestone 1 (Phase 1 app shell)
Date: 30 Dec 2026 (IST) · Repo: `sunderghadiyal-droid/jarvis` (branch `main`)
Source prompt: "PALLY — MASTER BUILD PROMPT" (Vishal, 30 Dec 2026, 19:03 IST)

---

## 1. Repository and environment assessment

### 1.1 What already existed (preserved)

| Item | Before Milestone 1 |
|---|---|
| Android app | Kotlin + Jetpack Compose, package `com.vishal.jarvis`, single `MainActivity` with a status/settings/test screen |
| `JarvisService.kt` | Foreground service (`microphone` type) — SpeechRecognizer wake loop ("Hello Jarvis / Pally / जार्विस") + Gemini function calling + hi-IN TTS |
| `JarvisAccessibilityService.kt` + `PhoneController.kt` | Screen read, tap, type, back/home/recents, scroll — legacy phone-control engine |
| `JarvisTools.kt` | `open_app`, `read_screen`, `tap_text`, `type_text`, `global_action`, `scroll`, `open_url` |
| `GeminiClient.kt` | REST v1beta, default model `gemini-3.5-flash-lite`, optional Google Search grounding, key in SharedPreferences |
| `Prefs.kt` | SharedPreferences wrapper (API key, model, wake word, language) |
| `index.html` | Web version (Web Speech + Gemini) — untouched |
| Docs | `docs/jarvis-android-plan-30dec.md`, `docs/jarvis-build-status-30dec.md` |
| Build | AGP 8.7.3, Gradle 8.9, Kotlin 2.0.21, Compose BOM 2024.12.01, compileSdk/targetSdk 35, minSdk 26, JDK 17 |
| CI | `.github/workflows/android-build.yml` — sdkmanager installs platform-35 + build-tools 35.0.0 on the runner (the old `android-actions/setup-android@v3` step is broken in 2026), then Gradle, then publishes `latest-build` release |

All legacy files were kept and still compile. One change to existing behaviour: the old `MainActivity` screen is replaced by the new navigation shell; the legacy engine is now started/stopped from **Device Hub**, and the Gemini key entry moved to **Settings → AI connection**, where the same key is now stored Android-Keystore-encrypted (legacy plaintext key is auto-migrated on first read).

### 1.2 What changed in identity

- `applicationId` is now `com.vishal.pally` (label `Pally`), so Android treats it as the Pally app.
- Kotlin namespace stays `com.vishal.jarvis` for this milestone (see ADR-02). No source files were moved.
- `versionCode` 2, `versionName` `0.2-shell`.

### 1.3 Environment available for this work

| Capability | Status here |
|---|---|
| Android Studio / local JDK / Gradle / Android SDK | **Not available** in this working environment. Nothing can be compiled locally. |
| CI build | GitHub Actions `ubuntu-latest`, JDK 17 (temurin), Android SDK platform 35 + build-tools 35.0.0, Gradle 8.9 — this is the build and test path |
| Physical device / emulator | **Not available.** Every runtime behaviour on Vishal's phone is unverified until he installs the APK. |
| Gemini API key | Not in repo, by design. Vishal already has a key; it is entered on the phone in Settings → AI connection. |
| Backend hosting | None yet. No FastAPI service deployed; not needed for Milestone 1. |
| Repo secrets | None committed. `.gitignore` unchanged. |

---

## 2. Architecture decision records (ADRs)

**ADR-01 — One repo, one app, phased inside `app/`.**
Continue in the existing `jarvis` repo (Vishal's GitHub, existing CI already proven). The old voice/accessibility engine is preserved as the "legacy engine"; new PALLY code lives under `ui/` and `data/` and does not depend on it.

**ADR-02 — `applicationId = com.vishal.pally`, namespace stays `com.vishal.jarvis` for now.**
The `applicationId` is the identity users see (install, accessibility component name, data directory) and the master prompt's product name is PALLY. Renaming the Kotlin namespace would move 8 working files for no functional gain in Phase 1; it is churn with a real compile risk while there is no local compiler. The namespace can be renamed in Phase 2 when the voice engine files are reworked anyway. Reversible in one commit.

**ADR-03 — UI: Jetpack Compose + Material 3, manual dependency wiring in Phase 1.**
Navigation Compose with typed route constants, one `AndroidViewModel` for chat, repositories as plain classes. Hilt and Room are deferred to Phase 3/4 when the object graph and database actually exist.

**ADR-04 — Persistence for Phase 1: app-private JSON files + SharedPreferences.**
`pally_chat.json` (last 200 messages), `pally_memories.json`, `pally_activity.json` (last 200 audit events). All local, all deletable/exportable from the UI. Room (structured data) and DataStore (preferences) are planned for Phase 3/4 as the prompt asks, when there are real tables and flows.

**ADR-05 — Backend: FastAPI + PostgreSQL planned, deferred to Phase 3; hosting undecided.**
The master prompt asks for a Python + FastAPI backend with provider abstraction, tool registry, approvals and audit trail. That is the right target, but none of it is needed to ship the shell, and choosing a host now would be choosing without a requirement. Plan: build the backend locally (uvicorn + SQLite/Postgres via Docker or a small host) in Phase 3; hosting options (a free-tier PaaS container, a small VPS, or a Pally-hosted endpoint) are compared and decided with Vishal before Phase 3 deploy. The app is local-first and works with no backend until then; the About screen says "Backend: not connected, Phase 3".

**ADR-06 — Secrets: Android Keystore now, server-side later.**
`SecretStore` encrypts the Gemini key with an AES-256-GCM key generated in `AndroidKeyStore` (alias `pally_secret_key_v1`). Ciphertext + IV are stored in SharedPreferences; plaintext legacy key is migrated and removed on first read. Phase 3 moves provider keys to the backend and the app stops holding them.

**ADR-07 — Provider abstraction planned; Phase 1 uses an interim chat client.**
The prompt's `LLMProvider / SpeechToTextProvider / TextToSpeechProvider / WebResearchProvider` interfaces are the Phase 2/3 target. For Milestone 1 the Chat screen calls `PallyChatClient` (Gemini REST `generateContent`, no tools, no search) behind a `ChatResult` sealed type so the rest of the app already depends on a result contract, not on HTTP. Its system prompt explicitly tells the model it has no phone tools, web search or reminders yet, so it cannot invent capabilities.

**ADR-08 — Accessibility stays a transparent, opt-in legacy capability.**
The master prompt forbids AccessibilityService as a hidden general-purpose control hack. Current state matches that: the service is declared with a description string, is **off by default**, is never enabled by the app, and works only after the user explicitly turns it on in Android settings. The Device Hub card states plainly that it grants full screen access and shows live ON/OFF status. The app is private sideload only; no Play Store publish. New Android actions in Phase 5 will use documented intents/APIs (app launch, share sheet, alarms/timers, calendar, contacts) with just-in-time permissions, not accessibility.

**ADR-09 — Visual system: Obsidian Aurora Glass without backdrop blur.**
Stock Compose has no backdrop blur for arbitrary content (only `Modifier.blur`, which blurs the composable itself, not what is behind it). Milestone 1 therefore uses layered translucent surfaces (`SurfaceGlass` 62%, `SurfaceElevated` 76%), a 1 dp hairline border and a stable dark scrim/gradient background, and never stacks two blurred panels. The "Reduce motion" setting freezes orb motion. Contrast of every palette token against Background 0 is enforced by JVM unit tests (all pass AA, most pass AAA). A RenderEffect-based backdrop blur can be added later only if a device profile shows it is cheap.

**ADR-10 — Product defaults chosen (safe defaults, easily changed).**
- Name: Pally (label `Pally`, in-app copy `PALLY`).
- Language: Hinglish UI copy, short sentences, matching Vishal's own usage.
- minSdk 26 / targetSdk 35 (unchanged from jarvis).
- Onboarding: 4 cards (what Pally is, privacy, just-in-time permissions, phase map) shown once; no sign-in, no account.
- Chat in Phase 1 is text-only, local history, new-chat button; voice is Phase 2.

**ADR-11 — Honesty rules baked into the UI.**
Anything not built yet is labelled with its phase and does not pretend to work: voice buttons show "Phase 2", reminders/research "Phase 3", wake word "Phase 6", backend "not connected". Activity shows only real events. The orb preview screen is explicitly labelled "demo".

---

## 3. Phased plan (0–7)

**Phase 0 — Discovery (done, this doc).** Repo/environment assessment, ADRs, blockers, first milestone definition.

**Phase 1 — Polished app shell (done in Milestone 1, see §5).** Theme, navigation, Home + orb, composer, Chat, Activity, Memory, Device Hub, Settings (voice/appearance/privacy/AI/about), Onboarding, states, unit tests.

**Phase 2 — Voice MVP (next).**
- Runtime `RECORD_AUDIO` flow (already requestable from Device Hub), tap-to-talk from the composer mic button.
- `SpeechToTextProvider` adapter (Android `SpeechRecognizer` streaming partials first, then a backend/streaming STT adapter), `TextToSpeechProvider` adapter (Android TTS hi-IN, selectable voice/speed/language).
- Barge-in: stop TTS on new speech / mic tap; clear listening / transcribing / speaking orb states; live transcript; obvious mic indicator; stop button.
- Offline / permission-denied / provider-error states for voice.
- Exit: tap-to-talk round trip on a physical device, stop playback works, transcript visible.

**Phase 3 — AI backend.**
FastAPI service: auth (device pairing token), conversations, messages, streaming responses, provider adapters (LLM/STT/TTS/WebResearch), typed tool registry (JSON schema + validation + allowlists + timeouts), task planner, approval gates, audit trail, Postgres. App switches `PallyChatClient` to the backend; key leaves the phone.
Exit: chat streams from backend; a tool call asks for approval and is logged.

**Phase 4 — Memory.**
The local Memory center already works (add/edit/toggle/delete/export, three kinds, source field). Phase 4 adds retrieval into conversations, retention rules, opt-in cloud sync with explicit consent screen, and per-memory "used in" evidence.

**Phase 5 — Safe Android tools.**
App launch, share sheet, alarms/timers, calendar, contacts — documented APIs and runtime permissions only, health + revoke per integration in Device Hub, every action typed + audited + approved when high impact. Legacy accessibility engine either retired or kept as an explicit special-purpose opt-in.

**Phase 6 — Wake phrase ("Hey Pally").**
Prototype with Android's selected-assistant role (`VoiceInteractionService`) and device hotword facilities; document OEM behaviour; always keep fallbacks (app shortcut, quick-settings tile, notification action, tap-to-talk). Claimed working only after verification on Vishal's phone.

**Phase 7 — Hardening.**
Security review (keystore, network, logs), performance profiling on a mid-range device, TalkBack/contrast/font-scale/reduced-motion audit, offline and battery testing, crash handling, privacy review, Play-policy note (private sideload).

---

## 4. Blockers and dependencies

| # | Blocker | Whose | Impact | Mitigation now |
|---|---|---|---|---|
| 1 | Gemini API key must be entered on the phone (Settings → AI connection) | Vishal | Chat replies need it | UI shows a clear setup banner; key stays device-side, encrypted; no key in repo |
| 2 | Physical device access (brand + Android version not recorded yet) | Vishal | Nothing runtime-verified: permissions screens, TTS/STT voices, legacy service, orb frame time | Install the APK from `latest-build`; report brand + Android version |
| 3 | Backend hosting choice | Vishal + Pally | Blocks Phase 3 deploy only | Local FastAPI first; decide host before deploy |
| 4 | Wake word depends on `VoiceInteractionService` role / OEM hotword support | Device | Phase 6 scope | Fallbacks planned; not advertised until verified |
| 5 | No instrumented/UI tests possible (no emulator or device in CI) | Environment | UI tests pending | JVM unit tests in CI now; Compose UI tests added in Phase 2 and run on a device/emulator when available |
| 6 | Play Store policy does not allow general AI accessibility control | Product | Private sideload only | Already accepted (Route A) |

---

## 5. Milestone 1 — what was built

### 5.1 Code map (new files under `app/src/main/java/com/vishal/jarvis/`)

- `ui/theme/Color.kt` — palette tokens (Background 0/1, glass surfaces, text, accents, status, hairline).
- `ui/theme/Theme.kt` — Material 3 dark scheme, typography, `LocalReduceMotion`, `PallyTheme`.
- `ui/orb/PallyOrb.kt` — custom Compose Canvas orb, 8 states (Idle, Listening, Transcribing, Thinking, Speaking, ToolRunning, Error, Offline), amplitude input, reduced-motion freeze, error auto-returns to idle after 1.6 s.
- `ui/components/Glass.kt` — glass panel, chips, buttons, mic glyph, back header, setting row, time label.
- `ui/components/Composer.kt` — floating glass command composer (mic / text / attach / send).
- `ui/components/Fields.kt` — shared text-field colours.
- `ui/nav/PallyNav.kt` — routes + bottom navigation (Home, Chat, Activity, Memory, Hub) + NavHost.
- `ui/chat/ChatViewModel.kt` — chat state, history persistence, error/retry, activity logging.
- `ui/screens/` — Onboarding, Home, Chat, Activity, Memory, DeviceHub, SettingsScreens (Settings, Voice, Appearance, Privacy, AI, About), OrbPreview.
- `data/` — `PallyChatClient` (Gemini REST, structured results), `ChatStore`, `MemoryStore`, `ActivityLog`, `Connectivity`.
- `SecretStore.kt` — Keystore AES-GCM; `Prefs.kt` updated (encrypted key, migrate legacy, reduce-motion, onboarding flags).
- `util/Contrast.kt`, `util/SystemState.kt`.
- `app/src/test/java/com/vishal/jarvis/PaletteContrastTest.kt` — 5 JVM tests on palette contrast.

### 5.2 What actually works (real functionality)

- **Navigation**: all screens reachable; bottom bar on top-level screens; back headers on sub-screens; onboarding shows once and is remembered.
- **Home**: time-based greeting, live online/offline + AI-connected status (polled), orb reflecting real state (Idle/Offline), composer that sends text into Chat, quick actions (Ask PALLY, My Day, Research, Create Reminder, Device Hub), last 3 real activity events.
- **Chat**: real Gemini REST replies using the stored key and model; conversation persisted across restarts; loading state with Thinking orb; offline detection; error bubbles with Retry; "setup needed" banner; new chat; last 12 turns of context; honest system prompt (no tools/search claimed).
- **Memory center**: add / edit / toggle / delete / delete-all, three kinds (saved fact, inferred preference, temporary context), optional source, timestamps; stored locally; every change logged.
- **Activity**: real local audit timeline (chat sent/answered/error, memory actions, settings saves, onboarding, export/delete), clear with confirmation. Task planner timeline is explicitly labelled Phase 3.
- **Device Hub**: live microphone permission, notification permission (33+), Accessibility status, legacy engine running state (start/stop with permission requests), network status; "future integrations" stated honestly.
- **Settings**: Voice (phase labels), Appearance (reduce motion persisted, orb demo preview, palette), Privacy (JSON export via share sheet, confirmed delete of chat/memories/activity), AI connection (save/clear key encrypted, edit model), About (package, version, backend state, counts, key state).
- **Orb preview**: all 8 states selectable with amplitude slider, labelled demo.
- **States covered**: loading (chat thinking), empty (chat, memory, activity, recent activity), error (chat error bubbles + retry, orb error state), permission-denied (Device Hub cards), offline (status, chip, send-blocked message), success paths.

### 5.3 What is intentionally NOT built yet

Voice capture/TTS/barge-in (Phase 2), backend and multi-step task planner (Phase 3), cloud memory (Phase 4), Android action tools beyond the legacy engine (Phase 5), wake phrase (Phase 6). Buttons for these show their phase or a short hint; nothing pretends to run.

### 5.4 Build and test result

- CI run: **#9** ("Build debug APK", run 52761711178), commit `9bf2e9ac70d0cdc7e7c0e2a6232c8b67f3307f0d`, 30 Dec 2026 19:09–19:10 IST.
- Command: `gradle testDebugUnitTest assembleDebug --no-daemon --stacktrace` — **PASS** (JDK 17 temurin, Android SDK platform 35 + build-tools 35.0.0, Gradle 8.9).
  - `testDebugUnitTest`: PASS (5 palette contrast tests in `PaletteContrastTest`).
  - `assembleDebug`: PASS.
- Artifact uploaded: `pally-debug-apk` workflow artifact.
- Release `latest-build` published: title "Pally latest build", target commit `9bf2e9a`.
  - APK: `app-debug.apk`, 9,859,495 bytes, sha256 `0d3ed9162a4151f364fc317e5db2ccc933688121f1776b5721dfcdfdf9f3fca3`
  - https://github.com/sunderghadiyal-droid/jarvis/releases/download/latest-build/app-debug.apk
- Runtime on a physical phone: **not tested** (no device in this environment). Install + first-run verification is the immediate next step.

---

## 6. Acceptance criteria — Milestone 1 subset

| Criterion | Status |
|---|---|
| App builds from a clean checkout (CI) | Yes — CI run #9 PASS, APK published (§5.4) |
| No secrets committed | Yes — key only on device, Keystore-encrypted |
| Main navigation works, all screens reachable | Yes (code + build) |
| Voice UI has working states and real tap-to-talk | Shell states only; tap-to-talk is Phase 2 (labelled) |
| User can stop speech / cancel task | N/A Phase 1 (no speech/tasks yet) |
| Tool calls schema-validated + permission-checked | N/A Phase 1 (no new tools); legacy tools unchanged |
| High-impact actions require confirmation | Yes for all deletes in Phase 1 (dialogs) |
| Memory can be viewed, edited, disabled, deleted | Yes |
| App clearly indicates microphone use | Device Hub shows live permission; legacy foreground notification remains |
| Wake phrase advertised only after device verification | Not advertised (Phase 6 label) |
| Offline, timeout, provider failure, permission denial handled | Yes in chat and Device Hub |
| Core unit tests pass | Palette contrast tests in CI |
| A11y: TalkBack, contrast, font scaling, reduced motion | Contrast tested; reduced-motion toggle live; TalkBack labels on icons; full TalkBack/font-scale audit in Phase 7 |
| Performance measured on physical device | Pending device access |
| README setup/architecture/limitations/tests/release | Updated with this milestone |

---

## 7. Next milestone (Phase 2 — Voice MVP) and decisions

Proposed next milestone: tap-to-talk voice on the Chat screen (mic button → permission → Android `SpeechRecognizer` partials → `PallyChatClient` → Android TTS hi-IN, stop button, barge-in: tapping mic or new speech stops playback), with adapter interfaces (`SpeechToTextProvider`, `TextToSpeechProvider`) so a streaming/backend STT can replace Android's later.

What is needed from Vishal (grouped, with recommendations):
1. **Device facts** — phone brand + Android version, so permission screens and voice instructions can be exact. (Recommended: send both in one line after installing.)
2. **Backend hosting (for Phase 3, not now)** — recommend deciding after the local FastAPI prototype; default suggestion: a small free-tier container or VPS, chosen together at that point.
3. **Install + test the shell** — install `latest-build` APK, open Settings → AI connection, paste the Gemini key, send one chat message, and report anything broken. (Recommended: do this before Phase 2 coding so fixes ride along.)

---

## 8. Setup / test / release (summary)

- Build: push to `main` → Actions "Build debug APK" runs `gradle testDebugUnitTest assembleDebug` on JDK 17 + Android SDK 35.
- APK: https://github.com/sunderghadiyal-droid/jarvis/releases/download/latest-build/app-debug.apk
- Install on phone: download → "Install anyway" → open Pally → onboarding → Settings → AI connection (Gemini key) → Chat.
- Legacy voice engine (optional): Device Hub → mic + notification permission → Accessibility ON (transparent, opt-in) → "Sunna shuru karo".
- Local build (if JDK 17 + Android SDK 35 available): `gradle testDebugUnitTest assembleDebug`.
