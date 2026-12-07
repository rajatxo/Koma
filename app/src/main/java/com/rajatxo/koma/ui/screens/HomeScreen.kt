package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.foundation.KomaTab
import com.rajatxo.koma.ui.foundation.KomaTabCapsule
import com.rajatxo.koma.ui.theme.KomaColors

/**
 * Home — a pure-black canvas with the Koma wordmark top-left and a profile
 * button top-right, exactly where Opal puts them. The white tab capsule sits
 * at the bottom.
 */
@Composable
fun HomeScreen() {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas),
    ) {
        val width = maxWidth
        val height = maxHeight
        var activeTab by remember { mutableStateOf(KomaTab.Home) }

        Header(width = width, height = height)

        // White nav capsule, centred at the bottom, nav inset owned here.
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(
                    bottom = WindowInsets.navigationBars
                        .asPaddingValues()
                        .calculateBottomPadding() + height * 0.012f,
                ),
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
}

/** Opal-style header: wordmark top-left, profile button top-right. */
@Composable
private fun Header(width: Dp, height: Dp) {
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
            fontSize = with(LocalDensity.current) { (width * 0.085f).toSp() },
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Icon(
            painter = painterResource(R.drawable.ic_profile),
            contentDescription = "Profile",
            tint = KomaColors.Cream,
            modifier = Modifier.size(width * 0.088f),
        )
    }
}
