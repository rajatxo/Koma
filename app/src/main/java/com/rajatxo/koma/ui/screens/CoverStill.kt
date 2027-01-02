package com.rajatxo.koma.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The last picture of every living cover. It shows at once while the scene behind it is still being built, also after
 * the app was closed. The painters take it on their own threads, so it never costs the page a frame.
 */
internal object CoverStill {
    private const val VERSION = 1                          // raise it when a scene looks different, old pictures are then ignored
    private const val WIDTH = 720f
    private val pictures = ConcurrentHashMap<String, Bitmap>()
    private val taken = ConcurrentHashMap<String, Long>()
    private val writer = Executors.newSingleThreadExecutor { r -> Thread(r, "KomaStill").apply { isDaemon = true; priority = Thread.MIN_PRIORITY } }

    fun key(scene: String, q: SceneQuality) = "${scene}_${q.name}"
    fun of(key: String): Bitmap? = pictures[key]
    private fun file(context: Context, key: String) = File(context.cacheDir, "cover_${key}_$VERSION.jpg")

    /** From memory, or from the disk. Not for the main thread. */
    fun load(context: Context, key: String): Bitmap? = pictures[key] ?: runCatching {
        val f = file(context, key); if (!f.exists()) null else BitmapFactory.decodeFile(f.path)
    }.getOrNull()?.also { pictures.putIfAbsent(key, it) }

    fun preload(context: Context) { val q = SceneQualityStore.get(context); for (s in listOf("reading", "nature", "pond")) load(context, key(s, q)) }

    /** True when the last picture is so old that a new one is worth it. */
    fun due(key: String): Boolean { val at = taken[key] ?: return true; return SystemClock.elapsedRealtime() - at > 20_000L }

    /** Reads the frame that has just been drawn, on the GL thread which drew it. */
    fun take(context: Context, key: String, w: Int, h: Int) {
        if (w < 2 || h < 2) return
        runCatching {
            val px = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glPixelStorei(GLES30.GL_PACK_ALIGNMENT, 4)
            GLES30.glReadPixels(0, 0, w, h, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, px)
            if (GLES30.glGetError() == GLES30.GL_NO_ERROR) put(context, key, px, w, h)
        }
    }

    /** [px] has its first row at the bottom, as OpenGL gives it. */
    fun put(context: Context, key: String, px: ByteBuffer, w: Int, h: Int) {
        px.rewind(); px.order(ByteOrder.LITTLE_ENDIAN)
        val rows = px.asIntBuffer(); val line = IntArray(w); val all = IntArray(w * h)
        for (y in 0 until h) {
            rows.position(y * w); rows.get(line)
            val to = (h - 1 - y) * w
            // from red, green, blue, alpha in memory to an opaque ARGB colour
            for (x in 0 until w) { val c = line[x]; all[to + x] = (0xFF shl 24) or ((c and 0xFF) shl 16) or (c and 0xFF00) or ((c ushr 16) and 0xFF) }
        }
        val raw = Bitmap.createBitmap(all, w, h, Bitmap.Config.ARGB_8888)
        val k = min(1f, WIDTH / w)
        val picture = if (k >= 1f) raw else Bitmap.createScaledBitmap(raw, (w * k).roundToInt(), (h * k).roundToInt().coerceAtLeast(1), true)
        pictures[key] = picture; taken[key] = SystemClock.elapsedRealtime()
        val app = context.applicationContext
        writer.execute {
            runCatching {
                val to = file(app, key); val part = File(to.path + ".part")
                part.outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                part.renameTo(to)
            }
        }
    }
}

/** Fills its place with the last picture of this cover, if there is one. */
@Composable
internal fun CoverStillImage(key: String) {
    val context = LocalContext.current.applicationContext
    var still by remember(key) { mutableStateOf(CoverStill.of(key)) }
    LaunchedEffect(key) { if (still == null) still = withContext(Dispatchers.IO) { CoverStill.load(context, key) } }
    val picture = still ?: return
    val image = remember(picture) { picture.asImageBitmap() }
    Image(image, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
}
