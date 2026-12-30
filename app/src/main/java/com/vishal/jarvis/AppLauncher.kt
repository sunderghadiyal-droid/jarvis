package com.vishal.jarvis

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri

object AppLauncher {

    fun openApp(ctx: Context, appName: String): String {
        val q = appName.trim().lowercase()
        if (q.isEmpty()) return "App ka naam nahi mila."
        val pm = ctx.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps: List<ResolveInfo> = pm.queryIntentActivities(launcherIntent, 0)
        var exact: ResolveInfo? = null
        var partial: ResolveInfo? = null
        for (ri in apps) {
            val label = ri.loadLabel(pm).toString().lowercase()
            val pkg = ri.activityInfo.packageName.lowercase()
            if (label == q || pkg == q || pkg.endsWith("." + q)) {
                exact = ri
                break
            }
            if (partial == null && label.length >= 3 && (label.contains(q) || (q.length >= 3 && q.contains(label)))) {
                partial = ri
            }
        }
        val best = exact ?: partial ?: return "\"" + appName + "\" naam ka app phone me nahi mila."
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        launch.setClassName(best.activityInfo.packageName, best.activityInfo.name)
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(launch)
            "Khol diya: " + best.loadLabel(pm)
        } catch (e: Exception) {
            "App nahi khula: " + (e.message ?: "")
        }
    }

    fun openUrl(ctx: Context, url: String): String {
        val u = url.trim()
        if (u.isEmpty()) return "URL khali hai."
        val fixed = if (u.startsWith("http://") || u.startsWith("https://")) u else "https://" + u
        return try {
            val i = Intent(Intent.ACTION_VIEW, Uri.parse(fixed)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            "Khol diya: " + fixed
        } catch (e: Exception) {
            "Website nahi khuli: " + (e.message ?: "")
        }
    }
}
