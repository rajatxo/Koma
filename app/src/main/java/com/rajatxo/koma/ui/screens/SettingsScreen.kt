package com.rajatxo.koma.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

private val DensityOptions = listOf(
    "Default" to 1f,
    "Compact" to 0.85f,
    "Very compact" to 0.75f,
    "Ultra compact" to 0.55f,
    "Large" to 1.25f,
    "Extra large" to 1.5f,
)

/** Settings page, opened from the gear on Profile. */
@Composable
fun SettingsScreen(
    densityScale: Float,
    onDensity: (Float) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas),
    ) {
        val width = maxWidth
        val height = maxHeight
        val icon = width * 0.088f
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + height * 0.012f
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + height * 0.012f
        Column(
            Modifier
                .fillMaxSize()
                .padding(start = width * 0.065f, end = width * 0.065f, top = top, bottom = bottom),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_back),
                    contentDescription = "Back",
                    tint = KomaColors.Cream,
                    modifier = Modifier
                        .size(icon)
                        .clip(CircleShape)
                        .clickable { onClose() },
                )
                Text(
                    text = "Settings",
                    color = KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontSize = (width.value * 0.085f).sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(Modifier.size(icon))
            }
            Spacer(Modifier.height(height * 0.055f))
            Text(
                text = "Display density",
                color = KomaColors.Muted,
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.045f).sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(height * 0.018f))
            DensityOptions.forEach { (label, value) ->
                val selected = kotlin.math.abs(densityScale - value) < 0.001f
                Text(
                    text = label,
                    color = if (selected) Color.Black else KomaColors.Cream,
                    fontFamily = CalSansFamily,
                    fontSize = (width.value * 0.052f).sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = height * 0.006f)
                        .clip(CircleShape)
                        .background(if (selected) KomaColors.Cream else Color.Transparent)
                        .clickable { onDensity(value) }
                        .padding(horizontal = width * 0.045f, vertical = height * 0.017f),
                )
            }
            Spacer(Modifier.height(height * 0.012f))
            Text(
                text = "Compact fits more on screen. Large is easier to tap.",
                color = KomaColors.Muted,
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.038f).sp,
            )
        }
    }
}
