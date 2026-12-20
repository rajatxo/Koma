package com.rajatxo.koma.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

import android.content.Context

internal const val SettingsPrefs = "koma_prefs"
internal const val ReduceMotionKey = "reduce_motion"
internal const val LiquidGlassKey = "liquid_glass"

/**
 * Settings page, opened from the gear on Profile. Back returns to Profile.
 * Reduce motion keeps the Focus entry move and full-screen transition, but freezes the
 * idle fog drift, chain sway and dust so the page stops redrawing between ticks.
 */
@Composable
fun SettingsScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(SettingsPrefs, Context.MODE_PRIVATE) }
    var reduceMotion by remember { mutableStateOf(prefs.getBoolean(ReduceMotionKey, false)) }
    var liquidGlass by remember { mutableStateOf(prefs.getBoolean(LiquidGlassKey, false)) }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas),
    ) {
        val h = maxHeight
        val w = komaDesignWidth(maxWidth, h)
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + h * 0.012f
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + h * 0.012f

        Column(
            Modifier
                .fillMaxSize()
                .padding(start = w * 0.065f, end = w * 0.065f, top = top, bottom = bottom),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = "Back",
                tint = KomaColors.Cream,
                modifier = Modifier
                    .size(w * 0.088f)
                    .clip(CircleShape)
                    .clickable { onClose() },
            )
            Spacer(Modifier.height(h * 0.035f))
            Text(
                text = "Settings",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = (w.value * 0.085f).sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(h * 0.05f))
            SettingRow(
                width = w,
                title = "Reduce motion",
                description = "Stops fog, chains and dust drifting on Focus to save battery. " +
                    "The opening and full-screen transitions still play.",
                checked = reduceMotion,
                onCheckedChange = {
                    reduceMotion = it
                    prefs.edit().putBoolean(ReduceMotionKey, it).apply()
                },
            )
            Spacer(Modifier.height(w * 0.035f))
            SettingRow(
                width = w,
                title = "Liquid glass",
                description = "Apple-style liquid glass on the Focus menu card. " +
                    "Needs Android 12+; older phones keep the plain dark glass.",
                checked = liquidGlass,
                onCheckedChange = {
                    liquidGlass = it
                    prefs.edit().putBoolean(LiquidGlassKey, it).apply()
                },
            )
        }
    }
}

@Composable
private fun SettingRow(
    width: Dp,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(width * 0.05f))
            .background(KomaColors.Card)
            .padding(horizontal = width * 0.05f, vertical = width * 0.042f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.05f).sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(width * 0.012f))
            Text(
                text = description,
                color = KomaColors.Muted,
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.036f).sp,
            )
        }
        Spacer(Modifier.size(width * 0.03f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = KomaColors.Ink,
                checkedTrackColor = KomaColors.Sage,
                checkedBorderColor = KomaColors.Sage,
                uncheckedThumbColor = KomaColors.Muted,
                uncheckedTrackColor = KomaColors.CardRaised,
                uncheckedBorderColor = KomaColors.Line,
            ),
        )
    }
}
