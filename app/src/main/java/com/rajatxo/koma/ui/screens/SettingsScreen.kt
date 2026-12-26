package com.rajatxo.koma.ui.screens

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rajatxo.koma.R
import com.rajatxo.koma.service.KomaAccessibilityService
import com.rajatxo.koma.service.KomaNotificationListenerService
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors

internal const val SettingsPrefs = "koma_prefs"
internal const val ReduceMotionKey = "reduce_motion"

/**
 * Settings page, opened from the gear on Profile. Back returns to Profile.
 * Permissions & access mirrors every special access Koma needs, so anything skipped during
 * onboarding can be granted here. Reduce motion keeps the Focus entry move and full-screen
 * transition, but freezes the idle fog drift, chain sway and dust so the page stops redrawing
 * between ticks.
 */
@Composable
fun SettingsScreen(onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val prefs = remember { context.getSharedPreferences(SettingsPrefs, Context.MODE_PRIVATE) }
    var reduceMotion by remember { mutableStateOf(prefs.getBoolean(ReduceMotionKey, false)) }

    var overlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var accessibility by remember { mutableStateOf(accessibilityAllowed(context)) }
    var usage by remember { mutableStateOf(usageAllowed(context)) }
    var notifications by remember { mutableStateOf(notificationsAllowed(context)) }
    var notificationAccess by remember { mutableStateOf(notificationAccessAllowed(context)) }
    var battery by remember { mutableStateOf(batteryUnrestricted(context)) }
    var privateDns by remember { mutableStateOf(privateDnsHost(context)) }

    val askNotifications = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notifications = notificationsAllowed(context)
        if (!granted) openNotificationSettings(context)
    }

    fun refreshPermissions() {
        overlay = Settings.canDrawOverlays(context)
        accessibility = accessibilityAllowed(context)
        usage = usageAllowed(context)
        notifications = notificationsAllowed(context)
        notificationAccess = notificationAccessAllowed(context)
        battery = batteryUnrestricted(context)
        privateDns = privateDnsHost(context)
    }

    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshPermissions()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    fun openNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notifications &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings(context)
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(KomaColors.Canvas),
    ) {
        val h = maxHeight
        val w = komaDesignWidth(maxWidth, h)
        val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + h * 0.012f
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + h * 0.012f
        val dnsHost = privateDns

        Column(
            Modifier
                .fillMaxSize()
                .padding(start = w * 0.065f, end = w * 0.065f, top = top, bottom = bottom)
                .verticalScroll(rememberScrollState()),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_back),
                contentDescription = "Back",
                tint = KomaColors.Cream,
                modifier = Modifier
                    .size(w * 0.088f)
                    .clip(CircleShape)
                    .clickable { onClose() },
            )
            Spacer(Modifier.height(h * 0.03f))
            Text(
                text = "Settings",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = (w.value * 0.085f).sp,
                fontWeight = FontWeight.SemiBold,
            )

            Spacer(Modifier.height(h * 0.035f))
            SectionLabel(w, "Permissions & access")
            Spacer(Modifier.height(w * 0.025f))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(w * 0.05f))
                    .background(KomaColors.Card),
            ) {
                PermissionRow(
                    w, R.drawable.ic_timer, "Usage access",
                    "Reads screen time and app usage on this phone.", usage,
                ) { openUsageSettings(context) }
                PermissionDivider(w)
                PermissionRow(
                    w, R.drawable.ic_bell, "Notifications",
                    "Shows the timer countdown and reminders.", notifications,
                ) { openNotifications() }
                PermissionDivider(w)
                PermissionRow(
                    w, R.drawable.ic_blocker, "Notification access",
                    "Lets Koma mute selected app alerts.", notificationAccess,
                ) { openNotificationAccessSettings(context) }
                PermissionDivider(w)
                PermissionRow(
                    w, R.drawable.ic_accessibility, "Accessibility",
                    "Lets Koma see which app opens and block sites.", accessibility,
                ) { openAccessibilitySettings(context) }
                PermissionDivider(w)
                PermissionRow(
                    w, R.drawable.ic_overlay, "Display over other apps",
                    "Shows Koma's pause screen over blocked apps.", overlay,
                ) { openOverlaySettings(context) }
                PermissionDivider(w)
                PermissionRow(
                    w, R.drawable.ic_battery, "Ignore battery optimisation",
                    "Keeps blocking and timers running in the background.", battery,
                ) { requestIgnoreBattery(context) }
                PermissionDivider(w)
                PermissionRow(
                    w, R.drawable.ic_blocker, "Private DNS",
                    if (dnsHost != null) "On · $dnsHost" else "Open system settings to turn on",
                    dnsHost != null, offLabel = "Open",
                ) { openPrivateDnsSettings(context) }
            }

            Spacer(Modifier.height(h * 0.035f))
            SectionLabel(w, "General")
            Spacer(Modifier.height(w * 0.025f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(w * 0.05f))
                    .background(KomaColors.Card)
                    .padding(horizontal = w * 0.05f, vertical = w * 0.042f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Reduce motion",
                        color = KomaColors.Cream,
                        fontFamily = CalSansFamily,
                        fontSize = (w.value * 0.05f).sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(w * 0.012f))
                    Text(
                        text = "Stops fog, chains and dust drifting on Focus to save battery. " +
                            "The opening and full-screen transitions still play.",
                        color = KomaColors.Muted,
                        fontFamily = CalSansFamily,
                        fontSize = (w.value * 0.036f).sp,
                    )
                }
                Spacer(Modifier.size(w * 0.03f))
                Switch(
                    checked = reduceMotion,
                    onCheckedChange = {
                        reduceMotion = it
                        prefs.edit().putBoolean(ReduceMotionKey, it).apply()
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = KomaColors.Ink,
                        checkedTrackColor = KomaColors.Sage,
                        checkedBorderColor = KomaColors.Sage,
                        uncheckedThumbColor = KomaColors.Muted,
                        uncheckedTrackColor = KomaColors.CardRaised,
                        uncheckedBorderColor = KomaColors.Line,
                    ),
                )
            }
            Spacer(Modifier.height(h * 0.03f))
        }
    }
}

@Composable
private fun SectionLabel(w: Dp, text: String) {
    Text(
        text = text,
        color = KomaColors.Muted,
        fontFamily = CalSansFamily,
        fontSize = (w.value * 0.04f).sp,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun PermissionRow(
    w: Dp,
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    granted: Boolean,
    offLabel: String = "Allow",
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = w * 0.045f, vertical = w * 0.035f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = if (granted) KomaColors.Sage else KomaColors.Cream,
            modifier = Modifier.size(w * 0.06f),
        )
        Spacer(Modifier.size(w * 0.04f))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = (w.value * 0.044f).sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = (w.value * 0.054f).sp,
            )
            Spacer(Modifier.height(w * 0.008f))
            Text(
                text = subtitle,
                color = KomaColors.Muted,
                fontFamily = CalSansFamily,
                fontSize = (w.value * 0.034f).sp,
                lineHeight = (w.value * 0.044f).sp,
            )
        }
        Spacer(Modifier.size(w * 0.03f))
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(w * 0.025f))
                .background(if (granted) KomaColors.Sage.copy(alpha = 0.16f) else KomaColors.CardRaised)
                .padding(horizontal = w * 0.03f, vertical = w * 0.018f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (granted) {
                Icon(
                    painter = painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = KomaColors.Sage,
                    modifier = Modifier.size(w * 0.032f),
                )
                Spacer(Modifier.size(w * 0.01f))
            }
            Text(
                text = if (granted) "On" else offLabel,
                color = if (granted) KomaColors.Sage else KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = (w.value * 0.032f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun PermissionDivider(w: Dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = w * 0.145f, end = w * 0.045f)
            .height(w * 0.0025f)
            .background(KomaColors.Line),
    )
}

private fun notificationsAllowed(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

private fun batteryUnrestricted(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(context.packageName)

private fun accessibilityAllowed(context: Context): Boolean = runCatching {
    val enabled = Settings.Secure.getString(
        context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ).orEmpty()
    val ours = ComponentName(context, KomaAccessibilityService::class.java)
    enabled.split(':').mapNotNull(ComponentName::unflattenFromString).any { it == ours }
}.getOrDefault(false)

private fun notificationAccessAllowed(context: Context): Boolean = runCatching {
    val enabled = Settings.Secure.getString(
        context.contentResolver, "enabled_notification_listeners",
    ).orEmpty()
    val ours = ComponentName(context, KomaNotificationListenerService::class.java)
    enabled.split(':').mapNotNull(ComponentName::unflattenFromString).any { it == ours }
}.getOrDefault(false)

private fun usageAllowed(context: Context): Boolean = runCatching {
    val ops = context.getSystemService(AppOpsManager::class.java)
    val uid = android.os.Process.myUid()
    val op = AppOpsManager.OPSTR_GET_USAGE_STATS
    @Suppress("DEPRECATION")
    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ops.unsafeCheckOpNoThrow(op, uid, context.packageName)
    } else {
        ops.checkOpNoThrow(op, uid, context.packageName)
    }
    mode == AppOpsManager.MODE_ALLOWED || (
        mode == AppOpsManager.MODE_DEFAULT &&
            context.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
            PackageManager.PERMISSION_GRANTED
        )
}.getOrDefault(false)

private fun privateDnsHost(context: Context): String? = runCatching {
    val resolver = context.contentResolver
    val mode = Settings.Global.getString(resolver, "private_dns_mode")
    if (mode == "hostname") {
        Settings.Global.getString(resolver, "private_dns_specifier")?.takeIf { it.isNotBlank() }
    } else {
        null
    }
}.getOrNull()

private fun openOverlaySettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}"),
    )
    runCatching { context.startActivity(intent) }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
        }
    }
}

/** The direct request dialog; some ROMs only accept the battery-optimisation list. */
private fun requestIgnoreBattery(context: Context) {
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}"),
            )
        )
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }
}

private fun openUsageSettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
}

private fun openAccessibilitySettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
}

private fun openNotificationAccessSettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
}

private fun openNotificationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        )
    }
}

private fun openPrivateDnsSettings(context: Context) {
    // Hidden Settings action; some ROMs have no direct screen, so fall back to wireless settings.
    runCatching {
        context.startActivity(Intent("android.settings.PRIVATE_DNS_SETTINGS"))
    }.onFailure {
        runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }
    }
}
