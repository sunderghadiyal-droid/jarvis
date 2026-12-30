package com.vishal.jarvis

import android.content.Context
import android.content.SharedPreferences

object Prefs {
    private const val NAME = "jarvis"
    const val DEFAULT_MODEL = "gemini-3.5-flash-lite"

    private fun sp(c: Context): SharedPreferences = c.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    /** API key: Keystore-encrypted when possible, legacy plaintext auto-migrated. */
    fun apiKey(c: Context): String {
        val prefs = sp(c)
        val enc = prefs.getString("api_key_enc", "") ?: ""
        if (enc.isNotBlank()) {
            return SecretStore.decrypt(c, enc) ?: ""
        }
        val legacy = prefs.getString("api_key", "") ?: ""
        if (legacy.isNotBlank()) {
            setApiKey(c, legacy)
        }
        return legacy
    }

    fun setApiKey(c: Context, v: String) {
        val prefs = sp(c)
        val trimmed = v.trim()
        val editor = prefs.edit()
        editor.remove("api_key")
        if (trimmed.isBlank()) {
            editor.remove("api_key_enc")
        } else {
            val enc = SecretStore.encrypt(c, trimmed)
            if (enc != null) editor.putString("api_key_enc", enc) else editor.putString("api_key", trimmed)
        }
        editor.apply()
    }

    fun hasApiKey(c: Context): Boolean = apiKey(c).isNotBlank()

    fun model(c: Context): String {
        val m = sp(c).getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        return if (m.isBlank()) DEFAULT_MODEL else m.trim()
    }

    fun setModel(c: Context, v: String) {
        val cleaned = v.trim()
        sp(c).edit().putString("model", if (cleaned.isBlank()) DEFAULT_MODEL else cleaned).apply()
    }

    fun wakeWord(c: Context): Boolean = sp(c).getBoolean("wake_word", true)

    fun setWakeWord(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("wake_word", v).apply()
    }

    fun lang(c: Context): String = sp(c).getString("lang", "hi-IN") ?: "hi-IN"

    fun reduceMotion(c: Context): Boolean = sp(c).getBoolean("reduce_motion", false)

    fun setReduceMotion(c: Context, v: Boolean) {
        sp(c).edit().putBoolean("reduce_motion", v).apply()
    }

    fun onboardingDone(c: Context): Boolean = sp(c).getBoolean("onboarding_done", false)

    fun setOnboardingDone(c: Context) {
        sp(c).edit().putBoolean("onboarding_done", true).apply()
    }
}
