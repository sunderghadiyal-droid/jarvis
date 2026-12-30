package com.vishal.jarvis

object PhoneController {
    @Volatile
    var service: JarvisAccessibilityService? = null

    fun isReady(): Boolean = service != null

    fun readScreen(): String = service?.readScreenText() ?: ""

    fun tapText(text: String): String =
        service?.tapText(text) ?: "Accessibility service band hai. App me jaakar on karo."

    fun typeText(text: String): String =
        service?.typeText(text) ?: "Accessibility service band hai."

    fun globalAction(action: String): String =
        service?.globalAction(action) ?: "Accessibility service band hai."

    fun scroll(direction: String): String =
        service?.scroll(direction) ?: "Accessibility service band hai."
}
