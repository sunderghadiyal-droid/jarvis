package com.vishal.jarvis.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class ActivityEvent(
    val id: String,
    val ts: Long,
    val title: String,
    val detail: String,
    val kind: String
)

/** Real local audit log of what Pally did on this device. Newest first. */
object ActivityLog {
    private fun file(ctx: Context) = File(ctx.filesDir, "pally_activity.json")

    fun load(ctx: Context): List<ActivityEvent> {
        return try {
            val f = file(ctx)
            if (!f.exists()) return emptyList()
            val arr = JSONArray(f.readText())
            val out = ArrayList<ActivityEvent>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    ActivityEvent(
                        id = o.optString("id"),
                        ts = o.optLong("ts"),
                        title = o.optString("title"),
                        detail = o.optString("detail"),
                        kind = o.optString("kind", "info")
                    )
                )
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun add(ctx: Context, title: String, detail: String, kind: String = "info") {
        try {
            val list = ArrayList(load(ctx))
            list.add(0, ActivityEvent(UUID.randomUUID().toString(), System.currentTimeMillis(), title, detail, kind))
            val arr = JSONArray()
            list.take(200).forEach { e ->
                arr.put(
                    JSONObject()
                        .put("id", e.id)
                        .put("ts", e.ts)
                        .put("title", e.title)
                        .put("detail", e.detail)
                        .put("kind", e.kind)
                )
            }
            file(ctx).writeText(arr.toString())
        } catch (e: Exception) {
        }
    }

    fun tail(ctx: Context, n: Int): List<ActivityEvent> = load(ctx).take(n)

    fun clear(ctx: Context) {
        try {
            val f = file(ctx)
            if (f.exists()) f.delete()
        } catch (e: Exception) {
        }
    }

    fun exportJson(ctx: Context): String = file(ctx).takeIf { it.exists() }?.readText() ?: "[]"
}
