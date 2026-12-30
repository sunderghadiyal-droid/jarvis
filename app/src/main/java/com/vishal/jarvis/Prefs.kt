package com.vishal.jarvis

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "jarvis"
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    private fun sp(c: Context): SharedPreferences = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun apiKey(c: Context): String = sp(c).getString("api_key", "") ?: ""

    fun setApiKey(c: Context, v: String) {
        sp(c).edit().putString("api_key", v.trim()).apply()
    }

    fun model(c: Context): String {
        val m = sp(c).getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        return if (m.isBlank()) DEFAULT_MODEL else m.trim()
    }

    fun setModel(c: Context, v: String) {
        sp(c).edit().putString("model", v.trim()).apply()
    }

    fun wakeWord(c: Context): Boolean = sp(c).getBoolean("wake_word", true)

    fun setWakeWord(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("wake_word", v).apply()
    }

    fun lang(c: Context): String = sp(c).getString("lang", "hi-IN") ?: "hi-IN"
}
