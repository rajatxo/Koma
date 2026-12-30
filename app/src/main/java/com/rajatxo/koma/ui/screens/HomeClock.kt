package com.rajatxo.koma.ui.screens

import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.components.ArmillaryHourglass
import com.rajatxo.koma.ui.components.DragonflyPocketWatch
import com.rajatxo.koma.ui.components.MetallicPocketWatch
import com.rajatxo.koma.ui.components.rememberCurrentHandAngles
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.komaIsLandscape
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

// ---------- the clock styles ----------

/**
 * One clock the user can earn and set as the theme.
 *
 * @param centerY middle of the clock's round body, as a fraction of its width, from the top
 * @param bodyRadius radius of the body, as a fraction of the width
 * @param ring where the chain is linked, in body radii; null = no chain on this one
 * @param minutesNeeded total focus time that unlocks it
 */
class ClockStyle(
    val id: String,
    val name: String,
    val minutesNeeded: Int,
    val centerY: Float,
    val bodyRadius: Float,
    val ring: ClockRing?,
    val content: @Composable (width: Dp) -> Unit,
)

/** To add a clock, add it here. The order is the swipe order. */
val clockStyles: List<ClockStyle> = listOf(
    ClockStyle(
        id = "silver", name = "Liquid Silver", minutesNeeded = 0, centerY = 0.895f, bodyRadius = 1f / 2.1f,
        ring = ClockRing(centerY = -1.426f, rx = 0.262f, ry = 0.262f, tube = 0.035f),
    ) { width ->
        val time by rememberCurrentHandAngles()
        MetallicPocketWatch(handAngles = { time }, watchWidth = width)
    },
    ClockStyle(
        id = "dragonfly", name = "Dragonfly", minutesNeeded = 10 * 60, centerY = 0.853f, bodyRadius = 0.48f,
        ring = ClockRing(centerY = -1.434f, rx = 0.372f, ry = 0.249f, tube = 0.060f),
    ) { width -> DragonflyPocketWatch(watchWidth = width) },
    ClockStyle(
        id = "armillary", name = "Armillary", minutesNeeded = 25 * 60, centerY = 0.5f, bodyRadius = 0.43f, ring = null,
    ) { width -> ArmillaryHourglass(globeSize = width) },
)

/** Remembers which clock is set as the theme. */
object ClockTheme {
    private const val Prefs = "koma_clock_theme"
    private const val Selected = "selected"

    fun selected(context: Context): String =
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).getString(Selected, null) ?: clockStyles[0].id

    fun select(context: Context, id: String) {
        context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit().putString(Selected, id).apply()
    }
}

// ---------- state shared with HomeScreen ----------

@Stable
class HomeStage(val scroll: ScrollState, full: State<Boolean>, private val setFull: (Boolean) -> Unit) {
    /** True while the clock is in full screen; hide the header and the tab capsule then. */
    val isFull by full
    fun open() = setFull(true)
    fun close() = setFull(false)
}

@Composable
fun rememberHomeStage(): HomeStage {
    val scroll = rememberScrollState()
    val full = rememberSaveable { mutableStateOf(false) }
    return remember(scroll, full) { HomeStage(scroll, full) { full.value = it } }
}

private const val ClockDrift = 0.24f        // how much of the scroll the clock follows
private const val FullScale = 1.10f         // clock size in full screen
private const val FullClockY = 0.475f       // clock centre in full screen, from the top
private const val OpenMillis = 640
private val Silver = Color(0xFFC9CED6)
private val Gold = Color(0xFFE2B04A)

// ---------- the page ----------

/**
 * Home: the clock on its chain, a black floor that rises over it when the page is scrolled, and a
 * tap on the clock opens the full screen style picker.
 *
 * @param focusedMinutes total focus time so far; decides which styles are unlocked
 * @param motion false = no idle movement
 * @param sections what sits on the black floor below the clock (todo list and so on)
 */
@Composable
fun HomeClockPage(
    stage: HomeStage,
    focusedMinutes: Int,
    motion: Boolean,
    sections: @Composable ColumnScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(ClockTheme.selected(context)) }
    val themePage = clockStyles.indexOfFirst { it.id == selected }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = themePage) { clockStyles.size }
    val open = animateFloatAsState(
        targetValue = if (stage.isFull) 1f else 0f,
        animationSpec = tween(OpenMillis, easing = FastOutSlowInEasing),
        label = "clockFull",
    )
    val closed by remember { derivedStateOf { open.value < 0.001f } }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenW = maxWidth
        val screenH = maxHeight
        val landscape = komaIsLandscape(screenW, screenH)
        val designW = komaDesignWidth(screenW, screenH)
        val r = with(density) { watchRadius(designW.toPx().roundToInt().toFloat()) }
        val rDp = with(density) { r.toDp() }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        // The tallest clock (its ring) has to clear the Koma wordmark.
        val headerBottom = statusTop + screenH * 0.012f + designW * 0.105f + screenH * 0.012f
        val centerX = screenW * (if (landscape) 0.26f else 0.5f)
        val centerY = maxOf(screenH * (if (landscape) 0.50f else 0.32f), headerBottom + rDp * 1.76f)
        val c = with(density) { Offset(centerX.toPx(), centerY.toPx()) }
        val wide = with(density) { Offset(screenW.toPx(), screenH.toPx()) }
        val half = max(c.x, wide.x - c.x) / r + 0.75f
        val full = Offset(wide.x / 2f, wide.y * FullClockY)

        val back by produceState<BackChains?>(null, r, half) {
            value = HomeChains.back(context.cacheDir, r, half.coerceAtMost(2.4f))
        }
        val time = rememberChainTime(back != null, startAt = 3f, motion = motion)

        TimerBackground(animated = motion)

        // chains behind the clock
        val backAlpha by animateFloatAsState(if (back != null) 1f else 0f, tween(500), label = "chainsIn")
        Canvas(Modifier.fillMaxSize()) {
            val b = back ?: return@Canvas
            val t = time.floatValue
            val m = open.value
            val swipe = (pager.currentPage + pager.currentPageOffsetFraction - themePage) * m
            val up = -stage.scroll.value.toFloat()
            fun put(s: ChainSprite, drift: Float, side: Float, sway: Float, phase: Float, grow: Float) {
                withTransform({
                    translate(
                        (full.x - c.x) * m - swipe * side * r + 0.018f * r * sin(t * 0.42f + phase) * sway,
                        (full.y - c.y) * m + up * drift + 0.010f * r * sin(t * 0.36f + phase + 1f) * sway,
                    )
                    scale(1f + grow * m, 1f + grow * m, c)
                    rotate(0.5f * sin(t * 0.5f + phase) * sway, c)
                }) { chain(s, c, r, backAlpha) }
            }
            put(b.far, 0.12f, 0.10f, 1f, 0f, 0.05f)
            put(b.middle, 0.18f, 0.18f, 0.7f, 1.7f, 0.10f)
            put(b.low, 0.34f, 0.34f, 0.9f, 3.1f, 0.22f)
        }

        // the clock itself; every style is a page, but only full screen can be swiped
        HorizontalPager(
            state = pager,
            userScrollEnabled = stage.isFull,
            beyondViewportPageCount = if (closed) 0 else 1,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val m = open.value
                    val s = 1f + (FullScale - 1f) * m
                    transformOrigin = TransformOrigin(c.x / size.width, c.y / size.height)
                    scaleX = s
                    scaleY = s
                    translationX = (full.x - c.x) * m
                    translationY = (full.y - c.y) * m - stage.scroll.value * ClockDrift
                },
        ) { page ->
            val style = clockStyles[page]
            ClockOnChain(
                style = style,
                locked = focusedMinutes < style.minutesNeeded,
                c = c, r = r, half = half,
                time = { time.floatValue },
                away = { page - pager.currentPage - pager.currentPageOffsetFraction },
            )
        }

        // the black floor; gone from the tree in full screen so the pager gets the touches
        if (!stage.isFull || !remember { derivedStateOf { open.value > 0.98f } }.value) {
            val clockBottom = centerY + rDp
            val fade = rDp * 0.98f
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val m = open.value
                        alpha = 1f - m
                        translationY = size.height * 0.25f * m
                    }
                    .verticalScroll(stage.scroll, enabled = !stage.isFull),
            ) {
                Box(Modifier.fillMaxWidth().height(clockBottom)) {
                    Box(
                        Modifier
                            .offset(centerX - rDp, centerY - rDp)
                            // the clock drifts slower than the page; keep the touch area on it
                            .offset { IntOffset(0, (stage.scroll.value * (1f - ClockDrift)).roundToInt()) }
                            .size(rDp * 2f)
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                enabled = !stage.isFull,
                                onClickLabel = "Choose a clock style",
                                role = Role.Button,
                            ) {
                                stage.open()
                                scope.launch { stage.scroll.animateScrollTo(0, tween(OpenMillis)) }
                            },
                    )
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(floorBrush(with(density) { fade.toPx() })),
                ) {
                    Spacer(Modifier.height(fade))
                    // At least a screen tall, so the page can be scrolled until the clock is gone.
                    Column(
                        Modifier.fillMaxWidth().heightIn(min = screenH)
                            .padding(start = designW * 0.065f, end = designW * 0.065f, bottom = screenH * 0.12f),
                        content = sections,
                    )
                }
            }
        }

        if (!closed || stage.isFull) {
            StylePicker(
                pager = pager,
                designW = designW, screenH = screenH,
                focusedMinutes = focusedMinutes,
                selectedId = selected,
                open = { open.value },
                onSelect = {
                    selected = it.id
                    ClockTheme.select(context, it.id)
                },
                onClose = {
                    stage.close()
                    scope.launch { pager.animateScrollToPage(themePage) }
                },
            )
        }
    }
}

/** Transparent to black with an eased curve, so there is no visible edge where it starts. */
private fun floorBrush(end: Float) = Brush.verticalGradient(
    0f to Color.Transparent, 0.18f to Color.Black.copy(alpha = 0.10f), 0.40f to Color.Black.copy(alpha = 0.42f),
    0.62f to Color.Black.copy(alpha = 0.78f), 0.82f to Color.Black.copy(alpha = 0.96f), 1f to Color.Black,
    startY = 0f, endY = end,
)

private fun DrawScope.chain(s: ChainSprite, c: Offset, r: Float, alpha: Float) {
    drawImage(
        image = s.image,
        dstOffset = IntOffset((c.x + s.left * r).roundToInt(), (c.y + s.top * r).roundToInt()),
        dstSize = IntSize((s.width * r).roundToInt(), (s.height * r).roundToInt()),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.Medium,
    )
}

/** One page: the clock, and the chain linked through its ring on top of it. */
@Composable
private fun ClockOnChain(
    style: ClockStyle, locked: Boolean, c: Offset, r: Float, half: Float, time: () -> Float, away: () -> Float,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val width = with(density) { (r / style.bodyRadius).toDp() }
    val hook by produceState<ChainSprite?>(null, style, r, half) {
        value = style.ring?.let { HomeChains.hook(context.cacheDir, style.id, it, r, half.coerceAtMost(2.4f)) }
    }
    val hookAlpha by animateFloatAsState(if (hook != null) 1f else 0f, tween(500), label = "hookIn")

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset {
                    IntOffset(
                        (c.x - r / style.bodyRadius / 2f).roundToInt(),
                        (c.y - r / style.bodyRadius * style.centerY).roundToInt(),
                    )
                }
                .graphicsLayer {
                    // the clock that leaves sinks back a little
                    val d = abs(away()).coerceAtMost(1f)
                    scaleX = 1f - 0.16f * d
                    scaleY = 1f - 0.16f * d
                    if (locked) compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    if (locked) drawRect(Color(0xFF05090A).copy(alpha = 0.78f), blendMode = BlendMode.SrcAtop)
                },
        ) { style.content(width) }

        Canvas(Modifier.fillMaxSize()) {
            val s = hook ?: return@Canvas
            val ring = style.ring ?: return@Canvas
            // fades while swiping and links up again when the next clock settles
            val alpha = hookAlpha * (1f - 2.2f * abs(away()))
            if (alpha <= 0f) return@Canvas
            withTransform({
                rotate(0.55f * sin(time() * 0.55f), Offset(c.x, c.y + ring.centerY * r))
            }) { chain(s, c, r, alpha) }
        }
        if (locked) {
            Canvas(Modifier.fillMaxSize()) { padlock(c, r * 0.20f, Silver.copy(alpha = 0.92f)) }
        }
    }
}

private fun DrawScope.padlock(c: Offset, s: Float, tint: Color) {
    val body = Size(s * 1.5f, s * 1.15f)
    drawArc(
        tint, 180f, 180f, false, Offset(c.x - s * 0.48f, c.y - s * 1.0f), Size(s * 0.96f, s * 1.1f),
        style = Stroke(s * 0.17f, cap = StrokeCap.Butt),
    )
    drawRoundRect(tint, Offset(c.x - body.width / 2f, c.y - s * 0.45f), body, CornerRadius(s * 0.24f))
    drawCircle(Color(0xFF0A1012), s * 0.15f, Offset(c.x, c.y + s * 0.06f))
    drawLine(
        Color(0xFF0A1012), Offset(c.x, c.y + s * 0.08f), Offset(c.x, c.y + s * 0.34f), s * 0.11f, cap = StrokeCap.Round,
    )
}

// ---------- full screen controls ----------

@Composable
private fun StylePicker(
    pager: PagerState,
    designW: Dp,
    screenH: Dp,
    focusedMinutes: Int,
    selectedId: String,
    open: () -> Float,
    onSelect: (ClockStyle) -> Unit,
    onClose: () -> Unit,
) {
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    BackHandler(onBack = onClose)

    // a light tick each time another clock takes the middle
    LaunchedEffect(pager) {
        snapshotFlow { pager.currentPage }.distinctUntilChanged().drop(1)
            .collect { haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }

    val page by remember { derivedStateOf { pager.currentPage } }
    val style = clockStyles[page]
    val unlocked = focusedMinutes >= style.minutesNeeded
    val current = style.id == selectedId

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = ((open() - 0.35f) / 0.65f).coerceIn(0f, 1f) }) {
        // enough black behind the button to keep it readable
        Spacer(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(screenH * 0.34f).background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))),
            ),
        )

        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + screenH * 0.012f)
                .graphicsLayer { translationY = -24.dp.toPx() * (1f - open()) },
        ) {
            clockStyles.forEachIndexed { index, s ->
                StyleTitle(
                    style = s, unlocked = focusedMinutes >= s.minutesNeeded, designW = designW,
                    away = { index - pager.currentPage - pager.currentPageOffsetFraction },
                )
            }
            Box(
                Modifier
                    .padding(start = designW * 0.05f)
                    .size(maxOf(designW * 0.11f, 44.dp))
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(onClickLabel = "Close", role = Role.Button, onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(designW * 0.036f)) {
                    val w = 2.dp.toPx()
                    drawLine(Color.White, Offset.Zero, Offset(size.width, size.height), w, StrokeCap.Round)
                    drawLine(Color.White, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
                }
            }
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + screenH * 0.035f,
                )
                .graphicsLayer { translationY = 40.dp.toPx() * (1f - open()) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                clockStyles.indices.forEach { i ->
                    Canvas(Modifier.size(width = 18.dp, height = 6.dp)) {
                        val near = (1f - abs(i - pager.currentPage - pager.currentPageOffsetFraction)).coerceIn(0f, 1f)
                        val w = size.height + (size.width - size.height) * near
                        drawRoundRect(
                            KomaColors.Cream.copy(alpha = 0.28f + 0.72f * near),
                            Offset((size.width - w) / 2f, 0f), Size(w, size.height), CornerRadius(size.height / 2f),
                        )
                    }
                }
            }
            Spacer(Modifier.height(screenH * 0.022f))

            val pill = RoundedCornerShape(50)
            val ready = unlocked && !current
            Box(
                Modifier
                    .width(designW * 0.46f)
                    .height(maxOf(designW * 0.13f, 48.dp))
                    .clip(pill)
                    .then(
                        if (ready) {
                            Modifier
                                .background(Brush.verticalGradient(listOf(Color(0xFFA3A6B0), Color(0xFF70737D))))
                                .border(1.dp, Color.White.copy(alpha = 0.30f), pill)
                        } else {
                            Modifier
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), pill)
                        },
                    )
                    .clickable(enabled = ready, role = Role.Button) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSelect(style)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (!unlocked) "Locked" else if (current) "Current theme" else "Set theme",
                    color = if (ready) Color(0xFF15181B) else KomaColors.Cream.copy(alpha = 0.72f),
                    fontFamily = CalSansFamily,
                    fontSize = with(density) { (designW * 0.047f).toSp() },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
    }
}

/** The name on top. It blurs away to one side while the next one comes into focus. */
@Composable
private fun StyleTitle(style: ClockStyle, unlocked: Boolean, designW: Dp, away: () -> Float) {
    val density = LocalDensity.current
    Column(
        Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val d = away()
                val far = abs(d).coerceAtMost(1f)
                alpha = (1f - far * 1.25f).coerceIn(0f, 1f)
                translationX = d * size.width * 0.30f
                scaleX = 1f - 0.10f * far
                scaleY = 1f - 0.10f * far
                // Android 12+; older phones get the same move with a plain fade
                val blur = 22.dp.toPx() * far
                renderEffect = if (Build.VERSION.SDK_INT >= 31 && blur > 0.5f && alpha > 0f) {
                    BlurEffect(blur, blur, TileMode.Decal)
                } else {
                    null
                }
            }
            .padding(horizontal = designW * 0.17f, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = style.name,
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = with(density) { (designW * 0.078f).toSp() },
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        Text(
            text = if (unlocked) "Unlocked" else "Unlocks after ${time(style.minutesNeeded)} of focus",
            color = if (unlocked) Color(0xFF9DEDE6) else Gold,
            fontFamily = CalSansFamily,
            fontSize = with(density) { (designW * 0.038f).toSp() },
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

private fun time(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return if (h == 0) "$m min" else if (m == 0) "$h h" else "$h h $m min"
}
