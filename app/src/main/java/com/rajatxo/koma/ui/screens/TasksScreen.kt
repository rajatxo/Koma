package com.rajatxo.koma.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

/**
 * Second tab — Task and reminders.
 *
 * Rendered under the HomeScreen title and above the bottom tab capsule.
 * Use BoxWithConstraints and size everything from maxWidth/maxHeight; include
 * statusBarsPadding at the top and navigationBarsPadding at the bottom.
 */
@Composable
fun TasksScreen(width: Dp) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "Nothing here yet",
            color = KomaColors.Muted,
            fontFamily = CalSansFamily,
            fontSize = (width.value * 0.042f).sp,
        )
    }
}
