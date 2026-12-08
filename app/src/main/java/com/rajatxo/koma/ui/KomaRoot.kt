package com.rajatxo.koma.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.rajatxo.koma.ui.screens.HomeScreen
import com.rajatxo.koma.ui.screens.IntroScreen
import com.rajatxo.koma.ui.screens.PermissionScreen

@Composable
fun KomaRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE) }

    // shortcut: the intro replays on every build (keyed on versionCode, not a
    // one-time flag) so it stays visible while it is being designed. Switch to
    // a plain boolean once the flow is signed off.
    @Suppress("DEPRECATION")
    val versionCode = remember {
        context.packageManager.getPackageInfo(context.packageName, 0).longVersionCode
    }
    var introDone by remember {
        mutableStateOf(prefs.getLong("intro_seen", -1L) == versionCode)
    }
    var onboardingComplete by remember {
        mutableStateOf(prefs.getBoolean("onboarding_complete", false))
    }

    if (!introDone) {
        IntroScreen(
            onFinished = {
                prefs.edit().putLong("intro_seen", versionCode).apply()
                introDone = true
            },
        )
    } else if (onboardingComplete) {
        HomeScreen()
    } else {
        PermissionScreen(
            onComplete = {
                prefs.edit().putBoolean("onboarding_complete", true).apply()
                onboardingComplete = true
            },
        )
    }
}
