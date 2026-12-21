package com.rajatxo.koma.ui.screens

import android.content.Context
import android.content.SharedPreferences
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

// ── Lutea playlist cover scroll-away constants (Mochy's CoverSoft) ──
private const val COVER_HEIGHT_FRACTION = 0.60f
private const val COVER_FOLLOW = 0.8f
private const val COVER_ZOOM = 0.22f
private const val COVER_FADE_FROM = 0.2f
private const val COVER_FADE_TO = 0.85f
private const val COVER_DIM = 0.22f
private const val DISSOLVE_RAMP_TO = 0.8f
private const val BLUR_MAX_RADIUS_PX = 30f
private const val BLUR_IN_TO = 0.55f
private val ZoomOrigin = TransformOrigin(0.5f, 0.35f)

// Blend gradient copied from Lutea's PlaylistCoverBackground: clear until 0.56,
// 78% background at 0.84, solid background at 1.0.
private const val BLEND_CLEAR_UNTIL = 0.56f
private const val BLEND_MID_AT = 0.84f
private const val BLEND_MID_ALPHA = 0.78f
private const val BLEND_JOIN_SLOPE = 1.5f
private const val BLEND_STEPS = 8

// Mochy-style top band: the cover is softly blurred under the header and fades
// more dark toward the status bar so the title + search capsule stay legible.
private const val TOP_BLUR_FRACTION = 0.46f
private const val TOP_BLUR_RADIUS_PX = 22f
private const val TOP_MASK_STEPS = 24

// Swipe between covers: a feathered curved wipe with a soft blur while pages move.
private const val SWIPE_FEATHER = 0.55f
private const val SWIPE_TRAIL = 0.25f
private const val SWIPE_CURVE_REACH = 0.6f
private const val SWIPE_FLAT_CURVE = 0.04f
private const val SWIPE_MEDIA_TRAVEL = 0.18f
private const val SWIPE_SETTLED = 0.001f
private const val SWIPE_HIDDEN = 0.999f
private const val SWIPE_MASK_STEPS = 9
private val SwipeBlur = 18.dp

private val TopScrimBrush: Brush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.58f),
    0.18f to Color.Black.copy(alpha = 0.26f),
    0.42f to Color.Black.copy(alpha = 0f),
    1f to Color.Black.copy(alpha = 0f),
)

/** Cubic Hermite (same as Lutea's blend). */
private fun hermite(t: Float, p0: Float, m0: Float, p1: Float, m1: Float): Float {
    val t2 = t * t
    val t3 = t2 * t
    return (2f * t3 - 3f * t2 + 1f) * p0 +
        (t3 - 2f * t2 + t) * m0 +
        (-2f * t3 + 3f * t2) * p1 +
        (t3 - t2) * m1
}

/** Cover -> black blend stops, copied from Lutea's blendStops. */
private fun blendStops(bg: Color): Array<Pair<Float, Color>> {
    val clear = bg.copy(alpha = 0f)
    val stops = ArrayList<Pair<Float, Color>>(2 + BLEND_STEPS * 2)
    stops.add(0f to clear)
    stops.add(BLEND_CLEAR_UNTIL to clear)

    val firstLen = BLEND_MID_AT - BLEND_CLEAR_UNTIL
    for (i in 1..BLEND_STEPS) {
        val t = i / BLEND_STEPS.toFloat()
        val a = hermite(t, 0f, 0f, BLEND_MID_ALPHA, BLEND_JOIN_SLOPE * firstLen)
        stops.add((BLEND_CLEAR_UNTIL + firstLen * t) to bg.copy(alpha = a.coerceIn(0f, 1f)))
    }

    val secondLen = 1f - BLEND_MID_AT
    for (i in 1..BLEND_STEPS) {
        val t = i / BLEND_STEPS.toFloat()
        val a = hermite(t, BLEND_MID_ALPHA, BLEND_JOIN_SLOPE * secondLen, 1f, 0f)
        stops.add((BLEND_MID_AT + secondLen * t) to bg.copy(alpha = a.coerceIn(0f, 1f)))
    }
    return stops.toTypedArray()
}

// Detox covers. Sunbath / Reading / Nature are temporary Pinterest references
// (replace with 3:4 portrait AI art later); Walk is a live Compose Canvas scene.
private data class DetoxActivity(
    val cover: Int?,
    val title: String,
    val duration: String,
)

private val DetoxActivities = listOf(
    DetoxActivity(R.drawable.detox_cover_sunbath, "Sunbath", "15m"),
    DetoxActivity(null, "Walk", "30m"),
    DetoxActivity(R.drawable.detox_cover_reading, "Reading", "30m"),
    DetoxActivity(R.drawable.detox_cover_nature, "Nature", "1h"),
)

// First run opens on the willow-tree walking cover; after that the pager
// resumes the last settled cover. The huge virtual count loops both ways.
private const val DetoxDefaultIndex = 1
private const val DetoxLastCoverKey = "detox_last_cover"
private const val DetoxPrefs = "koma_prefs"
private const val DetoxPageCount = 1_000_000
private fun detoxStartPage(index: Int): Int =
    (DetoxPageCount / 2 / DetoxActivities.size) * DetoxActivities.size + index

private fun smoothstep(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Detox tab page. The "Detox" title top-left and bottom nav are owned by HomeScreen.
 *
 * A full-bleed, swipeable cover carousel at the top (four test images for now).
 * Scrolling up rides the cover away and blurs it exactly like Lutea's playlist page;
 * the space below is ready for the blocker cards.
 */
@Composable
fun BlockerScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val screenH = maxHeight
        val density = LocalDensity.current
        val uiW = komaDesignWidth(maxWidth, maxHeight)
        // Mochy hero placement: full width from the very top (behind the status
        // bar), 60% of the screen height tall rather than a square.
        val coverH = screenH * COVER_HEIGHT_FRACTION
        val coverPx = with(density) { coverH.toPx() }.coerceAtLeast(1f)

        val listState = rememberLazyListState()
        val progress = remember(listState, coverPx) {
            derivedStateOf {
                val offset = listState.firstVisibleItemScrollOffset.toFloat()
                if (listState.firstVisibleItemIndex == 0) {
                    (offset / coverPx).coerceIn(0f, 1f)
                } else {
                    1f
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "cover") {
                DetoxCoverCarousel(
                    width = uiW,
                    height = coverH,
                    scrollProgress = { progress.value },
                )
            }
            // Blocker cards land here next; this spacer gives the cover room to scroll
            // away and blur for now.
            item(key = "content") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(screenH),
                )
            }
        }
    }
}

@Composable
private fun DetoxCoverCarousel(
    width: Dp,
    height: Dp,
    scrollProgress: () -> Float,
) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(DetoxPrefs, Context.MODE_PRIVATE)
    }
    val startPage = remember(prefs) {
        val saved = prefs.getInt(DetoxLastCoverKey, DetoxDefaultIndex)
            .coerceIn(0, DetoxActivities.size - 1)
        detoxStartPage(saved)
    }
    val pagerState = rememberPagerState(
        initialPage = startPage,
        pageCount = { DetoxPageCount },
    )
    LaunchedEffect(pagerState, prefs) {
        snapshotFlow { pagerState.settledPage }.collect { page ->
            prefs.edit()
                .putInt(DetoxLastCoverKey, page % DetoxActivities.size)
                .apply()
        }
    }
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Curved while the finger is dragging/flinging, flattening as it settles.
    val swipeCurve by animateFloatAsState(
        targetValue = if (pagerState.isScrollInProgress) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "detoxSwipeCurve",
    )
    // Recorded once so the top band can draw the same frame blurred without a
    // second pager; at rest the recording is still cheap (one blit).
    val coverLayer = rememberGraphicsLayer()
    val topMask = remember {
        Array(TOP_MASK_STEPS + 1) { i ->
            val t = i / TOP_MASK_STEPS.toFloat()
            val eased = t * t * (3f - 2f * t)
            t to Color.Black.copy(alpha = 1f - eased)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val p = scrollProgress().coerceIn(0f, 1f)
                translationY = p * size.height * -COVER_FOLLOW
                val zoom = 1f + p * COVER_ZOOM
                scaleX = zoom
                scaleY = zoom
                transformOrigin = ZoomOrigin
                alpha = 1f - smoothstep(COVER_FADE_FROM, COVER_FADE_TO, p)
                compositingStrategy =
                    if (p > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }
            .drawWithContent {
                drawContent()
                val p = scrollProgress().coerceIn(0f, 1f)
                if (p > 0f) {
                    drawRect(Color.Black.copy(alpha = COVER_DIM * p))
                    val clear = 0.1f + 0.45f * smoothstep(0f, DISSOLVE_RAMP_TO, p)
                    val top = size.height * (1f - clear)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black,
                            1f to Color.Transparent,
                            startY = top,
                            endY = size.height,
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, top),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - top),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (canBlur) {
                        Modifier.drawWithContent {
                            // Re-record as the pager moves so the blurred band tracks the visible page.
                            pagerState.currentPage
                            pagerState.currentPageOffsetFraction
                            coverLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(coverLayer)
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Blur the whole pager layer with scroll progress (same 0 -> 30px look as Lutea's cover).
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (canBlur) {
                            val p = scrollProgress().coerceIn(0f, 1f)
                            val amount = smoothstep(0f, BLUR_IN_TO, p)
                            val r = BLUR_MAX_RADIUS_PX * amount
                            if (r > 0.5f) {
                                renderEffect = RenderEffect.createBlurEffect(
                                    r, r, Shader.TileMode.CLAMP,
                                ).asComposeRenderEffect()
                            } else {
                                renderEffect = null
                            }
                        }
                    },
            ) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    DetoxCoverPage(
                        page = page,
                        pagerState = pagerState,
                        swipeCurve = { swipeCurve },
                        width = width,
                        height = height,
                    )
                }
            }
        }

        // Dark blurred band on top: a blurred copy of the cover under the header,
        // melted into the sharp art with a smoothstep mask (no visible edge).
        if (canBlur) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height * TOP_BLUR_FRACTION)
                    .graphicsLayer {
                        clip = true
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(*topMask),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer {
                            clip = true
                            renderEffect = RenderEffect.createBlurEffect(
                                TOP_BLUR_RADIUS_PX,
                                TOP_BLUR_RADIUS_PX,
                                Shader.TileMode.CLAMP,
                            ).asComposeRenderEffect()
                        }
                        .drawBehind { drawLayer(coverLayer) },
                )
            }
        }

        // Top scrim (status bar / Detox title legibility), same as Lutea.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind { drawRect(TopScrimBrush) },
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = height * 0.105f),
            horizontalArrangement = Arrangement.spacedBy(height * 0.018f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(DetoxActivities.size) { i ->
                val active = pagerState.currentPage % DetoxActivities.size == i
                Box(
                    Modifier
                        .size(if (active) height * 0.018f else height * 0.013f)
                        .background(
                            Color.White.copy(alpha = if (active) 0.95f else 0.42f),
                            CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun DetoxCoverPage(
    page: Int,
    pagerState: PagerState,
    swipeCurve: () -> Float,
    width: Dp,
    height: Dp,
) {
    val activity = DetoxActivities[page % DetoxActivities.size]
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val swipeBlurPx = with(LocalDensity.current) { SwipeBlur.toPx() }
    val pageLayer = rememberGraphicsLayer()
    val pageOffset = { (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                // Cancel the pager's own slide: pages stay pinned and wipe into each other.
                val d = pageOffset()
                translationX = -d * size.width
                alpha = if (abs(d) >= SWIPE_HIDDEN) 0f else 1f
            }
            .clipToBounds(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val a = abs(pageOffset())
                    if (a > SWIPE_SETTLED && a < SWIPE_HIDDEN) {
                        pageLayer.record { this@drawWithContent.drawContent() }
                    } else {
                        drawContent()
                    }
                },
        ) {
            val mediaModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = pageOffset().coerceIn(-1f, 1f)
                    val scale = 1f + 2f * SWIPE_MEDIA_TRAVEL * abs(d)
                    scaleX = scale
                    scaleY = scale
                    translationX = d * size.width * SWIPE_MEDIA_TRAVEL
                }
            val cover = activity.cover
            if (cover != null) {
                Image(
                    painter = painterResource(cover),
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = mediaModifier,
                )
            } else {
                WillowWalkScene(
                    modifier = mediaModifier,
                )
            }
            // Lutea's cover -> background blend: bottom of the art dissolves into pure black.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val brush = Brush.verticalGradient(*blendStops(Color.Black))
                        onDrawBehind { drawRect(brush) }
                    },
            )
            DetoxCoverOverlay(activity = activity, width = width, height = height)
        }

        // Masked, blurred copy drawn while this page is moving between settled positions.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val a = abs(pageOffset())
                    val moving = a > SWIPE_SETTLED && a < SWIPE_HIDDEN
                    alpha = if (moving) 1f else 0f
                    compositingStrategy = if (moving) {
                        CompositingStrategy.Offscreen
                    } else {
                        CompositingStrategy.Auto
                    }
                    if (moving && canBlur) {
                        val r = a * swipeBlurPx
                        renderEffect = if (r > 0.5f) {
                            RenderEffect.createBlurEffect(
                                r, r, Shader.TileMode.CLAMP,
                            ).asComposeRenderEffect()
                        } else {
                            null
                        }
                    } else {
                        renderEffect = null
                    }
                }
                .drawWithContent {
                    drawSwipeCopy(
                        pageLayer = pageLayer,
                        offset = pageOffset(),
                        curve = swipeCurve(),
                    )
                },
        )
    }
}

private const val WillowTau = 6.2831855f

private data class WillowStrandSpec(
    val anchorX: Float,
    val topY: Float,
    val length: Float,
    val sway: Float,
    val phase: Float,
    val leaves: Int,
    val tone: Int,
)

// Filled with normalized positions; deterministic so the grove never reshuffles.
private val WillowStrands = List(24) { i ->
    WillowStrandSpec(
        anchorX = 0.01f + (i / 23f) * 0.98f + 0.018f * sin(i * 2.4f),
        topY = 0.035f + 0.16f * (0.5f + 0.5f * sin(i * 1.9f + 0.3f)),
        length = 0.34f + 0.44f * (0.5f + 0.5f * sin(i * 2.7f + 1.1f)),
        sway = 0.010f + 0.012f * (0.5f + 0.5f * sin(i * 1.3f + 0.5f)),
        phase = i * 0.83f,
        leaves = 7 + (i % 4),
        tone = i % 3,
    )
}

/**
 * Hand-drawn willow grove for the Walk cover: slow branch sway, sun bloom,
 * drifting pollen and soft light shafts. Barely moving on purpose.
 */
@Composable
private fun WillowWalkScene(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences(SettingsPrefs, Context.MODE_PRIVATE)
    }
    var reduceMotion by remember(prefs) {
        mutableStateOf(prefs.getBoolean(ReduceMotionKey, false))
    }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
            if (key == ReduceMotionKey) {
                reduceMotion = sp.getBoolean(ReduceMotionKey, false)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    val infinite = rememberInfiniteTransition(label = "willowWalk")
    val windState by infinite.animateFloat(
        initialValue = 0f,
        targetValue = WillowTau,
        animationSpec = infiniteRepeatable(tween(22_000, easing = LinearEasing)),
        label = "willowWind",
    )
    val driftState by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(30_000, easing = LinearEasing)),
        label = "willowDrift",
    )
    val glowState by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14_000, easing = LinearEasing)),
        label = "willowGlow",
    )

    val wind = if (reduceMotion) 0.9f else windState
    val drift = if (reduceMotion) 0.3f else driftState
    val glow = if (reduceMotion) 0.5f else glowState

    Canvas(modifier.fillMaxSize()) {
        drawWillowWalk(wind, drift, glow)
    }
}

private fun DrawScope.drawWillowWalk(wind: Float, drift: Float, glow: Float) {
    val w = size.width
    val h = size.height
    val pulse = (sin(glow * WillowTau) + 1f) / 2f

    // Sky -> grove haze.
    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xFF8FD1C6),
            0.20f to Color(0xFF6AB3A0),
            0.44f to Color(0xFF32765C),
            0.72f to Color(0xFF163E2B),
            1f to Color(0xFF07160F),
        ),
    )

    // Soft sun bloom behind the canopy.
    val sunX = w * (0.74f + 0.018f * sin(wind * 0.5f))
    val sunY = h * 0.14f
    val sunRadius = w * 0.62f
    drawCircle(
        brush = Brush.radialGradient(
            0f to Color(0xFFFFF3C8).copy(alpha = 0.36f + 0.05f * pulse),
            0.32f to Color(0xFFFFE5A2).copy(alpha = 0.14f),
            1f to Color.Transparent,
            center = Offset(sunX, sunY),
            radius = sunRadius,
        ),
        radius = sunRadius,
        center = Offset(sunX, sunY),
    )

    // Slow light shafts through the leaves.
    val shaftShift = w * 0.024f * sin(wind * 0.7f)
    for (i in 0..2) {
        val topX = w * (0.58f + i * 0.12f) + shaftShift
        val bottomX = w * (0.20f + i * 0.17f) + shaftShift * 0.4f
        val shaft = Path().apply {
            moveTo(topX, -h * 0.04f)
            lineTo(topX + w * 0.045f, -h * 0.04f)
            lineTo(bottomX + w * 0.16f, h * 0.96f)
            lineTo(bottomX, h * 0.96f)
            close()
        }
        drawPath(
            path = shaft,
            brush = Brush.verticalGradient(
                0f to Color(0xFFFFF2CC).copy(alpha = 0.11f),
                0.55f to Color(0xFFFFEFC0).copy(alpha = 0.035f),
                1f to Color.Transparent,
            ),
        )
    }

    fun canopy(
        cx: Float,
        cy: Float,
        rx: Float,
        ry: Float,
        alpha: Float,
        color: Color,
    ) {
        drawOval(
            brush = Brush.radialGradient(
                0f to color.copy(alpha = alpha),
                0.68f to color.copy(alpha = alpha * 0.78f),
                1f to Color.Transparent,
                center = Offset(cx, cy),
                radius = max(rx, ry),
            ),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
        )
    }

    // Layered distant canopy clumps.
    val canopySway = w * 0.008f * sin(wind)
    canopy(w * 0.05f + canopySway, h * 0.06f, w * 0.50f, h * 0.26f, 0.80f, Color(0xFF2B6036))
    canopy(w * 0.48f + canopySway * 0.6f, h * 0.02f, w * 0.46f, h * 0.25f, 0.68f, Color(0xFF35743E))
    canopy(w * 0.96f - canopySway * 0.7f, h * 0.16f, w * 0.44f, h * 0.30f, 0.76f, Color(0xFF285B35))
    canopy(w * 0.08f + canopySway * 1.2f, h * 0.38f, w * 0.36f, h * 0.28f, 0.62f, Color(0xFF2E6537))
    canopy(w * 0.92f - canopySway, h * 0.44f, w * 0.38f, h * 0.32f, 0.68f, Color(0xFF1F4D2D))

    // Trunk and reaching limbs.
    val trunk = Path().apply {
        moveTo(w * 0.76f, h * 1.02f)
        cubicTo(w * 0.72f, h * 0.82f, w * 0.67f, h * 0.64f, w * 0.63f, h * 0.47f)
        cubicTo(w * 0.60f, h * 0.34f, w * 0.54f, h * 0.24f, w * 0.43f, h * 0.17f)
        lineTo(w * 0.46f, h * 0.13f)
        cubicTo(w * 0.59f, h * 0.19f, w * 0.67f, h * 0.31f, w * 0.70f, h * 0.46f)
        cubicTo(w * 0.74f, h * 0.64f, w * 0.81f, h * 0.82f, w * 0.86f, h * 1.02f)
        close()
    }
    drawPath(
        path = trunk,
        brush = Brush.linearGradient(
            0f to Color(0xFF3B5433),
            0.55f to Color(0xFF223923),
            1f to Color(0xFF0D1F15),
            start = Offset(w * 0.46f, h * 0.14f),
            end = Offset(w * 0.78f, h),
        ),
    )

    val limbSway = w * 0.007f * sin(wind + 0.4f)
    fun limb(build: Path.() -> Unit, width: Float) {
        val path = Path().apply(build)
        drawPath(
            path = path,
            color = Color(0xFF1B3321),
            style = Stroke(width = width, cap = StrokeCap.Round),
        )
    }
    limb({
        moveTo(w * 0.46f, h * 0.15f)
        cubicTo(w * 0.34f, h * 0.08f, w * 0.16f, h * 0.13f, -w * 0.03f + limbSway, h * 0.31f)
    }, w * 0.026f)
    limb({
        moveTo(w * 0.47f, h * 0.15f)
        cubicTo(w * 0.61f, h * 0.08f, w * 0.74f, h * 0.10f, w * 0.89f + limbSway, h * 0.22f)
    }, w * 0.023f)
    limb({
        moveTo(w * 0.64f, h * 0.43f)
        cubicTo(w * 0.74f, h * 0.38f, w * 0.88f, h * 0.40f, w * 1.02f + limbSway, h * 0.49f)
    }, w * 0.020f)
    limb({
        moveTo(w * 0.44f, h * 0.16f)
        cubicTo(w * 0.44f, h * 0.10f, w * 0.49f, h * 0.05f, w * 0.55f + limbSway, h * 0.01f)
    }, w * 0.017f)

    // Drooping strands with tiny leaves, swaying on slow, out-of-phase clocks.
    val strandPath = Path()
    for (strand in WillowStrands) {
        val anchorX = w * strand.anchorX
        val topY = h * strand.topY
        val sway = w * strand.sway *
            (sin(wind + strand.phase) + 0.30f * sin(wind * 1.8f + strand.phase * 1.4f))
        val length = h * strand.length
        val tipX = anchorX + sway
        val tipY = topY + length
        val c1x = anchorX + sway * 0.15f
        val c1y = topY + length * 0.34f
        val c2x = anchorX + sway * 0.62f
        val c2y = topY + length * 0.72f

        val stemColor = when (strand.tone) {
            0 -> Color(0xFF27542E)
            1 -> Color(0xFF3E773A)
            else -> Color(0xFF6B9E4D)
        }
        val leafColor = when (strand.tone) {
            0 -> Color(0xFF2E6536)
            1 -> Color(0xFF4D8E43)
            else -> Color(0xFF8BBE5F)
        }
        val alpha = when (strand.tone) {
            0 -> 0.56f
            1 -> 0.74f
            else -> 0.84f
        }

        strandPath.reset()
        strandPath.moveTo(anchorX, topY)
        strandPath.cubicTo(c1x, c1y, c2x, c2y, tipX, tipY)
        drawPath(
            path = strandPath,
            color = stemColor.copy(alpha = alpha),
            style = Stroke(
                width = w * if (strand.tone == 0) 0.006f else 0.005f,
                cap = StrokeCap.Round,
            ),
        )

        for (j in 1..strand.leaves) {
            val t = j / (strand.leaves + 0.5f)
            val u = 1f - t
            val px = u * u * u * anchorX + 3f * u * u * t * c1x +
                3f * u * t * t * c2x + t * t * t * tipX
            val py = u * u * u * topY + 3f * u * u * t * c1y +
                3f * u * t * t * c2y + t * t * t * tipY
            val tx = 3f * u * u * (c1x - anchorX) + 6f * u * t * (c2x - c1x) +
                3f * t * t * (tipX - c2x)
            val ty = 3f * u * u * (c1y - topY) + 6f * u * t * (c2y - c1y) +
                3f * t * t * (tipY - c2y)
            val tangent = atan2(ty, tx)
            val side = if (j % 2 == 0) 0.62f else -0.62f
            val flutter = 0.20f * sin(wind * 1.4f + strand.phase + j * 0.7f)
            val angle = tangent + side + flutter
            val leafLength = w * (0.026f + 0.006f * (j % 3)) *
                (1f + 0.07f * sin(wind * 2f + strand.phase + j))
            val lx = px + cos(angle) * leafLength
            val ly = py + sin(angle) * leafLength
            val leafAlpha = alpha * (0.72f + 0.22f * sin(wind * 1.5f + j + strand.phase))
            drawLine(
                color = leafColor.copy(alpha = leafAlpha.coerceIn(0.25f, 1f)),
                start = Offset(px, py),
                end = Offset(lx, ly),
                strokeWidth = w * 0.0075f,
                cap = StrokeCap.Round,
            )
        }
    }

    // Soft vignette to pull the eye toward the grove and keep the type readable.
    drawRect(
        brush = Brush.radialGradient(
            0f to Color.Transparent,
            0.66f to Color.Transparent,
            1f to Color(0xFF03100A).copy(alpha = 0.55f),
            center = Offset(w * 0.58f, h * 0.32f),
            radius = w * 1.05f,
        ),
    )

    // Slow golden pollen motes.
    for (i in 0 until 14) {
        val phase = (drift + i * 0.137f + 0.11f * sin(wind + i * 1.7f)) % 1f
        val x = w * ((i * 0.193f + 0.07f) % 1f) + w * 0.02f * sin(wind * 0.8f + i * 2.1f)
        val y = h * (0.94f - phase * 0.78f)
        val r = w * (0.006f + 0.004f * (i % 3))
        val alpha = 0.07f + 0.13f * ((sin(wind * 1.6f + i * 1.9f) + 1f) / 2f)
        drawCircle(
            color = Color(0xFFFFF1C9).copy(alpha = alpha),
            radius = r,
            center = Offset(x, y),
        )
    }
}

/** Opal-style card text: title, timer and Start button centered low in the art. */
@Composable
private fun DetoxCoverOverlay(
    activity: DetoxActivity,
    width: Dp,
    height: Dp,
) {
    val density = LocalDensity.current
    val titleSize = with(density) { (width * 0.068f).toSp() }
    val timerSize = with(density) { (width * 0.042f).toSp() }
    val startSize = with(density) { (width * 0.044f).toSp() }
    val titleShadow = with(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.74f),
            offset = Offset(0f, 2.dp.toPx()),
            blurRadius = 7.dp.toPx(),
        )
    }
    val timerShadow = with(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.72f),
            offset = Offset(0f, 1.5.dp.toPx()),
            blurRadius = 5.dp.toPx(),
        )
    }
    val cream = KomaColors.Cream

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                // Protect the type on bright covers; the art already fades to black lower down.
                drawRect(
                    brush = Brush.verticalGradient(
                        0.46f to Color.Transparent,
                        0.60f to Color.Black.copy(alpha = 0.26f),
                        0.78f to Color.Black.copy(alpha = 0.32f),
                        0.92f to Color.Black.copy(alpha = 0.16f),
                        1f to Color.Transparent,
                    ),
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = height * 0.555f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = activity.title,
                color = cream,
                fontFamily = CalSansFamily,
                fontSize = titleSize,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(shadow = titleShadow),
                maxLines = 1,
            )
            Spacer(Modifier.height(height * 0.024f))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(width * 0.018f),
            ) {
                DetoxTimerGlyph(
                    size = width * 0.046f,
                    tint = cream.copy(alpha = 0.90f),
                )
                Text(
                    text = activity.duration,
                    color = cream.copy(alpha = 0.90f),
                    fontFamily = CalSansFamily,
                    fontSize = timerSize,
                    fontWeight = FontWeight.Normal,
                    style = TextStyle(shadow = timerShadow),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(height * 0.045f))
            Row(
                modifier = Modifier
                    .height(width * 0.112f)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.20f))
                    .padding(horizontal = width * 0.042f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(width * 0.022f),
            ) {
                Box(
                    modifier = Modifier
                        .size(width * 0.060f)
                        .clip(CircleShape)
                        .background(cream),
                    contentAlignment = Alignment.Center,
                ) {
                    DetoxPlayGlyph(
                        size = width * 0.030f,
                        tint = Color(0xFF161616),
                    )
                }
                Text(
                    text = "Start",
                    color = cream,
                    fontFamily = CalSansFamily,
                    fontSize = startSize,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(shadow = timerShadow),
                    maxLines = 1,
                )
            }
        }
    }
}

/** Small stopwatch glyph for the card timer (drawn in code, no drawable). */
@Composable
private fun DetoxTimerGlyph(size: Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.09f
        val c = Offset(w * 0.50f, h * 0.57f)
        val r = w * 0.33f
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = stroke))
        drawLine(tint, Offset(w * 0.40f, h * 0.08f), Offset(w * 0.60f, h * 0.08f), stroke, StrokeCap.Round)
        drawLine(tint, Offset(w * 0.50f, h * 0.08f), Offset(w * 0.50f, c.y - r), stroke, StrokeCap.Round)
        drawLine(tint, c, Offset(c.x, c.y - r * 0.55f), stroke, StrokeCap.Round)
        drawLine(tint, c, Offset(c.x + r * 0.42f, c.y + r * 0.22f), stroke, StrokeCap.Round)
    }
}

/** Play triangle inside the Start pill's circle. */
@Composable
private fun DetoxPlayGlyph(size: Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.24f, h * 0.12f)
            lineTo(w * 0.88f, h * 0.50f)
            lineTo(w * 0.24f, h * 0.88f)
            close()
        }
        drawPath(path = path, color = tint)
    }
}

/** Draws the recorded page clipped to the wipe side and feathered by its curved edge. */
private fun DrawScope.drawSwipeCopy(
    pageLayer: GraphicsLayer,
    offset: Float,
    curve: Float,
) {
    val a = abs(offset)
    if (a <= SWIPE_SETTLED || a >= SWIPE_HIDDEN) return
    val w = size.width
    val h = size.height
    val feather = w * SWIPE_FEATHER
    val progress = if (offset > 0f) 1f - offset else -offset
    val reach = w * SWIPE_CURVE_REACH / curve.coerceIn(SWIPE_FLAT_CURVE, 1f)
    val cx = w + reach
    val cy = h / 2f
    val from = reach - feather
    val to = hypot(cx, cy)
    val r = from + (to - from) * progress
    val incoming = offset > 0f
    val inner: Float
    val outer: Float
    if (incoming) {
        inner = r
        outer = r + feather
    } else {
        inner = r - feather * SWIPE_TRAIL
        outer = inner + feather
    }
    val halfH = h / 2f
    fun fullyCovered(radius: Float): Float =
        if (radius > halfH) min(w, cx - sqrt(radius * radius - halfH * halfH)) else w

    val left: Float
    val right: Float
    val maskLeft: Float
    val maskRight: Float
    if (incoming) {
        left = (cx - outer).coerceAtLeast(0f)
        right = w
        maskLeft = left
        maskRight = fullyCovered(inner)
    } else {
        left = 0f
        right = fullyCovered(inner)
        maskLeft = (cx - outer).coerceAtLeast(0f)
        maskRight = right
    }
    if (right <= left) return
    clipRect(left, 0f, right, h) {
        drawLayer(pageLayer)
    }
    if (maskRight > maskLeft) {
        val start = (inner / outer).coerceIn(0f, 0.999f)
        val stops = Array(SWIPE_MASK_STEPS) { i ->
            val t = i / (SWIPE_MASK_STEPS - 1f)
            val eased = t * t * (3f - 2f * t)
            val alpha = if (incoming) eased else 1f - eased
            (start + (1f - start) * t) to Color.Black.copy(alpha = alpha)
        }
        drawRect(
            brush = Brush.radialGradient(
                *stops,
                center = Offset(cx, cy),
                radius = outer,
            ),
            topLeft = Offset(maskLeft, 0f),
            size = Size(maskRight - maskLeft, h),
            blendMode = BlendMode.DstOut,
        )
    }
}
