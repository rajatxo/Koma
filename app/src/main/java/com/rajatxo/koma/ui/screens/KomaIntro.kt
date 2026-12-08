package com.rajatxo.koma.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.components.BlurRevealText
import com.rajatxo.koma.ui.components.GlowBackground
import com.rajatxo.koma.ui.theme.CalSansFamily
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Dim = Color(0xFF8A8A8A)
private val PillBg = Color(0xFF1E1E1E)
private val Err = Color(0xFFE5736B)

private const val HOLD_MS = 700L           // splash holds still
private const val WORDMARK_MS = 300        // "Koma" blurs out first
private const val GO_DELAY_MS = 180L       // the commas break away a beat later
private const val REVEAL_MS = 650          // the mark racks into focus before anything moves

// Vertical layout: every y is MID * height + k * width.
private const val MID = 0.486f
private const val K_TAG_Q = -0.199f
private const val K_TAG_SIGN = -0.389f
private const val K_Q1_Q = -0.038f
private const val K_Q2_Q = 0.036f
private const val K_Q1_SIGN = -0.226f
private const val K_Q2_SIGN = -0.152f
private const val K_ANSWERS = 0.181f
private const val K_LETS = 0f
private const val K_GOOGLE = 0.156f
private const val K_OR = 0.328f
private const val K_EMAIL = 0.487f
private const val K_GUEST = 0.650f
private const val K_ERROR = 0.790f

/**
 * First-run intro: splash -> hero (tagline, question, answers) -> sign-in options.
 *
 * [onChoseMode] keeps the caller's "I'm new" / "I've been here" flag for its own
 * email page; it is not a new animation input.
 */
@Composable
fun KomaIntro(
    onGoogle: suspend () -> Result<Unit>,
    onEmail: () -> Unit,
    onGuest: () -> Unit,
    onChoseMode: (isNew: Boolean) -> Unit = {},
    onFinished: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    GlowBackground {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val width = maxWidth
            val height = maxHeight
            val gutter = width * 0.067f
            val widthPx = with(density) { width.toPx() }
            val midPx = with(density) { (height * MID).toPx() }
            val textRow = width * 0.10f
            val pillRow = width * 0.139f
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

            val flight = remember { Animatable(0f) }   // 0..1 clock for glow / arrow / next scene
            val fade = remember { Animatable(0f) }     // wordmark blur-out
            val reveal = remember { Animatable(1f) }   // 1 = mark fully blurred, 0 = sharp
            val inAlpha = remember { Animatable(0f) }  // wordmark fade-in
            var go by remember { mutableStateOf(false) }
            var tagline by remember { mutableStateOf(false) }
            var question by remember { mutableStateOf(false) }
            var answers by remember { mutableStateOf(false) }
            var signIn by remember { mutableStateOf(false) }
            var signInEver by remember { mutableStateOf(false) }
            var busy by remember { mutableStateOf(false) }
            var error by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(Unit) {
                // the mark starts out of focus and racks in; "Koma" fades up under it
                launch { reveal.animateTo(0f, tween(REVEAL_MS, easing = FastOutSlowInEasing)) }
                launch { inAlpha.animateTo(1f, tween(500, easing = LinearOutSlowInEasing)) }
                delay(HOLD_MS)
                launch { fade.animateTo(1f, tween(WORDMARK_MS, easing = FastOutSlowInEasing)) }
                delay(GO_DELAY_MS)
                go = true
                launch { flight.animateTo(1f, tween(FLIGHT_MS, easing = LinearEasing)) }
                snapshotFlow { flight.value }.first { it >= SCENE_AT }
                tagline = true; delay(1000)
                question = true; delay(1100)
                answers = true
            }

            BackHandler(enabled = signIn && !busy) { signIn = false }
            fun choose() { error = null; signInEver = true; signIn = true }

            val glide = tween<Float>(750, easing = FastOutSlowInEasing)
            val tagK by animateFloatAsState(
                when { signIn -> K_TAG_SIGN; question -> K_TAG_Q; else -> 0f }, glide, label = "tagK")
            val tagDim by animateFloatAsState(
                when { signIn -> 0.36f; question -> 0.54f; else -> 1f }, tween(650), label = "tagDim")
            val q1K by animateFloatAsState(if (signIn) K_Q1_SIGN else K_Q1_Q, glide, label = "q1K")
            val q2K by animateFloatAsState(if (signIn) K_Q2_SIGN else K_Q2_Q, glide, label = "q2K")
            val qDim by animateFloatAsState(if (signIn) 0.36f else 1f, tween(650), label = "qDim")

            // ── mark, wordmark ──
            val splash = width * 0.34f
            val splashTop = height * 0.335f
            KomaMark(
                go = go,
                flight = { flight.value },
                reveal = { reveal.value },
                sx = widthPx / 2f,
                sy = with(density) { (splashTop + splash / 2).toPx() },
                s0 = with(density) { splash.toPx() },
                ex = widthPx / 2f,
                ey = with(density) { (height * 0.159f).toPx() },
                s1 = with(density) { (width * 0.24f).toPx() },
            )
            Box(
                Modifier.align(Alignment.TopCenter)
                    .offset(y = splashTop + splash + height * 0.008f)
                    .graphicsLayer {
                        val f = fade.value
                        alpha = inAlpha.value * (1f - f)
                        scaleX = 1f - 0.06f * f; scaleY = scaleX
                        val r = 22.dp.toPx() * f
                        renderEffect = if (r > 0.5f && Build.VERSION.SDK_INT >= 31) BlurEffect(r, r, TileMode.Decal) else null
                    },
            ) {
                BlurRevealText(
                    text = "Koma", color = Color.White, fontSize = (width.value * 0.105f).toInt(),
                    fontWeight = FontWeight.SemiBold, fontFamily = CalSansFamily,
                    delayMillis = 200, perCharDurationMillis = 300, staggerMillis = 30,
                    maxBlurDp = 10.dp, fillWidth = false,
                )
            }

            // ── hero text: tagline and question share one size and weight ──
            @Composable
            fun heroLine(text: String, delayMs: Int, y: () -> Float, dim: () -> Float) {
                Box(
                    Modifier.rowAt(textRow) { midPx + y() * widthPx }.padding(horizontal = gutter)
                        .graphicsLayer { alpha = dim() },
                    contentAlignment = Alignment.Center,
                ) {
                    BlurRevealText(
                        text = text, color = Color.White, fontSize = (width.value * 0.062f).toInt(),
                        fontWeight = FontWeight.Medium, fontFamily = CalSansFamily,
                        delayMillis = delayMs, perCharDurationMillis = 300, staggerMillis = 30, maxBlurDp = 10.dp,
                    )
                }
            }
            if (tagline) heroLine("I'll keep your focus safe.", 150, { tagK }, { tagDim })
            if (question) {
                heroLine("Quick check, have we met", 200, { q1K }, { qDim })
                heroLine("before?", 650, { q2K }, { qDim })
            }

            // ── the two answers (removed from composition while hidden: no invisible tap-blockers) ──
            if (answers) {
                BlurIn(!signIn, Modifier.rowAt(pillRow) { midPx + K_ANSWERS * widthPx }, if (signInEver) 500 else 0) {
                    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(width * 0.03f, Alignment.CenterHorizontally), Alignment.CenterVertically) {
                        Capsule("Yes, sign in", width) { onChoseMode(false); choose() }
                        Capsule("I'm new to Koma", width) { onChoseMode(true); choose() }
                    }
                }
            }

            // ── sign-in options ──
            if (signInEver) {
                fun slot(k: Float, h: Dp) = Modifier.rowAt(h) { midPx + k * widthPx }.padding(horizontal = gutter)
                BlurIn(signIn, slot(K_LETS, textRow), inMs = 500) {
                    BlurRevealText(
                        text = "Let's get your journey started.", color = Color.White,
                        fontSize = (width.value * 0.062f).toInt(), fontWeight = FontWeight.Medium,
                        fontFamily = CalSansFamily, delayMillis = 450, perCharDurationMillis = 300,
                        staggerMillis = 30, maxBlurDp = 10.dp,
                    )
                }
                BlurIn(signIn, slot(K_GOOGLE, pillRow), 1100) {
                    Pill("Continue with Google", width, primary = true, enabled = signIn && !busy, loading = busy, onClick = {
                        busy = true; error = null
                        scope.launch {
                            onGoogle().onSuccess { onFinished() }
                                .onFailure { error = it.message ?: "Google sign-in isn't available right now." }
                            busy = false
                        }
                    }) { Image(painterResource(R.drawable.ic_google), null, Modifier.size(width * 0.05f)) }
                }
                BlurIn(signIn, slot(K_OR, width * 0.06f), 1200) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.12f)))
                        Text("or", color = Dim, fontFamily = CalSansFamily, fontSize = (width.value * 0.034f).sp,
                            modifier = Modifier.padding(horizontal = width * 0.03f))
                        Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.12f)))
                    }
                }
                BlurIn(signIn, slot(K_EMAIL, pillRow), 1250) {
                    Pill("Continue with email", width, primary = false, enabled = signIn && !busy, dimmed = busy, onClick = onEmail) {
                        Icon(Icons.Filled.Email, null, Modifier.size(width * 0.05f), Color.White)
                    }
                }
                BlurIn(signIn, slot(K_GUEST, pillRow), 1350) {
                    Pill("Continue as guest", width, primary = false, enabled = signIn && !busy, dimmed = busy,
                        onClick = { onGuest(); onFinished() }) {
                        Icon(Icons.Filled.Person, null, Modifier.size(width * 0.05f), Color.White)
                    }
                }
                // A blank message is "the picker was dismissed", not an error to show.
                error?.takeIf { it.isNotBlank() }?.let {
                    Box(slot(K_ERROR, textRow), contentAlignment = Alignment.Center) {
                        Text(it, color = Err, fontFamily = CalSansFamily, fontSize = (width.value * 0.034f).sp, textAlign = TextAlign.Center)
                    }
                }
            }

            // ── back arrow: composed LAST so nothing can sit on top of it ──
            val arrowOn by remember { derivedStateOf { flight.value >= 0.88f } }
            val arrowSize = width * 0.12f
            Box(
                Modifier.align(Alignment.TopStart)
                    .offset(x = width * 0.055f, y = statusTop + height * 0.02f)
                    .graphicsLayer { alpha = ((flight.value - 0.62f) / 0.3f).coerceIn(0f, 1f) }
                    .size(arrowSize).clip(CircleShape).background(PillBg)
                    .clickable(enabled = arrowOn, role = Role.Button) {
                        if (signIn) { if (!busy) signIn = false } else backDispatcher?.onBackPressed()
                    },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", Modifier.size(width * 0.058f), Color.White) }
        }
    }
}

private fun Modifier.rowAt(h: Dp, centerY: () -> Float) =
    fillMaxWidth().height(h).offset { IntOffset(0, (centerY() - h.toPx() / 2f).roundToInt()) }

/** Blur + fade + small rise. Leaves composition once fully hidden, so it can never block taps. */
@Composable
private fun BlurIn(visible: Boolean, modifier: Modifier, delayMs: Int = 0, inMs: Int = 650, content: @Composable () -> Unit) {
    val h = remember { Animatable(1f) }                          // 1 = hidden
    val present by remember { derivedStateOf { h.value < 1f } }
    LaunchedEffect(visible) {
        if (visible) { delay(delayMs.toLong()); h.animateTo(0f, tween(inMs, easing = LinearOutSlowInEasing)) }
        else h.animateTo(1f, tween(380, easing = FastOutLinearInEasing))
    }
    Box(
        modifier.graphicsLayer {
            val v = h.value
            alpha = 1f - v
            translationY = 14.dp.toPx() * v
            val r = 14.dp.toPx() * v
            renderEffect = if (r > 0.5f && Build.VERSION.SDK_INT >= 31) BlurEffect(r, r, TileMode.Decal) else null
        },
        contentAlignment = Alignment.Center,
    ) { if (present) content() }
}

@Composable
private fun Capsule(label: String, width: Dp, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape).background(PillBg).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = width * 0.055f, vertical = width * 0.032f),
    ) { Text(label, color = Color.White, fontFamily = CalSansFamily, fontSize = (width.value * 0.043f).sp, maxLines = 1, softWrap = false) }
}

@Composable
private fun Pill(
    label: String, width: Dp, primary: Boolean, enabled: Boolean, loading: Boolean = false,
    dimmed: Boolean = false, onClick: () -> Unit, icon: @Composable () -> Unit,
) {
    val a by animateFloatAsState(if (dimmed) 0.35f else 1f, tween(250), label = "pillA")
    val fg = if (primary) Color.Black else Color.White
    Row(
        Modifier.fillMaxWidth().height(width * 0.139f).graphicsLayer { alpha = a }.clip(CircleShape)
            .background(if (primary) Color.White else PillBg)
            .clickable(enabled = enabled && !loading, role = Role.Button, onClick = onClick),
        Arrangement.Center, Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width * 0.05f), contentAlignment = Alignment.Center) {
            if (loading) CircularProgressIndicator(color = fg, strokeWidth = 2.dp, modifier = Modifier.size(width * 0.044f)) else icon()
        }
        Spacer(Modifier.width(width * 0.025f))
        Text(label, color = fg, fontFamily = CalSansFamily, fontWeight = FontWeight.Medium, fontSize = (width.value * 0.04f).sp)
    }
}

// ───────────────────────── The mark ─────────────────────────
// Centres of the three 1024px layers (0..1), and the mark's centre of symmetry.
private val CX = floatArrayOf(0.50588f, 0.79005f, 0.20053f)
private val CY = floatArrayOf(0.24955f, 0.76619f, 0.75405f)
private const val OX = 0.49884f
private const val OY = 0.58987f
private val LAYERS = intArrayOf(R.drawable.koma_comma_1, R.drawable.koma_comma_2, R.drawable.koma_comma_3)

private fun norm01(t: Float, a: Float, b: Float) = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun inOutCubic(x: Float): Float { if (x < 0.5f) return 4f * x * x * x; val k = -2f * x + 2f; return 1f - k * k * k / 2f }
private fun outCubic(x: Float): Float { val k = 1f - x; return 1f - k * k * k }
private fun outQuart(x: Float): Float { val k = 1f - x; return 1f - k * k * k * k }
private fun outBack(x: Float, c: Float = 1.3f): Float { val k = x - 1f; return 1f + (c + 1f) * k * k * k + c * k * k }

// VARIANT C — FOCUS PULL: each comma arcs out toward the "camera" (bigger, soft, one slow turn) and
// racks back into sharp focus as it locks in. Protect-your-focus, literally. Blur needs API 31+ (else it just flies).
private const val FLIGHT_MS = 1150
private const val SCENE_AT = 0.72f
private const val PAD = 0.35f                         // spare room round each layer so the blur isn't clipped
private val DELAY = floatArrayOf(0f, 0.09f, 0.18f)

@Composable
private fun KomaMark(go: Boolean, flight: () -> Float, reveal: () -> Float, sx: Float, sy: Float, s0: Float, ex: Float, ey: Float, s1: Float) {
    val density = LocalDensity.current
    val boxDp = with(density) { (s0 * (1f + 2f * PAD)).toDp() }
    val imgDp = with(density) { s0.toDp() }
    val l = sx - s0 / 2f
    val top = sy - s0 / 2f
    val pi = PI.toFloat()
    Box(Modifier.fillMaxSize()) {
        for (i in 0 until 3) Box(
            Modifier.size(boxDp)
                .offset { IntOffset((l - PAD * s0).roundToInt(), (top - PAD * s0).roundToInt()) }
                .graphicsLayer {
                    val t = flight()
                    val e = inOutCubic(norm01(t, DELAY[i], DELAY[i] + 0.8f))
                    val p0x = sx + (CX[i] - 0.5f) * s0
                    val p0y = sy + (CY[i] - 0.5f) * s0
                    val p1x = ex + (CX[i] - 0.5f) * s1
                    val p1y = ey + (CY[i] - 0.5f) * s1
                    val dx = p0x - (sx + (OX - 0.5f) * s0)
                    val dy = p0y - (sy + (OY - 0.5f) * s0)
                    val len = hypot(dx, dy)
                    val ox = dx / len                                    // outward direction
                    val oy = dy / len
                    val qx = (p0x + p1x) / 2f + ox * 0.60f * s0 - oy * 0.45f * s0   // arc control point
                    val qy = (p0y + p1y) / 2f + oy * 0.60f * s0 + ox * 0.45f * s0
                    val a = (1f - e) * (1f - e)
                    val b = 2f * (1f - e) * e
                    val c = e * e
                    transformOrigin = TransformOrigin((PAD + CX[i]) / (1f + 2f * PAD), (PAD + CY[i]) / (1f + 2f * PAD))
                    translationX = a * p0x + b * qx + c * p1x - (l + CX[i] * s0)
                    translationY = a * p0y + b * qy + c * p1y - (top + CY[i] * s0)
                    rotationZ = 360f * e
                    scaleX = (1f + (s1 / s0 - 1f) * e) * (1f + 0.28f * sin(pi * e)) *
                        (1f + 0.035f * sin(pi * norm01(t, 0.86f, 1f)))
                    scaleY = scaleX
                    // out of focus on the splash and mid-flight, sharp at both ends
                    val r = 18.dp.toPx() * reveal() + 8.dp.toPx() * sin(pi * e)
                    renderEffect = if (r > 0.5f && Build.VERSION.SDK_INT >= 31) BlurEffect(r, r, TileMode.Decal) else null
                },
            contentAlignment = Alignment.Center,
        ) { Image(painterResource(LAYERS[i]), null, Modifier.size(imgDp)) }
    }
}
