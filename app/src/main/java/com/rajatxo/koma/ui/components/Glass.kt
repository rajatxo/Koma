package com.rajatxo.koma.ui.components

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.kyant.capsule.ContinuousRoundedRectangle
import com.rajatxo.koma.ui.screens.LiquidGlassKey
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.render.Backdrop
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial

private val PlainFill = Color(0xFF111114)
private val PlainRim = Color(0x24FFFFFF)

/**
 * The one Liquid glass switch, mirrored in koma_prefs.
 * On = Glasmio glass wherever the phone can draw it (Android 12+).
 * Off = plain solid cards: no blur, no translucency, no backdrop recording.
 */
object LiquidGlass {
    var on by mutableStateOf(false)
        private set

    fun load(prefs: SharedPreferences) {
        on = prefs.getBoolean(LiquidGlassKey, false)
    }

    fun set(prefs: SharedPreferences, value: Boolean) {
        on = value
        prefs.edit().putBoolean(LiquidGlassKey, value).apply()
    }
}

/**
 * Every glass element goes through here. Liquid glass on + Android 12+ = a Glasmio GlassSurface
 * sampling [backdrop]; otherwise a plain opaque card with a 1dp hairline rim.
 */
@Composable
fun GlassPanel(
    corner: Dp,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    material: NavigationGlassMaterial = NavigationGlassMaterial.RegularMedium,
    contentAlignment: Alignment = Alignment.Center,
    plainFallback: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    if (backdrop != null && LiquidGlass.on && Build.VERSION.SDK_INT >= 31) {
        GlasmioBackdropProvider(backdrop) {
            GlasmioTheme(isDark = true) {
                GlassSurface(
                    modifier = modifier,
                    shape = ContinuousRoundedRectangle(corner),
                    material = material,
                    contentAlignment = contentAlignment,
                    content = content,
                )
            }
        }
    } else {
        Box(
            modifier
                .clip(RoundedCornerShape(corner))
                .then(if (plainFallback) Modifier.plainFace(corner) else Modifier),
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}

/** Plain face: opaque fill and one hairline rim. No blur, no translucency. */
fun Modifier.plainFace(corner: Dp): Modifier = drawBehind {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return@drawBehind
    val r = corner.toPx()
    drawRoundRect(PlainFill, cornerRadius = CornerRadius(r))
    val stroke = 1.dp.toPx()
    drawRoundRect(
        color = PlainRim,
        topLeft = Offset(stroke / 2f, stroke / 2f),
        size = Size(w - stroke, h - stroke),
        cornerRadius = CornerRadius((r - stroke / 2f).coerceAtLeast(0f)),
        style = Stroke(width = stroke),
    )
}
