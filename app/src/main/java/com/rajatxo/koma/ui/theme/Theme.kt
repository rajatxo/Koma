package com.rajatxo.koma.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle

import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.rajatxo.koma.R

/**
 * Koma — a ginkgo-leaf palette. Warm cream type on near-black, one quiet sage
 * accent, a little ginkgo gold when something is complete.
 */
object KomaColors {
    val Ink = Color(0xFF060706)

    /** Home canvas — pure black, like Opal's cave. */
    val Canvas = Color(0xFF000000)
    val Card = Color(0xFF0E100E)
    val CardRaised = Color(0xFF141814)
    val Line = Color(0xFF1E241E)
    val Cream = Color(0xFFF4F1E8)
    val Muted = Color(0xFF8B9086)
    val Sage = Color(0xFFA9C7A4)
    val Gold = Color(0xFFD9BC7A)
}

/** Cal Sans, bundled in res/font/cal_sans_semibold.ttf. App font everywhere. */
val CalSansFamily = FontFamily(
    Font(R.font.cal_sans_semibold, FontWeight.Normal),
    Font(R.font.cal_sans_semibold, FontWeight.SemiBold),
    Font(R.font.cal_sans_semibold, FontWeight.Medium),
    Font(R.font.cal_sans_semibold, FontWeight.Bold),
)

/** Poppins, bundled in res/font/poppins_*.ttf. Detox card labels. */
val PoppinsFamily = FontFamily(
    Font(R.font.poppins_regular, FontWeight.Normal),
    Font(R.font.poppins_medium, FontWeight.Medium),
    Font(R.font.poppins_medium, FontWeight.SemiBold),
    Font(R.font.poppins_medium, FontWeight.Bold),
)

/** Cakra, bundled in res/font/cakra_normal.otf (SIL OFL 1.1). Splash wordmark. */
val CakraFamily = FontFamily(
    Font(R.font.cakra_normal, FontWeight.Normal),
    Font(R.font.cakra_normal, FontWeight.Medium),
    Font(R.font.cakra_normal, FontWeight.SemiBold),
    Font(R.font.cakra_normal, FontWeight.Bold),
)

private val KomaScheme = darkColorScheme(
    primary = KomaColors.Sage,
    onPrimary = KomaColors.Ink,
    background = KomaColors.Ink,
    onBackground = KomaColors.Cream,
    surface = KomaColors.Card,
    onSurface = KomaColors.Cream,
)

@Composable
fun KomaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KomaScheme,
        content = {
            CompositionLocalProvider(
                LocalTextStyle provides TextStyle(fontFamily = CalSansFamily),
            ) { content() }
        },
    )
}
