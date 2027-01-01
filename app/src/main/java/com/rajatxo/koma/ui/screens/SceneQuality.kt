package com.rajatxo.koma.ui.screens

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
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
    SMOOTH("Smooth", 720f, 620f, 2, 5, 4, 9000, 16, 768, 33_000_000L),
    STANDARD("Standard", 1080f, 820f, 4, 7, 6, 13000, 17, 1024, 33_000_000L),
    HIGH("High", 1440f, 1080f, 4, 11, 9, 17000, 20, 1536, 16_000_000L),
}

/** The one place which knows the chosen quality. To move the setting elsewhere, show [SceneQualityPicker] there. */
object SceneQualityStore {
    private const val PREFS = "koma_prefs"
    private const val KEY = "scene_quality"
    private var loaded = false
    private var state by mutableStateOf(SceneQuality.STANDARD)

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
            .putString(KEY, quality.name).remove("pets_ease").remove("sheep_ease").apply()
    }
}

/**
 * Watches how long pictures really take. When the phone cannot keep up, [ease] rises and the scene gets a little
 * cheaper: first 30 instead of 60 pictures a second, then fewer layers, then fewer pixels.
 */
internal class SceneGovernor(var ease: Int = 0) {
    private var slow = 0; private var seen = 0
    fun reset() { slow = 0; seen = 0 }

    /** [realNs] is the time since the last picture. Returns true when [ease] has just changed. */
    fun tick(quality: SceneQuality, realNs: Long): Boolean {
        if (realNs > 400_000_000L) { reset(); return false }          // the app was away
        if (++seen < 50) return false                                 // the start is always a bit uneven
        slow = if (realNs > frameNs(quality) * 125 / 100) min(slow + 2, 90) else max(slow - 1, 0)
        if (slow < 90 || ease >= MOST) return false
        ease++
        if (ease == 1 && quality.frameNs > 20_000_000L) ease = 2       // it runs at 30 already
        reset()
        return true
    }
    fun frameNs(q: SceneQuality) = if (ease >= 1) max(q.frameNs, 33_000_000L) else q.frameNs
    fun layers(n: Int) = if (ease >= 4) max(3, n * 50 / 100) else if (ease >= 2) max(4, n * 72 / 100) else n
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

object SceneQualityCard {
    internal var shown by mutableStateOf(false)
        private set

    fun open() { shown = true }
    internal fun close() { shown = false }
}

@Composable
internal fun SceneQualityCardHost() {
    if (!SceneQualityCard.shown) return
    Dialog(onDismissRequest = { SceneQualityCard.close() }) {
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF171717))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp))
                .padding(20.dp),
        ) {
            SceneQualityPicker()
        }
    }
}

/** Smooth, Standard, High. */
@Composable
fun SceneQualityPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current; val view = LocalView.current
    val now = SceneQualityStore.get(context)
    Column(modifier) {
        Text("3D quality", color = Color.White, fontFamily = PoppinsFamily, fontSize = 15.sp)
        Text("If it lags or gets warm, pick Smooth", color = Color.White.copy(alpha = 0.55f), fontFamily = PoppinsFamily, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp)).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            for (q in SceneQuality.values()) {
                val back by animateColorAsState(if (q == now) Color.White.copy(alpha = 0.92f) else Color.Transparent, label = "quality")
                val ink by animateColorAsState(if (q == now) Color(0xFF101010) else Color.White.copy(alpha = 0.75f), label = "ink")
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(back)
                        .clickable(remember { MutableInteractionSource() }, null, onClickLabel = q.label, role = Role.RadioButton) {
                            if (q != now) { view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK); SceneQualityStore.set(context, q) }
                        }.padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(q.label, color = ink, fontFamily = PoppinsFamily, fontSize = 13.sp, textAlign = TextAlign.Center, maxLines = 1) }
            }
        }
    }
}
