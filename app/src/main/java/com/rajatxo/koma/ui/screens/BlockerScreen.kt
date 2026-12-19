package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

/**
 * Blocker tab page. The "Blocker" title top-left and bottom nav are owned by HomeScreen.
 * The chained glass-orb visual replaces this placeholder body.
 */
@Composable
fun BlockerScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = komaDesignWidth(maxWidth, maxHeight)
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Nothing here yet",
                color = KomaColors.Muted,
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.042f).sp,
            )
        }
    }
}
