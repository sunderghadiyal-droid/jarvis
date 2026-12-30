package com.vishal.jarvis.data

import android.content.Context
import com.vishal.jarvis.Prefs
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

sealed interface ChatResult {
    data class Ok(val text: String) : ChatResult
    data class Err(val kind: ErrKind, val message: String) : ChatResult
}

enum class ErrKind { NO_KEY, OFFLINE, AUTH, RATE, SERVER, BAD_REQUEST, PARSE, UNKNOWN }

/**
 * Interim Phase 1 chat client: plain Gemini REST generateContent (no phone tools, no search).
 * Phase 3 replaces this with the authenticated Pally backend + typed tool registry.
 */
class PallyChatClient(private val ctx: Context) {

    data class Turn(val role: String, val text: String) // role: "user" or "assistant"

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        Tum PALLY ho, Vishal ke Android phone par ek personal AI assistant.
        Hinglish me jawab do: Hindi grammar, English words jahan natural lagein.
        Chhota aur seedha jawab: 2 se 5 line, koi markdown heading ya table nahi.
        Sach batao: jo pata nahi wo saaf bolo ki pata nahi, banao mat.
        Abhi tumhare paas phone ke tools, web search ya reminders nahi hain. Agar user waisa kaam maange to batao ki wo Phase 3 me aayega.
    """.trimIndent()

    fun ask(history: List<Turn>, userText: String): ChatResult {
        val key = Prefs.apiKey(ctx)
        if (key.isBlank()) {
            return ChatResult.Err(ErrKind.NO_KEY, "Gemini API key set nahi hai. Settings me AI connection kholo aur key daalo.")
        }
        val model = Prefs.model(ctx)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"

        val contents = JSONArray()
        history.takeLast(12).forEach { t ->
            contents.put(
                JSONObject()
                    .put("role", if (t.role == "user") "user" else "model")
                    .put("parts", JSONArray().put(JSONObject().put("text", t.text)))
            )
        }
        contents.put(
            JSONObject()
                .put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userText)))
        )

        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put("contents", contents)
            .put("generationConfig", JSONObject().put("temperature", 0.7))

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", key)
            .post(body.toString().toRequestBody(jsonType))
            .build()

        return try {
            http.newCall(request).execute().use { r ->
                val code = r.code
                val raw = r.body?.string() ?: ""
                if (code != 200) return errorFor(code, raw)
                val json = try {
                    JSONObject(raw)
                } catch (e: Exception) {
                    return ChatResult.Err(ErrKind.PARSE, "Jawab samajh nahi aaya. Ek baar phir try karo.")
                }
                val parts = json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?: return ChatResult.Err(ErrKind.PARSE, "Gemini se koi jawab nahi aaya. Ek baar phir try karo.")
                val sb = StringBuilder()
                for (i in 0 until parts.length()) {
                    val p = parts.optJSONObject(i) ?: continue
                    val t = p.optString("text", "")
                    if (t.isNotEmpty()) sb.append(t)
                }
                val text = sb.toString().trim()
                if (text.isEmpty()) return ChatResult.Err(ErrKind.PARSE, "Gemini ne khaali jawab diya. Ek baar phir try karo.")
                ChatResult.Ok(text)
            }
        } catch (e: Exception) {
            ChatResult.Err(ErrKind.OFFLINE, "Internet nahi mil raha ya Gemini tak nahi pahuncha. Connection check karke phir try karo.")
        }
    }

    private fun errorFor(code: Int, raw: String): ChatResult {
        val msg = try {
            JSONObject(raw).optJSONObject("error")?.optString("message") ?: ""
        } catch (e: Exception) {
            ""
        }
        return when (code) {
            400 -> if (raw.contains("API key", ignoreCase = true) || raw.contains("API_KEY", ignoreCase = true)) {
                ChatResult.Err(ErrKind.AUTH, "API key galat lag rahi hai. Settings me key check karo.")
            } else {
                ChatResult.Err(ErrKind.BAD_REQUEST, "Request fail hui (400). Settings me model ka naam check karo.")
            }
            401, 403 -> ChatResult.Err(ErrKind.AUTH, "API key ka access nahi mila. Settings me key dobara daalo.")
            404 -> ChatResult.Err(ErrKind.BAD_REQUEST, "Ye model nahi mila. Settings me model ka naam badlo.")
            429 -> ChatResult.Err(ErrKind.RATE, "Aaj ki free limit khatam ho gayi. Thodi der baad try karo.")
            500, 502, 503, 504 -> ChatResult.Err(ErrKind.SERVER, "Gemini abhi busy hai. Ek baar phir try karo.")
            else -> ChatResult.Err(ErrKind.UNKNOWN, "Kuch galat ho gaya (code " + code + ")." + if (msg.isNotBlank()) " " + msg.take(120) else "")
        }
    }
}
