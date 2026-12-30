package com.vishal.jarvis

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Gemini REST client with a function-calling loop.
 * The API key stays on the phone and goes in the x-goog-api-key header.
 */
class GeminiClient(private val ctx: Context) {

    private val jsonType = "application/json; charset=utf-8".toMediaType()

    private val http = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val history = JSONArray()
    private var searchGrounding = true

    private val systemPrompt = """
        Tum "Jarvis" ho, Vishal ke Android phone ka voice assistant.
        Hinglish me jawab do (Hindi grammar, English words jahan natural lagein).
        Jawab chhota aur bolne layak ho: 1 se 3 line, koi markdown nahi, koi list nahi.
        Phone par kaam tools se karo: app kholna, screen padhna, text par tap karna, text likhna, back/home/recents, scroll, URL kholna.
        Screen par kya hai ye pehle read_screen se dekho, phir sahi tool chalao.
        Matlab saaf na ho to ek chhoti line me poochho.
        Paisa bhejne, kuch delete karne, ya kisi ko message bhejne se pehle zaroor poochho.
        Koi tool fail ho to seedha batao ki kya nahi hua.
    """.trimIndent()

    fun ask(userText: String): String {
        val key = Prefs.apiKey(ctx)
        if (key.isBlank()) return "Pehle Jarvis app me Gemini API key daalo."

        history.put(
            JSONObject().put("role", "user")
                .put("parts", JSONArray().put(JSONObject().put("text", userText)))
        )

        var round = 0
        while (round < 6) {
            round++
            var res = callOnce(key, searchGrounding)
            if (searchGrounding && (res.first == 400 || res.first == 429)) {
                searchGrounding = false
                res = callOnce(key, false)
            }
            val code = res.first
            val raw = res.second
            if (code != 200) return friendlyError(code, raw)

            val json = try {
                JSONObject(raw)
            } catch (e: Exception) {
                return "Jawab samajh nahi aaya."
            }
            val candidate = json.optJSONArray("candidates")?.optJSONObject(0)
                ?: return "Gemini se koi jawab nahi aaya."
            val parts = candidate.optJSONObject("content")?.optJSONArray("parts")
                ?: return "Gemini se koi jawab nahi aaya."
            history.put(JSONObject().put("role", "model").put("parts", parts))

            val said = StringBuilder()
            val calls = ArrayList<JSONObject>()
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                val fc = p.optJSONObject("functionCall")
                if (fc != null) calls.add(fc)
                val t = p.optString("text", "")
                if (t.isNotEmpty()) said.append(t)
            }

            if (calls.isEmpty()) {
                val answer = said.toString().trim()
                trimHistory()
                return if (answer.isEmpty()) "Ho gaya." else answer
            }

            val responses = JSONArray()
            for (fc in calls) {
                val name = fc.optString("name")
                val args = fc.optJSONObject("args") ?: JSONObject()
                val result = JarvisTools.execute(name, args, ctx)
                responses.put(
                    JSONObject().put(
                        "functionResponse",
                        JSONObject().put("name", name)
                            .put("response", JSONObject().put("result", result))
                    )
                )
            }
            history.put(JSONObject().put("role", "user").put("parts", responses))
        }

        reset()
        return "Ye kaam thoda lamba ho gaya. Chhote hisson me bolo."
    }

    fun reset() {
        while (history.length() > 0) history.remove(0)
    }

    private fun trimHistory() {
        while (history.length() > 12) {
            val first = history.optJSONObject(0)
            val second = if (history.length() > 1) history.optJSONObject(1) else null
            if (first != null && first.optString("role") == "user" && second != null && second.optString("role") == "model") {
                history.remove(0)
                history.remove(0)
            } else {
                history.remove(0)
            }
        }
    }

    private fun callOnce(key: String, withSearch: Boolean): Pair<Int, String> {
        val model = Prefs.model(ctx)
        val url = "https://generativelanguage.googleapis.com/v1beta/models/" + model + ":generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", key)
            .post(buildBody(withSearch).toRequestBody(jsonType))
            .build()
        return try {
            http.newCall(request).execute().use { r ->
                Pair(r.code, r.body?.string() ?: "")
            }
        } catch (e: Exception) {
            Pair(-1, e.message ?: "network error")
        }
    }

    private fun buildBody(withSearch: Boolean): String {
        val root = JSONObject()
        root.put(
            "systemInstruction",
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
        )
        root.put("contents", history)
        val tools = JSONArray()
        if (withSearch) tools.put(JSONObject().put("google_search", JSONObject()))
        tools.put(JSONObject().put("functionDeclarations", JarvisTools.declarations()))
        root.put("tools", tools)
        return root.toString()
    }

    private fun friendlyError(code: Int, raw: String): String {
        return when (code) {
            -1 -> "Internet nahi mil raha ya Gemini tak nahi pahuncha."
            400 -> "API key galat lag rahi hai ya request me kuch gadbad hai."
            401, 403 -> "API key ka access nahi mila. Settings me key dobara daalo."
            404 -> "Ye model nahi mila. Settings me model ka naam badlo."
            429 -> "Aaj ki free limit khatam ho gayi. Thodi der baad try karo."
            500, 503 -> "Gemini abhi busy hai. Ek baar phir bolo."
            else -> "Gemini error " + code + " aaya."
        }
    }
}
