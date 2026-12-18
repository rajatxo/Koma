package com.rajatxo.koma.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.rajatxo.koma.data.KomaAccountStore
import com.rajatxo.koma.ui.screens.HomeScreen
import com.rajatxo.koma.ui.screens.OnboardingScreen
import com.rajatxo.koma.ui.screens.SplashScreen

@Composable
fun KomaRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE) }

    // Once the flow is done, every launch starts at Home.
    var onboardingComplete by remember {
        mutableStateOf(prefs.getBoolean("onboarding_complete", false))
    }

    // First install goes straight to onboarding. Once that is done, every launch starts with
    // the splash while the page behind it warms.
    var splashDone by remember { mutableStateOf(!onboardingComplete) }

    // App-wide display density scale (Settings > Display density).
    var densityScale by remember { mutableStateOf(prefs.getFloat("density_scale", 1f)) }
    val baseDensity = LocalDensity.current

    CompositionLocalProvider(
        LocalDensity provides Density(baseDensity.density * densityScale, baseDensity.fontScale),
    ) {
    PhoneStage {
        if (onboardingComplete) {
            HomeScreen(
                densityScale = densityScale,
                onDensity = { scale ->
                    densityScale = scale
                    prefs.edit().putFloat("density_scale", scale).apply()
                },
            )
        } else {
            OnboardingScreen(
                onComplete = {
                    prefs.edit().putBoolean("onboarding_complete", true).apply()
                    onboardingComplete = true
                },
                onGoogleIdToken = { token -> KomaAccountStore.signInWithGoogle(context, token) },
                onEmailAuth = { _, _, _ ->
                    Result.failure(
                        IllegalStateException("Email accounts aren't live yet — use Google for now.")
                    )
                },
                onProfile = { profile ->
                    prefs.edit()
                        .putString("profile_name", profile.name)
                        .putString("profile_goal", profile.goal)
                        .putInt("profile_age", profile.age)
                        .putString("profile_role", profile.role)
                        .putString("profile_screen_time", profile.screenTimeLabel)
                        .putFloat("profile_screen_hours", profile.screenTimeHours)
                        .apply()
                },
            )
        }

        if (!splashDone) SplashScreen(onDone = { splashDone = true })
    }
    }
}
