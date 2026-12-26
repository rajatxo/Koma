package com.rajatxo.koma.ui.screens

import android.app.TimePickerDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val SectionCardColor = Color(0xFF181818)

internal val BlockerSectionTitles = listOf(
    "Mindful Launch",
    "Porn Blocker",
    "Social media blocker",
    "Notification blocker",
    "General blocker",
    "Custom blocking",
    "Alerts & Reminder",
)

/** Plain blocker sections: tracked headings like Group Blocking, then icon toggles. */
@Composable
fun BlockerCard(
    width: Dp,
    modifier: Modifier = Modifier,
    onHeadingPositioned: (index: Int, centerY: Float) -> Unit = { _, _ -> },
    headingHidden: (index: Int) -> Boolean = { false },
) {
    val u = width / 390f // one design unit
    val edge = width * 0.065f
    val headingSize = with(LocalDensity.current) { (width * 0.055f).toSp() }
    Column(modifier.fillMaxWidth()) {
        BlockerSectionTitles.forEachIndexed { i, title ->
            val trackIndex = i + 1
            if (i > 0) Spacer(Modifier.height(u * 28))
            Text(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        onHeadingPositioned(
                            trackIndex,
                            it.positionInRoot().y + it.size.height / 2f,
                        )
                    }
                    // Hidden while the header copy is carrying it.
                    .graphicsLayer {
                        alpha = if (headingHidden(trackIndex)) 0f else 1f
                    }
                    .padding(start = edge),
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = headingSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(u * 18))
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = width * 0.04f)
                    .background(SectionCardColor, RoundedCornerShape(u * 24))
                    .padding(horizontal = u * 22, vertical = u * 4),
            ) {
                when (i) {
                    0 -> MindfulOptions(u)
                    1 -> PornBlockerOptions(u)
                    2 -> SocialBlockerOptions(u)
                    3 -> ToggleListOptions(u, NotificationBlockOptions)
                    4 -> ToggleListOptions(u, GeneralBlockOptions)
                    5 -> ToggleListOptions(u, CustomBlockOptions)
                    else -> ToggleListOptions(u, AlertsReminderOptions)
                }
            }
        }
    }
}

/** Rows inside the Mindful Launch section. */
@Composable
private fun MindfulOptions(u: Dp) {
    var breathe by rememberSaveable { mutableStateOf(true) }
    var askWhy by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(true) }
    var holdToOpen by rememberSaveable { mutableStateOf(false) }
    var wait by rememberSaveable { mutableStateOf("10s") }
    var allowance by rememberSaveable { mutableStateOf("5") }
    var selectedApps by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    AppPickerRow(u, Icons.Outlined.List, selectedApps, onChange = { selectedApps = it })
    ToggleRow(u, Icons.Filled.FavoriteBorder, "Breathing pause", "A short breath before the app opens", breathe) { breathe = it }
    ToggleRow(u, Icons.Filled.Info, "Ask why", "Pick a reason before continuing", askWhy) { askWhy = it }
    ToggleRow(u, Icons.Filled.Done, "Hold to open", "Press and hold instead of a tap", holdToOpen) { holdToOpen = it }
    ToggleRow(u, Icons.Filled.DateRange, "Time spent today", "Show it on the pause screen", showTime) { showTime = it }
    Divider(u)
    OptionRow(u, Icons.Outlined.DateRange, "Wait time", listOf("5s", "10s", "20s"), wait) { wait = it }
    Divider(u)
    OptionRow(u, Icons.Outlined.Star, "Daily allowance", listOf("3", "5", "Unlimited"), allowance) { allowance = it }
}

private data class ToggleSpec(
    val title: String,
    val sub: String = "",
    val icon: ImageVector,
)

private data class SocialToggleSpec(
    val id: String,
    val title: String,
    val sub: String,
    val icon: ImageVector,
)

private data class DnsPreset(val id: String, val label: String, val host: String)

private val DnsPresets = listOf(
    DnsPreset("cloudflare", "Cloudflare", "family.cloudflare-dns.com"),
    DnsPreset("adguard", "AdGuard", "family.adguard-dns.com"),
)

@Composable
private fun PornBlockerOptions(u: Dp) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var dnsHost by remember { mutableStateOf(BlockerPrefs.privateDnsHost(context)) }
    var providerId by remember {
        mutableStateOf(BlockerPrefs.dnsProvider(context) ?: DnsPresets.first().id)
    }
    var blockedApps by remember {
        val initial = BlockerPrefs.blockedApps(context)
        mutableStateOf(ArrayList(initial))
    }
    var keywordFilter by remember { mutableStateOf(BlockerPrefs.keywordFilter(context)) }

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dnsHost = BlockerPrefs.privateDnsHost(context)
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val provider = DnsPresets.firstOrNull { it.id == providerId } ?: DnsPresets.first()
    val filterOn = !dnsHost.isNullOrBlank()

    Row(
        Modifier.fillMaxWidth().padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, Icons.Filled.Lock)
        Spacer(Modifier.width(u * 12))
        Column(Modifier.weight(1f)) {
            Label("Adult content filter", u * 14)
            Label(
                if (filterOn) "On · $dnsHost" else "Blocks adult sites using Android Private DNS",
                u * 11,
                color = Color(0xFF9C9C9C),
                fontFamily = PoppinsFamily,
            )
        }
        Spacer(Modifier.width(u * 10))
        Box(
            Modifier
                .clip(RoundedCornerShape(u * 10))
                .background(
                    if (filterOn) Color.White else Color.White.copy(alpha = 0.12f),
                )
                .padding(horizontal = u * 8, vertical = u * 4),
        ) {
            Label(
                if (filterOn) "On" else "Off",
                u * 11,
                color = if (filterOn) Color.Black else Color.White,
                fontFamily = PoppinsFamily,
            )
        }
    }
    Divider(u)
    OptionRow(
        u,
        Icons.Filled.Settings,
        "Provider",
        DnsPresets.map { it.label },
        provider.label,
    ) { label ->
        val picked = DnsPresets.first { it.label == label }
        providerId = picked.id
        BlockerPrefs.saveDnsProvider(context, picked.id)
    }
    Divider(u)
    Row(
        Modifier.fillMaxWidth().padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, Icons.Filled.Info)
        Spacer(Modifier.width(u * 12))
        Column(Modifier.weight(1f)) {
            Label(provider.host, u * 13)
            Label(
                "Copies the hostname and opens Private DNS",
                u * 11,
                color = Color(0xFF9C9C9C),
                fontFamily = PoppinsFamily,
            )
        }
        Spacer(Modifier.width(u * 10))
        Box(
            Modifier
                .height(u * 36)
                .clip(RoundedCornerShape(u * 12))
                .background(Color.White)
                .clickable(role = Role.Button) {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("Private DNS hostname", provider.host),
                    )
                    Toast.makeText(context, "Hostname copied", Toast.LENGTH_SHORT).show()
                    BlockerPrefs.openPrivateDnsSettings(context)
                }
                .padding(horizontal = u * 12),
            contentAlignment = Alignment.Center,
        ) {
            Label("Set up", u * 13, color = Color.Black, fontFamily = PoppinsFamily)
        }
    }
    Divider(u)
    AppPickerRow(
        u = u,
        icon = Icons.Filled.List,
        selected = blockedApps,
        onChange = {
            blockedApps = it
            BlockerPrefs.saveBlockedApps(context, it.toSet())
        },
        title = "Block apps",
        hint = "Closes selected apps when opened (needs Accessibility).",
    )
    ToggleRow(
        u = u,
        icon = Icons.Filled.Search,
        title = "Block porn keywords",
        sub = "Clears adult keywords in search and address boxes, not chats. Best effort, on-device.",
        checked = keywordFilter,
    ) {
        keywordFilter = it
        BlockerPrefs.saveKeywordFilter(context, it)
    }
}

@Composable
private fun SocialBlockerOptions(u: Dp) {
    val context = LocalContext.current
    var selectedApps by remember {
        val initial = BlockerPrefs.socialBlockedApps(context)
        mutableStateOf(ArrayList(initial))
    }
    var scheduled by remember { mutableStateOf(BlockerPrefs.socialScheduleEnabled(context)) }
    var start by remember { mutableStateOf(BlockerPrefs.socialStartMinute(context)) }
    var end by remember { mutableStateOf(BlockerPrefs.socialEndMinute(context)) }
    var features by remember { mutableStateOf(BlockerPrefs.socialFeatures(context)) }

    AppPickerRow(
        u = u,
        icon = Icons.Filled.List,
        selected = selectedApps,
        onChange = {
            selectedApps = it
            BlockerPrefs.saveSocialBlockedApps(context, it.toSet())
        },
        title = "Block social apps",
        hint = "Closes selected apps when opened (needs Accessibility).",
    )
    ToggleRow(
        u = u,
        icon = Icons.Filled.DateRange,
        title = "Use schedule",
        sub = if (scheduled) {
            "Only block during the time window below."
        } else {
            "Off: block selected apps all day."
        },
        checked = scheduled,
    ) {
        scheduled = it
        BlockerPrefs.saveSocialScheduleEnabled(context, it)
    }
    if (scheduled) {
        Divider(u)
        TimeRow(u, Icons.Filled.DateRange, "Start", start) {
            pickMinute(context, start) {
                start = it
                BlockerPrefs.saveSocialStartMinute(context, it)
            }
        }
        Divider(u)
        TimeRow(u, Icons.Filled.DateRange, "End", end) {
            pickMinute(context, end) {
                end = it
                BlockerPrefs.saveSocialEndMinute(context, it)
            }
        }
    }
    SocialBlockOptions.forEach { spec ->
        ToggleRow(
            u = u,
            icon = spec.icon,
            title = spec.title,
            sub = spec.sub,
            checked = spec.id in features,
        ) { enabled ->
            features = if (enabled) features + spec.id else features - spec.id
            BlockerPrefs.saveSocialFeatures(context, features)
        }
    }
}

private val SocialBlockOptions = listOf(
    SocialToggleSpec(
        BlockerPrefs.SocialWhatsAppChannels,
        "Block Whatsapp Channels",
        "Best effort · backs out of channel screens",
        Icons.Filled.Call,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialTelegramSearch,
        "Block Telegram Search",
        "Best effort · backs out of search",
        Icons.Filled.Send,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialFacebookSearch,
        "Block Facebook Search",
        "Best effort · backs out of search",
        Icons.Filled.Person,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialInstagramSearch,
        "Block Instagram Search",
        "Best effort · backs out of search",
        Icons.Filled.AccountCircle,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialInstagramReels,
        "Block Instagram Reels",
        "Best effort · backs out of Reels",
        Icons.Filled.PlayArrow,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialXSearch,
        "Block X (Twitter) Search",
        "Best effort · backs out of search",
        Icons.Filled.Close,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialSnapchatSearch,
        "Block Snapchat Search",
        "Best effort · backs out of search",
        Icons.Filled.AccountBox,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialSnapchatStories,
        "Block Snapchat Stories",
        "Best effort · backs out of Stories",
        Icons.Filled.Share,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialYouTubeSearch,
        "Block Youtube Search",
        "Best effort · backs out of search",
        Icons.Filled.Search,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialYouTubeShorts,
        "Block Youtube Shorts",
        "Best effort · backs out of Shorts",
        Icons.Filled.KeyboardArrowUp,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialYouTubeIncognito,
        "Block Youtube Incognito",
        "Best effort · backs out of Incognito",
        Icons.Filled.Menu,
    ),
)

@Composable
private fun TimeRow(
    u: Dp,
    icon: ImageVector,
    title: String,
    minute: Int,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, icon)
        Spacer(Modifier.width(u * 12))
        Label(title, u * 14, Modifier.weight(1f))
        Box(
            Modifier
                .clip(RoundedCornerShape(u * 12))
                .background(Color.White.copy(alpha = 0.12f))
                .padding(horizontal = u * 14, vertical = u * 8),
        ) {
            Label(formatMinute(minute), u * 14, fontFamily = PoppinsFamily)
        }
    }
}

private fun pickMinute(context: Context, minute: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, hour, min -> onPicked(hour * 60 + min) },
        minute / 60,
        minute % 60,
        true,
    ).show()
}

private fun formatMinute(minute: Int): String =
    "%02d:%02d".format(minute / 60, minute % 60)

@Composable
private fun ToggleListOptions(u: Dp, options: List<ToggleSpec>) {
    var mask by rememberSaveable { mutableStateOf(0) }
    options.forEachIndexed { i, spec ->
        val bit = 1 shl i
        ToggleRow(
            u = u,
            icon = spec.icon,
            title = spec.title,
            sub = spec.sub,
            checked = mask and bit != 0,
            dividerAbove = i > 0,
        ) { mask = mask xor bit }
    }
}

private val NotificationBlockOptions = listOf(
    ToggleSpec("Block all notifications", "Silence every app alert while focusing", Icons.Filled.Notifications),
    ToggleSpec("Block push notifications", "Stop banner and sound alerts", Icons.Filled.Phone),
    ToggleSpec("Block lock screen notifications", "Hide notification content when locked", Icons.Outlined.Lock),
    ToggleSpec("Block notification badges", "Remove unread count dots", Icons.Filled.AddCircle),
    ToggleSpec("Block heads-up alerts", "Stop alerts popping over apps", Icons.Filled.KeyboardArrowDown),
)

private val GeneralBlockOptions = listOf(
    ToggleSpec("Block Setting Section", "Blocks keywords in phone settings", Icons.Filled.Settings),
    ToggleSpec("Block Phone Reboot", "Stops restarting your phone", Icons.Filled.Refresh),
    ToggleSpec("Block In-App Browsing", "Blocks browsers inside all apps", Icons.Filled.Build),
    ToggleSpec("Block Split Screen", "Stops split-screen multitasking", Icons.Filled.Add),
    ToggleSpec("Prevent Uninstall", "Stops removing the app", Icons.Filled.Delete),
    ToggleSpec("Block Newly Installed Apps", "Blocks apps installed after setup", Icons.Filled.Create),
    ToggleSpec("Block Newly Installed Browsers", "Blocks new browser installs", Icons.Filled.KeyboardArrowRight),
    ToggleSpec("Block Unsupported Browsers", "Only allows Chrome, Edge, Brave, Opera and Firefox", Icons.Filled.Check),
)

private val CustomBlockOptions = listOf(
    ToggleSpec("Lock Koma", "Password locks the Koma app", Icons.Filled.Lock),
    ToggleSpec("Custom block screen text", "Message shown when a site is blocked", Icons.Filled.Edit),
    ToggleSpec("Custom redirect", "Redirect blocked sites to a URL", Icons.AutoMirrored.Filled.ArrowForward),
)

private val AlertsReminderOptions = listOf(
    ToggleSpec("Accountability partner", "A partner approves changes to blocking settings", Icons.Filled.ThumbUp),
    ToggleSpec("Daily Affirmations", "Phone locks each morning until affirmations are spoken", Icons.Filled.CheckCircle),
    ToggleSpec("Streak reminders", "Alerts to keep your detox streak going", Icons.Outlined.Favorite),
    ToggleSpec("Daily usage report", "Summary of focused and blocked time", Icons.Outlined.List),
)

/** First row of the Mindful Launch section: pick which apps the feature applies to. */
@Composable
private fun AppPickerRow(
    u: Dp,
    icon: ImageVector,
    selected: ArrayList<String>,
    onChange: (ArrayList<String>) -> Unit,
    title: String = "Apps",
    hint: String = "",
) {
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf(false) }
    var apps by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(picking) {
        if (picking && apps.isEmpty()) {
            apps = withContext(Dispatchers.IO) { loadInstalledApps(context) }
        }
    }
    Column(Modifier.fillMaxWidth().padding(vertical = u * 10)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RowIcon(u, icon)
            Spacer(Modifier.width(u * 12))
            Column(Modifier.weight(1f)) {
                Label(title, u * 14)
                Label(
                    when (selected.size) {
                        0 -> "No apps selected"
                        1 -> "1 app selected"
                        else -> "${selected.size} apps selected"
                    },
                    u * 12,
                    color = Color(0xFF9C9C9C),
                    fontFamily = PoppinsFamily,
                )
                if (hint.isNotEmpty()) {
                    Label(hint, u * 10, color = Color(0xFF9C9C9C), fontFamily = PoppinsFamily)
                }
            }
            Box(
                Modifier
                    .height(u * 36)
                    .clip(RoundedCornerShape(u * 12))
                    .background(
                        if (picking) Color.White
                        else Color.White.copy(alpha = 0.12f),
                    )
                    .clickable(role = Role.Button) { picking = !picking }
                    .padding(horizontal = u * 14),
                contentAlignment = Alignment.Center,
            ) {
                Label(
                    if (picking) "Done" else "Choose",
                    u * 14,
                    color = if (picking) Color.Black else Color.White,
                    fontFamily = PoppinsFamily,
                )
            }
        }
        if (picking) {
            if (apps.isEmpty()) {
                Label(
                    "Loading apps…",
                    u * 12,
                    modifier = Modifier.padding(top = u * 10, start = u * 50),
                    color = Color(0xFF9C9C9C),
                    fontFamily = PoppinsFamily,
                )
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(top = u * 10),
                    horizontalArrangement = Arrangement.spacedBy(u * 10),
                ) {
                    items(apps, key = { it.first }) { (pkg, name) ->
                        val on = pkg in selected
                        Column(
                            modifier = Modifier.width(u * 58).clickable {
                                val next = ArrayList(selected)
                                if (on) next.remove(pkg) else next.add(pkg)
                                onChange(next)
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                Modifier
                                    .size(u * 48)
                                    .clip(CircleShape)
                                    .background(
                                        if (on) Color.White
                                        else Color.White.copy(alpha = 0.12f),
                                    )
                                    .padding(u * 2),
                                contentAlignment = Alignment.Center,
                            ) {
                                AppIcon(pkg, name, Modifier.fillMaxSize())
                            }
                            Spacer(Modifier.height(u * 4))
                            Label(
                                name,
                                u * 10,
                                color = if (on) Color.White else Color(0xFFB4B2AB),
                                fontFamily = PoppinsFamily,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIcon(pkg: String, label: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val icon by produceState<ImageBitmap?>(initialValue = null, key1 = pkg) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { loadIcon(context.packageManager, pkg) }
        }
    }
    val bitmap = icon
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            modifier = modifier.clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.14f)))
    }
}

/** Primary labels use Cal Sans; secondary copy uses Poppins. */
@Composable
private fun Label(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontFamily: androidx.compose.ui.text.font.FontFamily = CalSansFamily,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    val density = LocalDensity.current
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = fontFamily,
        fontSize = with(density) { size.toSp() },
        lineHeight = with(density) { (size * 1.2f).toSp() },
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
private fun RowIcon(u: Dp, icon: ImageVector) {
    Box(
        Modifier.size(u * 24),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFC7C7C7),
            modifier = Modifier.size(u * 20),
        )
    }
}

/** Row of single-choice chips under a section's primary label. */
@Composable
private fun OptionRow(
    u: Dp,
    icon: ImageVector,
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, icon)
        Spacer(Modifier.width(u * 12))
        Label(title, u * 14, Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(u * 6)) {
            options.forEach { option ->
                val on = option == selected
                Box(
                    Modifier
                        .height(u * 34)
                        .widthIn(min = u * 38)
                        .clip(RoundedCornerShape(u * 14))
                        .background(
                            if (on) Color.White
                            else Color.White.copy(alpha = 0.12f),
                        )
                        .selectable(selected = on, role = Role.RadioButton) { onSelect(option) }
                        .padding(horizontal = u * 8),
                    contentAlignment = Alignment.Center,
                ) {
                    Label(
                        option,
                        u * 12,
                        color = if (on) Color.Black else Color.White,
                        fontFamily = PoppinsFamily,
                    )
                }
            }
        }
    }
}

@Composable
private fun Divider(u: Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = u * 36)
            .height(u)
            .background(Color.White.copy(alpha = 0.10f)),
    )
}

@Composable
private fun ToggleRow(
    u: Dp,
    icon: ImageVector,
    title: String,
    sub: String = "",
    checked: Boolean,
    dividerAbove: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val thumb by animateDpAsState(if (checked) u * 23 else u * 3, label = "thumb")
    if (dividerAbove) Divider(u)
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, icon)
        Spacer(Modifier.width(u * 12))
        Column(Modifier.weight(1f)) {
            Label(title, u * 14)
            if (sub.isNotEmpty()) {
                Label(sub, u * 11, color = Color(0xFF9C9C9C), fontFamily = PoppinsFamily)
            }
        }
        Spacer(Modifier.width(u * 10))
        Box(
            Modifier
                .size(u * 48, u * 28)
                .clip(CircleShape)
                .background(
                    if (checked) Color.White
                    else Color.White.copy(alpha = 0.22f),
                ),
        ) {
            Box(
                Modifier
                    .offset(thumb, u * 3)
                    .size(u * 22)
                    .background(
                        SolidColor(if (checked) Color.Black else Color.White),
                        CircleShape,
                    ),
            )
        }
    }
}
