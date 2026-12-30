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
    val lastFailedText: String? = null
)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val ctx: Context = app.applicationContext
    private val store = ChatStore(ctx)
    private val client = PallyChatClient(ctx)

    private val _state = MutableStateFlow(
        ChatUiState(
            messages = store.load().map { UiMessage(it.id, it.role, it.text, it.ts, it.isError) },
            hasKey = Prefs.hasApiKey(ctx)
        )
    )
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    fun refreshKey() {
        _state.update { it.copy(hasKey = Prefs.hasApiKey(ctx)) }
    }

    fun send(text: String) {
        val q = text.trim()
        if (q.isEmpty() || _state.value.loading) return
        val userMsg = UiMessage(UUID.randomUUID().toString(), "user", q, System.currentTimeMillis())
        _state.update { it.copy(messages = it.messages + userMsg, lastFailedText = null) }
        persist()
        ActivityLog.add(ctx, "Sawaal bheja", q.take(80), "chat")
        ask(q)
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
            appendError("Gemini API key set nahi hai. Settings me AI connection kholo aur key daalo.", question)
            return
        }
        _state.update { it.copy(loading = true) }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { client.ask(history, question) }
            when (result) {
                is ChatResult.Ok -> {
                    val m = UiMessage(UUID.randomUUID().toString(), "assistant", result.text, System.currentTimeMillis())
                    _state.update { it.copy(messages = it.messages + m, loading = false, lastFailedText = null) }
                    persist()
                    ActivityLog.add(ctx, "PALLY ka jawab", result.text.take(80), "chat")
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
        _state.update { it.copy(messages = it.messages + m, loading = false, lastFailedText = question) }
        persist()
        ActivityLog.add(ctx, "Chat error", message.take(80), "error")
    }

    fun retry() {
        val s = _state.value
        val q = s.lastFailedText ?: return
        if (s.loading) return
        val cleaned = s.messages.dropLastWhile { it.isError }
        _state.update { it.copy(messages = cleaned) }
        persist()
        ask(q)
    }

    fun newChat() {
        store.clear()
        _state.update { it.copy(messages = emptyList(), lastFailedText = null) }
        ActivityLog.add(ctx, "Nayi chat shuru", "", "chat")
    }

    private fun persist() {
        store.save(_state.value.messages.map { StoredMessage(it.id, it.role, it.text, it.ts, it.isError) })
    }
}
