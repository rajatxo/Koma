package com.rajatxo.koma.ui.components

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Reveal for a line of copy: the line starts as dust and assembles itself out of it,
 * left to right, then drops back to plain text. Same look as the Continue pill's
 * dissolve, so text and buttons speak the same language.
 *
 * It pulls the font from `LocalTextStyle`, so it follows whatever theme it lands in.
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

/**
 * Dust-reveal that wraps and centres like normal text. Line breaks (\n) are kept.
 * Use it for every line of copy so the whole app reveals the same way.
 *
 *  - [gradient] paints the text in a palette gradient; otherwise [color] is used.
 *  - [highlight] recolours one phrase in [highlightColor].
 *  - [charMs] / [staggerMs] keep the old reveal tempo and timing helpers working.
 *  - [maxBlur] is kept for callers that still pass it; dust has no blur.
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
    val speed = LocalRevealSpeed.current.coerceIn(0.25f, 4f)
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

    // Dust until the line's cue arrives, then the dust flies in and the copy is rebuilt.
    var shown by remember(annotated, style) { mutableStateOf(false) }
    var settled by remember(annotated, style) { mutableStateOf(false) }
    LaunchedEffect(annotated, style, start, delayMillis) {
        shown = false
        settled = false
        if (!start) return@LaunchedEffect
        if (delayMillis > 0) delay(delayMillis.toLong())
        shown = true
    }

    val textModifier = modifier.fillMaxWidth()
    // Settled / instant: a plain text node, no layers, no capture, no offscreen compositing.
    if (instant || settled) {
        BasicText(annotated, textModifier, style)
    } else {
        ParticleDissolve(
            dissolved = !shown,
            startDissolved = true,
            // Same clock the pages already use to chain lines and cue the Continue pill.
            durationMillis = revealMs(text, speed).coerceIn(450, 2600),
            modifier = textModifier,
            contentKey = annotated to style,
            maxParticles = 3500,
            blockTouches = false,
            onFinished = { dustLeft -> if (!dustLeft) settled = true },
        ) {
            BasicText(annotated, Modifier.fillMaxWidth(), style)
        }
    }
}
