package com.rajatxo.koma.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private val BlockerSections = listOf(
    "Mindful Launch",
    "Porn Blocker",
    "Social media blocker",
    "Notification blocker",
    "General blocker",
    "Custom blocking",
    "Alerts & Reminder",
)

private val GlassCardGradient = Brush.verticalGradient(
    0f to Color(0xFF2E2E30),
    0.5f to Color(0xFF1B1B1D),
    1f to Color(0xFF101011),
)

private val PillDarkGradient = Brush.verticalGradient(
    0f to Color(0xFF3A3A3C),
    1f to Color(0xFF252527),
)

private val PillLightGradient = Brush.verticalGradient(
    0f to Color(0xFFFFFFFF),
    1f to Color(0xFFE2E2E2),
)

/** Monochrome glass card with capsule section rows; tapping a capsule expands its options. */
@Composable
fun BlockerCard(
    width: Dp,
    modifier: Modifier = Modifier,
    onCenter: (top: Float, height: Float) -> Unit = { _, _ -> },
) {
    val u = width / 390f // one design unit
    var open by rememberSaveable { mutableStateOf(-1) }
    var panelTop by remember { mutableStateOf(0f) }
    var panelHeight by remember { mutableStateOf(0f) }
    // Keeps toggle states alive while a capsule is collapsed.
    val stateHolder = rememberSaveableStateHolder()
    LaunchedEffect(open) {
        if (open >= 0) {
            delay(380)
            onCenter(panelTop, panelHeight)
        }
    }

    val cardWidth = u * 390f * 0.90f
    val shape = RoundedCornerShape(u * 30)
    Column(
        modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .width(cardWidth)
            .background(GlassCardGradient, shape)
            .glossyRim(shape)
            .padding(u * 11),
        verticalArrangement = Arrangement.spacedBy(u * 8),
    ) {
        BlockerSections.forEachIndexed { i, title ->
            val expanded = open == i
            Column(Modifier.fillMaxWidth()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(u * 50)
                        .clip(CircleShape)
                        .background(if (expanded) PillLightGradient else PillDarkGradient)
                        .border(
                            width = 0.85.dp,
                            brush = if (expanded) {
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White,
                                        Color.White.copy(alpha = 0.55f),
                                    ),
                                )
                            } else {
                                Brush.verticalGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.18f),
                                        Color.White.copy(alpha = 0.04f),
                                    ),
                                )
                            },
                            shape = CircleShape,
                        )
                        .clickable(role = Role.Button) {
                            open = if (expanded) -1 else i
                        }
                        .padding(horizontal = u * 8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(u * 34)
                            .clip(CircleShape)
                            .background(
                                if (expanded) Color.Black
                                else Color.White.copy(alpha = 0.14f),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        BlockerSectionIcon(
                            i,
                            Modifier.size(u * 17),
                            color = Color.White,
                        )
                    }
                    Label(
                        title,
                        u * 15,
                        Modifier
                            .weight(1f)
                            .padding(start = u * 11, end = u * 8),
                        color = if (expanded) Color.Black else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Box(
                        Modifier
                            .size(u * 22)
                            .clip(CircleShape)
                            .border(
                                width = 1.4.dp,
                                color = if (expanded) Color.Black
                                else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (expanded) {
                            Canvas(Modifier.size(u * 11)) {
                                val w = size.width
                                val h = size.height
                                val stroke = w * 0.17f
                                drawLine(
                                    Color.Black,
                                    Offset(w * 0.16f, h * 0.52f),
                                    Offset(w * 0.42f, h * 0.78f),
                                    stroke,
                                    StrokeCap.Round,
                                )
                                drawLine(
                                    Color.Black,
                                    Offset(w * 0.42f, h * 0.78f),
                                    Offset(w * 0.86f, h * 0.24f),
                                    stroke,
                                    StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(tween(320)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(320)) + fadeOut(tween(180)),
                ) {
                    stateHolder.SaveableStateProvider(i) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = u * 6, start = u * 2, end = u * 2)
                                .clip(RoundedCornerShape(u * 22))
                                .background(Color.Black)
                                .border(
                                    width = 0.85.dp,
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(u * 22),
                                )
                                .onGloballyPositioned {
                                    panelTop = it.positionInRoot().y
                                    panelHeight = it.size.height.toFloat()
                                }
                                .padding(start = u * 14, end = u * 14, bottom = u * 6),
                        ) {
                            when (i) {
                                0 -> MindfulOptions(u)
                                1 -> ToggleListOptions(u, PornBlockOptions)
                                2 -> ToggleListOptions(u, SocialBlockOptions)
                                3 -> ToggleListOptions(u, NotificationBlockOptions)
                                4 -> ToggleListOptions(u, GeneralBlockOptions)
                                5 -> ToggleListOptions(u, CustomBlockOptions)
                                else -> ToggleListOptions(u, AlertsReminderOptions)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Row list inside the Mindful Launch card. */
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
    AppPickerRow(u, selectedApps) { selectedApps = it }
    ToggleRow(u, "Breathing pause", "A short breath before the app opens", breathe) { breathe = it }
    ToggleRow(u, "Ask why", "Pick a reason before continuing", askWhy) { askWhy = it }
    ToggleRow(u, "Hold to open", "Press and hold instead of a tap", holdToOpen) { holdToOpen = it }
    ToggleRow(u, "Time spent today", "Show it on the pause screen", showTime) { showTime = it }
    Divider(u)
    OptionRow(u, "Wait time", listOf("5s", "10s", "20s"), wait) { wait = it }
    OptionRow(u, "Daily allowance", listOf("3", "5", "Unlimited"), allowance) { allowance = it }
}

private data class ToggleSpec(val title: String, val sub: String = "")

@Composable
private fun ToggleListOptions(u: Dp, options: List<ToggleSpec>) {
    var mask by rememberSaveable { mutableStateOf(0) }
    Divider(u)
    options.forEachIndexed { i, spec ->
        val bit = 1 shl i
        ToggleRow(u, spec.title, spec.sub, mask and bit != 0) { mask = mask xor bit }
    }
}

private val SocialBlockOptions = listOf(
    ToggleSpec("Block Whatsapp Channels"),
    ToggleSpec("Block Telegram Search"),
    ToggleSpec("Block Facebook Search"),
    ToggleSpec("Block Instagram Search"),
    ToggleSpec("Block Instagram Reels"),
    ToggleSpec("Block X (Twitter) Search"),
    ToggleSpec("Block Snapchat Search"),
    ToggleSpec("Block Snapchat Stories"),
    ToggleSpec("Block Youtube Search"),
    ToggleSpec("Block Youtube Shorts"),
    ToggleSpec("Block Youtube Incognito"),
)

private val PornBlockOptions = listOf(
    ToggleSpec("Standard Porn Blocker", "Blocks adult content using a system service"),
    ToggleSpec("AI Powered Blocking", "Blocks all adult content on your phone"),
    ToggleSpec("Block Semi-Nude Content", "AI blocking for semi-nude content"),
    ToggleSpec("Block VPN", "Blocks adult content across the internet"),
    ToggleSpec("Block adult websites"),
    ToggleSpec("Block adult apps"),
    ToggleSpec("Block adult search results"),
    ToggleSpec("Block explicit images"),
    ToggleSpec("Block private browsing"),
    ToggleSpec("Block Reddit"),
    ToggleSpec("Block Reddit NSFW"),
)

private val NotificationBlockOptions = listOf(
    ToggleSpec("Block all notifications", "Silence every app alert while focusing"),
    ToggleSpec("Block push notifications", "Stop banner and sound alerts"),
    ToggleSpec("Block lock screen notifications", "Hide notification content when locked"),
    ToggleSpec("Block notification badges", "Remove unread count dots"),
    ToggleSpec("Block heads-up alerts", "Stop alerts popping over apps"),
)

private val GeneralBlockOptions = listOf(
    ToggleSpec("Block Setting Section", "Blocks keywords in phone settings"),
    ToggleSpec("Block Phone Reboot", "Stops restarting your phone"),
    ToggleSpec("Block In-App Browsing", "Blocks browsers inside all apps"),
    ToggleSpec("Block Split Screen", "Stops split-screen multitasking"),
    ToggleSpec("Prevent Uninstall", "Stops removing the app"),
    ToggleSpec("Block Newly Installed Apps", "Blocks apps installed after setup"),
    ToggleSpec("Block Newly Installed Browsers", "Blocks new browser installs"),
    ToggleSpec("Block Unsupported Browsers", "Only allows Chrome, Edge, Brave, Opera and Firefox"),
)

private val CustomBlockOptions = listOf(
    ToggleSpec("Lock Koma", "Password locks the Koma app"),
    ToggleSpec("Custom block screen text", "Message shown when a site is blocked"),
    ToggleSpec("Custom redirect", "Redirect blocked sites to a URL"),
)

private val AlertsReminderOptions = listOf(
    ToggleSpec("Accountability partner", "A partner approves changes to blocking settings"),
    ToggleSpec("Daily Affirmations", "Phone locks each morning until affirmations are spoken"),
    ToggleSpec("Streak reminders", "Alerts to keep your detox streak going"),
    ToggleSpec("Daily usage report", "Summary of focused and blocked time"),
)

/** First row of an expanded card: pick which apps the feature applies to. */
@Composable
private fun AppPickerRow(
    u: Dp,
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
                    modifier = Modifier.padding(top = u * 10),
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

/** Row of single-choice chips under a section's primary label. */
@Composable
private fun OptionRow(
    u: Dp,
    title: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = u * 12),
        horizontalArrangement = Arrangement.spacedBy(u * 6),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
private fun ToggleRow(u: Dp, title: String, sub: String = "", checked: Boolean, onChange: (Boolean) -> Unit) {
    val thumb by animateDpAsState(if (checked) u * 23 else u * 3, label = "thumb")
    Divider(u)
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(title, u * 14)
            if (sub.isNotEmpty()) {
                Label(sub, u * 11, color = Color(0xFFB4B2AB), fontFamily = PoppinsFamily)
            }
        }
        Spacer(Modifier.width(u * 12))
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
