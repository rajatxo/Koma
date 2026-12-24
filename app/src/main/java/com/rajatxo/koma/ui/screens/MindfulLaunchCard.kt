package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val GlassCardGradient = Brush.verticalGradient(
    0f to Color(0xFF2E2E30),
    0.5f to Color(0xFF1B1B1D),
    1f to Color(0xFF101011),
)

/** Monochrome glass cards, one per blocker section, with every option visible. */
@Composable
fun BlockerCard(
    width: Dp,
    modifier: Modifier = Modifier,
) {
    val u = width / 390f // one design unit
    val cardWidth = u * 390f * 0.90f
    Column(
        modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .width(cardWidth),
        verticalArrangement = Arrangement.spacedBy(u * 14),
    ) {
        BlockerSectionCard(u, 0, "Mindful Launch") { MindfulOptions(u) }
        BlockerSectionCard(u, 1, "Porn Blocker") { ToggleListOptions(u, PornBlockOptions) }
        BlockerSectionCard(u, 2, "Social media blocker") { ToggleListOptions(u, SocialBlockOptions) }
        BlockerSectionCard(u, 3, "Notification blocker") { ToggleListOptions(u, NotificationBlockOptions) }
        BlockerSectionCard(u, 4, "General blocker") { ToggleListOptions(u, GeneralBlockOptions) }
        BlockerSectionCard(u, 5, "Custom blocking") { ToggleListOptions(u, CustomBlockOptions) }
        BlockerSectionCard(u, 6, "Alerts & Reminder") { ToggleListOptions(u, AlertsReminderOptions) }
    }
}

@Composable
private fun BlockerSectionCard(
    u: Dp,
    index: Int,
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(u * 30)
    Column(
        Modifier
            .fillMaxWidth()
            .background(GlassCardGradient, shape)
            .glossyRim(shape)
            .padding(horizontal = u * 14, vertical = u * 12),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = u * 4, end = u * 4, bottom = u * 4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BlockerSectionIcon(index, Modifier.size(u * 22), color = Color.White)
            Spacer(Modifier.width(u * 10))
            Label(title, u * 19)
        }
        content()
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
    Divider(u)
    AppPickerRow(u, Icons.Outlined.List, selectedApps) { selectedApps = it }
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

@Composable
private fun ToggleListOptions(u: Dp, options: List<ToggleSpec>) {
    var mask by rememberSaveable { mutableStateOf(0) }
    options.forEachIndexed { i, spec ->
        val bit = 1 shl i
        ToggleRow(u, spec.icon, spec.title, spec.sub, mask and bit != 0) {
            mask = mask xor bit
        }
    }
}

private val SocialBlockOptions = listOf(
    ToggleSpec("Block Whatsapp Channels", icon = Icons.Filled.Call),
    ToggleSpec("Block Telegram Search", icon = Icons.Filled.Send),
    ToggleSpec("Block Facebook Search", icon = Icons.Filled.Person),
    ToggleSpec("Block Instagram Search", icon = Icons.Filled.AccountCircle),
    ToggleSpec("Block Instagram Reels", icon = Icons.Filled.PlayArrow),
    ToggleSpec("Block X (Twitter) Search", icon = Icons.Filled.Close),
    ToggleSpec("Block Snapchat Search", icon = Icons.Filled.AccountBox),
    ToggleSpec("Block Snapchat Stories", icon = Icons.Filled.Share),
    ToggleSpec("Block Youtube Search", icon = Icons.Filled.Search),
    ToggleSpec("Block Youtube Shorts", icon = Icons.Filled.KeyboardArrowUp),
    ToggleSpec("Block Youtube Incognito", icon = Icons.Filled.Menu),
)

private val PornBlockOptions = listOf(
    ToggleSpec("Standard Porn Blocker", "Blocks adult content using a system service", Icons.Filled.Warning),
    ToggleSpec("AI Powered Blocking", "Blocks all adult content on your phone", Icons.Filled.Star),
    ToggleSpec("Block Semi-Nude Content", "AI blocking for semi-nude content", Icons.Filled.Favorite),
    ToggleSpec("Block VPN", "Blocks adult content across the internet", Icons.Filled.LocationOn),
    ToggleSpec("Block adult websites", icon = Icons.Filled.Home),
    ToggleSpec("Block adult apps", icon = Icons.Filled.List),
    ToggleSpec("Block adult search results", icon = Icons.Filled.Clear),
    ToggleSpec("Block explicit images", icon = Icons.Filled.Face),
    ToggleSpec("Block private browsing", icon = Icons.Filled.ExitToApp),
    ToggleSpec("Block Reddit", icon = Icons.Filled.Email),
    ToggleSpec("Block Reddit NSFW", icon = Icons.Filled.MoreVert),
)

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
                Label("Apps", u * 14)
                Label(
                    when (selected.size) {
                        0 -> "No apps selected"
                        1 -> "1 app selected"
                        else -> "${selected.size} apps selected"
                    },
                    u * 12,
                    color = Color(0xFFB4B2AB),
                    fontFamily = PoppinsFamily,
                )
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
                    color = Color(0xFFB4B2AB),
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
        Modifier
            .size(u * 38)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.92f),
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
        horizontalArrangement = Arrangement.spacedBy(u * 6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, icon)
        Spacer(Modifier.width(u * 6))
        Label(title, u * 14, Modifier.weight(1f))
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

@Composable
private fun Divider(u: Dp) {
    Box(Modifier.fillMaxWidth().height(u).background(Color.White.copy(alpha = 0.14f)))
}

@Composable
private fun ToggleRow(
    u: Dp,
    icon: ImageVector,
    title: String,
    sub: String = "",
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val thumb by animateDpAsState(if (checked) u * 23 else u * 3, label = "thumb")
    Divider(u)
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
                Label(sub, u * 11, color = Color(0xFFB4B2AB), fontFamily = PoppinsFamily)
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
