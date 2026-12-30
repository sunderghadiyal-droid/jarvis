package com.vishal.jarvis.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One persisted chat message. role is "user" or "assistant". */
data class StoredMessage(
    val id: String,
    val role: String,
    val text: String,
    val ts: Long,
    val isError: Boolean = false
)

/** Local-only chat history (JSON file in app-private storage). */
class ChatStore(private val ctx: Context) {
    private val file: File get() = File(ctx.filesDir, "pally_chat.json")

    fun load(): List<StoredMessage> {
        return try {
            if (!file.exists()) return emptyList()
            val arr = JSONArray(file.readText())
            val out = ArrayList<StoredMessage>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    StoredMessage(
                        id = o.optString("id"),
                        role = o.optString("role", "assistant"),
                        text = o.optString("text"),
                        ts = o.optLong("ts"),
                        isError = o.optBoolean("isError", false)
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(items: List<StoredMessage>) {
        try {
            val arr = JSONArray()
            items.takeLast(200).forEach { m ->
                arr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("role", m.role)
                        .put("text", m.text)
                        .put("ts", m.ts)
                        .put("isError", m.isError)
                )
            }
            file.writeText(arr.toString())
        } catch (e: Exception) {
            // keep old file if write fails
        }
    }

    fun clear() {
        try {
            if (file.exists()) file.delete()
        } catch (e: Exception) {
        }
    }

    fun exportJson(): String = file.takeIf { it.exists() }?.readText() ?: "[]"
}
