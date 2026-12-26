package com.rajatxo.koma.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.rajatxo.koma.MainActivity
import com.rajatxo.koma.data.BlockerPrefs

/**
 * Sends blocked apps back Home when they open, and watches for the one screen that can end
 * a focus run from the outside: an app's info page with "Force stop" on it. Nothing else is
 * touched, so the phone stays usable while a run is active.
 */
class KomaAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastPull = 0L
    private var lastBlockedPackage: String? = null
    private var lastBlockedAt = 0L
    private val check = Runnable {
        if (looksLikeForceStop()) pullBack()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED
        ) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            BlockerPrefs.blockedApps(this).contains(pkg)
        ) {
            blockApp(pkg)
            return
        }
        // shortcut: force stop lives in Settings on every ROM seen so far, so other apps are
        // not walked at all; widen if an OEM hides that button somewhere else
        if (!pkg.contains("settings", ignoreCase = true)) return
        if (!FocusService.running(this)) return
        // the window's text lands a frame or two after the state change: check once it settles
        handler.removeCallbacks(check)
        handler.postDelayed(check, CheckDelayMillis)
    }

    private fun blockApp(pkg: String) {
        val now = SystemClock.uptimeMillis()
        if (pkg == lastBlockedPackage && now - lastBlockedAt < BlockDebounceMillis) return
        lastBlockedPackage = pkg
        lastBlockedAt = now
        performGlobalAction(GLOBAL_ACTION_HOME)
        Toast.makeText(this, "Blocked by Koma", Toast.LENGTH_SHORT).show()
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        handler.removeCallbacks(check)
        super.onDestroy()
    }

    private fun looksLikeForceStop(): Boolean = runCatching {
        val root = rootInActiveWindow ?: return false
        contains(root, 0)
    }.getOrDefault(false)

    private fun contains(node: AccessibilityNodeInfo?, depth: Int): Boolean {
        if (node == null || depth > MaxDepth) return false
        val label = node.text?.toString() ?: node.contentDescription?.toString()
        if (label != null && label.trim().equals(ForceStop, ignoreCase = true)) return true
        for (i in 0 until node.childCount) if (contains(node.getChild(i), depth + 1)) return true
        return false
    }

    private fun pullBack() {
        val now = System.currentTimeMillis()
        if (now - lastPull < PullDebounceMillis) return
        lastPull = now
        runCatching {
            startActivity(
                Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            )
        }
    }

    private companion object {
        const val ForceStop = "Force stop"
        const val CheckDelayMillis = 120L
        const val PullDebounceMillis = 700L
        const val BlockDebounceMillis = 700L
        const val MaxDepth = 24
    }
}
