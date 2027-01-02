package com.rajatxo.koma.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.components.glowBackground
import com.rajatxo.koma.ui.foundation.KomaTab
import com.rajatxo.koma.ui.foundation.KomaTabCapsule
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.komaIsLandscape
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home — the canvas every tab lives on. Same black plus top glow as the
 * onboarding, the wordmark top-left and the profile button top-right, and the
 * tab capsule at the bottom. The page under the header switches with the tab.
 */
@Composable
fun HomeScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas),
    ) {
        val width = komaDesignWidth(maxWidth, maxHeight)
        val height = maxHeight
        val landscape = komaIsLandscape(maxWidth, maxHeight)
        // a session still on the clock is where the app opens: the focus page, full screen
        var activeTab by rememberSaveable {
            // TEMP: open on the timer page to watch the background loading.
            mutableStateOf(KomaTab.Timer)
        }
        var profileOpen by rememberSaveable { mutableStateOf(false) }
        var settingsOpen by rememberSaveable { mutableStateOf(false) }

        // Build the fog's noise tables off the main thread so Timer opens ready.
        LaunchedEffect(Unit) { launch(Dispatchers.Default) { warmTimerBackground() } }

        // Top glow on every page except Timer, which lights its own clock instead.
        if (activeTab != KomaTab.Timer) Box(Modifier.fillMaxSize().glowBackground())

        Crossfade(
            targetState = activeTab,
            animationSpec = tween(durationMillis = 220),
            label = "tabPage",
        ) { tab ->
            when (tab) {
                KomaTab.Home -> Box(Modifier.fillMaxSize())
                KomaTab.Tasks -> TasksScreen(width = width)
                KomaTab.Timer -> TimerScreen()
                KomaTab.Blocker -> BlockerScreen()
            }
        }

        // Wordmark and profile sit above the fog on Home; other tabs own their own top.
        AnimatedVisibility(
            visible = activeTab == KomaTab.Home,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
        ) {
            Header(width = width, height = height, onProfile = { profileOpen = true })
        }

        // Timer has no header, just its page title top-left.
        val watchFull = activeTab == KomaTab.Timer && timerIsFullScreen
        AnimatedVisibility(
            visible = activeTab == KomaTab.Timer && !watchFull,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = width * 0.065f,
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.012f,
                ),
        ) {
            Text(
                text = "Focus",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        // Desk has no header either; its page title sits top-left like Focus.
        AnimatedVisibility(
            visible = activeTab == KomaTab.Tasks,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = width * 0.065f,
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.012f,
                ),
        ) {
            Text(
                text = "Desk",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        // Detox has no header either; its page title sits top-left like Focus,
        // with the long borderless fade-black search capsule beside it.
        AnimatedVisibility(
            visible = activeTab == KomaTab.Blocker,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(
                    start = width * 0.065f,
                    end = width * 0.065f,
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.012f,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DetoxMorphTitle(
                    fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
                    modifier = Modifier.weight(1f),
                )
                // Transparent glass pill like the cover Start button: search | three-dot menu.
                val pill = RoundedCornerShape(50)
                Row(
                    modifier = Modifier
                        .width(width * 0.205f)
                        .height(width * 0.095f)
                        .background(Color.White.copy(alpha = 0.18f), pill),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetoxSearchGlyph(
                            size = width * 0.045f,
                            tint = KomaColors.Cream.copy(alpha = 0.92f),
                        )
                    }
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(width * 0.095f * 0.55f)
                            .background(KomaColors.Cream.copy(alpha = 0.26f)),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(onClickLabel = "Graphics") { SceneQualityCard.open() },
                        contentAlignment = Alignment.Center,
                    ) {
                        DetoxMoreGlyph(
                            size = width * 0.045f,
                            tint = KomaColors.Cream.copy(alpha = 0.92f),
                        )
                    }
                }
            }
        }

        // White nav capsule, centred at the bottom, nav inset owned here.
        AnimatedVisibility(
            visible = !watchFull,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = if (landscape) maxWidth * 0.52f else 0.dp,
                    bottom = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding() + height * 0.012f,
                ),
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KomaTabCapsule(
                    tabs = KomaTab.entries.toList(),
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it },
                )
            }
        }
        // Profile opens over everything, nav capsule included.
        AnimatedVisibility(
            visible = profileOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160)),
        ) {
            ProfileScreen(onClose = { profileOpen = false }, onSettings = { settingsOpen = true })
        }
        AnimatedVisibility(
            visible = settingsOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160)),
        ) {
            SettingsScreen(onClose = { settingsOpen = false })
        }
    }
}

/** Three-dot menu glyph for the Detox capsule (drawn in code, no drawable). */
@Composable
private fun DetoxMoreGlyph(size: Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension * 0.135f
        val cy = this.size.height / 2f
        val cx = this.size.width / 2f
        val gap = this.size.width * 0.29f
        drawCircle(tint, r, Offset(cx - gap, cy))
        drawCircle(tint, r, Offset(cx, cy))
        drawCircle(tint, r, Offset(cx + gap, cy))
    }
}

/** Magnifier glyph for the Detox search capsule (drawn in code, no drawable). */
@Composable
private fun DetoxSearchGlyph(size: Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val stroke = this.size.minDimension * 0.10f
        val r = this.size.minDimension * 0.30f
        val c = Offset(this.size.width * 0.42f, this.size.height * 0.42f)
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = stroke))
        drawLine(
            color = tint,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(this.size.width * 0.86f, this.size.height * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/** Opal-style header: wordmark top-left, profile button top-right. */
@Composable
private fun Header(width: Dp, height: Dp, onProfile: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = width * 0.065f,
                end = width * 0.065f,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                    height * 0.012f,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Koma",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Icon(
            painter = painterResource(R.drawable.ic_profile),
            contentDescription = "Profile",
            tint = KomaColors.Cream,
            modifier = Modifier
                .size(width * 0.088f)
                .clickable { onProfile() },
        )
    }
}

/*
 * Focus full-screen watch helpers.
 */

private const val IntroSeconds = 1.2f     // opening animation length
private const val IntroZoom = 0.5f        // how close the camera starts

/** Seconds since the page opened; starts once the watch is ready. */
@Composable
fun rememberWatchTime(ready: Boolean, startAt: Float = 0f, motion: Boolean = true): FloatState {
    val time = remember { mutableFloatStateOf(startAt) }
    LaunchedEffect(ready, motion) {
        if (!ready) return@LaunchedEffect
        val start = withFrameNanos { it }
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            val sinceStart = now - start
            // Full rate through the opening move, then 30 fps for the slow idle drift.
            if (sinceStart >= 2_500_000_000L && last != 0L && now - last < 33_000_000L) continue
            last = now
            val next = startAt + sinceStart / 1_000_000_000f
            // Reduce motion: play the opening move once, then freeze sway and dust.
            if (!motion && next >= IntroSeconds) {
                time.floatValue = maxOf(startAt, IntroSeconds)
                break
            }
            time.floatValue = next
        }
    }
    return time
}

private fun remaining(t: Float): Float {
    val p = (t / IntroSeconds).coerceIn(0f, 1f)
    return (1f - p) * (1f - p) * (1f - p)
}

/** The opening camera move of the watch. It ends completely still. */
fun DrawScope.watchMotion(t: Float, c: Offset, content: DrawScope.() -> Unit) {
    val u = remaining(t)
    withTransform({
        scale(1f + IntroZoom * u, 1f + IntroZoom * u, c)
        rotate(-6f * u, c)
    }, content)
}

/** Where the watch sits in full screen, as a fraction of the height: a little above dead centre. */
const val FullCenterY = 0.46f

private fun DrawScope.fullShift(c: Offset, m: Float): Float = (size.height * FullCenterY - c.y) * m

/** Glides the watch to the middle of the screen. */
fun DrawScope.fullMotion(c: Offset, m: Float, content: DrawScope.() -> Unit) {
    val shift = fullShift(c, m)
    withTransform({
        translate(0f, shift)
        scale(1f + 0.08f * m, 1f + 0.08f * m, c)
    }, content)
}

// ---------- watch gold effect ----------

/** Progress at which the metal is pure gold. */
const val PureGoldAt = 0.95f

/** Share of the metal that is gold, for a session that is [progress] (0..1) complete. */
fun goldAmount(progress: Float): Float = (progress / PureGoldAt).coerceIn(0f, 1f)

private fun toGold(px: Int): Int {
    val lum = (0.3f * (px shr 16 and 255) + 0.59f * (px shr 8 and 255) + 0.11f * (px and 255)) / 255f
    val v = (lum * 1.6f + 0.03f).coerceIn(0f, 1f)
    fun channel(x: Float) = (x.coerceIn(0f, 1f) * 255).toInt()
    return android.graphics.Color.argb(
        px ushr 24,
        channel(v * 1.25f), channel(v * 0.93f + 0.04f * v * v * v), channel(v * 0.40f + 0.36f * v * v * v * v),
    )
}

/** A gold copy of any silver picture, used for the watch case. */
fun goldCopy(source: Bitmap): ImageBitmap {
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)
    for (i in pixels.indices) pixels[i] = toGold(pixels[i])
    return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/**
 * Blotchy noise kept in the alpha channel. The values are spread evenly, so a
 * threshold of 0.3 uncovers exactly 30% of the surface.
 */
private val wearMask: ImageBitmap by lazy {
    val size = 256
    val random = java.util.Random(12)
    val noise = FloatArray(size * size)
    for ((cell, weight) in listOf(28 to 0.55f, 11 to 0.3f, 4 to 0.15f)) {
        val side = size / cell + 2
        val grid = FloatArray(side * side) { random.nextFloat() }
        for (y in 0 until size) for (x in 0 until size) {
            val gx = x / cell
            val gy = y / cell
            val fx = (x % cell) / cell.toFloat()
            val fy = (y % cell) / cell.toFloat()
            val top = grid[gy * side + gx] * (1 - fx) + grid[gy * side + gx + 1] * fx
            val low = grid[(gy + 1) * side + gx] * (1 - fx) + grid[(gy + 1) * side + gx + 1] * fx
            noise[y * size + x] += weight * (top * (1 - fy) + low * fy)
        }
    }
    val order = noise.indices.sortedBy { noise[it] }
    val pixels = IntArray(size * size)
    order.forEachIndexed { rank, i -> pixels[i] = (rank * 255 / (order.size - 1)) shl 24 }
    Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

/** Draws [silver], with patches of [gold] showing through; [amount] runs from 0 to 1. */
fun DrawScope.goldReveal(
    silver: ImageBitmap, gold: ImageBitmap?, amount: Float,
    dstOffset: IntOffset, dstSize: IntSize, alpha: Float = 1f,
) {
    fun draw(image: ImageBitmap) = drawImage(
        image = image, dstOffset = dstOffset, dstSize = dstSize,
        alpha = alpha, filterQuality = FilterQuality.Medium,
    )
    if (gold == null || amount <= 0f) {
        draw(silver)
        return
    }
    if (amount >= 1f) {
        draw(gold)
        return
    }
    draw(silver)
    val bounds = Rect(
        dstOffset.x.toFloat(), dstOffset.y.toFloat(),
        (dstOffset.x + dstSize.width).toFloat(), (dstOffset.y + dstSize.height).toFloat(),
    )
    val edge = 8f   // how crisp the border of each patch is
    val threshold = amount * (1f + 1f / edge) * 255f
    val cut = ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, 0f, 0f,
                0f, 0f, 0f, -edge, edge * threshold,
            ),
        ),
    )
    drawContext.canvas.saveLayer(bounds, Paint())
    draw(gold)
    drawImage(
        image = wearMask, dstOffset = dstOffset, dstSize = dstSize,
        colorFilter = cut, blendMode = BlendMode.DstIn,
    )
    drawContext.canvas.restore()
}
