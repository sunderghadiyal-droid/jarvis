package com.vishal.jarvis.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Tap-to-talk voice engine:
 *  - SpeechRecognizer (hi-IN, partial results) for input
 *  - TextToSpeech (hi-IN, English fallback) for output
 *  - barge-in: starting to listen cancels any pending or running speech
 * No streaming and no wake word (later phases).
 */
class VoiceController(private val ctx: Context) {

    enum class Phase { Idle, Listening, Working, Speaking }

    var onPhase: ((Phase) -> Unit)? = null
    var onPartial: ((String) -> Unit)? = null
    var onFinal: ((String) -> Unit)? = null
    var onError: ((String) -> Unit)? = null
    var onAmplitude: ((Float) -> Unit)? = null

    private val main = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var listening = false
    private var seq = 0

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitTried = false
    private var pendingSpeak: String? = null
    private var speaking = false

    private var stopRunnable: Runnable? = null
    private var guardRunnable: Runnable? = null

    val sttAvailable: Boolean
        get() = try {
            SpeechRecognizer.isRecognitionAvailable(ctx)
        } catch (e: Exception) {
            false
        }

    val isSpeaking: Boolean
        get() = speaking

    // ---------- Text to speech ----------

    fun initTts() {
        if (tts != null || ttsInitTried) return
        ttsInitTried = true
        try {
            tts = TextToSpeech(ctx.applicationContext) { status ->
                main.post {
                    val t = tts
                    if (status == TextToSpeech.SUCCESS && t != null) {
                        applyLanguage(t)
                        try {
                            t.setSpeechRate(0.98f)
                            t.setPitch(1.04f)
                        } catch (e: Exception) {
                        }
                        try {
                            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                                override fun onStart(utteranceId: String?) {
                                    main.post {
                                        speaking = true
                                        onPhase?.invoke(Phase.Speaking)
                                    }
                                }

                                override fun onDone(utteranceId: String?) {
                                    main.post {
                                        speaking = false
                                        onPhase?.invoke(Phase.Idle)
                                    }
                                }

                                @Deprecated("Deprecated in Java")
                                override fun onError(utteranceId: String?) {
                                    main.post {
                                        speaking = false
                                        onPhase?.invoke(Phase.Idle)
                                    }
                                }

                                override fun onError(utteranceId: String?, errorCode: Int) {
                                    main.post {
                                        speaking = false
                                        onPhase?.invoke(Phase.Idle)
                                    }
                                }
                            })
                        } catch (e: Exception) {
                        }
                        ttsReady = true
                        val p = pendingSpeak
                        pendingSpeak = null
                        if (!p.isNullOrBlank()) speakNow(p)
                    } else {
                        ttsReady = false
                        pendingSpeak = null
                        onError?.invoke("Phone me Text-to-Speech engine nahi mila. Settings → Accessibility → Text-to-speech me Google Speech Recognition & Synthesis on karo, phir try karo.")
                    }
                }
            }
        } catch (e: Exception) {
            ttsInitTried = false
            onError?.invoke("Phone me Text-to-Speech shuru nahi ho paya.")
        }
    }

    private fun applyLanguage(t: TextToSpeech): Boolean {
        val tries = ArrayList<Locale>()
        tries.add(Locale("hi", "IN"))
        tries.add(Locale("hi"))
        tries.add(Locale("en", "IN"))
        tries.add(Locale.US)
        for (loc in tries) {
            try {
                val r = t.setLanguage(loc)
                if (r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED) return true
            } catch (e: Exception) {
            }
        }
        return false
    }

    fun speak(text: String) {
        val clean = cleanForSpeech(text)
        if (clean.isBlank()) {
            onPhase?.invoke(Phase.Idle)
            return
        }
        if (tts == null) initTts()
        if (!ttsReady) {
            pendingSpeak = clean
            return
        }
        speakNow(clean)
    }

    private fun speakNow(text: String) {
        val t = tts ?: return
        try {
            t.stop()
            speaking = true
            onPhase?.invoke(Phase.Speaking)
            t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pally_" + System.currentTimeMillis())
        } catch (e: Exception) {
            speaking = false
            onPhase?.invoke(Phase.Idle)
            onError?.invoke("Awaaz nahi chal payi. Ek baar phir try karo.")
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (e: Exception) {
        }
        speaking = false
    }

    /** Barge-in friendly: drops any queued speech as well as the running one. */
    fun cancelSpeech() {
        pendingSpeak = null
        stopSpeaking()
    }

    // ---------- Speech to text ----------

    @Suppress("DEPRECATION")
    fun startListening() {
        if (!sttAvailable) {
            onError?.invoke("Phone me Google speech service nahi mili. Settings → Apps → Google → Speech recognition on karo, ya Play Store se 'Speech Recognition & Synthesis' install karo. Tab tak likh kar baat karo.")
            return
        }
        cancelSpeech()
        destroyRecognizer()
        val mySeq = ++seq
        val r = try {
            SpeechRecognizer.createSpeechRecognizer(ctx)
        } catch (e: Exception) {
            null
        }
        if (r == null) {
            onError?.invoke("Speech recognizer shuru nahi ho paya. Ek baar phir try karo.")
            return
        }
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                if (mySeq != seq) return
                onPhase?.invoke(Phase.Listening)
            }

            override fun onBeginningOfSpeech() {}

            override fun onRmsChanged(rmsdB: Float) {
                if (mySeq != seq) return
                onAmplitude?.invoke(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
            }

            override fun onBufferReceived(buffer: ByteArray?) {}

            override fun onEndOfSpeech() {
                if (mySeq != seq) return
                listening = false
                cancelStopTimer()
                onAmplitude?.invoke(0f)
                onPhase?.invoke(Phase.Working)
                scheduleResultGuard(mySeq)
            }

            override fun onError(error: Int) {
                if (mySeq != seq) return
                listening = false
                cancelTimers()
                onAmplitude?.invoke(0f)
                destroyRecognizer()
                onError?.invoke(listenErrorMessage(error))
            }

            override fun onResults(results: Bundle?) {
                if (mySeq != seq) return
                listening = false
                cancelTimers()
                onAmplitude?.invoke(0f)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                destroyRecognizer()
                if (text.isBlank()) {
                    onError?.invoke("Kuch sunai nahi diya. Mic ke paas bolke phir tap karo.")
                } else {
                    onFinal?.invoke(text)
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                if (mySeq != seq) return
                val text = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (text.isNotEmpty()) onPartial?.invoke(text)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
        }
        try {
            r.startListening(intent)
            listening = true
            onPhase?.invoke(Phase.Listening)
            scheduleStopTimer(mySeq)
        } catch (e: Exception) {
            listening = false
            destroyRecognizer()
            onError?.invoke("Mic shuru nahi ho paya. Mic permission check karke phir tap karo.")
        }
    }

    /** Finish listening now; onResults delivers whatever was heard. */
    fun stopListening() {
        if (!listening || recognizer == null) return
        cancelStopTimer()
        try {
            recognizer?.stopListening()
        } catch (e: Exception) {
        }
        scheduleResultGuard(seq)
    }

    /** Abort listening without sending anything. */
    fun cancel() {
        cancelTimers()
        destroyRecognizer()
        cancelSpeech()
        onPhase?.invoke(Phase.Idle)
    }

    fun shutdown() {
        cancelTimers()
        destroyRecognizer()
        stopSpeaking()
        try {
            tts?.shutdown()
        } catch (e: Exception) {
        }
        tts = null
        ttsReady = false
        ttsInitTried = false
        pendingSpeak = null
        onPhase = null
        onPartial = null
        onFinal = null
        onError = null
        onAmplitude = null
    }

    private fun scheduleStopTimer(mySeq: Int) {
        cancelStopTimer()
        val run = Runnable {
            if (mySeq != seq) return@Runnable
            if (listening && recognizer != null) {
                try {
                    recognizer?.stopListening()
                } catch (e: Exception) {
                }
                scheduleResultGuard(mySeq)
            }
        }
        stopRunnable = run
        main.postDelayed(run, 18000L)
    }

    private fun scheduleResultGuard(mySeq: Int) {
        cancelGuard()
        val run = Runnable {
            if (mySeq != seq) return@Runnable
            if (recognizer != null) {
                destroyRecognizer()
                onAmplitude?.invoke(0f)
                onError?.invoke("Jawab nahi aaya. Ek baar phir tap karke bolo.")
            }
        }
        guardRunnable = run
        main.postDelayed(run, 7000L)
    }

    private fun cancelStopTimer() {
        stopRunnable?.let { main.removeCallbacks(it) }
        stopRunnable = null
    }

    private fun cancelGuard() {
        guardRunnable?.let { main.removeCallbacks(it) }
        guardRunnable = null
    }

    private fun cancelTimers() {
        cancelStopTimer()
        cancelGuard()
    }

    private fun destroyRecognizer() {
        seq++
        val r = recognizer
        recognizer = null
        listening = false
        if (r != null) {
            try {
                r.setRecognitionListener(null)
            } catch (e: Exception) {
            }
            try {
                r.cancel()
            } catch (e: Exception) {
            }
            try {
                r.destroy()
            } catch (e: Exception) {
            }
        }
    }

    private fun listenErrorMessage(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "Internet slow hai, speech service tak nahi pahuncha. Phir try karo."
        SpeechRecognizer.ERROR_NETWORK -> "Speech service ke liye internet nahi mil raha. Connection check karo."
        SpeechRecognizer.ERROR_AUDIO -> "Mic se aawaz record nahi ho payi. Koi aur app mic use kar raha ho to band karke try karo."
        SpeechRecognizer.ERROR_SERVER -> "Speech service ne jawab nahi diya. Ek baar phir try karo."
        SpeechRecognizer.ERROR_CLIENT -> "Speech service se connection toot gaya. Phir try karo."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Kuch sunai nahi diya. Tap karke saaf bolo."
        SpeechRecognizer.ERROR_NO_MATCH -> "Samajh nahi aaya. Thoda dheere aur saaf bolke phir try karo."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Mic abhi busy hai. Ek second ruk ke phir tap karo."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission nahi mili. Settings me Mic Allow karo, phir tap karo."
        12 -> "Phone par Hindi speech service nahi hai. Google app me Hindi speech download karo."
        13 -> "Hindi speech language abhi available nahi hai. Device ki speech settings check karo."
        else -> "Aawaz samajhne me dikkat aayi (code " + error + "). Phir try karo."
    }

    private fun cleanForSpeech(text: String): String {
        var s = text
        s = s.replace("**", "").replace("*", "").replace("`", "").replace("#", "")
        s = s.replace("_", " ")
        return s.trim()
    }
}
