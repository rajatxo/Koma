package com.rajatxo.koma.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.graphics.Rect
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.rajatxo.koma.MainActivity
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.data.PornKeywords
import com.rajatxo.koma.data.StudyFilter

/**
 * Sends blocked apps back Home when they open, leaves selected websites and social screens when
 * they appear (with an event-driven check plus a foreground-backed poll fallback), runs YouTube
 * Study Mode, clears adult keywords in search boxes, and watches for the one screen that can end
 * a focus run from the outside: an app's info page with "Force stop" on it.
 */
class KomaAccessibilityService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private val powerManager by lazy { getSystemService(PowerManager::class.java) }
    private var polling = false
    private var checkScheduled = false
    private var pendingCheckPkg = ""
    private var lastCheckAt = 0L
    private var lastPull = 0L
    private var lastBlockedPackage: String? = null
    private var lastBlockedAt = 0L
    private var lastKeywordToastAt = 0L
    private var lastWindowPkg = ""
    private var lastWindowClass = ""
    private var lastSocialBlockKey: String? = null
    private var lastSocialBlockAt = 0L
    private var lastHomeActionAt = 0L
    private var lastWebsiteKey: String? = null
    private var lastWebsiteBlockAt = 0L
    private var lastToastText = ""
    private var lastToastAt = 0L
    private var lastFeedRedirectAt = 0L
    private var lastStudyQueryKey = ""
    private var lastStudyQueryAt = 0L
    private var lastYouTubeQuery = ""

    private val check = Runnable {
        if (looksLikeForceStop()) pullBack()
    }
    private val eventCheck = Runnable {
        checkScheduled = false
        if (pendingCheckPkg.isNotEmpty()) handleCurrentWindow(pendingCheckPkg)
    }
    private val poll = object : Runnable {
        override fun run() {
            if (!polling) return
            pollWindow()
            handler.postDelayed(this, PollIntervalMillis)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        KomaGuardService.sync(this)
        if (!polling) {
            polling = true
            handler.removeCallbacks(poll)
            handler.postDelayed(poll, PollIntervalMillis)
        }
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
        val keyboard = isKeyboardPackage(pkg)
        if (type == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED) {
            if (!keyboard && BlockerPrefs.keywordFilter(this)) blockKeyword(event)
            if (!keyboard && pkg in YouTubePackages) {
                rememberYouTubeQuery(event)
                scheduleCheck(pkg)
            }
            return
        }
        if (keyboard || type == AccessibilityEvent.TYPE_VIEW_FOCUSED) return
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && isAppBlocked(pkg)) {
            blockApp(pkg)
            return
        }
        if (type == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            pkg.contains("settings", ignoreCase = true) &&
            FocusService.running(this)
        ) {
            // the window's text lands a frame or two after the state change: check once it settles
            handler.removeCallbacks(check)
            handler.postDelayed(check, CheckDelayMillis)
        }
        if (pkg in BrowserPackages || pkg in SocialPackages || isAppBlocked(pkg)) {
            scheduleCheck(pkg)
        }
    }

    private fun rememberWindowClass(pkg: String, event: AccessibilityEvent) {
        if (isKeyboardPackage(pkg) || pkg == "com.android.systemui") return
        lastWindowPkg = pkg
        lastWindowClass = event.className?.toString().orEmpty()
    }

    private fun rememberYouTubeQuery(event: AccessibilityEvent) {
        val source = event.source ?: return
        val id = shortId(source).orEmpty()
        val hint = listOfNotNull(
            source.hintText?.toString(),
            source.contentDescription?.toString(),
        ).joinToString(" ").lowercase()
        val isSearch = id.contains("search") || "search" in hint || "query" in hint
        if (!isSearch) return
        val text = source.text?.toString() ?: event.text?.joinToString(" ").orEmpty()
        lastYouTubeQuery = text.trim()
    }

    private fun scheduleCheck(pkg: String, delayMillis: Long = 60L) {
        pendingCheckPkg = pkg
        if (checkScheduled) return
        checkScheduled = true
        val now = SystemClock.uptimeMillis()
        val wait = maxOf(delayMillis, MinCheckGapMillis - (now - lastCheckAt))
        handler.postDelayed(eventCheck, wait.coerceAtLeast(0L))
    }

    private fun handleCurrentWindow(pkg: String) {
        if (!powerManager.isInteractive) return
        lastCheckAt = SystemClock.uptimeMillis()
        val root = rootInActiveWindow ?: return
        val rootPkg = root.packageName?.toString() ?: pkg
        if (rootPkg == packageName || isKeyboardPackage(rootPkg)) return
        if (lastWindowPkg != rootPkg) {
            lastWindowPkg = rootPkg
            lastWindowClass = ""
        }
        if (rootPkg !in YouTubePackages) lastYouTubeQuery = ""
        checkRoot(root, rootPkg)
    }

    private fun pollWindow() {
        if (!powerManager.isInteractive || !BlockerPrefs.anyProtectionEnabled(this)) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString() ?: return
        if (pkg == packageName || isKeyboardPackage(pkg)) return
        val blockedApps = BlockerPrefs.blockedApps(this)
        val needsBrowser = pkg in BrowserPackages && BlockerPrefs.blockedWebsites(this).isNotEmpty()
        val features = BlockerPrefs.socialFeatures(this)
        if (pkg !in blockedApps && !needsBrowser && !socialAppliesTo(pkg, features)) return
        lastCheckAt = SystemClock.uptimeMillis()
        if (lastWindowPkg != pkg) {
            lastWindowPkg = pkg
            lastWindowClass = ""
        }
        if (pkg !in YouTubePackages) lastYouTubeQuery = ""
        checkRoot(root, pkg)
    }

    private fun checkRoot(root: AccessibilityNodeInfo, pkg: String) {
        if (isAppBlocked(pkg)) {
            blockApp(pkg)
            return
        }
        if (pkg in BrowserPackages && blockBlockedWebsite(pkg, root)) return
        val features = BlockerPrefs.socialFeatures(this)
        if (features.isNotEmpty() && socialAppliesTo(pkg, features)) {
            handleSocialWindow(pkg, root, features)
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
        if (showToast) toast("Blocked by Koma")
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
    ): Boolean = when (pkg) {
        in InstagramPackages -> {
            if (BlockerPrefs.SocialInstagramReels in features && instagramReelsShowing(root)) {
                blockSocial(pkg, BlockerPrefs.SocialInstagramReels)
            } else {
                false
            }
        }
        in FacebookPackages -> {
            if (BlockerPrefs.SocialFacebookReels in features && facebookReelsShowing(root)) {
                blockSocial(pkg, BlockerPrefs.SocialFacebookReels)
            } else {
                false
            }
        }
        in SnapchatPackages -> {
            if (BlockerPrefs.SocialSnapchatReels in features && snapchatReelsShowing(root)) {
                blockSocial(pkg, BlockerPrefs.SocialSnapchatReels)
            } else {
                false
            }
        }
        in YouTubePackages -> handleYouTube(root, pkg, features)
        else -> false
    }

    private fun socialAppliesTo(pkg: String, features: Set<String>): Boolean = when (pkg) {
        in InstagramPackages -> BlockerPrefs.SocialInstagramReels in features
        in FacebookPackages -> BlockerPrefs.SocialFacebookReels in features
        in SnapchatPackages -> BlockerPrefs.SocialSnapchatReels in features
        in YouTubePackages ->
            BlockerPrefs.SocialYouTubeShorts in features || BlockerPrefs.SocialYouTubeStudy in features
        else -> false
    }

    private fun blockSocial(
        pkg: String,
        feature: String,
        message: String = "Blocked by Koma",
    ): Boolean {
        val key = "$pkg:$feature"
        val now = SystemClock.uptimeMillis()
        val repeat = key == lastSocialBlockKey && now - lastSocialBlockAt < SocialRepeatWindowMillis
        lastSocialBlockKey = key
        lastSocialBlockAt = now
        if (repeat) {
            // Back did not leave the blocked screen: Home is the reliable stop.
            if (now - lastHomeActionAt >= HomeRetryMillis) {
                lastHomeActionAt = now
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
        toast(message)
        scheduleCheck(pkg, FollowupCheckMillis)
        return true
    }

    private fun blockBlockedWebsite(pkg: String, root: AccessibilityNodeInfo): Boolean {
        val blocked = BlockerPrefs.blockedWebsites(this)
        if (blocked.isEmpty()) return false
        val hosts = HashSet<String>()
        collectBrowserHosts(root, hosts, IntArray(1), 0)
        val match = hosts.firstOrNull { BlockerPrefs.isBlockedWebsite(it, blocked) }
            ?: return false
        val key = "$pkg:$match"
        val now = SystemClock.uptimeMillis()
        if (key == lastWebsiteKey && now - lastWebsiteBlockAt < WebsiteBlockDebounceMillis) {
            return true
        }
        lastWebsiteKey = key
        lastWebsiteBlockAt = now
        performGlobalAction(GLOBAL_ACTION_BACK)
        toast("Blocked by Koma")
        return true
    }

    private fun collectBrowserHosts(
        node: AccessibilityNodeInfo?,
        out: MutableSet<String>,
        visited: IntArray,
        depth: Int,
    ) {
        if (node == null || depth > SocialMaxDepth || visited[0]++ > SocialMaxNodes) return
        if (node.isVisibleToUser) {
            val id = shortId(node).orEmpty()
            if (UrlFieldTokens.any { it in id }) {
                listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                    .forEach { raw ->
                        raw.split(Regex("\\s+")).forEach { token ->
                            BlockerPrefs.normalizeWebsite(token)?.let { out.add(it) }
                        }
                    }
            }
        }
        for (i in 0 until node.childCount) {
            collectBrowserHosts(node.getChild(i), out, visited, depth + 1)
        }
    }

    private fun toast(text: String) {
        val now = SystemClock.uptimeMillis()
        if (text == lastToastText && now - lastToastAt < SocialToastDebounceMillis) return
        lastToastText = text
        lastToastAt = now
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    // ── Social screen detectors ─────────────────────────────────────────────

    private fun instagramReelsShowing(root: AccessibilityNodeInfo): Boolean {
        if (lastWindowPkg in InstagramPackages) {
            val cls = lastWindowClass.lowercase()
            if ("clips" in cls || "reel" in cls) return true
        }
        return walkVisible(root) { node, id ->
            if (id in IgReelsIds || reelsIdSignal(id)) return@walkVisible true
            if (node.isSelected) {
                val label = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                    .joinToString(" ").lowercase()
                if ("reel" in label || "clips" in label) return@walkVisible true
            }
            false
        }
    }

    private fun facebookReelsShowing(root: AccessibilityNodeInfo): Boolean {
        if (lastWindowPkg in FacebookPackages) {
            val cls = lastWindowClass.lowercase()
            if ("reel" in cls || "clips" in cls) return true
        }
        return walkVisible(root) { node, id ->
            if (id in FbReelsIds || reelsIdSignal(id)) return@walkVisible true
            if (node.isSelected) {
                val label = listOfNotNull(node.text?.toString(), node.contentDescription?.toString())
                    .joinToString(" ").lowercase()
                if ("reel" in label || "clips" in label) return@walkVisible true
            }
            false
        }
    }

    private fun snapchatReelsShowing(root: AccessibilityNodeInfo): Boolean {
        if (lastWindowPkg in SnapchatPackages) {
            val cls = lastWindowClass.lowercase()
            if ("story" in cls || "stories" in cls || "spotlight" in cls) return true
        }
        return walkVisible(root) { node, id ->
            when {
                id.startsWith("df_large_story") -> true
                id.contains("spotlight_viewer") || id.contains("story_viewer") ||
                    id.contains("stories_viewer") -> true
                id == "ngs_community_icon_container" -> hasSelectedInSubtree(node, 4)
                node.isSelected -> {
                    val label = listOfNotNull(
                        node.text?.toString(),
                        node.contentDescription?.toString(),
                        id,
                    ).joinToString(" ").lowercase()
                    "stories" in label || "spotlight" in label || "ngs_community" in label
                }
                else -> false
            }
        }
    }

    // ── YouTube: Shorts blocker + Study Mode ───────────────────────────────

    private class YouTubeScan {
        var shorts = false
        var hasSearchUi = false
        var searchFieldNode: AccessibilityNodeInfo? = null
        var query = ""
        var hasResults = false
        var feedTab = false
        var feedNav = false
        var player = false
        var titleText: String? = null
        var titleTop = Int.MAX_VALUE
        var searchButton: AccessibilityNodeInfo? = null
        var searchButtonScore = 0
    }

    private fun handleYouTube(
        root: AccessibilityNodeInfo,
        pkg: String,
        features: Set<String>,
    ): Boolean {
        val study = BlockerPrefs.SocialYouTubeStudy in features
        val blockShorts = BlockerPrefs.SocialYouTubeShorts in features || study
        val scan = scanYouTube(root)
        if (blockShorts && scan.shorts) {
            return blockSocial(
                pkg,
                if (study) BlockerPrefs.SocialYouTubeStudy else BlockerPrefs.SocialYouTubeShorts,
                if (study) "Blocked by Koma · Study Mode" else "Blocked by Koma",
            )
        }
        if (!study) return false

        if (scan.query.isBlank() && (scan.feedTab || scan.feedNav)) return sendToSearch(pkg, scan)

        if (scan.hasSearchUi) {
            if (scan.query.isNotBlank()) {
                lastYouTubeQuery = scan.query
            } else if (scan.searchFieldNode != null) {
                lastYouTubeQuery = ""
            }
            if (scan.hasResults) {
                val query = scan.query.ifBlank { lastYouTubeQuery }
                if (query.isNotBlank() && !StudyFilter.isEducational(query)) {
                    return blockStudyQuery(pkg, scan, query)
                }
            }
            return false
        }

        if (scan.feedTab || scan.feedNav) return sendToSearch(pkg, scan)

        val metaFresh = SystemClock.uptimeMillis() - KomaNotificationListenerService.youtubeAt <= 15000L
        val metaTitle = if (metaFresh) KomaNotificationListenerService.youtubeTitle else ""
        val metaChannel = if (metaFresh) KomaNotificationListenerService.youtubeChannel else ""
        val uiTitle = scan.titleText.orEmpty()
        val title = uiTitle.ifBlank { metaTitle }
        if (scan.player || metaTitle.isNotBlank()) {
            // While YouTube is still swapping metadata the next poll rechecks; never block a blank title.
            if (title.isBlank()) return false
            val text = if (metaChannel.isBlank()) title else "$title $metaChannel"
            if (!StudyFilter.isEducational(text)) {
                return blockSocial(
                    pkg,
                    BlockerPrefs.SocialYouTubeStudy,
                    "Study Mode · not a study video",
                )
            }
            return false
        }

        // Channel, playlist, Explore and any other non-search YouTube surface.
        return sendToSearch(pkg, scan)
    }

    private fun scanYouTube(root: AccessibilityNodeInfo): YouTubeScan {
        val scan = YouTubeScan()
        val win = Rect()
        root.getBoundsInScreen(win)
        val screenH = win.height().takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        val navLabelsSeen = HashSet<String>()
        var visited = 0
        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > SocialMaxDepth || visited++ > SocialMaxNodes) return
            if (node.isVisibleToUser) {
                val id = shortId(node).orEmpty()
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                val cls = node.className?.toString().orEmpty()
                val lowerDesc = desc.lowercase()
                val lowerText = text.lowercase()

                if (!scan.shorts && isShortsId(id)) scan.shorts = true
                val labelTokens = Regex("[a-z]+").findAll("$text $desc").map { it.value }.toSet()
                if (node.isSelected) {
                    if ("shorts" in labelTokens) scan.shorts = true
                    if (labelTokens.any { it in YouTubeFeedTabs }) scan.feedTab = true
                    if (id.contains("shorts") || id == "shorts_tab") scan.shorts = true
                }
                val exactLabel = lowerText.ifBlank { lowerDesc }
                if (exactLabel in YouTubeNavTabs || id.contains("tab") && labelTokens.any { it in YouTubeNavTabs }) {
                    labelTokens.filter { it in YouTubeNavTabs }.forEach { navLabelsSeen += it }
                }

                val isEdit = node.isEditable || cls.contains("EditText", ignoreCase = true)
                val hints = listOf(id, lowerDesc, node.hintText?.toString().orEmpty().lowercase())
                val hintSaysSearch = hints.any { "search" in it || "query" in it }
                if (id.contains("search_edit_text") || id.contains("search_query") ||
                    (isEdit && hintSaysSearch)
                ) {
                    scan.hasSearchUi = true
                    scan.searchFieldNode = node
                    scan.query = if (lowerText == "search") "" else text
                }

                if (!scan.hasResults) {
                    if (id.contains("video_renderer") || id.contains("compact_video") ||
                        id.contains("search_result")
                    ) {
                        scan.hasResults = true
                    } else if (text.isNotBlank() && ViewsRegex.containsMatchIn(text)) {
                        scan.hasResults = true
                    }
                }

                if (!scan.player) {
                    if (id.contains("player") &&
                        !id.contains("miniplayer_control") &&
                        (run {
                            val r = Rect()
                            node.getBoundsInScreen(r)
                            r.height() >= screenH * 25 / 100
                        } || id.contains("reel_player") || id.contains("shorts_player"))
                    ) {
                        scan.player = true
                    }
                    if ("pause video" in lowerDesc || "play video" in lowerDesc) scan.player = true
                    if (id.contains("watch_player") || id.contains("player_fragment") ||
                        id.contains("watch_metadata")
                    ) {
                        scan.player = true
                    }
                }

                if (text.length in 4..200) {
                    val titleId = id == "title" || id.contains("video_title") || id.contains("watch_title")
                    val excluded = id.contains("playlist") || id.contains("comment") ||
                        id.contains("chip") || id.contains("section") ||
                        id.contains("menu") || id.contains("tab")
                    if (titleId && !excluded) {
                        val r = Rect()
                        node.getBoundsInScreen(r)
                        if (r.top < scan.titleTop) {
                            scan.titleTop = r.top
                            scan.titleText = text
                        }
                    }
                }

                if (!node.isEditable && !id.contains("search_edit")) {
                    var score = 0
                    if (id.contains("menu_search") || id == "search" || id == "search_button") {
                        score = 5
                    } else if (lowerDesc == "search" || lowerText == "search") {
                        score = 4
                    } else if (id.contains("search") &&
                        (id.contains("icon") || id.contains("button") ||
                            id.contains("bar") || id.contains("box") || id.endsWith("_search"))
                    ) {
                        score = 3
                    }
                    if (score > scan.searchButtonScore) {
                        val target = clickableAncestor(node, 4)
                        if (target != null) {
                            scan.searchButton = target
                            scan.searchButtonScore = score
                        }
                    }
                }
            }
            for (i in 0 until node.childCount) walk(node.getChild(i), depth + 1)
        }
        walk(root, 0)
        if (navLabelsSeen.size >= 2 || "subscriptions" in navLabelsSeen || "library" in navLabelsSeen) {
            scan.feedNav = true
        }
        return scan
    }

    /** Reels viewer nodes share a clip/reel prefix, but nav tabs and badges share it too. */
    private fun reelsIdSignal(id: String): Boolean {
        if (id.isBlank()) return false
        if ("reel" !in id && "clips" !in id) return false
        if (listOf("tab", "button", "icon", "badge", "nav", "menu").any { it in id }) return false
        return listOf(
            "viewer", "player", "pager", "video", "media", "root", "container",
            "overlay", "ufi", "caption", "author", "swipe",
        ).any { it in id }
    }

    private fun sendToSearch(pkg: String, scan: YouTubeScan): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastFeedRedirectAt >= FeedRedirectDebounceMillis) {
            lastFeedRedirectAt = now
            val button = scan.searchButton
            if (button != null && button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                toast("Study Mode · Search only")
            }
        }
        scheduleCheck(pkg, 350L)
        return true
    }

    private fun blockStudyQuery(pkg: String, scan: YouTubeScan, query: String): Boolean {
        val now = SystemClock.uptimeMillis()
        val key = "$pkg:$query"
        val repeat = key == lastStudyQueryKey && now - lastStudyQueryAt < SocialRepeatWindowMillis
        lastStudyQueryKey = key
        lastStudyQueryAt = now
        val field = scan.searchFieldNode
        if (field != null && setNodeText(field, "")) {
            lastYouTubeQuery = ""
            if (repeat) performGlobalAction(GLOBAL_ACTION_BACK)
        } else if (repeat) {
            if (now - lastHomeActionAt >= HomeRetryMillis) {
                lastHomeActionAt = now
                performGlobalAction(GLOBAL_ACTION_HOME)
            }
        } else {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
        toast("Study Mode · educational searches only")
        scheduleCheck(pkg, FollowupCheckMillis)
        return true
    }

    private fun setNodeText(node: AccessibilityNodeInfo, value: String): Boolean {
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value)
        }
        return runCatching { node.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args) }
            .getOrDefault(false)
    }

    private fun clickableAncestor(node: AccessibilityNodeInfo, maxUp: Int): AccessibilityNodeInfo? {
        var current: AccessibilityNodeInfo? = node
        var steps = 0
        while (current != null && steps <= maxUp) {
            if (current.isClickable) return current
            current = current.parent
            steps++
        }
        return null
    }

    private fun isShortsId(id: String): Boolean =
        id in ShortsIds ||
            (id.startsWith("reel_") && !id.startsWith("reel_time_bar")) ||
            id.contains("reel_player") || id.contains("reel_pager") ||
            ((id.startsWith("shorts_")) &&
                (id.contains("player") || id.contains("pager") ||
                    id.contains("viewer") || id.contains("container")))

    private fun shortId(node: AccessibilityNodeInfo): String? =
        node.viewIdResourceName?.substringAfterLast('/')?.lowercase()

    private fun walkVisible(
        root: AccessibilityNodeInfo,
        predicate: (AccessibilityNodeInfo, String) -> Boolean,
    ): Boolean {
        var visited = 0
        fun walk(node: AccessibilityNodeInfo?, depth: Int): Boolean {
            if (node == null || depth > SocialMaxDepth || visited++ > SocialMaxNodes) return false
            if (node.isVisibleToUser && predicate(node, shortId(node).orEmpty())) return true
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
        BlockerPrefs.blockedApps(this).contains(pkg)

    private fun blockApp(pkg: String) {
        val now = SystemClock.uptimeMillis()
        if (pkg == lastBlockedPackage && now - lastBlockedAt < BlockDebounceMillis) return
        lastBlockedPackage = pkg
        lastBlockedAt = now
        performGlobalAction(GLOBAL_ACTION_HOME)
        toast("Blocked by Koma")
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        polling = false
        handler.removeCallbacks(poll)
        handler.removeCallbacks(eventCheck)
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
        const val SocialRepeatWindowMillis = 1500L
        const val HomeRetryMillis = 700L
        const val FollowupCheckMillis = 300L
        const val MinCheckGapMillis = 150L
        const val PollIntervalMillis = 450L
        const val WebsiteBlockDebounceMillis = 900L
        const val SocialToastDebounceMillis = 1500L
        const val FeedRedirectDebounceMillis = 1200L
        const val MaxDepth = 24
        const val SocialMaxDepth = 30
        const val SocialMaxNodes = 3000
        val SearchFieldTokens = listOf(
            "search", "query", "omnibox", "url_bar", "url bar", "address bar",
            "type url", "enter url",
        )
        val ChatFieldTokens = listOf("message", "chat", "send", "reply", "comment")
        val UrlFieldTokens = listOf(
            "url_bar", "urlbar", "url_view", "url_viewer", "omnibox",
            "address_bar", "addressbar", "location_bar", "locationbar",
            "edit_url", "browser_url", "toolbar_url",
        )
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
        val FacebookPackages = setOf("com.facebook.katana", "com.facebook.lite")
        val InstagramPackages = setOf("com.instagram.android")
        val SnapchatPackages = setOf("com.snapchat.android")
        val YouTubePackages = setOf("com.google.android.youtube")
        val SocialPackages = InstagramPackages + FacebookPackages + SnapchatPackages + YouTubePackages
        val YouTubeFeedTabs = setOf(
            "home", "shorts", "subscriptions", "library", "you", "profile", "explore", "trending",
        )
        val YouTubeNavTabs = setOf("home", "subscriptions", "library", "you")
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
            "clips_viewer_fragment",
            "clips_viewer_container",
            "clips_recycler",
        )
        val FbReelsIds = setOf(
            "reels_viewer",
            "reels_player",
            "reels_pager",
            "reels_root_layout",
            "reel_viewer",
            "fb_reels_viewer",
            "clips_viewer",
        )
        val ShortsIds = setOf(
            "shorts_video_pager",
            "shorts_player",
            "shorts_container",
        )
    }
}
