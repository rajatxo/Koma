package com.rajatxo.koma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rajatxo.koma.ui.KomaRoot
import com.rajatxo.koma.service.FocusService
import com.rajatxo.koma.ui.screens.warmChains
import com.rajatxo.koma.ui.screens.warmDetoxCardLight
import com.rajatxo.koma.ui.screens.warmDetoxGroups
import com.rajatxo.koma.ui.screens.warmTimerBackground
import com.rajatxo.koma.ui.screens.watchRadius
import com.rajatxo.koma.ui.theme.KomaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Edge-to-edge; every screen applies the status and navigation insets.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        // Heaviest artwork in the app; build it now so the Timer intro is instant.
        val display = resources.displayMetrics
        warmChains(watchRadius(display.widthPixels.toFloat()), cacheDir)
        warmDetoxGroups(this)
        FocusService.prepare(this)

        // Everything else the tabs need, built while the splash is on screen.
        CoroutineScope(Dispatchers.Default).launch {
            warmTimerBackground()
            val wDp = display.widthPixels / display.density
            val hDp = display.heightPixels / display.density
            val landscape = wDp >= 600f && wDp > hDp * 1.2f
            val designW = if (landscape) {
                minOf(wDp * 0.52f, hDp * 0.86f)
            } else {
                minOf(wDp, hDp * 0.60f)
            }
            val designWpx = designW * display.density
            val groupW = (designWpx * 0.41f * 0.93f).roundToInt()
            val customW = (designWpx * 0.41f).roundToInt()
            warmDetoxCardLight(groupW, (groupW / 1.02f).roundToInt())
            warmDetoxCardLight(customW, (customW / 1.02f).roundToInt())
        }

        // A run that was still going when the app died keeps its countdown in the shade.
        if (FocusService.loadRun(this) != null) FocusService.start(this)

        setContent {
            KomaTheme {
                KomaRoot()
            }
        }
    }
}
