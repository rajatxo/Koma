package com.rajatxo.koma.ui.screens

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.theme.KomaColors

/*
 * Temporary plain splash: the app mark centred on solid black for 0.8 s, no animation.
 * The page behind is already composing while it holds.
 */

private const val SplashMillis = 800L
private const val MarkSize = 0.30f   // mark width, fraction of the shorter screen side

@Composable
fun SplashScreen(onDone: () -> Unit) {
    val finish by rememberUpdatedState(onDone)
    // Main-looper timer instead of a composition coroutine, so dismissal can't stall with frames.
    DisposableEffect(Unit) {
        val handler = Handler(Looper.getMainLooper())
        val runnable = Runnable { finish() }
        handler.postDelayed(runnable, SplashMillis)
        onDispose { handler.removeCallbacks(runnable) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas)
            // the page behind is alive, but nothing should answer a touch until it shows
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { finish() },
        contentAlignment = Alignment.Center,
    ) {
        val shortSide = minOf(maxWidth, maxHeight)
        Image(
            painter = painterResource(R.drawable.koma_mark),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(shortSide * MarkSize),
        )
    }
}
