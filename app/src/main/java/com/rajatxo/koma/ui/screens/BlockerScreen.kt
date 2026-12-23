package com.rajatxo.koma.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

// ── Lutea playlist cover scroll-away constants (Mochy's CoverSoft) ──
private const val COVER_HEIGHT_FRACTION = 0.60f
private const val COVER_ZOOM = 0.22f
private const val COVER_FADE_FROM = 0.2f
private const val COVER_FADE_TO = 0.85f
private const val COVER_DIM = 0.22f
private const val DISSOLVE_RAMP_TO = 0.8f
private const val BLUR_MAX_RADIUS_PX = 30f
private const val BLUR_IN_TO = 0.55f
// Zoom pivots on the Start pill, so the gap between it and the dots never changes.
private val ZoomOrigin = TransformOrigin(0.5f, 0.75f)

// Blend gradient copied from Lutea's PlaylistCoverBackground: clear until 0.56,
// 78% background at 0.84, solid background at 1.0.
private const val BLEND_CLEAR_UNTIL = 0.56f
private const val BLEND_MID_AT = 0.84f
private const val BLEND_MID_ALPHA = 0.78f
private const val BLEND_JOIN_SLOPE = 1.5f
private const val BLEND_STEPS = 8

// Fixed top blur fade: everything scrolling under the header gets blurred.
private val TopBlurRadius = 20.dp
private const val TOP_FADE_FROM = 0.12f
private const val TOP_FADE_TO = 0.40f
private const val TOP_MASK_SOLID = 0.45f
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

private val TopTintBrush: Brush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.55f),
    1f to Color.Black.copy(alpha = 0.10f),
)

/** Where the in-list "Group Blocking" heading is right now, in root pixels. */
private class HeadingTrack(
    val left: () -> Float,
    val centerY: () -> Float,
    val takeoverY: () -> Float,
    val textSizePx: Float,
)

/** Links this page to the title that HomeScreen draws above it. */
private object DetoxHeader {
    /** Left edge and vertical centre of HomeScreen's title. */
    var title by mutableStateOf(Offset.Unspecified)
    var heading by mutableStateOf<HeadingTrack?>(null)
    var limits by mutableStateOf<HeadingTrack?>(null)
    var social by mutableStateOf<HeadingTrack?>(null)
    var porn by mutableStateOf<HeadingTrack?>(null)

    /** 0 = "Detox", 1 = "Group Blocking" has fully taken its place. */
    fun morph(): Float {
        val anchor = title
        val track = heading
        if (anchor == Offset.Unspecified || track == null) return 0f
        return smoothstep(track.takeoverY(), anchor.y, track.centerY())
    }

    /** 0 = "Group Blocking", 1 = "Mindful Launch" has fully taken its place. */
    fun morphLimits(): Float {
        val anchor = title
        val track = limits
        if (anchor == Offset.Unspecified || track == null) return 0f
        return smoothstep(track.takeoverY(), anchor.y, track.centerY())
    }

    /** 0 = "Mindful Launch", 1 = "Social media blocker" has fully taken its place. */
    fun morphSocial(): Float {
        val anchor = title
        val track = social
        if (anchor == Offset.Unspecified || track == null) return 0f
        return smoothstep(track.takeoverY(), anchor.y, track.centerY())
    }

    /** 0 = "Social media blocker", 1 = "Porn blocker" has fully taken its place. */
    fun morphPorn(): Float {
        val anchor = title
        val track = porn
        if (anchor == Offset.Unspecified || track == null) return 0f
        return smoothstep(track.takeoverY(), anchor.y, track.centerY())
    }
}

/**
 * Use this in HomeScreen in place of the "Detox" Text. As the "Group Blocking"
 * heading scrolls up, "Detox" lifts away and the heading grows into its place.
 */
@Composable
fun DetoxMorphTitle(
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    color: Color = KomaColors.Cream,
    fontWeight: FontWeight = FontWeight.SemiBold,
) {
    val density = LocalDensity.current
    val titlePx = with(density) { fontSize.toPx() }
    val exitBlurPx = with(density) { 10.dp.toPx() }
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = modifier.onGloballyPositioned {
            val position = it.positionInRoot()
            DetoxHeader.title = Offset(position.x, position.y + it.size.height / 2f)
        },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = "Detox",
            modifier = Modifier.graphicsLayer {
                val t = DetoxHeader.morph()
                alpha = 1f - smoothstep(0f, 0.6f, t)
                translationY = -t * size.height * 0.6f
                renderEffect = if (canBlur && t > 0f && t < 1f) {
                    RenderEffect.createBlurEffect(
                        t * exitBlurPx, t * exitBlurPx, Shader.TileMode.DECAL,
                    ).asComposeRenderEffect()
                } else {
                    null
                }
            },
            color = color,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
        )
        Text(
            text = "Group Blocking",
            modifier = Modifier.graphicsLayer {
                val t = DetoxHeader.morph()
                val out = DetoxHeader.morphLimits()
                val track = DetoxHeader.heading
                alpha = (if (t > 0f) 1f else 0f) * (1f - smoothstep(0f, 0.6f, out))
                if (t > 0f && track != null) {
                    // Starts exactly over the in-list heading, ends as the title.
                    val from = track.textSizePx / titlePx
                    scaleX = from * (1f + 0.2f * t)
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    translationX = (track.left() - DetoxHeader.title.x) * (1f - t)
                    translationY = (track.centerY() - DetoxHeader.title.y).coerceAtLeast(0f) -
                        out * size.height * 0.6f
                }
                renderEffect = if (canBlur && out > 0f && out < 1f) {
                    RenderEffect.createBlurEffect(
                        out * exitBlurPx, out * exitBlurPx, Shader.TileMode.DECAL,
                    ).asComposeRenderEffect()
                } else {
                    null
                }
            },
            color = color,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
        )
        Text(
            text = "Mindful Launch",
            modifier = Modifier.graphicsLayer {
                val t = DetoxHeader.morphLimits()
                val out = DetoxHeader.morphSocial()
                val track = DetoxHeader.limits
                alpha = (if (t > 0f) 1f else 0f) * (1f - smoothstep(0f, 0.6f, out))
                if (t > 0f && track != null) {
                    // Starts exactly over the in-list heading, ends as the title.
                    val from = track.textSizePx / titlePx
                    scaleX = from * (1f + 0.2f * t)
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    translationX = (track.left() - DetoxHeader.title.x) * (1f - t)
                    translationY = (track.centerY() - DetoxHeader.title.y).coerceAtLeast(0f) -
                        out * size.height * 0.6f
                }
                renderEffect = if (canBlur && out > 0f && out < 1f) {
                    RenderEffect.createBlurEffect(
                        out * exitBlurPx, out * exitBlurPx, Shader.TileMode.DECAL,
                    ).asComposeRenderEffect()
                } else {
                    null
                }
            },
            color = color,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
        )
        Text(
            text = "Social media blocker",
            modifier = Modifier.graphicsLayer {
                val t = DetoxHeader.morphSocial()
                val out = DetoxHeader.morphPorn()
                val track = DetoxHeader.social
                alpha = (if (t > 0f) 1f else 0f) * (1f - smoothstep(0f, 0.6f, out))
                if (t > 0f && track != null) {
                    // Starts exactly over the in-list heading, ends as the title.
                    val from = track.textSizePx / titlePx
                    scaleX = from * (1f + 0.2f * t)
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    translationX = (track.left() - DetoxHeader.title.x) * (1f - t)
                    translationY = (track.centerY() - DetoxHeader.title.y).coerceAtLeast(0f) -
                        out * size.height * 0.6f
                }
                renderEffect = if (canBlur && out > 0f && out < 1f) {
                    RenderEffect.createBlurEffect(
                        out * exitBlurPx, out * exitBlurPx, Shader.TileMode.DECAL,
                    ).asComposeRenderEffect()
                } else {
                    null
                }
            },
            color = color,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
        )
        Text(
            text = "Porn blocker",
            modifier = Modifier.graphicsLayer {
                val t = DetoxHeader.morphPorn()
                val track = DetoxHeader.porn
                alpha = if (t > 0f) 1f else 0f
                if (t > 0f && track != null) {
                    // Starts exactly over the in-list heading, ends as the title.
                    val from = track.textSizePx / titlePx
                    scaleX = from * (1f + 0.2f * t)
                    scaleY = scaleX
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    translationX = (track.left() - DetoxHeader.title.x) * (1f - t)
                    translationY = (track.centerY() - DetoxHeader.title.y).coerceAtLeast(0f)
                }
            },
            color = color,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
        )
    }
}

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

// Decoded cover art, warmed during the splash so the carousel opens instantly.
private val DetoxCoverCache = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()

internal fun warmDetoxCovers(context: Context) {
    val res = context.applicationContext.resources
    DetoxActivities.forEach { activity ->
        if (!DetoxCoverCache.containsKey(activity.cover)) {
            runCatching {
                BitmapFactory.decodeResource(res, activity.cover)?.let {
                    DetoxCoverCache[activity.cover] = it.asImageBitmap()
                }
            }
        }
    }
}

@Composable
private fun rememberDetoxCover(id: Int): ImageBitmap? {
    val context = LocalContext.current
    val bitmap by produceState(initialValue = DetoxCoverCache[id], key1 = id) {
        if (value == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    BitmapFactory.decodeResource(context.resources, id)?.asImageBitmap()
                }.getOrNull()
            }
            if (loaded != null) DetoxCoverCache[id] = loaded
            value = loaded
        }
    }
    return bitmap
}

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
 * Detox tab page. HomeScreen owns the header row and bottom nav; its title slot
 * should call [DetoxMorphTitle].
 *
 * A full-bleed, swipeable cover carousel at the top (four test images for now).
 * Scrolling up moves the cover together with the cards below it while it blurs
 * and fades, and a fixed blur fade covers whatever passes under the header.
 */
@Composable
fun BlockerScreen(modifier: Modifier = Modifier) {
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.positionInRoot() },
    ) {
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
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomBand = navBottom + uiW * 0.25f
        val topBlurPx = with(density) { TopBlurRadius.toPx() }
        val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val topBlurActive by remember(progress) {
            derivedStateOf { progress.value > 0.001f }
        }
        val topMask = remember {
            Array(TOP_MASK_STEPS + 1) { i ->
                val t = i / TOP_MASK_STEPS.toFloat()
                t to Color.Black.copy(alpha = 1f - smoothstep(TOP_MASK_SOLID, 1f, t))
            }
        }
        val bottomMask = remember {
            Array(TOP_MASK_STEPS + 1) { i ->
                val t = i / TOP_MASK_STEPS.toFloat()
                t to Color.Black.copy(alpha = smoothstep(0f, 0.34f, t))
            }
        }

        // Follow the in-list headings so the header title can take over from them.
        var groupCenter by remember { mutableStateOf(Float.POSITIVE_INFINITY) }
        var limitsCenter by remember { mutableStateOf(Float.POSITIVE_INFINITY) }
        var socialCenter by remember { mutableStateOf(Float.POSITIVE_INFINITY) }
        var pornCenter by remember { mutableStateOf(Float.POSITIVE_INFINITY) }
        val contentLift = coverH * 0.165f
        val dotsRowHeight = coverH * 0.018f
        val headingGap = coverH * 0.072f
        val headingStart = uiW * 0.065f
        val headingSize = uiW * 0.055f
        DisposableEffect(density, uiW, topBand) {
            val startPx = with(density) { headingStart.toPx() }
            val bandPx = with(density) { topBand.toPx() }
            val sizePx = with(density) { headingSize.toPx() }
            DetoxHeader.heading = HeadingTrack(
                left = { rootOrigin.x + startPx },
                centerY = { groupCenter },
                takeoverY = { rootOrigin.y + bandPx },
                textSizePx = sizePx,
            )
            DetoxHeader.limits = HeadingTrack(
                left = { rootOrigin.x + startPx },
                centerY = { limitsCenter },
                takeoverY = { rootOrigin.y + bandPx },
                textSizePx = sizePx,
            )
            DetoxHeader.social = HeadingTrack(
                left = { rootOrigin.x + startPx },
                centerY = { socialCenter },
                takeoverY = { rootOrigin.y + bandPx },
                textSizePx = sizePx,
            )
            DetoxHeader.porn = HeadingTrack(
                left = { rootOrigin.x + startPx },
                centerY = { pornCenter },
                takeoverY = { rootOrigin.y + bandPx },
                textSizePx = sizePx,
            )
            onDispose {
                DetoxHeader.heading = null
                DetoxHeader.limits = null
                DetoxHeader.social = null
                DetoxHeader.porn = null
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
                        if (canBlur) {
                            // Observe scroll + pager so the captured page tracks every frame.
                            listState.firstVisibleItemIndex
                            listState.firstVisibleItemScrollOffset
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
                            modifier = Modifier.offset(y = -contentLift),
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
                                                if (active) dotsRowHeight else coverH * 0.013f,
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
                            Spacer(Modifier.height(headingGap))
                            // Heading, boxes and Mindful Launch scroll as one block, nudged up a little.
                            Column(
                                modifier = Modifier.offset(y = -(uiW * 0.04f)),
                            ) {
                            Text(
                                text = "Group Blocking",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned {
                                        groupCenter = it.positionInRoot().y + it.size.height / 2f
                                    }
                                    // Hidden while the header copy is carrying it.
                                    .graphicsLayer {
                                        alpha = if (DetoxHeader.morph() > 0f) 0f else 1f
                                    }
                                    .padding(start = headingStart),
                                color = KomaColors.Cream,
                                fontFamily = CalSansFamily,
                                fontSize = with(LocalDensity.current) {
                                    headingSize.toSp()
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(uiW * 0.035f))
                            DetoxGroupsSection(width = uiW)
                            // Same gap as above the boxes: card labels -> Mindful Launch.
                            Spacer(Modifier.height(uiW * 0.04f))
                            Text(
                                text = "Mindful Launch",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned {
                                        limitsCenter = it.positionInRoot().y + it.size.height / 2f
                                    }
                                    // Hidden while the header copy is carrying it.
                                    .graphicsLayer {
                                        alpha = if (DetoxHeader.morphLimits() > 0f) 0f else 1f
                                    }
                                    .padding(start = headingStart),
                                color = KomaColors.Cream,
                                fontFamily = CalSansFamily,
                                fontSize = with(LocalDensity.current) {
                                    headingSize.toSp()
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(uiW * 0.035f))
                            MindfulLaunchCard(width = uiW)
                            Spacer(Modifier.height(uiW * 0.04f))
                            Text(
                                text = "Social media blocker",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned {
                                        socialCenter = it.positionInRoot().y + it.size.height / 2f
                                    }
                                    // Hidden while the header copy is carrying it.
                                    .graphicsLayer {
                                        alpha = if (DetoxHeader.morphSocial() > 0f) 0f else 1f
                                    }
                                    .padding(start = headingStart),
                                color = KomaColors.Cream,
                                fontFamily = CalSansFamily,
                                fontSize = with(LocalDensity.current) {
                                    headingSize.toSp()
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(uiW * 0.035f))
                            SocialMediaBlockerCard(width = uiW)
                            Spacer(Modifier.height(uiW * 0.04f))
                            Text(
                                text = "Porn blocker",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned {
                                        pornCenter = it.positionInRoot().y + it.size.height / 2f
                                    }
                                    // Hidden while the header copy is carrying it.
                                    .graphicsLayer {
                                        alpha = if (DetoxHeader.morphPorn() > 0f) 0f else 1f
                                    }
                                    .padding(start = headingStart),
                                color = KomaColors.Cream,
                                fontFamily = CalSansFamily,
                                fontSize = with(LocalDensity.current) {
                                    headingSize.toSp()
                                },
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(uiW * 0.035f))
                            PornBlockerCard(width = uiW)
                            }
                        }
                    }
                    // Tail space so the whole cover can scroll off screen.
                    item(key = "scroll_tail") {
                        Spacer(Modifier.height(screenH * 0.85f))
                    }
                }
            }

            if (topBlurActive) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(topBand)
                        .graphicsLayer {
                            alpha = smoothstep(TOP_FADE_FROM, TOP_FADE_TO, progress.value)
                            clip = true
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            // Black base hides the sharp page, so only the blur shows.
                            drawRect(Color.Black)
                            drawContent()
                            drawRect(TopTintBrush)
                            drawRect(
                                brush = Brush.verticalGradient(*topMask),
                                blendMode = BlendMode.DstIn,
                            )
                        },
                ) {
                    if (canBlur) {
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

            // Bottom blur band: whatever scrolls behind the navigation capsule
            // gets blurred and fades out above it, like the top frost.
            if (canBlur) {
                val bottomShiftPx = with(density) { (maxHeight - bottomBand).toPx() }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(bottomBand)
                        .graphicsLayer {
                            clip = true
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(*bottomMask),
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
                            .drawBehind {
                                translate(top = -bottomShiftPx) {
                                    drawLayer(pageLayer)
                                }
                            },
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
    val cover = rememberDetoxCover(activity.cover)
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
            val coverModifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val d = pageOffset().coerceIn(-1f, 1f)
                    val scale = 1f + 2f * SWIPE_MEDIA_TRAVEL * abs(d)
                    scaleX = scale
                    scaleY = scale
                    translationX = d * size.width * SWIPE_MEDIA_TRAVEL
                }
            if (cover != null) {
                Image(
                    bitmap = cover,
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = coverModifier,
                )
            } else {
                Image(
                    painter = painterResource(activity.cover),
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = coverModifier,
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
