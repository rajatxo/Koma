package com.rajatxo.koma.ui.screens

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import kotlin.math.max
import kotlin.math.min

/** How finely the 3D scenes (sheep and cats) are drawn. */
internal object SceneLook {
    /** The most pixels across the picture. */
    const val FULL_WIDTH = 720f
    const val COVER_WIDTH = 620f
    const val SAMPLES = 2
    /** Layers of fur and wool. */
    const val CAT_LAYERS = 3
    const val SHEEP_LAYERS = 3
    const val LEAVES = 9000
    /** Blades of grass, in twentieths. */
    const val GRASS = 14
    const val FRAME_NS = 33_333_333L
    const val GLIDE_NS = 16_666_667L
}

/**
 * Watches how long pictures really take. When the phone cannot keep up, [ease] rises and the scene gets a little
 * cheaper: fewer layers, then fewer pixels.
 */
internal class SceneGovernor(var ease: Int = 0) {
    private var slow = 0; private var seen = 0
    fun reset() { slow = 0; seen = 0 }

    /** [realNs] is the time since the last picture. Returns true when [ease] has just changed. */
    fun tick(realNs: Long): Boolean {
        if (realNs > 400_000_000L) { reset(); return false }          // the app was away
        if (++seen < 50) return false                                 // the start is always a bit uneven
        slow = if (realNs > SceneLook.FRAME_NS * 125 / 100) min(slow + 2, 50) else max(slow - 1, 0)
        if (slow < 50 || ease >= MOST) return false
        ease++
        reset()
        return true
    }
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
 * Keeps an even beat for a render loop. While the camera glides it tries 60 pictures a second; when the phone is not
 * quick enough for that, it stays at an even 30, which looks calmer than jumping between the two.
 */
internal class SceneBeat {
    private var due = 0L; private var late = 0; private var quick = true; private var pace = 0.033f
    fun fresh() { quick = true; late = 0 }
    fun frame(gliding: Boolean) = if (gliding && quick) SceneLook.GLIDE_NS else SceneLook.FRAME_NS
    /** How long to wait for the next picture. */
    fun wait() = max(0L, due - System.nanoTime())
    /** A picture starts at [now]. */
    fun start(now: Long, gliding: Boolean) { val f = frame(gliding); due = if (due + f > now) due + f else now + f }
    /** A picture took [workNs]. */
    fun done(workNs: Long, gliding: Boolean) { if (gliding && quick) { if (workNs > SceneLook.GLIDE_NS * 115 / 100) late += 2 else if (late > 0) late--; if (late >= 8) quick = false } }
    /** Seconds since the last picture, without the small unevenness which the eye would see as a shake. */
    fun even(realNs: Long): Float { val s = (realNs / 1e9f).coerceIn(0.001f, 0.1f); pace = if (s > pace * 1.7f || s < pace * 0.6f) s else pace + (s - pace) * 0.2f; return pace }
}
