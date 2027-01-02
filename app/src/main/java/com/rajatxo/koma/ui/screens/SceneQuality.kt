package com.rajatxo.koma.ui.screens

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.rajatxo.koma.ui.theme.PoppinsFamily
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
) {
    LOW("Smooth", 720f, 620f, 2, 3, 3, 9000, 14, 768, 33_000_000L),
    HIGH("High", 900f, 760f, 2, 5, 4, 12000, 16, 1024, 33_000_000L),
    MAX("Max", 1080f, 900f, 4, 8, 6, 16000, 18, 1536, 33_000_000L),
}

/** The one place which knows the chosen quality. The card which changes it is [SceneQualityCard]. */
object SceneQualityStore {
    private const val PREFS = "koma_prefs"
    private const val KEY = "scene_graphics"      // a new name, so that everybody starts with Smooth
    private var loaded = false
    private var state by mutableStateOf(SceneQuality.LOW)

    fun get(context: Context): SceneQuality {
        if (!loaded) {
            loaded = true
            val saved = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            SceneQuality.values().firstOrNull { it.name == saved }?.let { if (it != state) state = it }
        }
        return state
    }

    fun set(context: Context, quality: SceneQuality) {
        loaded = true
        state = quality
        // a fresh choice also forgets what was held back for the old one
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, quality.name).remove("cats_ease").remove("flock_ease").apply()
    }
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
    fun layers(n: Int) = if (ease >= 4) max(2, n * 50 / 100) else if (ease >= 2) max(3, n * 72 / 100) else n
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
 * The small card with Smooth, High and Max. It lives on the Detox page; whatever button should open it only calls
 * `SceneQualityCard.open()`, for example the three dots in HomeScreen.
 */
object SceneQualityCard {
    internal var shown by mutableStateOf(false)
    fun open() { shown = true }
    fun close() { shown = false }
}

private val CardInk = Color(0xFFF4F1E8)

@Composable
internal fun SceneQualityCard(top: Dp, end: Dp) {
    if (!SceneQualityCard.shown) return
    DisposableEffect(Unit) { onDispose { SceneQualityCard.close() } }
    val density = LocalDensity.current; val context = LocalContext.current; val view = LocalView.current
    val place = with(density) { IntOffset(-end.roundToPx(), top.roundToPx()) }
    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(0.78f, 520f)) }
    Popup(alignment = Alignment.TopEnd, offset = place, onDismissRequest = { SceneQualityCard.close() }, properties = PopupProperties(focusable = true)) {
        val now = SceneQualityStore.get(context); val shape = RoundedCornerShape(22.dp)
        Column(
            Modifier.graphicsLayer { val k = grow.value; alpha = k.coerceIn(0f, 1f); scaleX = 0.86f + 0.14f * k; scaleY = 0.86f + 0.14f * k; transformOrigin = TransformOrigin(1f, 0f) }
                .width(232.dp).clip(shape).background(Color(0xF2171A16)).border(1.dp, CardInk.copy(alpha = 0.12f), shape).padding(8.dp),
        ) {
            Text("Graphics", color = CardInk.copy(alpha = 0.60f), fontFamily = PoppinsFamily, fontSize = 12.sp, modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp))
            for (q in SceneQuality.values()) {
                val on = q == now
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(CardInk.copy(alpha = if (on) 0.13f else 0f))
                        .clickable(onClickLabel = q.label, role = Role.RadioButton) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                            if (!on) SceneQualityStore.set(context, q)
                            SceneQualityCard.close()
                        }.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(q.label, color = CardInk, fontFamily = PoppinsFamily, fontSize = 15.sp)
                        Text(when (q) { SceneQuality.LOW -> "Lightest, best for most phones"; SceneQuality.HIGH -> "More fur and leaves"; SceneQuality.MAX -> "For fast phones only" }, color = CardInk.copy(alpha = 0.55f), fontFamily = PoppinsFamily, fontSize = 11.sp)
                    }
                    Box(Modifier.size(18.dp).border(1.5.dp, CardInk.copy(alpha = if (on) 1f else 0.35f), CircleShape), contentAlignment = Alignment.Center) { if (on) Box(Modifier.size(9.dp).background(CardInk, CircleShape)) }
                }
            }
        }
    }
}
