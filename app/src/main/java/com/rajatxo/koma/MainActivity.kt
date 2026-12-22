package com.rajatxo.koma

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.rajatxo.koma.ui.KomaRoot
import com.rajatxo.koma.service.FocusService
import com.rajatxo.koma.ui.screens.warmChains
import com.rajatxo.koma.ui.screens.warmDetoxGroups
import com.rajatxo.koma.ui.screens.watchRadius
import com.rajatxo.koma.ui.theme.KomaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Edge-to-edge; every screen applies the status and navigation insets.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        // Heaviest artwork in the app; build it now so the Timer intro is instant.
        warmChains(watchRadius(resources.displayMetrics.widthPixels.toFloat()), cacheDir)
        warmDetoxGroups(this)
        FocusService.prepare(this)

        // A run that was still going when the app died keeps its countdown in the shade.
        if (FocusService.loadRun(this) != null) FocusService.start(this)

        setContent {
            KomaTheme {
                KomaRoot()
            }
        }
    }
}
