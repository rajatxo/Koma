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
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rajatxo.koma.R
import com.rajatxo.koma.data.BlockerPrefs
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import com.rajatxo.koma.ui.theme.PoppinsFamily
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

import com.rajatxo.koma.ui.scene.LeafTone
import com.rajatxo.koma.ui.scene.SceneClip
import com.rajatxo.koma.ui.scene.SceneStage
import com.rajatxo.koma.ui.scene.SceneView

// Detox tab — the page in one file: main page, group blocking cards, card styling, and all blocker sections.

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
    val meadow: Boolean = false, // a living meadow over the image, and Start opens it full screen
    val pets: Boolean = false,   // the Paws & Ginkgo garden, and Start opens it full screen
)

private val DetoxActivities = listOf(
    DetoxActivity(R.drawable.detox_cover_sunbath, "Sunbath", "15m"),
    DetoxActivity(R.drawable.detox_cover_walk, "Walk", "30m"),
    DetoxActivity(R.drawable.detox_cover_reading, "Reading", "30m"),
    DetoxActivity(R.drawable.detox_sheep, "Nature", "1h", meadow = true),
    DetoxActivity(R.drawable.detox_cover_pets, "Paws & Ginkgo", "30m", pets = true),
)

// Decoded cover art, warmed during the splash so the carousel opens instantly.
private val DetoxCoverCache = java.util.concurrent.ConcurrentHashMap<Int, ImageBitmap>()

/** Nothing to build any more, the meadow is a video. Kept for whoever still calls it. */
internal fun warmDetoxMeadow() = Unit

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
            preloadPets()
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
    if (session) {
        SceneSession(SheepFilm, DetoxActivities.first { it.meadow }.duration) { session = false }
    }
    if (pets) SceneSession(CatFilm, DetoxActivities.first { it.pets }.duration) { pets = false }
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
                    scrollProgress = scrollProgress,
                    width = width,
                    height = height,
                    inSession = { session || pets },
                    onStart = {
                        if (DetoxActivities[page % DetoxActivities.size].pets) pets = true else session = true
                    },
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
    scrollProgress: () -> Float,
    width: Dp,
    height: Dp,
    inSession: () -> Boolean,
    onStart: () -> Unit,
) {
    val activity = DetoxActivities[page % DetoxActivities.size]
    val cover = if (activity.meadow || activity.pets) null else rememberDetoxCover(activity.cover)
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
            when {
                activity.pets -> SceneCover(
                    CatFilm,
                    coverModifier,
                    active = { !inSession() && abs(pageOffset()) < SWIPE_HIDDEN && scrollProgress() < COVER_FADE_TO },
                )
                // Rests while it is swiped away, scrolled out of sight or covered by the full screen.
                activity.meadow -> SceneCover(
                    SheepFilm,
                    coverModifier,
                    active = { !inSession() && abs(pageOffset()) < SWIPE_HIDDEN && scrollProgress() < COVER_FADE_TO },
                )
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
                onStart = if (activity.meadow || activity.pets) onStart else null,
            )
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
    onStart: (() -> Unit)?,
) {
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
                        else Modifier.clickable(onClickLabel = "Start ${activity.title}", role = Role.Button) {
                            view.hapticTap()
                            onStart()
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

// ---------------------------------------------------------------- the scenes, finished videos

/** What a scene sounds like. */
internal interface SceneTune {
    fun open(context: Context)
    fun enable(on: Boolean)
    fun fade(volume: Float)
    fun foreground(on: Boolean)
    fun release()
    fun click() {}
    fun done() {}
    /** The animals ask to stay, the first and the second time. */
    fun call(n: Int) {}
}

private object SheepTune : SceneTune {
    override fun open(context: Context) = MeadowSound.open(context)
    override fun enable(on: Boolean) = MeadowSound.enable(on)
    override fun fade(volume: Float) = MeadowSound.fade(volume)
    override fun foreground(on: Boolean) = MeadowSound.foreground(on)
    override fun release() = MeadowSound.release()
    override fun click() { MeadowSound.play(Sfx.CLICK) }
    override fun done() { MeadowSound.play(Sfx.DONE) }
    override fun call(n: Int) { if (n == 0) MeadowSound.play(Sfx.BAA, 0.96f, 0.30f) else MeadowSound.play(Sfx.BAA, 1.12f, 0.22f) }
}

private val CalmLines = listOf(
    "Let your shoulders drop. Nothing needs you for a moment.",
    "Breathe in slowly, and breathe out a little longer.",
    "The meadow is quiet. You can rest here.",
    "Let your thoughts drift by like clouds.",
    "Soften your gaze. Let the grass move on its own.",
    "One slow breath at a time. There is nowhere else to be.",
    "Let the quiet settle around you.",
)

private val CatLines = listOf(
    "Let your shoulders drop. Nothing needs you for a moment.",
    "Breathe in slowly, and breathe out a little longer.",
    "Listen to the leaves. The cats have all the time in the world.",
    "Let your thoughts drift by like falling leaves.",
    "Soften your gaze. Let the cats do the playing.",
    "One slow breath at a time. There is nowhere else to be.",
    "Let the quiet settle around you.",
)

/** One scene: its video in res/raw, the first picture of it, and the parts of the video. */
private class Film(
    val video: Int, val still: Int, val mask: Boolean, val back: Color, val tune: SceneTune, val lines: List<String>,
    val calm: SceneClip, val wake: SceneClip, val play: SceneClip, val call: SceneClip, val plead: SceneClip, val leave: SceneClip,
    /** Leaf colours. Every Start goes on to the next one. */
    val tones: List<LeafTone?> = listOf(null),
) {
    @Volatile private var made: SceneStage? = null
    private var tone = 0

    /** One player for the cover and the full screen, so the film never starts over between them. */
    fun stage(context: Context): SceneStage = made ?: synchronized(this) {
        made ?: SceneStage(context, hasMask = mask).also { it.open(video, calm); made = it }
    }
    fun nextTone(stage: SceneStage) { if (tones.size > 1) { tone = (tone + 1) % tones.size; stage.tint(tones[tone], 2600) } }
}

private val SheepFilm = Film(
    R.raw.sheep, R.drawable.detox_sheep, false, Color(0xFF0B1F07), SheepTune, CalmLines,
    calm = SceneClip(0, 12_000), wake = SceneClip(12_000, 16_500), play = SceneClip(18_000, 42_000),
    call = SceneClip(42_000, 46_000), plead = SceneClip(46_000, 52_000), leave = SceneClip(52_000, 57_000, 2.2f),
)

private val CatFilm = Film(
    R.raw.cats, R.drawable.detox_cover_pets, true, Color(0xFF0B1208), CatTune, CatLines,
    calm = SceneClip(0, 12_000), wake = SceneClip(12_000, 18_000), play = SceneClip(18_000, 42_000),
    call = SceneClip(42_000, 46_000), plead = SceneClip(46_000, 52_000), leave = SceneClip(52_000, 60_000, 2f),
    // dark, middle, bright. Null is the golden colour of the video itself.
    tones = listOf(
        null,
        LeafTone(0x2A0505, 0xB3211A, 0xFF8A62),     // red
        LeafTone(0x0A1C08, 0x4C8A2C, 0xC9E486),     // green
        LeafTone(0x32101E, 0xD0648C, 0xFFD3DF),     // pink
        LeafTone(0x23262B, 0xB9BDC2, 0xFFFFFF),     // white
    ),
)

/** The first picture of the video, cut the same way as the video. */
@Composable
private fun SceneStill(film: Film, modifier: Modifier, full: Boolean) {
    val still = rememberDetoxCover(film.still) ?: return
    val root = LocalView.current.rootView
    Canvas(modifier) {
        val whole = if (full) size.height else max(root.height.toFloat(), size.height)
        val k = max(size.width / still.width, whole / still.height)
        withTransform({ clipRect(); translate((size.width - still.width * k) / 2f, 0f); scale(k, k, Offset.Zero) }) { drawImage(still) }
    }
}

/** What is behind the video: the picture it stopped at when the app was left, before that the still. */
@Composable
private fun SceneBack(film: Film, last: ImageBitmap?, modifier: Modifier, full: Boolean) {
    if (last == null) SceneStill(film, modifier, full)
    else Canvas(modifier) { drawImage(last, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt())) }
}

private fun SceneView?.picture(): ImageBitmap? = runCatching { this?.takeIf { it.isAvailable }?.let { it.getBitmap(it.width / 2, it.height / 2) }?.asImageBitmap() }.getOrNull()

/** The quiet scene on the Detox page: the still at once, then the video on top of it. */
@Composable
private fun SceneCover(film: Film, modifier: Modifier = Modifier, active: () -> Boolean) {
    val stage = film.stage(LocalContext.current)
    val run by rememberUpdatedState(active)
    var ready by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(if (ready) 1f else 0f, tween(280), label = "meadow")
    var inFront by remember { mutableStateOf(true) }
    val owner = LocalLifecycleOwner.current
    val who = remember { "cover" + System.nanoTime() }
    var view by remember { mutableStateOf<SceneView?>(null) }
    var last by remember { mutableStateOf<ImageBitmap?>(null) }
    DisposableEffect(owner) {
        val watch = LifecycleEventObserver { _, e ->
            // Only when the app is really out of sight. Under a popup the film goes on.
            if (e == Lifecycle.Event.ON_STOP) { if (ready) view.picture()?.let { last = it }; inFront = false }
            if (e == Lifecycle.Event.ON_START) inFront = true
        }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch); stage.want(who, false) }
    }
    LaunchedEffect(Unit) { snapshotFlow { inFront && run() }.collect { stage.want(who, it) } }
    SceneBack(film, last, modifier, false)
    AndroidView(
        factory = { c -> SceneView(c, stage, false, { shown }) { ready = true }.also { view = it } },
        onRelease = { it.finish() },
        modifier = modifier,
    )
}

private fun minutesOf(duration: String): Int = duration.filter { it.isDigit() }.toIntOrNull()?.let { if (duration.endsWith("h")) it * 60 else it } ?: 30

/** The whole screen, all the animals, until the time is over or the user leaves. */
@Composable
private fun SceneSession(film: Film, duration: String, onClosed: () -> Unit) {
    val context = LocalContext.current
    val stage = film.stage(context)
    var asking by remember { mutableStateOf(false) }     // the pause screen
    var home by remember { mutableStateOf(false) }       // the sheep are back at their pegs
    var gone by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf<SceneView?>(null) }
    var last by remember { mutableStateOf<ImageBitmap?>(null) }
    var soundOn by remember { mutableStateOf(true) }
    var calmLine by remember { mutableIntStateOf(0) }
    val soundOnNow by rememberUpdatedState(soundOn)
    LaunchedEffect(Unit) { while (true) { delay(18_000); calmLine = (calmLine + 1) % film.lines.size } }
    val shown by animateFloatAsState(
        if (ready && !gone && !leaving) 1f else 0f,
        // Leaving: the page comes back slowly while the sheep are still on their way home.
        if (gone) tween(260) else if (leaving) tween(1500, delayMillis = 150, easing = CubicBezierEasing(0.4f, 0f, 0.4f, 1f)) else tween(420, easing = CubicBezierEasing(0.45f, 0f, 0.2f, 1f)),
        label = "session",
    )
    val words by animateFloatAsState(if (ready && !leaving && !asking) 1f else 0f, tween(if (leaving || asking) 200 else 460, delayMillis = if (leaving || asking) 0 else 220), label = "words")
    val panel by animateFloatAsState(if (asking) 1f else 0f, tween(320), label = "panel")
    val sound by animateFloatAsState(if (leaving) 0f else 1f, tween(if (leaving) 1500 else 0), label = "sound")
    // Without a video the still picture has to do.
    LaunchedEffect(Unit) { delay(700); ready = true }
    DisposableEffect(stage) {
        stage.want("session", true)
        onDispose { stage.mirror(false); if (!home) stage.play(film.calm); stage.want("session", false) }
    }
    // Start the wake-up at once; the first frame of it is ready before the full screen has finished fading in.
    LaunchedEffect(Unit) { stage.play(film.wake, film.play); film.nextTone(stage) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { runCatching { film.tune.open(context.applicationContext) } }
        film.tune.enable(soundOnNow)
        film.tune.fade(shown)
    }
    LaunchedEffect(Unit) { snapshotFlow { shown * sound }.collect { film.tune.fade(it) } }
    var end by rememberSaveable { mutableStateOf(android.os.SystemClock.elapsedRealtime() + minutesOf(duration) * 60_000L) }
    var left by remember { mutableStateOf((end - android.os.SystemClock.elapsedRealtime()) / 1000) }
    fun ask() { if (!leaving && !asking) { asking = true; stage.play(film.call, film.plead) } }
    fun stay() { if (asking) { asking = false; stage.play(film.play) } }
    fun leave() { asking = false; leaving = true }
    val closed by rememberUpdatedState(onClosed)

    Dialog(
        onDismissRequest = { if (leaving) gone = true else if (asking) stay() else ask() },
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val here = LocalView.current
        val owner = LocalLifecycleOwner.current
        DisposableEffect(owner) {
            val watch = LifecycleEventObserver { _, e ->
                if (e == Lifecycle.Event.ON_STOP) { view.picture()?.let { last = it }; film.tune.foreground(false); stage.want("session", false) }
                if (e == Lifecycle.Event.ON_START) { film.tune.foreground(true); stage.want("session", true) }
            }
            owner.lifecycle.addObserver(watch)
            onDispose { owner.lifecycle.removeObserver(watch); film.tune.release() }
        }
        DisposableEffect(here) {
            (here.parent as? DialogWindowProvider)?.window?.let { w ->
                w.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
                w.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
                w.setWindowAnimations(0)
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
            var last = android.os.SystemClock.elapsedRealtime()
            while (left > 0 && !leaving) {
                delay(250)
                val now = android.os.SystemClock.elapsedRealtime()
                if (asking) end += now - last                    // the time waits on the pause screen
                last = now
                left = ((end - now + 999) / 1000).coerceAtLeast(0)
            }
            if (!leaving) { film.tune.done(); here.hapticDone(); delay(1200); leave() }
        }
        // They call softly, twice, and then just wait.
        LaunchedEffect(asking) {
            if (asking) { delay(1500); film.tune.call(0); delay(2700); film.tune.call(1) }
        }
        // Closing: the film goes on in the cover, so the page can already come back while they walk.
        LaunchedEffect(leaving) {
            if (leaving) { stage.mirror(true); home = true; stage.play(film.leave, film.calm); delay(1700); closed() }
        }
        LaunchedEffect(gone) { if (gone) { delay(280); closed() } }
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
                .pointerInput(Unit) { detectTapGestures { if (leaving) gone = true } },
        ) {
            val u = maxWidth / 390f
            // The still is always behind the video, so the page below never shines through.
            SceneBack(film, last, Modifier.fillMaxSize().graphicsLayer { alpha = if (leaving) 0f else shown }.background(film.back), true)
            AndroidView(
                factory = { c -> SceneView(c, stage, true, { shown }) { ready = true }.also { view = it } },
                onRelease = { it.finish() },
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().graphicsLayer { alpha = words }) {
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
                            .clip(CircleShape)
                            .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "End detox") {
                                here.hapticTap(); film.tune.click(); ask()
                            },
                    ) {
                        drawCircle(Color.White.copy(alpha = 0.10f))
                        val a = size.width * 0.36f
                        val b = size.width * 0.64f
                        drawLine(Color.White, Offset(a, a), Offset(b, b), size.width * 0.045f, StrokeCap.Round)
                        drawLine(Color.White, Offset(b, a), Offset(a, b), size.width * 0.045f, StrokeCap.Round)
                    }
                    Text(
                        text = "Relaxing",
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
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClickLabel = if (soundOn) "Mute sounds" else "Unmute sounds",
                            ) {
                                here.hapticTap()
                                soundOn = !soundOn
                                film.tune.enable(soundOn)
                            },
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
                        text = film.lines[i],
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
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.34f))
                        .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = "End detox", role = Role.Button) { here.hapticTap(); film.tune.click(); ask() }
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
            if (panel > 0f) Box(
                Modifier.fillMaxSize().graphicsLayer { alpha = panel }.background(Color.Black.copy(alpha = 0.30f))
                    .pointerInput(Unit) { detectTapGestures { } },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    Modifier
                        .width(u * 236f)
                        .graphicsLayer { scaleX = 0.94f + 0.06f * panel; scaleY = scaleX }
                        .clip(RoundedCornerShape(u * 28f))
                        .background(Color(0xE60B0D0B))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(u * 28f))
                        .padding(u * 20f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Leaving already?", color = KomaColors.Cream, fontFamily = CalSansFamily, fontSize = with(density) { (u * 21f).toSp() })
                    Spacer(Modifier.height(u * 6f))
                    Text(
                        if (left > 90) "${(left + 59) / 60} minutes left" else "Almost done",
                        color = KomaColors.Cream.copy(alpha = 0.62f), fontFamily = CalSansFamily, fontSize = with(density) { (u * 13f).toSp() },
                    )
                    Spacer(Modifier.height(u * 18f))
                    Row(horizontalArrangement = Arrangement.spacedBy(u * 10f)) {
                        for (stays in listOf(false, true)) Box(
                            Modifier
                                .weight(1f)
                                .height(u * 44f)
                                .clip(CircleShape)
                                .background(if (stays) Color(0xFFA9C7A4) else Color.White.copy(alpha = 0.09f))
                                .clickable(remember { MutableInteractionSource() }, indication = null, role = Role.Button) {
                                    if (asking) { here.hapticTap(); film.tune.click(); if (stays) stay() else leave() }
                                },
                            contentAlignment = Alignment.Center,
                        ) { Label(if (stays) "Stay" else "End", u * 15, color = if (stays) Color(0xFF0B120A) else KomaColors.Cream) }
                    }
                }
            }
        }
    }
}

private fun android.view.View.hapticDone() { performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS) }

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
