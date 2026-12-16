package com.rajatxo.koma.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.KomaColors

/**
 * Profile page, opened from the avatar in Home's top-right corner.
 * Clean frame for now: back top-left, settings top-right; the body is Claude's to fill.
 */
@Composable
fun ProfileScreen(onClose: () -> Unit, onSettings: () -> Unit) {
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
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = "Settings",
                    tint = KomaColors.Cream,
                    modifier = Modifier
                        .size(icon)
                        .clip(CircleShape)
                        .clickable { onSettings() },
                )
            }
            // Body: Claude builds the profile UI here.
        }
    }
}
