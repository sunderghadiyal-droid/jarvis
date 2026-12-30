# Pally — Vishal ka personal AI assistant (Android)

PALLY: Android-first personal AI assistant. Kotlin + Jetpack Compose app with the "Obsidian Aurora Glass" interface, a custom canvas orb, local chat/memory/activity, Device Hub, and the old Jarvis voice/accessibility engine kept as an opt-in legacy engine.

Master plan (Phase 0 assessment, ADRs, phased plan 0–7, Milestone 1): `docs/pally-master-build-plan.md`

## APK download (phone par)

Har push par GitHub Actions tests + APK banata hai aur `latest-build` release me daal deta hai:

- Release page: https://github.com/sunderghadiyal-droid/jarvis/releases/tag/latest-build
- Seedha APK: https://github.com/sunderghadiyal-droid/jarvis/releases/download/latest-build/app-debug.apk

## Phone par setup (Milestone 1 shell)

1. Upar wala APK link phone me kholo → download → "Install anyway".
2. App kholo → onboarding padho → "Samajh gaya, shuru karo".
3. Home pe gear icon → **AI connection** → Gemini API key (aistudio.google.com/apikey) paste karo → Save. Key Android Keystore se encrypted hoke phone par hi rehti hai.
4. Chat kholo → message bhejo.
5. Memory center me memory add/edit/delete karo; Device Hub me mic, notification, accessibility aur legacy engine ka live status dekho.

## Abhi kya kaam karta hai (Milestone 1)

- Navigation: Home, Chat, Activity, Memory, Hub + Settings (Voice, AI connection, Appearance, Privacy & security, About & diagnostics) + Onboarding + Orb preview (demo).
- Orb: custom Compose Canvas, 8 states (Idle, Listening, Transcribing, Thinking, Speaking, ToolRunning, Error, Offline), reduced-motion mode.
- Chat: real Gemini REST reply (no tools, no web search), local history, offline/error/retry states.
- Memory center: saved fact / inferred preference / temporary context — add, edit, toggle, delete, export.
- Activity: asli local audit log (chat, memory, settings, deletes).
- Device Hub: live permission + accessibility + legacy engine status, legacy engine start/stop.
- Privacy: data export (share sheet), delete chat / memories / activity.

## Abhi kya nahi (agle phases)

Voice tap-to-talk, barge-in, TTS (Phase 2) · FastAPI backend, typed tools, reminders, task planner (Phase 3) · cloud memory (Phase 4) · app launch, share sheet, alarms, calendar, contacts (Phase 5) · "Hey Pally" wake word, device par verify hone ke baad (Phase 6) · hardening (Phase 7).

## Legacy Jarvis engine (optional)

Device Hub me mic + notification permission do → Accessibility settings kholo → Pally ON (Android 13+ me "Allow restricted settings" lag sakta hai) → "Sunna shuru karo". Bolo "Hello Jarvis / Pally". Ye engine default OFF hai aur app ise khud ON nahi karti.

Legacy tools: `open_app`, `read_screen`, `tap_text`, `type_text`, `global_action`, `scroll`, `open_url` (purane code me). Default model `gemini-3.5-flash-lite`.

## Build / test

- GitHub → Actions → **Build debug APK** (push on `main`): `gradle testDebugUnitTest assembleDebug --no-daemon --stacktrace` on JDK 17 + Android SDK 35 (platforms;android-35, build-tools;35.0.0) + Gradle 8.9.
- Local (agar JDK 17 + Android SDK 35 ho): `gradle testDebugUnitTest assembleDebug`.
- Unit tests: `app/src/test/java/com/vishal/jarvis/PaletteContrastTest.kt` (palette vs #050812 contrast).
- APK path: `app/build/outputs/apk/debug/app-debug.apk`.

## Security

- Accessibility permission = poori screen access. Default OFF, sirf aapke on karne par. APK sirf apne GitHub se install karo.
- API key phone par Android Keystore se encrypted; repo me kabhi nahi. Phase 3 me key backend par shift hogi.
- Challan customers ka data, OTP, passwords, card numbers Pally app me store nahi hote.
- Koi delete/export confirmation ke bina nahi hota.
- Ye app Play Store par publish nahi hoti — sirf apne phone ke liye.

## Files

- `app/` — Android app (Kotlin + Compose; namespace `com.vishal.jarvis`, applicationId `com.vishal.pally`)
- `index.html` — purana web version (Web Speech + Gemini)
- `docs/pally-master-build-plan.md` — build plan, ADRs, milestone 1 status
- `docs/jarvis-android-plan-30dec.md` — purani Jarvis voice engine ka research/plan
