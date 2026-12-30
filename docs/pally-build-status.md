# Pally build status — 30 Dec 2026 (Phase 2: Voice MVP)

## Kya problem thi (Vishal ka report: "kuch bhi nahi ho raha — na aawaz na reply")

1. **Voice UI hi nahi thi.** Orb aur mic par tap karne par sirf hint aata tha: "Voice (tap-to-talk) Phase 2 me aayega". Koi SpeechRecognizer nahi, koi TextToSpeech nahi — isliye na aawaz, na reply.
2. **Gemini call me fallback nahi tha.** Sirf ek model (`gemini-3.5-flash-lite`) try hota tha; 404/429/503 par seedha error.
3. **Thinking models ka trap.** `gemini-3.5-flash` jaise models default thinking karte hain; kam `maxOutputTokens` me jawab khaali aa sakta hai (MAX_TOKENS). App use "khaali jawab" dikha deti thi.
4. **Web page ka system prompt aadha mojibake tha** (double-encoded UTF-8), aur fallback list me dead models (`gemini-2.5-flash`) the.

## Model test (aaj, connected Gemini key se — real generateContent calls)

| Model | Result |
|---|---|
| `gemini-3.5-flash-lite` | **200 OK** — default |
| `gemini-3.1-flash-lite` | 200 OK — fallback 1 |
| `gemini-flash-lite-latest` | 200 OK (3.5-flash-lite par resolve hota hai) — fallback 2 |
| `gemini-3.8-flash` | 503 (high demand) aaj |
| `gemini-2.5-flash-lite` | 404 — "no longer available to new users" |
| `gemini-3.5-flash` | 200 but thinking tokens khaate hain; `maxOutputTokens` kam ho to khaali jawab |

App ka chain: **`gemini-3.5-flash-lite` → `gemini-3.1-flash-lite` → `gemini-flash-lite-latest`**.
Request me `thinkingConfig: { thinkingLevel: "low" }` aur `maxOutputTokens: 512` bheja jata hai (agar koi model ise reject kare to 400 par bina thinkingConfig ke ek retry hota hai).

## Kya bana / theek hua

- **`PallyChatClient.kt`** — model fallback chain, `thinkingLevel: low`, 404/429/503/empty par agla model, AUTH/OFFLINE/TIMEOUT par turant rukna, har failure ka saaf Hinglish message (key galat, limit khatam, server busy, timeout, khaali jawab).
- **`voice/VoiceController.kt` (naya)** — tap-to-talk: `SpeechRecognizer` (hi-IN, partial results, 18s auto-stop, 7s result guard), `TextToSpeech` (hi-IN, phir en-IN fallback, rate 0.98, pitch 1.04), barge-in (sunna shuru karte hi pending/running aawaz cancel), har error code ka friendly Hindi message (mic permission, network, no match, busy, speech service missing, TTS missing).
- **`ChatViewModel.kt`** — voice state machine + orb states: Idle / Listening / Transcribing / Thinking / Speaking / Error / Offline; partial transcript; reply aane par TTS; error par visible banner + orb Error; `onMicTap` = start → finish → barge-in.
- **`ChatScreen.kt`** — bada tap-to-talk orb, mic permission flow (`RECORD_AUDIO` request, denied par Settings ka rasta), "Bhej do" / "Awaaz band karo" buttons, partial text, error banner ("Theek hai"), har jawab par "Awaaz me suno".
- **`HomeScreen.kt`** — orb ya mic tap → chat khulta hai aur seedha sunna shuru (agar permission + key hai). Key na ho to "Gemini key daalo" setup card.
- **`PallyNav.kt`** — chat route me `voice=1`.
- **`SettingsScreens.kt`** — Voice screen par live status (speech service mila/nahi mila) + **"Awaaz test karo"**; AI connection par **"Connection test karo"** (asli call karke model aur jawab dikhata hai) + model fallback note; About me speech service status.
- **`index.html`** — saaf Hinglish system prompt (mojibake hataya), nayi model fallback list, `thinkingConfig` low, thought parts skip, 404/429/5xx/empty par fallback, saaf error messages. JS syntax check pass.
- **Version** 0.3-voice (versionCode 3).

## Build (30 Dec 2026, 19:27 IST)

- GitHub Actions run **#18** (commit `081bd60`): **PASS** — `gradle testDebugUnitTest assembleDebug` (unit tests + debug APK).
- Release `latest-build`: `app-debug.apk`, **9,892,322 bytes**, sha256 `dec2dae40e70c8193dd6c0369a0b2df314f55f5432d4b5b86ebc11d8deb9ac72`.
- Download: https://github.com/sunderghadiyal-droid/jarvis/releases/download/latest-build/app-debug.apk
- **Note:** CI har baar naye runner par debug key se sign karta hai, isliye purani Pally app ke upar seedha install nahi hoga — **pehle purani Pally uninstall karo, phir naya APK install karo**. (Purani app me koi kaam ka data nahi tha.)

## Vishal ke liye 3 steps

1. Purani **Pally** app uninstall karo, phir naya APK download karke install karo (upar wala link).
2. App kholo → Settings → **AI connection** → Gemini API key paste karo (aistudio.google.com/apikey se free) → **Connection test karo** → "Connected!" dikhna chahiye.
3. Chat me orb ya mic par tap karo → pehli baar **Mic Allow** karo → bolo → Pally bol kar jawab degi. (Settings → Voice me "Awaaz test karo" bhi hai.)

## Abhi bhi khula / confirm karna hai

- **Phone ka brand aur Android version** abhi tak nahi pata — permission screens (Mic, "Allow restricted settings") aur speech/TTS engine isi par depend karte hain.
- Phone par actual test nahi hua (build + unit tests CI me pass; voice device-specific hai).
- Agar phone me Google speech service na ho to app saaf message dikhayegi aur likh kar baat karna kahegi; TTS na ho to Settings → Accessibility → Text-to-speech ka rasta batayegi.
- Phase 3 baaki: Pally backend, phone tools, web search, reminders.
