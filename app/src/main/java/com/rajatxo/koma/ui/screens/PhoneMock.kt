package com.rajatxo.koma.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.min
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.CalSansFamily

internal data class AppUse(
    val pkg: String,
    val label: String,
    val icon: ImageBitmap,
    val todayMin: Int,
    val weekMs: Long,
)

private val Mint = Color(0xFFB9F6D8)
private val Card = Color(0xFF1E1E1E)
private val Dim = Color(0xFF8A8A8A)
private val ScreenBg = Color(0xFF0F0F0F)

@Composable
internal fun PhoneMock(
    apps: List<AppUse>,
    focus: AppUse?,
    scene: Int,
    unit: Dp,
    wallpaper: ImageBitmap? = null,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val w = min(min(maxWidth * 0.92f, maxHeight * 0.96f * (9f / 19.5f)), unit * 2.4f)
        val h = w * (19.5f / 9f)
        val app = focus ?: apps.firstOrNull()

        Box(Modifier.size(w, h)) {
            Frame(w)
            val screen = RoundedCornerShape(w * 0.125f)
            Box(
                Modifier.fillMaxSize().padding(w * 0.045f).clip(screen).background(ScreenBg)
            ) {
                Crossfade(targetState = scene <= 1, label = "scene") { home ->
                    if (home) Home(apps, app, wallpaper, w) else Feed(app, w)
                }
                val dim by animateFloatAsState(if (scene >= 3) 0.6f else 0f, label = "dim")
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = dim)))

                StatusBar(w)

                // Dynamic island with camera lens
                Box(
                    Modifier.align(Alignment.TopCenter).padding(top = w * 0.028f)
                        .size(w * 0.29f, w * 0.085f).clip(CircleShape).background(Color.Black)
                ) {
                    Box(
                        Modifier.align(Alignment.CenterEnd).padding(end = w * 0.022f)
                            .size(w * 0.045f).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF263A66), Color(0xFF06080D))))
                    )
                }

                AnimatedVisibility(
                    visible = scene >= 3,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = w * 0.16f),
                    enter = slideInVertically(tween(450)) { -it } + fadeIn(tween(450)),
                    exit = fadeOut(),
                ) { Nudge(app, w) }

                // Gesture pill
                Box(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = w * 0.025f)
                        .size(w * 0.34f, w * 0.014f).clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.8f))
                )
            }
        }
    }
}

/** Glossy black body: glow, side buttons, metal rim and inner bezel. */
@Composable
private fun Frame(w: Dp) {
    Canvas(Modifier.fillMaxSize()) {
        val p = w.toPx()
        fun round(inset: Float, radius: Float, brush: Brush, stroke: Float? = null) = drawRoundRect(
            brush = brush,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = CornerRadius(radius),
            style = stroke?.let { Stroke(it) } ?: androidx.compose.ui.graphics.drawscope.Fill,
        )
        // Soft halo so a black phone still reads on a black page
        for (i in 8 downTo 1) {
            round(-i * p * 0.008f, p * 0.17f + i * p * 0.008f, SolidColor(Color.White.copy(alpha = 0.007f)))
        }
        val metal = Brush.horizontalGradient(
            listOf(Color(0xFF5A5A5E), Color(0xFF1B1B1D), Color(0xFF55555A))
        )
        fun button(x: Float, y: Float, len: Float) = drawRoundRect(
            metal, Offset(x, size.height * y), Size(p * 0.022f, size.height * len),
            CornerRadius(p * 0.008f),
        )
        button(-p * 0.014f, 0.17f, 0.035f)
        button(-p * 0.014f, 0.23f, 0.07f)
        button(-p * 0.014f, 0.315f, 0.07f)
        button(size.width - p * 0.008f, 0.26f, 0.11f)

        round(0f, p * 0.17f, metal)
        round(p * 0.012f, p * 0.158f, SolidColor(Color(0xFF020203)))
        round(p * 0.022f, p * 0.148f, SolidColor(Color.White.copy(alpha = 0.09f)), p * 0.004f)
        round(
            p * 0.002f, p * 0.168f,
            Brush.verticalGradient(0f to Color.White.copy(alpha = 0.5f), 0.12f to Color.Transparent),
            p * 0.004f,
        )
    }
}

@Composable
private fun StatusBar(w: Dp) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = w * 0.07f).padding(top = w * 0.045f),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Label("6:44", w * 0.042f)
        Canvas(Modifier.size(w * 0.16f, w * 0.036f)) {
            val s = size.height
            for (i in 0..3) drawRect(
                Color.White, Offset(i * s * 0.3f, s * (0.75f - i * 0.25f)),
                Size(s * 0.2f, s * (0.25f + i * 0.25f)),
            )
            drawArc(Color.White, 225f, 90f, true, Offset(s * 1.35f, 0f), Size(s * 2f, s * 2f))
            drawRoundRect(
                Color.White, Offset(s * 3f, s * 0.1f), Size(s * 1.35f, s * 0.8f),
                CornerRadius(s * 0.2f), style = Stroke(s * 0.1f),
            )
            drawRect(Color.White, Offset(s * 3.15f, s * 0.25f), Size(s * 0.8f, s * 0.5f))
        }
    }
}

@Composable
private fun Home(apps: List<AppUse>, focus: AppUse?, wallpaper: ImageBitmap?, w: Dp) {
    val lift by animateFloatAsState(if (focus != null) 1.14f else 1f, tween(500), label = "lift")
    val faded = remember { ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.5f) }) }
    // Focus app always takes the first slot
    val ordered = (listOfNotNull(focus) + apps.filter { it.pkg != focus?.pkg }).take(20)

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Card, Color.Black)))) {
        if (wallpaper != null) {
            Image(wallpaper, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)))
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = w * 0.05f).padding(top = w * 0.28f),
            verticalArrangement = Arrangement.spacedBy(w * 0.07f),
        ) {
            repeat((ordered.size + 3) / 4) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    repeat(4) { col ->
                        val i = row * 4 + col
                        val a = ordered.getOrNull(i)
                        val hero = a != null && a.pkg == focus?.pkg
                        Column(Modifier.width(w * 0.17f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.size(w * 0.155f)
                                    .scale(if (hero) lift else 1f)
                                    .then(if (hero) Modifier.border(w * 0.008f, Mint, CircleShape) else Modifier)
                                    .padding(w * 0.014f),
                            ) {
                                if (a != null) Image(
                                    a.icon, a.label,
                                    Modifier.fillMaxSize().clip(CircleShape),
                                    alpha = if (hero) 1f else 0.35f,
                                    colorFilter = if (hero) null else faded,
                                ) else Spacer(Modifier.size(w * 0.155f))
                            }
                            Spacer(Modifier.height(w * 0.015f))
                            Label(a?.label.orEmpty(), w * 0.03f, if (hero) Color.White else Dim)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Feed(app: AppUse?, w: Dp) {
    val accent = remember(app?.pkg) { app?.let { accentOf(it.icon) } ?: Mint }
    Column(Modifier.fillMaxSize().background(ScreenBg).padding(top = w * 0.14f)) {
        Row(Modifier.fillMaxWidth().padding(w * 0.045f), verticalAlignment = Alignment.CenterVertically) {
            if (app != null) Image(app.icon, null, Modifier.size(w * 0.085f).clip(CircleShape))
            Spacer(Modifier.width(w * 0.025f))
            Box(Modifier.weight(1f)) { Label(app?.label ?: "Feed", w * 0.058f) }
            Glyph(Icons.Filled.Search, w)
            Spacer(Modifier.width(w * 0.04f))
            Glyph(Icons.Filled.MoreVert, w)
        }
        repeat(2) { index ->
            // Thumbnail
            Box(
                Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(
                    Brush.linearGradient(
                        if (index == 0) listOf(accent.copy(alpha = 0.75f), Color(0xFF17171C))
                        else listOf(Color(0xFF263238), accent.copy(alpha = 0.35f))
                    )
                ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.size(w * 0.15f).clip(CircleShape).background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center,
                ) { Glyph(Icons.Filled.PlayArrow, w * 1.5f) }
                Box(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth(if (index == 0) 0.6f else 0.2f)
                        .height(w * 0.01f).background(accent)
                )
            }
            Row(Modifier.padding(w * 0.04f)) {
                if (app != null) Image(app.icon, null, Modifier.size(w * 0.09f).clip(CircleShape))
                Spacer(Modifier.width(w * 0.03f))
                Column {
                    Label(if (index == 0) "Just one more video…" else "You won’t believe what’s next", w * 0.044f)
                    Label("@recommended  •  for you", w * 0.034f, Dim)
                }
            }
            if (index == 0) Row(
                Modifier.padding(horizontal = w * 0.04f).padding(bottom = w * 0.04f),
                horizontalArrangement = Arrangement.spacedBy(w * 0.025f),
            ) {
                Chip(Icons.Filled.ThumbUp, "Like", w)
                Chip(Icons.Filled.Share, "Share", w)
                Chip(Icons.Filled.Add, "Save", w)
            }
        }
    }
}

@Composable
private fun Nudge(app: AppUse?, w: Dp) {
    val shape = RoundedCornerShape(w * 0.08f)
    Row(
        Modifier.width(w * 0.84f)
            .shadow(w * 0.06f, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF2303033), Color(0xF21C1C1E))))
            .border(w * 0.004f, Color.White.copy(alpha = 0.14f), shape)
            .padding(w * 0.045f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.koma_mark), "Koma", Modifier.size(w * 0.11f))
        Spacer(Modifier.width(w * 0.035f))
        Column {
            Label("Look up for a second • now", w * 0.043f)
            val message = if (app != null) {
                "You have had ${app.todayMin}m of ${app.label} today. Stretch, sip some water?"
            } else "Stretch, sip some water?"
            Label(message, w * 0.039f, Color(0xFFD0D0D0), lines = 3)
        }
    }
}

@Composable
private fun Chip(icon: ImageVector, text: String, w: Dp) {
    Row(
        Modifier.clip(CircleShape).background(Card).padding(horizontal = w * 0.035f, vertical = w * 0.018f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Glyph(icon, w * 0.7f)
        Spacer(Modifier.width(w * 0.015f))
        Label(text, w * 0.034f)
    }
}

@Composable
private fun Glyph(icon: ImageVector, w: Dp) =
    Icon(icon, null, Modifier.size(w * 0.065f), tint = Color.White)

/** Sized from the phone width, so system font scale can't break the mock. */
@Composable
private fun Label(text: String, size: Dp, color: Color = Color.White, lines: Int = 1) {
    val sp = with(LocalDensity.current) { size.toSp() }
    Text(
        text, color = color, fontSize = sp, lineHeight = sp * 1.3f,
        fontFamily = CalSansFamily, maxLines = lines, overflow = TextOverflow.Ellipsis,
    )
}

/** Picks the most vivid colour in the icon (red for MeeTube). */
private fun accentOf(icon: ImageBitmap): Color = runCatching {
    val bmp = icon.asAndroidBitmap().copy(android.graphics.Bitmap.Config.ARGB_8888, false)
    val hsv = FloatArray(3)
    var best = 0f
    var pick = Mint
    for (x in 0 until bmp.width step 6) for (y in 0 until bmp.height step 6) {
        val c = bmp.getPixel(x, y)
        if (android.graphics.Color.alpha(c) < 200) continue
        android.graphics.Color.colorToHSV(c, hsv)
        val score = hsv[1] * hsv[2]
        if (score > best) {
            best = score
            pick = Color(c)
        }
    }
    pick
}.getOrDefault(Mint)
