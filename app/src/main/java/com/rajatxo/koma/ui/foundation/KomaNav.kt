package com.rajatxo.koma.ui.foundation

import android.content.Context
import android.os.VibrationEffect
import android.os.Build
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.components.GlassPanel
import com.rajatxo.koma.ui.components.LiquidGlass
import io.github.neoruaa.glasmio.glass.render.Backdrop
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/*
 * =============================================================================
 *  KomaNav.kt  —  the whole bottom bar in one file: tab list, metrics, the dark
 *  glass capsule, the lit pill, the items and the four icons (drawn in code).
 * =============================================================================
 *  Tabs: Home · Apps · Timer · Blocker
 *
 *  LOOK  (matched to the reference nav, every size is a fraction of bar height)
 *   - Capsule: near-black, almost flat body. ONE soft light in the top centre
 *     (fades out before the ends), a very faint light at the bottom centre, thin
 *     glass rim with a specular streak that is brightest in the middle of the
 *     top edge and fades out toward both ends.
 *   - Selected pill: dark "button". Top and sides stay dark; the only light is a
 *     soft glow + a brighter hairline along the BOTTOM edge. No glow around the
 *     other sides.
 *   - Icons: bold, rounded, filled. Mid-grey with a soft top-to-bottom gradient
 *     when idle, bright silver when selected.
 *   - Icon-only, equal-width slots, exactly like the reference.
 *
 *  MOTION
 *   - Tap a tab: the pill slides to it on a lightly damped spring; its leading
 *     edge moves faster than the trailing edge so it stretches while travelling.
 *   - Hold and drag along the bar: the pill lifts slightly, follows the finger
 *     (stretching as it goes) and each icon lights up as the pill passes under it.
 *     Lift your finger and the tab under the pill opens; the pill settles into it.
 *   - Icon pop on select, press-in squish, 25 ms haptic on tab change.
 *
 *  FITS ANY SCREEN (Koma layout laws)
 *   - Root is BoxWithConstraints; every size derives from maxWidth / maxHeight.
 *   - No insets here — the caller positions the bar and owns the bottom inset.
 *   - No drawables: the old ic_home / ic_apps / ic_timer / ic_blocker (and their
 *     _filled versions) are no longer used by this file.
 * =============================================================================
 */


/**
 * Koma's tabs — the only list the bar and the pages share.
 */
enum class KomaTab(val label: String) {
    Home("Home"),
    Apps("Apps"),
    Timer("Focus"),
    Blocker("Detox"),
}

// ----------------------------- tunables --------------------------------------

/** Left -> right order of the bar (fixed). */
private val NavOrder = listOf(KomaTab.Home, KomaTab.Apps, KomaTab.Timer, KomaTab.Blocker)

/** Sizes as multiples of the bar height. */
private const val SlotWidthRatio = 1.40f
private const val SidePadRatio = 0.06f
private const val PillInsetRatio = 0.04f
private const val PillHeightRatio = 0.82f
private const val IconRatio = 0.38f

/** Capsule body, top -> bottom. Dark at the top, getting properly black toward the bottom. */
private val NavBodyTop = Color(0xFF0E0E0E)
private val NavBodyUpper = Color(0xFF0A0A0A)
private val NavBodyLower = Color(0xFF050505)
private val NavBodyBottom = Color(0xFF030303)

/** Selected pill, top -> bottom: dark almost all the way, lifting at the bottom. */
private val NavPillTop = Color(0xFF060606)
private val NavPillMid = Color(0xFF0A0A0A)
private val NavPillBottom = Color(0xFF161616)

/** Light strengths. Turn these up / down to taste (0f = off). */
private const val CapsuleTopGlowAlpha = 0.07f      // soft light, top centre of the bar
private const val CapsuleBottomGlowAlpha = 0.008f  // almost-off light, bottom centre of the bar
private const val PillBottomGlowAlpha = 0.15f      // soft glow inside the pill, bottom
private const val PillRimBottomAlpha = 0.28f       // bright hairline along the pill's bottom
private const val PillRimOtherAlpha = 0.05f        // the pill's rim everywhere else (dim)

/** Icon ink: idle (top, bottom) and selected (top, bottom). */
private val NavIconIdleTop = Color(0xFF9B9B9B)
private val NavIconIdleBottom = Color(0xFF777777)
private val NavIconActiveTop = Color(0xFFE2E2E2)
private val NavIconActiveBottom = Color(0xFFB4B4B4)

/** Drop shadow under the whole capsule. */
private val NavShadowAmbient = Color.Black.copy(alpha = 0.50f)
private val NavShadowSpot = Color.Black.copy(alpha = 0.65f)

// ------------------------------ public API -----------------------------------

/**
 * @param showLabels kept so existing call sites still compile. The reference bar
 * is icon-only, so it has no effect.
 */
@Composable
fun KomaTabCapsule(
    tabs: List<KomaTab>,
    activeTab: KomaTab,
    onTabSelected: (KomaTab) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") showLabels: Boolean = false,
    backdrop: Backdrop? = null,
) {
    val context = LocalContext.current

    // Always Home -> Apps -> Timer -> Blocker. Anything else the caller passes is ignored.
    val orderedTabs = remember(tabs) { NavOrder.filter { it in tabs } }

    // 25ms one-shot vibration on tab change.
    val navVibrator = remember {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    val select: (KomaTab) -> Unit = { tab ->
        if (tab != activeTab) {
            navVibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            onTabSelected(tab)
        }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val m = telegramNavMetrics(
            maxWidth = maxWidth,
            maxHeight = maxHeight,
            tabCount = orderedTabs.size,
        )

        KomaCapsule(
            metrics = m,
            tabs = orderedTabs,
            activeTab = activeTab,
            onSelect = select,
            backdrop = backdrop,
        )
    }
}

// ------------------------------- sizing --------------------------------------

/**
 * Every size the bar needs. All values are fractions of [barHeight], taken from
 * the reference (bar 100 px tall: pill 82, icon glyph 27, side gap 10, ...).
 */
class TelegramNavMetrics(
    /** Total width of the capsule. */
    val barWidth: Dp,
    /** Total height of the capsule. */
    val barHeight: Dp,
    /** Space from the capsule's outer edge to the first / last slot. */
    val sidePad: Dp,
    /** Width of one tab slot (all slots are equal). */
    val slotWidth: Dp,
    /** Height of the selected pill. */
    val pillHeight: Dp,
    /** Gap between a slot's edge and the pill, on each side. */
    val pillInsetH: Dp,
    /** Icon box (the glyph itself fills ~75% of it). */
    val iconSize: Dp,
)

/** Bar metrics as fractions of the available space (Koma layout laws). */
fun telegramNavMetrics(
    maxWidth: Dp,
    maxHeight: Dp,
    tabCount: Int = NavOrder.size,
): TelegramNavMetrics {
    // Guard: a parent could (rarely) hand us unbounded space.
    val w = if (maxWidth == Dp.Infinity) 360.dp else maxWidth
    val h = if (maxHeight == Dp.Infinity) 800.dp else maxHeight
    val n = tabCount.coerceAtLeast(1)

    // Whole bar width, measured in bar heights.
    val widthInBars = n * SlotWidthRatio + 2f * SidePadRatio

    // 15% of the width (the reference's proportion), never taller than 10.5% of the
    // height, and never wider than 92% of the width.
    val bar = minOf(w * 0.150f, h * 0.105f, w * 0.92f / widthInBars).coerceIn(40.dp, 110.dp)

    return TelegramNavMetrics(
        barWidth = bar * widthInBars,
        barHeight = bar,
        sidePad = bar * SidePadRatio,
        slotWidth = bar * SlotWidthRatio,
        pillHeight = bar * PillHeightRatio,
        pillInsetH = bar * PillInsetRatio,
        iconSize = bar * IconRatio,
    )
}

// ------------------------------ capsule --------------------------------------

/**
 * The dark capsule: shadow, glass body, the sliding lit pill, the row of tabs and
 * the glass rim on top of everything. Supports tap, and hold-and-drag to pick a tab.
 */
@Composable
private fun KomaCapsule(
    metrics: TelegramNavMetrics,
    tabs: List<KomaTab>,
    activeTab: KomaTab,
    onSelect: (KomaTab) -> Unit,
    backdrop: Backdrop?,
) {
    val density = LocalDensity.current
    val sidePadPx = with(density) { metrics.sidePad.toPx() }
    val slotPx = with(density) { metrics.slotWidth.toPx() }
    val insetPx = with(density) { metrics.pillInsetH.toPx() }
    val pillHeightPx = with(density) { metrics.pillHeight.roundToPx() }

    // Latest values for the long-lived drag detector below.
    val latestSelect by rememberUpdatedState(onSelect)
    val latestTabs by rememberUpdatedState(tabs)
    val latestActive by rememberUpdatedState(activeTab)

    // Finger x (in bar pixels) while dragging, null otherwise.
    var dragX by remember { mutableStateOf<Float?>(null) }
    // Tab picked on release, held until activeTab catches up so the pill never flickers back.
    var pendingTab by remember { mutableStateOf<KomaTab?>(null) }
    LaunchedEffect(activeTab) { pendingTab = null }

    val dragging = dragX != null
    val lastIndex = (tabs.size - 1).coerceAtLeast(0)

    // Which slot the pill is over right now (finger while dragging, else the chosen tab).
    val shownIndex = dragX
        ?.let { ((it - sidePadPx) / slotPx).toInt().coerceIn(0, lastIndex) }
        ?: tabs.indexOf(pendingTab ?: activeTab).coerceAtLeast(0)
    val shownTab = tabs.getOrNull(shownIndex) ?: activeTab

    // Pill edges. Resting: exactly on the slot. Dragging: centred on the finger, clamped to the bar.
    val pillWidthPx = slotPx - 2f * insetPx
    val minCenter = sidePadPx + slotPx / 2f
    val maxCenter = sidePadPx + (lastIndex + 0.5f) * slotPx
    val targetLeft = dragX
        ?.let { it.coerceIn(minCenter, maxCenter) - pillWidthPx / 2f }
        ?: (sidePadPx + shownIndex * slotPx + insetPx)
    val targetRight = targetLeft + pillWidthPx

    // Pill edges, animated separately so the pill stretches while it travels.
    val pillLeft = remember { Animatable(targetLeft) }
    val pillRight = remember { Animatable(targetRight) }
    LaunchedEffect(targetLeft, targetRight, dragging) {
        val goingRight = targetLeft > pillLeft.value
        // Leading edge is stiffer (arrives first), trailing edge catches up.
        val leadK = if (dragging) 1100f else 700f
        val trailK = if (dragging) 650f else 420f
        coroutineScope {
            launch {
                pillLeft.animateTo(
                    targetLeft,
                    spring(dampingRatio = 0.80f, stiffness = if (goingRight) trailK else leadK),
                )
            }
            launch {
                pillRight.animateTo(
                    targetRight,
                    spring(dampingRatio = 0.80f, stiffness = if (goingRight) leadK else trailK),
                )
            }
        }
    }

    // The pill lifts a little while it is being dragged.
    val pillScale by animateFloatAsState(
        targetValue = if (dragging) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "navPillLift",
    )

    // Liquid glass on: Glasmio draws the capsule. Off: the plain drawn capsule, no blur.
    val liquid = backdrop != null && LiquidGlass.on && Build.VERSION.SDK_INT >= 31
    GlassPanel(
        corner = metrics.barHeight / 2f,
        backdrop = backdrop,
        // When glass is off this capsule draws its own face.
        plainFallback = liquid,
        modifier = Modifier
            .width(metrics.barWidth)
            .height(metrics.barHeight)
            .then(
                if (liquid) {
                    Modifier
                } else {
                    Modifier
                        .shadow(
                            elevation = metrics.barHeight * 0.30f,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = NavShadowAmbient,
                            spotColor = NavShadowSpot,
                        )
                        .clip(CircleShape)
                        .drawWithContent {
                            drawCapsuleFace()
                            drawContent()
                            drawRim(edgeTop = 0.16f, edgeMid = 0.04f, edgeBottom = 0.20f, specular = 0.24f)
                        }
                },
            )
            .pointerInput(sidePadPx, slotPx) {
                // Hold + drag. Runs on the Initial pass (before the tab items see the touch),
                // keeps following the finger even when it slides off the bar, and only takes
                // over once the finger has really moved, so a plain tap still reaches the item.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val startX = down.position.x
                    val slop = viewConfiguration.touchSlop
                    var dragStarted = false

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break

                        if (!dragStarted && abs(change.position.x - startX) > slop) {
                            dragStarted = true
                        }

                        if (change.changedToUpIgnoreConsumed()) {
                            if (dragStarted) {
                                change.consume() // not a tap
                                val x = dragX
                                val list = latestTabs
                                dragX = null
                                if (x != null && list.isNotEmpty()) {
                                    val i = ((x - sidePadPx) / slotPx).toInt().coerceIn(0, list.lastIndex)
                                    val tab = list[i]
                                    // Lifted over a different tab: open it.
                                    if (tab != latestActive) {
                                        pendingTab = tab
                                        latestSelect(tab)
                                    }
                                }
                            }
                            break
                        }

                        if (dragStarted) {
                            change.consume()
                            dragX = change.position.x
                        }
                    }
                    // Gesture ended or was cancelled: never leave the pill stuck mid-drag.
                    dragX = null
                }
            },
    ) {
        // ---- Lit pill (behind the icons) -------------------------------------
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val l = pillLeft.value
                        val r = pillRight.value
                        val w = (r - l).roundToInt().coerceAtLeast(0)
                        val placeable = measurable.measure(Constraints.fixed(w, pillHeightPx))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(
                                l.roundToInt(),
                                (constraints.maxHeight - pillHeightPx) / 2,
                            )
                        }
                    }
                    .graphicsLayer {
                        scaleX = pillScale
                        scaleY = pillScale
                    }
                    .clip(CircleShape)
                    .drawBehind { drawNavPill() },
            )
        }

        // ---- Tabs ------------------------------------------------------------
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = metrics.sidePad),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEach { tab ->
                key(tab) {
                    KomaNavItem(
                        tab = tab,
                        // Lights up as the pill passes over it.
                        isActive = tab == shownTab,
                        metrics = metrics,
                        onClick = { onSelect(tab) },
                    )
                }
            }
        }
    }
}

// ------------------------------- drawing -------------------------------------

/** Body of the capsule: near-black glass with a soft light in the top centre. */
private fun DrawScope.drawCapsuleFace() {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.verticalGradient(
            0.00f to NavBodyTop,
            0.22f to NavBodyUpper,
            0.55f to NavBodyLower,
            1.00f to NavBodyBottom,
            startY = 0f,
            endY = h,
        ),
    )

    // Light in the top centre only: a wide flat ellipse that is gone before the ends.
    softGlow(
        center = Offset(w / 2f, 0f),
        radiusX = w * 0.42f,
        radiusY = h * 0.90f,
        alpha = CapsuleTopGlowAlpha,
    )

    // Very faint light gathering at the bottom centre.
    softGlow(
        center = Offset(w / 2f, h),
        radiusX = w * 0.40f,
        radiusY = h * 0.45f,
        alpha = CapsuleBottomGlowAlpha,
    )
}

/**
 * A white glow that is strongest at [center] and fades to nothing at the edge of
 * an ellipse [radiusX] wide and [radiusY] tall (a circle stretched with a transform).
 */
private fun DrawScope.softGlow(center: Offset, radiusX: Float, radiusY: Float, alpha: Float) {
    if (alpha <= 0f || radiusX <= 0f || radiusY <= 0f) return
    val r = 100f
    withTransform({ scale(scaleX = radiusX / r, scaleY = radiusY / r, pivot = center) }) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.White.copy(alpha = alpha),
                1f to Color.Transparent,
                center = center,
                radius = r,
            ),
            radius = r,
            center = center,
        )
    }
}

/**
 * The selected pill, drawn in its own (stretching) bounds: a dark button that is
 * only lit along the bottom. Top and sides stay dark.
 */
private fun DrawScope.drawNavPill() {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    // Dark body, lifting only at the very bottom.
    drawRect(
        brush = Brush.verticalGradient(
            0.00f to NavPillTop,
            0.55f to NavPillMid,
            1.00f to NavPillBottom,
            startY = 0f,
            endY = h,
        ),
    )

    // Soft glow rising from the bottom centre.
    softGlow(
        center = Offset(w / 2f, h),
        radiusX = w * 0.50f,
        radiusY = h * 0.60f,
        alpha = PillBottomGlowAlpha,
    )

    // Hairline rim: dim all round, bright only along the bottom.
    val stroke = 0.85.dp.toPx()
    val rimSize = Size(w - stroke, h - stroke)
    drawRoundRect(
        brush = Brush.verticalGradient(
            0.00f to Color.White.copy(alpha = PillRimOtherAlpha),
            0.45f to Color.White.copy(alpha = PillRimOtherAlpha * 0.5f),
            0.75f to Color.White.copy(alpha = PillRimOtherAlpha * 1.2f),
            1.00f to Color.White.copy(alpha = PillRimBottomAlpha),
            startY = 0f,
            endY = h,
        ),
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = rimSize,
        cornerRadius = CornerRadius(rimSize.height / 2f),
        style = Stroke(width = stroke),
    )
}

/**
 * Glass edge for the capsule (a stadium shape that fills this scope): a hairline that is
 * bright on top, dim in the middle and slightly lit at the bottom, plus a
 * specular streak along the top edge that fades out toward both ends.
 */
private fun DrawScope.drawRim(
    edgeTop: Float,
    edgeMid: Float,
    edgeBottom: Float,
    specular: Float,
) {
    val w = size.width
    val h = size.height
    val stroke = 0.85.dp.toPx()
    val topLeft = Offset(stroke / 2f, stroke / 2f)
    val rimSize = Size(w - stroke, h - stroke)
    val corner = CornerRadius(rimSize.height / 2f)

    drawRoundRect(
        brush = Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = edgeTop),
            0.45f to Color.White.copy(alpha = edgeMid),
            0.78f to Color.White.copy(alpha = edgeMid),
            1.0f to Color.White.copy(alpha = edgeBottom),
            startY = 0f,
            endY = h,
        ),
        topLeft = topLeft,
        size = rimSize,
        cornerRadius = corner,
        style = Stroke(width = stroke),
    )

    clipRect(bottom = h * 0.34f) {
        drawRoundRect(
            brush = Brush.horizontalGradient(
                0.0f to Color.Transparent,
                0.5f to Color.White.copy(alpha = specular),
                1.0f to Color.Transparent,
                startX = 0f,
                endX = w,
            ),
            topLeft = topLeft,
            size = rimSize,
            cornerRadius = corner,
            style = Stroke(width = stroke),
        )
    }
}

// -------------------------------- item ---------------------------------------

@Composable
private fun KomaNavItem(
    tab: KomaTab,
    isActive: Boolean,
    metrics: TelegramNavMetrics,
    onClick: () -> Unit,
) {
    // Selected icon pop: quick grow, then a soft spring back to 1.0.
    val scale = remember { Animatable(1f) }
    LaunchedEffect(isActive) {
        if (isActive) {
            scale.snapTo(1f)
            scale.animateTo(
                targetValue = 1.14f,
                animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
            )
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    // Icon ink glides between idle grey and selected silver.
    val inkTop by animateColorAsState(
        targetValue = if (isActive) NavIconActiveTop else NavIconIdleTop,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "navIconTop",
    )
    val inkBottom by animateColorAsState(
        targetValue = if (isActive) NavIconActiveBottom else NavIconIdleBottom,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "navIconBottom",
    )

    // Tiny press-in feedback.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "navTabPress",
    )

    val iconPath = remember(tab) { komaIconPath(tab) }

    Box(
        modifier = Modifier
            .width(metrics.slotWidth)
            .fillMaxHeight()
            .semantics { contentDescription = tab.label }
            .selectable(
                selected = isActive,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(metrics.iconSize)
                .graphicsLayer {
                    scaleX = scale.value * press.value
                    scaleY = scale.value * press.value
                },
        ) {
            // Icons live on a 24 x 24 grid; scale it to the icon box.
            val s = size.minDimension / 24f
            withTransform({ scale(scaleX = s, scaleY = s, pivot = Offset.Zero) }) {
                drawPath(
                    path = iconPath,
                    brush = Brush.verticalGradient(
                        0f to inkTop,
                        1f to inkBottom,
                        startY = 0f,
                        endY = 24f,
                    ),
                )
            }
        }
    }
}

// -------------------------------- icons --------------------------------------

/** Rounded house with a doorway. */
private const val HomeIconPath =
    "M11.1 2.9 a1.4 1.4 0 0 1 1.8 0 l7.4 6.2 c0.5 0.4 0.7 1 0.7 1.6 V19 " +
        "a2.5 2.5 0 0 1 -2.5 2.5 H14.5 v-5.2 a1 1 0 0 0 -1 -1 h-3 a1 1 0 0 0 -1 1 " +
        "v5.2 H5.5 A2.5 2.5 0 0 1 3 19 v-8.3 c0 -0.6 0.3 -1.2 0.7 -1.6 Z"

/** Stopwatch: crown, round body, and a hand cut out of the body (even-odd). */
private const val TimerIconPath =
    "M10.5 1.5 H13.5 A1 1 0 0 1 13.5 3.5 V5.1334 A8.5 8.5 0 1 1 10.5 5.1334 " +
        "V3.5 A1 1 0 0 1 10.5 1.5 Z " +
        "M12.831 14.221 L16.431 10.071 A1.1 1.1 0 0 0 14.769 8.629 " +
        "L11.169 12.779 A1.1 1.1 0 0 0 12.831 14.221 Z"

/** "No entry": a ring with a slash. Ring + slash wind the same way so they merge. */
private const val BlockerIconPath =
    "M12 2.4 A9.6 9.6 0 1 1 12 21.6 A9.6 9.6 0 1 1 12 2.4 Z " +
        "M12 5.2 A6.8 6.8 0 1 0 12 18.8 A6.8 6.8 0 1 0 12 5.2 Z " +
        "M7.192 5.212 L18.788 16.808 L16.808 18.788 L5.212 7.192 Z"

private fun komaIconPath(tab: KomaTab): Path = when (tab) {
    KomaTab.Home -> svgPath(HomeIconPath)
    // Four soft squares.
    KomaTab.Apps -> Path().apply {
        for (x in listOf(3.5f, 12.7f)) {
            for (y in listOf(3.5f, 12.7f)) {
                addRoundRect(RoundRect(x, y, x + 7.8f, y + 7.8f, CornerRadius(2.6f)))
            }
        }
    }
    KomaTab.Timer -> svgPath(TimerIconPath, evenOdd = true)
    KomaTab.Blocker -> svgPath(BlockerIconPath)
}

private fun svgPath(data: String, evenOdd: Boolean = false): Path =
    PathParser().parsePathString(data).toPath().apply {
        if (evenOdd) fillType = PathFillType.EvenOdd
    }
