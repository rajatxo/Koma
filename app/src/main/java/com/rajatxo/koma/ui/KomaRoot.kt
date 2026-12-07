package com.rajatxo.koma.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.rajatxo.koma.ui.screens.HomeScreen
import com.rajatxo.koma.ui.screens.PermissionScreen

@Composable
fun KomaRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("koma_prefs", Context.MODE_PRIVATE) }
    var onboardingComplete by remember {
        mutableStateOf(prefs.getBoolean("onboarding_complete", false))
    }

    if (onboardingComplete) {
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
