package com.vishal.jarvis.data

import android.content.Context
import com.vishal.jarvis.Prefs
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

sealed interface ChatResult {
    data class Ok(val text: String, val model: String = "") : ChatResult
    data class Err(val kind: ErrKind, val message: String) : ChatResult
}

enum class ErrKind { NO_KEY, OFFLINE, TIMEOUT, AUTH, RATE, SERVER, BAD_REQUEST, PARSE, UNKNOWN }

/**
 * Gemini REST generateContent client (v1beta).
 * Verified working with a free-tier key on 30 Dec 2026:
 *   gemini-3.5-flash-lite (default), gemini-3.1-flash-lite, gemini-flash-lite-latest.
 * gemini-2.5-* is 404 for new keys and gemini-3.8-flash is often 503, so neither is in the chain.
 */
class PallyChatClient(private val ctx: Context) {

    data class Turn(val role: String, val text: String)

    companion object {
        val FALLBACK_CHAIN = listOf(
            "gemini-3.5-flash-lite",
            "gemini-3.1-flash-lite",
            "gemini-flash-lite-latest"
        )

        fun modelChain(preferred: String): List<String> {
            val out = ArrayList<String>()
            val p = preferred.trim()
            if (p.isNotEmpty()) out.add(p)
            FALLBACK_CHAIN.forEach { if (it != p) out.add(it) }
            return out
        }
    }

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    private val systemPrompt = """
        Tum PALLY ho, Vishal ke Android phone par uski personal AI assistant.
        Hinglish me jawab do: Hindi grammar, English words jahan natural lagein.
        Jawab chhota aur bolne layak rakho: 1 se 3 chhote vaakya, koi markdown heading, table ya bullet nahi.
        Sach batao: jo pata nahi wo saaf bolo ki pata nahi, banao mat.
        Abhi tumhare paas phone ke tools, web search ya reminders nahi hain. Agar user waisa kaam maange to batao ki wo Phase 3 me aayega.
    """.trimIndent()

    fun ask(
        history: List<Turn>,
        userText: String,
        keyOverride: String? = null,
        modelOverride: String? = null
    ): ChatResult {
        val key = (keyOverride ?: Prefs.apiKey(ctx)).trim()
        if (key.isBlank()) {
            return ChatResult.Err(ErrKind.NO_KEY, "Gemini API key set nahi hai. Settings → AI connection kholo aur key daalo.")
        }
        val chain = modelChain(modelOverride ?: Prefs.model(ctx))
        var lastErr: ChatResult.Err = ChatResult.Err(ErrKind.UNKNOWN, "Kuch galat ho gaya.")
        for (m in chain) {
            when (val r = callModel(key, m, history, userText, withThinkingConfig = true)) {
                is ChatResult.Ok -> return r
                is ChatResult.Err -> {
                    if (r.kind == ErrKind.AUTH || r.kind == ErrKind.NO_KEY || r.kind == ErrKind.OFFLINE || r.kind == ErrKind.TIMEOUT) return r
                    lastErr = r
                }
            }
        }
        return lastErr
    }

    private fun looksLikeKeyError(raw: String): Boolean {
        val r = raw.lowercase()
        return r.contains("api key") || r.contains("api_key") || r.contains("api-key") || r.contains("permission_denied") || r.contains("invalid api")
    }

    private fun callModel(
        key: String,
        model: String,
        history: List<Turn>,
        userText: String,
        withThinkingConfig: Boolean
    ): ChatResult {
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

        val genConfig = JSONObject()
            .put("temperature", 0.7)
            .put("maxOutputTokens", 512)
        if (withThinkingConfig) {
            genConfig.put("thinkingConfig", JSONObject().put("thinkingLevel", "low"))
        }

        val body = JSONObject()
            .put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            .put("contents", contents)
            .put("generationConfig", genConfig)

        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", key)
            .post(body.toString().toRequestBody(jsonType))
            .build()

        return try {
            http.newCall(request).execute().use { r ->
                val code = r.code
                val raw = r.body?.string() ?: ""
                if (code != 200) {
                    // Some models reject thinkingConfig with a 400; retry once without it.
                    if (code == 400 && withThinkingConfig && !looksLikeKeyError(raw)) {
                        return callModel(key, model, history, userText, withThinkingConfig = false)
                    }
                    return errorFor(code, raw, model)
                }
                parseOk(raw, model)
            }
        } catch (e: SocketTimeoutException) {
            ChatResult.Err(ErrKind.TIMEOUT, "Gemini se jawab aane me bahut time lag raha hai. Thodi der baad phir try karo.")
        } catch (e: UnknownHostException) {
            ChatResult.Err(ErrKind.OFFLINE, "Internet nahi mil raha. Connection check karke phir try karo.")
        } catch (e: Exception) {
            ChatResult.Err(ErrKind.OFFLINE, "Internet nahi mil raha ya Gemini tak nahi pahuncha. Connection check karke phir try karo.")
        }
    }

    private fun parseOk(raw: String, model: String): ChatResult {
        val json = try {
            JSONObject(raw)
        } catch (e: Exception) {
            return ChatResult.Err(ErrKind.PARSE, "Jawab samajh nahi aaya. Ek baar phir try karo.")
        }
        val cand = json.optJSONArray("candidates")?.optJSONObject(0)
            ?: return ChatResult.Err(ErrKind.PARSE, "Gemini se koi jawab nahi aaya. Ek baar phir try karo.")
        val finish = cand.optString("finishReason", "")
        val parts = cand.optJSONObject("content")?.optJSONArray("parts")
        val sb = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                if (p.optBoolean("thought", false)) continue
                val t = p.optString("text", "")
                if (t.isNotEmpty()) sb.append(t)
            }
        }
        val text = sb.toString().trim()
        if (text.isEmpty()) {
            return if (finish == "MAX_TOKENS") {
                ChatResult.Err(ErrKind.PARSE, "Jawab beech me kat gaya. Ek baar phir try karo.")
            } else {
                ChatResult.Err(ErrKind.PARSE, "Gemini ne khaali jawab diya. Ek baar phir try karo.")
            }
        }
        return ChatResult.Ok(text, model)
    }

    private fun errorFor(code: Int, raw: String, model: String): ChatResult {
        val msg = try {
            JSONObject(raw).optJSONObject("error")?.optString("message") ?: ""
        } catch (e: Exception) {
            ""
        }
        return when (code) {
            400 -> if (looksLikeKeyError(raw)) {
                ChatResult.Err(ErrKind.AUTH, "API key galat lag rahi hai ya kaam nahi kar rahi. Settings → AI connection me key check karo.")
            } else {
                ChatResult.Err(ErrKind.BAD_REQUEST, "Model " + model + " ne request accept nahi ki (400)." + if (msg.isNotBlank()) " " + msg.take(120) else "")
            }
            401, 403 -> ChatResult.Err(ErrKind.AUTH, "API key ka access nahi mila. Settings → AI connection me key dobara daalo.")
            404 -> ChatResult.Err(ErrKind.BAD_REQUEST, "Model " + model + " ab available nahi hai (404).")
            429 -> ChatResult.Err(ErrKind.RATE, "Aaj ki free limit poori ho gayi (429). Kal ya thodi der baad try karo.")
            500, 502, 503, 504 -> ChatResult.Err(ErrKind.SERVER, "Gemini abhi busy hai (" + code + "). Ek baar phir try karo.")
            else -> ChatResult.Err(ErrKind.UNKNOWN, "Kuch galat ho gaya (code " + code + ")." + if (msg.isNotBlank()) " " + msg.take(120) else "")
        }
    }
}
