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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Golden brown palette from the Helvetica colour reference.
private val MindfulGradient = Brush.linearGradient(
    listOf(
        Color(0xFFF3CE7D),
        Color(0xFFD99A28),
        Color(0xFF705018),
        Color(0xFF3A260C),
        Color(0xFF211608),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
)

// Orange tangerine glow palette.
private val SocialGradient = Brush.linearGradient(
    listOf(
        Color(0xFF3D1103),
        Color(0xFFC23A06),
        Color(0xFFFF6A13),
        Color(0xFFFFA53D),
        Color(0xFFFFE6C7),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
)

// Black, crimson red and off-white palette.
private val PornGradient = Brush.linearGradient(
    listOf(
        Color(0xFF0B0B0B),
        Color(0xFF3A060D),
        Color(0xFF6E0B16),
        Color(0xFF8B0D1A),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
)

// Deep blue to icy cyan.
private val NotificationGradient = Brush.linearGradient(
    listOf(
        Color(0xFF071B3A),
        Color(0xFF0E3E8A),
        Color(0xFF1E6FE0),
        Color(0xFF57B8FF),
        Color(0xFFD9F0FF),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
)

// Forest green to mint.
private val GeneralGradient = Brush.linearGradient(
    listOf(
        Color(0xFF04231B),
        Color(0xFF0B5E45),
        Color(0xFF19A974),
        Color(0xFF79E0B0),
        Color(0xFFE4FFF4),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
)

// Violet to pale lilac.
private val CustomGradient = Brush.linearGradient(
    listOf(
        Color(0xFF1B0B2E),
        Color(0xFF4A1D7A),
        Color(0xFF8B3DFF),
        Color(0xFFC58BFF),
        Color(0xFFF3E6FF),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
)

// Rose pink to blush.
private val AlertsGradient = Brush.linearGradient(
    listOf(
        Color(0xFF2B0614),
        Color(0xFF7A1238),
        Color(0xFFD93A6A),
        Color(0xFFFF8FA3),
        Color(0xFFFFE3E8),
    ),
    start = Offset.Zero,
    end = Offset.Infinite,
)

@Composable
fun MindfulLaunchCard(width: Dp, modifier: Modifier = Modifier) {
    BlockerFeatureCard(
        width = width,
        title = "Pause before\nyou open",
        titleSize = 18f,
        logoLeft = true,
        logoShiftX = -7f,
        logoShiftY = 5f,
        gradient = MindfulGradient,
        modifier = modifier,
        logo = { logoModifier, open -> Clock(modifier = logoModifier, open = open) },
        options = { u -> MindfulOptions(u) },
    )
}

@Composable
fun SocialMediaBlockerCard(width: Dp, modifier: Modifier = Modifier) {
    BlockerFeatureCard(
        width = width,
        title = "Social media blocker",
        logoLeft = false,
        gradient = SocialGradient,
        titleOffsetY = 26f,
        actionOffsetY = 56f,
        modifier = modifier,
        logo = { logoModifier, open -> SocialMediaLogo(modifier = logoModifier, open = open) },
        options = { u -> SocialOptions(u) },
    )
}

@Composable
fun PornBlockerCard(width: Dp, modifier: Modifier = Modifier) {
    BlockerFeatureCard(
        width = width,
        title = "Porn blocker",
        logoLeft = true,
        gradient = PornGradient,
        titleOffsetY = 26f,
        actionOffsetY = 56f,
        modifier = modifier,
        logo = { logoModifier, open -> PornBlockerLogo(modifier = logoModifier, open = open) },
        options = { u -> PornOptions(u) },
    )
}

@Composable
fun NotificationBlockerCard(width: Dp, modifier: Modifier = Modifier) {
    BlockerFeatureCard(
        width = width,
        title = "Notification blocker",
        logoLeft = false,
        gradient = NotificationGradient,
        titleOffsetY = 26f,
        actionOffsetY = 56f,
        modifier = modifier,
        logo = { _, _ -> },
        options = { },
    )
}

@Composable
fun GeneralBlockerCard(width: Dp, modifier: Modifier = Modifier) {
    BlockerFeatureCard(
        width = width,
        title = "General blocker",
        logoLeft = false,
        gradient = GeneralGradient,
        titleOffsetY = 26f,
        actionOffsetY = 56f,
        modifier = modifier,
        logo = { _, _ -> },
        options = { },
    )
}

@Composable
fun CustomBlockingCard(width: Dp, modifier: Modifier = Modifier) {
    BlockerFeatureCard(
        width = width,
        title = "Custom blocking",
        logoLeft = false,
        gradient = CustomGradient,
        titleOffsetY = 26f,
        actionOffsetY = 56f,
        modifier = modifier,
        logo = { _, _ -> },
        options = { },
    )
}

@Composable
fun AlertsReminderCard(width: Dp, modifier: Modifier = Modifier) {
    BlockerFeatureCard(
        width = width,
        title = "Alerts & Reminder",
        logoLeft = false,
        gradient = AlertsGradient,
        titleOffsetY = 26f,
        actionOffsetY = 56f,
        modifier = modifier,
        logo = { _, _ -> },
        options = { },
    )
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

private val SocialBlockOptions = listOf(
    "Block Whatsapp Channels",
    "Block Telegram Search",
    "Block Facebook Search",
    "Block Instagram Search",
    "Block Instagram Reels",
    "Block X (Twitter) Search",
    "Block Snapchat Search",
    "Block Snapchat Stories",
    "Block Youtube Search",
    "Block Youtube Shorts",
    "Block Youtube Incognito",
)

/** Row list inside the Social media blocker card; bitmask keeps all toggles saveable. */
@Composable
private fun SocialOptions(u: Dp) {
    var mask by rememberSaveable { mutableStateOf(0) }
    Divider(u)
    SocialBlockOptions.forEachIndexed { i, title ->
        val bit = 1 shl i
        ToggleRow(u, title, "", mask and bit != 0) { mask = mask xor bit }
    }
}

private val PornBlockOptions = listOf(
    "Block adult websites",
    "Block adult apps",
    "Block adult search results",
    "Block explicit images",
    "Block private browsing",
    "Block Reddit",
    "Block Reddit NSFW",
    "Block TikTok",
    "Block TikTok Live",
    "Block TikTok Shop",
    "Block TikTok Search",
)

@Composable
private fun PornOptions(u: Dp) {
    var mask by rememberSaveable { mutableStateOf(0) }
    Divider(u)
    PornBlockOptions.forEachIndexed { i, title ->
        val bit = 1 shl i
        ToggleRow(u, title, "", mask and bit != 0) { mask = mask xor bit }
    }
}

/**
 * Shared expandable feature card. [logoLeft] flips the header so feature cards
 * alternate logo / text sides; [logo] gets the icon box and expanded state.
 */
@Composable
private fun BlockerFeatureCard(
    width: Dp,
    title: String,
    logoLeft: Boolean,
    gradient: Brush,
    titleSize: Float = 21f,
    titleOffsetY: Float = 10f,
    actionOffsetY: Float = 63f,
    logoShiftX: Float = 0f,
    logoShiftY: Float = 0f,
    modifier: Modifier = Modifier,
    logo: @Composable (Modifier, Boolean) -> Unit,
    options: @Composable ColumnScope.(Dp) -> Unit,
) {
    val u = width / 390f // one design unit
    var open by rememberSaveable { mutableStateOf(false) }

    val cornerPx = with(LocalDensity.current) { (u * 34).toPx() }
    val p by animateFloatAsState(
        if (open) 1f else 0f,
        tween(450, easing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)),
        label = "expand",
    )
    val logoAlign = if (logoLeft) Alignment.TopStart else Alignment.TopEnd
    val logoX = (if (logoLeft) u * 8 else -(u * 8)) + u * logoShiftX
    val textX = if (logoLeft) u * 142 else u * 24

    Column(
        modifier
            // Same side margin as the headings: width * 0.065 each side.
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .width(u * 390f * 0.87f)
            // Fixed corner so the card keeps its shape while it stretches open.
            .clip(detoxCardShape(cornerPx))
            .background(gradient),
    ) {
        // Header: tap to open / close
        Box(
            Modifier
                .fillMaxWidth()
                .height(u * (100f + 12f * p))
                .clip(RoundedCornerShape(0.dp))
                .clickable(role = Role.Button) { open = !open },
        ) {
            logo(
                Modifier
                    .align(logoAlign)
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .offset(x = logoX, y = u * (1f + logoShiftY))
                    .requiredSize(u * 104),
                open,
            )
            // Same scale as the section headings, so card titles don't pop.
            Label(title, u * titleSize, Modifier.offset(textX, u * titleOffsetY))
            Row(
                Modifier.offset(textX, u * actionOffsetY),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(u * 30)) {
                    drawCircle(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFC4EE), Color(0xFFC7C9FF), Color(0xFFA9ECFF)),
                        ),
                    )
                    rotate(90f * p) {
                        scale(size.width / 30f, pivot = Offset.Zero) {
                            val arrow = PathParser()
                                .parsePathString("M13 21L21 13M15 13h6v6").toPath()
                            drawPath(arrow, Color(0xFF111111), style = Stroke(1.8f))
                        }
                    }
                }
                Spacer(Modifier.width(u * 10))
                Label(if (open) "Close" else "Set it up", u * 14, color = Color(0xFFCFCCC4))
            }
        }

        // Expanded options
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(450)) + fadeIn(tween(350)),
            exit = shrinkVertically(tween(450)) + fadeOut(tween(250)),
        ) {
            Column(Modifier.padding(start = u * 24, end = u * 24, bottom = u * 20)) {
                options(u)
            }
        }
    }
}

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
                Label("Apps", u * 16)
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
                        if (picking) {
                            Brush.linearGradient(listOf(Color(0xFFFFC4EE), Color(0xFFA9ECFF)))
                        } else {
                            SolidColor(Color(0xFF26262B))
                        },
                    )
                    .clickable(role = Role.Button) { picking = !picking }
                    .padding(horizontal = u * 14),
                contentAlignment = Alignment.Center,
            ) {
                Label(
                    if (picking) "Done" else "Choose",
                    u * 14,
                    color = if (picking) Color(0xFF111111) else KomaColors.Cream,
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
                                        if (on) {
                                            Brush.linearGradient(
                                                listOf(Color(0xFFFFC4EE), Color(0xFFA9ECFF)),
                                            )
                                        } else {
                                            SolidColor(Color.White.copy(alpha = 0.10f))
                                        },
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
                                color = if (on) KomaColors.Cream else Color(0xFFB4B2AB),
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
        Box(modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.15f)))
    }
}

/** Primary labels use Cal Sans; secondary copy uses Poppins. */
@Composable
private fun Label(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = KomaColors.Cream,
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
        Label(title, u * 16, Modifier.weight(1f))
        options.forEach { option ->
            val on = option == selected
            Box(
                Modifier
                    .height(u * 44)
                    .widthIn(min = u * 44)
                    .clip(RoundedCornerShape(u * 14))
                    .background(
                        if (on) Brush.linearGradient(listOf(Color(0xFFFFC4EE), Color(0xFFA9ECFF)))
                        else SolidColor(Color(0xFF26262B)),
                    )
                    .selectable(selected = on, role = Role.RadioButton) { onSelect(option) }
                    .padding(horizontal = u * 8),
                contentAlignment = Alignment.Center,
            ) {
                Label(
                    option,
                    u * 14,
                    color = if (on) Color(0xFF111111) else KomaColors.Cream,
                    fontFamily = PoppinsFamily,
                )
            }
        }
    }
}

@Composable
private fun Divider(u: Dp) {
    Box(Modifier.fillMaxWidth().height(u).background(Color.White.copy(alpha = 0.16f)))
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
            Label(title, u * 16)
            if (sub.isNotEmpty()) {
                Label(sub, u * 12, color = Color(0xFFB4B2AB), fontFamily = PoppinsFamily)
            }
        }
        Spacer(Modifier.width(u * 12))
        Box(
            Modifier
                .size(u * 48, u * 28)
                .clip(CircleShape)
                .background(
                    if (checked) Brush.horizontalGradient(listOf(Color(0xFFB58CFF), Color(0xFF6FD6F5)))
                    else SolidColor(Color(0xFF2A2A2F)),
                ),
        ) {
            Box(
                Modifier
                    .offset(thumb, u * 3)
                    .size(u * 22)
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFC9C9D2))), CircleShape),
            )
        }
    }
}

private fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()

private fun diagonal(c: Offset, r: Float, vararg stops: Pair<Float, Color>) =
    Brush.linearGradient(*stops, start = c - Offset(r, r), end = c + Offset(r, r))

/** Soft ring: stacked faint strokes, so no blur API is needed. */
private fun DrawScope.softRing(c: Offset, r: Float, color: Color, width: Float, alpha: Float) {
    for (k in 1..4) {
        drawCircle(color.copy(alpha = alpha / 3f), r, c, style = Stroke(width * k / 2.5f))
    }
}

/** 3D clock, drawn on a 216 x 216 grid. Only ticks while expanded. */
@Composable
private fun Clock(modifier: Modifier, open: Boolean) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(open) {
        if (open) {
            while (true) {
                val remaining = ((360f - sweep.value) / 360f * 60_000f).toInt().coerceAtLeast(16)
                sweep.animateTo(360f, tween(remaining, easing = LinearEasing))
                sweep.snapTo(0f)
            }
        }
    }
    val minute = remember { svgPath("M97.5 99L131 44.5Q136 42 136.5 47.5L104.5 103Z") }
    val hour = remember { svgPath("M97 103L104 99L120 138Q119 145 113 142Z") }
    val glass = remember {
        svgPath("M26 88C32 48 66 22 108 22C142 23 166 40 176 63C145 48 118 46 90 55C62 64 42 76 26 88Z")
    }
    val glint = remember { svgPath("M14 82A89 89 0 0 1 82 14") }
    val dial = remember { Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(101f, 101f), 80f)) } }

    Canvas(modifier) {
        val canvasW = size.width
        val canvasH = size.height
        // Mirror horizontally: 3D side wall on the left, cast shadow on the right.
        scale(scaleX = -1f, scaleY = 1f, pivot = Offset(canvasW / 2f, canvasH / 2f)) {
        scale(canvasW / 216f, pivot = Offset.Zero) {
            val c = Offset(101f, 101f)

            // cast shadow
            val shadowAt = Offset(91f, 115f)
            drawCircle(
                Brush.radialGradient(
                    0.72f to Color.Black.copy(alpha = 0.65f),
                    1f to Color.Transparent,
                    center = shadowAt,
                    radius = 122f,
                ),
                122f,
                shadowAt,
            )

            // metal side wall
            for (at in listOf(Offset(112f, 107f), Offset(106f, 104f))) {
                drawCircle(
                    diagonal(
                        at, 99f,
                        0f to Color(0xFF8B8D96), 0.3f to Color(0xFF24252A),
                        0.75f to Color(0xFF0B0B0D), 1f to Color(0xFF4A4B52),
                    ),
                    99f, at,
                )
            }

            // rim
            val rim = diagonal(
                c, 99f,
                0f to Color(0xFFD5D7DF), 0.18f to Color(0xFF64666F), 0.5f to Color(0xFF1D1E23),
                0.82f to Color(0xFF34353C), 1f to Color(0xFF9A9CA6),
            )
            drawCircle(rim, 99f, c)
            drawCircle(Color.White.copy(alpha = 0.35f), 98.3f, c, style = Stroke(0.8f))
            drawCircle(Color(0xFF101014), 91f, c)

            // pastel light ring
            drawCircle(
                Brush.linearGradient(
                    0f to Color(0xFFFFE9A8), 0.16f to Color(0xFFFF9ED8), 0.34f to Color(0xFF9EEAFF),
                    0.52f to Color(0xFFC5B5FF), 0.75f to Color(0xFFF6F3FF), 1f to Color(0xFFC9C5DA),
                    start = Offset(12f, 48f),
                    end = Offset(190f, 154f),
                ),
                89f, c,
            )

            // dial
            drawCircle(
                Brush.radialGradient(
                    0f to Color.White, 0.5f to Color(0xFFF4F1FC),
                    0.85f to Color(0xFFE7E2F4), 1f to Color(0xFFC8C2DC),
                    center = Offset(95f, 92f),
                    radius = 93f,
                ),
                80f, Offset(102f, 102f),
            )
            clipPath(dial) {
                softRing(Offset(100f, 99f), 80f, Color(0xFF453A70), 7f, 0.38f)
                softRing(Offset(102f, 103f), 56f, Color(0xFFB5A9D8), 7f, 0.32f)
                softRing(Offset(99f, 99f), 56f, Color.White, 5f, 0.9f)
                softRing(Offset(102f, 103f), 32f, Color(0xFFB5A9D8), 6f, 0.32f)
                softRing(Offset(99f, 99f), 32f, Color.White, 4f, 0.9f)
            }

            // ticks
            val tick = Brush.verticalGradient(
                listOf(Color(0xFF8A8DA3), Color(0xFF34364A)),
                startY = 30f, endY = 43f,
            )
            for (i in 0 until 12) {
                rotate(i * 30f, c) {
                    drawRoundRect(
                        Color(0xFF6D628F).copy(alpha = 0.3f),
                        Offset(99.6f, 33f), Size(5f, 13f), CornerRadius(2.5f),
                    )
                    drawRoundRect(tick, Offset(98.5f, 30f), Size(5f, 13f), CornerRadius(2.5f))
                }
            }

            // hand shadows
            val shade = Color(0xFF3A2F66).copy(alpha = 0.22f)
            drawLine(shade, Offset(107f, 108f), Offset(139f, 54f), 8f, StrokeCap.Round)
            drawLine(shade, Offset(107f, 108f), Offset(123f, 144f), 10f, StrokeCap.Round)

            // hour and minute hands
            val hand = diagonal(
                c, 45f,
                0f to Color(0xFF8E91A8), 0.5f to Color(0xFF4A4C62), 1f to Color(0xFF25263A),
            )
            drawPath(minute, hand)
            drawPath(hour, hand)

            // double second hand
            rotate(-sweep.value, c) {
                val red = Color(0xFFEA3B46)
                drawLine(red, Offset(108f, 115f), Offset(64f, 49f), 1.8f, StrokeCap.Round)
                drawLine(red, Offset(112f, 112f), Offset(68f, 46f), 1.8f, StrokeCap.Round)
            }

            // hub
            drawCircle(Color(0xFF2A2450).copy(alpha = 0.3f), 11f, Offset(102f, 103f))
            drawCircle(rim, 9f, c)
            drawCircle(Color(0xFFF6F5FC), 5.5f, c)
            drawCircle(Color(0xFFEA3B46), 2f, c)

            // glass
            drawPath(glass, Color.White.copy(alpha = 0.28f))
            drawPath(glint, Color.White.copy(alpha = 0.85f), style = Stroke(2.5f, cap = StrokeCap.Round))
        }
        }
    }
}
