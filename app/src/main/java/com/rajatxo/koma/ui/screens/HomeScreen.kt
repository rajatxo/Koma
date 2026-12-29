package com.rajatxo.koma.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.service.FocusService
import com.rajatxo.koma.ui.components.ArmillaryHourglass
import com.rajatxo.koma.ui.components.DragonflyPocketWatch
import com.rajatxo.koma.ui.components.MetallicPocketWatch
import com.rajatxo.koma.ui.components.glowBackground
import com.rajatxo.koma.ui.components.rememberCurrentHandAngles
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.komaIsLandscape
import com.rajatxo.koma.ui.foundation.KomaTab
import com.rajatxo.koma.ui.foundation.KomaTabCapsule
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Home — the canvas every tab lives on. Same black plus top glow as the
 * onboarding, the wordmark top-left and the profile button top-right, and the
 * tab capsule at the bottom. The page under the header switches with the tab.
 */
@Composable
fun HomeScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas),
    ) {
        val context = LocalContext.current
        val width = komaDesignWidth(maxWidth, maxHeight)
        val height = maxHeight
        val landscape = komaIsLandscape(maxWidth, maxHeight)
        // a session still on the clock is where the app opens: the focus page, full screen
        var activeTab by rememberSaveable {
            // TEMP: open on the timer page to watch the background loading.
            mutableStateOf(KomaTab.Timer)
        }
        var profileOpen by rememberSaveable { mutableStateOf(false) }
        var settingsOpen by rememberSaveable { mutableStateOf(false) }

        // Build the fog's noise tables and the chains while Home is on screen,
        // so Timer opens with everything ready.
        val watchR = with(LocalDensity.current) { watchRadius(width.toPx().roundToInt().toFloat()) }
        LaunchedEffect(watchR) {
            launch(Dispatchers.Default) { warmTimerBackground() }
            warmChains(watchR, context.cacheDir)
        }

        // Top glow on every page except Timer, which lights its own clock instead.
        if (activeTab != KomaTab.Timer) Box(Modifier.fillMaxSize().glowBackground())

        // Wordmark and profile only belong on Home; other tabs own their own top.
        if (activeTab == KomaTab.Home) Header(width = width, height = height, onProfile = { profileOpen = true })

        Crossfade(
            targetState = activeTab,
            animationSpec = tween(durationMillis = 220),
            label = "tabPage",
        ) { tab ->
            when (tab) {
                KomaTab.Home -> HomePage()
                KomaTab.Timer -> TimerScreen()
                KomaTab.Blocker -> BlockerScreen()
                else -> TabPage(width = width)
            }
        }

        // Timer has no header, just its page title top-left.
        val watchFull = activeTab == KomaTab.Timer && timerIsFullScreen
        AnimatedVisibility(
            visible = activeTab == KomaTab.Timer && !watchFull,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = width * 0.065f,
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.012f,
                ),
        ) {
            Text(
                text = "Focus",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        // Apps has no header either; its page title sits top-left like Focus.
        AnimatedVisibility(
            visible = activeTab == KomaTab.Apps,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(
                    start = width * 0.065f,
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.012f,
                ),
        ) {
            Text(
                text = "Apps",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        // Detox has no header either; its page title sits top-left like Focus,
        // with the long borderless fade-black search capsule beside it.
        AnimatedVisibility(
            visible = activeTab == KomaTab.Blocker,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .padding(
                    start = width * 0.065f,
                    end = width * 0.065f,
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.012f,
                ),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DetoxMorphTitle(
                    fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
                    modifier = Modifier.weight(1f),
                )
                // Transparent glass pill like the cover Start button: search | three-dot menu.
                val pill = RoundedCornerShape(50)
                Row(
                    modifier = Modifier
                        .width(width * 0.205f)
                        .height(width * 0.095f)
                        .background(Color.White.copy(alpha = 0.18f), pill),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetoxSearchGlyph(
                            size = width * 0.045f,
                            tint = KomaColors.Cream.copy(alpha = 0.92f),
                        )
                    }
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(width * 0.095f * 0.55f)
                            .background(KomaColors.Cream.copy(alpha = 0.26f)),
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        DetoxMoreGlyph(
                            size = width * 0.045f,
                            tint = KomaColors.Cream.copy(alpha = 0.92f),
                        )
                    }
                }
            }
        }

        // White nav capsule, centred at the bottom, nav inset owned here.
        AnimatedVisibility(
            visible = !watchFull,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    start = if (landscape) maxWidth * 0.52f else 0.dp,
                    bottom = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding() + height * 0.012f,
                ),
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                KomaTabCapsule(
                    tabs = KomaTab.entries.toList(),
                    activeTab = activeTab,
                    onTabSelected = { activeTab = it },
                )
            }
        }
        // Profile opens over everything, nav capsule included.
        AnimatedVisibility(
            visible = profileOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160)),
        ) {
            ProfileScreen(onClose = { profileOpen = false }, onSettings = { settingsOpen = true })
        }
        AnimatedVisibility(
            visible = settingsOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(160)),
        ) {
            SettingsScreen(onClose = { settingsOpen = false })
        }
    }
}

/** Three-dot menu glyph for the Detox capsule (drawn in code, no drawable). */
@Composable
private fun DetoxMoreGlyph(size: Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val r = this.size.minDimension * 0.135f
        val cy = this.size.height / 2f
        val cx = this.size.width / 2f
        val gap = this.size.width * 0.29f
        drawCircle(tint, r, Offset(cx - gap, cy))
        drawCircle(tint, r, Offset(cx, cy))
        drawCircle(tint, r, Offset(cx + gap, cy))
    }
}

/** Magnifier glyph for the Detox search capsule (drawn in code, no drawable). */
@Composable
private fun DetoxSearchGlyph(size: Dp, tint: Color) {
    Canvas(Modifier.size(size)) {
        val stroke = this.size.minDimension * 0.10f
        val r = this.size.minDimension * 0.30f
        val c = Offset(this.size.width * 0.42f, this.size.height * 0.42f)
        drawCircle(color = tint, radius = r, center = c, style = Stroke(width = stroke))
        drawLine(
            color = tint,
            start = Offset(c.x + r * 0.72f, c.y + r * 0.72f),
            end = Offset(this.size.width * 0.86f, this.size.height * 0.86f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

/** Opal-style header: wordmark top-left, profile button top-right. */
@Composable
private fun Header(width: Dp, height: Dp, onProfile: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = width * 0.065f,
                end = width * 0.065f,
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                    height * 0.012f,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Koma",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Icon(
            painter = painterResource(R.drawable.ic_profile),
            contentDescription = "Profile",
            tint = KomaColors.Cream,
            modifier = Modifier
                .size(width * 0.088f)
                .clickable { onProfile() },
        )
    }
}

/** Home clock styles: new ones go at the end of this list. */
private val HomeClockLabels = listOf("Pocket watch", "Armillary", "Dragonfly")

/** Home — one selected clock style at the centre, picked with the top buttons. */
@Composable
private fun HomePage() {
    val time by rememberCurrentHandAngles()
    var selectedClock by rememberSaveable { mutableStateOf(0) }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
            ),
    ) {
        val width = komaDesignWidth(maxWidth, maxHeight)
        val watchWidth = minOf(maxWidth * 0.72f, maxHeight * 0.55f)
        val globeSize = minOf(maxWidth * 0.89f, maxHeight * 0.80f)
        val buttonsTop = maxHeight * 0.012f + width * 0.12f
        val buttonGap = maxWidth * 0.03f
        val buttonPadH = width * 0.055f
        val buttonPadV = maxHeight * 0.012f
        val buttonBorder = width * 0.0028f
        val buttonFont = with(LocalDensity.current) { (width * 0.038f).toSp() }

        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            when (selectedClock) {
                0 -> MetallicPocketWatch(
                    handAngles = { time },
                    watchWidth = watchWidth,
                )
                1 -> ArmillaryHourglass(globeSize = globeSize)
                else -> DragonflyPocketWatch(watchWidth = watchWidth)
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = buttonsTop),
            horizontalArrangement = Arrangement.spacedBy(buttonGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeClockLabels.forEachIndexed { index, label ->
                val selected = selectedClock == index
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            if (selected) KomaColors.Sage.copy(alpha = 0.16f)
                            else KomaColors.Card.copy(alpha = 0.70f),
                        )
                        .border(
                            width = buttonBorder,
                            color = if (selected) KomaColors.Sage else KomaColors.Line,
                            shape = RoundedCornerShape(50),
                        )
                        .clickable { selectedClock = index }
                        .padding(
                            horizontal = buttonPadH,
                            vertical = buttonPadV,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        color = if (selected) KomaColors.Sage else KomaColors.Muted,
                        fontFamily = CalSansFamily,
                        fontSize = buttonFont,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * The page under the tab capsule. Placeholder for now — the tab's title sits
 * top-left (Home has the wordmark header), so only the placeholder is centred.
 */
@Composable
private fun TabPage(width: Dp) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "Nothing here yet",
            color = KomaColors.Muted,
            fontFamily = CalSansFamily,
            fontSize = (width.value * 0.042f).sp,
        )
    }
}
