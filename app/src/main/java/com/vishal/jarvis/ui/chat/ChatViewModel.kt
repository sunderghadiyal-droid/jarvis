package com.vishal.jarvis.ui.chat

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vishal.jarvis.Prefs
import com.vishal.jarvis.data.ActivityLog
import com.vishal.jarvis.data.ChatResult
import com.vishal.jarvis.data.ChatStore
import com.vishal.jarvis.data.PallyChatClient
import com.vishal.jarvis.data.StoredMessage
import com.vishal.jarvis.data.isOnline
import com.vishal.jarvis.ui.orb.PallyOrbState
import com.vishal.jarvis.voice.VoiceController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class UiMessage(
    val id: String,
    val role: String,
    val text: String,
    val ts: Long,
    val isError: Boolean = false
)

data class ChatUiState(
    val messages: List<UiMessage> = emptyList(),
    val loading: Boolean = false,
    val hasKey: Boolean = false,
    val lastFailedText: String? = null,
    val orb: PallyOrbState = PallyOrbState.Idle,
    val partial: String = "",
    val banner: String? = null,
    val listening: Boolean = false,
    val speaking: Boolean = false,
    val sttAvailable: Boolean = true,
    val amplitude: Float = 0f,
    val lastReply: String? = null
)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app.applicationContext
    private val store = ChatStore(ctx)
    private val client = PallyChatClient(ctx)
    private val voice = VoiceController(ctx)

    private val _state = MutableStateFlow(
        ChatUiState(
            messages = store.load().map { UiMessage(it.id, it.role, it.text, it.ts, it.isError) },
            hasKey = Prefs.hasApiKey(ctx),
            sttAvailable = voice.sttAvailable,
            orb = if (isOnline(ctx)) PallyOrbState.Idle else PallyOrbState.Offline
        )
    )
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    init {
        voice.onPhase = { phase ->
            _state.update { s ->
                when (phase) {
                    VoiceController.Phase.Listening -> s.copy(
                        orb = PallyOrbState.Listening,
                        listening = true,
                        speaking = false,
                        banner = null
                    )
                    VoiceController.Phase.Working -> s.copy(
                        orb = PallyOrbState.Transcribing,
                        listening = false
                    )
                    VoiceController.Phase.Speaking -> s.copy(
                        orb = PallyOrbState.Speaking,
                        speaking = true,
                        listening = false
                    )
                    VoiceController.Phase.Idle -> s.copy(
                        orb = when {
                            s.loading -> PallyOrbState.Thinking
                            !isOnline(ctx) -> PallyOrbState.Offline
                            else -> PallyOrbState.Idle
                        },
                        listening = false,
                        speaking = false,
                        amplitude = 0f
                    )
                }
            }
        }
        voice.onPartial = { text ->
            _state.update { it.copy(partial = text, orb = PallyOrbState.Listening) }
        }
        voice.onAmplitude = { a ->
            _state.update { it.copy(amplitude = a) }
        }
        voice.onFinal = { text ->
            _state.update { it.copy(partial = "", listening = false, amplitude = 0f) }
            send(text)
        }
        voice.onError = { msg ->
            showError(msg)
        }
    }

    fun refreshKey() {
        _state.update {
            it.copy(hasKey = Prefs.hasApiKey(ctx), sttAvailable = voice.sttAvailable)
        }
    }

    fun send(text: String) {
        val q = text.trim()
        if (q.isEmpty() || _state.value.loading) return
        val userMsg = UiMessage(UUID.randomUUID().toString(), "user", q, System.currentTimeMillis())
        _state.update {
            it.copy(
                messages = it.messages + userMsg,
                lastFailedText = null,
                banner = null,
                partial = "",
                orb = if (isOnline(ctx)) PallyOrbState.Thinking else PallyOrbState.Offline
            )
        }
        persist()
        ActivityLog.add(ctx, "Sawaal bheja", q.take(80), "chat")
        ask(q)
    }

    /** One tap on the orb or mic: start, finish, or barge-in depending on state. */
    fun onMicTap() {
        val s = _state.value
        refreshKey()
        if (s.loading) return
        when {
            s.speaking || s.orb == PallyOrbState.Speaking -> {
                voice.cancelSpeech()
                _state.update { it.copy(orb = PallyOrbState.Idle, speaking = false, banner = null, partial = "") }
                voice.startListening()
            }
            s.listening -> voice.stopListening()
            else -> {
                _state.update { it.copy(banner = null, partial = "", amplitude = 0f, orb = PallyOrbState.Listening) }
                voice.startListening()
            }
        }
    }

    fun cancelSpeaking() {
        voice.cancelSpeech()
        _state.update {
            it.copy(
                orb = if (!isOnline(ctx)) PallyOrbState.Offline else PallyOrbState.Idle,
                speaking = false
            )
        }
    }

    fun speakAgain(text: String) {
        _state.update { it.copy(banner = null, orb = PallyOrbState.Speaking) }
        voice.speak(text)
    }

    fun micDenied() {
        _state.update {
            it.copy(
                banner = "Mic permission nahi mili. Phone Settings → Apps → Pally → Permissions → Microphone → Allow karo, phir tap karo.",
                orb = PallyOrbState.Error,
                listening = false
            )
        }
    }

    fun clearBanner() {
        _state.update { s ->
            s.copy(
                banner = null,
                orb = if (s.orb == PallyOrbState.Error) {
                    if (isOnline(ctx)) PallyOrbState.Idle else PallyOrbState.Offline
                } else s.orb
            )
        }
    }

    fun onOrbErrorTimeout() {
        _state.update { s ->
            if (s.orb != PallyOrbState.Error) s
            else s.copy(orb = if (isOnline(ctx)) PallyOrbState.Idle else PallyOrbState.Offline)
        }
    }

    private fun showError(msg: String) {
        _state.update {
            it.copy(
                banner = msg,
                orb = PallyOrbState.Error,
                listening = false,
                speaking = false,
                partial = "",
                amplitude = 0f
            )
        }
        ActivityLog.add(ctx, "Voice problem", msg.take(80), "error")
    }

    private fun ask(question: String) {
        val nonError = _state.value.messages.filter { !it.isError }
        val history = nonError.dropLast(1).takeLast(12).map {
            PallyChatClient.Turn(if (it.role == "user") "user" else "assistant", it.text)
        }
        if (!isOnline(ctx)) {
            appendError("Internet nahi hai. Online hone par phir try karo.", question)
            return
        }
        if (!Prefs.hasApiKey(ctx)) {
            _state.update { it.copy(hasKey = false) }
            appendError("Gemini API key set nahi hai. Settings → AI connection kholo aur key daalo.", question)
            return
        }
        _state.update { it.copy(loading = true, orb = PallyOrbState.Thinking) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { client.ask(history, question) }
            when (result) {
                is ChatResult.Ok -> {
                    val m = UiMessage(UUID.randomUUID().toString(), "assistant", result.text, System.currentTimeMillis())
                    _state.update {
                        it.copy(
                            messages = it.messages + m,
                            loading = false,
                            lastFailedText = null,
                            lastReply = result.text,
                            orb = PallyOrbState.Speaking
                        )
                    }
                    persist()
                    ActivityLog.add(ctx, "PALLY ka jawab", result.text.take(80) + " [" + result.model + "]", "chat")
                    voice.speak(result.text)
                }
                is ChatResult.Err -> {
                    _state.update { it.copy(loading = false) }
                    appendError(result.message, question)
                }
            }
        }
    }

    private fun appendError(message: String, question: String) {
        val m = UiMessage(UUID.randomUUID().toString(), "assistant", message, System.currentTimeMillis(), isError = true)
        _state.update {
            it.copy(
                messages = it.messages + m,
                loading = false,
                lastFailedText = question,
                orb = PallyOrbState.Error
            )
        }
        persist()
        ActivityLog.add(ctx, "Chat error", message.take(80), "error")
    }

    fun retry() {
        val s = _state.value
        val q = s.lastFailedText ?: return
        if (s.loading) return
        val cleaned = s.messages.dropLastWhile { it.isError }
        _state.update { it.copy(messages = cleaned, orb = PallyOrbState.Thinking) }
        persist()
        ask(q)
    }

    fun newChat() {
        voice.cancel()
        store.clear()
        _state.update {
            it.copy(
                messages = emptyList(),
                lastFailedText = null,
                banner = null,
                partial = "",
                orb = if (isOnline(ctx)) PallyOrbState.Idle else PallyOrbState.Offline
            )
        }
        ActivityLog.add(ctx, "Nayi chat shuru", "", "chat")
    }

    private fun persist() {
        store.save(_state.value.messages.map { StoredMessage(it.id, it.role, it.text, it.ts, it.isError) })
    }

    override fun onCleared() {
        voice.shutdown()
        super.onCleared()
    }
}
