package com.rajatxo.koma.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.rajatxo.koma.data.KomaAccountStore
import com.rajatxo.koma.ui.screens.HomeScreen
import com.rajatxo.koma.ui.screens.OnboardingScreen

/**
 * shortcut: while the inside of the app is being built, this opens straight
 * into Home and skips the onboarding. Set it to false to see the intro again.
 */
private const val START_INSIDE = true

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

    var onboardingComplete by remember {
        mutableStateOf(prefs.getBoolean("onboarding_complete", false))
    }
    var introDone by remember {
        mutableStateOf(prefs.getLong("intro_seen", -1L) == versionCode)
    }

    if (START_INSIDE || (onboardingComplete && introDone)) {
        HomeScreen()
    } else {
        OnboardingScreen(
            onComplete = {
                prefs.edit()
                    .putBoolean("onboarding_complete", true)
                    .putLong("intro_seen", versionCode)
                    .apply()
                onboardingComplete = true
                introDone = true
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
}
