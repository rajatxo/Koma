package com.rajatxo.koma.ui.screens

import androidx.compose.ui.graphics.nativeCanvas
import android.os.Build
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.service.FocusService
import com.rajatxo.koma.ui.components.glowBackground
import com.rajatxo.koma.ui.foundation.KomaTab
import com.rajatxo.koma.ui.foundation.KomaTabCapsule
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.komaIsLandscape
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import kotlin.math.*
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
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
        val context = LocalContext.current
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

        // Build the fog's noise tables and the chains while Home is on screen,
        // so Timer opens with everything ready.
        val watchR = with(LocalDensity.current) { watchRadius(width.toPx().roundToInt().toFloat()) }
        LaunchedEffect(watchR) {
            launch(Dispatchers.Default) { warmTimerBackground() }
            warmWatch(context, watchR)
            warmChains(watchR, context.cacheDir)
        }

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
 * Chains around the watch. Everything is laid out on a 1080-wide design board
 * where the watch centre is (540, 796) and its radius 388, then scaled to the
 * real watch, so the chains always line up with it.
 */

private const val IntroSeconds = 1.2f     // opening animation length
private const val IntroZoom = 0.5f        // how close the camera starts
private const val FrontShadow = 0.28f     // shadow of the nearest chain
private const val SwayAmount = 1f         // slow idle movement of the chains
private const val LastLinksFrom = 820f    // design x where the last big links start to blur more
private const val LastLinksBlur = 15f     // how soft they get (the rest of the front chain uses 6)

private class Spec(
    val points: List<Offset>, val size0: Float, val size1: Float, val gain: Float,
    val hook: Boolean = false, val bezier: Boolean = false,
)

private class Layer(
    val image: ImageBitmap, val gold: ImageBitmap?, val left: Float, val top: Float,
    val width: Float, val height: Float, val goldable: Boolean = true,
)

class ChainScene internal constructor(
    internal val far: Any, internal val back: Any, internal val hook: Any,
    internal val shadow: Any, internal val front: Any,
    internal val top: Any, internal val bottom: Any, internal val farRight: Any,
)

private val builder = CoroutineScope(Dispatchers.Default + SupervisorJob())

private const val ChainCacheVersion = 1
private const val CacheSaveDelayMillis = 3000L

@Volatile private var cached: Pair<Float, ChainScene>? = null
private var pending: Pair<Float, Deferred<ChainScene>>? = null

/** One build per size; the warm-up and the page wait on the same job. */
private fun request(radius: Float, cacheDir: File?): Deferred<ChainScene> = synchronized(builder) {
    val ready = cached
    if (ready != null && abs(ready.first - radius) < 1f) return@synchronized CompletableDeferred(ready.second)
    val running = pending
    if (running != null && abs(running.first - radius) < 1f) return@synchronized running.second
    builder.async {
        val loaded = cacheDir?.let { loadScene(radius, it) }
        if (loaded != null) {
            loaded.toScreen()
            cached = radius to loaded
            return@async loaded
        }
        val scene = buildScene(radius / 388f)
        scene.toScreen()
        cached = radius to scene
        if (cacheDir != null) builder.launch {
            // Save after the first frames settle, so the encode doesn't jank the reveal.
            delay(CacheSaveDelayMillis)
            saveScene(scene, radius, cacheDir)
        }
        scene
    }.also { pending = radius to it }
}

/** Call early (e.g. from Home) so the intro starts the moment the tab opens. */
fun warmChains(radius: Float, cacheDir: File? = null) {
    if (radius > 0f) request(radius, cacheDir)
}

/** Builds (or loads from the last launch) the chain images off the main thread. */
@Composable
fun rememberChainScene(watchRadius: Float): State<ChainScene?> {
    val cacheDir = LocalContext.current.cacheDir
    return produceState(
        initialValue = cached?.takeIf { abs(it.first - watchRadius) < 1f }?.second,
        key1 = watchRadius,
        key2 = cacheDir,
    ) {
        if (value == null && watchRadius > 0f) value = request(watchRadius, cacheDir).await()
    }
}

private fun ChainScene.parts(): List<Pair<String, Layer>> = listOf(
    "far" to far as Layer,
    "back" to back as Layer,
    "hook" to hook as Layer,
    "shadow" to shadow as Layer,
    "front" to front as Layer,
    "top" to top as Layer,
    "bottom" to bottom as Layer,
    "farRight" to farRight as Layer,
)

private fun saveScene(scene: ChainScene, radius: Float, cacheDir: File) {
    runCatching {
        val root = File(cacheDir, "chains_v$ChainCacheVersion")
        val key = "r${radius.roundToInt()}"
        val target = File(root, key)
        val tmp = File(root, "$key.tmp")
        tmp.deleteRecursively()
        tmp.mkdirs()
        val parts = scene.parts()
        for ((name, layer) in parts) {
            File(tmp, "$name.png").outputStream().use { out ->
                if (!layer.image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    error("encode $name")
                }
            }
        }
        DataOutputStream(FileOutputStream(File(tmp, "meta.bin")).buffered()).use { out ->
            out.writeInt(parts.size)
            for ((name, layer) in parts) {
                out.writeUTF(name)
                out.writeFloat(layer.left)
                out.writeFloat(layer.top)
                out.writeFloat(layer.width)
                out.writeFloat(layer.height)
                out.writeBoolean(layer.goldable)
            }
        }
        target.deleteRecursively()
        if (!tmp.renameTo(target)) error("rename cache")
    }
}

private fun loadScene(radius: Float, cacheDir: File): ChainScene? = runCatching {
    val target = File(File(cacheDir, "chains_v$ChainCacheVersion"), "r${radius.roundToInt()}")
    if (!target.isDirectory) return@runCatching null
    val parts = LinkedHashMap<String, Layer>()
    DataInputStream(FileInputStream(File(target, "meta.bin")).buffered()).use { inp ->
        repeat(inp.readInt()) {
            val name = inp.readUTF()
            val left = inp.readFloat()
            val top = inp.readFloat()
            val width = inp.readFloat()
            val height = inp.readFloat()
            val goldable = inp.readBoolean()
            val bitmap = BitmapFactory.decodeFile(File(target, "$name.png").absolutePath)
                ?: error("decode $name")
            parts[name] = Layer(bitmap.asImageBitmap(), null, left, top, width, height, goldable)
        }
    }
    fun part(name: String): Layer = parts[name] ?: error("missing $name")
    ChainScene(
        far = part("far"), back = part("back"), hook = part("hook"), shadow = part("shadow"),
        front = part("front"), top = part("top"), bottom = part("bottom"), farRight = part("farRight"),
    )
}.getOrNull()

/** Gold copies are only built once a session actually starts, not during launch. */
private fun Layer.gilded(): Layer {
    if (!goldable || gold != null) return this
    val source = image.asAndroidBitmap()
    val w = source.width
    val h = source.height
    val pixels = IntArray(w * h)
    source.getPixels(pixels, 0, w, 0, 0, w, h)
    for (i in pixels.indices) pixels[i] = toGold(pixels[i])
    val gilded = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    return Layer(image, gilded, left, top, width, height, goldable)
}

fun ChainScene.withGold(): ChainScene = ChainScene(
    far = (far as Layer).gilded(),
    back = (back as Layer).gilded(),
    hook = (hook as Layer).gilded(),
    shadow = shadow,
    front = (front as Layer).gilded(),
    top = (top as Layer).gilded(),
    bottom = (bottom as Layer).gilded(),
    farRight = (farRight as Layer).gilded(),
)

// The gold chains are made once and kept, so the page does not gild them again on every visit.
@Volatile private var gilded: Pair<ChainScene, ChainScene>? = null

/** The gold version of this scene, if it is already there. */
fun ChainScene.goldNow(): ChainScene? = gilded?.takeIf { it.first === this }?.second

/** Makes the gold version, or returns the one made before. Call it off the main thread. */
fun ChainScene.goldOnce(): ChainScene = goldNow() ?: withGold().also { it.toScreen(); gilded = this to it }

/** Hands the pictures to the graphics chip early, so the first frame does not have to. */
private fun ChainScene.toScreen() = parts().forEach { (_, l) -> l.image.prepareToDraw(); l.gold?.prepareToDraw() }

/**
 * Seconds since the page opened; starts once the chains are ready. [startAt] starts the clock
 * further along, which skips the opening camera move and the sway settling.
 */
@Composable
fun rememberChainTime(ready: Boolean, startAt: Float = 0f, motion: Boolean = true): FloatState {
    val time = remember { mutableFloatStateOf(startAt) }
    LaunchedEffect(ready, motion) {
        if (!ready) return@LaunchedEffect
        var gone = 0f
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            // Full rate through the opening move, then 30 fps for the slow idle drift.
            if (gone >= 2.5f && now - last < 30_000_000L) continue
            // A slow frame (the page being built) makes the camera wait, it does not skip the move.
            gone += ((now - last) / 1_000_000_000f).coerceIn(0f, if (gone < 2.5f) 0.034f else 0.1f)
            last = now
            val next = startAt + gone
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

private fun sway(t: Float, speed: Float, phase: Float = 0f): Float =
    ((t - IntroSeconds * 0.7f) / 1.5f).coerceIn(0f, 1f) * sin(t * speed + phase) * SwayAmount

/** The opening camera move of the watch. It ends completely still. */
fun DrawScope.watchMotion(t: Float, c: Offset, content: DrawScope.() -> Unit) {
    val u = remaining(t)
    withTransform({
        scale(1f + IntroZoom * u, 1f + IntroZoom * u, c)
        rotate(-6f * u, c)
    }, content)
}

private fun DrawScope.layer(item: Any, c: Offset, k: Float, alpha: Float = 1f, gold: Float = 0f) {
    val l = item as Layer
    goldReveal(
        l.image, l.gold, gold,
        IntOffset((c.x + (l.left - 540f) * k).roundToInt(), (c.y + (l.top - 796f) * k).roundToInt()),
        IntSize((l.width * k).roundToInt(), (l.height * k).roundToInt()),
        alpha,
    )
}

/** Where the watch sits in full screen, as a fraction of the height: a little above dead centre. */
const val FullCenterY = 0.46f

private fun DrawScope.fullShift(c: Offset, m: Float): Float = (size.height * FullCenterY - c.y) * m

/** Glides the watch, and whatever is fixed to it, to the middle of the screen. */
fun DrawScope.fullMotion(c: Offset, m: Float, content: DrawScope.() -> Unit) {
    val shift = fullShift(c, m)
    withTransform({
        translate(0f, shift)
        scale(1f + 0.08f * m, 1f + 0.08f * m, c)
    }, content)
}

/** Draw before the watch. */
fun DrawScope.chainsBehind(scene: ChainScene?, t: Float, c: Offset, r: Float, m: Float, gold: Float) {
    scene ?: return
    val k = r / 388f
    val u = remaining(t)
    val shift = fullShift(c, m)   // read here: a transform block cannot ask the DrawScope
    withTransform({
        translate(-90f * u * k, (60f * u + 9f * sway(t, 0.45f, 1f)) * k + shift * 0.4f)
        scale(1f + 0.28f * u, 1f + 0.28f * u, c)
        rotate(-4f * u + 0.5f * sway(t, 0.55f), c)
    }) {
        layer(scene.far, c, k, gold = gold)
        if (m < 1f) layer(scene.farRight, c, k, 1f - m, gold)
    }
    val full = Offset(c.x, size.height * FullCenterY)
    if (m > 0f) {
        withTransform({ translate(9f * sway(t, 0.4f) * k, (-70f * (1f - m) + 6f * sway(t, 0.4f, 1f)) * k) }) {
            layer(scene.top, full, k, m, gold)
        }
        withTransform({ translate(-9f * sway(t, 0.45f, 2f) * k, (90f * (1f - m) - 6f * sway(t, 0.45f)) * k) }) {
            layer(scene.bottom, full, k, m, gold)
        }
    }
    fullMotion(c, m) {
        withTransform({
            translate(16f * sway(t, 0.5f) * k, -8f * sway(t, 0.5f) * k)
            scale(1f + 0.42f * u, 1f + 0.42f * u, c)
            rotate(10f * u, c)
        }) { layer(scene.back, c, k, gold = gold) }
    }
}

/** Draw after the watch. */
fun DrawScope.chainsFront(scene: ChainScene?, t: Float, c: Offset, r: Float, m: Float, gold: Float) {
    scene ?: return
    val k = r / 388f
    val u = remaining(t)
    val shift = fullShift(c, m)   // read here: a transform block cannot ask the DrawScope
    val hookPoint = Offset(c.x - 94f * k, c.y - 523f * k)
    fullMotion(c, m) {
        watchMotion(t, c) {
            withTransform({ rotate(1.1f * sway(t, 0.7f), hookPoint) }) { layer(scene.hook, c, k, gold = gold) }
        }
    }
    withTransform({ translate(0f, shift * 1.15f) }) {
        withTransform({
            translate((-340f * u + 22f * sway(t, 0.42f)) * k, (170f * u + 10f * sway(t, 0.42f)) * k)
            scale(1f + 0.65f * u, 1f + 0.65f * u, c)
            rotate(-9f * u, c)
        }) {
            withTransform({ translate(-14f * k, 30f * k) }) { layer(scene.shadow, c, k, FrontShadow) }
            layer(scene.front, c, k, gold = gold)
        }
    }
    // the black floor is fixed in TimerScreen now
}

// ---------- building the chains ----------

private fun p(x: Int, y: Int) = Offset(x.toFloat(), y.toFloat())

// The layers are independent, so they are painted side by side: one per core instead of a queue.
private suspend fun buildScene(k: Float): ChainScene = coroutineScope {
    val far = async {
        finish(
            render(
                listOf(
                    Spec(listOf(p(-160, 1090), p(10, 1300), p(150, 1440), p(300, 1470), p(430, 1370), p(520, 1170), p(560, 980)), 1.15f, 1.15f, 0.55f),
                    Spec(listOf(p(-150, 330), p(60, 500), p(190, 640), p(320, 720), p(500, 760)), 0.95f, 0.95f, 0.45f),
                ),
                k * 0.6f,
            ),
            k, blurRadius = 12f,
        )
    }
    val back = async {
        finish(
            render(
                listOf(
                    Spec(
                        listOf(p(-150, 950), p(30, 865), p(190, 775), p(360, 690), p(590, 585), p(780, 470), p(920, 345), p(1020, 225), p(1110, 100), p(1210, -30)),
                        1.2f, 1.2f, 0.68f,
                    ),
                ),
                k * 1.35f,
            ),
            k,
        )
    }
    val hook = async {
        finish(
            render(
                listOf(Spec(listOf(p(-190, -640), p(110, 0), p(250, 290), p(424, 273)), 1.6f, 0.95f, 0.88f, hook = true, bezier = true)),
                k * 1.4f,
            ),
            k, underTitle = true,
        )
    }
    // the front chain is the same painted sheet twice: sharp, and blurred back for its shadow
    val front = async {
        render(
            listOf(Spec(listOf(p(-150, 1062), p(330, 992), p(560, 1262), p(1240, 1535)), 0.95f, 4.3f, 0.86f, bezier = true)),
            k * 1.25f,
        )
    }
    // two soft chains that only show in full screen: one above the watch, one below
    val top = async {
        finish(
            render(
                listOf(Spec(listOf(p(-130, 250), p(0, 155), p(250, -60), p(420, -160), p(600, -170), p(720, -232), p(810, -315), p(885, -382), p(1000, -392), p(1200, -392)), 1.25f, 1.15f, 0.72f)),
                k * 0.9f,
            ),
            k, blurRadius = 7f,
        )
    }
    val bottom = async {
        finish(
            render(
                listOf(Spec(listOf(p(-130, 1730), p(0, 1620), p(130, 1535), p(300, 1505), p(550, 1545), p(700, 1490), p(850, 1370), p(950, 1230), p(1080, 1090), p(1210, 990)), 1.25f, 1.4f, 0.74f)),
                k * 0.9f,
            ),
            k, blurRadius = 7f,
        )
    }
    val farRight = async {
        finish(
            render(
                listOf(Spec(listOf(p(1240, 830), p(1110, 1080), p(960, 1270), p(820, 1320), p(690, 1210), p(600, 1020), p(550, 880)), 1.15f, 1.15f, 0.55f)),
                k * 0.6f,
            ),
            k, blurRadius = 12f,
        )
    }
    val sheet = front.await()
    val sharp = async { finish(sheet, k, nearBlur = true) }
    val shadow = async { finish(sheet, k, blurRadius = 24f, shadow = true) }
    ChainScene(
        far = far.await(),
        top = top.await(),
        bottom = bottom.await(),
        farRight = farRight.await(),
        back = back.await(),
        hook = hook.await(),
        shadow = shadow.await(),
        front = sharp.await(),
    )
}

/** A painted area of the design board. [s] is pixels per design unit. */
private class Sheet(val left: Float, val top: Float, val s: Float, val w: Int, val h: Int) {
    val pixels = IntArray(w * h)
}

private fun path(spec: Spec): List<Offset> {
    val pts = spec.points
    if (spec.bezier) {
        return List(801) { i ->
            val t = i / 800f
            val q = 1 - t
            pts[0] * (q * q * q) + pts[1] * (3 * q * q * t) + pts[2] * (3 * q * t * t) + pts[3] * (t * t * t)
        }
    }
    val all = listOf(pts.first()) + pts + pts.last()
    return (1 until all.size - 2).flatMap { i ->
        val a = all[i - 1]; val b = all[i]; val c = all[i + 1]; val d = all[i + 2]
        List(120) { j ->
            val t = j / 120f
            (b * 2f + (c - a) * t + (a * 2f - b * 5f + c * 4f - d) * (t * t) + (b * 3f - a - c * 3f + d) * (t * t * t)) * 0.5f
        }
    } + pts.last()
}

private fun render(specs: List<Spec>, s: Float): Sheet {
    val paths = specs.map { path(it) }
    var minX = 3000f; var minY = 3000f; var maxX = -3000f; var maxY = -3000f
    paths.forEachIndexed { i, line ->
        line.forEachIndexed { j, q ->
            val m = 40f * (specs[i].size0 + (specs[i].size1 - specs[i].size0) * j / line.size) + 10f
            minX = min(minX, q.x - m); maxX = max(maxX, q.x + m)
            minY = min(minY, q.y - m); maxY = max(maxY, q.y + m)
        }
    }
    if (specs.any { it.hook }) maxX = max(maxX, 490f)
    minX = max(minX, -300f); minY = max(minY, -700f); maxX = min(maxX, 1340f); maxY = min(maxY, 2500f)
    val sheet = Sheet(minX, minY, s, ((maxX - minX) * s).toInt(), ((maxY - minY) * s).toInt())
    val depth = FloatArray(sheet.w * sheet.h) { -1e9f }
    val light = FloatArray(sheet.w * sheet.h)
    var thickness = 11f

    specs.forEachIndexed { n, spec ->
        val line = paths[n]
        val length = FloatArray(line.size)
        for (i in 1 until line.size) length[i] = length[i - 1] + (line[i] - line[i - 1]).getDistance()
        val total = length.last()
        fun at(d: Float): Offset {
            var i = 1
            while (i < line.size - 1 && length[i] < d) i++
            val f = ((d - length[i - 1]) / (length[i] - length[i - 1] + 1e-6f)).coerceIn(0f, 1f)
            return line[i - 1] + (line[i] - line[i - 1]) * f
        }
        if (spec.hook) {
            // the ring's leg hides whatever passes behind it
            for (y in 0 until sheet.h) for (x in 0 until sheet.w) {
                val px = x / s + sheet.left; val py = y / s + sheet.top
                val f = (((px - 441f) * 7f + (py - 248f) * 64f) / (7f * 7f + 64f * 64f)).coerceIn(0f, 1f)
                val d = hypot(px - 441f - f * 7f, py - 248f - f * 64f)
                if (d < 12.5f) depth[y * sheet.w + x] = sqrt(12.5f * 12.5f - d * d) * s
            }
            // round connector looped around the ring
            link(sheet, depth, light, Offset(446f, 273f), 1f, 0f, 90f - 33.4f, 8f, 22f, 7.5f, spec.gain)
        }
        var d = if (spec.hook) total else 0f
        var i = 0
        while (if (spec.hook) d > 0f else d < total) {
            val size = spec.size0 * (spec.size1 / spec.size0).pow(d / total)
            val pitch = 56f * size * (if (spec.hook) 0.95f else 0.985f)
            val from = if (spec.hook) d - pitch else d
            val a = at(from); val b = at(from + pitch)
            val span = (b - a).getDistance()
            if (span > 28f * size) {
                val roll = if (spec.hook) (if (i % 2 == 0) 34f else 116f) else (if (i % 2 == 0) 18f else 108f)
                link(
                    sheet, depth, light, (a + b) * 0.5f, (b.x - a.x) / span, (b.y - a.y) / span, roll,
                    17f * size, 22f * size, 11f * size, spec.gain,
                )
                thickness = max(thickness, 11f * min(size, 2.5f))
            }
            d = if (spec.hook) from else from + pitch
            i++
        }
    }
    colour(sheet, depth, light, (thickness * 0.8f * s).toInt().coerceAtLeast(1), thickness * 1.3f * s)
    return sheet
}

private fun lamp(x: Float, y: Float, z: Float, lx: Float, ly: Float, lz: Float, k: Int, i: Float): Float {
    val d = (x * lx + y * ly + z * lz) / sqrt(lx * lx + ly * ly + lz * lz)
    return if (d > 0f) i * d.pow(k) else 0f
}

/** One stadium-shaped link, a real tube in 3D with a depth test. */
private fun link(
    sheet: Sheet, depth: FloatArray, light: FloatArray, centre: Offset, tx: Float, ty: Float, roll: Float,
    a: Float, b: Float, tube: Float, gain: Float,
) {
    val s = sheet.s
    val cx = (centre.x - sheet.left) * s
    val cy = (centre.y - sheet.top) * s
    val reach = (a + b + tube) * s
    if (cx + reach < 0 || cy + reach < 0 || cx - reach > sheet.w || cy - reach > sheet.h) return
    val cr = cos(roll * PI.toFloat() / 180f)
    val sr = sin(roll * PI.toFloat() / 180f)
    // u is the link's width axis, v is at right angles to the link's plane
    val ux = -ty * cr; val uy = tx * cr; val uz = sr
    val vx = ty * uz; val vy = -tx * uz; val vz = tx * uy - ty * ux
    val around = max(12, (2f * PI.toFloat() * tube * s * 1.35f).toInt())
    val cosine = FloatArray(around) { cos(it * 2f * PI.toFloat() / around) }
    val sine = FloatArray(around) { sin(it * 2f * PI.toFloat() / around) }
    val quarter = PI.toFloat() * b
    val perimeter = 4f * a + 2f * quarter
    val steps = (perimeter * s * 1.35f).toInt()
    for (step in 0 until steps) {
        val q = perimeter * step / steps
        val x: Float; val y: Float; val ox: Float; val oy: Float
        when {
            q < 2 * a -> { x = q - a; y = b; ox = 0f; oy = 1f }
            q < 2 * a + quarter -> {
                val h = PI.toFloat() / 2 - (q - 2 * a) / b
                ox = cos(h); oy = sin(h); x = a + b * ox; y = b * oy
            }
            q < 4 * a + quarter -> { x = a - (q - 2 * a - quarter); y = -b; ox = 0f; oy = -1f }
            else -> {
                val h = -PI.toFloat() / 2 - (q - 4 * a - quarter) / b
                ox = cos(h); oy = sin(h); x = -a + b * ox; y = b * oy
            }
        }
        val lx = x * tx + y * ux; val ly = x * ty + y * uy; val lz = y * uz
        val outX = ox * tx + oy * ux; val outY = ox * ty + oy * uy; val outZ = oy * uz
        for (j in 0 until around) {
            val nz = outZ * cosine[j] + vz * sine[j]
            if (nz < -0.05f) continue
            val nx = outX * cosine[j] + vx * sine[j]
            val ny = outY * cosine[j] + vy * sine[j]
            val px = (cx + (lx + tube * nx) * s).toInt()
            val py = (cy + (ly + tube * ny) * s).toInt()
            if (px < 0 || py < 0 || px >= sheet.w || py >= sheet.h) continue
            val index = py * sheet.w + px
            val z = (lz + tube * nz) * s
            if (z <= depth[index]) continue
            depth[index] = z
            val rx = 2 * nz * nx; val ry = 2 * nz * ny; val rz = 2 * nz * nz - 1
            var l = 0.10f + 0.20f * (-ry).coerceIn(0f, 1f) +
                lamp(rx, ry, rz, 0.6f, -0.65f, 0.45f, 14, 1.15f) +
                lamp(rx, ry, rz, -0.7f, -0.55f, 0.45f, 26, 0.75f) +
                lamp(rx, ry, rz, -0.2f, -0.3f, 0.93f, 90, 0.55f) +
                lamp(rx, ry, rz, 0.1f, 0.95f, 0.25f, 10, 0.38f) +
                lamp(rx, ry, rz, -0.95f, 0.2f, 0.2f, 30, 0.3f)
            l = 1.3f * l / (1f + 0.36f * l)
            light[index] = l.coerceIn(0.004f, 1f) * gain
        }
    }
}

/** Running box blur along both directions. */
private fun blur(data: FloatArray, w: Int, h: Int, radius: Int) {
    val line = FloatArray(max(w, h))
    fun pass(start: Int, stride: Int, n: Int) {
        for (i in 0 until n) line[i] = data[start + i * stride]
        var sum = 0f
        for (i in -radius..radius) sum += line[i.coerceIn(0, n - 1)]
        for (i in 0 until n) {
            data[start + i * stride] = sum / (2 * radius + 1)
            sum += line[min(i + radius + 1, n - 1)] - line[max(i - radius, 0)]
        }
    }
    for (y in 0 until h) pass(y * w, 1, w)
    for (x in 0 until w) pass(x, w, h)
}

/** Contact shadows between links, and the pale green light from the top right. */
private fun colour(sheet: Sheet, depth: FloatArray, light: FloatArray, radius: Int, fall: Float) {
    val w = sheet.w
    val h = sheet.h
    val cover = FloatArray(w * h) { if (light[it] > 0f) 1f else 0f }
    val average = FloatArray(w * h) { if (light[it] > 0f) depth[it] else 0f }
    blur(cover, w, h, radius)
    blur(average, w, h, radius)
    val edge = max(2, (8f * sheet.s).toInt())
    for (y in 0 until h) for (x in 0 until w) {
        val i = y * w + x
        if (light[i] <= 0f) continue
        val under = ((average[i] / max(cover[i], 0.001f) - depth[i]) / fall).coerceIn(0f, 1f)
        val l = light[i] * (1f - 0.65f * under)
        val sx = x + edge
        val sy = y - edge
        val rim = if (sx >= w || sy < 0 || light[sy * w + sx] <= 0f) 0.4f else 0f
        fun mix(v: Float, mint: Float) = ((1f - (1f - v.coerceIn(0f, 1f)) * (1f - rim * mint)) * 255).toInt()
        sheet.pixels[i] = android.graphics.Color.rgb(
            mix(l * 0.91f, 0.60f), mix(l * 0.98f, 0.95f), mix(l * 1.0f, 0.84f),
        )
    }
}

/** Turns a sheet into an image at screen size, with the optional blur effects. */
private fun finish(
    sheet: Sheet, k: Float, blurRadius: Float = 0f, shadow: Boolean = false, nearBlur: Boolean = false,
    underTitle: Boolean = false,
): Any {
    val widthUnits = sheet.w / sheet.s
    val heightUnits = sheet.h / sheet.s
    // blurred images are stored small, which is cheaper and softer
    val s = if (blurRadius > 0f) k / 4f else k
    val w = max(1, (widthUnits * s).toInt())
    val h = max(1, (heightUnits * s).toInt())
    val source = Bitmap.createBitmap(sheet.pixels, sheet.w, sheet.h, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(w * h)
    Bitmap.createScaledBitmap(source, w, h, true).getPixels(pixels, 0, w, 0, 0, w, h)

    if (blurRadius > 0f || nearBlur || underTitle) {
        val channels = Array(4) { c ->
            FloatArray(w * h) { i ->
                val a = (pixels[i] ushr 24) / 255f
                if (c == 3) a else ((pixels[i] shr (16 - 8 * c)) and 255) / 255f * a
            }
        }
        val radius = max(1, ((if (nearBlur || underTitle) 6f else blurRadius * 0.7f) * s).toInt())
        val soft = channels.map { it.copyOf().also { copy -> repeat(2) { _ -> blur(copy, w, h, radius) } } }
        // the last two big links of the front chain drift a little further out of focus
        val softer = if (nearBlur) {
            val wide = max(1, (LastLinksBlur * s).toInt())
            channels.map { it.copyOf().also { copy -> repeat(2) { _ -> blur(copy, w, h, wide) } } }
        } else null
        for (i in 0 until w * h) {
            // only the links closest to the eye drift out of focus
            // 1 near the page title, 0 from a few links further down
            val title = if (underTitle) ((350f - (i / w / s + sheet.top)) / 150f).coerceIn(0f, 1f) else 0f
            val mix = if (underTitle) title else if (nearBlur) ((i % w / s + sheet.left - 690f) / 330f).coerceIn(0f, 1f) else 1f
            val last = if (softer != null) ((i % w / s + sheet.left - LastLinksFrom) / 180f).coerceIn(0f, 1f) else 0f
            fun value(c: Int): Float {
                val near = channels[c][i] + (soft[c][i] - channels[c][i]) * mix
                return if (softer != null) near + (softer[c][i] - near) * last else near
            }
            val a = value(3)
            val dim = 1f - 0.55f * title
            fun part(c: Int) = if (shadow || a <= 0f) 0 else (value(c) / a * dim * 255).toInt().coerceIn(0, 255)
            pixels[i] = android.graphics.Color.argb((a * 255).toInt().coerceIn(0, 255), part(0), part(1), part(2))
        }
    }
    val image = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888).asImageBitmap()
    return Layer(image, null, sheet.left, sheet.top, widthUnits, heightUnits, !shadow)
}

// ---------- the silver wearing off to show gold ----------

/** Progress at which the metal is pure gold. After it the case and chains start to shine. */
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

private const val CutSize = 512
private const val CutStep = 0.003f     // the patches grow in steps this small

/** The noise of [wearMask] at twice the size, as plain bytes. */
private val wearBytes: ByteArray by lazy {
    val small = wearMask.asAndroidBitmap()
    val big = Bitmap.createScaledBitmap(small, CutSize, CutSize, true)
    val px = IntArray(CutSize * CutSize)
    big.getPixels(px, 0, CutSize, 0, 0, CutSize, CutSize)
    ByteArray(px.size) { (px[it] ushr 24).toByte() }
}

/** The patches for one amount of gold, as a small picture which every layer shares. */
private class GoldCut(val step: Int) {
    val mask: Bitmap = run {
        val threshold = step * CutStep * (1f + 1f / 8f) * 255f
        val table = ByteArray(256) { (8f * (threshold - it)).coerceIn(0f, 255f).toInt().toByte() }
        val source = wearBytes
        val out = ByteArray(source.size) { table[source[it].toInt() and 255] }
        Bitmap.createBitmap(CutSize, CutSize, Bitmap.Config.ALPHA_8).apply { copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(out)) }
    }
}

private var cut: GoldCut? = null
private val goldPaints = java.util.WeakHashMap<ImageBitmap, android.graphics.Paint>()

/** The metal as a paint. The patches are drawn with it, so gold lands only where the silver has worn off. */
private fun goldBrush(gold: ImageBitmap, amount: Float): android.graphics.Paint {
    val step = (amount / CutStep).roundToInt()
    if (cut?.step != step) cut = GoldCut(step)
    return goldPaints.getOrPut(gold) {
        val clamp = android.graphics.Shader.TileMode.CLAMP
        android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG).apply {
            // the gold is laid out in the mask's own size, so both always line up
            shader = android.graphics.BitmapShader(gold.asAndroidBitmap(), clamp, clamp).apply {
                setLocalMatrix(android.graphics.Matrix().apply { setScale(CutSize / gold.width.toFloat(), CutSize / gold.height.toFloat()) })
            }
        }
    }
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
    if (Build.VERSION.SDK_INT >= 28) {
        // One pass straight onto the screen: no extra layer as big as the picture.
        val native = drawContext.canvas.nativeCanvas
        if (amount < CutStep / 2f) return      // the first seconds of a session: nothing to see yet
        val brush = goldBrush(gold, amount)
        brush.alpha = (alpha * 255f).roundToInt().coerceIn(0, 255)
        native.save()
        native.translate(dstOffset.x.toFloat(), dstOffset.y.toFloat())
        native.scale(dstSize.width / CutSize.toFloat(), dstSize.height / CutSize.toFloat())
        cut?.let { native.drawBitmap(it.mask, 0f, 0f, brush) }
        native.restore()
        return
    }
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

private fun hash(a: Int, b: Int): Float {
    var n = a * 374761393 + b * 668265263
    n = (n xor (n ushr 13)) * 1274126177
    return ((n xor (n ushr 16)) and 4095) / 4095f
}

/** Places on the metal that dust can fall from, on the 1080 design board. */
private val dustSources: List<Offset> = buildList {
    // round the case of the watch
    for (i in 0 until 60) {
        val a = i * 6f * PI.toFloat() / 180f
        add(Offset(540f + 372f * cos(a), 796f + 372f * sin(a)))
    }
    // along the chains
    fun line(vararg v: Int) {
        for (i in 0 until v.size / 2 - 1) for (j in 0 until 7) {
            val f = j / 7f
            add(Offset(v[i * 2] + (v[i * 2 + 2] - v[i * 2]) * f, v[i * 2 + 1] + (v[i * 2 + 3] - v[i * 2 + 1]) * f))
        }
    }
    line(0, 1130, 250, 1130, 520, 1200, 800, 1300, 1060, 1440)   // front
    line(0, 865, 360, 690, 780, 470, 1020, 225)                  // behind the watch
    line(0, 155, 420, -160, 720, -232, 885, -382)                // top
    line(0, 1620, 300, 1505, 700, 1490, 950, 1230)               // bottom
}

private val DustSilver = Color(0xFFB4BAC0)
private val DustSilverGlint = Color(0xFFEEF2F5)
private val DustSilverHalo = Color(0xFFDDE3E8)
private val DustGold = Color(0xFFE2B04A)
private val DustGoldGlint = Color(0xFFFFD27A)
private val DustGoldHalo = Color(0xFFFFC24D)

/** The particles stay metallic silver for this long, then slowly turn to gold over [DustTurnSpan]. */
private const val DustSilverUntil = 0.15f
private const val DustTurnSpan = 0.30f

/**
 * Flakes drifting off the metal while it turns to gold. They start from the first second: silver for
 * the first 15% of the session, then each one slowly turns to gold. A small burst when a new stage
 * starts. Past pure gold they keep drifting, all gold, until the full screen closes.
 */
fun DrawScope.goldDust(t: Float, progress: Float, r: Float, m: Float) {
    if (m <= 0f || progress < 0.004f) return
    val k = r / 388f
    val centre = Offset(size.width / 2f, size.height * (0.5f + (FullCenterY - 0.5f) * m))
    // a small burst each time a new stage starts
    var burst = 0f
    for (stage in floatArrayOf(0.15f, 0.30f, 0.45f, 0.60f, 0.75f, 0.90f)) {
        val d = (progress - stage) / 0.02f
        burst = max(burst, exp(-d * d))
    }
    val count = (28 + 50 * progress + 90 * burst).toInt()
    for (i in 0 until count) {
        val life = 2.2f + 1.6f * hash(i, 1)
        val clock = t + life * hash(i, 2)
        val round = (clock / life).toInt()
        val p = (clock / life) - round
        val source = dustSources[(hash(i, round) * (dustSources.size - 1)).toInt()]
        val x = centre.x + (source.x - 540f + (hash(round, i + 7) - 0.5f) * 36f + 46f * p + 10f * sin(p * 9f + i)) * k
        val y = centre.y + (source.y - 796f + 16f * p + 120f * p * p) * k
        val fade = sin(PI.toFloat() * p) * m
        val radius = (1.6f + 3.2f * hash(i, 3)) * (1f - 0.55f * p) * k
        val glint = hash(i, 4) > 0.55f
        // each flake turns a little earlier or later than the next, so the change is gradual
        val gold = ((progress - DustSilverUntil - 0.12f * hash(i, 5)) / DustTurnSpan).coerceIn(0f, 1f)
        drawCircle(
            color = if (glint) lerp(DustSilverGlint, DustGoldGlint, gold) else lerp(DustSilver, DustGold, gold),
            radius = radius, center = Offset(x, y), alpha = fade * 0.85f,
        )
        if (glint) drawCircle(lerp(DustSilverHalo, DustGoldHalo, gold), radius * 2.6f, Offset(x, y), alpha = fade * 0.16f)
    }

}


// ---------- the shine on pure gold ----------

/** A slow swell, different for each spot: it takes several seconds to rise and to fall. */
private fun glow(t: Float, i: Int): Float {
    val period = 4.8f + 2.6f * hash(i, 9)
    val p = ((t + period * hash(i, 10)) % period) / period
    val s = sin(PI.toFloat() * p)
    return s * s * s
}

/**
 * One soft glint, the way the sun lies on water: a small warm glow with a faint thin streak across
 * it. No star points. [size] is the radius of the bright core.
 */
private fun DrawScope.glint(at: Offset, size: Float, strength: Float, tint: Color, core: Color) {
    if (strength <= 0.01f) return
    val halo = size * 2.4f
    drawCircle(
        Brush.radialGradient(
            0f to core.copy(alpha = 0.55f * strength),
            0.35f to tint.copy(alpha = 0.16f * strength),
            1f to Color.Transparent,
            center = at, radius = halo,
        ),
        halo, at, blendMode = BlendMode.Screen,
    )
    val len = size * 2.8f
    drawLine(
        Brush.horizontalGradient(
            0f to Color.Transparent, 0.5f to core.copy(alpha = 0.5f * strength), 1f to Color.Transparent,
            startX = at.x - len, endX = at.x + len,
        ),
        Offset(at.x - len, at.y), Offset(at.x + len, at.y),
        strokeWidth = size * 0.14f, cap = StrokeCap.Round, blendMode = BlendMode.Screen,
    )
}

private val ShineTint = Color(0xFFFFD27A)
private val ShineCore = Color(0xFFFFF3C4)

// where the light catches, on the 1080 design board
private val shineHook = Offset(271f, 204f)
private val shineBack = listOf(Offset(780f, 470f), Offset(920f, 345f))
private val shineFront = listOf(Offset(114f, 1058f), Offset(351f, 1120f))

/**
 * Once the metal is pure gold, just a few places on the case and the chains catch the light, slowly
 * and softly, one after another. [amount] runs 0..1 as the shine fades in.
 */
fun DrawScope.goldShine(t: Float, amount: Float, c: Offset, r: Float, m: Float) {
    if (amount <= 0f || m <= 0f) return
    val k = r / 388f
    val shift = fullShift(c, m)
    fun board(p: Offset) = c + Offset((p.x - 540f) * k, (p.y - 796f) * k)
    fullMotion(c, m) {
        // two spots on the polished edge of the case
        var n = 0
        for (a in floatArrayOf(-46f, 136f)) {
            val rad = a * PI.toFloat() / 180f
            val at = Offset(c.x + r * 0.955f * cos(rad), c.y + r * 0.955f * sin(rad))
            glint(at, r * 0.045f, glow(t, n) * amount * 0.8f, ShineTint, ShineCore)
            n++
        }
        glint(board(shineBack[0]), r * 0.04f, glow(t, n) * amount * 0.8f, ShineTint, ShineCore)
    }
    withTransform({ translate(0f, shift * 1.15f) }) {
        glint(board(shineFront[0]), r * 0.045f, glow(t, 10) * amount * 0.8f, ShineTint, ShineCore)
    }
}
