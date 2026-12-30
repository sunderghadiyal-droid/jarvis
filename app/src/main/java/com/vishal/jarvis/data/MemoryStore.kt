package com.vishal.jarvis.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class MemoryItem(
    val id: String,
    val text: String,
    val kind: String,
    val source: String,
    val createdAt: Long,
    val enabled: Boolean
)

object MemoryKinds {
    const val FACT = "FACT"
    const val INFERRED = "INFERRED"
    const val TEMPORARY = "TEMPORARY"

    fun label(kind: String): String = when (kind) {
        FACT -> "Saved fact"
        INFERRED -> "Inferred preference"
        TEMPORARY -> "Temporary context"
        else -> kind
    }
}

/** User-controlled memory, stored locally only. */
class MemoryStore(private val ctx: Context) {
    private fun file() = File(ctx.filesDir, "pally_memories.json")

    fun load(): List<MemoryItem> {
        return try {
            val f = file()
            if (!f.exists()) return emptyList()
            val arr = JSONArray(f.readText())
            val out = ArrayList<MemoryItem>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    MemoryItem(
                        id = o.optString("id"),
                        text = o.optString("text"),
                        kind = o.optString("kind", MemoryKinds.FACT),
                        source = o.optString("source"),
                        createdAt = o.optLong("createdAt"),
                        enabled = o.optBoolean("enabled", true)
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(items: List<MemoryItem>) {
        try {
            val arr = JSONArray()
            items.forEach { m ->
                arr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("text", m.text)
                        .put("kind", m.kind)
                        .put("source", m.source)
                        .put("createdAt", m.createdAt)
                        .put("enabled", m.enabled)
                )
            }
            file().writeText(arr.toString())
        } catch (e: Exception) {
        }
    }

    fun add(text: String, kind: String, source: String): MemoryItem {
        val item = MemoryItem(UUID.randomUUID().toString(), text.trim(), kind, source.trim(), System.currentTimeMillis(), true)
        save(load() + item)
        return item
    }

    fun update(item: MemoryItem) {
        save(load().map { if (it.id == item.id) item else it })
    }

    fun toggle(id: String, enabled: Boolean) {
        save(load().map { if (it.id == id) it.copy(enabled = enabled) else it })
    }

    fun delete(id: String) {
        save(load().filter { it.id != id })
    }

    fun deleteAll() {
        save(emptyList())
    }

    fun exportJson(): String = file().takeIf { it.exists() }?.readText() ?: "[]"

    fun count(): Int = load().size
}
