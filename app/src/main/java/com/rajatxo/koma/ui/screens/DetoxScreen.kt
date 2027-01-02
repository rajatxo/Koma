package com.rajatxo.koma.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Paint
import android.graphics.RenderEffect
import android.graphics.Shader
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLExt
import android.opengl.GLES30 as GL
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.TextureView
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rajatxo.koma.R
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// Detox tab — the page in one file: main page, group blocking cards, card styling, and all blocker sections.

// ── Lutea playlist cover scroll-away constants (Mochy's CoverSoft) ──
internal const val COVER_HEIGHT_FRACTION = 0.60f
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
private val BottomBlurRadius = 12.dp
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

internal val TopScrimBrush: Brush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.58f),
    0.18f to Color.Black.copy(alpha = 0.26f),
    0.42f to Color.Black.copy(alpha = 0f),
    1f to Color.Black.copy(alpha = 0f),
)

private val TopTintBrush: Brush = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.55f),
    1f to Color.Black.copy(alpha = 0.10f),
)

/** Where an in-list heading is right now, in root pixels. */
private class HeadingTrack(
    val title: String,
    val left: () -> Float,
    val centerY: () -> Float,
    val takeoverY: () -> Float,
    val textSizePx: Float,
) {
    fun progress(anchor: Offset): Float {
        if (anchor == Offset.Unspecified) return 0f
        return smoothstep(takeoverY(), anchor.y, centerY())
    }
}

/** Links this page to the title that HomeScreen draws above it. */
private object DetoxHeader {
    /** Left edge and vertical centre of HomeScreen's title. */
    var title by mutableStateOf(Offset.Unspecified)
    var headings by mutableStateOf<List<HeadingTrack>>(emptyList())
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
    val headingFontSize = fontSize * 0.8f
    val headingPx = with(density) { headingFontSize.toPx() }
    val exitBlurPx = with(density) { 10.dp.toPx() }
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val headings = DetoxHeader.headings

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
                val t = headings.firstOrNull()?.progress(DetoxHeader.title) ?: 0f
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
        headings.forEachIndexed { index, track ->
            Text(
                text = track.title,
                modifier = Modifier.graphicsLayer {
                    val p = track.progress(DetoxHeader.title)
                    val out = headings.getOrNull(index + 1)
                        ?.progress(DetoxHeader.title) ?: 0f
                    alpha = (if (p > 0f) 1f else 0f) *
                        (1f - smoothstep(0f, 0.6f, out))
                    if (p > 0f) {
                        // Starts exactly over the in-list heading, ends as the title.
                        val from = track.textSizePx / headingPx
                        scaleX = from * (1f + 0.2f * p)
                        scaleY = scaleX
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        translationX = (track.left() - DetoxHeader.title.x) * (1f - p)
                        translationY = (track.centerY() - DetoxHeader.title.y)
                            .coerceAtLeast(0f)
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
                fontSize = headingFontSize,
                fontWeight = fontWeight,
                maxLines = 1,
            )
        }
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
internal fun blendStops(bg: Color): Array<Pair<Float, Color>> {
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
    val meadow: Boolean = false, // a living meadow over the image, and Start opens it full screen
    val pets: Boolean = false,   // the Paws & Ginkgo garden, and Start opens it full screen
    val garden: Boolean = false, // a living book among flowers, with two butterflies; Start opens it full screen
    val pond: Boolean = false,   // the koi pond with its fisherman; Start opens it full screen
)

private val DetoxActivities = listOf(
    DetoxActivity(R.drawable.detox_cover_sunbath, "Sunbath", "15m"),
    DetoxActivity(R.drawable.detox_cover_walk, "Walk", "30m"),
    DetoxActivity(R.drawable.detox_cover_nature, "Nature", "1h", meadow = true),
    DetoxActivity(R.drawable.detox_cover_pets, "Paws & Ginkgo", "30m", pets = true),
    DetoxActivity(R.drawable.detox_cover_reading, "Reading", "30m", garden = true),
    DetoxActivity(R.drawable.detox_cover_koi, "Koi Pond", "30m", pond = true),
)

// Decoded cover art, warmed during the splash so the carousel opens instantly.
private val DetoxCoverCache = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()

/**
 * How the page glides after a flick. It leaves the finger at the finger's own speed, sheds only the excess of a very
 * hard flick in the first moments, and then always coasts out on the same long, soft curve of about [reach] pixels at most.
 */
@Composable
private fun rememberCalmFling(reach: Float): FlingBehavior = remember(reach) {
    object : FlingBehavior {
        override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
            val speed = abs(initialVelocity)
            if (speed < 40f || reach < 1f) return initialVelocity
            val ratio = speed * GLIDE_TIME / reach
            val coast = initialVelocity / Math.cbrt(1.0 + ratio * ratio * ratio).toFloat()
            val extra = initialVelocity - coast
            var left = initialVelocity; var last = 0f
            val start = withFrameNanos { it }
            while (abs(left) > 14f) {
                val t = (withFrameNanos { it } - start) / 1e9f
                val slow = exp(-t / GLIDE_TIME); val quick = exp(-t / SHED_TIME)
                val at = coast * GLIDE_TIME * (1f - slow) + extra * SHED_TIME * (1f - quick)
                left = coast * slow + extra * quick
                val step = at - last; last = at
                if (abs(step - scrollBy(step)) > 0.5f) return left                 // the end of the page
            }
            return 0f
        }
    }
}
private const val FLICK_REACH = 0.92f // how far a hard flick glides, in screen heights: higher is faster
private const val GLIDE_TIME = 0.38f  // how long the page coasts: higher is softer and longer
private const val SHED_TIME = 0.03f

/** Builds the meadow geometry off the main thread when the Detox tab opens. */
internal fun warmDetoxMeadow() { meadowParts }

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
 * A full-bleed, swipeable cover carousel at the top (four test images and the living garden).
 * Scrolling up moves the cover together with the cards below it while it blurs
 * and fades, and a fixed blur fade covers whatever passes under the header.
 */
@Composable
fun BlockerScreen(
    modifier: Modifier = Modifier,
    onBlockApps: () -> Unit = {},
    onBlockWebsites: () -> Unit = {},
    onCreateGroup: () -> Unit = {},
) {
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { rootOrigin = it.positionInRoot() },
    ) {
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            withContext(Dispatchers.IO) { CoverStill.preload(context) }
            withContext(Dispatchers.Default) { warmDetoxMeadow() }
            preloadPets(context)
        }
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
        val bottomBlurPx = with(density) { BottomBlurRadius.toPx() }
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

        // Follow every in-list heading so the header title can take over from it.
        val headingTitles = remember { listOf("Group Blocking") + BlockerSectionTitles }
        val headingCenters = remember {
            List(headingTitles.size) { mutableStateOf(Float.POSITIVE_INFINITY) }
        }
        val contentLift = coverH * 0.165f
        val dotsRowHeight = coverH * 0.018f
        val headingGap = coverH * 0.072f
        val headingStart = uiW * 0.065f
        val headingSize = uiW * 0.055f
        val topBandPx = with(density) { topBand.toPx() }
        DisposableEffect(density, uiW, topBand) {
            val startPx = with(density) { headingStart.toPx() }
            val bandPx = with(density) { topBand.toPx() }
            val sizePx = with(density) { headingSize.toPx() }
            DetoxHeader.headings = headingTitles.mapIndexed { i, title ->
                HeadingTrack(
                    title = title,
                    left = { rootOrigin.x + startPx },
                    centerY = { headingCenters[i].value },
                    takeoverY = { rootOrigin.y + bandPx },
                    textSizePx = sizePx,
                )
            }
            onDispose {
                DetoxHeader.headings = emptyList()
            }
        }
        val pageLayer = rememberGraphicsLayer()

        // The page is only recorded for the glass while the graphics card is on it.
        val behindCard = rememberGlassScene()
        behindCard.simple = SceneQualityStore.get(context) == SceneQuality.VERY_LIGHT
        if (SceneQualityCard.shown) LaunchedEffect(behindCard) { while (true) { withFrameNanos { }; behindCard.beat++; withFrameNanos { } } }

        Box(if (SceneQualityCard.shown) Modifier.fillMaxSize().glassScene(behindCard) else Modifier.fillMaxSize()) {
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
                    flingBehavior = rememberCalmFling(with(density) { screenH.toPx() } * FLICK_REACH),
                ) {
                    item(key = "cover") {
                        // The cover stays alive while the page is scrolled far down, so it is simply there on the way back.
                        val pin = LocalPinnableContainer.current
                        DisposableEffect(pin) { val held = pin?.pin(); onDispose { held?.release() } }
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
                                        headingCenters[0].value =
                                            it.positionInRoot().y + it.size.height / 2f
                                    }
                                    // Hidden while the header copy is carrying it.
                                    .graphicsLayer {
                                        alpha = if (headingCenters[0].value < topBandPx) {
                                            0f
                                        } else {
                                            1f
                                        }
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
                            DetoxGroupsSection(uiW, onBlockApps, onBlockWebsites, onCreateGroup)
                            Spacer(Modifier.height(uiW * 0.04f))
                            BlockerCard(
                                width = uiW,
                                onHeadingPositioned = { index, centerY ->
                                    headingCenters[index].value = centerY
                                },
                                headingHidden = { index ->
                                    headingCenters[index].value < topBandPx
                                },
                            )
                            }
                        }
                    }
                    item(key = "scroll_end") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    top = uiW * 0.07f,
                                    bottom = navBottom + uiW * 0.30f,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "New features are coming soon",
                                color = KomaColors.Gold.copy(alpha = 0.9f),
                                fontFamily = PoppinsFamily,
                                fontSize = with(LocalDensity.current) {
                                    (uiW * 0.036f).toSp()
                                },
                                maxLines = 1,
                            )
                        }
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
                val bottomShiftPx = with(density) { (screenH - bottomBand).toPx() }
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
                            // Black base hides the sharp page, then a dark tint keeps the blur moody.
                            drawRect(Color.Black)
                            drawContent()
                            drawRect(Color.Black.copy(alpha = 0.38f))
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
                                    bottomBlurPx,
                                    bottomBlurPx,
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

        // opened by the three dots in HomeScreen: SceneQualityCard.open()
        SceneQualityCard(behindCard, top = statusBarTop + uiW * 0.17f, end = uiW * 0.05f)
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
    var session by rememberSaveable { mutableStateOf(false) }
    var pets by rememberSaveable { mutableStateOf(false) }
    var reading by rememberSaveable { mutableStateOf(false) }
    var fishing by rememberSaveable { mutableStateOf(false) }
    if (session) {
        MeadowSession(DetoxActivities.first { it.meadow }.duration, COVER_HEIGHT_FRACTION) { session = false }
    }
    if (pets) PetsSession(30) { pets = false }
    if (reading) MeadowSession(DetoxActivities.first { it.garden }.duration, COVER_HEIGHT_FRACTION, garden = true) { reading = false }
    if (fishing) MeadowSession(DetoxActivities.first { it.pond }.duration, COVER_HEIGHT_FRACTION, pond = true) { fishing = false }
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
                // the neighbours are ready before the finger comes
                beyondViewportPageCount = 1,
            ) { page ->
                DetoxCoverPage(
                    page = page,
                    pagerState = pagerState,
                    swipeCurve = { swipeCurve },
                    scrollProgress = scrollProgress,
                    width = width,
                    height = height,
                    inSession = { session || pets || reading || fishing },
                    onStart = {
                        val it = DetoxActivities[page % DetoxActivities.size]
                        if (it.pets) pets = true else if (it.garden) reading = true else if (it.pond) fishing = true else session = true
                    },
                )
            }
        }

        // The blur mixes the last rows of the page; this always ends them in pure black.
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val from = size.height * 0.92f
                    val brush = Brush.verticalGradient(0f to Color.Transparent, 0.8f to Color.Black, 1f to Color.Black, startY = from, endY = size.height)
                    onDrawBehind { drawRect(brush, topLeft = Offset(0f, from), size = Size(size.width, size.height - from)) }
                },
        )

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
    scrollProgress: () -> Float,
    width: Dp,
    height: Dp,
    inSession: () -> Boolean,
    onStart: () -> Unit,
) {
    val activity = DetoxActivities[page % DetoxActivities.size]
    var meadowFailed by remember { mutableStateOf(false) }
    var gardenFailed by remember { mutableStateOf(false) }
    var pondFailed by remember { mutableStateOf(false) }
    val cover = if (activity.meadow || activity.pets || (activity.garden && !gardenFailed) || (activity.pond && !pondFailed)) null else rememberDetoxCover(activity.cover)
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val swipeBlurPx = with(LocalDensity.current) { SwipeBlur.toPx() }
    val pageLayer = rememberGraphicsLayer()
    val real = remember { FloatArray(2) }      // the page in pixels
    val pageOffset = { (page - pagerState.currentPage) - pagerState.currentPageOffsetFraction }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                // Cancel the pager's own slide: pages stay pinned and wipe into each other.
                val d = pageOffset()
                // A page which is not seen stays beside the screen: lying on top of this one, it would catch the taps.
                translationX = if (abs(d) >= SWIPE_HIDDEN) 0f else -d * size.width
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
                }
                // the art is a little larger than the page while it moves; nothing of it may pass the black edge
                .clipToBounds(),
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
            when {
                activity.pets -> PetsCover(
                    coverModifier,
                    active = { !inSession() && !pagerState.isScrollInProgress && abs(pageOffset()) < SWIPE_HIDDEN && scrollProgress() < COVER_FADE_TO },
                )
                activity.meadow && !meadowFailed -> {
                    // Living meadow only; no static image underneath.
                    Box(coverModifier.background(Color(0xFF0B1F07)))
                    MeadowCover(
                        modifier = coverModifier,
                        // Rests while it is swiped away, scrolled out of sight or covered by the full screen.
                        active = { !inSession() && !pagerState.isScrollInProgress && abs(pageOffset()) < SWIPE_HIDDEN && scrollProgress() < COVER_FADE_TO },
                        onFailed = { meadowFailed = true },
                    )
                }
                activity.meadow -> Image(
                    painter = painterResource(activity.cover),
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = coverModifier,
                )
                activity.garden && !gardenFailed -> {
                    Box(coverModifier.background(Color(0xFF0A1407)))
                    ReadingCover(
                        modifier = coverModifier,
                        // Rests while it is swiped away, scrolled out of sight or covered by a full screen.
                        active = { !inSession() && !pagerState.isScrollInProgress && abs(pageOffset()) < SWIPE_HIDDEN && scrollProgress() < COVER_FADE_TO },
                        onFailed = { gardenFailed = true },
                    )
                }
                activity.pond && !pondFailed -> {
                    Box(coverModifier.background(Color(0xFF12352E)))
                    KoiCover(
                        modifier = coverModifier,
                        active = { !inSession() && !pagerState.isScrollInProgress && abs(pageOffset()) < SWIPE_HIDDEN && scrollProgress() < COVER_FADE_TO },
                        onFailed = { pondFailed = true },
                    )
                }
                cover != null -> Image(
                    bitmap = cover,
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = coverModifier,
                )
                else -> Image(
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
            DetoxCoverOverlay(
                activity = activity,
                width = width,
                height = height,
                onStart = if (activity.meadow || activity.pets || activity.garden || activity.pond) onStart else null,
                // only from its normal place: the full page grows out of the cover, and a moved or blurred cover would stretch it
                resting = { scrollProgress() < 0.004f && !pagerState.isScrollInProgress && abs(pageOffset()) <= SWIPE_SETTLED },
            )
        }

        // Masked, blurred copy drawn while this page is moving between settled positions.
        Box(
            modifier = Modifier
                // Half as wide and half as high, then drawn twice as big: under a blur nobody sees it.
                .layout { measurable, c ->
                    val small = measurable.measure(Constraints.fixed((c.maxWidth + 1) / 2, (c.maxHeight + 1) / 2))
                    real[0] = c.maxWidth.toFloat(); real[1] = c.maxHeight.toFloat()
                    layout(c.maxWidth, c.maxHeight) { small.place(0, 0) }
                }
                .graphicsLayer {
                    scaleX = 2f
                    scaleY = 2f
                    transformOrigin = TransformOrigin(0f, 0f)
                    val a = abs(pageOffset())
                    val moving = a > SWIPE_SETTLED && a < SWIPE_HIDDEN
                    alpha = if (moving) 1f else 0f
                    compositingStrategy = if (moving) {
                        CompositingStrategy.Offscreen
                    } else {
                        CompositingStrategy.Auto
                    }
                    if (moving && canBlur) {
                        val r = a * swipeBlurPx / 2f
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
                    // the page's real size: twice the half one can be a pixel row more, and that row has no black on it
                    val whole = Size(real[0], real[1])
                    scale(0.5f, 0.5f, pivot = Offset.Zero) {
                        drawSwipeCopy(
                            pageLayer = pageLayer,
                            offset = pageOffset(),
                            curve = swipeCurve(),
                            area = whole,
                        )
                    }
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
    onStart: (() -> Unit)?,
    resting: () -> Boolean,
) {
    val canStart by remember { derivedStateOf { resting() } }
    val density = LocalDensity.current
    val view = LocalView.current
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
                    .then(
                        if (onStart == null) Modifier
                        else Modifier.clickable(enabled = canStart, onClickLabel = "Start ${activity.title}", role = Role.Button) {
                            if (resting()) {
                                view.hapticTap()
                                onStart()
                            }
                        },
                    )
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
    area: Size,
) {
    val a = abs(offset)
    if (a <= SWIPE_SETTLED || a >= SWIPE_HIDDEN) return
    val w = area.width
    val h = area.height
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



/** Every launchable app on the phone, sorted by label, for feature app pickers. */
internal fun loadInstalledApps(context: Context): List<Pair<String, String>> = runCatching {
    val pm = context.packageManager
    val homePackage = pm.resolveActivity(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
        PackageManager.MATCH_DEFAULT_ONLY,
    )?.activityInfo?.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    pm.queryIntentActivities(launcherIntent, 0)
        .asSequence()
        .mapNotNull { it.activityInfo?.applicationInfo }
        .filter { it.packageName != context.packageName && it.packageName != homePackage }
        .distinctBy { it.packageName }
        .map { info ->
            val label = runCatching { pm.getApplicationLabel(info).toString() }
                .getOrDefault(info.packageName)
                .ifBlank { info.packageName }
            info.packageName to label
        }
        .sortedBy { it.second.lowercase() }
        .toList()
}.getOrDefault(emptyList())

private val DetoxIconCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()

internal fun loadIcon(pm: PackageManager, packageName: String): ImageBitmap? {
    DetoxIconCache[packageName]?.let { return it }
    return runCatching {
        val info = pm.getApplicationInfo(packageName, 0)
        val side = 144
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        pm.getApplicationIcon(info).apply { setBounds(0, 0, side, side) }
            .draw(android.graphics.Canvas(bitmap))
        bitmap.asImageBitmap().also { DetoxIconCache[packageName] = it }
    }.getOrNull()
}

@Composable
internal fun DetoxGroupsSection(
    width: Dp,
    onBlockApps: () -> Unit = {},
    onBlockWebsites: () -> Unit = {},
    onCreateGroup: () -> Unit = {},
) {
    val context = LocalContext.current
    val blockedApps = remember { BlockerPrefs.blockedApps(context) }
    val blockedWebsites = remember { BlockerPrefs.blockedWebsites(context) }

    val cardWidth = width * 0.41f
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = width * 0.005f),
        contentPadding = PaddingValues(horizontal = width * 0.065f),
        horizontalArrangement = Arrangement.spacedBy(width * 0.026f),
    ) {
        item(key = "block_apps") {
            BlockAppsCard(cardWidth = cardWidth, blockedApps = blockedApps, onClick = onBlockApps)
        }
        item(key = "block_websites") {
            BlockWebsiteCard(cardWidth = cardWidth, blockedWebsites = blockedWebsites, onClick = onBlockWebsites)
        }
        item(key = "custom") {
            DetoxCustomGroupCard(cardWidth = cardWidth, onClick = onCreateGroup)
        }
    }
}

@Composable
internal fun ComingSoonOverlay(
    modifier: Modifier = Modifier,
    shape: Shape,
    iconSize: Dp,
    textSize: Dp,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = "Coming Soon",
                tint = KomaColors.Gold,
                modifier = Modifier.size(iconSize),
            )
            Spacer(Modifier.height(iconSize * 0.2f))
            Text(
                text = "Coming Soon",
                color = KomaColors.Gold,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { textSize.toSp() },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BlockAppsCard(cardWidth: Dp, blockedApps: Set<String>, onClick: () -> Unit) {
    val packages = remember(blockedApps) { blockedApps.sorted() }
    BlockGroupCard(cardWidth = cardWidth, title = "Block apps", onClick = onClick) {
        CardPreviewGrid(cardWidth = cardWidth, extra = packages.size - 3) { slot ->
            AppIconSlot(packages.getOrNull(slot), iconSize(cardWidth))
        }
    }
}

@Composable
private fun BlockWebsiteCard(cardWidth: Dp, blockedWebsites: Set<String>, onClick: () -> Unit) {
    val sites = remember(blockedWebsites) { blockedWebsites.sorted() }
    BlockGroupCard(cardWidth = cardWidth, title = "Block website", onClick = onClick) {
        CardPreviewGrid(cardWidth = cardWidth, extra = sites.size - 3) { slot ->
            WebsiteSlot(sites.getOrNull(slot), iconSize(cardWidth))
        }
    }
}

/** Sinks a little under the finger, with a tap you can feel. */
@Composable
private fun Modifier.pressable(label: String, onClick: () -> Unit): Modifier {
    val view = LocalView.current
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "press")
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(touch, indication = null, onClickLabel = label, role = Role.Button) {
            view.hapticTap()
            onClick()
        }
}

private fun iconSize(cardWidth: Dp): Dp = cardWidth * 0.315f * 0.93f

@Composable
private fun BlockGroupCard(
    cardWidth: Dp,
    title: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val titleSize = with(density) { (cardWidth * 0.092f).toSp() }
    val cardScale = 0.93f
    Column(
        modifier = Modifier.width(cardWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(cardScale)
                .aspectRatio(1.02f)
                .pressable(title, onClick)
                .cardGlass(cardWidth * 0.27f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(cardWidth * 0.10f * cardScale),
                contentAlignment = Alignment.Center,
            ) {
                content()
            }
        }
        Spacer(Modifier.height(cardWidth * 0.085f))
        Text(
            text = title,
            color = KomaColors.Cream,
            fontFamily = PoppinsFamily,
            fontSize = titleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun CardPreviewGrid(
    cardWidth: Dp,
    extra: Int,
    slot: @Composable (Int) -> Unit,
) {
    val cardScale = 0.93f
    val gap = cardWidth * 0.085f * cardScale
    val size = iconSize(cardWidth)
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            slot(0)
            slot(1)
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            slot(2)
            if (extra > 0) OverflowSlot(extra, size) else EmptySlot(size)
        }
    }
}

@Composable
private fun AppIconSlot(packageName: String?, size: Dp) {
    if (packageName == null) {
        EmptySlot(size)
        return
    }
    val context = LocalContext.current
    val icon by produceState(
        initialValue = DetoxIconCache[packageName],
        key1 = packageName,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                loadIcon(context.packageManager, packageName)
            }
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
    ) {
        val bitmap = icon
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = packageName,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
private fun WebsiteSlot(host: String?, size: Dp) {
    if (host == null) {
        EmptySlot(size)
        return
    }
    val fontSize = with(LocalDensity.current) { (size * 0.38f).toSp() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = host.substringBefore('.').take(1).uppercase(),
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptySlot(size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.05f)),
    )
}

@Composable
private fun OverflowSlot(extra: Int, size: Dp) {
    val fontSize = with(LocalDensity.current) { (size * 0.34f).toSp() }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF2C2C2E)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "+$extra",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = fontSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun DetoxCustomGroupCard(cardWidth: Dp, onClick: () -> Unit) {
    val density = LocalDensity.current
    val titleSize = with(density) { (cardWidth * 0.092f).toSp() }
    Column(
        modifier = Modifier.width(cardWidth),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.93f)
                .aspectRatio(1.02f)
                .pressable("Create group block", onClick)
                .cardGlass(cardWidth * 0.27f),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Create group block",
                    color = KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontSize = with(density) { (cardWidth * 0.084f).toSp() },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(cardWidth * 0.09f))
                Box(
                    modifier = Modifier
                        .size(cardWidth * 0.26f)
                        .clip(CircleShape)
                        .background(Color(0xFF2A2A2D)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.size(cardWidth * 0.12f)) {
                        val stroke = size.minDimension * 0.11f
                        val color = KomaColors.Cream
                        drawLine(
                            color,
                            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.12f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.88f),
                            stroke,
                            StrokeCap.Round,
                        )
                        drawLine(
                            color,
                            androidx.compose.ui.geometry.Offset(size.width * 0.12f, size.height * 0.5f),
                            androidx.compose.ui.geometry.Offset(size.width * 0.88f, size.height * 0.5f),
                            stroke,
                            StrokeCap.Round,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(cardWidth * 0.085f))
        Text(
            text = "Custom blocking",
            color = KomaColors.Cream,
            fontFamily = PoppinsFamily,
            fontSize = titleSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}



private const val CORNER = 0.31f
private const val CORNER_CURVE = 2.7f
private const val CORNER_STEPS = 24

// One fixed card colour pair, same grey as before, whatever cover is showing.
private val CardDark = Color(0xFF0C0C0E)
private val CardLight = Color(0xFF92929D)

/** Smooth "squircle" outline of the card. */
val DetoxCardShape = GenericShape { size, _ -> squircle(size) }

/** Card outline as a [Shape], so children can be clipped to the same shape. */
fun detoxCardShape(cornerRadiusPx: Float? = null): Shape = GenericShape { size, _ ->
    squircle(size, cornerRadiusPx)
}

/** Glossy glass rim matching the bottom nav capsule's lit edges. */
fun Modifier.glossyRim(shape: Shape, strength: Float = 1f): Modifier = border(
    width = 0.85.dp,
    brush = Brush.verticalGradient(
        0f to Color.White.copy(alpha = 0.22f * strength),
        0.45f to Color.White.copy(alpha = 0.05f * strength),
        0.78f to Color.White.copy(alpha = 0.05f * strength),
        1f to Color.White.copy(alpha = 0.24f * strength),
    ),
    shape = shape,
)

/** Dark card lit by the soft white light mask, tinted with one fixed grey. */
fun Modifier.detoxCard(cornerRadiusPx: Float? = null): Modifier = drawWithCache {
    val width = size.width.roundToInt().coerceAtLeast(1)
    val height = size.height.roundToInt().coerceAtLeast(1)
    val outline = Path().apply { squircle(size, cornerRadiusPx) }
    val dstSize = IntSize(width, height)
    onDrawBehind {
        clipPath(outline) {
            drawRect(CardDark)
            drawImage(
                image = sharedMask,
                dstOffset = IntOffset.Zero,
                dstSize = dstSize,
                colorFilter = ColorFilter.tint(CardLight),
            )
        }
    }
}

private fun Path.squircle(size: Size, cornerRadiusPx: Float? = null) {
    val r = (cornerRadiusPx ?: (size.minDimension * CORNER))
        .coerceAtMost(size.minDimension * 0.5f)
    // Corner centre x, y and start angle, going clockwise from top-left.
    val corners = listOf(
        Triple(r, r, 180f),
        Triple(size.width - r, r, 270f),
        Triple(size.width - r, size.height - r, 0f),
        Triple(r, size.height - r, 90f),
    )
    var first = true
    for ((cx, cy, start) in corners) {
        for (i in 0..CORNER_STEPS) {
            val angle = (start + 90f * i / CORNER_STEPS) * (PI.toFloat() / 180f)
            val x = cx + r * bend(cos(angle))
            val y = cy + r * bend(sin(angle))
            if (first) moveTo(x, y) else lineTo(x, y)
            first = false
        }
    }
    close()
}

private fun bend(value: Float): Float = sign(value) * abs(value).pow(2f / CORNER_CURVE)

// The mask is smooth, so one small bitmap stretched to any card size looks identical.
private const val MASK_WIDTH = 256
private const val MASK_HEIGHT = 251 // 1.02 card aspect

private val sharedMask: ImageBitmap by lazy {
    lightMask(MASK_WIDTH, MASK_HEIGHT).asImageBitmap()
}

/** Build the card light mask ahead of time (e.g. during the splash). */
internal fun warmDetoxCardLight() {
    sharedMask
}

/** White pixels whose opacity is the amount of light on the card. */
private fun lightMask(width: Int, height: Int): Bitmap {
    val pixels = IntArray(width * height)
    val noise = Random(1) // tiny dither, prevents colour banding
    for (row in 0 until height) {
        val v = (row + 0.5f) / height
        for (col in 0 until width) {
            val u = (col + 0.5f) / width
            val fromCentre = abs(u - 0.5f)

            // Arch where the top light ends: higher in the middle, lower at the sides.
            val arch = 0.31f + 0.23f * ramp(0.26f, 0.50f, fromCentre)
            val hotSpot = exp(-(fromCentre / 0.27f).pow(2))
            val top = (1f - ramp(-0.08f, 1.08f, v / arch)) * (0.46f + 0.50f * hotSpot)

            // Faint light running down both sides.
            val side = (1f - ramp(0f, 0.17f, min(u, 1f - u))) *
                ramp(0.02f, 0.24f, v) * (1f - ramp(0.22f, 0.60f, v)) * 0.34f

            // A little extra light in both upper corners.
            val corner = 0.16f *
                exp(-((fromCentre - 0.31f) / 0.13f).pow(2) - ((v - 0.20f) / 0.12f).pow(2))

            val amount = 1f - (1f - top) * (1f - side) * (1f - corner)
            val alpha = (amount * 255f + noise.nextFloat() - 0.5f)
                .roundToInt()
                .coerceIn(0, 255)
            pixels[row * width + col] = android.graphics.Color.argb(alpha, 255, 255, 255)
        }
    }
    return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
}

private fun ramp(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}



internal val BlockerSectionTitles = listOf(
    "Mindful Launch",
    "Porn Blocker",
    "Social media blocker",
    "Notification blocker",
    "General blocker",
    "Custom blocking",
    "Alerts & Reminder",
)

/** Plain blocker sections: tracked headings like Group Blocking, then icon toggles. */
@Composable
fun BlockerCard(
    width: Dp,
    modifier: Modifier = Modifier,
    onHeadingPositioned: (index: Int, centerY: Float) -> Unit = { _, _ -> },
    headingHidden: (index: Int) -> Boolean = { false },
) {
    val u = width / 390f // one design unit
    val edge = width * 0.065f
    val headingSize = with(LocalDensity.current) { (width * 0.055f).toSp() }
    Column(modifier.fillMaxWidth()) {
        BlockerSectionTitles.forEachIndexed { i, title ->
            val trackIndex = i + 1
            if (i > 0) Spacer(Modifier.height(u * 28))
            Text(
                text = title,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned {
                        onHeadingPositioned(
                            trackIndex,
                            it.positionInRoot().y + it.size.height / 2f,
                        )
                    }
                    // Hidden while the header copy is carrying it.
                    .graphicsLayer {
                        alpha = if (headingHidden(trackIndex)) 0f else 1f
                    }
                    .padding(start = edge),
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = headingSize,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Spacer(Modifier.height(u * 18))
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = width * 0.04f),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .cardGlass(u * 38)
                        .clip(cardGlassShape(u * 38))
                        .padding(horizontal = u * 22, vertical = u * 10),
                ) {
                    when (i) {
                        0 -> MindfulOptions(u)
                        1 -> PornBlockerOptions(u)
                        2 -> SocialBlockerOptions(u)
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

/** Rows inside the Mindful Launch section. */
@Composable
private fun MindfulOptions(u: Dp) {
    var breathe by rememberSaveable { mutableStateOf(false) }
    var askWhy by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }
    var holdToOpen by rememberSaveable { mutableStateOf(false) }
    var wait by rememberSaveable { mutableStateOf("10s") }
    var allowance by rememberSaveable { mutableStateOf("5") }
    var selectedApps by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    AppPickerRow(u, Icons.Outlined.List, selectedApps, onChange = { selectedApps = it })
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

private data class SocialToggleSpec(
    val id: String,
    val title: String,
    val sub: String,
    val icon: ImageVector,
)

private data class DnsPreset(val id: String, val label: String, val host: String)

private val DnsPresets = listOf(
    DnsPreset("cloudflare", "Cloudflare", "family.cloudflare-dns.com"),
    DnsPreset("adguard", "AdGuard", "family.adguard-dns.com"),
)

@Composable
private fun PornBlockerOptions(u: Dp) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var dnsHost by remember { mutableStateOf(BlockerPrefs.privateDnsHost(context)) }
    var providerId by remember {
        mutableStateOf(BlockerPrefs.dnsProvider(context) ?: DnsPresets.first().id)
    }
    var keywordFilter by remember { mutableStateOf(BlockerPrefs.keywordFilter(context)) }

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                dnsHost = BlockerPrefs.privateDnsHost(context)
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val provider = DnsPresets.firstOrNull { it.id == providerId } ?: DnsPresets.first()
    val filterOn = !dnsHost.isNullOrBlank()

    Row(
        Modifier.fillMaxWidth().padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, Icons.Filled.Lock)
        Spacer(Modifier.width(u * 12))
        Column(Modifier.weight(1f)) {
            Label("Adult content filter", u * 14)
            Label(
                if (filterOn) "On · $dnsHost" else "Blocks adult sites using Android Private DNS",
                u * 11,
                color = Color(0xFF9C9C9C),
                fontFamily = PoppinsFamily,
            )
        }
        Spacer(Modifier.width(u * 10))
        Box(
            Modifier
                .clip(RoundedCornerShape(u * 10))
                .background(
                    if (filterOn) Color.White else Color.White.copy(alpha = 0.12f),
                )
                .padding(horizontal = u * 8, vertical = u * 4),
        ) {
            Label(
                if (filterOn) "On" else "Off",
                u * 11,
                color = if (filterOn) Color.Black else Color.White,
                fontFamily = PoppinsFamily,
            )
        }
    }
    Divider(u)
    OptionRow(
        u,
        Icons.Filled.Settings,
        "Provider",
        DnsPresets.map { it.label },
        provider.label,
    ) { label ->
        val picked = DnsPresets.first { it.label == label }
        providerId = picked.id
        BlockerPrefs.saveDnsProvider(context, picked.id)
    }
    Divider(u)
    Row(
        Modifier.fillMaxWidth().padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, Icons.Filled.Info)
        Spacer(Modifier.width(u * 12))
        Column(Modifier.weight(1f)) {
            Label(provider.host, u * 13)
            Label(
                "Copies the hostname and opens Private DNS",
                u * 11,
                color = Color(0xFF9C9C9C),
                fontFamily = PoppinsFamily,
            )
        }
        Spacer(Modifier.width(u * 10))
        Box(
            Modifier
                .height(u * 36)
                .clip(RoundedCornerShape(u * 12))
                .background(Color.White)
                .clickable(role = Role.Button) {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(
                        ClipData.newPlainText("Private DNS hostname", provider.host),
                    )
                    Toast.makeText(context, "Hostname copied", Toast.LENGTH_SHORT).show()
                    BlockerPrefs.openPrivateDnsSettings(context)
                }
                .padding(horizontal = u * 12),
            contentAlignment = Alignment.Center,
        ) {
            Label("Set up", u * 13, color = Color.Black, fontFamily = PoppinsFamily)
        }
    }
    Divider(u)
    ToggleRow(
        u = u,
        icon = Icons.Filled.Search,
        title = "Block porn keywords",
        sub = "Clears adult keywords in search and address boxes, not chats. Best effort, on-device.",
        checked = keywordFilter,
        dividerAbove = false,
    ) {
        keywordFilter = it
        BlockerPrefs.saveKeywordFilter(context, it)
    }
}

@Composable
private fun SocialBlockerOptions(u: Dp) {
    val context = LocalContext.current
    var features by remember { mutableStateOf(BlockerPrefs.socialFeatures(context)) }

    SocialBlockOptions.forEachIndexed { index, spec ->
        ToggleRow(
            u = u,
            icon = spec.icon,
            title = spec.title,
            sub = spec.sub,
            checked = spec.id in features,
            dividerAbove = index > 0,
        ) { enabled ->
            features = if (enabled) features + spec.id else features - spec.id
            BlockerPrefs.saveSocialFeatures(context, features)
        }
    }
}

private val SocialBlockOptions = listOf(
    SocialToggleSpec(
        BlockerPrefs.SocialInstagramReels,
        "Block Instagram Reels",
        "Backs out of Reels instantly",
        Icons.Filled.PlayArrow,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialFacebookReels,
        "Block Facebook Reels",
        "Backs out of Reels instantly",
        Icons.Filled.ThumbUp,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialYouTubeShorts,
        "Block Youtube Shorts",
        "Backs out of Shorts instantly",
        Icons.Filled.KeyboardArrowUp,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialSnapchatReels,
        "Block Snapchat Reels",
        "Backs out of Stories and Spotlight",
        Icons.Filled.Share,
    ),
    SocialToggleSpec(
        BlockerPrefs.SocialYouTubeStudy,
        "YouTube Study Mode",
        "Search only · blocks home feed and non-study videos",
        Icons.Filled.Search,
    ),
)

@Composable
private fun ToggleListOptions(u: Dp, options: List<ToggleSpec>) {
    var mask by rememberSaveable { mutableStateOf(0) }
    options.forEachIndexed { i, spec ->
        val bit = 1 shl i
        ToggleRow(
            u = u,
            icon = spec.icon,
            title = spec.title,
            sub = spec.sub,
            checked = mask and bit != 0,
            dividerAbove = i > 0,
        ) { mask = mask xor bit }
    }
}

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
    title: String = "Apps",
    hint: String = "",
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
                Label(title, u * 14)
                Label(
                    when (selected.size) {
                        0 -> "No apps selected"
                        1 -> "1 app selected"
                        else -> "${selected.size} apps selected"
                    },
                    u * 12,
                    color = Color(0xFF9C9C9C),
                    fontFamily = PoppinsFamily,
                )
                if (hint.isNotEmpty()) {
                    Label(hint, u * 10, color = Color(0xFF9C9C9C), fontFamily = PoppinsFamily)
                }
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
                    color = Color(0xFF9C9C9C),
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
        Modifier.size(u * 24),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFFC7C7C7),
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
    val view = LocalView.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, icon)
        Spacer(Modifier.width(u * 12))
        Label(title, u * 14, Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(u * 6)) {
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
                        .selectable(selected = on, role = Role.RadioButton) {
                            view.hapticTap()
                            onSelect(option)
                        }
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
}

@Composable
private fun Divider(u: Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = u * 36)
            .height(u)
            .background(Color.White.copy(alpha = 0.10f)),
    )
}

@Composable
private fun ToggleRow(
    u: Dp,
    icon: ImageVector,
    title: String,
    sub: String = "",
    checked: Boolean,
    dividerAbove: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    val view = LocalView.current
    val thumb by animateDpAsState(if (checked) u * 23 else u * 3, label = "thumb")
    if (dividerAbove) Divider(u)
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch) {
                view.hapticToggle(it)
                onChange(it)
            }
            .padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowIcon(u, icon)
        Spacer(Modifier.width(u * 12))
        Column(Modifier.weight(1f)) {
            Label(title, u * 14)
            if (sub.isNotEmpty()) {
                Label(sub, u * 11, color = Color(0xFF9C9C9C), fontFamily = PoppinsFamily)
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

// ---------------------------------------------------------------- glass cards

/*
 * The Card Balance look (smoky glass, lit edges, silver glow underneath) for boxes of any size.
 *
 * The light is painted once on a small board. Each box then stretches only the middle of it, like a
 * nine-patch, so the edges keep their softness on a small square as well as on a very tall card.
 */

private val Smoke = arrayOf(
    0f to Color(0xFF26252B), 0.17f to Color(0xFF222128), 0.29f to Color(0xFF1E1D24), 0.40f to Color(0xFF19181F), 0.52f to Color(0xFF17161B),
    0.63f to Color(0xFF131215), 0.75f to Color(0xFF0E0D10), 0.86f to Color(0xFF0A090C), 1f to Color(0xFF0A090C),
)
private val Rim = arrayOf(0f to Color(0x40FFFFFF), 0.3f to Color(0x18FFFFFF), 0.7f to Color(0x1CFFFFFF), 1f to Color(0x50FFFFFF))

private fun Path.softCorners(size: Size, radius: Float) {
    val r = radius.coerceAtMost(size.minDimension / 2f)
    fun corner(cx: Float, cy: Float, from: Double) {
        for (i in 0..24) {
            val a = from + PI / 2 * i / 24
            val c = cos(a).toFloat(); val s = sin(a).toFloat()
            val x = cx + r * sign(c) * abs(c).pow(2f / 2.3f); val y = cy + r * sign(s) * abs(s).pow(2f / 2.3f)
            if (isEmpty) moveTo(x, y) else lineTo(x, y)
        }
    }
    corner(r, r, PI); corner(size.width - r, r, 1.5 * PI); corner(size.width - r, size.height - r, 0.0); corner(r, size.height - r, 0.5 * PI)
    close()
}

/** The outline of a glass box. */
private fun cardGlassShape(radius: Dp): Shape = object : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
        Outline.Generic(Path().apply { softCorners(size, with(density) { radius.toPx() }) })
}

// ---------- the light, painted once ----------

private const val Corner = 72f        // board: corner radius
private const val Slice = 112f        // board: the part next to an edge that is never stretched
private const val Board = 260f
private const val Scale = 0.5f        // light has no detail, half size is plenty

private class MeadowGlassLight(val color: Long, val y: Float, val sigma: Float)

private val InnerLight = listOf(MeadowGlassLight(0xAEE8E8F0, 14f, 16f), MeadowGlassLight(0x38E8E8EE, -1f, 5f), MeadowGlassLight(0x24FFFFFF, 0f, 4f))

private fun board(x: Float, y: Float, w: Float, h: Float, r: Float) = Path().apply { softCorners(Size(w, h), r); translate(Offset(x, y)) }.asAndroidPath()
private fun blur(sigma: Float) = BlurMaskFilter(max(0.1f, (sigma * Scale - 0.5f) / 0.57735f), BlurMaskFilter.Blur.NORMAL)

private val innerArt: ImageBitmap by lazy {
    val n = (Board * Scale).roundToInt()
    val bitmap = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bitmap)
    c.scale(Scale, Scale)
    InnerLight.forEach { l ->
        val p = Paint(Paint.ANTI_ALIAS_FLAG); p.color = l.color.toInt(); p.maskFilter = blur(l.sigma)
        val wide = if (l.y != 0f) l.sigma * 1.1f else 0f
        val frame = android.graphics.Path()
        frame.addRect(-90f, -90f, Board + 90f, Board + 90f, android.graphics.Path.Direction.CW)
        frame.addPath(board(-wide, l.y, Board + 2 * wide, Board, Corner + wide * 0.6f))
        frame.fillType = android.graphics.Path.FillType.EVEN_ODD
        c.drawPath(frame, p)
    }
    bitmap.asImageBitmap()
}

private fun DrawScope.nine(art: ImageBitmap, to: Rect, slice: Float, edge: Float) {
    val s = (slice * Scale).roundToInt()
    val e = edge.coerceAtMost(minOf(to.width, to.height) / 2f)
    val sx = intArrayOf(0, s, art.width - s, art.width); val sy = intArrayOf(0, s, art.height - s, art.height)
    val dx = intArrayOf(to.left.roundToInt(), (to.left + e).roundToInt(), (to.right - e).roundToInt(), to.right.roundToInt())
    val dy = intArrayOf(to.top.roundToInt(), (to.top + e).roundToInt(), (to.bottom - e).roundToInt(), to.bottom.roundToInt())
    for (j in 0..2) for (i in 0..2) {
        val w = dx[i + 1] - dx[i]; val h = dy[j + 1] - dy[j]
        if (w <= 0 || h <= 0) continue
        drawImage(
            art, srcOffset = IntOffset(sx[i], sy[j]), srcSize = IntSize(sx[i + 1] - sx[i], sy[j + 1] - sy[j]),
            dstOffset = IntOffset(dx[i], dy[j]), dstSize = IntSize(w, h), filterQuality = FilterQuality.Low,
        )
    }
}

/** The glass background: smoky fill, soft inner light and the lit rim. */
private fun Modifier.cardGlass(radius: Dp): Modifier = drawWithCache {
    val r = radius.toPx()
    val k = r / Corner
    val outline = Path().apply { softCorners(size, r) }
    val fill = Brush.verticalGradient(*Smoke)
    val rim = Brush.verticalGradient(*Rim)
    onDrawBehind {
        clipPath(outline) {
            drawRect(fill)
            nine(innerArt, Rect(0f, 0f, size.width, size.height), Slice, Slice * k)
        }
        drawPath(outline, rim, style = Stroke(max(1f, 1.2f * density)))
    }
}

// ---------- haptics ----------

private fun View.hapticTap() { performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }

private fun View.hapticToggle(on: Boolean) {
    performHapticFeedback(
        if (android.os.Build.VERSION.SDK_INT >= 34) (if (on) HapticFeedbackConstants.TOGGLE_ON else HapticFeedbackConstants.TOGGLE_OFF)
        else HapticFeedbackConstants.CONTEXT_CLICK,
    )
}

// ---------------------------------------------------------------- the meadow: small maths

private const val TAU = 6.2831855f
private fun mClamp(x: Float, a: Float = 0f, b: Float = 1f) = if (x < a) a else if (x > b) b else x
private fun mMix(a: Float, b: Float, t: Float) = a + (b - a) * t
private fun mStep(a: Float, b: Float, x: Float): Float { val t = mClamp((x - a) / (b - a)); return t * t * (3f - 2f * t) }
private fun mWrap(a: Float): Float { var x = a; while (x > PI) x -= TAU; while (x < -PI) x += TAU; return x }

private fun mHash(x: Int, y: Int, z: Int): Float {
    var h = x * 374761393 + y * 668265263 + z * 1274126177
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
}

private fun mNoise(x: Float, y: Float, s: Int): Float {
    val xi = floor(x).toInt(); val yi = floor(y).toInt(); val fx = x - xi; val fy = y - yi
    val u = fx * fx * (3 - 2 * fx); val v = fy * fy * (3 - 2 * fy)
    return mMix(mMix(mHash(xi, yi, s), mHash(xi + 1, yi, s), u), mMix(mHash(xi, yi + 1, s), mHash(xi + 1, yi + 1, s), u), v)
}

/** 3x4 rigid transforms, row major. */
private object MeadowRig {
    fun id(m: FloatArray, o: Int) { for (i in 0 until 12) m[o + i] = if (i % 5 == 0) 1f else 0f }
    /** out = a * b */
    fun mul(a: FloatArray, ao: Int, b: FloatArray, bo: Int, out: FloatArray, oo: Int) {
        for (r in 0..2) {
            val a0 = a[ao + r * 4]; val a1 = a[ao + r * 4 + 1]; val a2 = a[ao + r * 4 + 2]; val a3 = a[ao + r * 4 + 3]
            for (c in 0..3) out[oo + r * 4 + c] = a0 * b[bo + c] + a1 * b[bo + 4 + c] + a2 * b[bo + 8 + c] + (if (c == 3) a3 else 0f)
        }
    }
    /** Rotation about a point: first roll (x), then pitch (z, nose up), then yaw (y, to the right). */
    fun turn(m: FloatArray, px: Float, py: Float, pz: Float, yaw: Float, pitch: Float, roll: Float) {
        val cy = cos(yaw); val sy = sin(yaw); val cp = cos(pitch); val sp = sin(pitch); val cr = cos(roll); val sr = sin(roll)
        // yaw: x -> (c, 0, s); pitch: x -> (c, s, 0)
        val a00 = cy * cp; val a01 = -cy * sp; val a02 = -sy
        val a10 = sp; val a11 = cp; val a12 = 0f
        val a20 = sy * cp; val a21 = -sy * sp; val a22 = cy
        m[0] = a00; m[1] = a01 * cr + a02 * sr; m[2] = -a01 * sr + a02 * cr
        m[4] = a10; m[5] = a11 * cr + a12 * sr; m[6] = -a11 * sr + a12 * cr
        m[8] = a20; m[9] = a21 * cr + a22 * sr; m[10] = -a21 * sr + a22 * cr
        m[3] = px - (m[0] * px + m[1] * py + m[2] * pz); m[7] = py - (m[4] * px + m[5] * py + m[6] * pz); m[11] = pz - (m[8] * px + m[9] * py + m[10] * pz)
    }
}

private fun mat4Mul(a: FloatArray, b: FloatArray, o: FloatArray) {
    for (c in 0..3) for (r in 0..3) o[c * 4 + r] = a[r] * b[c * 4] + a[4 + r] * b[c * 4 + 1] + a[8 + r] * b[c * 4 + 2] + a[12 + r] * b[c * 4 + 3]
}

// ---------------------------------------------------------------- the sheep: a body made of soft volumes

private const val BONES = 15
private const val B_REAR = 0; private const val B_FRONT = 1; private const val B_NECK = 2; private const val B_HEAD = 3
private const val B_EAR = 4; private const val B_LEG = 6; private const val B_TAIL = 14
private const val FURROWS = 5             // floats per vertex: see sheep()

/** One rounded volume: a tapering capsule, optionally squashed along one axis. */
private class MeadowVol(
    val bone: Int, val ax: Float, val ay: Float, val az: Float, val bx: Float, val by: Float, val bz: Float, val ra: Float, val rb: Float,
    val sy: Float = 1f, val sz: Float = 1f, val k: Float = 0.05f,
)

private val Volumes = ArrayList<MeadowVol>().apply {
    // barrel
    add(MeadowVol(B_REAR, -0.285f, 0.545f, 0f, -0.05f, 0.525f, 0f, 0.184f, 0.196f, 1.0f, 1.04f, 0.09f))
    add(MeadowVol(B_FRONT, -0.05f, 0.525f, 0f, 0.215f, 0.555f, 0f, 0.196f, 0.170f, 1.0f, 1.02f, 0.09f))
    // neck, skull, muzzle
    add(MeadowVol(B_NECK, 0.25f, 0.60f, 0f, 0.43f, 0.735f, 0f, 0.122f, 0.088f, 1f, 0.94f, 0.07f))
    add(MeadowVol(B_HEAD, 0.455f, 0.765f, 0f, 0.515f, 0.765f, 0f, 0.083f, 0.076f, 1f, 0.92f, 0.045f))
    add(MeadowVol(B_HEAD, 0.53f, 0.752f, 0f, 0.655f, 0.700f, 0f, 0.064f, 0.042f, 1f, 0.90f, 0.04f))
    for (s in intArrayOf(-1, 1)) {
        val e = if (s < 0) B_EAR else B_EAR + 1
        add(MeadowVol(e, 0.452f, 0.800f, s * 0.062f, 0.432f, 0.782f, s * 0.165f, 0.024f, 0.030f, 0.42f, 1f, 0.02f))
        add(MeadowVol(e, 0.432f, 0.782f, s * 0.165f, 0.438f, 0.765f, s * 0.200f, 0.029f, 0.013f, 0.42f, 1f, 0.015f))
        val f = if (s < 0) B_LEG else B_LEG + 2
        add(MeadowVol(f, 0.215f, 0.46f, s * 0.088f, 0.222f, 0.25f, s * 0.092f, 0.074f, 0.040f, 1f, 1f, 0.05f))
        add(MeadowVol(f + 1, 0.222f, 0.25f, s * 0.092f, 0.222f, 0.045f, s * 0.092f, 0.037f, 0.029f, 1f, 1f, 0.02f))
        add(MeadowVol(f + 1, 0.222f, 0.028f, s * 0.092f, 0.245f, 0.022f, s * 0.092f, 0.032f, 0.024f, 1f, 1f, 0.012f))
        val h = if (s < 0) B_LEG + 4 else B_LEG + 6
        add(MeadowVol(h, -0.290f, 0.47f, s * 0.090f, -0.325f, 0.27f, s * 0.098f, 0.105f, 0.046f, 1f, 1f, 0.06f))
        add(MeadowVol(h + 1, -0.325f, 0.27f, s * 0.098f, -0.318f, 0.045f, s * 0.098f, 0.040f, 0.029f, 1f, 1f, 0.02f))
        add(MeadowVol(h + 1, -0.318f, 0.028f, s * 0.098f, -0.293f, 0.022f, s * 0.098f, 0.032f, 0.024f, 1f, 1f, 0.012f))
    }
    add(MeadowVol(B_TAIL, -0.440f, 0.615f, 0f, -0.530f, 0.520f, 0f, 0.040f, 0.034f, 1f, 1f, 0.03f))
}

private fun MeadowVol.dist(x: Float, y: Float, z: Float): Float {
    val ex = bx - ax; val ey = by - ay; val ez = bz - az
    val t = mClamp(((x - ax) * ex + (y - ay) * ey + (z - az) * ez) / (ex * ex + ey * ey + ez * ez + 1e-9f))
    val r = mMix(ra, rb, t)
    val dx = x - ax - ex * t; val dy = (y - ay - ey * t) / sy; val dz = (z - az - ez * t) / sz
    return (sqrt(dx * dx + dy * dy + dz * dz) - r) * min(1f, min(sy, sz) * 1.1f)
}

private fun sheepField(x: Float, y: Float, z: Float): Float {
    var d = 9f
    for (v in Volumes) {
        val e = v.dist(x, y, z)
        val h = mClamp(0.5f + 0.5f * (d - e) / v.k)
        d = mMix(d, e, h) - v.k * h * (1f - h)
    }
    // the fleece is never perfectly smooth
    if (y > 0.36f && x < 0.40f) d -= 0.010f * (mNoise(x * 13f + 9f, z * 13f + y * 9f, 4) - 0.5f) * mStep(0.36f, 0.45f, y)
    return d
}

private class MeadowMesh(val vertices: ByteBuffer, val indices: ByteBuffer, val count: Int, val stride: Int)

/** Goes through Buffer, so it also runs on old Android versions. */
private fun java.nio.Buffer.at(i: Int): java.nio.Buffer { position(i); return this }
private fun direct(n: Int): ByteBuffer = ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder())

/** Turns the volumes into one seamless skin (surface nets), and decides which bones move each point. */
private fun buildSheep(): MeadowMesh {
    val s = 0.0185f
    val x0 = -0.62f; val y0 = -0.03f; val z0 = -0.27f
    val nx = 74; val ny = 51; val nz = 30
    val f = FloatArray(nx * ny * nz)
    for (k in 0 until nz) for (j in 0 until ny) for (i in 0 until nx) f[(k * ny + j) * nx + i] = sheepField(x0 + i * s, y0 + j * s, z0 + k * s)
    val at = IntArray(nx * ny * nz) { -1 }
    val pos = ArrayList<FloatArray>()
    for (k in 0 until nz - 1) for (j in 0 until ny - 1) for (i in 0 until nx - 1) {
        var px = 0f; var py = 0f; var pz = 0f; var n = 0
        val o = (k * ny + j) * nx + i
        fun edge(a: Int, b: Int, ax: Int, ay: Int, az: Int, bx: Int, by: Int, bz: Int) {
            val fa = f[a]; val fb = f[b]
            if ((fa < 0f) == (fb < 0f)) return
            val t = fa / (fa - fb); px += mMix(ax.toFloat(), bx.toFloat(), t); py += mMix(ay.toFloat(), by.toFloat(), t); pz += mMix(az.toFloat(), bz.toFloat(), t); n++
        }
        val dy = nx; val dz = nx * ny
        for (a in 0..1) for (b in 0..1) {
            edge(o + a * dy + b * dz, o + 1 + a * dy + b * dz, 0, a, b, 1, a, b)
            edge(o + a + b * dz, o + a + dy + b * dz, a, 0, b, a, 1, b)
            edge(o + a + b * dy, o + a + b * dy + dz, a, b, 0, a, b, 1)
        }
        if (n > 0) { at[o] = pos.size; pos.add(floatArrayOf(x0 + (i + px / n) * s, y0 + (j + py / n) * s, z0 + (k + pz / n) * s)) }
    }
    val idx = ArrayList<Int>()
    fun quad(a: Int, b: Int, c: Int, d: Int, flip: Boolean) {
        if (a < 0 || b < 0 || c < 0 || d < 0) return
        if (flip) { idx.add(a); idx.add(c); idx.add(b); idx.add(b); idx.add(c); idx.add(d) } else { idx.add(a); idx.add(b); idx.add(c); idx.add(b); idx.add(d); idx.add(c) }
    }
    for (k in 1 until nz - 1) for (j in 1 until ny - 1) for (i in 1 until nx - 1) {
        val o = (k * ny + j) * nx + i; val dy = nx; val dz = nx * ny
        val a = f[o] < 0f
        if (a != (f[o + 1] < 0f)) quad(at[o - dy - dz], at[o - dz], at[o - dy], at[o], !a)
        if (a != (f[o + dy] < 0f)) quad(at[o - 1 - dz], at[o - 1], at[o - dz], at[o], !a)
        if (a != (f[o + dz] < 0f)) quad(at[o - 1 - dy], at[o - dy], at[o - 1], at[o], !a)
    }
    // position (3f), normal (3f), fur length, bones (4 bytes), weights (4 bytes)
    val stride = 36
    val vb = direct(pos.size * stride)
    val w = FloatArray(BONES)
    for (p in pos) {
        val (x, y, z) = p
        val e = 0.006f
        var gx = sheepField(x + e, y, z) - sheepField(x - e, y, z); var gy = sheepField(x, y + e, z) - sheepField(x, y - e, z); var gz = sheepField(x, y, z + e) - sheepField(x, y, z - e)
        val l = sqrt(gx * gx + gy * gy + gz * gz) + 1e-9f; gx /= l; gy /= l; gz /= l
        w.fill(0f)
        for (v in Volumes) { val d = max(0f, v.dist(x, y, z)); val q = exp(-(d / (v.k * 0.55f)).pow(1.3f)); if (q > w[v.bone]) w[v.bone] = q }
        val top = w.indices.sortedByDescending { w[it] }.take(4)
        val sum = top.sumOf { w[it].toDouble() }.toFloat()
        // wool: long on the body, short on the legs, almost none on the face and ears
        val fur = mMix(0.16f, 1f, mStep(0.20f, 0.42f, y)) * mMix(1f, 0.10f, mStep(0.46f, 0.55f, x)) * (if (w[B_EAR] + w[B_EAR + 1] > 0.35f) 0.12f else 1f)
        vb.putFloat(x).putFloat(y).putFloat(z).putFloat(gx).putFloat(gy).putFloat(gz).putFloat(fur)
        for (b in top) vb.put(b.toByte())
        var left = 255
        for (q in 0..3) { val v = if (q == 3) left else min(left, (w[top[q]] / sum * 255f).roundToInt()); left -= v; vb.put(v.toByte()) }
    }
    vb.at(0)
    val ib = direct(idx.size * 2); idx.forEach { ib.putShort(it.toShort()) }; ib.at(0)
    return MeadowMesh(vb, ib, idx.size, stride)
}

// ---------------------------------------------------------------- the grass: every blade is real geometry

private const val CHUNK = 1.75f                 // metres
private const val FIELD_X = 4                // chunks across
private const val FIELD_Z = 9                // chunks deep
private const val BLADES = 3600              // per chunk
private const val BLADE_VERTS = 7
private const val GRASS_STRIDE = 12
private const val FIELD_LEFT = -FIELD_X * CHUNK / 2f
private const val FIELD_TOP = -8.6f

private class MeadowLawn(val vertices: ByteBuffer, val indices: ByteBuffer, val chunkBytes: Int, val indexCount: Int)

private fun buildLawn(): MeadowLawn {
    val chunkBytes = BLADES * BLADE_VERTS * GRASS_STRIDE
    val vb = direct(chunkBytes * FIELD_X * FIELD_Z)
    fun work(cz: Int, cx: Int) {
        val out = vb.duplicate().order(ByteOrder.nativeOrder()); out.at((cz * FIELD_X + cx) * chunkBytes)
        val r = Random(cz * 131 + cx * 17 + 5)
        var left = BLADES
        while (left > 0) {
            // a tuft
            val tx = FIELD_LEFT + (cx + r.nextFloat()) * CHUNK; val tz = FIELD_TOP + (cz + r.nextFloat()) * CHUNK
            val rich = mNoise(tx * 1.1f + 40f, tz * 1.1f + 40f, 7) * 0.65f + mNoise(tx * 2.7f + 9f, tz * 2.7f + 9f, 8) * 0.35f
            // the worn path the first three stand on
            val along = tx * 0.45f + tz * 0.89f; val across = abs(tx * 0.89f - tz * 0.45f - 0.10f + 0.22f * sin(along * 1.3f))
            val path = (1f - mStep(0.35f, 1.05f, across)) * mStep(-4.6f, -2.4f, along) * (1f - mStep(2.0f, 4.0f, along))
            val tall = r.nextFloat() < mMix(0.74f, 0.07f, path) * mStep(0.22f, 0.52f, rich)
            val size = if (tall) mMix(0.16f, 0.27f, r.nextFloat()) * mMix(0.80f, 1.12f, rich) else mMix(0.075f, 0.150f, r.nextFloat()) * mMix(1f, 0.62f, path)
            val n = min(left, if (tall) 22 + r.nextInt(14) else 14 + r.nextInt(10))
            left -= n
            val hue = r.nextFloat()
            val spread = if (tall) 0.045f else 0.085f
            for (b in 0 until n) {
                val a = r.nextFloat() * TAU; val dx = cos(a); val dz = sin(a)
                val rr = sqrt(r.nextFloat()) * spread
                val bx = tx + dx * rr; val bz = tz + dz * rr
                val inner = r.nextFloat()
                val len = size * mMix(0.62f, 1.08f, r.nextFloat())
                val lean = mMix(0.22f, 1.10f, inner) * (if (tall) 1f else 1.1f)      // radians away from upright at the tip, times 1.x
                val half = (if (tall) 0.0074f else 0.0062f) * mMix(0.75f, 1.25f, r.nextFloat())
                val twist = (r.nextFloat() - 0.5f) * 0.9f
                val wx = -sin(a + twist); val wz = cos(a + twist)
                val h = ((mClamp(hue * 0.65f + r.nextFloat() * 0.35f)) * 127f).roundToInt()
                var px = 0f; var py = 0f                                                  // along the lean, and up
                for (seg in 0..3) {
                    val t = seg / 3f
                    val ang = lean * (0.35f + 1.25f * t)
                    if (seg > 0) { val m = lean * (0.35f + 1.25f * (t - 0.166f)); px += sin(m) * len / 3f; py += cos(m) * len / 3f }
                    // normal: at right angles to the blade, pointing up and out
                    val nx = -cos(ang) * dx; val ny = sin(ang); val nz = -cos(ang) * dz
                    val wide = half * when (seg) { 0 -> 0.75f; 1 -> 1f; 2 -> 0.80f; else -> 0f }
                    val x = bx + dx * px; val z = bz + dz * px
                    for (side in if (seg == 3) intArrayOf(0) else intArrayOf(-1, 1)) {
                        out.putShort(((x + wx * wide * side) / 12f * 32767f).roundToInt().toShort())
                        out.putShort((max(0f, py) * 32767f).roundToInt().toShort())
                        out.putShort(((z + wz * wide * side) / 12f * 32767f).roundToInt().toShort())
                        out.putShort((t * 32767f).roundToInt().toShort())
                        // slightly rounded across
                        val qx = nx + wx * side * 0.45f; val qz = nz + wz * side * 0.45f; val ql = 1f / sqrt(qx * qx + ny * ny + qz * qz + 1e-6f)
                        out.put((qx * ql * 127f).roundToInt().toByte()); out.put((ny * ql * 127f).roundToInt().toByte()); out.put((qz * ql * 127f).roundToInt().toByte()); out.put(h.toByte())
                    }
                }
            }
        }
    }
    val threads = (0 until 3).map { k -> Thread { for (c in 0 until FIELD_X * FIELD_Z) if (c % 3 == k) work(c / FIELD_X, c % FIELD_X) }.also { it.start() } }
    threads.forEach { it.join() }
    vb.at(0)
    val ib = direct(BLADES * 15 * 2)
    for (b in 0 until BLADES) { val o = b * BLADE_VERTS; for (i in intArrayOf(0, 1, 2, 1, 3, 2, 2, 3, 4, 3, 5, 4, 4, 5, 6)) ib.putShort((o + i).toShort()) }
    ib.at(0)
    return MeadowLawn(vb, ib, chunkBytes, BLADES * 15)
}

/** A cube of curls: r = woolly bumps, g = fine strands. It repeats in all directions. */
private const val WOOL = 48
private fun buildWool(): ByteBuffer {
    val b = direct(WOOL * WOOL * WOOL * 4)
    val cells = 7
    val fx = FloatArray(cells * cells * cells * 3) { mHash(it, 3, 5) }
    for (z in 0 until WOOL) for (y in 0 until WOOL) for (x in 0 until WOOL) {
        val px = x * cells / WOOL.toFloat(); val py = y * cells / WOOL.toFloat(); val pz = z * cells / WOOL.toFloat()
        var best = 9f; var second = 9f
        for (k in -1..1) for (j in -1..1) for (i in -1..1) {
            val cx = floor(px).toInt() + i; val cy = floor(py).toInt() + j; val cz = floor(pz).toInt() + k
            val o = ((Math.floorMod(cz, cells) * cells + Math.floorMod(cy, cells)) * cells + Math.floorMod(cx, cells)) * 3
            val dx = cx + fx[o] - px; val dy = cy + fx[o + 1] - py; val dz = cz + fx[o + 2] - pz
            val d = dx * dx + dy * dy + dz * dz
            if (d < best) { second = best; best = d } else if (d < second) second = d
        }
        val bump = mClamp(1f - sqrt(best) * 0.95f)
        val fine = mHash(x / 2, y / 2, z / 2) * 0.5f + mHash(x, y, z + 99) * 0.5f
        val gap = mClamp((sqrt(second) - sqrt(best)) * 2.2f)
        b.put((bump * 255f).toInt().toByte()).put((fine * 255f).toInt().toByte()).put((gap * 255f).toInt().toByte()).put(-1)
    }
    b.at(0)
    return b
}

/** Everything heavy, made once per app start, away from the main thread. */
private class MeadowParts(val sheep: MeadowMesh, val lawn: MeadowLawn, val wool: ByteBuffer)
private val meadowParts: MeadowParts by lazy {
    var s: MeadowMesh? = null; var w: ByteBuffer? = null
    val a = Thread { s = buildSheep() }.also { it.start() }; val b = Thread { w = buildWool() }.also { it.start() }
    val l = buildLawn(); a.join(); b.join()
    MeadowParts(s!!, l, w!!)
}

// ---------------------------------------------------------------- the flock: how they move and what they feel like doing

private enum class MeadowMind { GRAZE, LOOK, WALK, RUN, HOP, BUTT, COME }

private class MeadowSheep(val id: Int, val size: Float, var x: Float, var z: Float, var heading: Float) {
    val homeX = x; val homeZ = z; val homeHeading = heading
    val rnd = Random(id * 77 + 3)
    var speed = 0f; var want = 0f; var phase = rnd.nextFloat(); var gait = 0f
    var y = 0f; var vy = 0f; var hops = 0; var pause = 0f; var spin = 0f
    var mind = MeadowMind.GRAZE; var left = rnd.nextFloat() * 4f; var tx = x; var tz = z
    var friend: MeadowSheep? = null; var lead = false; var round = 0; var step = 0f
    // the pose eases towards these
    var neck = -0.9f; var neckTo = -0.9f; var look = 0f; var lookTo = 0f; var nod = 0f; var nodTo = 0f; var bend = 0f; var tilt = 0f; var tiltTo = 0f; var squash = 0f
    var earL = 0f; var earR = 0f; var earNext = rnd.nextFloat() * 3f; var wag = 0f; var nextLook = rnd.nextFloat() * 3f
    var reach = 0f; var legs = 1f
    val lamb get() = size < 0.7f
    val bones = FloatArray(BONES * 12)

    fun home() { x = homeX; z = homeZ; heading = homeHeading; speed = 0f; want = 0f; y = 0f; vy = 0f; hops = 0; mind = MeadowMind.GRAZE; left = 2f + id; friend = null; bend = 0f; spin = 0f; reach = 0f }
}

private class MeadowFlock {
    val all = listOf(
        // the three from the picture
        MeadowSheep(0, 0.80f, 0.36f, -1.27f, 0.99f), MeadowSheep(1, 0.90f, 0.46f, 0.02f, 1.97f), MeadowSheep(2, 0.86f, -0.76f, 0.64f, -0.47f),
        // they join in full screen
        MeadowSheep(3, 0.58f, -3.6f, -2.6f, 0.2f), MeadowSheep(4, 0.55f, -3.9f, -1.9f, 0.1f), MeadowSheep(5, 0.88f, 3.7f, 1.9f, 3.0f),
        MeadowSheep(6, 0.62f, 3.9f, 3.1f, 3.3f), MeadowSheep(7, 0.92f, -3.8f, 4.2f, -0.2f),
    )
    var playing = false; private set
    var clock = 0f
    // where they may roam
    private val minX = -2.0f; private val maxX = 1.9f; private val minZ = -4.7f; private val maxZ = 4.6f
    private var nextGame = 2.6f
    private var nextBaa = 3.2f
    val seen get() = if (playing) all.size else 3
    var fleeing = false; private set

    fun play(on: Boolean) {
        playing = on
        fleeing = false
        all.forEach { it.home() }
        nextGame = 2.6f
        nextBaa = 3.2f
        if (on) {
            for (i in 0..2) { all[i].mind = MeadowMind.LOOK; all[i].left = 1.2f + i * 0.7f }
            send(all[3], MeadowMind.RUN, -1.1f, -3.3f); send(all[4], MeadowMind.RUN, -0.3f, -3.9f); send(all[5], MeadowMind.WALK, 1.35f, 2.1f); send(all[6], MeadowMind.RUN, 0.3f, 2.9f); send(all[7], MeadowMind.WALK, -1.2f, 3.7f)
        }
    }

    private fun send(s: MeadowSheep, m: MeadowMind, x: Float, z: Float) { s.mind = m; s.tx = mClamp(x, minX, maxX); s.tz = mClamp(z, minZ, maxZ); s.left = 14f }

    /** The session is closing: every sheep bolts outward, off the screen. */
    fun flee() {
        if (fleeing || !playing) return
        fleeing = true
        for (s in all) {
            s.friend = null; s.lead = false; s.mind = MeadowMind.RUN
            var dx = s.x; var dz = s.z - 0.4f
            val l = hypot(dx, dz)
            if (l < 0.45f) {
                val a = s.heading + if (s.id % 2 == 0) 0.65f else -0.65f
                dx = cos(a); dz = sin(a)
            }
            val d = hypot(dx, dz).coerceAtLeast(0.01f)
            s.tx = s.x + dx / d * 14f; s.tz = s.z + dz / d * 14f
            s.left = 30f; s.speed = max(s.speed, 1.80f)
        }
    }

    private fun roam(s: MeadowSheep, far: Float) {
        for (k in 0..11) {
            val a = s.heading + (s.rnd.nextFloat() - 0.5f) * (if (k < 6) 2.6f else TAU); val d = far * (0.5f + 0.6f * s.rnd.nextFloat())
            s.tx = s.x + cos(a) * d; s.tz = s.z + sin(a) * d
            if (s.tx in minX..maxX && s.tz in minZ..maxZ && all.none { it !== s && hypot(it.x - s.tx, it.z - s.tz) < 0.95f } && pegX.indices.none { hypot(pegX[it] - s.tx, pegZ[it] - s.tz) < 0.60f }) return
        }
        s.tx = mMix(minX, maxX, s.rnd.nextFloat()); s.tz = mMix(minZ, maxZ, s.rnd.nextFloat())
    }

    /** A finger on the meadow. True when a sheep was touched. */
    fun touch(x: Float, z: Float): Boolean {
        val near = all.minBy { hypot(it.x - x, it.z - z) }
        if (hypot(near.x - x, near.z - z) < 0.50f) {
            near.friend?.friend = null; near.friend = null
            near.mind = MeadowMind.HOP; MeadowSound.play(Sfx.WHOOP); near.hops = 2 + near.rnd.nextInt(3); near.pause = 0f; near.spin = (near.rnd.nextFloat() - 0.5f) * 2.4f
            all.filter { it !== near && it.mind == MeadowMind.GRAZE && hypot(it.x - near.x, it.z - near.z) < 2.2f }.forEach { it.mind = MeadowMind.LOOK; it.left = 1.6f + it.rnd.nextFloat(); face(it, near) }
            return true
        }
        all.sortedBy { hypot(it.x - x, it.z - z) }.take(3).forEachIndexed { i, s ->
            s.friend?.friend = null; s.friend = null
            val a = atan2(s.z - z, s.x - x); send(s, MeadowMind.COME, x + cos(a) * (0.55f + 0.1f * i), z + sin(a) * (0.55f + 0.1f * i)); s.left = 9f
        }
        return false
    }

    private fun face(s: MeadowSheep, o: MeadowSheep) { s.lookTo = mClamp(mWrap(atan2(o.z - s.z, o.x - s.x) - s.heading), -1.05f, 1.05f) }

    private fun next(s: MeadowSheep) {
        s.friend = null
        val r = s.rnd.nextFloat(); val fun0 = if (s.lamb) 0.42f else 0.10f
        when {
            r < fun0 * 0.55f -> { s.mind = MeadowMind.HOP; s.hops = 1 + s.rnd.nextInt(4); s.pause = 0f; s.spin = (s.rnd.nextFloat() - 0.5f) * 2.2f }
            r < fun0 -> { roam(s, 2.6f); s.mind = MeadowMind.RUN; s.left = 6f }
            r < fun0 + 0.26f -> { roam(s, 1.7f); s.mind = MeadowMind.WALK; s.left = 9f }
            r < fun0 + 0.40f -> { s.mind = MeadowMind.LOOK; s.left = 1.6f + 2.2f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 1.8f }
            else -> { s.mind = MeadowMind.GRAZE; s.left = (if (s.lamb) 2f else 4f) + 4f * s.rnd.nextFloat() }
        }
    }

    /** Now and then two of them start something together: tag, or a friendly head bump. */
    private fun game() {
        val free = all.filter { it.friend == null && it.mind != MeadowMind.HOP && it.mind != MeadowMind.COME && it.x in minX - 0.3f..maxX + 0.3f }
        if (free.size < 2) return
        val a = free.sortedBy { it.size + 0.5f * it.rnd.nextFloat() }.first(); val b = free.filter { it !== a }.minBy { hypot(it.x - a.x, it.z - a.z) + 0.8f * it.size }
        a.friend = b; b.friend = a
        if (a.rnd.nextFloat() < 0.58f) {
            a.lead = true; b.lead = false; a.round = 3 + a.rnd.nextInt(3); a.mind = MeadowMind.RUN; b.mind = MeadowMind.RUN; a.left = 13f; b.left = 13f; roam(a, 2.4f)
        } else {
            a.round = 2 + a.rnd.nextInt(2); b.round = a.round; a.mind = MeadowMind.BUTT; b.mind = MeadowMind.BUTT; a.left = 12f; b.left = 12f; a.lead = true; b.lead = false; a.step = 0f; b.step = 0f
        }
    }

    fun step(dt: Float) {
        clock += dt
        if (playing && !fleeing) {
            nextGame -= dt; if (nextGame < 0f) { game(); nextGame = 3.2f + 3.5f * all[0].rnd.nextFloat() }
            nextBaa -= dt
            if (nextBaa < 0f) {
                val r = all[0].rnd
                MeadowSound.play(Sfx.BAA, 0.92f + 0.18f * r.nextFloat(), 0.16f + 0.04f * r.nextFloat())
                nextBaa = 3.8f + 5.2f * r.nextFloat()
            }
        }
        for (i in 0 until seen) if (playing) think(all[i], dt) else rest(all[i], dt)
        if (playing) { if (!fleeing) apart(); aside() }
        for (i in 0 until seen) { move(all[i], dt); pose(all[i]) }
    }

    /** Cover: they stay where they are in the picture and hardly move. */
    private fun rest(s: MeadowSheep, dt: Float) {
        s.want = 0f; s.left -= dt
        if (s.left < 0f) {
            if (s.mind == MeadowMind.GRAZE && s.rnd.nextFloat() < 0.35f) { s.mind = MeadowMind.LOOK; s.left = 2.5f + 2f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 0.9f } else { s.mind = MeadowMind.GRAZE; s.left = 3f + 3f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 0.45f }
        }
        s.neckTo = if (s.mind == MeadowMind.LOOK) -0.30f else -0.86f - 0.10f * sin(clock * 0.7f + s.id * 2f)
        s.nodTo = if (s.mind == MeadowMind.LOOK) -0.05f else 0.10f + 0.05f * sin(clock * 5.2f + s.id)
        s.reach = 0.35f
    }

    private fun steer(s: MeadowSheep, dt: Float, top: Float, stop: Float): Boolean {
        val dx = s.tx - s.x; val dz = s.tz - s.z; val d = hypot(dx, dz)
        if (d < stop) { s.want = 0f; return true }
        var gx = dx / d; var gz = dz / d
        for (o in all) if (o !== s) {
            val ox = s.x - o.x; val oz = s.z - o.z; val q = hypot(ox, oz) + 1e-4f
            val room = 0.80f + 0.18f * s.speed
            if (q < room && (o !== s.friend || q < 0.55f)) { val p = (1f - q / room) * 1.7f; gx += ox / q * p - oz / q * p * 0.5f; gz += oz / q * p + ox / q * p * 0.5f }
        }
        for (i in pegX.indices) {
            val ox = s.x - pegX[i]; val oz = s.z - pegZ[i]; val q = hypot(ox, oz) + 1e-4f; val room = 0.62f + 0.16f * s.speed
            if (q < room && ox * dx + oz * dz < 0f) { val p = (1f - q / room) * 2.0f; val side = if (dx * oz - dz * ox < 0f) -1f else 1f; gx += ox / q * p * 0.5f - dz / d * p * side; gz += oz / q * p * 0.5f + dx / d * p * side }
        }
        val e = mWrap(atan2(gz, gx) - s.heading)
        val rate = (1.5f + 1.1f * s.speed) * (if (s.lamb) 1.35f else 1f)
        val turn = mClamp(e * 3.2f, -rate, rate)
        s.heading = mWrap(s.heading + turn * dt)
        s.bend = mMix(s.bend, mClamp(turn * 0.13f, -0.30f, 0.30f), mClamp(dt * 4f))
        s.want = top * (1f - 0.72f * mStep(0.5f, 2.2f, abs(e))) * mMix(0.35f, 1f, mStep(0f, 0.7f, d - stop))
        return false
    }

    private fun think(s: MeadowSheep, dt: Float) {
        s.left -= dt
        s.reach = if (s.mind == MeadowMind.GRAZE) 1f else 0f
        if (s.mind != MeadowMind.WALK && s.mind != MeadowMind.RUN && s.mind != MeadowMind.COME && s.mind != MeadowMind.BUTT) s.bend *= 1f - mClamp(dt * 2f)
        when (s.mind) {
            MeadowMind.GRAZE -> {
                s.neckTo = -1.22f + 0.06f * sin(clock * 0.9f + s.id); s.nodTo = 0.32f + 0.07f * sin(clock * 6.5f + s.id * 1.7f)
                s.nextLook -= dt; if (s.nextLook < 0f) { s.nextLook = 1.2f + 2f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 0.9f; s.step = if (s.rnd.nextFloat() < 0.6f) 0.8f else 0f }
                s.step -= dt; s.want = if (s.step > 0f) 0.16f else 0f
                if (s.left < 0f) next(s)
            }
            MeadowMind.LOOK -> {
                s.want = 0f; s.neckTo = -0.12f; s.nodTo = -0.06f
                s.nextLook -= dt; if (s.nextLook < 0f) { s.nextLook = 1f + 1.6f * s.rnd.nextFloat(); s.lookTo = (s.rnd.nextFloat() - 0.5f) * 1.7f }
                if (s.left < 0f) next(s)
            }
            MeadowMind.WALK -> { s.neckTo = -0.36f; s.nodTo = 0f; s.lookTo = 0f; if (steer(s, dt, 0.42f, 0.18f) || s.left < 0f) { s.mind = MeadowMind.GRAZE; s.left = 3f + 5f * s.rnd.nextFloat() } }
            MeadowMind.COME -> { s.neckTo = -0.16f; s.nodTo = 0f; s.lookTo = 0f; if (steer(s, dt, 1.25f, 0.16f) || s.left < 0f) { s.mind = MeadowMind.LOOK; s.left = 2.2f + 2f * s.rnd.nextFloat() } }
            MeadowMind.RUN -> {
                s.neckTo = -0.10f; s.nodTo = 0.02f; s.lookTo = 0f
                val f = s.friend
                val top = (if (s.lamb) 2.05f else 1.70f) * (if (fleeing) 2.30f else 1f)
                if (f == null) { if (steer(s, dt, top, 0.35f) || s.left < 0f) next(s) } else if (s.lead) {
                    if (steer(s, dt, top, 0.55f)) { if (--s.round <= 0) s.left = -1f else roam(s, 2.4f) }
                    if (s.left < 0f) { f.friend = null; f.mind = MeadowMind.LOOK; f.left = 1f; s.friend = null; s.mind = MeadowMind.HOP; s.hops = 2; s.pause = 0.1f; s.spin = 1.2f }
                } else {
                    s.tx = f.x - cos(f.heading) * 0.75f; s.tz = f.z - sin(f.heading) * 0.75f
                    steer(s, dt, top * 1.02f, 0.12f); if (s.left < 0f) { s.friend = null; next(s) }
                }
            }
            MeadowMind.HOP -> {
                s.want = 0.30f; s.neckTo = 0.02f; s.nodTo = -0.05f; s.lookTo = 0f
                if (s.y <= 0f && s.vy <= 0f) {
                    s.pause -= dt
                    if (s.pause < 0.10f) s.squash = max(s.squash, 0.7f)
                    if (s.pause <= 0f) { if (s.hops-- > 0) { s.vy = 1.75f + 0.55f * s.rnd.nextFloat(); s.y = 0.001f; s.pause = 0.17f + 0.12f * s.rnd.nextFloat(); s.tiltTo = (s.rnd.nextFloat() - 0.4f) * 0.55f } else { s.spin = 0f; next(s) } }
                } else s.heading = mWrap(s.heading + s.spin * dt)
            }
            MeadowMind.BUTT -> {
                val f = s.friend
                if (f == null) { next(s); return }
                val dx = f.x - s.x; val dz = f.z - s.z; val d = hypot(dx, dz); val gap = 0.60f * (s.size + f.size)
                val e = mWrap(atan2(dz, dx) - s.heading)
                s.neckTo = -0.62f; s.nodTo = -0.42f; s.lookTo = mClamp(e, -0.5f, 0.5f)
                if (d > gap + 0.55f && s.step <= 0f) { s.tx = f.x; s.tz = f.z; steer(s, dt, 0.95f, 0.1f) } else {
                    s.heading = mWrap(s.heading + mClamp(e * 4f, -2.2f, 2.2f) * dt); s.bend *= 1f - mClamp(dt * 4f)
                    if (abs(e) < 0.35f) s.step += dt
                    // back off, wait, charge, bump
                    val c = s.step
                    s.want = if (c < 0.75f) (if (d < gap + 0.42f) -0.34f else 0f) else if (c < 1.05f) 0f else 1.15f
                    if (c >= 1.05f && d <= gap) {
                        s.speed = -0.55f; f.speed = -0.55f; s.squash = 1f; f.squash = 1f; s.neck -= 0.16f; f.neck -= 0.16f; s.step = 0.02f; f.step = 0.02f
                        s.round--; f.round = s.round
                        if (s.round <= 0) { s.left = -1f }
                    }
                    if (c > 3f) s.left = -1f
                }
                if (s.left < 0f) { f.friend = null; s.friend = null; f.mind = MeadowMind.LOOK; f.left = 1.2f; s.mind = if (s.lamb) MeadowMind.HOP else MeadowMind.LOOK; s.hops = 2; s.pause = 0.2f; s.left = 1.5f }
            }
        }
    }

    /** Two soft circles per sheep keep them from walking through each other. */
    private fun apart() {
        for (i in all.indices) for (j in i + 1 until all.size) {
            val a = all[i]; val b = all[j]
            for (p in intArrayOf(-1, 1)) for (q in intArrayOf(-1, 1)) {
                val ax = a.x + cos(a.heading) * 0.20f * p * a.size; val az = a.z + sin(a.heading) * 0.20f * p * a.size
                val bx = b.x + cos(b.heading) * 0.20f * q * b.size; val bz = b.z + sin(b.heading) * 0.20f * q * b.size
                val d = hypot(ax - bx, az - bz) + 1e-4f; val r = 0.225f * (a.size + b.size)
                if (d < r) { val k = (r - d) * 0.22f / d; a.x += (ax - bx) * k; a.z += (az - bz) * k; b.x -= (ax - bx) * k; b.z -= (az - bz) * k }
            }
        }
    }

    /** Nobody walks through a peg: rump, chest and head are kept beside it. */
    private fun aside() {
        for (s in all) for (i in pegX.indices) for (k in 0..2) {
            val o = (if (k == 0) -0.20f else if (k == 1) 0.20f else 0.50f) * s.size; val r = (if (k == 2) 0.14f else 0.27f) * s.size + 0.05f
            val dx = s.x + cos(s.heading) * o - pegX[i]; val dz = s.z + sin(s.heading) * o - pegZ[i]; val d = hypot(dx, dz) + 1e-4f
            if (d < r) { val f = (r - d) * 0.35f / d; s.x += dx * f; s.z += dz * f }
        }
    }

    private fun move(s: MeadowSheep, dt: Float) {
        s.speed += mClamp(s.want - s.speed, -3.6f * dt, 2.6f * dt)
        s.x += cos(s.heading) * s.speed * dt; s.z += sin(s.heading) * s.speed * dt
        s.gait = mMix(s.gait, mStep(0.75f, 1.45f, s.speed), mClamp(dt * 5f))
        val stride = mMix(0.50f, 1.18f, s.gait) * s.size
        s.phase += s.speed * dt / stride; s.phase -= floor(s.phase)
        s.legs = mMix(s.legs, mClamp(abs(s.speed) / 0.30f), mClamp(dt * 7f))
        if (s.y > 0f || s.vy > 0f) { s.vy -= 9.0f * dt; s.y += s.vy * dt; if (s.y <= 0f) { s.y = 0f; s.vy = 0f; s.squash = 1f; s.tiltTo = 0f } }
        s.squash *= exp(-dt * 7f)
        val k = mClamp(dt * 4.2f); val kk = mClamp(dt * 7f)
        s.neck = mMix(s.neck, s.neckTo, k); s.look = mMix(s.look, s.lookTo, mClamp(dt * 3f)); s.nod = mMix(s.nod, s.nodTo, kk); s.tilt = mMix(s.tilt, s.tiltTo, kk)
        // ears flick, the tail wiggles
        s.earNext -= dt
        if (s.earNext < 0f) { if (s.rnd.nextBoolean()) s.earL = 1f else s.earR = 1f; if (s.rnd.nextFloat() < 0.4f) s.wag = 1f; s.earNext = 0.9f + 3.2f * s.rnd.nextFloat() }
        s.earL *= exp(-dt * 3.4f); s.earR *= exp(-dt * 3.4f); s.wag *= exp(-dt * 1.1f)
    }

    private val t1 = FloatArray(12); private val t2 = FloatArray(12); private val rootM = FloatArray(12)

    private fun pose(s: MeadowSheep) {
        val b = s.bones; val g = s.gait; val p = s.phase * TAU; val w = s.legs * (1f - g)
        val air = mClamp(s.y * 5f)
        val breath = sin(clock * 2.1f + s.id * 1.3f)
        val bob = (0.010f * sin(p * 2f) * w + 0.052f * max(0f, sin(p + 0.6f)) * g * s.legs - 0.045f * s.squash) + 0.0025f * breath
        val c = cos(s.heading); val n = sin(s.heading); val z = s.size
        rootM[0] = c * z; rootM[1] = 0f; rootM[2] = -n * z; rootM[3] = s.x; rootM[4] = 0f; rootM[5] = z; rootM[6] = 0f; rootM[7] = s.y + bob * z; rootM[8] = n * z; rootM[9] = 0f; rootM[10] = c * z; rootM[11] = s.z
        // gallop rocking, and leaning into the turn
        MeadowRig.turn(t1, 0f, 0.42f, 0f, 0f, 0.115f * sin(p) * g * s.legs + s.tilt * air - 0.05f * s.reach, -s.bend * 0.45f * g + 0.030f * sin(p) * w)
        MeadowRig.mul(rootM, 0, t1, 0, t2, 0)
        System.arraycopy(t2, 0, rootM, 0, 12)
        val sway = 0.050f * sin(p) * w
        MeadowRig.turn(t1, 0f, 0.52f, 0f, -s.bend * 0.85f - sway, -0.055f * sin(p + 0.9f) * g * s.legs, 0f); MeadowRig.mul(rootM, 0, t1, 0, b, B_REAR * 12)
        MeadowRig.turn(t1, 0f, 0.52f, 0f, s.bend * 0.85f + sway, 0.055f * sin(p + 0.9f) * g * s.legs, 0f); MeadowRig.mul(rootM, 0, t1, 0, b, B_FRONT * 12)
        val drop = s.neck + 0.035f * sin(p * 2f + 0.5f) * w - 0.12f * sin(p) * g * s.legs
        MeadowRig.turn(t1, 0.27f, 0.60f, 0f, s.look * 0.55f + s.bend * 0.6f, drop, 0f); MeadowRig.mul(b, B_FRONT * 12, t1, 0, b, B_NECK * 12)
        // the head stays roughly level while the neck goes down
        MeadowRig.turn(t1, 0.45f, 0.755f, 0f, s.look * 0.55f, -drop * 0.42f + s.nod - 0.10f, s.look * 0.10f); MeadowRig.mul(b, B_NECK * 12, t1, 0, b, B_HEAD * 12)
        for (e in 0..1) {
            val q = if (e == 0) s.earL else s.earR; val side = if (e == 0) -1f else 1f
            MeadowRig.turn(t1, 0.452f, 0.800f, side * 0.062f, side * (-0.12f + 0.55f * q * sin(clock * 24f)) - side * 0.5f * g * s.legs, 0f, side * (0.10f - 0.30f * q + 0.35f * air)); MeadowRig.mul(b, B_HEAD * 12, t1, 0, b, (B_EAR + e) * 12)
        }
        MeadowRig.turn(t1, -0.42f, 0.61f, 0f, 0.55f * s.wag * sin(clock * 21f) + 0.06f * sin(clock * 1.7f + s.id), -0.55f * (g * s.legs + air), 0f); MeadowRig.mul(b, 0, t1, 0, b, B_TAIL * 12)
        for (l in 0..3) {                                        // front left, front right, hind left, hind right
            val hind = l > 1; val side = if (l % 2 == 0) -1f else 1f
            val walkAt = when (l) { 0 -> 0.25f; 1 -> 0.75f; 2 -> 0f; else -> 0.5f }
            val runAt = when (l) { 0 -> 0.02f; 1 -> 0.10f; 2 -> 0.52f; else -> 0.60f }
            var q = s.phase + mMix(walkAt, runAt, if (g > 0.5f) 1f else 0f); q -= floor(q)
            val duty = mMix(0.62f, 0.38f, g); val amp = mMix(0.30f, 0.74f, g)
            var a: Float; var lift: Float
            if (q < duty) { a = amp * (1f - 2f * q / duty); lift = 0f } else { val u = (q - duty) / (1f - duty); a = amp * (-1f + 2f * u * u * (3f - 2f * u)); lift = sin(u * PI.toFloat()) }
            a *= s.legs; lift *= s.legs
            // in the air: legs stretched, stiff like a lamb's
            a = mMix(a, if (hind) -0.38f else 0.40f, air * (if (g > 0.4f) 0.3f else 1f)); lift = mMix(lift, 0.25f, air)
            val crouch = 0.45f * s.squash
            val fold = lift * mMix(0.75f, 1.30f, g) + crouch
            val hx = if (hind) -0.290f else 0.215f; val kx = if (hind) -0.325f else 0.222f; val ky = if (hind) 0.27f else 0.25f
            MeadowRig.turn(t1, hx, 0.46f, side * 0.09f, 0f, a + (if (hind) -fold * 0.35f else fold * 0.45f), 0f); MeadowRig.mul(b, (if (hind) B_REAR else B_FRONT) * 12, t1, 0, b, (B_LEG + l * 2) * 12)
            MeadowRig.turn(t1, kx, ky, side * 0.095f, 0f, if (hind) fold * 0.8f else -fold, 0f); MeadowRig.mul(b, (B_LEG + l * 2) * 12, t1, 0, b, (B_LEG + l * 2 + 1) * 12)
        }
    }
}

// ---------------------------------------------------------------- light and surfaces

private const val LIGHT = """#version 300 es
precision highp float;
precision highp sampler2DShadow;
precision mediump sampler3D;
uniform mat4 uSunVP;
uniform vec3 uSun, uEye;
uniform sampler2DShadow uFlockShade, uGrassShade;
uniform float uTexel;
const vec3 SUN = vec3(3.55, 2.85, 1.72);
const vec3 SKY = vec3(0.30, 0.46, 0.58);
const vec3 LAWN = vec3(0.13, 0.26, 0.05);
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
vec3 inSun(vec3 p) { vec4 q = uSunVP * vec4(p, 1.0); return q.xyz * 0.5 + 0.5; }
float soft(sampler2DShadow m, vec3 q, float r, float bias) {
  float e = r * uTexel; q.z -= bias;
  return 0.25 * (texture(m, q + vec3(-0.9, -0.4, 0.0) * vec3(e, e, 1.0)) + texture(m, q + vec3(0.4, -0.9, 0.0) * vec3(e, e, 1.0)) + texture(m, q + vec3(0.9, 0.4, 0.0) * vec3(e, e, 1.0)) + texture(m, q + vec3(-0.4, 0.9, 0.0) * vec3(e, e, 1.0)));
}
// the shadow of a sheep on the grass
float under(vec3 q) { return soft(uFlockShade, q, 3.4, 0.0016); }
vec3 film(vec3 c) { c = (c * (2.51 * c + 0.03)) / (c * (2.43 * c + 0.59) + 0.14); return pow(clamp(c, 0.0, 1.0), vec3(1.0 / 2.2)); }
"""

private const val GRASS_MOVE = """
uniform float uTime;
uniform vec4 uBody[16];
uniform int uBodies;
vec3 sway(vec3 p, float t) {
  // Just a light breeze in the grass; most movement comes from the sheep.
  float gust = 0.5 + 0.5 * sin(p.x * 0.55 - p.z * 0.35 - uTime * 0.75 + 1.6 * sin(p.z * 0.31 + uTime * 0.17));
  float b = t * t * p.y;
  p.x += b * (0.012 + 0.070 * gust) * (0.55 + 0.45 * sin(uTime * 1.9 + p.x * 3.1 + p.z * 2.3));
  p.z += b * (0.006 + 0.040 * gust) * sin(uTime * 1.5 + p.x * 2.2 - p.z * 3.7);
  p.y -= b * 0.022 * gust;
  // hooves and bodies press it down and to the side
  for (int i = 0; i < uBodies; i++) {
    vec4 s = uBody[i];
    vec2 d = p.xz - s.xy; float l = length(d) + 1e-4; float k = (1.0 - smoothstep(s.z * 0.35, s.z, l)) * s.w;
    p.xz += d / l * k * 0.11 * t; p.y *= 1.0 - 0.50 * k;
  }
  return p;
}
"""

private val GrassV = LIGHT + GRASS_MOVE + """
layout(location = 0) in vec4 aPos; layout(location = 1) in vec4 aNor;
uniform mat4 uVP;
out vec3 vP, vN; out vec3 vK; out float vPatchy, vUnder;
void main() {
  vec3 p = vec3(aPos.x * 12.0, aPos.y, aPos.z * 12.0); float t = aPos.w;
  float tall = smoothstep(0.02, 0.24, p.y);
  p = sway(p, t);
  vP = p; vN = aNor.xyz; vK = vec3(t, aNor.w, tall);
  vPatchy = vnoise(p.xz * 0.9 + 3.0);
  vec3 q = inSun(p) - vec3(0.0, 0.0, 0.0016); float e = 2.4 * uTexel; vUnder = 0.5 * (texture(uFlockShade, q + vec3(e, e * 0.5, 0.0)) + texture(uFlockShade, q - vec3(e, e * 0.5, 0.0)));
  gl_Position = uVP * vec4(p, 1.0);
}
"""

private val GrassF = LIGHT + """
in vec3 vP, vN; in vec3 vK; in float vPatchy, vUnder;
out vec4 o;
void main() {
  float t = vK.x, h = vK.y;
  vec3 V = normalize(uEye - vP), N = normalize(vN);
  if (dot(N, V) < 0.0) N = -N;
  float patchy = vPatchy;
  vec3 low = vec3(0.012, 0.050, 0.008), mid = vec3(0.070, 0.230, 0.018), top = vec3(0.180, 0.400, 0.036);
  vec3 a = mix(mix(low, mid, smoothstep(0.0, 0.5, t)), top, smoothstep(0.35, 1.0, t));
  a = mix(a, a * vec3(1.55, 1.12, 0.62), smoothstep(0.55, 1.0, h) * 0.75);
  a = mix(a, a * vec3(0.55, 0.82, 0.90), smoothstep(0.45, 0.0, h) * 0.65);
  a *= mix(0.80, 1.18, patchy);
  float open = mix(0.10, 1.0, max(smoothstep(0.0, 0.135, vP.y), vK.z * smoothstep(0.0, 0.5, t)));
  vec3 q = inSun(vP);
  float f = vUnder, s = mix(0.10, 1.0, f) * mix(0.16, 1.0, soft(uGrassShade, q, 1.2, 0.0016));
  float nl = dot(N, uSun);
  float front = max(nl, 0.0), through = max(-nl, 0.0);
  vec3 H = normalize(uSun + V);
  float gloss = pow(max(dot(N, H), 0.0), 26.0) * 0.16 * t;
  vec3 c = a * (SUN * s * (front * 0.92 + 0.10) + (SKY * open * (0.55 + 0.45 * N.y) + LAWN * open * 0.30) * (mix(0.50, 1.0, s) + 0.12 * (1.0 - f)));
  c += a * LAWN * 0.50 * (1.0 - f);
  c += a * vec3(1.30, 1.18, 0.35) * SUN * through * s * 0.95;
  c += SUN * gloss * s;
  o = vec4(film(c), 1.0);
}
"""

private val GroundV = LIGHT + """
layout(location = 0) in vec2 aPos;
uniform mat4 uVP; out vec3 vP;
void main() { vP = vec3(aPos.x * 14.0, 0.0, aPos.y * 18.0); gl_Position = uVP * vec4(vP, 1.0); }
"""
private val GroundF = LIGHT + """
in vec3 vP; out vec4 o;
void main() {
  vec2 p = vP.xz;
  float n = vnoise(p * 9.0) * 0.5 + vnoise(p * 27.0) * 0.3 + vnoise(p * 81.0) * 0.2;
  vec3 a = mix(vec3(0.008, 0.022, 0.005), vec3(0.030, 0.082, 0.012), n);
  vec3 q = inSun(vP);
  float f = under(q), s = mix(0.10, 1.0, f) * mix(0.18, 1.0, soft(uGrassShade, q, 1.4, 0.0016));
  o = vec4(film(a * (SUN * s * uSun.y * 1.2 + SKY * 0.34) + vec3(0.0080, 0.0165, 0.0030) * (0.6 + 0.8 * n) * (1.0 - f)), 1.0);
}
"""

private const val SKIN = """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in float aFur;
layout(location = 3) in uvec4 aBone; layout(location = 4) in vec4 aWeight;
uniform vec4 uBones[45];
void skin(vec3 p, vec3 n, out vec3 P, out vec3 N) {
  vec4 a = vec4(0.0), b = vec4(0.0), c = vec4(0.0);
  for (int i = 0; i < 4; i++) { int k = int(aBone[i]) * 3; float w = aWeight[i]; a += uBones[k] * w; b += uBones[k + 1] * w; c += uBones[k + 2] * w; }
  vec4 q = vec4(p, 1.0); P = vec3(dot(a, q), dot(b, q), dot(c, q)); N = normalize(vec3(dot(a.xyz, n), dot(b.xyz, n), dot(c.xyz, n)));
}
"""

private val SheepV = LIGHT + SKIN + """
uniform mat4 uVP; uniform float uShell;
out vec3 vP, vN, vR, vM; out float vF;
void main() {
  // the tips of the wool hang a little
  vec3 g = normalize(aNor + vec3(-0.25, -0.35, 0.0) * uShell * uShell);
  skin(aPos + g * uShell * aFur * 0.026, aNor, vP, vN);
  vR = aPos; vM = aNor; vF = aFur;
  gl_Position = uVP * vec4(vP, 1.0);
}
"""

private val SheepF = LIGHT + """
in vec3 vP, vN, vR, vM; in float vF;
uniform float uShell, uTint;
uniform sampler3D uWool;
out vec4 o;
void main() {
  float woolly = smoothstep(0.25, 0.8, vF);
  vec3 u = vR * 3.3 + vec3(uTint * 0.37);
  vec4 w1 = texture(uWool, u), w2 = texture(uWool, u * 2.3 + 0.31), w3 = texture(uWool, u * 5.1 + 0.77);
  float curl = w1.r * 0.42 + w2.r * 0.38 + w3.g * 0.20;
  float cover = 1.0;
  if (uShell > 0.0) {
    float len = mix(0.75, curl * 1.5, 0.80);
    cover = smoothstep(uShell * 0.96, uShell * 0.96 - 0.16, len - 0.16 + 0.10 * (w3.r - 0.5));
    cover = clamp((len - uShell * 0.92) * 5.0 + 0.35, 0.0, 1.0);
    if (cover < 0.10 || vF < 0.05) discard;
  }
  // curls bend the light
  float e = 0.05;
  vec3 g = vec3(texture(uWool, u + vec3(e, 0, 0)).r, texture(uWool, u + vec3(0, e, 0)).r, texture(uWool, u + vec3(0, 0, e)).r) - w1.r;
  vec3 g2 = vec3(texture(uWool, u * 2.3 + 0.31 + vec3(e, 0, 0)).r, texture(uWool, u * 2.3 + 0.31 + vec3(0, e, 0)).r, texture(uWool, u * 2.3 + 0.31 + vec3(0, 0, e)).r) - w2.r;
  vec3 N = normalize(vN), V = normalize(uEye - vP);
  vec3 nb = normalize(N - (g * 0.75 + g2 * 0.55) * woolly);

  vec3 a = mix(vec3(0.68, 0.625, 0.55), vec3(0.745, 0.705, 0.63), woolly);
  a *= mix(1.0, mix(0.66, 1.05, smoothstep(0.15, 0.75, curl)), woolly);
  a *= mix(0.72, 1.0, smoothstep(0.05, 0.45, vR.y));                                   // the legs are a little dirty
  float hoof = 1.0 - smoothstep(0.038, 0.050, vR.y); a = mix(a, vec3(0.055, 0.045, 0.040), hoof);
  // face: pink nose and inner ears, dark eyes
  float z = abs(vR.z);
  float nose = smoothstep(0.662, 0.690, vR.x + (0.70 - vR.y) * 0.15); a = mix(a, vec3(0.50, 0.30, 0.27), nose * 0.75);
  a = mix(a, vec3(0.10, 0.06, 0.05), 1.0 - smoothstep(0.006, 0.010, length(vec3(vR.x - 0.688, vR.y - 0.703, z - 0.016))));
  float mouth = 1.0 - smoothstep(0.002, 0.005, abs(vR.y - 0.677 - (vR.x - 0.68) * 0.25)); a = mix(a, vec3(0.30, 0.19, 0.17), mouth * step(0.625, vR.x) * 0.7);
  float ear = smoothstep(0.095, 0.125, z) * step(0.72, vR.y) * step(vR.x, 0.52); a = mix(a, vec3(0.74, 0.50, 0.44), ear * smoothstep(0.1, 0.7, vM.x + 0.3) * 0.55);
  float eye = 1.0 - smoothstep(0.0125, 0.0155, length(vec3(vR.x - 0.553, vR.y - 0.790, z - 0.058)));
  a = mix(a, vec3(0.012, 0.010, 0.009), eye);

  vec3 q = inSun(vP + N * 0.012);
  float s = soft(uFlockShade, q, 1.7, 0.0030);
  float grassy = mix(soft(uGrassShade, q, 1.7, 0.0018), 1.0, smoothstep(0.16, 0.34, vP.y));
  s *= mix(0.25, 1.0, grassy);
  float nl = dot(nb, uSun), soaked = dot(N, uSun);
  float wrap = mix(max(nl, 0.0), clamp((nl + 0.28) / 1.28, 0.0, 1.0), 0.55);
  float ao = mix(0.34, 1.0, smoothstep(-0.95, 0.45, N.y)) * mix(0.42, 1.0, smoothstep(0.0, 0.30, vP.y));
  ao *= mix(1.0, mix(0.62, 1.0, max(uShell, w1.b * 0.7)), woolly);
  float rim = pow(1.0 - max(dot(N, V), 0.0), 2.6);
  vec3 c = a * (SUN * 0.74 * wrap * s * mix(1.0, ao, 0.35) + mix(LAWN * 1.15, SKY * 0.92, 0.5 + 0.5 * nb.y) * ao);
  c += vec3(1.0, 0.86, 0.66) * a * SUN * rim * s * clamp(soaked + 0.65, 0.0, 1.0) * 0.30 * woolly;       // light caught in the fluff
  c += SUN * eye * pow(max(dot(reflect(-uSun, N), V), 0.0), 40.0) * 1.2;
  o = vec4(film(c), cover);
}
"""

private val SheepShadeV = LIGHT + SKIN + "void main() { vec3 P, N; skin(aPos + aNor * aFur * 0.014, aNor, P, N); gl_Position = uSunVP * vec4(P, 1.0); }"
private val GrassShadeV = LIGHT + "layout(location = 0) in vec4 aPos; void main() { gl_Position = uSunVP * vec4(aPos.x * 12.0, aPos.y, aPos.z * 12.0, 1.0); }"
private const val ShadeF = "#version 300 es\nprecision mediump float; void main() {}"

private const val AirV = "#version 300 es\nlayout(location = 0) in vec2 aPos; out vec2 v; void main() { v = aPos; gl_Position = vec4(aPos, 0.0, 1.0); }"
/** Warm haze from the sun side, slow cloud shadow, darker corners. Full screen gets soft dappled leaf shade top and bottom. */
private const val AirF = """#version 300 es
precision highp float;
in vec2 v; uniform float uTime, uFade, uFull, uAspect; out vec4 o;
float hash(vec2 p) { p = fract(p * vec2(123.34, 456.21)); p += dot(p, p + 45.32); return fract(p.x * p.y); }
float vnoise(vec2 p) { vec2 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x), mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y); }
float fbm(vec2 p) {
  float s = 0.0, a = 0.5;
  for (int i = 0; i < 3; i++) { s += a * vnoise(p); p = mat2(1.6, 1.2, -1.2, 1.6) * p + 5.1; a *= 0.5; }
  return s / 0.875;
}
float dapple(vec2 p) {
  // Large out-of-focus canopy shapes with soft edges, like sunlight through leaves.
  vec2 q = p * vec2(1.75, 1.50);
  vec2 w = vec2(fbm(q * 0.55 + vec2(0.0, 1.7)), fbm(q * 0.55 + vec2(4.2, 0.6))) - 0.5;
  float broad = fbm(q + 1.45 * w + vec2(1.2, 0.4));
  float fine = vnoise(p * vec2(5.4, 4.8) + 1.4 * w + vec2(2.1, 3.4));
  return smoothstep(0.30, 0.72, broad * 0.84 + fine * 0.16);
}
void main() {
  float sun = exp(-length((v - vec2(1.05, 1.15)) * vec2(0.62, 0.50)) * 1.55);
  float beam = 0.86 + 0.14 * sin(atan(v.y - 1.5, v.x - 1.4) * 22.0 + uTime * 0.07);
  float dark = smoothstep(0.75, 1.75, length(v * vec2(0.92, 0.85))) * 0.42;
  float warm = sun * 0.34 * beam;
  float a = warm + dark - warm * dark;
  vec3 col = mix(vec3(0.0, 0.03, 0.01), vec3(1.0, 0.88, 0.58), warm / max(a, 1e-3));
  if (uFull > 0.0) {
    vec2 p = vec2(v.x * uAspect, v.y);
    float top = smoothstep(0.24, 1.04, v.y), bottom = smoothstep(0.24, 1.04, -v.y);
    float band = max(top, bottom);
    if (band > 0.001) {
      float edge = max(smoothstep(0.52, 1.05, v.y), smoothstep(0.52, 1.05, -v.y));
      float leaves = v.y >= 0.0 ? dapple(p + vec2(1.2, 0.4)) : dapple(vec2(p.x, -p.y) + vec2(4.1, 1.7));
      float shadow = clamp(band * (0.16 + 0.38 * leaves) + edge * 0.16 * (0.50 + 0.50 * leaves), 0.0, 0.68) * uFull;
      float shadeA = a * (1.0 - shadow) + shadow;
      col = (col * a * (1.0 - shadow) + vec3(0.012, 0.028, 0.010) * shadow) / max(shadeA, 1e-4);
      a = shadeA;
    }
  }
  o = vec4(col, a);
}
"""

private class MeadowProgram(v: String, f: String) {
    val id: Int = GL.glCreateProgram()
    private val at = HashMap<String, Int>()
    init {
        for ((type, src) in listOf(GL.GL_VERTEX_SHADER to v, GL.GL_FRAGMENT_SHADER to f)) {
            val s = GL.glCreateShader(type); GL.glShaderSource(s, src); GL.glCompileShader(s)
            val ok = IntArray(1); GL.glGetShaderiv(s, GL.GL_COMPILE_STATUS, ok, 0)
            check(ok[0] != 0) { "Meadow shader: " + GL.glGetShaderInfoLog(s) }
            GL.glAttachShader(id, s)
        }
        GL.glLinkProgram(id)
        val ok = IntArray(1); GL.glGetProgramiv(id, GL.GL_LINK_STATUS, ok, 0)
        check(ok[0] != 0) { "Meadow program: " + GL.glGetProgramInfoLog(id) }
    }
    operator fun get(name: String) = at.getOrPut(name) { GL.glGetUniformLocation(id, name) }
}

// ---------------------------------------------------------------- the camera

private const val PITCH = 1.17f            // looking down, almost from straight above
private const val VIEW = 0.40f             // horizontal field of view, radians

/** Shows [width] metres of meadow around ([x], [z]). [lift] moves that point up (+) or down (-) the picture, in half heights. */
private class MeadowCamera {
    val vp = FloatArray(16); val eye = FloatArray(3)
    private var aspect = 1f; private var lift = 0f; private var sx = 1f
    private val view = FloatArray(16); private val proj = FloatArray(16)

    fun set(x: Float, z: Float, width: Float, w: Int, h: Int, lift: Float) {
        this.lift = lift; aspect = w / h.toFloat()
        val d = width / 2f / tan(VIEW / 2f)
        val c = cos(PITCH); val s = sin(PITCH)
        eye[0] = x; eye[1] = 0.25f + d * s; eye[2] = z + d * c
        // right = x, up = (0, c, -s), back = (0, s, c)
        view.fill(0f); view[0] = 1f; view[5] = c; view[9] = -s; view[6] = s; view[10] = c; view[15] = 1f
        view[12] = -eye[0]; view[13] = -(c * eye[1] - s * eye[2]); view[14] = -(s * eye[1] + c * eye[2])
        sx = 1f / tan(VIEW / 2f)
        val near = d * 0.35f; val far = d * 2.6f
        proj.fill(0f); proj[0] = sx; proj[5] = sx * aspect; proj[9] = -lift; proj[10] = -(far + near) / (far - near); proj[11] = -1f; proj[14] = -2f * far * near / (far - near)
        mat4Mul(proj, view, vp)
    }

    /** Where a point of the picture (-1..1, y up) meets the ground at [y]. */
    fun ground(nx: Float, ny: Float, y: Float, out: FloatArray) {
        val vx = nx / sx; val vy = (ny - lift) / (sx * aspect); val c = cos(PITCH); val s = sin(PITCH)
        val dx = vx; val dy = vy * c - s; val dz = -vy * s - c
        val t = (y - eye[1]) / dy
        out[0] = eye[0] + dx * t; out[1] = eye[2] + dz * t
    }

    fun sees(x0: Float, x1: Float, z0: Float, z1: Float): Boolean {
        val out = IntArray(4)
        for (i in 0..7) {
            val x = if (i and 1 == 0) x0 else x1; val y = if (i and 2 == 0) 0f else 0.4f; val z = if (i and 4 == 0) z0 else z1
            val cx = vp[0] * x + vp[4] * y + vp[8] * z + vp[12]; val cy = vp[1] * x + vp[5] * y + vp[9] * z + vp[13]; val cw = vp[3] * x + vp[7] * y + vp[11] * z + vp[15]
            if (cx < -cw) out[0]++; if (cx > cw) out[1]++; if (cy < -cw) out[2]++; if (cy > cw) out[3]++
        }
        return out.none { it == 8 }
    }
}

// ---------------------------------------------------------------- pegs and ropes

/** Where the pegs stand. */
private val pegX = floatArrayOf(-0.38f, 1.16f, -1.12f)
private val pegZ = floatArrayOf(-1.62f, 0.52f, -0.22f)

/** On the cover each of the three sheep is tied to a wooden peg, by a loop of rope around its neck. Full screen sets them free: the ropes go, the pegs stay. */
private class MeadowTether(private val flock: MeadowFlock) {
    private val ropes = Array(3) { FloatArray(LINKS * 3) }; private val before = Array(3) { FloatArray(LINKS * 3) }
    private val neck = FloatArray(3); private val loop = FloatArray(12); private val line = FloatArray(41 * 3)
    private val data = FloatArray(3 * (STILL + MOVING) * 9); private var at = 0
    val bytes: ByteBuffer = direct(data.size * 4); private val floats = bytes.asFloatBuffer()
    /** Indices of everything, and of the stakes alone: they come first. */
    val count: Int; val wood: Int; val indices: ByteBuffer

    init {
        val list = ArrayList<Int>(); var base = 0
        fun tube(rings: Int, sides: Int) {
            for (i in 0 until rings - 1) for (k in 0 until sides) { val a = base + i * (sides + 1) + k; val b = a + sides + 1; list.add(a); list.add(b); list.add(a + 1); list.add(a + 1); list.add(b); list.add(b + 1) }
            base += rings * (sides + 1)
        }
        for (i in 0..2) { tube(6, 12); for (k in 1..12) { list.add(base); list.add(base + k); list.add(base + k + 1) }; base += 14 }
        wood = list.size
        for (i in 0..2) tube(41, SIDES)
        for (i in 0..2) { tube(LINKS, SIDES); tube(33, SIDES) }
        count = list.size; indices = direct(count * 2); for (v in list) indices.putShort(v.toShort()); indices.at(0)
        for (i in 0..2) peg(i)
        for (i in 0..2) turns(i)
        for (i in 0..2) {
            hold(i); val p = ropes[i]
            for (n in 0 until LINKS) { val t = n / (LINKS - 1f); val side = 0.22f * sin(t * PI.toFloat()); p[n * 3] = mMix(pegX[i], neck[0], t) + side; p[n * 3 + 1] = mMix(0.22f, neck[1], t); p[n * 3 + 2] = mMix(pegZ[i], neck[2], t) + side }
            p.copyInto(before[i])
        }
        repeat(700) { for (i in 0..2) swing(i, 1f / 240f) }
    }

    /** Where the rope meets the loop. */
    private fun hold(i: Int) { val b = flock.all[i].bones; val o = B_NECK * 12; for (r in 0..2) neck[r] = b[o + r * 4] * (NECK_X + 0.6f * NECK_R) + b[o + r * 4 + 1] * (NECK_Y - 0.8f * NECK_R) + b[o + r * 4 + 3] }

    /** Points that keep their distance and fall onto the grass. */
    private fun swing(i: Int, dt: Float) {
        val p = ropes[i]; val old = before[i]; val gap = 1.25f / (LINKS - 1)
        for (n in 0 until LINKS) for (k in 0..2) {
            val q = n * 3 + k; val v = (p[q] - old[q]) * (if (p[n * 3 + 1] < 0.105f && k != 1) 0.80f else 0.985f)
            old[q] = p[q]; p[q] += v - (if (k == 1) 9.8f * dt * dt else 0f)
        }
        hold(i)
        repeat(16) {
            p[0] = pegX[i]; p[1] = 0.225f; p[2] = pegZ[i]; for (k in 0..2) p[(LINKS - 1) * 3 + k] = neck[k]
            for (n in 0 until LINKS - 1) {
                val a = n * 3; val b = a + 3
                val dx = p[b] - p[a]; val dy = p[b + 1] - p[a + 1]; val dz = p[b + 2] - p[a + 2]; val d = sqrt(dx * dx + dy * dy + dz * dz) + 1e-6f; val f = (d - gap) / d * 0.5f
                p[a] += dx * f; p[a + 1] += dy * f; p[a + 2] += dz * f; p[b] -= dx * f; p[b + 1] -= dy * f; p[b + 2] -= dz * f
            }
            for (n in 1 until LINKS) if (p[n * 3 + 1] < 0.10f) p[n * 3 + 1] = 0.10f
        }
    }

    private fun put(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, kind: Float, a: Float, b: Float) { val d = data; d[at] = x; d[at + 1] = y; d[at + 2] = z; d[at + 3] = nx; d[at + 4] = ny; d[at + 5] = nz; d[at + 6] = kind; d[at + 7] = a; d[at + 8] = b; at += 9 }

    /** A tube along the first [n] points of [c]. */
    private fun tube(c: FloatArray, n: Int, sides: Int, kind: Float, radius: Float, radii: FloatArray? = null) {
        var along = 0f
        for (i in 0 until n) {
            val a = max(0, i - 1) * 3; val b = min(n - 1, i + 1) * 3; val o = i * 3
            var tx = c[b] - c[a]; var ty = c[b + 1] - c[a + 1]; var tz = c[b + 2] - c[a + 2]; val l = 1f / (sqrt(tx * tx + ty * ty + tz * tz) + 1e-6f); tx *= l; ty *= l; tz *= l
            val up = abs(ty) > 0.9f; var ux = if (up) 1f else tz; var uy = 0f; var uz = if (up) 0f else -tx
            val q = ux * tx + uz * tz; ux -= q * tx; uy -= q * ty; uz -= q * tz
            val m = 1f / (sqrt(ux * ux + uy * uy + uz * uz) + 1e-6f); ux *= m; uy *= m; uz *= m
            val wx = ty * uz - tz * uy; val wy = tz * ux - tx * uz; val wz = tx * uy - ty * ux
            if (i > 0) { val x = c[o] - c[a]; val y = c[o + 1] - c[a + 1]; val z = c[o + 2] - c[a + 2]; along += sqrt(x * x + y * y + z * z) }
            val r = radii?.get(i) ?: radius
            for (k in 0..sides) { val w = k * TAU / sides; val s = sin(w); val e = cos(w); val nx = ux * e + wx * s; val ny = uy * e + wy * s; val nz = uz * e + wz * s; put(c[o] + nx * r, c[o + 1] + ny * r, c[o + 2] + nz * r, nx, ny, nz, kind, k / sides.toFloat(), along) }
        }
    }

    /** The stake and its cut top. */
    private fun peg(i: Int) {
        val h = 0.30f + 0.02f * i; val lx = 0.035f * (i - 1); val lz = 0.03f; val y = floatArrayOf(-0.02f, 0.10f, 0.20f, h - 0.025f, h - 0.008f, h)
        for (k in 0..5) { line[k * 3] = pegX[i] + lx * y[k] / h; line[k * 3 + 1] = y[k]; line[k * 3 + 2] = pegZ[i] + lz * y[k] / h }
        tube(line, 6, 12, 0f, 0f, floatArrayOf(0.040f, 0.041f, 0.040f, 0.039f, 0.036f, 0.030f))
        put(pegX[i] + lx, h, pegZ[i] + lz, 0f, 1f, 0f, 1f, 0f, 0f)
        for (k in 0..12) { val w = k * TAU / 12; put(pegX[i] + lx + cos(w) * 0.030f, h, pegZ[i] + lz + sin(w) * 0.030f, 0f, 1f, 0f, 1f, 1f, 0f) }
    }

    /** Two turns of rope around the stake. */
    private fun turns(i: Int) {
        val h = 0.30f + 0.02f * i; val lx = 0.035f * (i - 1); val lz = 0.03f
        for (k in 0..40) { val w = k * TAU / 20f; line[k * 3] = pegX[i] + lx * 0.7f + cos(w) * 0.047f; line[k * 3 + 1] = 0.205f + 0.022f * k / 20f; line[k * 3 + 2] = pegZ[i] + lz * 0.7f + sin(w) * 0.047f }
        tube(line, 41, SIDES, 2f, 0.0105f)
    }

    /** Moves the ropes on and writes the mesh. */
    fun step(dt: Float) {
        val n = (dt * 240f).roundToInt().coerceIn(1, 12)
        at = 3 * STILL * 9
        for (i in 0..2) {
            repeat(n) { swing(i, 1f / 240f) }
            tube(ropes[i], LINKS, SIDES, 2f, 0.0105f)
            val b = flock.all[i].bones; val o = B_NECK * 12
            for (r in 0..2) { val fx = b[o + r * 4]; val fy = b[o + r * 4 + 1]; loop[r * 4] = (fx * -0.6f + fy * 0.8f) * NECK_R; loop[r * 4 + 1] = b[o + r * 4 + 2] * NECK_R * 0.95f; loop[r * 4 + 3] = fx * NECK_X + fy * NECK_Y + b[o + r * 4 + 3] }
            for (k in 0..32) { val w = k * TAU / 32f; for (j in 0..2) line[k * 3 + j] = loop[j * 4] * cos(w) + loop[j * 4 + 1] * sin(w) + loop[j * 4 + 3] }
            tube(line, 33, SIDES, 2f, 0.0115f)
        }
        (floats as java.nio.Buffer).position(0); floats.put(data)
    }

    private companion object {
        const val LINKS = 30; const val SIDES = 6
        const val STILL = 6 * 13 + 14 + 41 * 7; const val MOVING = (LINKS + 33) * 7
        const val NECK_X = 0.372f; const val NECK_Y = 0.694f; const val NECK_R = 0.128f       // the loop on the neck
    }
}

private val TetherV = LIGHT + """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec3 aKind;
uniform mat4 uVP; uniform float uThere; out vec3 vP, vN, vK;
// a rope that goes swells a little, and its edge gets soft: it looks out of focus, without any blur pass
void main() { vP = aPos + aNor * (aKind.x > 1.5 ? 0.017 * (1.0 - uThere) : 0.0); vN = aNor; vK = aKind; gl_Position = uVP * vec4(vP, 1.0); }
"""
private val TetherShadeV = LIGHT + """
layout(location = 0) in vec3 aPos; layout(location = 1) in vec3 aNor; layout(location = 2) in vec3 aKind; uniform float uThere;
// the shadow of a rope gets thinner until nothing is left
void main() { gl_Position = uSunVP * vec4(aPos - aNor * (aKind.x > 1.5 ? 0.0115 * (1.0 - uThere) : 0.0), 1.0); }
"""
private val TetherF = LIGHT + """
in vec3 vP, vN, vK; uniform float uThere; out vec4 o;
void main() {
  vec3 N = normalize(vN), V = normalize(uEye - vP); vec3 a; float bump = 1.0;
  if (vK.x < 0.5) { float g = vnoise(vec2(vK.y * 38.0, vK.z * 9.0)) * 0.6 + vnoise(vec2(vK.y * 90.0, vK.z * 22.0)) * 0.4; a = mix(vec3(0.115, 0.062, 0.030), vec3(0.36, 0.225, 0.125), g); bump = 0.75 + 0.35 * g; }
  else if (vK.x < 1.5) { float r = vK.y; a = mix(vec3(0.62, 0.44, 0.26), vec3(0.40, 0.26, 0.14), 0.5 + 0.5 * sin(r * 34.0 + vnoise(vP.xz * 90.0) * 2.0)); a *= mix(1.0, 0.6, smoothstep(0.85, 1.0, r)); }
  else { float s = fract(vK.y * 3.0 + vK.z * 26.0); float ridge = mix(0.5, 1.0 - abs(s * 2.0 - 1.0), uThere); a = mix(vec3(0.26, 0.17, 0.085), vec3(0.70, 0.53, 0.32), smoothstep(0.0, 0.7, ridge)); bump = 0.6 + 0.5 * ridge; }
  vec3 q = inSun(vP + N * 0.006);
  float sh = soft(uFlockShade, q, 1.2, 0.0010) * mix(0.35, 1.0, soft(uGrassShade, q, 1.2, 0.0016));
  float low = mix(0.35, 1.0, smoothstep(0.0, 0.20, vP.y));
  vec3 c = a * bump * (SUN * sh * max(dot(N, uSun), 0.0) + (SKY * (0.55 + 0.45 * N.y) + LAWN * 0.4) * low);
  float soften = vK.x > 1.5 ? mix(smoothstep(0.05, 1.0, abs(dot(N, V))), 1.0, uThere * uThere) * uThere : 1.0;
  o = vec4(film(c), soften);
}
"""

// ---------------------------------------------------------------- drawing it

/** Draws the meadow. All calls come from one GL thread. [full] = the full-screen version, where they play. */
private class MeadowRenderer(private val parts: MeadowParts, private val full: Boolean, private val q: SceneQuality) {
    /** Layers of wool. */
    var layers = q.sheepLayers
    val flock = MeadowFlock().also { it.play(full) }
    val camera = MeadowCamera()
    val touches = ConcurrentLinkedQueue<FloatArray>()     // picture coordinates, -1..1
    @Volatile var onTouch: ((Boolean) -> Unit)? = null
    /** Full screen starts exactly where the cover is: the cover's height as a part of the screen. */
    @Volatile var coverPart = 0.6f
    /** Set while the session closes: the flock runs off screen. */
    @Volatile var flee = false
    var target = 0                                        // framebuffer to draw into

    private var w = 1; private var h = 1; private var time = 0f; private var arrive = 0f
    private lateinit var grass: MeadowProgram; private lateinit var ground: MeadowProgram; private lateinit var sheep: MeadowProgram; private lateinit var air: MeadowProgram
    private lateinit var sheepShade: MeadowProgram; private lateinit var grassShade: MeadowProgram
    // pegs and ropes: always on the cover; in full screen the pegs stay and all the rope melts away at once
    private var tether: MeadowTether? = null; private lateinit var rope: MeadowProgram; private lateinit var ropeShade: MeadowProgram; private var ropeVao = 0; private var ropeVbo = 0; private var ropeAll = 0; private var ropeWood = 0
    private val tied get() = if (full) 1f - mStep(0.15f, 0.95f, arrive) else 1f
    private var quad = 0; private var sheepVao = 0; private val lawnVao = IntArray(FIELD_X * FIELD_Z)
    private var wool = 0; private var flockMap = 0; private var flockFbo = 0; private var grassMap = 0; private var grassFbo = 0
    private val map = if (q == SceneQuality.MAX) 2048 else 1024
    private val sunVP = FloatArray(16); private val sun = FloatArray(3)
    private val body = FloatArray(16 * 4); private val activeBody = FloatArray(16 * 4); private val spot = FloatArray(2)

    private fun gen(f: (Int, IntArray, Int) -> Unit): Int { val a = IntArray(1); f(1, a, 0); return a[0] }

    fun create() {
        grass = MeadowProgram(GrassV, GrassF); ground = MeadowProgram(GroundV, GroundF); sheep = MeadowProgram(SheepV, SheepF); air = MeadowProgram(AirV, AirF)
        sheepShade = MeadowProgram(SheepShadeV, ShadeF); grassShade = MeadowProgram(GrassShadeV, ShadeF)
        val q = direct(32); floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f).forEach { q.putFloat(it) }; q.at(0)
        quad = gen(GL::glGenVertexArrays); GL.glBindVertexArray(quad)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ARRAY_BUFFER, 32, q, GL.GL_STATIC_DRAW)
        GL.glEnableVertexAttribArray(0); GL.glVertexAttribPointer(0, 2, GL.GL_FLOAT, false, 8, 0)

        val m = parts.sheep
        sheepVao = gen(GL::glGenVertexArrays); GL.glBindVertexArray(sheepVao)
        GL.glBindBuffer(GL.GL_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ARRAY_BUFFER, m.vertices.capacity(), m.vertices.duplicate().at(0), GL.GL_STATIC_DRAW)
        GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, m.indices.capacity(), m.indices.duplicate().at(0), GL.GL_STATIC_DRAW)
        for (i in 0..4) GL.glEnableVertexAttribArray(i)
        GL.glVertexAttribPointer(0, 3, GL.GL_FLOAT, false, m.stride, 0); GL.glVertexAttribPointer(1, 3, GL.GL_FLOAT, false, m.stride, 12); GL.glVertexAttribPointer(2, 1, GL.GL_FLOAT, false, m.stride, 24)
        GL.glVertexAttribIPointer(3, 4, GL.GL_UNSIGNED_BYTE, m.stride, 28); GL.glVertexAttribPointer(4, 4, GL.GL_UNSIGNED_BYTE, true, m.stride, 32)

        val l = parts.lawn
        val vb = gen(GL::glGenBuffers); GL.glBindVertexArray(0); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, vb); GL.glBufferData(GL.GL_ARRAY_BUFFER, l.vertices.capacity(), l.vertices.duplicate().at(0), GL.GL_STATIC_DRAW)
        val ib = gen(GL::glGenBuffers); GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, ib); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, l.indices.capacity(), l.indices.duplicate().at(0), GL.GL_STATIC_DRAW)
        for (c in lawnVao.indices) {
            lawnVao[c] = gen(GL::glGenVertexArrays); GL.glBindVertexArray(lawnVao[c])
            GL.glBindBuffer(GL.GL_ARRAY_BUFFER, vb); GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, ib)
            GL.glEnableVertexAttribArray(0); GL.glEnableVertexAttribArray(1)
            GL.glVertexAttribPointer(0, 4, GL.GL_SHORT, true, GRASS_STRIDE, c * l.chunkBytes); GL.glVertexAttribPointer(1, 4, GL.GL_BYTE, true, GRASS_STRIDE, c * l.chunkBytes + 8)
        }
        GL.glBindVertexArray(0)

        rope = MeadowProgram(TetherV, TetherF); ropeShade = MeadowProgram(TetherShadeV, ShadeF)
        flock.step(0.001f)
        val t = MeadowTether(flock); tether = t; ropeAll = t.count; ropeWood = t.wood
        ropeVao = gen(GL::glGenVertexArrays); ropeVbo = gen(GL::glGenBuffers); GL.glBindVertexArray(ropeVao); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, ropeVbo)
        GL.glBufferData(GL.GL_ARRAY_BUFFER, t.bytes.capacity(), null, GL.GL_DYNAMIC_DRAW)
        GL.glBindBuffer(GL.GL_ELEMENT_ARRAY_BUFFER, gen(GL::glGenBuffers)); GL.glBufferData(GL.GL_ELEMENT_ARRAY_BUFFER, t.indices.capacity(), t.indices, GL.GL_STATIC_DRAW)
        for (i in 0..2) { GL.glEnableVertexAttribArray(i); GL.glVertexAttribPointer(i, 3, GL.GL_FLOAT, false, 36, i * 12) }
        GL.glBindVertexArray(0)

        wool = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0 + 2); GL.glBindTexture(GL.GL_TEXTURE_3D, wool)
        GL.glTexStorage3D(GL.GL_TEXTURE_3D, 5, GL.GL_RGBA8, WOOL, WOOL, WOOL); GL.glTexSubImage3D(GL.GL_TEXTURE_3D, 0, 0, 0, 0, WOOL, WOOL, WOOL, GL.GL_RGBA, GL.GL_UNSIGNED_BYTE, parts.wool.duplicate().at(0))
        GL.glGenerateMipmap(GL.GL_TEXTURE_3D)
        GL.glTexParameteri(GL.GL_TEXTURE_3D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR_MIPMAP_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_3D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
        for (d in intArrayOf(GL.GL_TEXTURE_WRAP_S, GL.GL_TEXTURE_WRAP_T, GL.GL_TEXTURE_WRAP_R)) GL.glTexParameteri(GL.GL_TEXTURE_3D, d, GL.GL_REPEAT)

        shade(0).let { flockMap = it.first; flockFbo = it.second }
        shade(1).let { grassMap = it.first; grassFbo = it.second }
        aimSun()
        // the grass shades itself; that never changes, so it is drawn once
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, grassFbo); GL.glViewport(0, 0, map, map); GL.glDepthMask(true); GL.glEnable(GL.GL_DEPTH_TEST); GL.glDisable(GL.GL_CULL_FACE); GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        GL.glUseProgram(grassShade.id); GL.glUniformMatrix4fv(grassShade["uSunVP"], 1, false, sunVP, 0)
        for (c in lawnVao) { GL.glBindVertexArray(c); GL.glDrawElements(GL.GL_TRIANGLES, l.indexCount, GL.GL_UNSIGNED_SHORT, 0) }
        GL.glBindVertexArray(0)
    }

    private fun shade(unit: Int): Pair<Int, Int> {
        val t = gen(GL::glGenTextures); GL.glActiveTexture(GL.GL_TEXTURE0 + unit); GL.glBindTexture(GL.GL_TEXTURE_2D, t)
        GL.glTexStorage2D(GL.GL_TEXTURE_2D, 1, GL.GL_DEPTH_COMPONENT24, map, map)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MIN_FILTER, GL.GL_LINEAR); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_MAG_FILTER, GL.GL_LINEAR)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_S, GL.GL_CLAMP_TO_EDGE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_WRAP_T, GL.GL_CLAMP_TO_EDGE)
        GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_MODE, GL.GL_COMPARE_REF_TO_TEXTURE); GL.glTexParameteri(GL.GL_TEXTURE_2D, GL.GL_TEXTURE_COMPARE_FUNC, GL.GL_LEQUAL)
        val f = gen(GL::glGenFramebuffers); GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, f)
        GL.glFramebufferTexture2D(GL.GL_FRAMEBUFFER, GL.GL_DEPTH_ATTACHMENT, GL.GL_TEXTURE_2D, t, 0)
        GL.glDrawBuffers(1, intArrayOf(GL.GL_NONE), 0); GL.glReadBuffer(GL.GL_NONE)
        return t to f
    }

    /** Low sun from the top right, like in the picture. The box around the meadow is fitted as tightly as it goes. */
    private fun aimSun() {
        val sx = 0.545f; val sy = 0.43f; val sz = -0.815f; val l = sqrt(sx * sx + sy * sy + sz * sz)
        sun[0] = sx / l; sun[1] = sy / l; sun[2] = sz / l
        // axes: r across, u up, d towards the sun
        val rl = hypot(sun[0], sun[2]); val r = floatArrayOf(-sun[2] / rl, 0f, sun[0] / rl)
        val u = floatArrayOf(sun[1] * r[2] - sun[2] * r[1], sun[2] * r[0] - sun[0] * r[2], sun[0] * r[1] - sun[1] * r[0])
        val x0 = if (full) -3.7f else -2.6f; val x1 = if (full) 3.7f else 2.6f; val z0 = if (full) -8.6f else -3.6f; val z1 = if (full) 7.6f else 4.4f
        val lo = floatArrayOf(99f, 99f, 99f); val hi = floatArrayOf(-99f, -99f, -99f); val ax = arrayOf(r, u, sun)
        for (i in 0..7) for (k in 0..2) {
            val v = (if (i and 1 == 0) x0 else x1) * ax[k][0] + (if (i and 2 == 0) 0f else 1.0f) * ax[k][1] + (if (i and 4 == 0) z0 else z1) * ax[k][2]
            lo[k] = min(lo[k], v); hi[k] = max(hi[k], v)
        }
        for (k in 0..2) {
            val s = 2f / (hi[k] - lo[k]) * (if (k == 2) -1f else 1f); val t = -(hi[k] + lo[k]) / (hi[k] - lo[k]) * (if (k == 2) -1f else 1f)
            sunVP[k] = ax[k][0] * s; sunVP[4 + k] = ax[k][1] * s; sunVP[8 + k] = ax[k][2] * s; sunVP[12 + k] = t
        }
        sunVP[3] = 0f; sunVP[7] = 0f; sunVP[11] = 0f; sunVP[15] = 1f
    }

    fun size(width: Int, height: Int) { w = max(1, width); h = max(1, height) }

    private fun aim() {
        if (!full) { camera.set(-0.10f, 0.42f, 3.25f, w, h, 0f); return }
        // from the cover's view up and back, until the whole flock fits; then still
        val e = mStep(0f, 1f, mStep(0.15f, 3.4f, arrive))
        camera.set(
            mMix(-0.10f, 0f, e), mMix(0.42f, 0.10f, e),
            mMix(3.25f, 4.65f, e), w, h, mMix(1f - coverPart, 0f, e),
        )
    }

    private fun light(p: MeadowProgram) {
        GL.glUseProgram(p.id)
        GL.glUniformMatrix4fv(p["uVP"], 1, false, camera.vp, 0); GL.glUniformMatrix4fv(p["uSunVP"], 1, false, sunVP, 0)
        GL.glUniform3f(p["uSun"], sun[0], sun[1], sun[2]); GL.glUniform3f(p["uEye"], camera.eye[0], camera.eye[1], camera.eye[2])
        GL.glUniform1i(p["uFlockShade"], 0); GL.glUniform1i(p["uGrassShade"], 1); GL.glUniform1f(p["uTexel"], 1f / map)
    }

    fun frame(dt: Float) {
        time += dt; if (full) arrive += dt
        if (flee) flock.flee()
        aim()
        while (true) {
            val t = touches.poll() ?: break
            camera.ground(t[0], t[1], 0.35f, spot); onTouch?.invoke(flock.touch(spot[0], spot[1]))
        }
        flock.step(dt)
        val there = tied; val ties = tether
        if (ties != null) {
            if (there <= 0f) tether = null
            else { ties.step(dt); GL.glBindBuffer(GL.GL_ARRAY_BUFFER, ropeVbo); GL.glBufferData(GL.GL_ARRAY_BUFFER, ties.bytes.capacity(), ties.bytes.at(0), GL.GL_DYNAMIC_DRAW) }
        }

        // shadows of the flock
        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, flockFbo); GL.glViewport(0, 0, map, map)
        GL.glEnable(GL.GL_DEPTH_TEST); GL.glDepthFunc(GL.GL_LEQUAL); GL.glDepthMask(true); GL.glDisable(GL.GL_BLEND); GL.glDisable(GL.GL_CULL_FACE)
        GL.glClear(GL.GL_DEPTH_BUFFER_BIT)
        GL.glUseProgram(sheepShade.id); GL.glUniformMatrix4fv(sheepShade["uSunVP"], 1, false, sunVP, 0)
        GL.glBindVertexArray(sheepVao)
        for (i in 0 until flock.seen) { GL.glUniform4fv(sheepShade["uBones"], BONES * 3, flock.all[i].bones, 0); GL.glDrawElements(GL.GL_TRIANGLES, parts.sheep.count, GL.GL_UNSIGNED_SHORT, 0) }
        GL.glUseProgram(ropeShade.id); GL.glUniformMatrix4fv(ropeShade["uSunVP"], 1, false, sunVP, 0); GL.glUniform1f(ropeShade["uThere"], there); GL.glBindVertexArray(ropeVao)
        GL.glDrawElements(GL.GL_TRIANGLES, if (there > 0f) ropeAll else ropeWood, GL.GL_UNSIGNED_SHORT, 0)

        GL.glBindFramebuffer(GL.GL_FRAMEBUFFER, target); GL.glViewport(0, 0, w, h)
        GL.glColorMask(true, true, true, true); GL.glClearColor(0.05f, 0.12f, 0.03f, 1f); GL.glClear(GL.GL_COLOR_BUFFER_BIT or GL.GL_DEPTH_BUFFER_BIT)
        GL.glActiveTexture(GL.GL_TEXTURE0); GL.glBindTexture(GL.GL_TEXTURE_2D, flockMap); GL.glActiveTexture(GL.GL_TEXTURE0 + 1); GL.glBindTexture(GL.GL_TEXTURE_2D, grassMap); GL.glActiveTexture(GL.GL_TEXTURE0 + 2); GL.glBindTexture(GL.GL_TEXTURE_3D, wool)

        // sheep first: they hide the grass behind them, which saves work
        GL.glEnable(GL.GL_CULL_FACE)
        light(sheep); GL.glUniform1i(sheep["uWool"], 2)
        GL.glBindVertexArray(sheepVao); GL.glUniform1f(sheep["uShell"], 0f)
        for (i in 0 until flock.seen) { fleece(i); GL.glDrawElements(GL.GL_TRIANGLES, parts.sheep.count, GL.GL_UNSIGNED_SHORT, 0) }
        GL.glDisable(GL.GL_CULL_FACE)

        // grass
        light(grass); GL.glUniform1f(grass["uTime"], time)
        var n = 0
        for (i in 0 until flock.seen) {
            val s = flock.all[i]; val k = 1f - 0.8f * mClamp(s.y * 4f)
            for (e in intArrayOf(-1, 1)) { val o = 0.22f * e * s.size; body[n * 4] = s.x + cos(s.heading) * o; body[n * 4 + 1] = s.z + sin(s.heading) * o; body[n * 4 + 2] = 0.30f * s.size; body[n * 4 + 3] = k; n++ }
        }
        val blades = parts.lawn.indexCount / 15 * q.grass / 20 * 15
        for (c in lawnVao.indices) {
            val x = FIELD_LEFT + (c % FIELD_X) * CHUNK; val z = FIELD_TOP + (c / FIELD_X) * CHUNK
            if (!camera.sees(x - 0.3f, x + CHUNK + 0.3f, z - 0.3f, z + CHUNK + 0.3f)) continue
            // Only upload bodies whose press radius reaches this chunk; far chunks skip the vertex loop.
            var near = 0
            for (i in 0 until n) {
                val o = i * 4
                val bx = body[o]; val bz = body[o + 1]; val r = body[o + 2] + 0.02f
                if (bx + r < x || bx - r > x + CHUNK || bz + r < z || bz - r > z + CHUNK) continue
                System.arraycopy(body, o, activeBody, near * 4, 4); near++
            }
            if (near > 0) GL.glUniform4fv(grass["uBody"], near, activeBody, 0)
            GL.glUniform1i(grass["uBodies"], near)
            GL.glBindVertexArray(lawnVao[c]); GL.glDrawElements(GL.GL_TRIANGLES, blades, GL.GL_UNSIGNED_SHORT, 0)
        }
        light(ground); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)

        light(rope); GL.glUniform1f(rope["uThere"], there); GL.glBindVertexArray(ropeVao)
        GL.glDrawElements(GL.GL_TRIANGLES, ropeWood, GL.GL_UNSIGNED_SHORT, 0)

        // wool: the same skin again and again, a little further out each time
        GL.glColorMask(true, true, true, false); GL.glEnable(GL.GL_CULL_FACE); GL.glEnable(GL.GL_SAMPLE_ALPHA_TO_COVERAGE)
        light(sheep); GL.glBindVertexArray(sheepVao)
        val shells = layers
        for (i in 0 until flock.seen) {
            fleece(i)
            for (l in 1..shells) { GL.glUniform1f(sheep["uShell"], l / shells.toFloat()); GL.glDrawElements(GL.GL_TRIANGLES, parts.sheep.count, GL.GL_UNSIGNED_SHORT, 0) }
        }
        GL.glDisable(GL.GL_SAMPLE_ALPHA_TO_COVERAGE); GL.glDisable(GL.GL_CULL_FACE)

        // the ropes come after the wool, so that a fading loop shows the neck behind it. Depth first: then no part is blended twice, and all of it goes at the same pace
        if (there > 0f) {
            light(rope); GL.glUniform1f(rope["uThere"], there); GL.glBindVertexArray(ropeVao)
            if (there < 1f) {
                GL.glColorMask(false, false, false, false); GL.glDrawElements(GL.GL_TRIANGLES, ropeAll - ropeWood, GL.GL_UNSIGNED_SHORT, ropeWood * 2); GL.glColorMask(true, true, true, false)
                GL.glEnable(GL.GL_BLEND); GL.glBlendFunc(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA)
            }
            GL.glDrawElements(GL.GL_TRIANGLES, ropeAll - ropeWood, GL.GL_UNSIGNED_SHORT, ropeWood * 2); GL.glDisable(GL.GL_BLEND)
        }

        // the air
        GL.glDisable(GL.GL_DEPTH_TEST); GL.glEnable(GL.GL_BLEND); GL.glBlendFunc(GL.GL_SRC_ALPHA, GL.GL_ONE_MINUS_SRC_ALPHA)
        GL.glUseProgram(air.id); GL.glUniform1f(air["uTime"], time); GL.glUniform1f(air["uFull"], if (full) 1f else 0f)
        GL.glUniform1f(air["uAspect"], w.toFloat() / h); GL.glBindVertexArray(quad); GL.glDrawArrays(GL.GL_TRIANGLE_STRIP, 0, 4)
        GL.glDisable(GL.GL_BLEND); GL.glColorMask(true, true, true, true); GL.glBindVertexArray(0)
    }

    private fun fleece(i: Int) { GL.glUniform4fv(sheep["uBones"], BONES * 3, flock.all[i].bones, 0); GL.glUniform1f(sheep["uTint"], i.toFloat()) }
}

// ---------------------------------------------------------------- the meadow on screen

/** A picture that draws itself on its own thread. If the phone cannot do it, [onFail] lets the page fall back. */
private class MeadowView(
    context: Context,
    private val full: Boolean,
    private val q: SceneQuality,
    private val onReady: () -> Unit,
    private val onFail: () -> Unit = {},
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var painter: Painter? = null
    @Volatile private var awake = true
    @Volatile private var windowShown = true
    @Volatile private var viewShown = true
    @Volatile private var focused = true
    @Volatile var coverPart = COVER_HEIGHT_FRACTION
    @Volatile var flee = false
    private val touches = ConcurrentLinkedQueue<FloatArray>()

    init { surfaceTextureListener = this; isOpaque = true }

    fun awake(on: Boolean) { awake = on }

    /** A finger at (x, y), both 0..1 from the top left. */
    fun touch(x: Float, y: Float) { touches.add(floatArrayOf(x * 2f - 1f, 1f - y * 2f)) }

    override fun onWindowVisibilityChanged(visibility: Int) { super.onWindowVisibilityChanged(visibility); windowShown = visibility == VISIBLE }
    override fun onWindowFocusChanged(hasWindowFocus: Boolean) { super.onWindowFocusChanged(hasWindowFocus); focused = hasWindowFocus }
    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (changedView === this) viewShown = visibility == VISIBLE
    }
    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) { painter = Painter(surface, width, height).also { it.start() } }
    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) { painter?.resize(width, height) }
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {}
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        val p = painter ?: return true
        painter = null
        p.quit = true
        return false                                      // the painter lets go of the surface itself, when it is done with it
    }

    private inner class Painter(private val surface: SurfaceTexture, width: Int, height: Int) : Thread("KomaMeadow") {
        @Volatile var quit = false
        private val prefs = context.applicationContext.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE)
        private val governor = SceneGovernor(prefs.getInt("flock_ease", 0).coerceIn(0, SceneGovernor.MOST))
        @Volatile private var size = width.toLong() shl 32 or height.toLong()
        private var display = EGL14.EGL_NO_DISPLAY; private var egl = EGL14.EGL_NO_CONTEXT; private var window = EGL14.EGL_NO_SURFACE

        fun resize(w: Int, h: Int) { size = w.toLong() shl 32 or h.toLong() }

        override fun run() {
            try {
                if (open()) loop() else post { if (!quit) onFail() }
            } catch (t: Throwable) {
                android.util.Log.w("KomaMeadow", "The meadow cannot be drawn here", t)
                post { if (!quit) onFail() }
            } finally { close(); surface.release() }
        }

        private fun open(): Boolean {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val v = IntArray(2)
            if (!EGL14.eglInitialize(display, v, 0, v, 1)) return false
            val found = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
            for (samples in intArrayOf(q.samples, 2, 0)) for (depth in intArrayOf(24, 16)) {
                if (found[0] != null) break
                val want = intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_DEPTH_SIZE, depth,
                    EGL14.EGL_SAMPLE_BUFFERS, if (samples > 0) 1 else 0, EGL14.EGL_SAMPLES, samples, EGL14.EGL_NONE,
                )
                if (!EGL14.eglChooseConfig(display, want, 0, found, 0, 1, n, 0) || n[0] == 0) found[0] = null
            }
            val config = found[0] ?: return false
            egl = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
            if (egl == EGL14.EGL_NO_CONTEXT) return false
            scaleSurface()
            window = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
            return window != EGL14.EGL_NO_SURFACE && EGL14.eglMakeCurrent(display, window, window, egl)
        }

        /** Fixed internal size per mode: no reallocation steps, and the cover costs less than the full screen. */
        private fun scaleSurface() {
            val s = size; val w = (s shr 32).toInt(); val h = s.toInt()
            val maxWidth = (if (full) q.fullWidth else q.coverWidth) * governor.pixels()
            val k = min(1f, maxWidth / w)
            surface.setDefaultBufferSize((w * k).roundToInt().coerceAtLeast(2), (h * k).roundToInt().coerceAtLeast(2))
        }

        private fun loop() {
            val renderer = MeadowRenderer(meadowParts, full, q)
            if (quit) return
            renderer.create()
            renderer.onTouch = { sheep -> post { performHapticFeedback(if (sheep) HapticFeedbackConstants.CONTEXT_CLICK else HapticFeedbackConstants.KEYBOARD_TAP) } }
            val real = IntArray(2)
            var seen = size; var last = System.nanoTime(); var frames = 0; var kept = false
            val still = CoverStill.key("nature", q)
            fun keep() { kept = true; if (!full) { renderer.frame(0.001f); CoverStill.take(context, still, real[0], real[1]) } }
            while (!quit) {
                // a cover which nobody has seen yet draws one picture, so that a swipe never meets an empty page
                if ((frames > 0 || full) && (!awake || !windowShown || !viewShown || !focused)) { if (frames > 0 && !kept && CoverStill.due(still)) keep(); kept = true; sleep(120); last = System.nanoTime(); governor.reset(); continue }
                if (seen != size) { seen = size; scaleSurface() }
                EGL14.eglQuerySurface(display, window, EGL14.EGL_WIDTH, real, 0); EGL14.eglQuerySurface(display, window, EGL14.EGL_HEIGHT, real, 1)
                renderer.size(real[0], real[1]); renderer.coverPart = coverPart; renderer.flee = flee
                while (true) renderer.touches.add(touches.poll() ?: break)
                renderer.layers = governor.layers(q.sheepLayers)
                val now = System.nanoTime()
                if (governor.tick(q, now - last)) { prefs.edit().putInt("flock_ease", governor.ease).apply(); scaleSurface(); if (governor.ease >= 4) SceneQualityStore.tooSlow(context, q) }
                val dt = ((now - last) / 1e9f).coerceIn(0.001f, 0.05f); last = now
                renderer.frame(dt)
                if (!EGL14.eglSwapBuffers(display, window)) return
                kept = false
                if (++frames == 1) post { onReady() }
                val took = (System.nanoTime() - now) / 1e6f
                val frameMs = governor.frameNs(q) / 1e6f
                if (took < frameMs) sleep((frameMs - took).toLong().coerceAtLeast(1L))
            }
            if (frames > 0 && !kept) keep()
        }

        private fun close() {
            if (display == EGL14.EGL_NO_DISPLAY) return
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            if (window != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, window)
            if (egl != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, egl)
            EGL14.eglReleaseThread()
        }
    }
}

/** The quiet meadow on the Detox page. It fades in on the dark cover once its first frame is ready. */
@Composable
private fun MeadowCover(modifier: Modifier = Modifier, active: () -> Boolean, onFailed: () -> Unit = {}) {
    var ready by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<MeadowView?>(null) }
    val shown by animateFloatAsState(if (ready) 1f else 0f, tween(280), label = "meadow")
    val quality = SceneQualityStore.get(LocalContext.current)
    val run by rememberUpdatedState(restingCover(quality, { ready }, active))
    val fail by rememberUpdatedState(onFailed)
    LaunchedEffect(view) { snapshotFlow { run() }.collect { view?.awake(it) } }
    key(quality) { Box(modifier) {
        if (shown < 1f) CoverStillImage(CoverStill.key("nature", quality))
        AndroidView(
            factory = { c -> MeadowView(c, false, quality, onReady = { ready = true }, onFail = { fail() }).also { view = it } },
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = shown },
        )
    } }
}

private fun minutesOf(duration: String): Int = duration.filter { it.isDigit() }.toIntOrNull()?.let { if (duration.endsWith("h")) it * 60 else it } ?: 30

/** The whole screen, the whole flock, until the time is over or the user leaves. */
@Composable
private fun MeadowSession(duration: String, coverPart: Float, garden: Boolean = false, pond: Boolean = false, onClosed: () -> Unit) {
    val calm = if (pond) PondLines else if (garden) ReadingLines else CalmLines
    val context = LocalContext.current
    var ready by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var soundOn by remember { mutableStateOf(true) }
    var calmLine by remember { mutableIntStateOf(0) }
    val soundOnNow by rememberUpdatedState(soundOn)
    val quality = SceneQualityStore.get(context)
    LaunchedEffect(Unit) { while (true) { delay(18_000); calmLine = (calmLine + 1) % calm.size } }
    val shown by animateFloatAsState(if (ready) 1f else 0f, tween(420, easing = CubicBezierEasing(0.45f, 0f, 0.2f, 1f)), label = "session")
    val words by animateFloatAsState(if (ready && !leaving) 1f else 0f, tween(if (leaving) 140 else 460, delayMillis = if (leaving) 0 else 220), label = "words")
    val exit = remember { Animatable(0f) }
    // A renderer that never starts should not leave the dialog hanging.
    LaunchedEffect(Unit) { delay(if (garden || pond) 12_000 else 5_000); if (!ready) leaving = true }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { runCatching { MeadowSound.open(context.applicationContext) } }
        MeadowSound.enable(soundOnNow)
        MeadowSound.fade(shown)
    }
    LaunchedEffect(Unit) { snapshotFlow { shown }.collect { MeadowSound.fade(it) } }
    val end = rememberSaveable { android.os.SystemClock.elapsedRealtime() + minutesOf(duration) * 60_000L }
    var left by remember { mutableStateOf((end - android.os.SystemClock.elapsedRealtime()) / 1000) }
    var view by remember { mutableStateOf<MeadowView?>(null) }
    var pages by remember { mutableStateOf<ReadingView?>(null) }
    var water by remember { mutableStateOf<PondView?>(null) }
    val closed by rememberUpdatedState(onClosed)

    Dialog(
        onDismissRequest = { leaving = true },
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val here = LocalView.current
        val owner = LocalLifecycleOwner.current
        DisposableEffect(owner) {
            val watch = LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_PAUSE) MeadowSound.foreground(false)
                if (e == Lifecycle.Event.ON_RESUME) MeadowSound.foreground(true)
            }
            owner.lifecycle.addObserver(watch)
            onDispose { owner.lifecycle.removeObserver(watch); MeadowSound.release() }
        }
        DisposableEffect(here) {
            (here.parent as? DialogWindowProvider)?.window?.let { w ->
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                w.setWindowAnimations(0)
                if (Build.VERSION.SDK_INT >= 30) w.attributes = w.attributes.apply { fitInsetsTypes = 0; fitInsetsSides = 0 }
                w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                WindowCompat.setDecorFitsSystemWindows(w, false)
                w.statusBarColor = android.graphics.Color.TRANSPARENT
                w.navigationBarColor = android.graphics.Color.TRANSPARENT
                if (Build.VERSION.SDK_INT >= 29) {
                    w.isStatusBarContrastEnforced = false
                    w.isNavigationBarContrastEnforced = false
                }
                if (Build.VERSION.SDK_INT >= 28) w.attributes = w.attributes.apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES }
                WindowCompat.getInsetsController(w, w.decorView).apply {
                    show(WindowInsetsCompat.Type.systemBars())
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
            onDispose { }
        }
        LaunchedEffect(Unit) {
            while (left > 0) { delay(250); left = ((end - android.os.SystemClock.elapsedRealtime() + 999) / 1000).coerceAtLeast(0) }
            MeadowSound.play(Sfx.DONE); here.hapticDone()
            delay(1200); leaving = true
        }
        // Closing: the flock runs off, the view grows slightly and fades, then the dialog closes.
        LaunchedEffect(leaving) {
            if (leaving) {
                exit.animateTo(1f, tween(650, delayMillis = if (ready) 150 else 0, easing = FastOutSlowInEasing)) { MeadowSound.fade(1f - value) }
                closed()
            }
        }

        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val density = LocalDensity.current
        val titleShadow = with(density) {
            Shadow(
                color = Color.Black.copy(alpha = 0.38f),
                offset = Offset(0f, 1.5.dp.toPx()),
                blurRadius = 4.dp.toPx(),
            )
        }
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    if (!garden && !pond) detectTapGestures { p -> view?.touch(p.x / size.width, p.y / size.height) }
                    // the meadow with the book feels the finger all the time: it scares the butterflies and drags the air along
                    else awaitEachGesture {
                        val down = awaitFirstDown(); var at = down.position; var moved = 0f; var tap = false
                        pages?.finger(at.x / size.width, at.y / size.height, true); water?.finger(at.x / size.width, at.y / size.height, true)
                        try {
                            while (true) {
                                val p = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                moved = maxOf(moved, (p.position - down.position).getDistance()); at = p.position
                                if (!p.pressed) { tap = moved <= viewConfiguration.touchSlop; break }
                                if (p.isConsumed) break
                                pages?.finger(at.x / size.width, at.y / size.height, true); water?.finger(at.x / size.width, at.y / size.height, true); p.consume()
                            }
                        } finally {
                            if (tap && !leaving) { pages?.touch(at.x / size.width, at.y / size.height); water?.touch(at.x / size.width, at.y / size.height) }
                            pages?.finger(at.x / size.width, at.y / size.height, false); water?.finger(at.x / size.width, at.y / size.height, false)
                        }
                    }
                },
        ) {
            val u = maxWidth / 390f
            val glass = rememberLiveGlass()
            val picture = Modifier.fillMaxSize().graphicsLayer {
                alpha = shown * (1f - exit.value)
                scaleX = 1f + 0.08f * exit.value; scaleY = scaleX
            }
            Box(Modifier.fillMaxSize().glassScene(glass)) { if (pond) AndroidView(
                factory = { c -> PondView(c, true, quality, onReady = { ready = true }, onFail = { leaving = true }).also { it.coverPart = coverPart; water = it } },
                modifier = picture,
                update = { it.flee = leaving },
            ) else if (garden) AndroidView(
                factory = { c -> ReadingView(c, true, quality, onReady = { ready = true }, onFail = { leaving = true }).also { it.coverPart = coverPart; pages = it } },
                modifier = picture,
                update = { it.flee = leaving },
            ) else AndroidView(
                factory = { c ->
                    MeadowView(c, true, quality, onReady = { ready = true }, onFail = { leaving = true }).also {
                        it.coverPart = coverPart
                        view = it
                    }
                },
                update = { it.flee = leaving },
                modifier = picture,
            ) }
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (leaving) shown * (1f - exit.value) else words; translationY = exit.value * 14.dp.toPx() }) {
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(top = statusTop + u * 16f)
                        .height(u * 43f),
                ) {
                    Canvas(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = u * 20f)
                            .size(u * 43f)
                            .liquidGlass(glass, u * 21.5f, react = true)
                            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "End detox") {
                                here.hapticTap(); MeadowSound.play(Sfx.CLICK); leaving = true
                            },
                    ) {
                        val a = size.width * 0.36f
                        val b = size.width * 0.64f
                        drawLine(Color.White, Offset(a, a), Offset(b, b), size.width * 0.045f, StrokeCap.Round)
                        drawLine(Color.White, Offset(b, a), Offset(a, b), size.width * 0.045f, StrokeCap.Round)
                    }
                    Text(
                        text = if (pond) "Fishing" else if (garden) "Reading" else "Relaxing",
                        modifier = Modifier.align(Alignment.Center),
                        color = KomaColors.Cream,
                        fontFamily = CalSansFamily,
                        fontSize = with(density) { (u * 30f).toSp() },
                        fontWeight = FontWeight.SemiBold,
                        style = TextStyle(shadow = titleShadow),
                        maxLines = 1,
                    )
                    SvgIcon(
                        data = MusicPath,
                        viewBox = 20f,
                        box = u * 29f,
                        color = if (soundOn) Color(0xFFE2B04A) else Color.White.copy(alpha = 0.45f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = u * 20f)
                            .size(u * 43f)
                            .liquidGlass(glass, u * 21.5f, react = true)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClickLabel = if (soundOn) "Mute sounds" else "Unmute sounds",
                            ) {
                                here.hapticTap()
                                soundOn = !soundOn
                                MeadowSound.enable(soundOn)
                            }
                            .padding(u * 7f),
                    )
                }
                Crossfade(
                    targetState = calmLine,
                    animationSpec = tween(900),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = statusTop + u * 67f, start = u * 34f, end = u * 34f),
                    label = "calmLine",
                ) { i ->
                    Text(
                        text = calm[i],
                        color = KomaColors.Cream.copy(alpha = 0.86f),
                        fontFamily = CalSansFamily,
                        fontSize = with(density) { (u * 13f).toSp() },
                        lineHeight = with(density) { (u * 18f).toSp() },
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        style = TextStyle(shadow = titleShadow),
                    )
                }
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = u * 44 + navBottom)
                        .height(u * 46)
                        .liquidGlass(glass, u * 23, react = true)
                        .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "End detox", role = Role.Button) { here.hapticTap(); MeadowSound.play(Sfx.CLICK); leaving = true }
                        .padding(horizontal = u * 20),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(u * 12),
                ) {
                    val time = if (left >= 3600) "%d:%02d:%02d".format(left / 3600, left / 60 % 60, left % 60) else "%02d:%02d".format(left / 60, left % 60)
                    Label(time, u * 17, color = KomaColors.Cream)
                    Box(Modifier.size(1.dp, u * 16).background(Color.White.copy(alpha = 0.28f)))
                    Label("End", u * 15, color = KomaColors.Cream.copy(alpha = 0.85f))
                }
            }
        }
    }
}

private fun android.view.View.hapticDone() { performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS) }

private val PondLines = listOf(
    "No hurry. The fish have none either.",
    "Watch one ripple until it is gone.",
    "Breathe in. Breathe out. Wait for the float.",
    "Nothing to catch, nothing to miss.",
    "Still water, quiet mind.",
)
private val ReadingLines = listOf(
    "Let your shoulders drop. Nothing needs you for a moment.",
    "One page at a time. There is no hurry.",
    "Breathe in slowly, and breathe out a little longer.",
    "Put the phone down, and pick up a book you love.",
    "Let the wind turn the pages. You can just rest.",
    "Quiet is a place, and you are already in it.",
)

private val CalmLines = listOf(
    "Let your shoulders drop. Nothing needs you for a moment.",
    "Breathe in slowly, and breathe out a little longer.",
    "The meadow is quiet. You can rest here.",
    "Let your thoughts drift by like clouds.",
    "Soften your gaze. Let the grass move on its own.",
    "One slow breath at a time. There is nowhere else to be.",
    "Let the quiet settle around you.",
)

private const val MusicPath =
    "M10.147 2.022A.5.5 0 0 0 9.5 2.5v9.905a3.25 3.25 0 1 0 .995 2.165l.005-.07V7.177" +
        "l5.853 1.8A.5.5 0 0 0 17 8.5V5.977a2.5 2.5 0 0 0-1.765-2.39z"

/** Draws the focus page's music note at the same look. */
@Composable
private fun SvgIcon(data: String, viewBox: Float, box: Dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(modifier.size(box)) {
        val k = size.minDimension / viewBox
        withTransform({ scale(scaleX = k, scaleY = k, pivot = Offset.Zero) }) {
            drawPath(path, color)
        }
    }
}
