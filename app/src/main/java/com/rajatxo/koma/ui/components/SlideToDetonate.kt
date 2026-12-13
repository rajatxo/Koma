package com.rajatxo.koma.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Drag the handle across the fuse, past [threshold], then let go.
 *
 * [resistance] makes the handle lag further behind the pointer the closer it gets
 * to the end, but never blocks it. The spring on the handle adds the glide.
 * A slide that stops short springs back to the start.
 */
@Composable
fun SlideToDetonate(
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = "Slide to start",
    threshold: Float = 0.9f,
    resistance: Float = 0.35f,
    resetAfter: Long = 1600L,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var raw by remember { mutableFloatStateOf(0f) }
    val handle by animateFloatAsState(raw, spring(dampingRatio = 0.62f, stiffness = 700f), label = "fuse")

    fun arm() {
        raw = 1f
        tick(context)
        onConfirm()
        if (resetAfter > 0L) scope.launch { delay(resetAfter); raw = 0f }
    }

    BoxWithConstraints(modifier) {
        val w = constraints.maxWidth.toFloat()
        val h = w * 0.155f
        val pad = h * 0.11f
        val knob = h - pad * 2f
        val travel = (w - knob - pad * 2f).coerceAtLeast(1f)

        Box(
            Modifier
                .fillMaxWidth()
                .height(with(density) { h.toDp() })
                .clip(CircleShape)
                .background(KomaColors.CardRaised)
                .border(1.dp, KomaColors.Cream.copy(alpha = 0.07f), CircleShape)
                .semantics(mergeDescendants = true) {
                    role = Role.Button
                    onClick { arm(); true }
                }
                .pointerInput(travel, resistance) {
                    detectHorizontalDragGestures(
                        onDragEnd = { if (raw >= threshold) arm() else raw = 0f },
                        onDragCancel = { raw = 0f },
                    ) { change, dx ->
                        change.consume()
                        // the fuse pushes back harder towards the end
                        raw = (raw + dx / travel / (1f + 2f * resistance * raw * raw)).coerceIn(0f, 1f)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                color = KomaColors.Muted.copy(alpha = (1f - handle * 1.2f).coerceIn(0f, 1f)),
                fontFamily = CalSansFamily,
                fontSize = with(density) { (h * 0.27f).toSp() },
                maxLines = 1,
            )
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((pad + travel * handle).roundToInt(), 0) }
                    .size(with(density) { knob.toDp() })
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(Color(0xFFF7F5EF), Color(0xFFAEB2B6)))),
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val ink = Color(0xFF15171A)
                    val cy = size.height / 2f
                    val stroke = size.width * 0.07f
                    drawLine(ink, Offset(size.width * 0.34f, cy), Offset(size.width * 0.64f, cy), stroke, StrokeCap.Round)
                    drawLine(
                        ink, Offset(size.width * 0.50f, cy - size.width * 0.11f), Offset(size.width * 0.64f, cy),
                        stroke, StrokeCap.Round,
                    )
                    drawLine(
                        ink, Offset(size.width * 0.50f, cy + size.width * 0.11f), Offset(size.width * 0.64f, cy),
                        stroke, StrokeCap.Round,
                    )
                }
            }
        }
    }
}

/** One short buzz when the fuse arms. */
private fun tick(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    } ?: return
    if (!vibrator.hasVibrator()) return
    runCatching { vibrator.vibrate(VibrationEffect.createOneShot(16L, 220)) }
}
