package com.rajatxo.koma.ui.foundation

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.rajatxo.koma.R

/*
 * =============================================================================
 *  KomaTabCapsule.kt  —  TELEGRAM-STYLE FLOATING NAV  (dark glass / sage accent)
 * =============================================================================
 *  Recreates the interaction language of Telegram's bottom navigation
 *  (floating pill, sliding highlight, icon + label, outline -> filled icon)
 *  from scratch in Jetpack Compose. No Telegram source or assets are used.
 *
 *  LOOK
 *   - Floating capsule, DARK frosted glass, blurs whatever is behind it.
 *   - Idle icons and labels are warm white; the selected one turns the sage
 *     accent colour and sits on an accent-tinted pill.
 *   - A rounded pill sits behind the selected tab (icon + label).
 *
 *  MOTION (matched to the Telegram screen recording)
 *   - The grey pill SLIDES to the tapped tab on a fast, lightly damped spring
 *     (~250 ms) and stretches a little in the direction of travel mid-flight,
 *     then settles back to its normal width.
 *   - The icon cross-fades from OUTLINE to FILLED while it gets a quick pop.
 *     (Needs optional drawables ic_home_filled / ic_apps_filled /
 *     ic_timer_filled / ic_blocker_filled. If they are missing, the outline
 *     icon is reused, so the project always compiles and runs.)
 *   - Press-in squish on touch, 25 ms haptic on tab change, swipe the bar
 *     left / right to change tab.
 *
 *  FITS ANY SCREEN (Koma layout laws)
 *   - Root is BoxWithConstraints; every size derives from maxWidth/maxHeight.
 *   - No insets here — the caller positions the bar and owns the bottom inset.
 * =============================================================================
 */

// ----------------------------- tunables --------------------------------------

/** Idle icon + label colour. Warm white, so it reads on the dark glass. */
private val NavInk = Color(0xFFF4F1E8)
private val NavInkIdle = NavInk.copy(alpha = 0.72f)

/** Selected icon + label colour — the sage accent, Telegram's "filled" look. */
private val NavInkActive = Color(0xFFA9C7A4)

/** Pill behind the selected tab, tinted with the same accent. */
private val NavHighlight = Color(0xFFA9C7A4).copy(alpha = 0.20f)

/** Dark glass tint, top -> bottom (alpha keeps the blur visible through it). */
private val NavGlassTop = Color.Black.copy(alpha = 0.58f)
private val NavGlassBottom = Color.Black.copy(alpha = 0.36f)

/** Hairline rim so the capsule reads on the dark canvas. */
private val NavRim = Color.White.copy(alpha = 0.10f)

/** Background blur radius behind the capsule. */
private val NavGlassBlur = 24.dp

/** Left -> right order of the bar (fixed). */
private val NavOrder = KomaTab.entries.toList()

// ------------------------------ brushes --------------------------------------

/** Fallback surface when no backdrop blur is available — near-opaque dark. */
private val NavFallbackSurface = Brush.verticalGradient(
    colors = listOf(Color.Black.copy(alpha = 0.92f), Color.Black.copy(alpha = 0.86f))
)

/** Soft sheen across the top of the glass. */
private val NavSurfaceSheen = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.07f),
    0.55f to Color.Transparent,
    1f to Color.Transparent,
)

// ------------------------------ public API -----------------------------------

@Composable
fun KomaTabCapsule(
    tabs: List<KomaTab>,
    activeTab: KomaTab,
    onTabSelected: (KomaTab) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = null,
    showLabels: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Always Home -> Apps -> Timer -> Blocker, whatever order the caller passes.
    val orderedTabs = remember(tabs) {
        NavOrder.filter { it in tabs } + tabs.filter { it !in NavOrder }
    }

    // 25ms one-shot vibration on tab change.
    val navVibrator = remember {
        context.getSystemService(android.content.Context.VIBRATOR_SERVICE) as? Vibrator
    }
    val select: (KomaTab) -> Unit = { tab ->
        if (tab != activeTab) {
            navVibrator?.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            onTabSelected(tab)
        }
    }

    // Latest values for the long-lived swipe detector below.
    val latestSelect by rememberUpdatedState(select)
    val latestTabs by rememberUpdatedState(orderedTabs)
    val latestActive by rememberUpdatedState(activeTab)
    val swipeThresholdPx = with(density) { 28.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier.pointerInput(swipeThresholdPx) {
            var travel = 0f
            detectHorizontalDragGestures(
                onDragStart = { travel = 0f },
                onDragCancel = { travel = 0f },
                onDragEnd = {
                    val list = latestTabs
                    val index = list.indexOf(latestActive)
                    if (list.size > 1 && index >= 0) {
                        // Swipe left = next tab, swipe right = previous (wraps around).
                        if (travel <= -swipeThresholdPx) {
                            latestSelect(list[(index + 1) % list.size])
                        } else if (travel >= swipeThresholdPx) {
                            latestSelect(list[(index - 1 + list.size) % list.size])
                        }
                    }
                    travel = 0f
                },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    travel += dragAmount
                },
            )
        },
    ) {
        val m = telegramNavMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        // Highlight position, animated to the active tab's index.
        // Fast, lightly damped spring — close to Telegram's ~250 ms slide.
        val activeIndex = orderedTabs.indexOf(activeTab).coerceAtLeast(0)
        val highlight = remember { Animatable(activeIndex.toFloat()) }
        LaunchedEffect(activeIndex) {
            highlight.animateTo(
                targetValue = activeIndex.toFloat(),
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = 520f,
                ),
            )
        }

        TelegramCapsule(
            metrics = m,
            backdrop = backdrop,
            highlightFraction = { highlight.value },
            // 0 = parked on a tab, 1 = mid-flight. Drives the pill stretch.
            highlightStretch = {
                kotlin.math.abs(highlight.value - activeIndex).coerceAtMost(1f)
            },
            tabCount = orderedTabs.size,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(m.itemGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                orderedTabs.forEach { tab ->
                    key(tab) {
                        TelegramNavItem(
                            tab = tab,
                            isActive = tab == activeTab,
                            metrics = m,
                            showLabel = showLabels,
                            onClick = { select(tab) },
                        )
                    }
                }
            }
        }
    }
}

// ------------------------------- sizing --------------------------------------

/** Every size the bar needs, derived once from the space the caller gives us. */
class TelegramNavMetrics(
    /** Height of one tab slot (kept under the old name for existing callers). */
    val diameter: Dp,
    val itemGap: Dp,
    val iconSize: Dp,
    val slotWidth: Dp,
    val slotHeight: Dp,
    /** Space between the capsule edge and the slots / grey pill. */
    val padding: Dp,
    /** Gap between the icon and its label. */
    val labelGap: Dp,
)

/** Bar metrics as fractions of the available space (Koma layout laws). */
fun telegramNavMetrics(maxWidth: Dp, maxHeight: Dp): TelegramNavMetrics {
    // Guard: a parent could (rarely) hand us unbounded space.
    val w = if (maxWidth == Dp.Infinity) 360.dp else maxWidth
    val h = if (maxHeight == Dp.Infinity) 800.dp else maxHeight

    // One tab slot: ~18.5% of width on phones (clamped), wider on tablets.
    val slotWidth = if (w >= 600.dp) 84.dp else minOf(76.dp, maxOf(60.dp, w * 0.185f))
    // Telegram's slot is roughly 0.70 as tall as it is wide; never above 10% of height.
    val slotHeight = minOf(slotWidth * 0.70f, h * 0.10f).coerceAtLeast(44.dp)

    val s = slotHeight / 50.dp
    return TelegramNavMetrics(
        diameter = slotHeight,
        itemGap = 0.dp,
        iconSize = 24.dp * s,
        slotWidth = slotWidth,
        slotHeight = slotHeight,
        padding = 4.dp * s,
        labelGap = 1.dp * s,
    )
}

// ------------------------------ capsule --------------------------------------

/**
 * One floating white-glass capsule. Measures its [content] (the tab row), paints
 * a single backdrop-blurred surface behind it, plus the grey highlight pill that
 * tracks [highlightFraction] across the tabs.
 */
@Composable
private fun TelegramCapsule(
    metrics: TelegramNavMetrics,
    backdrop: LayerBackdrop?,
    /** Animated index of the selected tab (0-based, fractional while sliding). */
    highlightFraction: () -> Float,
    /** 0..1 — how far the pill is from its resting tab (drives the stretch). */
    highlightStretch: () -> Float,
    tabCount: Int,
    content: @Composable () -> Unit,
) {
    val shape: Shape = CircleShape
    val density = LocalDensity.current
    val padPx = with(density) { metrics.padding.toPx() }

    val surface: Modifier = if (backdrop != null) {
        Modifier.drawBackdrop(
            backdrop = backdrop,
            shape = { shape },
            effects = { blur(NavGlassBlur.toPx()) },
            onDrawSurface = {
                drawRect(brush = Brush.verticalGradient(colors = listOf(NavGlassTop, NavGlassBottom)))
                drawRect(brush = NavSurfaceSheen)
            },
        )
    } else {
        Modifier.background(brush = NavFallbackSurface, shape = shape)
    }

    Layout(
        content = content,
        modifier = Modifier
            .then(surface)
            .border(width = 0.6.dp, color = NavRim, shape = shape)
            .drawWithContent {
                // Grey pill sits BEHIND the icons: draw it first, then content.
                val count = tabCount.coerceAtLeast(1)
                val slotW = (size.width - padPx * 2f) / count
                val slotH = size.height - padPx * 2f

                // Pill is a touch narrower than its slot, like Telegram's.
                val baseW = slotW * 0.90f
                // Stretch up to +22% while travelling between tabs.
                val pillW = baseW + slotW * 0.22f * highlightStretch()

                val cx = padPx + slotW * (0.5f + highlightFraction())
                drawRoundRect(
                    color = NavHighlight,
                    topLeft = Offset(cx - pillW / 2f, padPx),
                    size = Size(pillW, slotH),
                    cornerRadius = CornerRadius(slotH / 2f, slotH / 2f),
                )
                drawContent()
            }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) { measurables, _ ->
        val slotW = metrics.slotWidth.roundToPx()
        val slotH = metrics.slotHeight.roundToPx()
        val gap = metrics.itemGap.roundToPx()
        val pad = metrics.padding.roundToPx()
        val count = tabCount.coerceAtLeast(1)

        val rowWidth = slotW * count + gap * (count - 1).coerceAtLeast(0)
        val row = measurables.first().measure(Constraints.fixed(rowWidth, slotH))
        layout(rowWidth + pad * 2, slotH + pad * 2) {
            row.placeRelative(pad, pad)
        }
    }
}

// -------------------------------- item ---------------------------------------

@Composable
private fun TelegramNavItem(
    tab: KomaTab,
    isActive: Boolean,
    metrics: TelegramNavMetrics,
    showLabel: Boolean,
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
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    // Outline -> filled cross-fade (the "fill" animation).
    val fill by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "telegramTabFill",
    )

    // Tiny press-in feedback.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "telegramTabPress",
    )

    val outlineRes = fluidTabIcon(tab)
    val filledRes = rememberFilledIcon(tab, outlineRes)
    val tint = if (isActive) NavInkActive else NavInkIdle

    // Transparent hit target — the glass and grey pill live on the capsule.
    Column(
        modifier = Modifier
            .size(width = metrics.slotWidth, height = metrics.slotHeight)
            .selectable(
                selected = isActive,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(metrics.iconSize)
                .graphicsLayer {
                    scaleX = scale.value * press.value
                    scaleY = scale.value * press.value
                },
            contentAlignment = Alignment.Center,
        ) {
            if (filledRes == outlineRes) {
                // No filled variant shipped: single icon, still pops on select.
                Icon(
                    painter = painterResource(outlineRes),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(metrics.iconSize),
                )
            } else {
                Icon(
                    painter = painterResource(outlineRes),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .size(metrics.iconSize)
                        .graphicsLayer { alpha = 1f - fill },
                )
                Icon(
                    painter = painterResource(filledRes),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier
                        .size(metrics.iconSize)
                        .graphicsLayer { alpha = fill },
                )
            }
        }

        if (showLabel) {
            Box(modifier = Modifier.size(metrics.labelGap))
            Text(
                text = tabLabel(tab),
                color = tint,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

// ------------------------------- helpers -------------------------------------

private fun fluidTabIcon(tab: KomaTab): Int = when (tab) {
    KomaTab.Home -> R.drawable.ic_home
    KomaTab.Apps -> R.drawable.ic_apps
    KomaTab.Timer -> R.drawable.ic_timer
    KomaTab.Blocker -> R.drawable.ic_blocker
}

private fun tabLabel(tab: KomaTab): String = when (tab) {
    KomaTab.Home -> "Home"
    KomaTab.Apps -> "Apps"
    KomaTab.Timer -> "Timer"
    KomaTab.Blocker -> "Blocker"
}

/**
 * Looks up an optional filled drawable (ic_home_filled, ic_apps_filled,
 * ic_timer_filled, ic_blocker_filled). Falls back to the outline icon if the
 * project doesn't have one, so nothing breaks at build or run time.
 */
@Composable
private fun rememberFilledIcon(tab: KomaTab, outlineRes: Int): Int {
    val context = LocalContext.current
    return remember(tab, outlineRes) {
        val name = when (tab) {
            KomaTab.Home -> "ic_home_filled"
            KomaTab.Apps -> "ic_apps_filled"
            KomaTab.Timer -> "ic_timer_filled"
            KomaTab.Blocker -> "ic_blocker_filled"
        }
        val id = context.resources.getIdentifier(name, "drawable", context.packageName)
        if (id != 0) id else outlineRes
    }
}
