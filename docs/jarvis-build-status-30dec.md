# Jarvis Android build — status (30 Dec 2026, 18:50 IST)

- Workflow "Build debug APK", run #4, commit 9296d3a → **success** (JDK 17, Android SDK packages, Gradle 8.9, assembleDebug, artifact upload, release publish — sab steps pass). Run: github.com/sunderghadiyal-droid/jarvis/actions/runs/52753190401
- APK: `app-debug.apk` — 9,283,265 bytes (9.3 MB), sha256 `eb86adc9ffea1d83a600c70371d952c7f6b3b98c32da9d6437b38d6296a48e5c`
- Download: https://github.com/sunderghadiyal-droid/jarvis/releases/download/latest-build/app-debug.apk
- Release page: https://github.com/sunderghadiyal-droid/jarvis/releases/tag/latest-build
- APK check (download karke khola): 107 entries, 4 dex. Manifest me MainActivity, JarvisService (foregroundServiceType microphone), JarvisAccessibilityService (BIND_ACCESSIBILITY_SERVICE + accessibility service config); permissions INTERNET, RECORD_AUDIO, FOREGROUND_SERVICE, FOREGROUND_SERVICE_MICROPHONE, POST_NOTIFICATIONS. classes3.dex me app classes, generativelanguage.googleapis.com aur default model gemini-3.5-flash-lite.
- Pehle ke 2 runs fail hue the, dono CI ki wajah se (code ki galti nahi): #1 (7a114e0) me Kotlin files abhi nahi thi; #2 (90ce65c) me SDK setup — `android-actions/setup-android@v3` ka `sdkmanager tools` package 2026 ke SDK me nahi hai. Fix: workflow ab runner ke preinstalled sdkmanager se `platforms;android-35` + `build-tools;35.0.0` install karta hai.
- Phone par install/test abhi baaki hai — Pally ne APK chala kar test nahi kiya.
