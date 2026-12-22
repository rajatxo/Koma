package com.rajatxo.koma.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

@Composable
fun MindfulLaunchCard(width: Dp, modifier: Modifier = Modifier) {
    val u = width / 390f // one design unit
    var open by rememberSaveable { mutableStateOf(false) }
    var breathe by rememberSaveable { mutableStateOf(true) }
    var askWhy by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(true) }
    var wait by rememberSaveable { mutableStateOf("10s") }

    val p by animateFloatAsState(
        if (open) 1f else 0f,
        tween(450, easing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)),
        label = "expand",
    )
    val shape = RoundedCornerShape(u * 32)

    Column(
        modifier
            .fillMaxWidth()
            .wrapContentWidth(Alignment.CenterHorizontally)
            .width(u * 374)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    0f to Color(0xFF46464C),
                    0.45f to Color(0xFF1D1D21),
                    1f to Color(0xFF08080A),
                ),
            )
            // Soft white inner glow on the bottom edge, only while closed.
            .drawWithContent {
                drawContent()
                val strength = (1f - p).coerceIn(0f, 1f)
                if (strength > 0f) {
                    val glow = Brush.verticalGradient(
                        0.45f to Color.Transparent,
                        1f to Color.White.copy(alpha = 0.035f * strength),
                    )
                    val radius = CornerRadius((u * 32).toPx())
                    for (i in 1..8) {
                        drawRoundRect(
                            brush = glow,
                            cornerRadius = radius,
                            style = Stroke(width = (u * (i * 3f)).toPx()),
                        )
                    }
                }
            }
            .border(
                1.dp,
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent)),
                shape,
            ),
    ) {
        // Header: tap to open / close
        Box(
            Modifier
                .fillMaxWidth()
                .height(u * (123f + 81f * p))
                .clip(RoundedCornerShape(0.dp))
                .clickable(role = Role.Button) { open = !open },
        ) {
            Clock(
                Modifier
                    .align(Alignment.TopEnd)
                    .wrapContentHeight(Alignment.Top, unbounded = true)
                    .offset(x = u * 4, y = u * 14)
                    .requiredSize(u * 172),
            )
            Label("Pause before\nyou open", u * 23, Modifier.offset(u * 24, u * 16))
            Row(
                Modifier.offset(u * 24, u * 78),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Canvas(Modifier.size(u * 34)) {
                    drawCircle(
                        Brush.linearGradient(
                            listOf(Color(0xFFFFC4EE), Color(0xFFC7C9FF), Color(0xFFA9ECFF)),
                        ),
                    )
                    rotate(90f * p) {
                        scale(size.width / 34f, pivot = Offset.Zero) {
                            val arrow = PathParser()
                                .parsePathString("M13 21L21 13M15 13h6v6").toPath()
                            drawPath(arrow, Color(0xFF111111), style = Stroke(1.8f))
                        }
                    }
                }
                Spacer(Modifier.width(u * 10))
                Label(if (open) "Close" else "Set it up", u * 15, color = Color(0xFFCFCCC4))
            }
        }

        // Expanded options
        AnimatedVisibility(
            visible = open,
            enter = expandVertically(tween(450)) + fadeIn(tween(350)),
            exit = shrinkVertically(tween(450)) + fadeOut(tween(250)),
        ) {
            Column(Modifier.padding(start = u * 24, end = u * 24, bottom = u * 20)) {
                ToggleRow(u, "Breathing pause", "A short breath before the app opens", breathe) { breathe = it }
                ToggleRow(u, "Ask why", "Pick a reason before continuing", askWhy) { askWhy = it }
                ToggleRow(u, "Time spent today", "Show it on the pause screen", showTime) { showTime = it }
                Divider(u)
                Row(
                    Modifier.padding(top = u * 12),
                    horizontalArrangement = Arrangement.spacedBy(u * 8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Label("Wait time", u * 16, Modifier.weight(1f))
                    listOf("5s", "10s", "20s").forEach { option ->
                        val on = option == wait
                        Box(
                            Modifier
                                .size(u * 52, u * 44)
                                .clip(RoundedCornerShape(u * 14))
                                .background(
                                    if (on) Brush.linearGradient(listOf(Color(0xFFFFC4EE), Color(0xFFA9ECFF)))
                                    else SolidColor(Color(0xFF26262B)),
                                )
                                .selectable(selected = on, role = Role.RadioButton) { wait = option },
                            contentAlignment = Alignment.Center,
                        ) {
                            Label(option, u * 15, color = if (on) Color(0xFF111111) else KomaColors.Cream)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(
    text: String,
    size: Dp,
    modifier: Modifier = Modifier,
    color: Color = KomaColors.Cream,
) {
    val density = LocalDensity.current
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontFamily = CalSansFamily,
        fontSize = with(density) { size.toSp() },
        lineHeight = with(density) { (size * 1.2f).toSp() },
    )
}

@Composable
private fun Divider(u: Dp) {
    Box(Modifier.fillMaxWidth().height(u).background(Color.White.copy(alpha = 0.08f)))
}

@Composable
private fun ToggleRow(u: Dp, title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val thumb by animateDpAsState(if (checked) u * 23 else u * 3, label = "thumb")
    Divider(u)
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = u * 12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Label(title, u * 16)
            Label(sub, u * 12, color = Color(0xFFB4B2AB))
        }
        Spacer(Modifier.width(u * 12))
        Box(
            Modifier
                .size(u * 48, u * 28)
                .clip(CircleShape)
                .background(
                    if (checked) Brush.horizontalGradient(listOf(Color(0xFFB58CFF), Color(0xFF6FD6F5)))
                    else SolidColor(Color(0xFF2A2A2F)),
                ),
        ) {
            Box(
                Modifier
                    .offset(thumb, u * 3)
                    .size(u * 22)
                    .background(Brush.verticalGradient(listOf(Color.White, Color(0xFFC9C9D2))), CircleShape),
            )
        }
    }
}

private fun svgPath(d: String): Path = PathParser().parsePathString(d).toPath()

private fun diagonal(c: Offset, r: Float, vararg stops: Pair<Float, Color>) =
    Brush.linearGradient(*stops, start = c - Offset(r, r), end = c + Offset(r, r))

/** Soft ring: stacked faint strokes, so no blur API is needed. */
private fun DrawScope.softRing(c: Offset, r: Float, color: Color, width: Float, alpha: Float) {
    for (k in 1..4) {
        drawCircle(color.copy(alpha = alpha / 3f), r, c, style = Stroke(width * k / 2.5f))
    }
}

/** 3D clock, drawn on a 216 x 216 grid. */
@Composable
private fun Clock(modifier: Modifier) {
    val sweep = rememberInfiniteTransition(label = "clock").animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(60_000, easing = LinearEasing)),
        label = "second",
    )
    val minute = remember { svgPath("M97.5 99L131 44.5Q136 42 136.5 47.5L104.5 103Z") }
    val hour = remember { svgPath("M97 103L104 99L120 138Q119 145 113 142Z") }
    val glass = remember {
        svgPath("M26 88C32 48 66 22 108 22C142 23 166 40 176 63C145 48 118 46 90 55C62 64 42 76 26 88Z")
    }
    val glint = remember { svgPath("M14 82A89 89 0 0 1 82 14") }
    val dial = remember { Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(101f, 101f), 80f)) } }

    Canvas(modifier) {
        scale(size.width / 216f, pivot = Offset.Zero) {
            val c = Offset(101f, 101f)

            // cast shadow
            val shadowAt = Offset(91f, 115f)
            drawCircle(
                Brush.radialGradient(
                    0.72f to Color.Black.copy(alpha = 0.65f),
                    1f to Color.Transparent,
                    center = shadowAt,
                    radius = 122f,
                ),
                122f,
                shadowAt,
            )

            // metal side wall
            for (at in listOf(Offset(112f, 107f), Offset(106f, 104f))) {
                drawCircle(
                    diagonal(
                        at, 99f,
                        0f to Color(0xFF8B8D96), 0.3f to Color(0xFF24252A),
                        0.75f to Color(0xFF0B0B0D), 1f to Color(0xFF4A4B52),
                    ),
                    99f, at,
                )
            }

            // rim
            val rim = diagonal(
                c, 99f,
                0f to Color(0xFFD5D7DF), 0.18f to Color(0xFF64666F), 0.5f to Color(0xFF1D1E23),
                0.82f to Color(0xFF34353C), 1f to Color(0xFF9A9CA6),
            )
            drawCircle(rim, 99f, c)
            drawCircle(Color.White.copy(alpha = 0.35f), 98.3f, c, style = Stroke(0.8f))
            drawCircle(Color(0xFF101014), 91f, c)

            // pastel light ring
            drawCircle(
                Brush.linearGradient(
                    0f to Color(0xFFFFE9A8), 0.16f to Color(0xFFFF9ED8), 0.34f to Color(0xFF9EEAFF),
                    0.52f to Color(0xFFC5B5FF), 0.75f to Color(0xFFF6F3FF), 1f to Color(0xFFC9C5DA),
                    start = Offset(12f, 48f),
                    end = Offset(190f, 154f),
                ),
                89f, c,
            )

            // dial
            drawCircle(
                Brush.radialGradient(
                    0f to Color.White, 0.5f to Color(0xFFF4F1FC),
                    0.85f to Color(0xFFE7E2F4), 1f to Color(0xFFC8C2DC),
                    center = Offset(95f, 92f),
                    radius = 93f,
                ),
                80f, Offset(102f, 102f),
            )
            clipPath(dial) {
                softRing(Offset(100f, 99f), 80f, Color(0xFF453A70), 7f, 0.38f)
                softRing(Offset(102f, 103f), 56f, Color(0xFFB5A9D8), 7f, 0.32f)
                softRing(Offset(99f, 99f), 56f, Color.White, 5f, 0.9f)
                softRing(Offset(102f, 103f), 32f, Color(0xFFB5A9D8), 6f, 0.32f)
                softRing(Offset(99f, 99f), 32f, Color.White, 4f, 0.9f)
            }

            // ticks
            val tick = Brush.verticalGradient(
                listOf(Color(0xFF8A8DA3), Color(0xFF34364A)),
                startY = 30f, endY = 43f,
            )
            for (i in 0 until 12) {
                rotate(i * 30f, c) {
                    drawRoundRect(
                        Color(0xFF6D628F).copy(alpha = 0.3f),
                        Offset(99.6f, 33f), Size(5f, 13f), CornerRadius(2.5f),
                    )
                    drawRoundRect(tick, Offset(98.5f, 30f), Size(5f, 13f), CornerRadius(2.5f))
                }
            }

            // hand shadows
            val shade = Color(0xFF3A2F66).copy(alpha = 0.22f)
            drawLine(shade, Offset(107f, 108f), Offset(139f, 54f), 8f, StrokeCap.Round)
            drawLine(shade, Offset(107f, 108f), Offset(123f, 144f), 10f, StrokeCap.Round)

            // hour and minute hands
            val hand = diagonal(
                c, 45f,
                0f to Color(0xFF8E91A8), 0.5f to Color(0xFF4A4C62), 1f to Color(0xFF25263A),
            )
            drawPath(minute, hand)
            drawPath(hour, hand)

            // double second hand
            rotate(sweep.value, c) {
                val red = Color(0xFFEA3B46)
                drawLine(red, Offset(108f, 115f), Offset(64f, 49f), 1.8f, StrokeCap.Round)
                drawLine(red, Offset(112f, 112f), Offset(68f, 46f), 1.8f, StrokeCap.Round)
            }

            // hub
            drawCircle(Color(0xFF2A2450).copy(alpha = 0.3f), 11f, Offset(102f, 103f))
            drawCircle(rim, 9f, c)
            drawCircle(Color(0xFFF6F5FC), 5.5f, c)
            drawCircle(Color(0xFFEA3B46), 2f, c)

            // glass
            drawPath(glass, Color.White.copy(alpha = 0.28f))
            drawPath(glint, Color.White.copy(alpha = 0.85f), style = Stroke(2.5f, cap = StrokeCap.Round))
        }
    }
}
