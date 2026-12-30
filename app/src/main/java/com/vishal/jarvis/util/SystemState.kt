package com.vishal.jarvis.util

import android.content.Context
import android.provider.Settings

fun isAccessibilityOn(ctx: Context): Boolean {
    val expected = ctx.packageName + "/" + com.vishal.jarvis.JarvisAccessibilityService::class.java.name
    val enabled = Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
    return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
}
