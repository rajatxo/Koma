package com.rajatxo.koma.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlinx.coroutines.delay

/**
 * Left-to-right blur reveal for a line of copy: a soft edge travels along the text
 * glyph by glyph, sharp text behind it, and the line settles into plain text.
 *
 * Copy this file as-is into another Compose app. It pulls the font from
 * `LocalTextStyle`, so it follows whatever theme it lands in.
 */

/** How long one letter takes to go from a soft smear to sharp. */
internal const val REVEAL_CHAR_MS = 220
/** A sentence never takes longer than about this to reveal; long ones speed up to fit. */
internal const val REVEAL_BUDGET_MS = 3400
internal const val REVEAL_MIN_STAGGER = 24
internal const val REVEAL_MAX_STAGGER = 36

internal fun staggerFor(length: Int): Int =
    (REVEAL_BUDGET_MS / length.coerceAtLeast(1)).coerceIn(REVEAL_MIN_STAGGER, REVEAL_MAX_STAGGER)

/** How long [text] takes to finish revealing. Used to chain sentences with a pause between. */
internal fun revealMs(text: String): Int =
    (text.length - 1).coerceAtLeast(0) * staggerFor(text.length) + REVEAL_CHAR_MS

/** [revealMs] at the reveal speed in the tree, for chaining lines at the same tempo. */
internal fun revealMs(text: String, speed: Float): Int =
    (revealMs(text) / speed.coerceIn(0.25f, 4f)).toInt()

/** Reveal tempo for everything below: 0.5 = each line takes twice as long, 2 = twice as fast. */
internal val LocalRevealSpeed = compositionLocalOf { 1f }

// ── The blur reveal ─────────────────────────────────────────────────────────
//
// One Animatable slides a virtual "edge" glyph by glyph along each line. Two copies
// of the text are cross-faded by gradient DstIn masks translated to the edge: the
// sharp one (live BasicText) and one blurred copy, recorded once per layout into a
// GraphicsLayer with a fixed BlurEffect. Nothing allocates or recomposes per frame,
// and once the reveal lands the text drops back to a plain BasicText.

private fun a(v: Float) = Color(0f, 0f, 0f, v)

/** Per-layout cache: glyph boxes, line bands and the virtual timeline (units = glyph-times). LTR only. */
private class Geo(
    val xl: FloatArray, val xr: FloatArray, val first: IntArray, val count: IntArray,
    val left: FloatArray, val top: FloatArray, val bottom: FloatArray, val vs: FloatArray,
    val total: Float, val avgW: Float, val zone: Float,
) {
    /** x of the edge on line [l] at local position [u] (glyph units; <0 = lead-in, >count = tail). */
    fun edgeX(l: Int, u: Float): Float {
        val c = count[l]
        if (c == 0) return left[l] + u * avgW
        val f = first[l]
        if (u <= 0f) return xl[f] + u * avgW
        if (u >= c) return xr[f + c - 1] + (u - c) * avgW
        val i = f + u.toInt()
        return xl[i] + (u - u.toInt()) * (xr[i] - xl[i])
    }
}

private fun buildGeo(r: TextLayoutResult, zone: Float): Geo {
    val n = r.lineCount
    val len = r.layoutInput.text.length
    val xl = FloatArray(len); val xr = FloatArray(len)
    val first = IntArray(n); val count = IntArray(n)
    val left = FloatArray(n); val top = FloatArray(n); val bottom = FloatArray(n); val vs = FloatArray(n)
    var sum = 0f; var glyphs = 0
    for (l in 0 until n) {
        val s = r.getLineStart(l)
        val e = r.getLineEnd(l, visibleEnd = true)
        first[l] = s; count[l] = (e - s).coerceAtLeast(0)
        left[l] = r.getLineLeft(l); top[l] = r.getLineTop(l); bottom[l] = r.getLineBottom(l)
        for (i in s until e) {
            val b = r.getBoundingBox(i)
            xl[i] = b.left; xr[i] = b.right; sum += b.width; glyphs++
        }
    }
    val avgW = if (glyphs > 0 && sum > 0f) sum / glyphs else (r.size.height / n.coerceAtLeast(1)) * 0.5f
    // Line l's edge runs u = -zone .. count+zone; the next line's lead-in overlaps this line's tail, so there is no dead gap.
    vs[0] = zone
    for (l in 1 until n) vs[l] = vs[l - 1] + count[l - 1] + zone
    val total = vs[n - 1] + count[n - 1] + zone + 0.05f
    return Geo(xl, xr, first, count, left, top, bottom, vs, total, avgW.coerceAtLeast(1f), zone)
}

private fun Modifier.travellingBlur(
    geo: Geo?, layout: TextLayoutResult?, progress: () -> Float, maxBlur: Dp, blurLayer: GraphicsLayer,
): Modifier = drawWithCache {
    // pre-layout / start=false: hidden
    val g = geo ?: return@drawWithCache onDrawWithContent { }
    val l = layout ?: return@drawWithCache onDrawWithContent { }
    val blurPx = maxBlur.toPx()
    val blurOk = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0f // API < 31: alpha-only wipe
    val pad = if (blurOk) ceil(blurPx * 2.5f) else 0f
    val p = pad.toInt()
    val z = (g.zone * g.avgW).coerceAtLeast(1f)
    if (blurOk) { // recorded once per layout; radius is fixed, never animated
        blurLayer.renderEffect = BlurEffect(blurPx, blurPx, TileMode.Decal)
        blurLayer.topLeft = IntOffset(-p, -p)
        val sz = IntSize(ceil(size.width).toInt() + 2 * p, ceil(size.height).toInt() + 2 * p)
        blurLayer.record(this, layoutDirection, sz) { translate(pad, pad) { drawText(l) } }
    }
    val bounds = Rect(-pad, -pad, size.width + pad, size.height + pad)
    val paint = Paint()
    // Sharp: opaque behind the edge, eases to 0 at the edge. Smear: bump centred on the edge, fading ahead of it.
    val sharp = Brush.horizontalGradient(
        0f to a(1f), .25f to a(.84f), .5f to a(.5f), .75f to a(.16f), 1f to a(0f),
        startX = -z, endX = if (blurOk) 0f else .6f * z,
    )
    val soft = Brush.horizontalGradient(
        0f to a(0f), .22f to a(.45f), .42f to a(1f), .55f to a(.95f), .75f to a(.4f), 1f to a(0f),
        startX = -z, endX = z,
    )
    onDrawWithContent {
        val v = progress() * g.total // only state read per frame; draw phase only
        val c = drawContext.canvas
        c.saveLayer(bounds, paint)
        drawContent()
        maskLines(g, v, sharp, false, pad)
        c.restore()
        if (blurOk) {
            c.saveLayer(bounds, paint)
            drawLayer(blurLayer)
            maskLines(g, v, soft, true, pad)
            c.restore()
        }
    }
}

/** Applies [brush] (DstIn) around each line's edge; hidden lines are cleared, finished lines are cleared only for the smear pass. */
private fun DrawScope.maskLines(g: Geo, v: Float, brush: Brush, soft: Boolean, pad: Float) {
    val big = size.width + 2f * pad + 4f * g.zone * g.avgW
    val last = g.count.lastIndex
    for (l in 0..last) {
        val u = v - g.vs[l]
        val t = if (l == 0) -pad else g.top[l]
        val b = if (l == last) size.height + pad else g.bottom[l]
        val end = g.count[l] + g.zone
        if (u <= -g.zone || (soft && u >= end)) {
            drawRect(Color.Transparent, Offset(-big, t), Size(2f * big, b - t), blendMode = BlendMode.DstIn)
        } else if (u < end) {
            translate(g.edgeX(l, u)) { drawRect(brush, Offset(-big, t), Size(2f * big, b - t), blendMode = BlendMode.DstIn) }
        }
    }
}

/**
 * Left-to-right blur reveal that wraps and centres like normal text. Line breaks (\n)
 * are kept. Use it for every line of copy so the whole app reveals the same way.
 *
 *  - [gradient] paints the text in a palette gradient; otherwise [color] is used.
 *  - [highlight] recolours one phrase in [highlightColor].
 *  - [maxBlur] is the softness of the smear at the leading edge.
 *  - [charMs] / [staggerMs] set how long one letter takes and how far apart they start.
 */
@Composable
internal fun RevealText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    start: Boolean = true,
    delayMillis: Int = 0,
    instant: Boolean = false,
    color: Color = Color.White,
    gradient: List<Color>? = null,
    highlight: String? = null,
    highlightColor: Color = Color(0xFFD4FF9C),
    fontWeight: FontWeight = FontWeight.Medium,
    fontFamily: FontFamily? = LocalTextStyle.current.fontFamily,
    lineHeight: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Center,
    maxBlur: Dp = 5.dp,
    charMs: Int = REVEAL_CHAR_MS,
    staggerMs: Int = staggerFor(text.length),
) {
    // Smear half-width in glyphs: ~2 letters at the default charMs/staggerMs. Both scale
    // with the tempo, so the edge looks the same, it just travels faster or slower.
    val speed = LocalRevealSpeed.current.coerceIn(0.25f, 4f)
    val stagger = (staggerMs / speed).toInt().coerceAtLeast(1)
    val zone = ((charMs / speed).toInt().coerceAtLeast(1).toFloat() / stagger * 0.3f)
        .coerceIn(1f, 4f)
    val brush = remember(gradient) { gradient?.takeIf { it.size > 1 }?.let { Brush.linearGradient(it) } }
    val style = remember(fontSize, fontWeight, fontFamily, lineHeight, letterSpacing, textAlign, color, brush) {
        val base = TextStyle(
            fontSize = fontSize, fontWeight = fontWeight, fontFamily = fontFamily,
            lineHeight = lineHeight, letterSpacing = letterSpacing, textAlign = textAlign,
        )
        if (brush != null) base.copy(brush = brush) else base.copy(color = color)
    }
    val annotated = remember(text, highlight, highlightColor) {
        buildAnnotatedString {
            append(text)
            highlight?.takeIf { it.isNotEmpty() }?.let { h ->
                val i = text.indexOf(h)
                if (i >= 0) addStyle(SpanStyle(color = highlightColor), i, i + h.length)
            }
        }
    }
    var layout by remember(annotated, style) { mutableStateOf<TextLayoutResult?>(null) }
    val geo = remember(layout, zone) { layout?.let { buildGeo(it, zone) } }
    val anim = remember(annotated) { Animatable(0f) } // the ONE animatable
    var settled by remember(annotated) { mutableStateOf(false) }
    val blurLayer = rememberGraphicsLayer()

    LaunchedEffect(geo, start, instant, stagger) {
        if (instant || !start || geo == null) return@LaunchedEffect
        if (delayMillis > 0 && anim.value == 0f) delay(delayMillis.toLong())
        val ms = (geo.total * stagger * (1f - anim.value)).toInt().coerceAtLeast(1)
        anim.animateTo(1f, tween(ms, easing = LinearEasing))
        settled = true
    }
    // Settled / instant: no modifier at all -> a plain text node, no layers, no offscreen compositing.
    val fx = if (instant || settled) Modifier else Modifier.travellingBlur(geo, layout, { anim.value }, maxBlur, blurLayer)
    BasicText(annotated, modifier.fillMaxWidth().then(fx), style, onTextLayout = { layout = it })
}

