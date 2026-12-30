package com.vishal.jarvis

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class JarvisService : Service(), RecognitionListener {

    companion object {
        const val ACTION_START = "com.vishal.jarvis.action.START"
        const val ACTION_LISTEN = "com.vishal.jarvis.action.LISTEN"
        const val ACTION_STOP = "com.vishal.jarvis.action.STOP"
        private const val CHANNEL_ID = "jarvis_core"
        private const val NOTIF_ID = 42
        private const val MODE_WAKE = 0
        private const val MODE_COMMAND = 1

        @Volatile
        var running: Boolean = false
            private set
    }

    private val main = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(Dispatchers.Main)
    private val gemini by lazy { GeminiClient(applicationContext) }

    private var speech: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var tone: ToneGenerator? = null
    private var mode = MODE_WAKE
    private var busy = false
    private var listening = false
    private var destroyed = false

    override fun onCreate() {
        super.onCreate()
        running = true
        destroyed = false
        createChannel()
        tone = try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 60)
        } catch (e: Exception) {
            null
        }
        initTts()
        if (SpeechRecognizer.isRecognitionAvailable(this)) {
            speech = SpeechRecognizer.createSpeechRecognizer(this)
            speech?.setRecognitionListener(this)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        if (action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            ServiceCompat.startForeground(
                this,
                NOTIF_ID,
                buildNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
            )
        } catch (e: Exception) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (action == ACTION_LISTEN) {
            busy = false
            startListening(MODE_COMMAND)
        } else if (!listening && !busy) {
            if (Prefs.wakeWord(this)) startListening(MODE_WAKE) else startListening(MODE_COMMAND)
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        destroyed = true
        running = false
        main.removeCallbacksAndMessages(null)
        try {
            speech?.destroy()
        } catch (e: Exception) {
        }
        speech = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
        }
        tts = null
        try {
            tone?.release()
        } catch (e: Exception) {
        }
        tone = null
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(CHANNEL_ID, "Jarvis", NotificationManager.IMPORTANCE_LOW)
            ch.description = "Jarvis ka listening status"
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(ch)
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val listenIntent = PendingIntent.getService(
            this, 1, Intent(this, JarvisService::class.java).setAction(ACTION_LISTEN),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 2, Intent(this, JarvisService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Jarvis")
            .setContentText("Bolo \"Hello Jarvis\" ya yahan Suno dabao")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, "Suno", listenIntent)
            .addAction(0, "Band", stopIntent)
            .build()
    }

    private fun initTts() {
        tts = TextToSpeech(this) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            val t = tts
            if (ttsReady && t != null) {
                val hi = Locale("hi", "IN")
                val res = t.setLanguage(hi)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    t.setLanguage(Locale.getDefault())
                }
                t.setSpeechRate(1.0f)
                t.setPitch(1.0f)
                t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        main.post { onSpeakDone() }
                    }
                    override fun onError(utteranceId: String?) {
                        main.post { onSpeakDone() }
                    }
                })
            }
        }
    }

    private fun speak(text: String) {
        val t = tts
        if (text.isBlank() || t == null || !ttsReady) {
            main.postDelayed({ onSpeakDone() }, 1200)
            return
        }
        val params = Bundle()
        t.speak(text, TextToSpeech.QUEUE_FLUSH, params, "jarvis_" + System.currentTimeMillis())
    }

    private fun onSpeakDone() {
        if (destroyed) return
        busy = false
        if (Prefs.wakeWord(this)) {
            startListening(MODE_WAKE)
        } else {
            listening = false
        }
    }

    private fun startListening(m: Int) {
        if (destroyed || busy) return
        val sr = speech ?: return
        mode = m
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Prefs.lang(this@JarvisService))
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
        }
        listening = true
        try {
            sr.startListening(intent)
        } catch (e: Exception) {
            listening = false
            main.postDelayed({ if (!destroyed && !busy) startListening(mode) }, 800)
        }
    }

    private fun restartLater(delayMs: Long) {
        if (destroyed || busy) return
        listening = false
        main.postDelayed({ if (!destroyed && !busy) startListening(mode) }, delayMs)
    }

    private fun beep() {
        try {
            tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
        } catch (e: Exception) {
        }
    }

    private fun process(command: String) {
        busy = true
        listening = false
        try {
            speech?.cancel()
        } catch (e: Exception) {
        }
        scope.launch {
            val reply = withContext(Dispatchers.IO) {
                try {
                    gemini.ask(command)
                } catch (e: Exception) {
                    "Kuch gadbad ho gayi: " + (e.message ?: "")
                }
            }
            if (!destroyed) speak(reply)
        }
    }

    private fun firstResult(bundle: Bundle?): String? {
        val list = bundle?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION) ?: return null
        return if (list.isEmpty()) null else list[0]
    }

    private fun containsWake(text: String): Boolean {
        val t = text.lowercase()
        val words = listOf("jarvis", "jarvish", "jarwis", "pally", "जार्विस", "जारविस", "पॉली", "पाली")
        return words.any { t.contains(it) }
    }

    private fun stripWake(text: String): String {
        var t = text.trim()
        val words = listOf(
            "hello jarvis", "hey jarvis", "ok jarvis", "hello pally", "hey pally",
            "jarvis", "jarvish", "pally", "जार्विस", "जारविस", "पॉली", "पाली"
        )
        var changed = true
        while (changed) {
            changed = false
            val low = t.lowercase()
            for (w in words) {
                if (low.startsWith(w)) {
                    t = t.substring(w.length).trimStart(',', '।', ' ').trim()
                    changed = true
                    break
                }
            }
        }
        return t
    }

    // ---- RecognitionListener ----

    override fun onReadyForSpeech(params: Bundle?) {}
    override fun onBeginningOfSpeech() {}
    override fun onRmsChanged(rmsdB: Float) {}
    override fun onBufferReceived(buffer: ByteArray?) {}
    override fun onEndOfSpeech() {}
    override fun onEvent(eventType: Int, params: Bundle?) {}

    override fun onPartialResults(partialResults: Bundle?) {
        val heard = firstResult(partialResults) ?: return
        if (mode == MODE_WAKE && !busy && containsWake(heard)) {
            mode = MODE_COMMAND
            beep()
        }
    }

    override fun onResults(results: Bundle?) {
        if (busy) return
        val heard = (firstResult(results) ?: "").trim()
        if (mode == MODE_COMMAND) {
            val command = stripWake(heard)
            if (command.length >= 2) {
                process(command)
            } else {
                restartLater(250)
            }
            return
        }
        if (containsWake(heard)) {
            val command = stripWake(heard)
            if (command.length >= 2) {
                process(command)
            } else {
                mode = MODE_COMMAND
                beep()
                restartLater(150)
            }
        } else {
            restartLater(300)
        }
    }

    override fun onError(error: Int) {
        if (busy) return
        when (error) {
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                listening = false
            }
            SpeechRecognizer.ERROR_NO_MATCH,
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                mode = MODE_WAKE
                restartLater(300)
            }
            else -> restartLater(900)
        }
    }
}
