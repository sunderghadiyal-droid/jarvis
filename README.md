# Jarvis — Vishal ka phone assistant

Do hisse hain:

- `index.html` — web version (browser me: Web Speech + Gemini). Phone me Chrome me kholo.
- `app/` — **Android app** (asli Jarvis): bolkar phone chalata hai — app kholna, screen padhna, tap/type/scroll, Gemini se jawab, Hindi TTS.

Poora research, architecture, permissions, security aur timeline: `docs/jarvis-android-plan-30dec.md`

## APK download (phone par)

Har push par GitHub Actions APK banata hai aur `latest-build` release me daal deta hai:

- Release page: https://github.com/sunderghadiyal-droid/jarvis/releases/tag/latest-build
- Seedha APK: https://github.com/sunderghadiyal-droid/jarvis/releases/download/latest-build/app-debug.apk

## Phone par setup (5 minute)

1. Upar wala APK link phone me kholo → download → "Install anyway" (unknown source / Play Protect warning normal hai).
2. App kholo → **1. Accessibility on karo** → Settings → Accessibility → Jarvis → ON.
   - Toggle lock ho (Android 13+ "Restricted settings") to: App info → ⋮ → **Allow restricted settings**, phir ON.
3. Gemini API key: aistudio.google.com/apikey se key lo → app me paste karo → **2. Key save karo**.
4. **3. Jarvis sunna shuru karo** → mic + notification permission do.
5. Bolo: **"Hello Jarvis, WhatsApp kholo"** (ya notification me "Suno" dabao).

## Abhi kya kar sakta hai

- Tools: `open_app`, `read_screen`, `tap_text`, `type_text`, `global_action` (back/home/recents/notifications), `scroll`, `open_url`
- Gemini: default model `gemini-3.5-flash-lite` (free tier: 15/min, 500/day). Google Search grounding optional — free me na chale to apne aap band ho jata hai.
- Wake words: "Hello Jarvis", "Jarvis", "Pally", "जार्विस" (partial speech results me)

## Security

- Accessibility permission = poori phone control. APK sirf apne GitHub se install karo.
- API key phone me hi rehti hai (SharedPreferences). Kabhi chat ya screenshot me na dikhao.
- Challan customers ka data, OTP, passwords, bank details Jarvis me na bolo / na type karwao.
- Skeleton me paisa bhejne, delete karne ya message send karne wale tools nahi hain.
- Ye app Play Store par publish nahi hoti (Google ki Accessibility API policy) — sirf apne phone ke liye.

## Build

GitHub → Actions → **Build debug APK** → Run workflow (ya `main` par push). APK: `app/build/outputs/apk/debug/app-debug.apk`.
Local: JDK 17 + Android SDK 35 → `gradle assembleDebug`.
