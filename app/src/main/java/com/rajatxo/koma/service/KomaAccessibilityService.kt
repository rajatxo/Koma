package com.rajatxo.koma.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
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
 * Sends blocked apps back Home when they open, leaves selected social screens/search when they
 * appear, clears adult keywords in search boxes when the filter is on, and watches for the one
 * screen that can end a focus run from the outside: an app's info page with "Force stop" on it.
 * Nothing else is touched, so the phone stays usable.
 */
class KomaAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var lastPull = 0L
    private var lastBlockedPackage: String? = null
    private var lastBlockedAt = 0L
    private var lastKeywordToastAt = 0L
    private var lastWhatsAppClass = ""
    private var lastSocialBlockKey: String? = null
    private var lastSocialBlockAt = 0L
    private var lastSocialToastAt = 0L
    private val check = Runnable {
        if (looksLikeForceStop()) pullBack()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val type = event.eventType
        if (type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            type != AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED &&
            type != AccessibilityEvent.TYPE_VIEW_FOCUSED
        ) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) rememberWindowClass(pkg, event)
        if (type == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            if (!isKeyboardPackage(pkg)) {
                if (BlockerPrefs.keywordFilter(this)) blockKeyword(event)
                blockSocialSearchText(event, pkg)
            }
            return
        }
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && isAppBlocked(pkg)) {
            blockApp(pkg)
            return
        }
        if (!isKeyboardPackage(pkg)) {
            val features = BlockerPrefs.socialFeatures(this)
            if (features.isNotEmpty() && socialAppliesTo(pkg, features)) {
                val root = rootInActiveWindow
                if (root != null && root.packageName?.toString() == pkg &&
                    handleSocialWindow(pkg, root, features)
                ) return
            }
        }
        if (type == AccessibilityEvent.TYPE_VIEW_FOCUSED) return
        // shortcut: force stop lives in Settings on every ROM seen so far, so other apps are
        // not walked at all; widen if an OEM hides that button somewhere else
        if (!pkg.contains("settings", ignoreCase = true)) return
        if (!FocusService.running(this)) return
        // the window's text lands a frame or two after the state change: check once it settles
        handler.removeCallbacks(check)
        handler.postDelayed(check, CheckDelayMillis)
    }

    private fun rememberWindowClass(pkg: String, event: AccessibilityEvent) {
        val cls = event.className?.toString().orEmpty()
        if (pkg in WhatsAppPackages) {
            if (cls.isNotEmpty() && !cls.startsWith("android.")) lastWhatsAppClass = cls
        } else if (!isKeyboardPackage(pkg) && pkg != "com.android.systemui") {
            lastWhatsAppClass = ""
        }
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

    private fun blockSocialSearchText(event: AccessibilityEvent, pkg: String) {
        val feature = searchFeatureFor(pkg) ?: return
        if (feature !in BlockerPrefs.socialFeatures(this)) return
        val node = event.source
            ?: rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            ?: return
        if (!isSearchInput(node) || !looksLikeSearchField(node)) return
        blockSocial(pkg, feature)
    }

    private fun isSearchInput(node: AccessibilityNodeInfo): Boolean {
        val canSetText = (node.actions and AccessibilityNodeInfo.ACTION_SET_TEXT) != 0
        return !node.isPassword && (
            node.isEditable ||
                canSetText ||
                node.className?.toString()?.contains("EditText", ignoreCase = true) == true
            )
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

    private fun handleSocialWindow(
        pkg: String,
        root: AccessibilityNodeInfo,
        features: Set<String>,
    ): Boolean {
        val searchFeature = searchFeatureFor(pkg)
        if (searchFeature != null && searchFeature in features) {
            val focused = runCatching {
                root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            }.getOrNull()
            if (focused != null && isSearchInput(focused) && looksLikeSearchField(focused)) {
                blockSocial(pkg, searchFeature)
                return true
            }
        }
        when (pkg) {
            in WhatsAppPackages -> {
                if (BlockerPrefs.SocialWhatsAppChannels in features && whatsAppChannelShowing(root)) {
                    blockSocial(pkg, BlockerPrefs.SocialWhatsAppChannels)
                    return true
                }
            }
            in InstagramPackages -> {
                if (BlockerPrefs.SocialInstagramReels in features && instagramReelsShowing(root)) {
                    blockSocial(pkg, BlockerPrefs.SocialInstagramReels)
                    return true
                }
            }
            in SnapchatPackages -> {
                if (BlockerPrefs.SocialSnapchatStories in features && snapchatStoriesShowing(root)) {
                    blockSocial(pkg, BlockerPrefs.SocialSnapchatStories)
                    return true
                }
            }
            in YouTubePackages -> {
                if (BlockerPrefs.SocialYouTubeIncognito in features && youTubeIncognitoShowing(root)) {
                    blockSocial(pkg, BlockerPrefs.SocialYouTubeIncognito)
                    return true
                }
                if (BlockerPrefs.SocialYouTubeShorts in features && youTubeShortsShowing(root)) {
                    blockSocial(pkg, BlockerPrefs.SocialYouTubeShorts)
                    return true
                }
            }
        }
        return false
    }

    private fun socialAppliesTo(pkg: String, features: Set<String>): Boolean = when (pkg) {
        in WhatsAppPackages -> BlockerPrefs.SocialWhatsAppChannels in features
        in TelegramPackages -> BlockerPrefs.SocialTelegramSearch in features
        in FacebookPackages -> BlockerPrefs.SocialFacebookSearch in features
        in InstagramPackages ->
            BlockerPrefs.SocialInstagramSearch in features || BlockerPrefs.SocialInstagramReels in features
        in XPackages -> BlockerPrefs.SocialXSearch in features
        in SnapchatPackages ->
            BlockerPrefs.SocialSnapchatSearch in features || BlockerPrefs.SocialSnapchatStories in features
        in YouTubePackages ->
            BlockerPrefs.SocialYouTubeSearch in features ||
                BlockerPrefs.SocialYouTubeShorts in features ||
                BlockerPrefs.SocialYouTubeIncognito in features
        else -> false
    }

    private fun searchFeatureFor(pkg: String): String? = when (pkg) {
        in TelegramPackages -> BlockerPrefs.SocialTelegramSearch
        in FacebookPackages -> BlockerPrefs.SocialFacebookSearch
        in InstagramPackages -> BlockerPrefs.SocialInstagramSearch
        in XPackages -> BlockerPrefs.SocialXSearch
        in SnapchatPackages -> BlockerPrefs.SocialSnapchatSearch
        in YouTubePackages -> BlockerPrefs.SocialYouTubeSearch
        else -> null
    }

    private fun blockSocial(pkg: String, feature: String) {
        val key = "$pkg:$feature"
        val now = SystemClock.uptimeMillis()
        if (key == lastSocialBlockKey && now - lastSocialBlockAt < SocialBlockDebounceMillis) return
        lastSocialBlockKey = key
        lastSocialBlockAt = now
        performGlobalAction(GLOBAL_ACTION_BACK)
        if (now - lastSocialToastAt >= SocialToastDebounceMillis) {
            lastSocialToastAt = now
            Toast.makeText(this, "Blocked by Koma", Toast.LENGTH_SHORT).show()
        }
    }

    private fun whatsAppChannelShowing(root: AccessibilityNodeInfo): Boolean {
        if ("newsletter" in lastWhatsAppClass.lowercase()) return true
        val win = Rect()
        root.getBoundsInScreen(win)
        val h = win.height().takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val topLimit = win.top + h * 30 / 100
        var updatesSelected = false
        var updatesTitle = false
        var statusOrChannels = false
        var followersInTop = false
        var visited = 0
        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > SocialMaxDepth || visited++ > SocialMaxNodes) return
            if (node.isVisibleToUser) {
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                val lowerText = text.lowercase()
                val lowerDesc = desc.lowercase()
                if (node.isSelected && (isUpdatesLabel(lowerText) || isUpdatesLabel(lowerDesc))) {
                    updatesSelected = true
                }
                if (lowerText in WaStatusLabels || lowerDesc in WaStatusLabels) {
                    statusOrChannels = true
                }
                val r = Rect()
                node.getBoundsInScreen(r)
                if (r.top in win.top until topLimit) {
                    if (!node.isClickable && (isUpdatesLabel(lowerText) || isUpdatesLabel(lowerDesc))) {
                        updatesTitle = true
                    }
                    if (WaFollowersRegex.containsMatchIn(lowerText) ||
                        WaFollowersRegex.containsMatchIn(lowerDesc)
                    ) {
                        followersInTop = true
                    }
                }
            }
            for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1)
        }
        walk(root, 0)
        return followersInTop && !updatesSelected && !(updatesTitle && statusOrChannels)
    }

    private fun isUpdatesLabel(lower: String): Boolean =
        WaUpdates.any { lower == it || lower.startsWith("$it,") || lower.startsWith("$it ") }

    private fun instagramReelsShowing(root: AccessibilityNodeInfo): Boolean =
        anyVisibleNode(root) { node ->
            val id = shortId(node)
            id != null && (id in IgReelsIds || id.startsWith("clips_viewer_"))
        }

    private fun snapchatStoriesShowing(root: AccessibilityNodeInfo): Boolean =
        anyVisibleNode(root) { node ->
            val id = shortId(node).orEmpty()
            when {
                id == "df_large_story" || id.startsWith("df_large_story") -> true
                id == "ngs_community_icon_container" -> hasSelectedInSubtree(node, 4)
                node.isSelected -> {
                    val label = listOfNotNull(
                        node.text?.toString(),
                        node.contentDescription?.toString(),
                        id,
                    ).joinToString(" ").lowercase()
                    "stories" in label || "ngs_community" in label
                }
                else -> false
            }
        }

    private fun youTubeIncognitoShowing(root: AccessibilityNodeInfo): Boolean =
        anyVisibleNode(root) { node ->
            val text = node.text?.toString().orEmpty()
            val desc = node.contentDescription?.toString().orEmpty()
            "incognito" in text.lowercase() || "incognito" in desc.lowercase()
        }

    private fun youTubeShortsShowing(root: AccessibilityNodeInfo): Boolean {
        val win = Rect()
        root.getBoundsInScreen(win)
        val dm = resources.displayMetrics
        val w = win.width().takeIf { it > 0 } ?: dm.widthPixels
        val h = win.height().takeIf { it > 0 } ?: dm.heightPixels
        if (w <= 0 || h <= 0 || w > h) return false
        val minHeight = h * 6 / 10
        val minWidth = w * 8 / 10
        var found = false
        var visited = 0
        fun find(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > SocialMaxDepth || visited++ > SocialMaxNodes || found) return
            if (node.isVisibleToUser) {
                val id = shortId(node).orEmpty()
                if (isShortsId(id)) {
                    val r = Rect()
                    node.getBoundsInScreen(r)
                    if (r.height() >= minHeight && r.width() >= minWidth) {
                        found = true
                        return
                    }
                }
            }
            for (i in 0 until node.childCount) {
                find(node.getChild(i), depth + 1)
                if (found) return
            }
        }
        find(root, 0)
        if (!found) return false
        val mid = Rect(
            win.left,
            win.top + h * 18 / 100,
            win.right,
            win.top + h * 62 / 100,
        )
        return !hasViewsLine(root, mid, false, IntArray(1), 0)
    }

    private fun hasViewsLine(
        node: AccessibilityNodeInfo?,
        band: Rect,
        inReel: Boolean,
        count: IntArray,
        depth: Int,
    ): Boolean {
        if (node == null || depth > SocialMaxDepth || count[0]++ > SocialMaxNodes || !node.isVisibleToUser) {
            return false
        }
        val id = shortId(node).orEmpty()
        val reel = inReel || isShortsId(id)
        if (!reel) {
            val text = node.text?.toString() ?: node.contentDescription?.toString()
            if (text != null && ViewsRegex.containsMatchIn(text)) {
                val r = Rect()
                node.getBoundsInScreen(r)
                if (Rect.intersects(r, band)) return true
            }
        }
        for (i in 0 until node.childCount) {
            if (hasViewsLine(node.getChild(i), band, reel, count, depth + 1)) return true
        }
        return false
    }

    private fun isShortsId(id: String): Boolean =
        id in ShortsIds || (id.startsWith("reel_") && !id.startsWith("reel_time_bar"))

    private fun shortId(node: AccessibilityNodeInfo): String? =
        node.viewIdResourceName?.substringAfterLast('/')?.lowercase()

    private fun anyVisibleNode(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo) -> Boolean,
    ): Boolean {
        var visited = 0
        fun walk(node: AccessibilityNodeInfo?, depth: Int): Boolean {
            if (node == null || depth > SocialMaxDepth || visited++ > SocialMaxNodes) return false
            if (node.isVisibleToUser && predicate(node)) return true
            for (i in 0 until node.childCount) {
                if (walk(node.getChild(i), depth + 1)) return true
            }
            return false
        }
        return walk(root, 0)
    }

    private fun hasSelectedInSubtree(node: AccessibilityNodeInfo, depth: Int): Boolean {
        if (node.isSelected) return true
        if (depth <= 0) return false
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            if (hasSelectedInSubtree(child, depth - 1)) return true
        }
        return false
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
        const val SocialBlockDebounceMillis = 700L
        const val SocialToastDebounceMillis = 1500L
        const val MaxDepth = 24
        const val SocialMaxDepth = 30
        const val SocialMaxNodes = 3000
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
        val WhatsAppPackages = setOf("com.whatsapp", "com.whatsapp.w4b")
        val TelegramPackages = setOf(
            "org.telegram.messenger", "org.telegram.messenger.web", "org.thunderdog.challegram",
        )
        val FacebookPackages = setOf("com.facebook.katana", "com.facebook.lite")
        val InstagramPackages = setOf("com.instagram.android")
        val XPackages = setOf("com.twitter.android")
        val SnapchatPackages = setOf("com.snapchat.android")
        val YouTubePackages = setOf("com.google.android.youtube")
        val WaUpdates = setOf("updates", "अपडेट", "अपडेट्स")
        val WaStatusLabels = setOf("status", "channels", "add status", "स्टेटस", "चैनल")
        val WaFollowersRegex = Regex(
            """^[\d.,]+\s*[a-z]{0,2}\s*(followers?|फ़ॉलोअर|फॉलोअर)""",
        )
        val ViewsRegex = Regex(
            """(\d[\d.,]*\s*[kmb]?\s*(views?|watching)\b)|\bno views\b""",
            RegexOption.IGNORE_CASE,
        )
        val IgReelsIds = setOf(
            "clips_video_container",
            "clips_view_pager",
            "clips_media_component",
            "clips_root_layout",
            "clips_item_overlay_component",
            "clips_ufi_component",
            "clips_caption_component",
            "clips_author_username",
            "clips_sent_by",
        )
        val ShortsIds = setOf(
            "shorts_video_pager",
            "shorts_player",
            "shorts_container",
        )
    }
}
