# Jarvis (Android) — Research, Architecture aur Plan
_30 December 2026_

## 0. Ek line ka faisla
Apna Kotlin Android app (Route A), GitHub Actions se APK build, phone par sideload. Skeleton repo me daal diya gaya hai — `sunderghadiyal-droid/jarvis`. Tasker + AutoInput wala rasta chhota hai par AI se phone control karne me kamzor hai aur paid hai. Play Store par ye app publish nahi hogi (Google ki policy) — ye sirf Vishal ke apne phone ke liye hai.

---

## 1. Research — kya nikla (source ke saath)

### 1.1 Screen padhna aur tap karna — AccessibilityService
- Ek accessibility service phone ki screen ka poora UI tree padh sakti hai (`rootInActiveWindow` → `AccessibilityNodeInfo` ke text, contentDescription, bounds) aur doosri apps me kaam kar sakti hai.
  - Source: developer.android.com/guide/topics/ui/accessibility/service, .../reference/android/accessibilityservice/AccessibilityService
- Tap: pehle node par `ACTION_CLICK`; agar app wo support na kare to `dispatchGesture()` se us node ke center par asli tap bhejo. Swipe/scroll bhi `GestureDescription` se. System buttons (back, home, recents, notifications) ke liye `performGlobalAction()`.
- Gesture ke liye service config me `android:canPerformGestures="true"` aur `canRetrieveWindowContent="true"` chahiye.

### 1.2 Kitni chhoot hai (restrictions)
- **Play Store policy:** Accessibility API sirf disability tools ke liye `isAccessibilityTool` flag le sakte hain. Baaki apps ko in-app disclosure + consent + Play Console declaration karna padta hai, aur 29 Oct 2026 ke policy update ke baad saaf likha hai: **"Any use of the Accessibility API that enables an app to autonomously initiate, plan, and execute actions or decisions is strictly prohibited."** Sirf deterministic rule-based automation ("if X, do Y") allowed hai. AI agent jo khud plan karke phone chalaye — Play Store par allowed nahi.
  - Source: support.google.com/googleplay/android-developer/answer/10964491; summary: extensionbooster.net/blog/google-play-accessibilityservice-api-policy
  - Isliye: **APK sideload** (jaise Skydive jaise AI-agent apps GitHub/F-Droid se aate hain). Personal use par koi rok nahi, bas Play par publish nahi.
- **Android 13+ "Restricted settings":** sideloaded app ki accessibility toggle pehle lock hoti hai. App info → ⋮ (three dots) → **"Allow restricted settings"** karna padta hai, phir Settings → Accessibility me app on hoti hai.
  - Source: yh-mobile.com/guides/see-apps-with-accessibility-access-on-android
- **Password/OTP fields aur banking apps:** `isPassword` wale fields ka text redact hota hai, aur `FLAG_SECURE` wali screens (banking, DRM) ka content accessibility ko nahi milta. Ye by design hai — Jarvis bank apps me kaam nahi karega, aur ye theek hai.

### 1.3 Background me mic — Foreground Service
- Android 14+ (targetSdk 34+) me microphone wali foreground service ke liye manifest me `FOREGROUND_SERVICE_MICROPHONE` permission + `android:foregroundServiceType="microphone"` chahiye, aur runtime `RECORD_AUDIO` granted hona chahiye.
- **Background se microphone service start nahi ho sakti** — app visible ho (activity khuli ho) tabhi start karni padti hai. Isliye app me "Jarvis sunna shuru karo" button hai. Ek baar start hone ke baad service background me chalti rehti hai (notification ke saath).
  - Source: developer.android.com/develop/background-work/services/fg-service-types; .../fgs/restrictions-bg-start
- Wahi pattern on-device wake-word apps use karte hain (Hark: activity `onResume` se service start, microphone FGS). Source: github.com/tuckercr/wakewordapp

### 1.4 Sunna (speech-to-text)
- Android ka `SpeechRecognizer` free hai, Hindi (`hi-IN`) samajhta hai, partial results deta hai. **Docs saaf kehte hain ye continuous recognition ke liye nahi bana** — battery aur bandwidth kharch karta hai, aur zyadatar phone me audio Google ke server par jata hai.
  - Source: developer.android.com/reference/android/speech/SpeechRecognizer
- Offline: `EXTRA_PREFER_OFFLINE` (purana `createOnDeviceSpeechRecognizer` API 31+ ab deprecated hai, docs `createSpeechRecognizer` + `EXTRA_PREFER_OFFLINE` bolte hain). Offline Hindi pack phone me download hona chahiye.
- **Skeleton me:** simple wake loop — SpeechRecognizer partials me "jarvis / pally / जार्विस" dhoondhta hai, milte hi command mode, phir final text Gemini ko.
- **Phase 3 me:** asli on-device wake-word engine — **sherpa-onnx keyword spotter** (Apache-2.0, 3.3M ka chhota model, phrase text me diya jata hai). Porcupine achha hai par Picovoice ka FAQ kehta hai personal use ke liye free plan nahi hai (access key/account chahiye). Source: picovoice.ai/docs/faq/general; github.com/Past-da-king/agent/blob/main/docs/wake-word.md

### 1.5 Bolna (text-to-speech)
- Android ka `TextToSpeech` engine; `Locale("hi","IN")` set karte hain, na mile to phone ka default. Hindi voice Google TTS me hoti hai (Settings → Language & input → Text-to-speech → voice data me Hindi install ho to).
- Source: developer.android.com/reference/android/speech/tts/TextToSpeech

### 1.6 Gemini API (Dec 2026 tak ki sthiti)
- **`gemini-2.5-flash` deprecated ho chuka hai** (1 Dec 2026 se requests `gemini-3.5-flash-lite` par auto-route hoti hain). Source: aistudio.google.com/docs/deprecations
- **Free tier (26 Dec 2026 ko AI Studio me padha gaya):** `gemini-3.5-flash-lite` aur `gemini-3.1-flash-lite` — 15 requests/minute, 500/day. `gemini-3.8-flash`, `4 Hydrogen`, `Helium` — 5/minute, sirf 20/day. (Limits project par lagti hain, key par nahi.) Source: imisofts.com/blog/gemini-api-free-tier-limits
  - Isliye default model: **`gemini-3.5-flash-lite`** — roz ke voice use ke liye 500 calls kaafi hain.
- **Function calling** supported hai (model batata hai kaunsa tool chalana hai, args ke saath). Isi se phone control hota hai.
- **Google Search grounding** free tier par nahi (paid). App me `google_search` tool try hota hai; 400/429 aaye to usi call me bina search ke retry ho jata hai.
- **Gemini Live 1** (`gemini-live-1`) 16 Dec 2026 ko GA hua, Free aur Paid dono tiers par — real-time bolne-sunne ke liye (WebSocket `BidiGenerateContent`, input audio 16kHz PCM, output 24 kHz). Ye Phase 3/4 ka kaam hai: abhi ka turn-based loop (suno → socho → bolo) kaafi hai. Source: aistudio.google.com/docs/changelog; ai.google.dev/gemini-api/docs/live-api

### 1.7 Build system (GitHub Actions)
- `ubuntu-latest` runner par JDK 17 + Android SDK setup easy hai. Build: `gradle assembleDebug` (AGP 8.7.3, Gradle 8.9, Kotlin 2.0.21, compileSdk 35, minSdk 26). Naya AGP 9.5 (Oct 2026, API 37 tak) bhi hai, par stability ke liye purana known-good combo chuna.
- Pehla build fail hua kyunki `android-actions/setup-android@v3` ab bhi purana `tools` package maangta hai jo naye SDK me nahi hai — workflow ab runner ke preinstalled sdkmanager se seedha `platforms;android-35` + `build-tools;35.0.0` install karta hai.
- Har push par workflow APK banata hai, artifact + GitHub Release **`latest-build`** par `app-debug.apk` daal deta hai → phone browser se seedha download link.

---

## 2. Routes — comparison

| | **A. Apna Kotlin app** (chuna) | B. Tasker + AutoInput + Gemini | C. Termux / Pydroid scripts |
|---|---|---|---|
| Kya hai | Native app: AccessibilityService + SpeechRecognizer + TTS + Gemini function calling | Ready-made automation app + paid plugins | Phone ke andar Python/shell scripts |
| Phone control | Poora: read screen, tap, type, scroll, app kholna, system buttons | AutoInput se tap/type ho jata hai, par AI ka multi-step plan karna mushkil | Accessibility API normal app ke bina nahi milti; root/Shizuku chahiye |
| AI | Gemini function calling, koi bhi tool hum add karein | Gemini ko HTTP action se bula sakte hain, par "soch ke phone chalao" wala loop nahi | Code likhna padega, bina accessibility ke bekaar |
| Paisa | ₹0 (free Gemini tier) | Tasker + AutoInput dono paid | ₹0 |
| Setup | Ek APK install + 4 taps | 2 paid apps + kaafi configuration | Root/ADB, roz tootne wala |
| Aage badhna | Poora control: wake word, Live voice, naye tools | Limited | Bahut limited |
| Faisla | **Haan** | Backup (agar APK route fail ho) | Nahi |

---

## 3. Architecture (jo ban chuka hai)

```
 "Hello Jarvis, WhatsApp kholo"
        │
        ▼
 JarvisService  (Foreground service, type=microphone, notification: Suno / Band)
   ├─ SpeechRecognizer (hi-IN, partial results)  ← wake word: jarvis / pally / जार्विस
   ├─ GeminiClient (REST, function calling loop, max 6 rounds)
   │      └─ tools: open_app, read_screen, tap_text, type_text,
   │                global_action, scroll, open_url
   ├─ JarvisTools → PhoneController → JarvisAccessibilityService
   │                                   (read screen / tap / type / back-home-recents / scroll)
   │              → AppLauncher (open app by name, open URL)
   └─ TextToSpeech (hi-IN) → bolkar jawab → phir wapas sunna
        ▲
 MainActivity (Compose): status, API key + model save, "sunna shuru karo",
   "Ab bolo" (turant command mode), "Band karo", type-karke-test box
 Prefs: api key, model, wake-word on/off — sab phone me hi
```

Example multi-step: "Instagram kholo aur Sanoj ko reply likho"
1. Gemini → `open_app("Instagram")` → result "Khol diya"
2. Gemini → `read_screen` → screen text wapas
3. Gemini → `tap_text("Sanoj")` → `type_text("...")` (bhejne se pehle system prompt poochhta hai — skeleton me "send" tool hi nahi hai)
4. Gemini → final line → TTS bolta hai.

---

## 4. Permissions — kya kya maangega, aur kyun

| Permission | Kab | Kyun |
|---|---|---|
| `INTERNET` | install par | Gemini API call |
| `RECORD_AUDIO` | runtime popup | bolna sunne ke liye |
| `POST_NOTIFICATIONS` | runtime popup (Android 13+) | service ka notification dikhane ke liye |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MICROPHONE` | install par | background me sunte rehna |
| Accessibility service | Settings me manually + "Allow restricted settings" | screen padhna, tap/type karna |
| `<queries>` (launcher apps) | install par | app ka naam dhoondh kar kholna |

Nahi maangta: contacts, SMS, storage, location, camera, call logs. Koi screen save/upload nahi hoti — screen text sirf us waqt Gemini ko jata hai jab `read_screen` tool chalta hai.

---

## 5. Security warnings (padh lena, zaroori hai)

1. **Accessibility = poori phone control.** Jo bhi app ye permission leti hai wo har app ki screen padh sakti hai aur tap kar sakti hai. Ye APK sirf apne hi GitHub repo se install karo; kisi aur se mangwa ke kabhi nahi. Phone kisi ko na do is app ke saath.
2. **API key phone me rehti hai** (SharedPreferences, plain). Kisi ko phone/backup mile to key mil sakti hai. Key kabhi chat, screenshot ya video me na dikhao. Leak ho jaye to aistudio.google.com/apikey se delete karke nayi banao.
3. **Free tier me data training ke liye use ho sakta hai.** Isliye Jarvis se kabhi na bolwao na type karwao: challan customers ka data, RC, OTP, passwords, bank details. Banking apps me Jarvis use na karo.
4. **Skeleton me paisa/delete/message bhejne wale tools hi nahi hain.** Sirf kholna, padhna, tap, type, scroll, back/home. Aage bhi payment tools nahi honge; "send" wale tools Phase 4 me bhi confirm ke baad.
5. **Play Protect warning** aa sakti hai (unknown source APK) — "Install anyway". Ye normal hai.
6. Ye app **Play Store par publish nahi hogi** — Google ki policy AI-driven autonomy ko allow nahi karti (section 1.2).

---

## 6. Phases aur timeline

| Phase | Kya | Kab | Kis par |
|---|---|---|---|
| 0 ✔ | Web version (index.html), repo, skeleton code, CI workflow | 30 Dec (ho gaya) | Pally |
| 1 | Pehla APK phone par: download → install → accessibility on → API key → "Hello Jarvis, WhatsApp kholo" test. Jo toote wo fix. | 31 Dec – 2 Jan | Vishal: 4 taps; Pally: fixes |
| 2 | Reliability: wake loop ke chhoti galtiyan, notification updates, "Ab bolo" quick action, offline STT preference, Hindi TTS voice check, app-name matching, thodi conversation memory | 3 – 5 Jan | Pally |
| 3 | Asli wake word on-device (sherpa-onnx KWS "Hello Jarvis"), battery optimization off karwana, floating bubble (optional), Gemini Live 1 se real-time baat | 5 – 12 Jan | Pally + Vishal (2-3 taps) |
| 4 | Zyada tools: alarm/timer, WhatsApp message (confirm ke saath), notes, calendar, web search, routines ("subah 6 baje gym ka reminder") | Jan ke baad | Pally |

Realistic: kaam karta hua APK 1-2 din me; roz ke use layak ~1 hafte me; "Hello Jarvis" bina tap ke + natural baat-cheet ~2 hafte me.

---

## 7. Jo abhi confirm nahi hua
- APK build ka final nateeja — pehla run SDK setup par fail hua tha, workflow fix ke baad run chal raha hai.
- Vishal ka phone brand/model aur Android version — permission ke naam (HyperOS/One UI me "Restricted settings" alag jagah) aur battery optimization isi par depend karte hain.
- Phone par Google ka speech recognition service aur Hindi TTS voice installed hai ya nahi.
- Gemini Live 1 ke free tier ke exact limits nahi dekhe.
- Pally ne app phone par chala kar test nahi kiya — sirf code + build.

## 8. Sources
- developer.android.com/guide/topics/ui/accessibility/service · /reference/android/accessibilityservice/AccessibilityService
- support.google.com/googleplay/android-developer/answer/10964491 · extensionbooster.net/blog/google-play-accessibilityservice-api-policy
- yh-mobile.com/guides/see-apps-with-accessibility-access-on-android
- developer.android.com/develop/background-work/services/fg-service-types · .../fgs/restrictions-bg-start
- developer.android.com/reference/android/speech/SpeechRecognizer · .../tts/TextToSpeech
- aistudio.google.com/docs/changelog · /docs/deprecations · ai.google.dev/gemini-api/docs/live-api · imisofts.com/blog/gemini-api-free-tier-limits
- picovoice.ai/docs/faq/general · github.com/Past-da-king/agent/blob/main/docs/wake-word.md · github.com/tuckercr/wakewordapp
- developer.android.com/build/releases/gradle-plugin
