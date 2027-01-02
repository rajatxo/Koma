package com.rajatxo.koma.ui.screens

import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.delay
import com.rajatxo.koma.ui.theme.CalSansFamily
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.tween
import androidx.activity.compose.BackHandler
import android.os.Build
import android.app.ActivityManager
import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min

/**
 * How finely the 3D scenes (sheep and cats) are drawn.
 *
 * [fullWidth] / [coverWidth]: the most pixels across the picture. [catLayers] / [sheepLayers]: layers of fur and wool.
 * [leaves]: how many ginkgo leaves lie on the ground. [frameNs]: time for one picture.
 */
enum class SceneQuality(
    val label: String, val fullWidth: Float, val coverWidth: Float, val samples: Int,
    val catLayers: Int, val sheepLayers: Int, val leaves: Int, val grass: Int, val shadow: Int, val frameNs: Long,
    val about: String,
) {
    VERY_LIGHT("Very light", 480f, 440f, 0, 3, 3, 5000, 8, 512, 33_000_000L, "For older phones, covers stay still"),
    LIGHT("Light", 600f, 540f, 0, 3, 3, 7000, 11, 768, 33_000_000L, "Saves battery, covers stay still"),
    LOW("Standard", 720f, 620f, 2, 3, 3, 9000, 14, 768, 33_000_000L, "Moving covers, for most phones"),
    HIGH("High", 900f, 760f, 2, 5, 4, 12000, 16, 1024, 33_000_000L, "More fur and leaves"),
    MAX("Max", 1080f, 900f, 4, 8, 6, 16000, 18, 1536, 33_000_000L, "For fast phones only");

    /** The covers on the Detox page keep moving. Otherwise they rest after a short moment. */
    val live get() = ordinal >= LOW.ordinal
}

/**
 * The one place which knows the chosen quality. The card which changes it is [SceneQualityCard].
 * Until the user chooses, KOMA picks one which suits the phone, and goes one down if the scenes still run too slowly.
 */
object SceneQualityStore {
    private const val PREFS = "koma_prefs"
    private const val KEY = "scene_graphics"           // what the user chose
    private const val AUTO = "scene_graphics_auto"     // what KOMA chose
    private var loaded = false
    private var state by mutableStateOf(SceneQuality.LOW)
    /** False while KOMA itself picks. */
    internal var chosen by mutableStateOf(false)
        private set

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private fun named(name: String?) = SceneQuality.values().firstOrNull { it.name == name }

    fun get(context: Context): SceneQuality {
        if (!loaded) {
            loaded = true
            val p = prefs(context); val mine = named(p.getString(KEY, null))
            val now = mine ?: named(p.getString(AUTO, null)) ?: guess(context).also { p.edit().putString(AUTO, it.name).apply() }
            chosen = mine != null
            if (now != state) state = now
        }
        return state
    }

    fun set(context: Context, quality: SceneQuality) {
        loaded = true; chosen = true
        state = quality
        // a fresh choice also forgets what was held back for the old one
        prefs(context).edit().putString(KEY, quality.name).remove("cats_ease").remove("flock_ease").apply()
    }

    /** A scene could not keep up although it already held back. Counts from the next start, and never against the user's choice. */
    internal fun tooSlow(context: Context, at: SceneQuality) {
        val p = prefs(context)
        if (p.contains(KEY) || at.ordinal == 0) return
        p.edit().putString(AUTO, SceneQuality.values()[at.ordinal - 1].name).remove("cats_ease").remove("flock_ease").apply()
    }

    /** The first guess: the fastest core, the memory and the age of the system. */
    private fun guess(context: Context): SceneQuality {
        val ghz = (0 until Runtime.getRuntime().availableProcessors()).maxOfOrNull { i ->
            runCatching { java.io.File("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq").readText().trim().toFloat() / 1e6f }.getOrDefault(0f)
        } ?: 0f
        val info = ActivityManager.MemoryInfo(); val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.getMemoryInfo(info); val gb = info.totalMem / 1e9f
        return when {
            am?.isLowRamDevice == true || Build.VERSION.SDK_INT < 29 || gb in 0.1f..2.6f || ghz in 0.1f..1.85f -> SceneQuality.VERY_LIGHT
            gb in 0.1f..3.9f || ghz in 0.1f..2.25f -> SceneQuality.LIGHT
            else -> SceneQuality.LOW
        }
    }
}

/** On the light levels a cover shows itself, moves for a moment and then rests, which costs nothing. */
@Composable
internal fun restingCover(quality: SceneQuality, ready: () -> Boolean, active: () -> Boolean): () -> Boolean {
    val run by rememberUpdatedState(active); val seen by rememberUpdatedState(ready)
    var awake by remember { mutableStateOf(true) }
    LaunchedEffect(quality) {
        if (!quality.live) snapshotFlow { run() to seen() }.collectLatest { (on, there) -> if (on) { awake = true; if (there) { delay(450); awake = false } } }
    }
    return { run() && (quality.live || awake) }
}

/** Glass over a moving 3D picture. It looks again 30 times a second, on Light 15 times, on Very light it is a plain smoky plate. */
@Composable
internal fun rememberLiveGlass(): GlassScene {
    val scene = rememberGlassScene(); val quality = SceneQualityStore.get(LocalContext.current)
    scene.simple = quality == SceneQuality.VERY_LIGHT
    LaunchedEffect(scene, quality) {
        if (scene.simple || Build.VERSION.SDK_INT < 31) return@LaunchedEffect
        val wait = if (quality == SceneQuality.LIGHT) 60_000_000L else 30_000_000L; var last = 0L
        while (true) withFrameNanos { now -> if (now - last >= wait) { last = now; scene.beat++ } }
    }
    return scene
}

/**
 * Watches how long pictures really take. When the phone cannot keep up, [ease] rises and the scene gets a little
 * cheaper: fewer layers, then fewer pixels.
 */
internal class SceneGovernor(var ease: Int = 0) {
    private var slow = 0; private var seen = 0
    fun reset() { slow = 0; seen = 0 }

    /** [realNs] is the time since the last picture. Returns true when [ease] has just changed. */
    fun tick(quality: SceneQuality, realNs: Long): Boolean {
        if (realNs > 400_000_000L) { reset(); return false }          // the app was away
        if (++seen < 50) return false                                 // the start is always a bit uneven
        slow = if (realNs > frameNs(quality) * 125 / 100) min(slow + 2, 50) else max(slow - 1, 0)
        if (slow < 50 || ease >= MOST) return false
        ease++
        if (ease == 1 && quality.frameNs > 20_000_000L) ease = 2       // it runs at 30 already
        reset()
        return true
    }
    fun frameNs(q: SceneQuality) = if (ease >= 1) max(q.frameNs, 33_000_000L) else q.frameNs
    fun layers(n: Int) = if (ease >= 4) min(n, max(2, n * 50 / 100)) else if (ease >= 2) min(n, max(3, n * 72 / 100)) else n
    fun pixels() = if (ease >= 5) 0.66f else if (ease >= 3) 0.82f else 1f

    companion object { const val MOST = 5 }
}

/** The whole screen in pixels, with the parts below the bars and the camera hole. */
@Suppress("DEPRECATION")
internal fun wholeScreen(context: Context): IntArray {
    val m = DisplayMetrics()
    val display = (context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager)?.getDisplay(Display.DEFAULT_DISPLAY)
    if (display != null) display.getRealMetrics(m) else m.setTo(context.resources.displayMetrics)
    return intArrayOf(min(m.widthPixels, m.heightPixels).coerceAtLeast(2), max(m.widthPixels, m.heightPixels).coerceAtLeast(2))
}

/**
 * The small glass card with the five levels. It lives on the Detox page; whatever button should open it only calls
 * `SceneQualityCard.open()`, for example the three dots in HomeScreen.
 */
object SceneQualityCard {
    internal var shown by mutableStateOf(false)
    fun open() { shown = true }
    fun close() { shown = false }
}

private val CardInk = Color(0xFFF4F1E8)

/** [scene] is the page behind the card. The card must lie next to that page, not inside it. */
@Composable
internal fun SceneQualityCard(scene: GlassScene, top: Dp, end: Dp) {
    DisposableEffect(Unit) { onDispose { SceneQualityCard.close() } }
    val grow = remember { Animatable(0f) }; val want = SceneQualityCard.shown
    LaunchedEffect(want) { if (want) grow.animateTo(1f, spring(0.74f, 480f)) else grow.animateTo(0f, tween(140)) }
    val there by remember { derivedStateOf { grow.value > 0.001f } }
    if (!want && !there) return
    val context = LocalContext.current; val view = LocalView.current
    BackHandler(want) { SceneQualityCard.close() }
    Box(Modifier.fillMaxSize().then(if (want) Modifier.pointerInput(Unit) { detectTapGestures { SceneQualityCard.close() } } else Modifier)) {
        val now = SceneQualityStore.get(context)
        Column(
            Modifier.align(Alignment.TopEnd).padding(top = top, end = end)
                .graphicsLayer { val k = grow.value; alpha = k.coerceIn(0f, 1f); scaleX = 0.80f + 0.20f * k; scaleY = scaleX; transformOrigin = TransformOrigin(1f, 0f) }
                .width(246.dp).liquidGlass(scene, 28.dp, frost = 14.dp)
                .pointerInput(Unit) { detectTapGestures { } }          // a tap between two lines does not close it
                .padding(8.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Graphics", color = CardInk, fontFamily = CalSansFamily, fontSize = 17.sp, modifier = Modifier.weight(1f))
                if (!SceneQualityStore.chosen) Text("Picked for you", color = CardInk.copy(alpha = 0.62f), fontFamily = CalSansFamily, fontSize = 11.sp)
            }
            for (q in SceneQuality.values()) {
                val on = q == now
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = if (on) 0.16f else 0f))
                        .clickable(enabled = want, onClickLabel = q.label, role = Role.RadioButton) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (!on || !SceneQualityStore.chosen) SceneQualityStore.set(context, q)
                            SceneQualityCard.close()
                        }.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(q.label, color = CardInk, fontFamily = CalSansFamily, fontSize = 15.sp)
                        Text(q.about, color = CardInk.copy(alpha = 0.66f), fontFamily = CalSansFamily, fontSize = 11.sp)
                    }
                    Box(Modifier.size(18.dp).border(1.5.dp, CardInk.copy(alpha = if (on) 1f else 0.40f), CircleShape), contentAlignment = Alignment.Center) { if (on) Box(Modifier.size(9.dp).background(CardInk, CircleShape)) }
                }
            }
        }
    }
}
