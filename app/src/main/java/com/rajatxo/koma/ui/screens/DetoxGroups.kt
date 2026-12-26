package com.rajatxo.koma.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext

private enum class DetoxGroupKind(val title: String) {
    Distracting("Distracting"),
    AlwaysAllowed("Always allowed"),
    NeverAllowed("Never allowed"),
}

private data class DetoxApp(
    val packageName: String,
    val label: String,
)

private data class DetoxAppGroup(
    val kind: DetoxGroupKind,
    val count: Int = 0,
    val previews: List<DetoxApp> = emptyList(),
)

private data class DetoxGroupsState(
    val loaded: Boolean = false,
    val groups: List<DetoxAppGroup> = DetoxGroupKind.entries.map { DetoxAppGroup(it) },
)

private data class AppCandidate(
    val info: ApplicationInfo,
    val packageName: String,
    val label: String,
    val kind: DetoxGroupKind,
)

// Core phone tools stay reachable; everything else is sorted by what it is for.
private val AlwaysAllowedHints = listOf(
    "dialer", "phone", "telecom", "messaging", "messages", "mms", "sms", "contacts",
    "settings", "deskclock", "clock", "alarm", "camera", "calendar", "calculator",
    "maps", "navigation", "documentsui", "filemanager", "files", "keyboard",
    "inputmethod", "emergency", "launcher", "systemui", "permissioncontroller",
    "packageinstaller",
)
private val AlwaysAllowedLabels = setOf(
    "phone", "messages", "contacts", "settings", "camera", "clock", "calendar",
    "calculator", "maps", "files", "keyboard", "emergency",
)

// Games are treated as never allowed during focus.
private val NeverAllowedHints = listOf(
    "com.supercell", "com.mojang", "com.roblox", "com.epicgames", "com.riotgames",
    "com.ea.", "com.gameloft", "com.king.", "com.zynga", "com.tencent", "com.mihoyo",
    "com.pubg", "com.dts.freefire", "com.miniclip", "com.garena", "com.netmarble",
    "com.nexon", "com.bandainamco", "com.sega", "com.ubisoft", "com.activision",
    "com.bethsoft", "com.rockstargames", "com.warnerbros", "com.playrix", "com.outfit7",
    "com.rovio", "com.innersloth",
)

// Social, media, shopping and browser apps are the usual distractions.
private val DistractingHints = listOf(
    "instagram", "facebook", "threads", "tiktok", "musical", "youtube", "snapchat",
    "twitter", "reddit", "discord", "netflix", "twitch", "pinterest", "linkedin",
    "tumblr", "whatsapp", "telegram", "messenger", "wechat", "viber", "signal",
    "spotify", "soundcloud", "deezer", "audible", "podcast", "pandora",
    "chrome", "firefox", "brave", "opera", "browser", "sbrowser", "edge", "duckduckgo",
    "amazon", "flipkart", "ebay", "etsy", "aliexpress", "myntra", "ajio", "meesho",
    "shopping", "shop", "news", "bbc", "cnn", "flipboard", "feedly", "prime video",
    "hotstar", "disney", "hulu", "plex", "9gag", "imgur", "quora", "tinder", "bumble",
    "hinge", "dating", "gallery", "photos",
)

private fun classifyApp(packageName: String, label: String, category: Int): DetoxGroupKind {
    val pkg = packageName.lowercase()
    val name = label.lowercase()
    if (AlwaysAllowedHints.any { pkg.contains(it) } || name in AlwaysAllowedLabels) {
        return DetoxGroupKind.AlwaysAllowed
    }
    if (category == ApplicationInfo.CATEGORY_GAME || NeverAllowedHints.any { pkg.contains(it) }) {
        return DetoxGroupKind.NeverAllowed
    }
    val distractingCategory = category == ApplicationInfo.CATEGORY_SOCIAL ||
        category == ApplicationInfo.CATEGORY_VIDEO ||
        category == ApplicationInfo.CATEGORY_AUDIO ||
        category == ApplicationInfo.CATEGORY_NEWS ||
        category == ApplicationInfo.CATEGORY_IMAGE
    if (distractingCategory || DistractingHints.any { pkg.contains(it) || name.contains(it) }) {
        return DetoxGroupKind.Distracting
    }
    return DetoxGroupKind.AlwaysAllowed
}

private const val DetoxGroupLimit = 10

private fun loadGroups(context: Context): List<DetoxAppGroup> = runCatching {
    val pm = context.packageManager
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val candidates = pm.queryIntentActivities(launcherIntent, 0)
        .asSequence()
        .mapNotNull { it.activityInfo?.applicationInfo }
        .filter { it.packageName != context.packageName }
        .distinctBy { it.packageName }
        .map { info ->
            val label = runCatching { pm.getApplicationLabel(info).toString() }
                .getOrDefault(info.packageName)
                .ifBlank { info.packageName }
            AppCandidate(info, info.packageName, label, classifyApp(info.packageName, label, info.category))
        }
        .toList()

    DetoxGroupKind.entries.map { kind ->
        val apps = candidates.filter { it.kind == kind }
            .sortedBy { it.label.lowercase() }
            .take(DetoxGroupLimit)
        DetoxAppGroup(
            kind = kind,
            count = apps.size,
            previews = apps.take(3).map { DetoxApp(it.packageName, it.label) },
        )
    }
}.getOrDefault(DetoxGroupKind.entries.map { DetoxAppGroup(it) })

private val DetoxIconCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

/** Every launchable app on the phone, sorted by label, for feature app pickers. */
internal fun loadInstalledApps(context: Context): List<Pair<String, String>> = runCatching {
    val pm = context.packageManager
    val homePackage = pm.resolveActivity(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
        PackageManager.MATCH_DEFAULT_ONLY,
    )?.activityInfo?.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    pm.queryIntentActivities(launcherIntent, 0)
        .asSequence()
        .mapNotNull { it.activityInfo?.applicationInfo }
        .filter { it.packageName != context.packageName && it.packageName != homePackage }
        .distinctBy { it.packageName }
        .map { info ->
            val label = runCatching { pm.getApplicationLabel(info).toString() }
                .getOrDefault(info.packageName)
                .ifBlank { info.packageName }
            info.packageName to label
        }
        .sortedBy { it.second.lowercase() }
        .toList()
}.getOrDefault(emptyList())

internal fun loadIcon(pm: android.content.pm.PackageManager, packageName: String): ImageBitmap? {
    DetoxIconCache[packageName]?.let { return it }
    return runCatching {
        val info = pm.getApplicationInfo(packageName, 0)
        val side = 144
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        pm.getApplicationIcon(info).apply { setBounds(0, 0, side, side) }
            .draw(android.graphics.Canvas(bitmap))
        bitmap.asImageBitmap().also { DetoxIconCache[packageName] = it }
    }.getOrNull()
}

private val DetoxGroupsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val DetoxGroupsLock = Any()
private var DetoxGroupsJob: Deferred<List<DetoxAppGroup>>? = null

@Volatile
private var DetoxGroupsCache: List<DetoxAppGroup>? = null

private fun groupsJob(context: Context): Deferred<List<DetoxAppGroup>> =
    synchronized(DetoxGroupsLock) {
        DetoxGroupsJob ?: DetoxGroupsScope.async {
            val app = context.applicationContext
            val groups = loadGroups(app)
            DetoxGroupsCache = groups
            // Load the visible icons too, so the cards appear complete.
            val pm = app.packageManager
            groups.flatMap { it.previews }.forEach { loadIcon(pm, it.packageName) }
            groups
        }.also { DetoxGroupsJob = it }
    }

/** Start the installed-app scan at launch so Detox opens with the groups ready. */
internal fun warmDetoxGroups(context: Context) {
    groupsJob(context)
}

@Composable
internal fun DetoxGroupsSection(width: Dp) {
    val context = LocalContext.current
    val cached = DetoxGroupsCache
    val state by produceState(
        initialValue = if (cached != null) {
            DetoxGroupsState(loaded = true, groups = cached)
        } else {
            DetoxGroupsState()
        },
        key1 = context,
    ) {
        if (value.loaded) return@produceState
        value = DetoxGroupsState(loaded = true, groups = groupsJob(context).await())
    }
    val cardWidth = width * 0.41f
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = width * 0.005f),
        contentPadding = PaddingValues(horizontal = width * 0.065f),
        horizontalArrangement = Arrangement.spacedBy(width * 0.026f),
    ) {
        state.groups.forEach { group ->
            item(key = group.kind.name) {
                DetoxGroupCard(
                    cardWidth = cardWidth,
                    group = group,
                )
            }
        }
        item(key = "custom") {
            DetoxCustomGroupCard(cardWidth = cardWidth)
        }
    }
}

@Composable
private fun DetoxGroupCard(
    cardWidth: Dp,
    group: DetoxAppGroup,
) {
    val density = LocalDensity.current
    val titleSize = with(density) { (cardWidth * 0.092f).toSp() }
    val cardScale = 0.93f
    val iconSize = cardWidth * 0.315f * cardScale
    val gap = cardWidth * 0.085f * cardScale
    Column(
        modifier = Modifier.width(cardWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(cardScale)
                .aspectRatio(1.02f)
                .detoxCard()
                .glossyRim(DetoxCardShape)
                .padding(cardWidth * 0.10f * cardScale),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconSlot(group.previews.getOrNull(0), iconSize)
                    AppIconSlot(group.previews.getOrNull(1), iconSize)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(gap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconSlot(group.previews.getOrNull(2), iconSize)
                    if (group.count > 3) {
                        OverflowSlot(group.count - 3, iconSize)
                    } else {
                        Spacer(Modifier.size(iconSize))
                    }
                }
            }
        }
        Spacer(Modifier.height(cardWidth * 0.085f))
        Text(
            text = group.kind.title,
            color = KomaColors.Cream,
            fontFamily = PoppinsFamily,
            fontSize = titleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun AppIconSlot(app: DetoxApp?, size: Dp) {
    if (app == null) {
        Spacer(Modifier.size(size))
        return
    }
    val context = LocalContext.current
    val icon by produceState(
        initialValue = DetoxIconCache[app.packageName],
        key1 = app.packageName,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                loadIcon(context.packageManager, app.packageName)
            }
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun OverflowSlot(extra: Int, size: Dp) {
    val fontSize = with(LocalDensity.current) { (size * 0.34f).toSp() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF2C2C2E)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+$extra",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetoxCustomGroupCard(cardWidth: Dp) {
    val density = LocalDensity.current
    val titleSize = with(density) { (cardWidth * 0.092f).toSp() }
    Column(
        modifier = Modifier.width(cardWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .aspectRatio(1.02f)
                .detoxCard()
                .glossyRim(DetoxCardShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Create group block",
                    color = KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontSize = with(density) { (cardWidth * 0.084f).toSp() },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(cardWidth * 0.09f))
                Box(
                    modifier = Modifier
                        .size(cardWidth * 0.26f)
                        .clip(CircleShape)
                        .background(Color(0xFF2A2A2D)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(cardWidth * 0.12f)) {
                        val stroke = size.minDimension * 0.11f
                        val color = KomaColors.Cream
                        drawLine(
                            color,
                            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.12f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.88f),
                            stroke,
                            StrokeCap.Round,
                        )
                        drawLine(
                            color,
                            androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.5f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.5f),
                            stroke,
                            StrokeCap.Round,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(cardWidth * 0.085f))
        Text(
            text = "Custom blocking",
            color = KomaColors.Cream,
            fontFamily = PoppinsFamily,
            fontSize = titleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
