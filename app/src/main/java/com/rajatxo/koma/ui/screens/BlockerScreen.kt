package com.rajatxo.koma.ui.screens

import android.content.Context
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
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

// Lutea-style fixed top frost: appears once the Start pill climbs to the title
// row, then blurs anything scrolling behind the header.
private val TopBlurRadius = 16.dp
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

// Detox covers. These are temporary Pinterest references; AI artwork can
// replace them with the same 3:4 portrait ratio and filenames.
private data class DetoxActivity(
    val cover: Int,
    val title: String,
    val duration: String,
)

private val DetoxActivities = listOf(
    DetoxActivity(R.drawable.detox_cover_sunbath, "Sunbath", "15m"),
    DetoxActivity(R.drawable.detox_cover_walk, "Walk", "30m"),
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
        val context = LocalContext.current
        val screenH = maxHeight
        val density = LocalDensity.current
        val uiW = komaDesignWidth(maxWidth, maxHeight)
        // Mochy hero placement: full width from the very top (behind the status
        // bar), 60% of the screen height tall rather than a square.
        val coverH = screenH * COVER_HEIGHT_FRACTION
        val coverPx = with(density) { coverH.toPx() }.coerceAtLeast(1f)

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
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val topBand = statusBarTop + uiW * 0.30f
        val topBlurPx = with(density) { TopBlurRadius.toPx() }
        val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        // Scroll point where the Start pill climbs to the fixed Detox title row.
        val startReachTitleP = remember(coverPx, uiW, screenH, statusBarTop, density) {
            val titleCenterPx = with(density) {
                statusBarTop.toPx() +
                    (screenH * 0.012f).toPx() +
                    (uiW * 0.085f * 0.55f).toPx()
            }
            val startCenterPx = coverPx * (0.555f + 0.024f + 0.045f) +
                with(density) {
                    (uiW * (0.068f * 1.2f + 0.046f + 0.056f)).toPx()
                }
            ((startCenterPx - titleCenterPx) / (1.8f * coverPx)).coerceIn(0.08f, 0.9f)
        }
        val topBlurAlpha = remember(progress, startReachTitleP) {
            derivedStateOf {
                val p = progress.value
                if (p <= 0f) {
                    0f
                } else {
                    smoothstep(startReachTitleP * 0.55f, startReachTitleP, p)
                }
            }
        }
        val topBlurActive by remember(progress) {
            derivedStateOf { progress.value > 0.001f }
        }
        val topMask = remember {
            Array(TOP_MASK_STEPS + 1) { i ->
                val t = i / TOP_MASK_STEPS.toFloat()
                val eased = t * t * (3f - 2f * t)
                t to Color.Black.copy(alpha = 1f - eased)
            }
        }
        val pageLayer = rememberGraphicsLayer()

        Box(Modifier.fillMaxSize()) {
            // Capture the live page so the fixed top frost can blur whatever
            // is scrolling behind the header, not just the cover image.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val p = progress.value
                        if (topBlurActive && p > 0f) {
                            // Observe scroll + pager so the captured page tracks every frame.
                            pagerState.currentPage
                            pagerState.currentPageOffsetFraction
                            pageLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(pageLayer)
                        } else {
                            drawContent()
                        }
                    },
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item(key = "cover") {
                        DetoxCoverCarousel(
                            pagerState = pagerState,
                            width = uiW,
                            height = coverH,
                            scrollProgress = { progress.value },
                        )
                    }
                    // Dots, heading and every option live in one block so fixed
                    // spacings hold together as the block scrolls.
                    item(key = "content") {
                        Column(
                            modifier = Modifier.offset(y = -(coverH * 0.165f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(
                                    coverH * 0.018f,
                                    Alignment.CenterHorizontally,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                repeat(DetoxActivities.size) { i ->
                                    val active =
                                        pagerState.currentPage % DetoxActivities.size == i
                                    Box(
                                        Modifier
                                            .size(
                                                if (active) coverH * 0.018f else coverH * 0.013f,
                                            )
                                            .background(
                                                Color.White.copy(
                                                    alpha = if (active) 0.95f else 0.42f,
                                                ),
                                                CircleShape,
                                            ),
                                    )
                                }
                            }
                            Spacer(Modifier.height(coverH * 0.072f))
                            Text(
                                text = "Group Blocking",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = uiW * 0.065f),
                                color = KomaColors.Cream,
                                fontFamily = CalSansFamily,
                                fontSize = with(LocalDensity.current) {
                                    (uiW * 0.055f).toSp()
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(uiW * 0.035f))
                            DetoxGroupsSection(width = uiW)
                            // More Detox options (blocker, notification summary, mindful launch)
                            // can follow in this same block.
                        }
                    }
                    // Tail space so the whole cover can scroll off screen.
                    item(key = "scroll_tail") {
                        Spacer(Modifier.height(screenH * 0.85f))
                    }
                }
            }

            if (canBlur && topBlurActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topBand)
                        .graphicsLayer {
                            alpha = topBlurAlpha.value
                            clip = true
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(Color.Black.copy(alpha = 0.14f))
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
                                    topBlurPx,
                                    topBlurPx,
                                    Shader.TileMode.CLAMP,
                                ).asComposeRenderEffect()
                            }
                            .drawBehind { drawLayer(pageLayer) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetoxCoverCarousel(
    pagerState: PagerState,
    width: Dp,
    height: Dp,
    scrollProgress: () -> Float,
) {
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    // Curved while the finger is dragging/flinging, flattening as it settles.
    val swipeCurve by animateFloatAsState(
        targetValue = if (pagerState.isScrollInProgress) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "detoxSwipeCurve",
    )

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

        // Top scrim (status bar / Detox title legibility), same as Lutea.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind { drawRect(TopScrimBrush) },
        )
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
            Image(
                painter = painterResource(activity.cover),
                contentDescription = activity.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val d = pageOffset().coerceIn(-1f, 1f)
                        val scale = 1f + 2f * SWIPE_MEDIA_TRAVEL * abs(d)
                        scaleX = scale
                        scaleY = scale
                        translationX = d * size.width * SWIPE_MEDIA_TRAVEL
                    },
            )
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
            color = Color.Black.copy(alpha = 0.42f),
            offset = Offset(0f, 1.5.dp.toPx()),
            blurRadius = 3.5.dp.toPx(),
        )
    }
    val timerShadow = with(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.40f),
            offset = Offset(0f, 1.dp.toPx()),
            blurRadius = 2.5.dp.toPx(),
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
