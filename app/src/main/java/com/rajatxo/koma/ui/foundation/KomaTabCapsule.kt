package com.rajatxo.koma.ui.foundation

import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.R
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/*
 * =============================================================================
 *  KomaTabCapsule.kt  —  FLOATING NAV  (soft white capsule / graphite pill)
 * =============================================================================
 *  Tabs: Home · Timer · Blocker   (Apps is no longer part of the bar)
 *
 *  LOOK  (measured from the reference image, every number is a fraction of the
 *         bar height H so it scales on any screen)
 *   - Outer capsule: thick pure-white rim (7.3% of H) around a light-grey face
 *     (#F4F4F4). The face fades from white to grey over the first ~4.5% of H, so
 *     the rim melts into the face instead of ending in a hard line.
 *   - Big soft shadow around the capsule (tight contact shadow + wide ambient).
 *   - Selected tab: graphite pill (#202020), brighter inner glow at the two
 *     rounded ends (#323232 -> #202020), 1px darker edge (#151515) and its own
 *     soft drop shadow, sitting a little lower than centre.
 *   - Idle icon + label: near-black (#121212). Selected: white.
 *   - Tabs HUG their content (icon + label + side padding), like the reference,
 *     so the pill is exactly as wide as the active tab.
 *
 *  MOTION
 *   - The pill slides to the tapped tab on a lightly damped spring. Its leading
 *     edge moves faster than the trailing edge, so it stretches while travelling.
 *   - Icon pop on select, outline -> filled cross-fade, press-in squish,
 *     25 ms haptic on change, swipe the bar left / right to change tab.
 *
 *  FITS ANY SCREEN (Koma layout laws)
 *   - Root is BoxWithConstraints; every size derives from maxWidth/maxHeight.
 *   - No insets here — the caller positions the bar and owns the bottom inset.
 * =============================================================================
 */

// ----------------------------- tunables --------------------------------------

/** Idle icon + label colour. */
private val NavInk = Color(0xFF121212)

/** Selected icon + label colour (on the graphite pill). */
private val NavInkActive = Color.White

/** Thick outer rim of the capsule. */
private val NavRim = Color.White

/** Light-grey face inside the rim. */
private val NavFace = Color(0xFFF4F4F4)

/** The selected-tab pill: base, end glow and hairline edge. */
private val NavPill = Color(0xFF202020)
private val NavPillGlow = Color(0xFF323232)
private val NavPillEdge = Color(0xFF151515)

/** Capsule shadows: tight contact shadow + wide ambient shadow. */
private val NavShadowTightAmbient = Color.Black.copy(alpha = 0.10f)
private val NavShadowTightSpot = Color.Black.copy(alpha = 0.12f)
private val NavShadowSoftAmbient = Color.Black.copy(alpha = 0.06f)
private val NavShadowSoftSpot = Color.Black.copy(alpha = 0.10f)

/** Drop shadow under the graphite pill. */
private val NavPillShadowAmbient = Color.Black.copy(alpha = 0.18f)
private val NavPillShadowSpot = Color.Black.copy(alpha = 0.24f)

/**
 * true  = idle tabs also show the FILLED icon (matches the reference, where
 *         every icon is bold). false = idle tabs show the outline icon.
 */
private const val IdleIconsFilled = true

/** Left -> right order of the bar (fixed). Apps is intentionally not here. */
private val NavOrder = listOf(KomaTab.Home, KomaTab.Timer, KomaTab.Blocker)

// ------------------------------ public API -----------------------------------

@Composable
fun KomaTabCapsule(
    tabs: List<KomaTab>,
    activeTab: KomaTab,
    onTabSelected: (KomaTab) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
) {
    val context = LocalContext.current
    val density = LocalDensity.current

    // Always Home -> Timer -> Blocker. Anything else the caller passes is ignored.
    val orderedTabs = remember(tabs) { NavOrder.filter { it in tabs } }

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
        contentAlignment = Alignment.Center,
    ) {
        val m = telegramNavMetrics(maxWidth = maxWidth, maxHeight = maxHeight)

        TelegramCapsule(
            metrics = m,
            tabs = orderedTabs,
            activeTab = activeTab,
            showLabels = showLabels,
            onSelect = select,
        )
    }
}

// ------------------------------- sizing --------------------------------------

/**
 * Every size the bar needs. All values are fractions of [barHeight], taken from
 * the reference (bar height 110 px: rim 8, pill 81, icon 37, text 29, gap 12...).
 */
class TelegramNavMetrics(
    /** Total height of the capsule, rim included. */
    val barHeight: Dp,
    /** Thickness of the white rim. */
    val rim: Dp,
    /** Soft white -> grey fade just inside the rim. */
    val feather: Dp,
    /** Height of a tab slot = height of the graphite pill. */
    val slotHeight: Dp,
    /** Horizontal padding inside each tab (icon/label to pill edge). */
    val slotPadH: Dp,
    /** Gap between two neighbouring tabs. */
    val slotGap: Dp,
    /** Space from the capsule's outer edge to the first / last tab. */
    val sidePad: Dp,
    val iconSize: Dp,
    /** Gap between an icon and its label. */
    val labelGap: Dp,
    /** Label font size, as Dp (converted to sp at the call site). */
    val labelSize: Dp,
)

/** Bar metrics as fractions of the available space (Koma layout laws). */
fun telegramNavMetrics(maxWidth: Dp, maxHeight: Dp): TelegramNavMetrics {
    // Guard: a parent could (rarely) hand us unbounded space.
    val w = if (maxWidth == Dp.Infinity) 360.dp else maxWidth
    val h = if (maxHeight == Dp.Infinity) 800.dp else maxHeight

    // Three hugging tabs come out ~6.1 x bar height wide, so 14.5% of the
    // width keeps the whole bar inside ~90% of the screen.
    val bar = minOf(w * 0.145f, h * 0.10f).coerceIn(44.dp, 64.dp)

    return TelegramNavMetrics(
        barHeight = bar,
        rim = bar * 0.073f,
        feather = bar * 0.045f,
        slotHeight = bar * 0.736f,
        slotPadH = bar * 0.30f,
        slotGap = bar * 0.136f,
        sidePad = bar * 0.137f,
        iconSize = bar * 0.336f,
        labelGap = bar * 0.109f,
        labelSize = bar * 0.264f,
    )
}

// ------------------------------ capsule --------------------------------------

/** Left / right edge of a tab slot, measured inside the tab row. */
private class SlotBounds(val left: Float, val right: Float)

/**
 * The white capsule: shadows, rim, feathered face, the sliding graphite pill and
 * the row of tabs.
 */
@Composable
private fun TelegramCapsule(
    metrics: TelegramNavMetrics,
    tabs: List<KomaTab>,
    activeTab: KomaTab,
    showLabels: Boolean,
    onSelect: (KomaTab) -> Unit,
) {
    val density = LocalDensity.current
    val rimPx = with(density) { metrics.rim.toPx() }
    val featherPx = with(density) { metrics.feather.toPx() }
    val sidePadPx = with(density) { metrics.sidePad.toPx() }
    val pillHeightPx = with(density) { metrics.slotHeight.roundToPx() }
    val hairlinePx = with(density) { 0.75.dp }

    val activeIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    // Where each tab sits inside the row (filled in by the tabs themselves).
    val bounds = remember { mutableStateMapOf<Int, SlotBounds>() }
    val active = bounds[activeIndex]
    val targetLeft = active?.let { it.left + sidePadPx }
    val targetRight = active?.let { it.right + sidePadPx }

    // Pill edges, animated separately so the pill stretches while it travels.
    val pillLeft = remember { Animatable(0f) }
    val pillRight = remember { Animatable(0f) }
    var placed by remember { mutableStateOf(false) }
    LaunchedEffect(activeIndex, targetLeft, targetRight) {
        if (targetLeft == null || targetRight == null) return@LaunchedEffect
        if (!placed) {
            pillLeft.snapTo(targetLeft)
            pillRight.snapTo(targetRight)
            placed = true
            return@LaunchedEffect
        }
        val goingRight = targetLeft > pillLeft.value
        coroutineScope {
            // Leading edge is stiffer (arrives first), trailing edge catches up.
            launch {
                pillLeft.animateTo(
                    targetLeft,
                    spring(dampingRatio = 0.80f, stiffness = if (goingRight) 420f else 700f),
                )
            }
            launch {
                pillRight.animateTo(
                    targetRight,
                    spring(dampingRatio = 0.80f, stiffness = if (goingRight) 700f else 420f),
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .height(metrics.barHeight)
            // Wide ambient shadow first, tight contact shadow on top of it.
            .shadow(
                elevation = metrics.barHeight * 0.36f,
                shape = CircleShape,
                clip = false,
                ambientColor = NavShadowSoftAmbient,
                spotColor = NavShadowSoftSpot,
            )
            .shadow(
                elevation = metrics.barHeight * 0.045f,
                shape = CircleShape,
                clip = false,
                ambientColor = NavShadowTightAmbient,
                spotColor = NavShadowTightSpot,
            )
            .background(color = NavRim, shape = CircleShape)
            .drawBehind {
                // Grey face inside the rim...
                val faceW = size.width - rimPx * 2f
                val faceH = size.height - rimPx * 2f
                drawRoundRect(
                    color = NavFace,
                    topLeft = Offset(rimPx, rimPx),
                    size = Size(faceW, faceH),
                    cornerRadius = CornerRadius(faceH / 2f, faceH / 2f),
                )
                // ...with a soft white -> grey fade along its edge (concentric strokes).
                val steps = 5
                val step = featherPx / steps
                for (i in 0 until steps) {
                    val inset = rimPx + step * i + step / 2f
                    val w = size.width - inset * 2f
                    val h = size.height - inset * 2f
                    drawRoundRect(
                        color = lerp(NavRim, NavFace, (i + 0.5f) / steps),
                        topLeft = Offset(inset, inset),
                        size = Size(w, h),
                        cornerRadius = CornerRadius(h / 2f, h / 2f),
                        style = Stroke(width = step),
                    )
                }
            },
    ) {
        // ---- Graphite pill (behind the icons) --------------------------------
        Box(modifier = Modifier.matchParentSize()) {
            Box(
                modifier = Modifier
                    .layout { measurable, constraints ->
                        val l = pillLeft.value
                        val r = pillRight.value
                        val w = if (placed) (r - l).roundToInt().coerceAtLeast(0) else 0
                        val placeable = measurable.measure(Constraints.fixed(w, pillHeightPx))
                        layout(constraints.maxWidth, constraints.maxHeight) {
                            placeable.place(
                                l.roundToInt(),
                                (constraints.maxHeight - pillHeightPx) / 2,
                            )
                        }
                    }
                    .shadow(
                        elevation = metrics.barHeight * 0.075f,
                        shape = CircleShape,
                        clip = false,
                        ambientColor = NavPillShadowAmbient,
                        spotColor = NavPillShadowSpot,
                    )
                    .clip(CircleShape)
                    .background(NavPill)
                    .drawBehind {
                        // Brighter glow on the two rounded ends, fading to graphite.
                        val glow = (size.height * 0.75f / size.width).coerceAtMost(0.5f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to NavPillGlow,
                                glow to NavPill,
                                (1f - glow) to NavPill,
                                1f to NavPillGlow,
                                startX = 0f,
                                endX = size.width,
                            ),
                        )
                    }
                    .border(width = hairlinePx, color = NavPillEdge, shape = CircleShape),
            )
        }

        // ---- Tabs ------------------------------------------------------------
        // The side padding lives on a wrapper, so each tab reports its position
        // inside the row (without the inset) and the pill adds [sidePad] itself.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = metrics.sidePad),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(metrics.slotGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { index, tab ->
                    key(tab) {
                        TelegramNavItem(
                            tab = tab,
                            isActive = tab == activeTab,
                            metrics = metrics,
                            showLabel = showLabels,
                            onClick = { onSelect(tab) },
                            onPlaced = { left, right ->
                                val old = bounds[index]
                                if (old == null || old.left != left || old.right != right) {
                                    bounds[index] = SlotBounds(left, right)
                                }
                            },
                        )
                    }
                }
            }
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
    onPlaced: (left: Float, right: Float) -> Unit,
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

    // Idle icon -> filled icon cross-fade (the "fill" animation).
    val fill by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "navTabFill",
    )

    // Ink colour glides between near-black and white.
    val tint by animateColorAsState(
        targetValue = if (isActive) NavInkActive else NavInk,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "navTabTint",
    )

    // Tiny press-in feedback.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val press = animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "navTabPress",
    )

    val outlineRes = fluidTabIcon(tab)
    val filledRes = rememberFilledIcon(tab, outlineRes)
    val idleRes = if (IdleIconsFilled) filledRes else outlineRes
    val labelSp = with(LocalDensity.current) { metrics.labelSize.toSp() }

    Row(
        modifier = Modifier
            .height(metrics.slotHeight)
            // Report this tab's edges so the pill knows where to go.
            .onGloballyPositioned { coords ->
                val x = coords.positionInParent().x
                onPlaced(x, x + coords.size.width)
            }
            .selectable(
                selected = isActive,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = metrics.slotPadH),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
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
            if (filledRes == idleRes) {
                // Idle and selected icon are the same drawable: still pops on select.
                Icon(
                    painter = painterResource(filledRes),
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(metrics.iconSize),
                )
            } else {
                Icon(
                    painter = painterResource(idleRes),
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
            Spacer(modifier = Modifier.width(metrics.labelGap))
            Text(
                text = tabLabel(tab),
                color = tint,
                fontSize = labelSp,
                lineHeight = labelSp,
                // Reference uses the same bold-ish weight for idle and selected.
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

// ------------------------------- helpers -------------------------------------

private fun fluidTabIcon(tab: KomaTab): Int = when (tab) {
    KomaTab.Home -> R.drawable.ic_home
    KomaTab.Apps -> R.drawable.ic_apps // not shown in the bar any more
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
 * Looks up an optional filled drawable (ic_home_filled, ic_timer_filled,
 * ic_blocker_filled). Falls back to the outline icon if the project doesn't
 * have one, so nothing breaks at build or run time.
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
