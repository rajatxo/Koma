package com.rajatxo.koma.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow

/*
 * KOMA splash, "Tomoe Convergence", exactly 1040 ms.
 *
 * Three commas (the logo's own shape, rotated 0 / 120 / 240 degrees about one pivot) spiral in
 * clockwise from a larger radius and lock into the mark with a small snap. A soft bloom marks the
 * lock, the mark glides up while "Koma" rises letter by letter out of a mask, then the black
 * canvas opens as a circular iris from the centre onto the page behind, which is already composed.
 *
 * One master clock (0..1 over TotalMillis) drives everything. All animation is read in the draw
 * phase only, so the splash never recomposes while it plays. Every timing below is in ms.
 */

// ---- master timing ------------------------------------------------------------------------
private const val TotalMillis = 1040

private const val CommaStagger = 55f      // comma k starts at k * CommaStagger
private const val CommaDur = 360f         // swirl-in of one comma
private const val CommaFade = 150f        // alpha 0 -> 1 at the start of each comma
private const val SwirlDeg = -160f        // start rotation offset, turns clockwise into place
private const val EntryScale = 0.85f      // start radius = 1 + EntryScale, converges to 1

private const val BloomStart = 380f
private const val BloomDur = 320f
private const val BloomPeakAlpha = 0.16f

private const val ShiftStart = 300f       // mark glides up to make room for the wordmark
private const val ShiftDur = 420f

private const val WordStart = 330f
private const val WordStagger = 32f      // per letter
private const val WordDur = 280f

private const val ExitStart = 790f        // iris opens, content scales up and fades
private const val ExitDur = 250f          // ends exactly at TotalMillis

// ---- layout, all fractions of the shorter screen side --------------------------------------
private const val MarkWidth = 0.26f       // width of the mark's bounding box
private const val WordSize = 0.14f        // wordmark font size
private const val Gap = 0.05f             // mark to wordmark

// ---- colours ---------------------------------------------------------------------------------
private val MarkInk = Color.White
private val WordInk = KomaColors.Cream
private val CanvasColor = KomaColors.Canvas

// ---- comma geometry (units: 1000 = width of the full mark, origin = rotation pivot) --------
private const val MarkHeightUnits = 914.5f
private const val PivotBelowCenter = 92.2f   // the pivot sits this far below the mark's bbox centre

private const val Word = "Koma"

private val OutEase = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)       // fast in, long settle
private val SnapEase = CubicBezierEasing(0.22f, 1.28f, 0.36f, 1f)  // same, with a small overshoot
private val MoveEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private val IrisEase = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(1f, tween(TotalMillis, easing = LinearEasing))
        onDone()
    }

    val measurer = rememberTextMeasurer()
    val comma = remember { buildComma() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // the page behind is already alive, but nothing should answer a touch until it shows
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {},
    ) {
        val density = LocalDensity.current
        val shortSide = with(density) { min(maxWidth.toPx(), maxHeight.toPx()) }
        val wordmark = remember(shortSide) {
            val style = TextStyle(
                fontFamily = CalSansFamily,
                fontWeight = FontWeight.SemiBold,
                color = WordInk,
                fontSize = with(density) { (shortSide * WordSize).toSp() },
            )
            Wordmark(measurer, style)
        }
        Canvas(Modifier.fillMaxSize()) {
            drawSplash(clock.value * TotalMillis, wordmark, comma, shortSide)
        }
    }
}

private fun DrawScope.drawSplash(t: Float, word: Wordmark, comma: Path, shortSide: Float) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val u = shortSide * MarkWidth / 1000f             // px per geometry unit
    val markH = MarkHeightUnits * u
    val gap = shortSide * Gap
    val half = (word.height + gap) / 2f               // how far the mark rises as the word arrives

    val exit = seg(t, ExitStart, ExitDur)
    val iris = IrisEase.transform(exit)
    val contentAlpha = 1f - seg(t, ExitStart, ExitDur * 0.7f)
    val contentScale = 1f + 0.10f * MoveEase.transform(exit)
    val drift = 1f + 0.018f * (t / TotalMillis)       // the mark keeps breathing outward while it holds

    val markCy = cy - half + half * (1f - MoveEase.transform(seg(t, ShiftStart, ShiftDur)))
    val pivot = Offset(cx, markCy + PivotBelowCenter * u)

    // 1. the canvas: full black, then a ring that leaves a growing circular hole (the iris)
    val bigR = hypot(size.width, size.height) / 2f * 1.02f
    val r = iris * bigR
    if (r < 0.5f) {
        drawRect(CanvasColor)
    } else if (r < bigR) {
        drawCircle(
            color = CanvasColor,
            radius = (r + bigR) / 2f,
            center = Offset(cx, cy),
            style = Stroke(width = bigR - r + 2f),
        )
        drawCircle(
            color = WordInk.copy(alpha = 0.5f * (1f - iris)),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = shortSide * 0.003f),
        )
    }

    // 2. the bloom at the moment of lock
    val b = seg(t, BloomStart, BloomDur)
    if (b > 0f && b < 1f) {
        val a = BloomPeakAlpha * kotlin.math.sin(Math.PI.toFloat() * b).pow(1.5f) * contentAlpha
        val br = shortSide * MarkWidth * (0.5f + 0.7f * OutEase.transform(b))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(MarkInk.copy(alpha = a), Color.Transparent),
                center = pivot,
                radius = br,
            ),
            radius = br,
            center = pivot,
        )
    }

    withTransform({ scale(contentScale, contentScale, pivot = Offset(cx, cy)) }) {
        // 3. the three commas
        for (k in 0 until 3) {
            val start = k * CommaStagger
            val p = seg(t, start, CommaDur)
            val alpha = seg(t, start, CommaFade).pow(0.8f) * contentAlpha
            if (alpha <= 0f) continue
            val angle = 120f * k + SwirlDeg * (1f - SnapEase.transform(p))
            val sc = (1f + EntryScale * (1f - OutEase.transform(p))) * drift * u
            withTransform({
                translate(pivot.x, pivot.y)
                rotate(angle, pivot = Offset.Zero)
                scale(sc, sc, pivot = Offset.Zero)
            }) {
                drawPath(comma, MarkInk.copy(alpha = alpha))
            }
        }

        // 4. the wordmark: each letter rises out of a mask under the mark
        val top = markCy + markH / 2f + gap
        val x0 = cx - word.width / 2f
        clipRect(left = 0f, top = top, right = size.width, bottom = top + word.height) {
            for (i in Word.indices) {
                val q = seg(t, WordStart + i * WordStagger, WordDur)
                val a = (q * 3f).coerceAtMost(1f) * contentAlpha
                if (a <= 0f) continue
                val rise = (1f - OutEase.transform(q)) * word.height * 0.9f
                drawText(
                    textLayoutResult = word.letters[i],
                    topLeft = Offset(x0 + word.lefts[i], top + rise),
                    alpha = a,
                )
            }
        }
    }
}

private fun seg(t: Float, start: Float, dur: Float): Float = ((t - start) / dur).coerceIn(0f, 1f)

/** Letters are measured once and drawn one by one at the x the whole word gives them, so kerning is kept. */
private class Wordmark(measurer: TextMeasurer, style: TextStyle) {
    private val full = measurer.measure(Word, style)
    val letters: List<TextLayoutResult> = Word.map { measurer.measure(it.toString(), style) }
    val lefts: List<Float> = Word.indices.map { full.getBoundingBox(it).left }
    val width: Float = full.size.width.toFloat()
    val height: Float = full.size.height.toFloat()
}

/**
 * One comma, traced from the logo (three of these, rotated 0/120/240 degrees about the origin,
 * rebuild the mark to 99.8% overlap). y points down, like the canvas.
 */
private fun buildComma(): Path = Path().apply {
    moveTo(-88.4f, -41.8f)
    cubicTo(-45.1f, -50.6f, -5.9f, -66.8f, 31.5f, -91.4f)
    cubicTo(63.9f, -112.8f, 95.3f, -143.4f, 119.2f, -176.9f)
    cubicTo(140.4f, -206.7f, 157.9f, -243.8f, 168.4f, -281.0f)
    cubicTo(180.2f, -323.3f, 183.3f, -374.4f, 176.1f, -407.8f)
    cubicTo(170.8f, -432.5f, 159.3f, -457.6f, 144.0f, -477.9f)
    cubicTo(118.3f, -512.1f, 80.5f, -536.2f, 38.1f, -545.6f)
    cubicTo(18.5f, -549.9f, -5.3f, -550.7f, -25.5f, -547.8f)
    cubicTo(-84.3f, -539.2f, -135.6f, -502.0f, -161.3f, -449.1f)
    cubicTo(-167.6f, -436.2f, -171.2f, -426.7f, -174.4f, -414.2f)
    cubicTo(-178.7f, -397.3f, -179.5f, -389.9f, -179.5f, -368.7f)
    cubicTo(-179.4f, -351.7f, -179.2f, -348.7f, -177.5f, -339.1f)
    cubicTo(-170.5f, -300.1f, -153.3f, -267.8f, -125.0f, -240.2f)
    cubicTo(-101.2f, -217.0f, -73.1f, -201.6f, -40.7f, -194.0f)
    cubicTo(-25.3f, -190.5f, -19.7f, -189.9f, 0.3f, -189.9f)
    lineTo(19.5f, -189.9f)
    lineTo(19.0f, -179.5f)
    cubicTo(17.6f, -144.2f, 2.5f, -109.6f, -23.3f, -83.0f)
    cubicTo(-43.2f, -62.5f, -66.9f, -48.7f, -95.5f, -41.2f)
    cubicTo(-101.9f, -39.5f, -98.0f, -39.8f, -88.4f, -41.8f)
    close()
}
