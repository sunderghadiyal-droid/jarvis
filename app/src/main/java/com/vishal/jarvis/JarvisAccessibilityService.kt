package com.vishal.jarvis

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class JarvisAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        PhoneController.service = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // On-demand control only: nothing is watched or stored from events.
    }

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        if (PhoneController.service === this) PhoneController.service = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (PhoneController.service === this) PhoneController.service = null
        super.onDestroy()
    }

    fun readScreenText(): String {
        val root = rootInActiveWindow ?: return ""
        val out = StringBuilder()
        collectText(root, out, 0)
        return out.toString().trim()
    }

    private fun collectText(node: AccessibilityNodeInfo?, out: StringBuilder, depth: Int) {
        if (node == null || depth > 40) return
        if (node.isVisibleToUser) {
            val t = node.text?.toString()?.trim()
            val d = node.contentDescription?.toString()?.trim()
            if (!t.isNullOrEmpty()) {
                out.append(t).append('\n')
            } else if (!d.isNullOrEmpty()) {
                out.append('[').append(d).append("]\n")
            }
        }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), out, depth + 1)
        }
    }

    private fun collectNodes(node: AccessibilityNodeInfo?, out: ArrayList<AccessibilityNodeInfo>, depth: Int) {
        if (node == null || depth > 40) return
        out.add(node)
        for (i in 0 until node.childCount) {
            collectNodes(node.getChild(i), out, depth + 1)
        }
    }

    fun tapText(text: String): String {
        val root = rootInActiveWindow ?: return "Screen nahi mili."
        val q = text.trim().lowercase()
        if (q.isEmpty()) return "Kis text par tap karna hai?"
        val all = ArrayList<AccessibilityNodeInfo>()
        collectNodes(root, all, 0)
        var exact: AccessibilityNodeInfo? = null
        var partial: AccessibilityNodeInfo? = null
        for (n in all) {
            if (!n.isVisibleToUser) continue
            val t = n.text?.toString()?.trim().orEmpty()
            val d = n.contentDescription?.toString()?.trim().orEmpty()
            val label = (t + " " + d).trim().lowercase()
            if (label.isEmpty()) continue
            if (label == q) {
                exact = n
                break
            }
            if (partial == null && label.contains(q)) partial = n
        }
        val target = exact ?: partial ?: return "Screen par \"" + text + "\" nahi mila."
        var clickable: AccessibilityNodeInfo? = target
        var hops = 0
        while (clickable != null && !clickable.isClickable && hops < 6) {
            clickable = clickable.parent
            hops++
        }
        if (clickable != null && clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return "Tap kiya: " + text
        }
        val r = Rect()
        target.getBoundsInScreen(r)
        if (r.width() <= 0 || r.height() <= 0) return "Tap nahi ho paya: " + text
        val path = Path()
        path.moveTo(r.exactCenterX(), r.exactCenterY())
        val stroke = GestureDescription.StrokeDescription(path, 0, 80)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return if (dispatchGesture(gesture, null, null)) "Tap kiya: " + text else "Tap nahi ho paya: " + text
    }

    fun typeText(text: String): String {
        val root = rootInActiveWindow ?: return "Screen nahi mili."
        val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        val field = focused ?: findEditable(root, 0)
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        if (field == null) {
            cm?.setPrimaryClip(ClipData.newPlainText("jarvis", text))
            return "Koi text box nahi mila. Text clipboard me rakh diya, khud paste kar lo."
        }
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        if (field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return "Text likh diya."
        cm?.setPrimaryClip(ClipData.newPlainText("jarvis", text))
        field.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        if (field.performAction(AccessibilityNodeInfo.ACTION_PASTE)) return "Text paste kar diya."
        return "Text nahi likha ja saka. Ho sakta hai app ne is box me rok diya ho."
    }

    private fun findEditable(node: AccessibilityNodeInfo?, depth: Int): AccessibilityNodeInfo? {
        if (node == null || depth > 40) return null
        if (node.isEditable && node.isVisibleToUser) return node
        for (i in 0 until node.childCount) {
            val found = findEditable(node.getChild(i), depth + 1)
            if (found != null) return found
        }
        return null
    }

    fun globalAction(action: String): String {
        val id = when (action.trim().lowercase()) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents" -> GLOBAL_ACTION_RECENTS
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS
            else -> return "Ye system action nahi pata: " + action
        }
        return if (performGlobalAction(id)) "Ho gaya: " + action else "Nahi hua: " + action
    }

    fun scroll(direction: String): String {
        val dm = resources.displayMetrics
        val cx = dm.widthPixels / 2f
        val hi = dm.heightPixels * 0.78f
        val lo = dm.heightPixels * 0.30f
        val path = Path()
        if (direction.trim().lowercase() == "up") {
            path.moveTo(cx, lo)
            path.lineTo(cx, hi)
        } else {
            path.moveTo(cx, hi)
            path.lineTo(cx, lo)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 350)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return if (dispatchGesture(gesture, null, null)) "Scroll kiya: " + direction else "Scroll nahi hua."
    }
}
