package com.rajatxo.koma.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.rajatxo.koma.MainActivity
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.data.PornKeywords

/**
 * Sends blocked apps back Home when they open, clears adult keywords in search boxes when the
 * filter is on, and watches for the one screen that can end a focus run from the outside: an
 * app's info page with "Force stop" on it. Nothing else is touched, so the phone stays usable.
 */
class KomaAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastPull = 0L
    private var lastBlockedPackage: String? = null
    private var lastBlockedAt = 0L
    private var lastKeywordToastAt = 0L
    private val check = Runnable {
        if (looksLikeForceStop()) pullBack()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            type != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED
        ) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (type == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            if (BlockerPrefs.keywordFilter(this) && !isKeyboardPackage(pkg)) {
                blockKeyword(event)
            }
            return
        }
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && isAppBlocked(pkg)) {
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

    private fun blockKeyword(event: AccessibilityEvent) {
        val source = event.source
            ?: rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: return
        val canSetText = (source.actions and AccessibilityNodeInfo.ACTION_SET_TEXT) != 0
        if ((!source.isEditable && !canSetText) || source.isPassword) return
        if (!looksLikeSearchField(source)) return
        val text = source.text?.toString()
            ?: event.text?.joinToString(" ").orEmpty()
        if (!PornKeywords.matches(text)) return
        val now = SystemClock.uptimeMillis()
        val showToast = now - lastKeywordToastAt >= KeywordToastDebounceMillis
        if (showToast) lastKeywordToastAt = now
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "")
        }
        if (!source.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            performGlobalAction(GLOBAL_ACTION_HOME)
        }
        if (showToast) Toast.makeText(this, "Blocked by Koma", Toast.LENGTH_SHORT).show()
    }

    private fun looksLikeSearchField(node: AccessibilityNodeInfo): Boolean {
        val label = listOfNotNull(
            node.viewIdResourceName,
            node.hintText?.toString(),
            node.contentDescription?.toString(),
        ).joinToString(" ").lowercase()
        // A chat composer that happens to mention "search" stays untouched.
        if (ChatFieldTokens.any { it in label }) return false
        if (SearchFieldTokens.any { it in label }) return true
        // Browser web inputs often carry no search hint; treat their non-chat fields as search.
        return node.packageName?.toString() in BrowserPackages
    }

    private fun isKeyboardPackage(pkg: String): Boolean {
        val defaultIme = Settings.Secure.getString(
            contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD,
        )?.substringBefore('/')
        return pkg == defaultIme ||
            pkg.contains("inputmethod", ignoreCase = true) ||
            pkg.contains("keyboard", ignoreCase = true)
    }

    private fun isAppBlocked(pkg: String): Boolean =
        BlockerPrefs.blockedApps(this).contains(pkg) ||
            (
                BlockerPrefs.socialBlockedApps(this).contains(pkg) &&
                    BlockerPrefs.socialBlockActive(this)
            )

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
        const val KeywordToastDebounceMillis = 800L
        const val MaxDepth = 24
        val SearchFieldTokens = listOf(
            "search", "query", "omnibox", "url_bar", "url bar", "address bar",
            "type url", "enter url",
        )
        val ChatFieldTokens = listOf("message", "chat", "send", "reply", "comment")
        val BrowserPackages = setOf(
            "com.brave.browser", "com.brave.browser_beta", "com.brave.browser_nightly",
            "com.android.chrome", "com.chrome.beta", "com.chrome.dev", "com.chrome.canary",
            "org.mozilla.firefox", "org.mozilla.firefox_beta", "org.mozilla.focus",
            "com.microsoft.emmx", "com.opera.browser", "com.opera.mini.native",
            "com.sec.android.app.sbrowser", "com.duckduckgo.mobile.android",
            "com.google.android.googlequicksearchbox", "com.vivaldi.browser",
            "com.kiwibrowser.browser", "com.ecosia.android", "com.yandex.browser",
            "com.qwant.liberty",
        )
    }
}
