package com.rajatxo.koma.ui.screens

import android.Manifest
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Patterns
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.rajatxo.koma.R
import com.rajatxo.koma.service.KomaAccessibilityService
import com.rajatxo.koma.ui.components.HoldButton
import com.rajatxo.koma.ui.components.LocalRevealSpeed
import com.rajatxo.koma.ui.components.RevealText
import com.rajatxo.koma.ui.components.glowBackground
import com.rajatxo.koma.ui.components.revealMs
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.ceil
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The whole first-run flow lives in this one file: intro → sign-in → setup
 * questions → good news → apps → how it works → summary → access → seal.
 * [OnboardingScreen] is the only entry point the rest of the app knows about.
 *
 * Auth is handed back through callbacks, so this file stays UI-only:
 *  - [onGoogleIdToken]  receives the Google ID token from the system account picker.
 *  - [onEmailAuth]      receives the email + password from the email page
 *                       (createAccount = true when the person is signing up).
 *  - [onGuest]          fires when the person continues without an account.
 *  - [onProfile]        receives the answers from the setup questions
 *                       (name, goal, age, what fills their days, screen time).
 * Returning Result.success moves on to the setup page; a failure shows its
 * message on the page.
 */
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    onGoogleIdToken: suspend (idToken: String) -> Result<Unit> = { Result.success(Unit) },
    onEmailAuth: suspend (email: String, password: String, createAccount: Boolean) -> Result<Unit> =
        { _, _, _ -> Result.success(Unit) },
    onGuest: () -> Unit = {},
    onProfile: (OnboardingProfile) -> Unit = {},
) {
    // 0 sign-in, 1 questions, 2 good news, 3 apps, 4 how it works, 5 summary, 6 access, 7 seal, 8 preview end
    var page by remember { mutableStateOf(0) }
    var profile by remember { mutableStateOf<OnboardingProfile?>(null) }
    // 1x unless the person picks another tempo in the back capsule.
    var speed by rememberSaveable { mutableStateOf(1f) }
    var speedOpen by rememberSaveable { mutableStateOf(false) }
    // The skip-intro path goes straight to the hold page, so its permissions page shows everything at once.
    var skipped by remember { mutableStateOf(false) }
    // Identifies this run of the app. A restored step from an earlier run (or an older
    // build with different step numbers) then starts the questions again instead of
    // dropping the person on a page they never reached.
    val session = remember { SystemClock.elapsedRealtimeNanos() }
    val removed = remember { mutableStateOf(listOf<String>()) }
    val context = LocalContext.current
    val saved = rememberSaveableStateHolder()
    var usageTick by remember { mutableStateOf(0) }
    val report by produceState<UsageReport?>(null, profile, usageTick) {
        value = withContext(Dispatchers.IO) { loadUsage(context) }
    }
    val homeApps by produceState(emptyList<AppUse>(), profile, usageTick) {
        value = withContext(Dispatchers.IO) { loadHomeApps(context) }
    }
    // Usage first, ranked by the last seven days. Before access is granted, the phone's
    // own launchable apps — nothing invented, and no name is ever privileged.
    val usageApps = report?.apps?.takeIf { it.isNotEmpty() } ?: homeApps
    val topApp = report?.apps?.takeIf { it.isNotEmpty() }
        ?.firstOrNull { it.pkg !in removed.value }

    // The tempo rides in the back capsule on every reveal page, and nowhere else.
    val speedControl = remember(speed, speedOpen) {
        SpeedControl(speed, speedOpen, { speed = it }, { speedOpen = it })
    }
    LaunchedEffect(page) { speedOpen = false }
    CompositionLocalProvider(
        LocalRevealSpeed provides speed,
        LocalSpeedControl provides if (page in 1..6 && page != 5) speedControl else null,
    ) {
        // Expanded tempo menu: a tap on anything that doesn't consume it folds it away.
        // Watching the final pass means real buttons (Continue, Skip, the options)
        // consume their taps first, so only incidental taps close the menu.
        val dismiss = if (speedOpen) {
            Modifier.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var consumed = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Final)
                        consumed = consumed || event.changes.any { it.isConsumed }
                        if (event.changes.none { it.pressed }) break
                    }
                    if (!consumed) speedOpen = false
                }
            }
        } else {
            Modifier
        }
        BoxWithConstraints(Modifier.fillMaxSize().then(dismiss)) {
            Crossfade(targetState = page, animationSpec = tween(400), label = "onboardingPage") { current ->
                saved.SaveableStateProvider(current) {
                    val p = profile
                    when {
                        current == 0 -> AuthFlow(onGoogleIdToken, onEmailAuth, onGuest, onFinished = { page = 1 })
                        current == 1 || p == null -> SetupPage(
                            session = session,
                            onBack = { page = 0 },
                            onFinished = { profile = it; skipped = false; onProfile(it); page = 2 },
                            onSkip = { profile = it; skipped = true; onProfile(it); page = 5 },
                            onUsageGranted = { usageTick++ },
                        )
                        current == 2 -> NewsPage(p, onBack = { page = 1 }, onNext = { page = 3 })
                        current == 3 -> AppsPage(
                            usageApps, removed.value, onRemove = { removed.value = removed.value + it },
                            onBack = { page = 2 }, onNext = { page = 4 }, onReload = { usageTick++ },
                        )
                        current == 4 -> HowPage(
                            homeApps, topApp,
                            onBack = { page = 3 }, onNext = { page = 5 },
                        )
                        current == 5 -> GoodNews(
                            p, onBack = { page = if (skipped) 1 else 4 }, onNext = { page = 6 },
                        )
                        current == 6 -> AccessPage(combined = skipped, onBack = { page = 5 }, onDone = { page = 7 })
                        current == 7 -> Box {
                            KomaSeal { if (PREVIEW_ONLY) page = 8 else onComplete() }
                            BoxWithConstraints(Modifier.fillMaxSize()) {
                                BackArrow(maxWidth, maxHeight, alpha = { 1f }, onClick = { page = 6 })
                            }
                        }
                        else -> PreviewEnd(onBack = { page = 6 }, onRestart = { (1..8).forEach { saved.removeState(it) }; profile = null; skipped = false; removed.value = emptyList(); page = 0 })
                    }
                }
            }
        }
    }
}

/** true while building onboarding: onComplete() is never called. Set false before release. */
private const val PREVIEW_ONLY = false

/**
 * The intro scene with the email page layered on top of it. The intro stays
 * composed underneath, so backing out of the email page returns to the sign-in
 * options exactly as they were — nothing replays.
 */
@Composable
private fun AuthFlow(
    onGoogleIdToken: suspend (String) -> Result<Unit>,
    onEmailAuth: suspend (String, String, Boolean) -> Result<Unit>,
    onGuest: () -> Unit,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    var emailOpen by remember { mutableStateOf(false) }
    var startAsNew by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        KomaIntro(
            onChoseMode = { startAsNew = it },
            onGoogle = {
                requestGoogleIdToken(context).fold(
                    onSuccess = { token ->
                        // token == null means the person closed the picker: stay put, show nothing.
                        if (token == null) Result.failure(IllegalStateException(""))
                        else onGoogleIdToken(token)
                    },
                    onFailure = {
                        Result.failure(IllegalStateException("Google sign-in isn't available right now."))
                    },
                )
            },
            onEmail = { emailOpen = true },
            onGuest = {
                onGuest()
                onFinished()
            },
            onFinished = onFinished,
        )

        AnimatedVisibility(
            visible = emailOpen,
            enter = fadeIn(tween(350)),
            exit = fadeOut(tween(250)),
        ) {
            EmailPage(
                startAsNew = startAsNew,
                onEmailAuth = onEmailAuth,
                onBack = { emailOpen = false },
                onFinished = onFinished,
            )
        }
    }
}



private fun notificationsAllowed(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

private fun batteryUnrestricted(context: Context): Boolean =
    context.getSystemService(PowerManager::class.java)
        .isIgnoringBatteryOptimizations(context.packageName)

/**
 * Reads the system setting itself, so enabling and then disabling the service is seen
 * the next time we look (the AccessibilityManager list can lag behind the toggle).
 */
private fun accessibilityEnabled(context: Context): Boolean = runCatching {
    val enabled = Settings.Secure.getString(
        context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ).orEmpty()
    val ours = ComponentName(context, KomaAccessibilityService::class.java)
    enabled.split(':').mapNotNull(ComponentName::unflattenFromString).any { it == ours }
}.getOrDefault(false)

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
        runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
    }
}



private val IntroDim = Color(0xFF8A8A8A)
private val IntroButton = Color(0xFF1E1E1E)

/** The weekly numbers on the apps page. */
private val WeekNumberColor = Color(0xFFB39AFF)
private val IntroError = Color(0xFFE5736B)

/** Current reveal tempo and whether its menu is open, or null where it isn't offered. */
private class SpeedControl(
    val speed: Float,
    val open: Boolean,
    val set: (Float) -> Unit,
    val setOpen: (Boolean) -> Unit,
)
private val LocalSpeedControl = compositionLocalOf<SpeedControl?> { null }

/** OAuth *Web application* client ID from Google Cloud Console (not the Android one). */
private const val GOOGLE_WEB_CLIENT_ID = "YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"

// ────────────────────────────────────────────────────────────────────────────
// Shared pieces
// ────────────────────────────────────────────────────────────────────────────

/**
 * Blur + fade + small rise, in and out. [visible] flips it; [delayMillis] only
 * delays the way in. Starts hidden, so the first composition plays the reveal.
 */
@Composable
private fun BlurInOut(
    visible: Boolean,
    modifier: Modifier = Modifier,
    delayMillis: Int = 0,
    durationIn: Int = 650,
    durationOut: Int = 380,
    maxBlur: Dp = 14.dp,
    rise: Dp = 14.dp,
    contentAlignment: Alignment = Alignment.Center,
    // false = the content is removed from composition while fully hidden. Invisible
    // views still catch taps and would block whatever sits underneath them.
    keepComposed: Boolean = true,
    content: @Composable () -> Unit,
) {
    val hidden = remember { Animatable(1f) } // 1 = fully blurred + transparent
    val present by remember { derivedStateOf { hidden.value < 1f } }
    LaunchedEffect(visible) {
        if (visible) {
            delay(delayMillis.toLong())
            hidden.animateTo(0f, tween(durationIn, easing = LinearOutSlowInEasing))
        } else {
            hidden.animateTo(1f, tween(durationOut, easing = FastOutLinearInEasing))
        }
    }
    Box(
        modifier = modifier.graphicsLayer {
            val h = hidden.value
            alpha = 1f - h
            translationY = rise.toPx() * h
            val radius = maxBlur.toPx() * h
            if (radius > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                renderEffect = BlurEffect(radius, radius, TileMode.Decal)
            } else {
                renderEffect = null
            }
        },
        contentAlignment = contentAlignment,
    ) {
        if (keepComposed || present) content()
    }
}

/** Round back button, top-left, in the same spot as Opal's. */
@Composable
private fun BackArrow(
    width: Dp,
    height: Dp,
    alpha: () -> Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val size = width * 0.12f
    val iconSize = width.value * 0.055f
    val label = width.value * 0.0495f // one notch under the icon
    // Same thickness as the old circle; on tempo pages it grows rightwards into a
    // two-half back + speed capsule, with equal-width tempo choices unfolding.
    val control = LocalSpeedControl.current
    Row(
        modifier = modifier
            .offset(x = width * 0.055f, y = height * 0.087f - size / 2)
            .graphicsLayer { this.alpha = alpha() }
            .height(size)
            .animateContentSize()
            .clip(CircleShape)
            .background(IntroButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(size)
                .fillMaxHeight()
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(iconSize.dp),
            )
        }
        if (control != null) {
            CapsuleDivider(size)
            if (control.open) {
                listOf(0.5f, 1f, 1.5f, 2f).forEachIndexed { index, option ->
                    if (index > 0) CapsuleDivider(size)
                    Box(
                        modifier = Modifier
                            .width(size * 1.15f)
                            .fillMaxHeight()
                            .clickable(role = Role.Button) {
                                control.set(option)
                                control.setOpen(false)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = speedLabel(option),
                            color = if (option == control.speed) AccentGradient.first() else Color.White,
                            fontFamily = CalSansFamily,
                            fontSize = label.sp,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .width(size)
                        .fillMaxHeight()
                        .clickable(role = Role.Button) { control.setOpen(true) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = speedLabel(control.speed),
                        color = Color.White,
                        fontFamily = CalSansFamily,
                        fontSize = label.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Thin vertical rule between capsule halves and between tempo choices. */
@Composable
private fun CapsuleDivider(size: Dp) {
    Box(
        Modifier
            .width(1.dp)
            .height(size * 0.55f)
            .background(Color.White.copy(alpha = 0.22f)),
    )
}

/**
 * Full-width pill: white when [primary], dark otherwise. [loading] swaps the icon
 * for a spinner; [dimmed] fades the whole pill (used while another option is busy).
 */
@Composable
private fun AuthPill(
    label: String,
    width: Dp,
    primary: Boolean,
    enabled: Boolean,
    loading: Boolean,
    dimmed: Boolean,
    onClick: () -> Unit,
    icon: (@Composable () -> Unit)? = null,
    heightFactor: Float = 0.139f,
    fontFactor: Float = 0.04f,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        label = "pillPress",
    )
    val pillAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.35f else 1f,
        animationSpec = tween(250),
        label = "pillAlpha",
    )
    val foreground = if (primary) Color.Black else Color.White

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(width * heightFactor)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                alpha = pillAlpha
            }
            .clip(CircleShape)
            .background(if (primary) Color.White else IntroButton)
            .clickable(
                enabled = enabled && !loading,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = {
                    view.buzz(Haptic.Soft)
                    onClick()
                },
            ),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading || icon != null) {
            Box(modifier = Modifier.size(width * 0.05f), contentAlignment = Alignment.Center) {
                if (loading) {
                    CircularProgressIndicator(
                        color = foreground,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(width * 0.044f),
                    )
                } else {
                    icon?.invoke()
                }
            }
            Spacer(Modifier.width(width * 0.025f))
        }
        Text(
            text = label,
            color = foreground,
            fontFamily = CalSansFamily,
            fontSize = (width.value * fontFactor).sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────
// Email page
// ────────────────────────────────────────────────────────────────────────────

/**
 * The real email sign-in / sign-up page. Which one it opens as depends on which
 * answer was tapped ("I'm new" -> create account); a link at the bottom flips it.
 */
@Composable
private fun EmailPage(
    startAsNew: Boolean,
    onEmailAuth: suspend (String, String, Boolean) -> Result<Unit>,
    onBack: () -> Unit,
    onFinished: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current

    var createAccount by remember { mutableStateOf(startAsNew) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val valid = Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() && password.length >= 6

    fun submit() {
        if (!valid || loading) return
        focus.clearFocus()
        loading = true
        error = null
        scope.launch {
            onEmailAuth(email.trim(), password, createAccount)
                .onSuccess { onFinished() }
                .onFailure { error = it.message ?: "Something went wrong. Try again." }
            loading = false
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .glowBackground()
            // Swallows taps so nothing underneath fires; tapping empty space drops the keyboard.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focus.clearFocus() },
    ) {
        val width = maxWidth
        val height = maxHeight

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = width * 0.067f)
                .padding(top = height * 0.21f, bottom = height * 0.04f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            key(createAccount) {
                RevealText(
                    text = if (createAccount) "Create your account." else "Welcome back.",
                    fontSize = (width.value * 0.07f).sp,
                    delayMillis = 100,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(width * 0.02f))

            RevealText(
                text = if (createAccount) {
                    "Use an email and a password you'll remember."
                } else {
                    "Sign in with your email and password."
                },
                color = IntroDim,
                fontSize = (width.value * 0.036f).sp,
                fontWeight = FontWeight.Normal,
                fontFamily = null,
                delayMillis = 600,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(height * 0.04f))

            BlurInOut(visible = true, delayMillis = 750, modifier = Modifier.fillMaxWidth()) {
                AuthField(
                    value = email,
                    onValueChange = { email = it; error = null },
                    placeholder = "Email",
                    width = width,
                    enabled = !loading,
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
                )
            }

            Spacer(Modifier.height(width * 0.024f))

            BlurInOut(visible = true, delayMillis = 850, modifier = Modifier.fillMaxWidth()) {
                AuthField(
                    value = password,
                    onValueChange = { password = it; error = null },
                    placeholder = "Password (6+ characters)",
                    width = width,
                    enabled = !loading,
                    password = true,
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done,
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                )
            }

            Spacer(Modifier.height(width * 0.03f))

            error?.let { message ->
                Text(
                    text = message,
                    color = IntroError,
                    fontSize = (width.value * 0.034f).sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = width * 0.03f),
                )
            }

            BlurInOut(visible = true, delayMillis = 950, modifier = Modifier.fillMaxWidth()) {
                AuthPill(
                    label = if (createAccount) "Create account" else "Sign in",
                    width = width,
                    primary = true,
                    enabled = valid,
                    loading = loading,
                    dimmed = !valid && !loading,
                    onClick = { submit() },
                )
            }

            Spacer(Modifier.height(width * 0.05f))

            BlurInOut(visible = true, delayMillis = 1050) {
                Text(
                    text = if (createAccount) {
                        "Already have an account? Sign in"
                    } else {
                        "New here? Create an account"
                    },
                    color = IntroDim,
                    fontSize = (width.value * 0.036f).sp,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(enabled = !loading, role = Role.Button) {
                            createAccount = !createAccount
                            error = null
                        }
                        .padding(horizontal = width * 0.04f, vertical = width * 0.02f),
                )
            }
        }

        // Last = on top. The scrolling column above fills the whole screen, so an arrow
        // drawn before it would sit underneath and never receive the tap.
        BackArrow(
            width = width,
            height = height,
            alpha = { 1f },
            modifier = Modifier.align(Alignment.TopStart),
            onClick = onBack,
        )
    }
}

/** Pill-shaped text field in the same dark as the buttons. */
@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    width: Dp,
    enabled: Boolean,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    keyboardActions: KeyboardActions,
    password: Boolean = false,
    modifier: Modifier = Modifier,
    fontFactor: Float = 0.047f,
    heightFactor: Float = 0.139f,
) {
    val fontSize = (width.value * fontFactor).sp
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = fontSize, fontFamily = CalSansFamily),
        cursorBrush = SolidColor(Color.White),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        modifier = modifier
            .fillMaxWidth()
            .height(width * heightFactor)
            .clip(CircleShape)
            .background(IntroButton),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = width * 0.055f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = IntroDim.copy(alpha = 0.7f),
                        fontFamily = CalSansFamily,
                        fontSize = fontSize,
                    )
                }
                inner()
            }
        },
    )
}

// ────────────────────────────────────────────────────────────────────────────
// Google — the system account picker ("Choose an account")
// ────────────────────────────────────────────────────────────────────────────

/**
 * Opens Google's account picker through Credential Manager.
 * Success(token) = signed in with Google, Success(null) = the person closed the
 * picker, Failure = something went wrong (no Play services, bad client ID, …).
 */
private suspend fun requestGoogleIdToken(context: Context): Result<String?> = try {
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(GOOGLE_WEB_CLIENT_ID).build())
        .build()
    val credential = CredentialManager.create(context).getCredential(context, request).credential
    if (credential is CustomCredential &&
        credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    ) {
        Result.success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
    } else {
        Result.failure(IllegalStateException("Unexpected credential type"))
    }
} catch (e: GetCredentialCancellationException) {
    Result.success(null)
} catch (e: GetCredentialException) {
    Result.failure(e)
} catch (e: GoogleIdTokenParsingException) {
    Result.failure(e)
}

// ────────────────────────────────────────────────────────────────────────────
// SetupPage — the get-to-know-you page that sits between sign-in and permissions
// ────────────────────────────────────────────────────────────────────────────

/** What the setup page learned about the person. Handed back through onProfile. */
data class OnboardingProfile(
    val name: String,
    val goal: String,
    val age: Int,
    val role: String,
    val screenTimeLabel: String,
    val screenTimeHours: Float,
)

private const val STEP_NAME = 0
private const val STEP_GOAL = 1
private const val STEP_ROLE = 2
private const val STEP_SCREEN = 3
private const val STEP_REVIEW = 4
private const val STEP_FINALE = 5

/** No age page any more: the lifetime estimate assumes this. */
private const val ASSUMED_AGE = 25
private const val LIFESPAN = 80
private const val WAKING_HOURS = 16f

// ── Pacing — tune the whole page's tempo from here ──
/** Pause after a sentence finishes, before the next one starts. */
private const val PAUSE_SHORT = 520
private const val PAUSE_LONG = 780
/** The quiet beat after an answer, before its widget slides in. */
private const val PAUSE_WIDGET = 430

/**
 * A pause in ms at the current reveal tempo. The sentences speed up with the tempo
 * capsule, so the gaps have to as well — otherwise 1.5x reads as 1.5x text, 1x pauses.
 */
private fun beat(ms: Int, speed: Float): Int = (ms / speed.coerceIn(0.25f, 4f)).toInt()
/** How dim a line is while it is carried at the top of the next page. */
private const val CARRY_LEVEL = 0.38f

// ── Text sizes, as fractions of the layout unit ──
// One calm scale: questions a step above body text, answers and body the same size.
private const val T_ASK_BIG = 0.068f
private const val T_ASK = 0.060f
private const val T_BODY = 0.052f
private const val T_SMALL = 0.046f
private const val LINE_HEIGHT = 1.34f

// ── Vertical rhythm, as fractions of the screen height ──
/** Where the dimmed, carried line parks: top of the screen to the top of that line. */
private const val TOP_SLOT = 0.262f
/** Space between one line / block of the conversation and the next. */
private const val BEAT_GAP = 0.040f
/** Buttons sit a little closer to their question than lines do to each other. */
private const val WIDGET_GAP_RATIO = 0.65f

// ── Palette ─────────────────────────────────────────────────────────────────
// One accent gradient, soft lime → pale aqua. Answers, the reel and the bar all use it.
internal val AccentGradient = listOf(Color(0xFFD4FF9C), Color(0xFF9EF9FF))
/** Only the skip-intro shimmer, per the owner's pick: pale blue → violet. */
private val SkipGradient = listOf(Color(0xFFA9CBFF), Color(0xFFB39AFF))
/** Waste: the top app row's wash and the "still spent" number. Hot red → amber, so it lands. */
private val WasteRed = Color(0xFFFF2E55)
private val WasteRedEnd = Color(0xFFFF9500)
private val WasteGradient = listOf(WasteRed, WasteRedEnd)

private val GOALS = listOf(
    "Deeper focus",
    "Calmer evenings",
    "Better sleep",
    "Fewer distractions",
    "Something else",
)

private val ROLES = listOf(
    "Studying",
    "Building things",
    "Creating",
    "Running a business",
    "Caring for others",
    "Working remotely",
    "Something else",
    "Skip",
)

private data class ScreenTimeOption(val label: String, val hours: Float)

private val SCREEN_OPTIONS = listOf(
    ScreenTimeOption("Under 1 hr", 0.75f),
    ScreenTimeOption("1–3 hrs", 2f),
    ScreenTimeOption("3–5 hrs", 4f),
    ScreenTimeOption("5–7 hrs", 6f),
    ScreenTimeOption("7–8 hrs", 7.5f),
    ScreenTimeOption("9+ hrs", 9.5f),
)

// ── Haptics ─────────────────────────────────────────────────────────────────

/** Tick = barely there, Soft = a light tap, Strong = a firm confirmation. */
private enum class Haptic { Tick, Soft, Strong }

private fun View.buzz(kind: Haptic) {
    val constant = when (kind) {
        Haptic.Tick -> HapticFeedbackConstants.CLOCK_TICK
        Haptic.Soft -> HapticFeedbackConstants.VIRTUAL_KEY
        Haptic.Strong ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
            else HapticFeedbackConstants.LONG_PRESS
    }
    performHapticFeedback(constant)
}

/** 1 = this phone's motor can play the crisp low-tick primitive, 0 = it can't, -1 = not asked yet. */
@Volatile
private var tickPrimitiveSupport = -1

/**
 * One tiny tick, for things that tick many times a second (the years reel, hold-to-step).
 * [strength] runs 0..1 and makes the tick a touch firmer.
 *
 *  1. Phones with a proper motor play the crisp LOW_TICK primitive, scaled by [strength].
 *     That needs `<uses-permission android:name="android.permission.VIBRATE"/>` in the
 *     manifest; without it the next option is used silently.
 *  2. Android 14+ has haptics made for exactly this: SEGMENT_FREQUENT_TICK / SEGMENT_TICK.
 *  3. Older phones get the lightest standard tick.
 */
private fun View.rollTick(strength: Float) {
    val s = strength.coerceIn(0f, 1f)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && vibrateTick(context, s)) return
    val constant = when {
        Build.VERSION.SDK_INT >= 34 ->
            if (s > 0.65f) HapticFeedbackConstants.SEGMENT_TICK
            else HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
        s > 0.65f -> HapticFeedbackConstants.KEYBOARD_TAP
        else -> HapticFeedbackConstants.CLOCK_TICK
    }
    performHapticFeedback(constant)
}

@RequiresApi(Build.VERSION_CODES.S)
private fun vibrateTick(context: Context, strength: Float): Boolean {
    if (tickPrimitiveSupport == 0) return false
    return try {
        if (context.checkSelfPermission(Manifest.permission.VIBRATE) != PackageManager.PERMISSION_GRANTED) {
            tickPrimitiveSupport = 0
            return false
        }
        val vibrator: Vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            ?: return false
        if (tickPrimitiveSupport < 0) {
            tickPrimitiveSupport =
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)) 1 else 0
            if (tickPrimitiveSupport == 0) return false
        }
        val effect = VibrationEffect.startComposition()
            .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f + 0.5f * strength)
            .compose()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // USAGE_TOUCH: follows the system's "touch feedback" switch like every other tap.
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH))
        } else {
            vibrator.vibrate(effect)
        }
        true
    } catch (e: Exception) {
        false
    }
}

/** Remembers where a line sits, so the page can scroll that line to the top slot. */
private fun Modifier.anchor(
    registry: MutableMap<String, LayoutCoordinates>?,
    key: String?,
): Modifier =
    if (registry == null || key == null) this
    else this.onGloballyPositioned { registry[key] = it }

/**
 * One continuous conversation.
 *
 * Every page shows its own new lines plus only the last one or two lines of the
 * page before, dimmed and parked right under the mark. When an answer is given the
 * old lines drift up and fade, the answer reveals in place, then scrolls up to
 * become that dimmed line while the next question reveals underneath it.
 *
 *   name → goal → what fills your days → screen time
 *        → "putting your answers together" bar → opener
 *        → finale: a day count and a years counter that rolls like a reel.
 *
 * The back arrow is on every page. The finale hands the answers to [onFinished].
 */
@Composable
private fun SetupPage(
    session: Long,
    onBack: () -> Unit,
    onFinished: (OnboardingProfile) -> Unit,
    onSkip: (OnboardingProfile) -> Unit,
    onUsageGranted: () -> Unit = {},
) {
    var step by rememberSaveable { mutableStateOf(STEP_NAME) }
    var stepSession by rememberSaveable { mutableStateOf(0L) }
    var name by rememberSaveable { mutableStateOf("") }
    var goal by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("") }
    var screenIndex by rememberSaveable { mutableStateOf(-1) }
    // A "Custom" answer (minutes, in 15s) wins over a preset chip; 0 = nothing set yet.
    var customMinutes by rememberSaveable { mutableStateOf(0) }

    // Lines from steps before this one were restored (rotation etc.), so they skip their reveal.
    // A restored step from an older run is about to be reset, so its lines must reveal again.
    val firstStep = remember { if (stepSession == session) step else STEP_NAME }
    var reviewDone by remember { mutableStateOf(false) }
    var closed by remember { mutableStateOf(false) }
    var usageSettled by rememberSaveable { mutableStateOf(false) }
    var usage by remember { mutableStateOf<UsageReport?>(null) }
    // A restored step belongs to an older run of the app: start the questions over.
    // In-session back navigation keeps [session] the same, so nothing is lost.
    LaunchedEffect(session) {
        if (stepSession != session) {
            stepSession = session
            step = STEP_NAME
            usageSettled = false
        }
    }
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        if (usageSettled) usage = withContext(Dispatchers.IO) { loadUsage(context) }
    }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val view = LocalView.current
    var locked by remember { mutableStateOf(false) }

    // Layout coordinates used to park the carried line right under the mark.
    val anchors = remember { HashMap<String, LayoutCoordinates>() }
    val viewportRef = remember { arrayOfNulls<LayoutCoordinates>(2) } // [0] viewport, [1] end of content

    val cleanName = name.trim()
    val screenOption = SCREEN_OPTIONS.getOrNull(screenIndex)
    val screenLabel = if (customMinutes > 0) customLabel(customMinutes) else screenOption?.label.orEmpty()
    val screenGuess = if (customMinutes > 0) customMinutes / 60f else screenOption?.hours ?: 0f
    val reviewClosing = usage?.let {
        "You guessed $screenLabel.\nYour phone shows about\n" +
            "${clockText(it.dailyHours)} a day, mostly\non ${it.apps.firstOrNull()?.label ?: "your apps"}."
    } ?: "Thanks, $cleanName.\nI know where to start."
    val closingNow by rememberUpdatedState(reviewClosing)

    fun goBack() {
        if (locked) return
        view.buzz(Haptic.Tick)
        focus.clearFocus()
        when {
            step <= STEP_NAME -> onBack()
            step >= STEP_FINALE -> step = STEP_SCREEN
            else -> step -= 1
        }
    }
    BackHandler { goBack() }

    /** Tapping an answer: buzz, let it flash for a beat, then move on. */
    fun choose(kind: Haptic = Haptic.Soft, save: () -> Unit) {
        if (locked) return
        locked = true
        view.buzz(kind)
        focus.clearFocus()
        save()
        scope.launch {
            delay(300)
            step += 1
            locked = false
        }
    }

    // ── Every sentence, written once so timings can be chained from their lengths ──
    val nameLead = "Let's tune a few things\nto fit your day."
    val nameAsk = "By the way,\nwhat should I call you?"
    val nameMeet = "Lovely to meet you, $cleanName."
    val intro = "I'll ask a few easy questions first. Don't worry about getting them " +
        "perfect, I'll set things up based on your answers."
    val goalAsk = "Where do you want to\nput your energy?"
    val roleAsk = "What fills most of\nyour days?"
    val screenAsk = "On a normal day, how long\nare you on your phone?\nA guess is fine."
    val reviewAsk = "Putting your answers\ntogether…"
    val opener = "Two things to show you.\nA hard one first,\nthen a hopeful one."

    // ── Timeline (ms after each page appears) ──
    val speed = LocalRevealSpeed.current
    val carryStart = 470                       // the answer reveals while the page scrolls up
    val t0Lead = 520
    val t0Ask = t0Lead + revealMs(nameLead, speed) + beat(PAUSE_SHORT, speed)
    val t0Widget = t0Ask + revealMs(nameAsk, speed) + beat(PAUSE_WIDGET, speed)

    val t1Intro = carryStart + revealMs(nameMeet, speed) + beat(PAUSE_SHORT, speed)
    val t1Ask = t1Intro + revealMs(intro, speed) + beat(PAUSE_LONG, speed)
    val t1Widget = t1Ask + revealMs(goalAsk, speed) + beat(PAUSE_WIDGET, speed)

    val t2Ask = carryStart + revealMs(goal, speed) + beat(PAUSE_SHORT, speed)
    val t2Widget = t2Ask + revealMs(roleAsk, speed) + beat(PAUSE_WIDGET, speed)

    val t3Ask = carryStart + revealMs(role, speed) + beat(PAUSE_SHORT, speed)
    val t3Widget = t3Ask + revealMs(screenAsk, speed) + beat(PAUSE_WIDGET, speed)

    val t4Ask = carryStart + revealMs(screenLabel, speed) + beat(PAUSE_SHORT, speed)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .glowBackground(),
    ) {
        val width = maxWidth
        val height = maxHeight
        // Sizes follow the smaller of "wide" and "tall", so short phones don't overflow.
        val unit = minOf(width, height * 0.46f)
        val density = LocalDensity.current
        val scroll = rememberScrollState()
        val keyboardUp = WindowInsets.ime.getBottom(density) > 0
        val navBottomPx = WindowInsets.navigationBars.getBottom(density)
        val inFinale = step >= STEP_FINALE

        val stackAlpha by animateFloatAsState(
            targetValue = if (inFinale) 0f else 1f,
            animationSpec = tween(700),
            label = "stackAlpha",
        )

        // ── Scrolling: park the carried line just under the mark; keep the widget on screen ──
        val topSlotPx = with(density) { (height * TOP_SLOT).toPx() }
        val bottomGapPx = with(density) { (height * 0.03f).toPx() }
        LaunchedEffect(step, keyboardUp) {
            var lastTarget = Int.MIN_VALUE
            while (true) {
                withFrameNanos { }
                val viewport = viewportRef[0]
                val end = viewportRef[1]
                if (viewport != null && viewport.isAttached && end != null && end.isAttached) {
                    val key = when (step) {
                        STEP_GOAL -> "a0"
                        STEP_ROLE -> "a1"
                        STEP_SCREEN -> "a3"
                        STEP_REVIEW -> "a4"
                        else -> null
                    }
                    val anchor = key?.let { anchors[it] }
                    if (key == null || (anchor != null && anchor.isAttached)) {
                        val viewportTop = viewport.positionInRoot().y
                        val viewportHeight = viewport.size.height.toFloat()
                        val anchorTarget = if (anchor != null) {
                            anchor.positionInRoot().y - viewportTop + scroll.value - topSlotPx
                        } else {
                            0f
                        }
                        val gap = if (keyboardUp) bottomGapPx else navBottomPx + bottomGapPx
                        val bottomTarget =
                            end.positionInRoot().y - viewportTop + scroll.value - (viewportHeight - gap)
                        val target = maxOf(anchorTarget, bottomTarget)
                            .coerceIn(0f, scroll.maxValue.toFloat())
                            .roundToInt()
                        if (abs(target - lastTarget) > 3) {
                            lastTarget = target
                            scroll.animateScrollTo(target, tween(850, easing = LinearOutSlowInEasing))
                        }
                    }
                }
                delay(120)
            }
        }

        // ── Review: bar fills, the closing line shows, then the finale takes over ──
        val progress = remember { Animatable(0f) }
        LaunchedEffect(step, usageSettled) {
            if (step == STEP_REVIEW && usageSettled) {
                usage = withContext(Dispatchers.IO) { loadUsage(context) }
                delay(revealMs(reviewAsk, speed) + beat(340, speed).toLong())
                progress.animateTo(1f, tween(2400, easing = FastOutSlowInEasing))
                delay(210)
                reviewDone = true
                delay(revealMs(closingNow, speed) + beat(760, speed).toLong())
                closed = true
                delay(revealMs(opener, speed) + beat(760, speed).toLong())
                step = STEP_FINALE
            } else if (step < STEP_REVIEW) {
                reviewDone = false
                closed = false
                usageSettled = false
                progress.snapTo(0f)
            }
        }

        // ── The stack ──
        val fadeEndPx = topSlotPx
        val fadeStartPx = fadeEndPx - with(density) { (height * 0.055f).toPx() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .graphicsLayer {
                    alpha = stackAlpha
                    compositingStrategy = CompositingStrategy.Offscreen
                }
                .drawWithContent {
                    drawContent()
                    // Anything that drifts above the top slot melts away under the mark.
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black),
                            startY = fadeStartPx,
                            endY = fadeEndPx,
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .onGloballyPositioned { viewportRef[0] = it }
                .verticalScroll(scroll, enabled = false)
                .padding(horizontal = width * 0.067f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(height * 0.31f))

            val gap = height * BEAT_GAP

            // ── Page 1 · name ──
            Beat(
                text = nameLead,
                unit = unit,
                step = step,
                ownStep = STEP_NAME,
                lastStep = STEP_NAME,
                sizeFactor = T_BODY,
                delayMillis = t0Lead,
                dimAfterMillis = t0Ask,
                instant = firstStep > STEP_NAME,
            )
            Beat(
                text = nameAsk,
                unit = unit,
                step = step,
                ownStep = STEP_NAME,
                lastStep = STEP_NAME,
                sizeFactor = T_ASK_BIG,
                delayMillis = t0Ask,
                instant = firstStep > STEP_NAME,
                modifier = Modifier.padding(top = gap),
            )
            StepSlot(
                index = STEP_NAME,
                step = step,
                answer = nameMeet,
                unit = unit,
                gap = gap,
                answerDelay = carryStart,
                widgetDelay = t0Widget,
                anchorKey = "a0",
                anchors = anchors,
                instant = firstStep > STEP_NAME + 1,
            ) {
                NameEntry(
                    name = name,
                    onName = { if (it.length <= 24) name = it },
                    unit = unit,
                    onDone = { if (cleanName.isNotEmpty()) choose(Haptic.Strong) { } },
                )
            }

            // ── Page 2 · goal ──
            if (step >= STEP_GOAL) {
                Beat(
                    text = intro,
                    unit = unit,
                    step = step,
                    ownStep = STEP_GOAL,
                    lastStep = STEP_GOAL,
                    sizeFactor = T_SMALL,
                    delayMillis = t1Intro,
                    dimAfterMillis = t1Ask,
                    instant = firstStep > STEP_GOAL,
                    modifier = Modifier.padding(top = gap),
                )
                Beat(
                    text = goalAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_GOAL,
                    lastStep = STEP_GOAL,
                    sizeFactor = T_ASK,
                    delayMillis = t1Ask,
                    instant = firstStep > STEP_GOAL,
                    modifier = Modifier.padding(top = gap),
                )
                StepSlot(
                    index = STEP_GOAL,
                    step = step,
                    answer = goal,
                    unit = unit,
                    gap = gap,
                    answerDelay = carryStart,
                    widgetDelay = t1Widget,
                    anchorKey = "a1",
                    anchors = anchors,
                    instant = firstStep > STEP_GOAL + 1,
                ) {
                    ChipGroup(
                        options = GOALS,
                        selected = goal,
                        unit = unit,
                        onPick = { picked -> choose { goal = picked } },
                    )
                }
            }

            // ── Page 3 · what fills your days ──
            if (step >= STEP_ROLE) {
                Beat(
                    text = roleAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_ROLE,
                    lastStep = STEP_ROLE,
                    sizeFactor = T_ASK,
                    delayMillis = t2Ask,
                    instant = firstStep > STEP_ROLE,
                    modifier = Modifier.padding(top = gap),
                )
                StepSlot(
                    index = STEP_ROLE,
                    step = step,
                    answer = role,
                    unit = unit,
                    gap = gap,
                    answerDelay = carryStart,
                    widgetDelay = t2Widget,
                    anchorKey = "a3",
                    anchors = anchors,
                    instant = firstStep > STEP_ROLE + 1,
                ) {
                    ChipGroup(
                        options = ROLES,
                        selected = role,
                        unit = unit,
                        onPick = { picked -> choose { role = picked } },
                    )
                }
            }

            // ── Page 4 · screen time ──
            if (step >= STEP_SCREEN) {
                Beat(
                    text = screenAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_SCREEN,
                    lastStep = STEP_SCREEN,
                    sizeFactor = T_ASK,
                    delayMillis = t3Ask,
                    instant = firstStep > STEP_SCREEN,
                    modifier = Modifier.padding(top = gap),
                )
                StepSlot(
                    index = STEP_SCREEN,
                    step = step,
                    answer = screenLabel,
                    unit = unit,
                    gap = gap,
                    answerDelay = carryStart,
                    widgetDelay = t3Widget,
                    anchorKey = "a4",
                    anchors = anchors,
                    instant = firstStep > STEP_SCREEN + 1,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        ChipGroup(
                            options = SCREEN_OPTIONS.map { it.label },
                            selected = screenOption?.label.orEmpty(),
                            unit = unit,
                            onPick = { picked ->
                                choose {
                                    customMinutes = 0
                                    screenIndex = SCREEN_OPTIONS.indexOfFirst { it.label == picked }
                                }
                            },
                        )
                        Spacer(Modifier.height(unit * 0.033f))
                        BlurInOut(
                            visible = true,
                            delayMillis = SCREEN_OPTIONS.size * 110,
                            durationIn = 800,
                            maxBlur = 10.dp,
                            rise = 10.dp,
                        ) {
                            CustomCapsule(
                                initialMinutes = customMinutes,
                                unit = unit,
                                onDone = { minutes ->
                                    choose(Haptic.Strong) {
                                        screenIndex = -1
                                        customMinutes = minutes
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // ── Page 5 · review ──
            if (step >= STEP_REVIEW && !usageSettled) {
                BlurInOut(visible = true, delayMillis = t4Ask, keepComposed = false, modifier = Modifier.padding(top = gap)) {
                    UsageGate(unit) {
                        onUsageGranted()
                        usageSettled = true
                    }
                }
            }
            if (step >= STEP_REVIEW && usageSettled) {
                Beat(
                    text = reviewAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_REVIEW,
                    lastStep = STEP_REVIEW,
                    sizeFactor = T_ASK,
                    delayMillis = 200,
                    modifier = Modifier.padding(top = gap),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = gap),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    // Removed the moment the bar fills: no cross-fade, so no text on top of it.
                    if (!reviewDone) {
                        BlurInOut(
                            visible = true,
                            delayMillis = revealMs(reviewAsk, speed),
                            keepComposed = false,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            ReviewBar(progress = { progress.value }, unit = unit)
                        }
                    }
                    if (reviewDone) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Beat(
                                text = reviewClosing,
                                unit = unit,
                                step = step,
                                ownStep = STEP_REVIEW,
                                lastStep = STEP_REVIEW,
                                sizeFactor = T_BODY,
                                delayMillis = 100,
                            )
                            if (closed) {
                                Beat(
                                    text = opener,
                                    unit = unit,
                                    step = step,
                                    ownStep = STEP_REVIEW,
                                    lastStep = STEP_REVIEW,
                                    sizeFactor = T_BODY,
                                    delayMillis = 100,
                                    modifier = Modifier.padding(top = gap),
                                )
                            }
                        }
                    }
                }
            }

            // Marks where the real content ends, so the page can keep it above the keyboard.
            Spacer(
                Modifier
                    .height(1.dp)
                    .onGloballyPositioned { viewportRef[1] = it },
            )
            Spacer(Modifier.height(if (keyboardUp) height * 0.03f else height))
        }

        // ── The mark. Same size and spot it settles into after the intro flight,
        // so the two pages line up through the crossfade.
        val markSize = width * 0.24f
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = height * 0.159f - markSize / 2)
                .size(markSize)
                .graphicsLayer { alpha = stackAlpha },
            contentAlignment = Alignment.Center,
        ) {
            // Keeps the lines melting away behind it from showing through the gaps
            // between the commas.
            Box(
                Modifier.fillMaxSize().background(
                    Brush.radialGradient(
                        listOf(Color.Black, Color.Black.copy(alpha = 0.85f), Color.Transparent)
                    )
                )
            )
            Image(painterResource(R.drawable.koma_mark), null, Modifier.size(markSize))
        }

        // ── Finale ──
        if (inFinale) {
            val hours = usage?.dailyHours?.takeIf { it > 0.25f }
                ?: screenGuess.takeIf { it > 0f } ?: 4.5f
            val days = (hours * 365f / 24f).roundToInt().coerceAtLeast(1)
            val years = (hours / WAKING_HOURS * (LIFESPAN - ASSUMED_AGE).coerceAtLeast(1))
                .roundToInt()
                .coerceAtLeast(1)
            SetupFinale(
                days = days,
                years = years,
                unit = unit,
                width = width,
                height = height,
                onContinue = {
                    view.buzz(Haptic.Strong)
                    onFinished(
                        OnboardingProfile(
                            name = cleanName,
                            goal = goal,
                            age = ASSUMED_AGE,
                            role = role,
                            screenTimeLabel = screenLabel,
                            screenTimeHours = hours,
                        )
                    )
                },
            )
        }

        // ── Skip intro: straight to the hold page, questions untouched ──
        if (step == STEP_GOAL && !keyboardUp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        bottom = WindowInsets.navigationBars.asPaddingValues()
                            .calculateBottomPadding() + height * 0.02f,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ShimmerText(
                    text = "Skip to permissions",
                    fontSize = (unit.value * 0.052f).sp,
                    gradient = SkipGradient,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button) {
                            view.buzz(Haptic.Tick)
                            onSkip(
                                OnboardingProfile(
                                    name = cleanName,
                                    goal = goal,
                                    age = ASSUMED_AGE,
                                    role = role,
                                    screenTimeLabel = screenLabel,
                                    screenTimeHours = screenGuess.takeIf { it > 0f } ?: 4.5f,
                                )
                            )
                        }
                        .padding(horizontal = unit * 0.05f, vertical = unit * 0.035f),
                )
            }
        }

        // Last = on top, so it is never covered. On every page.
        BackArrow(
            width = width,
            height = height,
            alpha = { 1f },
            modifier = Modifier.align(Alignment.TopStart),
            onClick = { goBack() },
        )
    }
}

// ── Stack pieces ────────────────────────────────────────────────────────────

/**
 * One line of the conversation.
 *
 * It is bright on its own page ([ownStep]) and dims once it is being carried; after
 * [lastStep] it fades out entirely (it still holds its space, so nothing jumps).
 * [dimAfterMillis] dims it early, e.g. when the next sentence starts revealing;
 * [settle] does the same for answers, a moment after they finish revealing.
 * [gradient] paints the line in one of the palette gradients instead of [color].
 */
@Composable
private fun Beat(
    text: String,
    unit: Dp,
    step: Int,
    ownStep: Int,
    lastStep: Int,
    modifier: Modifier = Modifier,
    sizeFactor: Float = T_BODY,
    delayMillis: Int = 0,
    dimAfterMillis: Int? = null,
    settle: Boolean = false,
    instant: Boolean = false,
    color: Color = Color.White,
    gradient: List<Color>? = null,
    anchorKey: String? = null,
    anchors: MutableMap<String, LayoutCoordinates>? = null,
) {
    val dimAfter = dimAfterMillis
        ?: if (settle) delayMillis + revealMs(text, LocalRevealSpeed.current) +
            beat(900, LocalRevealSpeed.current) else null
    var timedOut by remember { mutableStateOf(false) }
    LaunchedEffect(dimAfter) {
        if (dimAfter != null) {
            delay(dimAfter.toLong())
            timedOut = true
        }
    }
    val target = when {
        step > lastStep -> 0f
        step > ownStep -> CARRY_LEVEL
        timedOut -> CARRY_LEVEL
        else -> 1f
    }
    val level by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(if (target == 0f) 900 else 700),
        label = "beatLevel",
    )
    RevealText(
        text = text,
        fontSize = (unit.value * sizeFactor).sp,
        lineHeight = (unit.value * sizeFactor * LINE_HEIGHT).sp,
        delayMillis = delayMillis,
        instant = instant,
        color = color,
        gradient = gradient,
        modifier = modifier
            .fillMaxWidth()
            .anchor(anchors, anchorKey)
            .graphicsLayer { alpha = level },
    )
}

/**
 * The spot under a question. While the question is open it holds the widget; once
 * answered the widget fades out and the answer — in its palette gradient — reveals in
 * the same place, then the page scrolls it up under the mark to be carried onto the
 * next page.
 */
@Composable
private fun StepSlot(
    index: Int,
    step: Int,
    answer: String,
    unit: Dp,
    gap: Dp,
    answerDelay: Int,
    widgetDelay: Int,
    anchorKey: String?,
    anchors: MutableMap<String, LayoutCoordinates>,
    instant: Boolean,
    widget: @Composable () -> Unit,
) {
    val answered = step > index
    var visited by remember { mutableStateOf(false) }
    LaunchedEffect(answered) {
        if (answered) visited = true
    }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        BlurInOut(
            visible = step == index,
            delayMillis = if (visited) 500 else widgetDelay,
            keepComposed = false,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = gap * WIDGET_GAP_RATIO),
        ) {
            widget()
        }
        if (answered) {
            Beat(
                text = answer,
                unit = unit,
                step = step,
                ownStep = index + 1,
                lastStep = index + 1,
                sizeFactor = T_BODY,
                delayMillis = answerDelay,
                settle = true,
                instant = instant,
                gradient = AccentGradient,
                anchorKey = anchorKey,
                anchors = anchors,
                modifier = Modifier.padding(top = gap),
            )
        }
    }
}

// ── Widgets ─────────────────────────────────────────────────────────────────

@Composable
private fun NameEntry(
    name: String,
    onName: (String) -> Unit,
    unit: Dp,
    onDone: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(450)
        runCatching { focusRequester.requestFocus() }
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = unit * 0.06f),
    ) {
        AuthField(
            value = name,
            onValueChange = onName,
            placeholder = "Your name",
            width = unit,
            enabled = true,
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.focusRequester(focusRequester),
            fontFactor = 0.052f,
            heightFactor = 0.13f,
        )
        Spacer(Modifier.height(unit * 0.035f))
        AuthPill(
            label = "Continue",
            width = unit,
            primary = true,
            enabled = name.isNotBlank(),
            loading = false,
            dimmed = name.isBlank(),
            onClick = onDone,
            heightFactor = 0.12f,
            fontFactor = 0.042f,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipGroup(
    options: List<String>,
    selected: String,
    unit: Dp,
    onPick: (String) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(unit * 0.033f, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(unit * 0.033f),
    ) {
        options.forEachIndexed { index, label ->
            BlurInOut(
                visible = true,
                delayMillis = index * 110,
                durationIn = 800,
                maxBlur = 10.dp,
                rise = 10.dp,
            ) {
                AnswerChip(
                    label = label,
                    unit = unit,
                    selected = label == selected,
                    onClick = { onPick(label) },
                )
            }
        }
    }
}

@Composable
private fun AnswerChip(
    label: String,
    unit: Dp,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        label = "chipPress",
    )
    val fill by animateColorAsState(
        targetValue = if (selected) Color.White else IntroButton,
        animationSpec = tween(220),
        label = "chipFill",
    )
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(fill)
            .clickable(
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = unit * 0.05f, vertical = unit * 0.03f),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) Color.Black else Color.White,
            fontFamily = CalSansFamily,
            fontSize = (unit.value * 0.044f).sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

// ── Custom time capsule ─────────────────────────────────────────────────────────────
// "Custom" is a capsule like the others. Tap it and it grows into a panel: the word
// blurs away, a big time and a ruler blur in. Drag the ruler (it coasts, then one spring
// settles it on the nearest 15 minutes), tap Done to answer.

private const val CUSTOM_STEP = 5               // minutes per notch
private const val CUSTOM_MIN = 15
private const val CUSTOM_MAX = 20 * 60
private const val CUSTOM_START = 25
private const val CUSTOM_DP_PER_MIN = 0.001433f // × unit: one notch is about 2.2% of the width
private const val CUSTOM_CARRY = 0.26f          // seconds of coasting added before it settles

/** "3h 45m" — the big number. */
private fun customText(min: Int): String {
    val h = min / 60
    val m = min % 60
    return when {
        h == 0 -> "${m}m"
        m == 0 -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

/** "3 hr 45 min" — read inside sentences ("You guessed …"). */
private fun customLabel(min: Int): String {
    val h = min / 60
    val m = min % 60
    return when {
        h == 0 -> "$m min"
        m == 0 -> if (h == 1) "1 hr" else "$h hrs"
        else -> "$h hr $m min"
    }
}

/** Blur only; the fade comes from the transition itself. [amount] is read at draw time. */
private fun Modifier.softBlur(maxRadius: Dp, amount: () -> Float): Modifier = graphicsLayer {
    val r = maxRadius.toPx() * amount()
    renderEffect = if (r > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        BlurEffect(r, r, TileMode.Decal)
    } else {
        null
    }
}

@Composable
private fun CustomCapsule(
    initialMinutes: Int,
    unit: Dp,
    onDone: (Int) -> Unit,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var open by remember { mutableStateOf(false) }
    var pos by remember {
        mutableFloatStateOf((if (initialMinutes > 0) initialMinutes else CUSTOM_START).toFloat())
    }
    var job by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var lastTickNs by remember { mutableStateOf(0L) }
    val ppm = with(density) { (unit * CUSTOM_DP_PER_MIN).toPx() } // pixels per minute

    // The number on show only changes when the ruler passes a notch.
    val shown by remember {
        derivedStateOf {
            ((pos / CUSTOM_STEP).roundToInt() * CUSTOM_STEP).coerceIn(CUSTOM_MIN, CUSTOM_MAX)
        }
    }

    /** Every move goes through here, so a tick fires once per notch however it was moved. */
    fun move(to: Float, silent: Boolean = false) {
        val next = to.coerceIn(CUSTOM_MIN.toFloat(), CUSTOM_MAX.toFloat())
        val before = (pos / CUSTOM_STEP).roundToInt()
        val after = (next / CUSTOM_STEP).roundToInt()
        pos = next
        if (!silent && after != before) {
            val now = System.nanoTime()
            if (now - lastTickNs > 28_000_000L) { // never a buzz buzz buzz smear
                lastTickNs = now
                view.rollTick(if ((after * CUSTOM_STEP) % 60 == 0) 0.7f else 0.32f)
            }
        }
    }

    /** + / − on the closed capsule: a quick answer, no need to open the panel. */
    fun step(direction: Int) {
        val next = (shown + direction * CUSTOM_STEP).coerceIn(CUSTOM_MIN, CUSTOM_MAX)
        move(next.toFloat())
        onDone(next)
    }

    // On opening, the ruler glides in from a little to the side.
    LaunchedEffect(open) {
        if (open) {
            val end = pos
            animate(end - 80f, end, animationSpec = spring(0.9f, 90f)) { v, _ ->
                move(v, silent = true)
            }
        }
    }

    val corner by animateDpAsState(
        targetValue = if (open) unit * 0.09f else unit * 0.2f, // 0.2 is "as round as it goes"
        animationSpec = spring(0.85f, 320f),
        label = "customCorner",
    )
    val shape = RoundedCornerShape(corner)

    AnimatedContent(
        targetState = open,
        modifier = Modifier
            .clip(shape)
            .background(IntroButton)
            .border(1.dp, Color.White.copy(alpha = if (open) 0.1f else 0f), shape)
            .clickable(
                enabled = !open,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                view.buzz(Haptic.Soft)
                open = true
            },
        transitionSpec = {
            (fadeIn(tween(420, delayMillis = 150)) togetherWith fadeOut(tween(170))) using
                SizeTransform(clip = false) { _, _ -> spring(0.82f, 300f) }
        },
        contentAlignment = Alignment.Center,
        label = "customCapsule",
    ) { isOpen ->
        val blur by transition.animateFloat(
            transitionSpec = { tween(380) },
            label = "customBlur",
        ) { if (it == EnterExitState.Visible) 0f else 1f }

        if (!isOpen) {
            // Same thickness as the Timer's fuse: a step either side of the minutes.
            Row(
                Modifier
                    .width(unit * 0.46f)
                    .height(unit * 0.155f)
                    .softBlur(10.dp) { blur }
                    .padding(horizontal = unit * 0.022f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StepChip("−", unit) { step(-1) }
                Text(
                    text = customText(shown),
                    color = Color.White,
                    fontFamily = CalSansFamily,
                    fontSize = (unit.value * 0.046f).sp,
                    fontWeight = FontWeight.Medium,
                )
                StepChip("+", unit) { step(+1) }
            }
        } else {
            Column(
                modifier = Modifier
                    .width(unit * 0.92f)
                    .softBlur(12.dp) { blur }
                    .padding(top = unit * 0.035f, bottom = unit * 0.04f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.height(unit * 0.11f), contentAlignment = Alignment.Center) {
                    BlurDigits(customText(shown), unit)
                }
                TimeRuler(
                    pos = { pos },
                    unit = unit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(unit * 0.13f)
                        .draggable(
                            orientation = Orientation.Horizontal,
                            state = rememberDraggableState { dx -> move(pos - dx / ppm) },
                            onDragStarted = { job?.cancel() },
                            onDragStopped = { vx ->
                                // Where it would coast to, rounded to a notch; one spring
                                // carries it there, starting at the hand's own speed.
                                val v = (-vx / ppm).coerceIn(-1800f, 1800f)
                                val land = (((pos + v * CUSTOM_CARRY) / CUSTOM_STEP).roundToInt() * CUSTOM_STEP)
                                    .coerceIn(CUSTOM_MIN, CUSTOM_MAX).toFloat()
                                job?.cancel()
                                job = scope.launch {
                                    animate(pos, land, v, spring(0.86f, 130f)) { p, _ -> move(p) }
                                }
                            },
                        ),
                )
                Spacer(Modifier.height(unit * 0.025f))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable(role = Role.Button) {
                            job?.cancel()
                            onDone((pos / CUSTOM_STEP).roundToInt() * CUSTOM_STEP)
                        }
                        .padding(horizontal = unit * 0.11f, vertical = unit * 0.028f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Done",
                        color = Color.Black,
                        fontFamily = CalSansFamily,
                        fontSize = (unit.value * 0.042f).sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

/** The round − / + on the closed capsule. */
@Composable
private fun StepChip(symbol: String, unit: Dp, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(unit * 0.105f)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = Color.White,
            fontFamily = CalSansFamily,
            fontSize = (unit.value * 0.05f).sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * The time, one glyph per slot. A glyph that changes blurs out while the new one blurs in,
 * so a number never jumps. Slots are counted from the right, so "m" stays put when the
 * text grows from "45m" to "1h 45m".
 */
@Composable
private fun BlurDigits(text: String, unit: Dp) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        val n = text.length
        text.forEachIndexed { i, c ->
            key(n - i) {
                AnimatedContent(
                    targetState = c,
                    transitionSpec = { fadeIn(tween(230, delayMillis = 30)) togetherWith fadeOut(tween(150)) },
                    label = "glyph",
                ) { ch ->
                    val blur by transition.animateFloat(
                        transitionSpec = { tween(230) },
                        label = "glyphBlur",
                    ) { if (it == EnterExitState.Visible) 0f else 1f }
                    Text(
                        text = ch.toString(),
                        color = Color.White,
                        fontFamily = CalSansFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = (unit.value * 0.075f).sp,
                        modifier = Modifier.softBlur(7.dp) { blur },
                    )
                }
            }
        }
    }
}

/**
 * A dial seen from the front: ticks fall away in height and ink towards the edges, hour
 * ticks are taller and carry a label, and one tall tick stays fixed in the middle.
 * [pos] (minutes) is read while drawing, so dragging never recomposes anything.
 */
@Composable
private fun TimeRuler(pos: () -> Float, unit: Dp, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        fontFamily = CalSansFamily,
        fontSize = (unit.value * 0.03f).sp,
        color = Color.White,
    )
    Box(
        modifier.drawBehind {
            val ppm = (unit * CUSTOM_DP_PER_MIN).toPx()
            val cx = size.width / 2f
            val reach = size.width / 2f - 14.dp.toPx()
            val p = pos()
            val first = floor((p - reach / ppm) / CUSTOM_STEP).toInt()
            val last = ceil((p + reach / ppm) / CUSTOM_STEP).toInt()
            val top = size.height * 0.16f
            val stroke = 1.3.dp.toPx()
            for (i in first..last) {
                val m = i * CUSTOM_STEP
                if (m < 0 || m > CUSTOM_MAX) continue
                val x = (m - p) * ppm
                val f = (1f - (x / reach) * (x / reach)).coerceIn(0f, 1f)
                if (f <= 0f) continue
                val hour = m % 60 == 0
                val half = m % 30 == 0
                val len = size.height * (if (hour) 0.40f else if (half) 0.28f else 0.19f) *
                    (0.55f + 0.45f * f)
                val ink = (0.18f + 0.82f * f) * (if (hour) 0.9f else 0.55f)
                drawLine(
                    color = Color.White.copy(alpha = ink),
                    start = Offset(cx + x, top),
                    end = Offset(cx + x, top + len),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                if (hour && m > 0) {
                    val layout = measurer.measure("${m / 60}h", labelStyle)
                    drawText(
                        layout,
                        topLeft = Offset(cx + x - layout.size.width / 2f, top + len + 4.dp.toPx()),
                        alpha = ink * 0.8f,
                    )
                }
            }
            // The fixed pointer.
            drawLine(
                color = Color.White,
                start = Offset(cx, top - 2.dp.toPx()),
                end = Offset(cx, top + size.height * 0.5f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        },
    )
}

/** Track with a lime → aqua fill. [progress] is read at draw time. */
@Composable
private fun ReviewBar(progress: () -> Float, unit: Dp) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .height(unit * 0.022f)
            .clip(shape)
            .background(Color.White.copy(alpha = 0.1f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth()
                .graphicsLayer {
                    // Scale from the left edge so the fill grows rather than stretches.
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    scaleX = progress().coerceIn(0f, 1f)
                }
                .clip(shape)
                .background(
                    Brush.horizontalGradient(
                        AccentGradient,
                    )
                ),
        )
    }
}

// ── Finale ──────────────────────────────────────────────────────────────────

/** The reel waits this long for its blur-in before it starts rolling, so the first ticks are seen. */
private const val ROLL_START_MS = 450
private const val ROLL_MS = 3400
/** How many numbers the reel rolls through before it lands. */
private const val ROLL_SPAN = 13
/** Never tick closer together than this; phones drop or smear haptics that arrive faster. */
private const val TICK_MIN_GAP_MS = 32L

/**
 * The reveal at the end: one centred line, then the day count, then the years
 * counter rolling up beneath a lead-in line, then Continue.
 *
 * The lines are grouped and the group stays vertically centred, so each new line
 * pushes the earlier ones up smoothly (the same glide as the reference) instead of
 * landing in a slot that was reserved from the start.
 */
@Composable
private fun SetupFinale(
    days: Int,
    years: Int,
    unit: Dp,
    width: Dp,
    height: Dp,
    onContinue: () -> Unit,
) {
    val hard = "The hard part: at this pace you'll spend about $days full days on your phone this year."
    val leadIn = "Over a lifetime, that adds up to roughly"
    val closing = "of your waking hours, spent looking at a screen. Not a verdict, just the math."

    val speed = LocalRevealSpeed.current
    var phase by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        delay(260)
        phase = 2                                   // day count reveals
        delay(revealMs(hard, speed) + beat(760, speed).toLong())
        phase = 3                                   // lead-in to the counter
        delay(revealMs(leadIn, speed) + beat(380, speed).toLong())
        phase = 4                                   // counter blurs in, then rolls
        delay(ROLL_START_MS + ROLL_MS + beat(420, speed).toLong())
        phase = 5                                   // closing line
        delay(revealMs(closing, speed) + beat(590, speed).toLong())
        phase = 6                                   // footnote + Continue
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val size = unit.value * T_BODY
    val line = size.sp
    val leading = (size * LINE_HEIGHT).sp
    val gap = height * BEAT_GAP

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = width * 0.067f)
                .padding(top = height * 0.1f, bottom = bottomInset + height * 0.025f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val viewport = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewport),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // This inner column grows as lines are added; the outer one keeps it centred.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(tween(900, easing = LinearOutSlowInEasing)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (phase >= 2) {
                            RevealText(
                                text = hard,
                                highlight = "$days full days",
                                fontSize = line,
                                lineHeight = leading,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (phase >= 3) {
                            Spacer(Modifier.height(gap))
                            RevealText(
                                text = leadIn,
                                fontSize = line,
                                lineHeight = leading,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (phase >= 4) {
                            Spacer(Modifier.height(height * 0.01f))
                            BlurInOut(
                                visible = true,
                                durationIn = 1000,
                                maxBlur = 18.dp,
                                rise = 0.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                YearsRoller(target = years, play = true, unit = unit)
                            }
                            Spacer(Modifier.height(height * 0.01f))
                        }

                        if (phase >= 5) {
                            RevealText(
                                text = closing,
                                fontSize = line,
                                lineHeight = leading,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // The button block grows in rather than landing at full height, so the centred
            // lines above glide up with it instead of jumping in one frame.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(tween(750, easing = LinearOutSlowInEasing)),
            ) {
                BlurInOut(
                    visible = phase >= 6,
                    keepComposed = false,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = height * 0.02f),
                    ) {
                        Text(
                            text = "An estimate from your answers and usage, an $LIFESPAN-year lifespan and " +
                                "${WAKING_HOURS.roundToInt()} waking hours a day.",
                            color = IntroDim,
                            fontFamily = CalSansFamily,
                            fontSize = (unit.value * 0.03f).sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(unit * 0.04f))
                        AuthPill(
                            label = "Continue",
                            width = unit,
                            primary = true,
                            enabled = true,
                            loading = false,
                            dimmed = false,
                            onClick = onContinue,
                            heightFactor = 0.14f,
                            fontFactor = 0.044f,
                        )
                    }
                }
            }
        }
    }
}

/**
 * A years counter that rolls like a slot reel: the centre row is sharp and
 * bright, the rows above and below blur and dim with distance, all painted in the
 * palette gradient.
 *
 * Haptics are driven from the animation itself, once per number as it crosses the
 * centre, so every tick lines up with a number you can see. Ticks start only after
 * the reel has blurred in, firm up a little as it slows, never come closer than
 * [TICK_MIN_GAP_MS], and the landing gets one firm buzz.
 */
@Composable
private fun YearsRoller(target: Int, play: Boolean, unit: Dp) {
    val view = LocalView.current
    val from = (target - ROLL_SPAN).coerceAtLeast(0)
    val position = remember { Animatable(from.toFloat()) }
    LaunchedEffect(play) {
        if (!play || position.value == target.toFloat()) return@LaunchedEffect
        delay(ROLL_START_MS.toLong())
        var lastNumber = floor(position.value).toInt()
        var lastTickAt = 0L
        position.animateTo(target.toFloat(), tween(ROLL_MS, easing = FastOutSlowInEasing)) {
            val number = floor(value).toInt()
            if (number > lastNumber) {
                lastNumber = number            // jumping over a number still counts as passing it
                val now = SystemClock.uptimeMillis()
                // The last number is the landing; it gets the firm buzz below instead of a tick.
                if (number < target && now - lastTickAt >= TICK_MIN_GAP_MS) {
                    lastTickAt = now
                    val remaining = ((target - number) / ROLL_SPAN.toFloat()).coerceIn(0f, 1f)
                    view.rollTick(0.3f + 0.7f * (1f - remaining))
                }
            }
        }
        view.buzz(Haptic.Strong)
    }

    val rowHeight = unit * 0.2f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight * 2.9f)
            .clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        val p = position.value
        val base = floor(p).toInt()
        for (k in (base - 2)..(base + 2)) {
            if (k < 1) continue
            val offsetRows = k - p
            val distance = abs(offsetRows)
            val rowAlpha = (1f - distance * 0.62f).coerceIn(0f, 1f)
            if (rowAlpha <= 0f) continue
            val rowBlur = distance * 6f
            BasicText(
                text = if (k == 1) "1 year" else "$k years",
                style = TextStyle(
                    brush = Brush.linearGradient(AccentGradient),
                    fontSize = (unit.value * 0.14f).sp,
                    fontFamily = CalSansFamily,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier.graphicsLayer {
                    translationY = offsetRows * rowHeight.toPx()
                    alpha = rowAlpha
                    val shrink = 1f - 0.1f * distance.coerceAtMost(1f)
                    scaleX = shrink
                    scaleY = shrink
                    val radius = rowBlur.dp.toPx()
                    renderEffect = if (radius > 0.5f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        BlurEffect(radius, radius, TileMode.Decal)
                    } else {
                        null
                    }
                },
            )
        }
    }
}

private const val CUT = 0.30f // the goal every "good news" number is based on

private fun clockText(hours: Float): String {
    val m = (hours * 60).roundToInt()
    return if (m < 60) "${m}m" else "${m / 60}h ${m % 60}m"
}

@Composable
private fun GoodNews(profile: OnboardingProfile, onBack: () -> Unit, onNext: () -> Unit) {
    BackHandler(onBack = onBack)
    val view = LocalView.current
    val hours = profile.screenTimeHours
    val days = (hours * 365f / 24f * CUT).roundToInt().coerceAtLeast(1)
    val years = (hours / WAKING_HOURS * (LIFESPAN - profile.age).coerceAtLeast(1) * CUT)
        .roundToInt().coerceAtLeast(1)
    val gain = if (years == 1) "1 year" else "$years years"
    val who = if (profile.name.isBlank()) "" else "${profile.name},\n"
    val headline = "${who}Koma can help you\nwin back $gain"

    val speed = LocalRevealSpeed.current
    var phase by remember { mutableStateOf(0) }
    // True while the hold is vibrating; a buzz now would cancel that waveform.
    var holding by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(340)
        phase = 2
        delay(revealMs(headline, speed) + beat(260, speed).toLong())
        phase = 3
        if (!holding) view.buzz(Haptic.Soft)
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).glowBackground()) {
        val unit = minOf(maxWidth, maxHeight * 0.46f)
        val height = maxHeight
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        // The dock is measured, not laid over the list: on a short screen the benefits
        // scroll inside what is left, so nothing can ever overlap the button.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = unit * 0.065f)
                .padding(top = height * 0.11f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            ) {
                RevealText(
                    text = headline,
                    start = phase >= 2,
                    highlight = gain,
                    fontSize = (unit.value * 0.068f).sp,
                    lineHeight = (unit.value * 0.09f).sp,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(height * 0.055f))
                Benefit(
                    phase >= 3, 0, unit, Icons.Filled.Lock, "A lighter day",
                    "Trim 30% and your daily screen time goes from about " +
                        "${clockText(hours)} to ${clockText(hours * (1 - CUT))}.",
                )
                Benefit(
                    phase >= 3, 110, unit, Icons.Filled.Favorite, "Room for what you picked",
                    "More space for ${
                        if (profile.goal.isBlank() || profile.goal == "Something else") "what matters to you"
                        else profile.goal.lowercase()
                    }, with fewer pulls on your attention.",
                )
                Benefit(
                    phase >= 3, 220, unit, Icons.Filled.DateRange,
                    "About $days ${if (days == 1) "day" else "days"} a year",
                    "That is time in full 24-hour days, handed back to you.",
                )
                Benefit(
                    phase >= 3, 330, unit, Icons.Filled.Notifications,
                    "Fewer interruptions",
                    "One quiet pause when you drift, instead of a feed that never ends.",
                )
                Benefit(
                    phase >= 3, 440, unit, Icons.Filled.Star,
                    "More of the good stuff",
                    "The book, the walk, the person in front of you — back in the frame.",
                )
                Benefit(
                    phase >= 3, 550, unit, Icons.Filled.CheckCircle,
                    "Small wins that stay",
                    "Koma starts with the apps you picked and adjusts as the weeks go by.",
                )
                Spacer(Modifier.height(height * 0.02f))
            }

            Text(
                text = "Estimates, if you cut screen time by 30%.\nShall we shake on it?",
                color = IntroDim,
                fontFamily = CalSansFamily,
                fontSize = (unit.value * 0.037f).sp,
                lineHeight = (unit.value * 0.055f).sp,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(unit * 0.045f))
            HoldButton(
                modifier = Modifier.fillMaxWidth().height(unit * 0.14f),
                fontSize = (unit.value * 0.044f).sp,
                onHoldChange = { holding = it },
                onComplete = {
                    view.buzz(Haptic.Strong)
                    onNext()
                },
            )
            Spacer(Modifier.height(bottom + height * 0.02f))
        }
        BackArrow(maxWidth, maxHeight, alpha = { 1f }, onClick = onBack)
    }
}

@Composable
private fun Benefit(
    visible: Boolean,
    delayMillis: Int,
    unit: Dp,
    icon: ImageVector,
    title: String,
    body: String,
) {
    BlurInOut(
        visible = visible, delayMillis = delayMillis, durationIn = 420,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.fillMaxWidth().padding(bottom = unit * 0.05f)) {
            Icon(
                icon, null, tint = KomaColors.Sage,
                modifier = Modifier.padding(top = unit * 0.025f).size(unit * 0.065f),
            )
            Spacer(Modifier.width(unit * 0.045f))
            Column(Modifier.weight(1f)) {
                Text(
                    title, color = Color.White, fontFamily = CalSansFamily,
                    fontWeight = FontWeight.Bold, fontSize = (unit.value * 0.043f).sp,
                )
                Spacer(Modifier.height(unit * 0.015f))
                Text(
                    body, color = IntroDim, fontFamily = CalSansFamily,
                    fontSize = (unit.value * 0.037f).sp, lineHeight = (unit.value * 0.054f).sp,
                )
            }
        }
    }
}

/**
 * "Almost there": the permissions Koma needs. Normally one card at a time, accessibility
 * last; [combined] (the skip-intro path) puts every ask on one page with a single Continue.
 */
@Composable
private fun AccessPage(combined: Boolean = false, onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val view = LocalView.current
    val speed = LocalRevealSpeed.current

    var overlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var access by remember { mutableStateOf(accessibilityEnabled(context)) }
    var usage by remember { mutableStateOf(usageAllowed(context)) }
    var notify by remember { mutableStateOf(notificationsAllowed(context)) }
    var battery by remember { mutableStateOf(batteryUnrestricted(context)) }
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notify = notificationsAllowed(context)
    }
    var explain by remember { mutableStateOf(false) }
    var ready by remember { mutableStateOf(false) }
    var step by rememberSaveable { mutableStateOf(0) } // 0 display over apps, 1 accessibility, 2 battery

    fun refresh() {
        overlay = Settings.canDrawOverlays(context)
        access = accessibilityEnabled(context)
        usage = usageAllowed(context)
        notify = notificationsAllowed(context)
        battery = batteryUnrestricted(context)
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    BackHandler { if (explain) explain = false else onBack() }

    // Each page says how close the end is, so the last one lands as the finish.
    val title = if (combined) "Almost there…" else when (step) {
        0 -> "Almost there…"
        1 -> "Getting closer…"
        else -> "Last one…"
    }
    // One line of copy per permission, so each page explains its own ask.
    val body = if (combined) {
        "To step in when a distracting app\nopens, and to keep running\n" +
            "smoothly, Koma needs a little\naccess from you."
    } else when (step) {
        0 -> "So Koma can lay its pause\nscreen over the app you\njust opened."
        1 -> "So Koma can see which app\ncomes to the front, and pause\nit right then."
        else -> "So Android lets Koma keep\nwatching in the background\ninstead of stopping it."
    }
    // Arriving from the hold, the card and the continue land as the copy finishes.
    LaunchedEffect(Unit) {
        delay(300L + revealMs(title, speed) + revealMs(body, speed) - 250L)
        ready = true
    }
    fun askNotify() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }
        }
    }
    fun finish() {
        view.buzz(Haptic.Strong)
        onDone()
    }
    fun next() {
        if (!combined && step < 2) step += 1 else finish()
    }
    fun skip() {
        if (!combined && step < 2) step += 1 else onDone()
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).glowBackground()) {
        val unit = minOf(maxWidth, maxHeight * 0.46f)
        val height = maxHeight
        val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = unit * 0.065f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(height * if (combined) 0.13f else 0.17f))
            // Re-keys with the step, so both lines re-reveal on every permission page.
            key(step) {
                RevealText(title, fontSize = (unit.value * T_ASK).sp, delayMillis = 300)
                Spacer(Modifier.height(unit * 0.035f))
                RevealText(
                    text = body,
                    fontSize = (unit.value * 0.065f).sp,
                    lineHeight = (unit.value * 0.09f).sp,
                    delayMillis = 300 + revealMs(title, speed),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // The copy stays put; the cards scroll up and dissolve into the black under it.
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Skip path: the copy is shorter, so the first card starts right under it
                    // (the black fade over its top edge is intentional).
                    Spacer(Modifier.height(height * if (combined) 0.035f else 0.075f))
                    BlurInOut(visible = ready, keepComposed = false, modifier = Modifier.fillMaxWidth()) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (combined) {
                                AccessCard(
                                    unit, R.drawable.ic_timer, "Usage access",
                                    "Shows which apps take your time.", checked = usage,
                                ) { openUsageSettings(context) }
                                Spacer(Modifier.height(unit * 0.02f))
                                AccessCard(
                                    unit, R.drawable.ic_bell, "Notifications",
                                    "For the one quiet pause that matters.", checked = notify,
                                ) { askNotify() }
                                Spacer(Modifier.height(unit * 0.02f))
                                AccessCard(
                                    unit, R.drawable.ic_accessibility, "Accessibility",
                                    "Needed to notice when a paused app opens.", checked = access,
                                ) { explain = true }
                                Spacer(Modifier.height(unit * 0.02f))
                                AccessCard(
                                    unit, R.drawable.ic_overlay, "Display over apps",
                                    "So Koma can show its pause screen.", checked = overlay,
                                ) { openOverlaySettings(context) }
                                Spacer(Modifier.height(unit * 0.02f))
                                AccessCard(
                                    unit, R.drawable.ic_battery, "Ignore battery optimisation",
                                    "So the system does not stop Koma in the background.", checked = battery,
                                ) { requestIgnoreBattery(context) }
                            } else {
                                Crossfade(targetState = step, label = "accessCard") { which ->
                                    when (which) {
                                        0 -> AccessCard(
                                            unit, R.drawable.ic_overlay, "Display over apps",
                                            "So Koma can show its pause screen.", checked = overlay,
                                        ) { openOverlaySettings(context) }
                                        1 -> AccessCard(
                                            unit, R.drawable.ic_accessibility, "Accessibility",
                                            "Needed to notice when a paused app opens.", checked = access,
                                        ) { explain = true }
                                        else -> AccessCard(
                                            unit, R.drawable.ic_battery, "Ignore battery optimisation",
                                            "So the system does not stop Koma in the background.", checked = battery,
                                        ) { requestIgnoreBattery(context) }
                                    }
                                }
                                Spacer(Modifier.height(unit * 0.03f))
                                GateAction(
                                    unit,
                                    granted = when (step) {
                                        0 -> overlay
                                        1 -> access
                                        else -> battery
                                    },
                                    onSkip = { skip() },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(height * 0.2f))
                }
                // Black fade under the copy: cards pass through it instead of over the text.
                Box(
                    Modifier.fillMaxWidth().height(height * 0.06f)
                        .background(Brush.verticalGradient(listOf(Color.Black, Color.Transparent)))
                )
            }
        }
        BottomFade(bottom + height * 0.12f)

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = unit * 0.08f)
                .padding(bottom = bottom + height * 0.02f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(
                visible = ready,
                enter = fadeIn(tween(450)) + slideInVertically(tween(450)) { it / 3 },
            ) {
                NextPill(unit, onClick = { next() })
            }
        }

        BackArrow(maxWidth, maxHeight, alpha = { 1f }, onClick = onBack)

        AnimatedVisibility(visible = explain, enter = fadeIn(), exit = fadeOut()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .pointerInput(Unit) { detectTapGestures { explain = false } },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = unit * 0.065f)
                        .fillMaxWidth()
                        .heightIn(max = height * 0.8f)
                        .clip(RoundedCornerShape(unit * 0.08f))
                        .background(IntroButton)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .verticalScroll(rememberScrollState())
                        .padding(unit * 0.065f),
                ) {
                    Text(
                        "Why does Koma ask this?", color = Color.White, fontFamily = CalSansFamily,
                        fontSize = (unit.value * 0.055f).sp,
                    )
                    Spacer(Modifier.height(unit * 0.035f))
                    Text(
                        "Koma uses Android's Accessibility service to see which app is on " +
                            "screen, so it can pause the ones you choose.\n\n" +
                            "Koma will not:\n•  read what you type or what is inside your apps\n" +
                            "•  send your app activity off your phone",
                        color = Color(0xFFBDBDBD), fontFamily = CalSansFamily,
                        fontSize = (unit.value * 0.036f).sp, lineHeight = (unit.value * 0.054f).sp,
                    )
                    Spacer(Modifier.height(unit * 0.04f))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        DialogAction("Not now", unit, IntroDim) { explain = false }
                        DialogAction("Agree and continue", unit, KomaColors.Sage) {
                            explain = false
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessCard(
    unit: Dp,
    @DrawableRes icon: Int,
    title: String,
    body: String,
    checked: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(unit * 0.085f))
            .background(IntroButton)
            .clickable(role = Role.Switch, onClick = onClick)
            .padding(horizontal = unit * 0.055f, vertical = unit * 0.06f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), null, tint = Color.White, modifier = Modifier.size(unit * 0.065f))
        Spacer(Modifier.width(unit * 0.045f))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontFamily = CalSansFamily, fontSize = (unit.value * 0.043f).sp)
            Spacer(Modifier.height(unit * 0.01f))
            Text(
                body, color = IntroDim, fontFamily = CalSansFamily,
                fontSize = (unit.value * 0.037f).sp, lineHeight = (unit.value * 0.052f).sp,
            )
        }
        Spacer(Modifier.width(unit * 0.035f))
        Switch(checked = checked, onCheckedChange = { onClick() })
    }
}

@Composable
private fun DialogAction(label: String, unit: Dp, color: Color, onClick: () -> Unit) {
    Text(
        text = label,
        color = color,
        fontFamily = CalSansFamily,
        fontSize = (unit.value * 0.04f).sp,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = unit * 0.035f, vertical = unit * 0.035f),
    )
}

/** Koma's closing seal: leaves grow around the mark, the ring of words fades in. */
@Composable
private fun KomaSeal(onDone: () -> Unit) {
    val view = LocalView.current
    val done by rememberUpdatedState(onDone)
    val grow = remember { Animatable(0f) }
    val words = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(300)
        grow.animateTo(1f, tween(1400, easing = FastOutSlowInEasing))
        words.animateTo(1f, tween(800))
        view.buzz(Haptic.Strong)
        delay(2000)
        done()
    }
    BackHandler { } // short moment, nothing to go back to

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val seal = minOf(maxWidth * 0.68f, maxHeight * 0.4f)
        Canvas(Modifier.size(seal)) {
            val r = size.minDimension / 2
            // Thin ring that draws itself.
            drawArc(
                color = Color.White, startAngle = -90f, sweepAngle = 360f * grow.value,
                useCenter = false, topLeft = Offset(r * 0.52f, r * 0.52f),
                size = Size(r * 0.96f, r * 0.96f), style = Stroke(r * 0.015f),
            )
            // Two leaf branches climbing from the bottom.
            val shown = (grow.value * 11).toInt()
            for (side in listOf(-1f, 1f)) {
                for (i in 0 until shown) {
                    rotate(degrees = side * (12f + i * 13.5f) + 180f) {
                        for (tilt in listOf(-24f, 24f)) {
                            val pivot = Offset(center.x, center.y - r * 0.63f)
                            rotate(degrees = side * 55f + tilt, pivot = pivot) {
                                drawOval(
                                    Color.White,
                                    topLeft = Offset(pivot.x - r * 0.022f, pivot.y - r * 0.1f),
                                    size = Size(r * 0.044f, r * 0.11f),
                                )
                            }
                        }
                    }
                }
            }
            // Circular lettering.
            val canvas = drawContext.canvas.nativeCanvas
            val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                alpha = (255 * words.value).toInt()
                textSize = r * 0.11f
                typeface = android.graphics.Typeface.create(
                    android.graphics.Typeface.SERIF, android.graphics.Typeface.BOLD,
                )
                textAlign = android.graphics.Paint.Align.CENTER
                letterSpacing = 0.18f
            }
            fun arc(text: String, radius: Float, start: Float, sweep: Float) {
                val path = android.graphics.Path().apply {
                    addArc(
                        center.x - radius, center.y - radius,
                        center.x + radius, center.y + radius, start, sweep,
                    )
                }
                canvas.drawTextOnPath(text, path, 0f, 0f, paint)
            }
            arc("KEEP WHAT MATTERS", r * 0.84f, 180f, 180f)       // top, clockwise
            arc("• A QUIETER MIND •", r * 0.91f, 180f, -180f)     // bottom, upright
        }
        Image(
            painterResource(R.drawable.koma_mark), "Koma",
            Modifier.size(seal * 0.34f).graphicsLayer { alpha = grow.value },
        )
    }
}

// ── Usage data ──────────────────────────────────────────────────────────────
// Needs PACKAGE_USAGE_STATS and a launcher <queries> entry in AndroidManifest.xml.

private data class UsageReport(val dailyHours: Float, val apps: List<AppUse>)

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
            android.content.pm.PackageManager.PERMISSION_GRANTED
        )
}.getOrDefault(false)

/**
 * Foreground time per app between [start] and [end], from the event log.
 *
 * Sessions that began before the window are clipped to it, sessions still open are
 * counted up to now, and a session ends on pause *or* stop — plenty of phones never
 * send the pause when the screen turns off, which is where the old numbers went wrong.
 * Aggregated stats are only a fallback for when the event log is empty.
 */
private class UsageWindow(val ms: Map<String, Long>, val days: Int)

private fun usageWindow(manager: UsageStatsManager, start: Long, end: Long): UsageWindow = runCatching {
    val events = manager.queryEvents(start - 2 * 3_600_000L, end)
    val open = HashMap<String, Long>()
    val total = HashMap<String, Long>()
    val dayKeys = HashSet<Long>()
    val event = UsageEvents.Event()
    while (events.hasNextEvent()) {
        events.getNextEvent(event)
        val pkg = event.packageName ?: continue
        dayKeys.add(event.timeStamp / 86_400_000L)
        when (event.eventType) {
            UsageEvents.Event.ACTIVITY_RESUMED -> open[pkg] = maxOf(event.timeStamp, start)
            UsageEvents.Event.ACTIVITY_PAUSED, UsageEvents.Event.ACTIVITY_STOPPED ->
                open.remove(pkg)?.let { from ->
                    total[pkg] = (total[pkg] ?: 0L) + (event.timeStamp - from).coerceAtLeast(0L)
                }
        }
    }
    // Whatever is still in front has been running until now.
    open.forEach { (pkg, from) -> total[pkg] = (total[pkg] ?: 0L) + (end - from).coerceAtLeast(0L) }
    val clean = total.filterValues { it > 0L }
    if (clean.isEmpty()) UsageWindow(statsWindow(manager, start, end), 1)
    else UsageWindow(clean, dayKeys.size.coerceIn(1, 7))
}.getOrElse { UsageWindow(statsWindow(manager, start, end), 1) }

/** Fallback: aggregate stats, visible time on Android 10+. */
private fun statsWindow(manager: UsageStatsManager, start: Long, end: Long): Map<String, Long> =
    runCatching {
        manager.queryUsageStats(UsageStatsManager.INTERVAL_BEST, start, end).orEmpty().mapNotNull { stat ->
            val ms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) stat.totalTimeVisible
            else stat.totalTimeInForeground
            if (ms > 0L) stat.packageName to ms else null
        }.toMap()
    }.getOrDefault(emptyMap())

/** Reads the last 7 days of foreground time. Call off the main thread. Data stays on the phone. */
private fun loadUsage(context: Context): UsageReport? = runCatching {
    if (!usageAllowed(context)) return@runCatching null
    val pm = context.packageManager
    val home = pm.resolveActivity(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0,
    )?.activityInfo?.packageName
    val manager = context.getSystemService(UsageStatsManager::class.java)
    val now = System.currentTimeMillis()
    val midnight = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }.timeInMillis
    val week = usageWindow(manager, now - 7 * 86_400_000L, now)
    val today = usageWindow(manager, midnight, now).ms
    val real = week.ms.filterKeys { pkg ->
        pkg != home && pkg != context.packageName && pm.getLaunchIntentForPackage(pkg) != null
    }
    if (real.isEmpty()) return@runCatching null
    val apps = real.entries.sortedByDescending { it.value }.take(8).map { (pkg, ms) ->
        val info = pm.getApplicationInfo(pkg, 0)
        val bitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
        pm.getApplicationIcon(info).apply { setBounds(0, 0, 144, 144) }
            .draw(android.graphics.Canvas(bitmap))
        AppUse(
            pkg, pm.getApplicationLabel(info).toString(), bitmap.asImageBitmap(),
            ((today[pkg] ?: 0L) / 60_000).toInt(), ms,
        )
    }
    UsageReport(real.values.sum() / week.days / 3_600_000f, apps)
}.getOrNull()

/** Launchable apps for the phone mock's home screen, heaviest usage first. */
private fun loadHomeApps(context: Context): List<AppUse> = runCatching {
    val pm = context.packageManager
    val used = loadUsage(context)?.apps.orEmpty()
    val seen = used.mapTo(HashSet()) { it.pkg }
    val rest = pm.queryIntentActivities(
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0,
    ).asSequence()
        .map { it.activityInfo.applicationInfo }
        .filter { it.packageName != context.packageName && seen.add(it.packageName) }
        .take(20)
        .map { info ->
            val bitmap = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
            pm.getApplicationIcon(info).apply { setBounds(0, 0, 144, 144) }
                .draw(android.graphics.Canvas(bitmap))
            AppUse(info.packageName, pm.getApplicationLabel(info).toString(), bitmap.asImageBitmap(), 0, 0L)
        }
        .toList()
    (used + rest).take(20)
}.getOrDefault(emptyList())

/** The usage access ask on the review step. [onSettled] fires on Done or Skip. */
@Composable
private fun UsageGate(unit: Dp, onSettled: () -> Unit) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var allowed by remember { mutableStateOf(usageAllowed(context)) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) allowed = usageAllowed(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(allowed) { if (allowed) onSettled() }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RevealText(
            text = "For an honest report, let me peek at your screen time. It is read on this phone.",
            fontSize = (unit.value * T_SMALL).sp,
            lineHeight = (unit.value * T_SMALL * 1.3f).sp,
            delayMillis = 120,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(unit * 0.06f))
        AccessCard(
            unit, R.drawable.ic_overlay, "Usage access", "Shows which apps take your time.",
            checked = allowed,
        ) { openUsageSettings(context) }
        Spacer(Modifier.height(unit * 0.02f))
        GateAction(unit, granted = allowed, onSkip = onSettled)
    }
}

/**
 * What sits under a permission card: a shining "Skip" until the permission is on,
 * then a small lime → aqua "Allowed" chip. The chip is a status, not a button —
 * the page's own Continue is the only thing that moves you forward.
 */
@Composable
private fun GateAction(
    unit: Dp,
    granted: Boolean,
    onSkip: () -> Unit,
    skipLabel: String = "Skip for now",
) {
    Box(Modifier.height(unit * 0.14f), contentAlignment = Alignment.Center) {
        if (granted) {
            Row(
                modifier = Modifier
                    .height(unit * 0.11f)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(AccentGradient))
                    .padding(horizontal = unit * 0.07f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Done, null,
                    tint = Color.Black, modifier = Modifier.size(unit * 0.045f),
                )
                Spacer(Modifier.width(unit * 0.02f))
                Text(
                    "Allowed", color = Color.Black, fontFamily = CalSansFamily,
                    fontWeight = FontWeight.Medium, fontSize = (unit.value * 0.038f).sp,
                )
            }
        } else {
            ShimmerText(
                text = skipLabel,
                fontSize = (unit.value * 0.04f).sp,
                color = IntroDim,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onSkip)
                    .padding(horizontal = unit * 0.05f, vertical = unit * 0.035f),
            )
        }
    }
}

private fun speedLabel(speed: Float): String =
    if (speed % 1f == 0f) "${speed.toInt()}x" else "${speed}x"

/**
 * Skip, the way the Lutea nav tabs shine: a soft reflection sits on the top half of
 * the glyphs, and a diagonal band of light sweeps across them on a loop. Both are
 * painted with SrcAtop inside one offscreen layer, so only the letters catch light.
 */
@Composable
private fun ShimmerText(
    text: String,
    fontSize: TextUnit,
    color: Color = Color.White,
    gradient: List<Color>? = null,
    modifier: Modifier = Modifier,
) {
    val shift by rememberInfiniteTransition(label = "shimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "shimmerShift",
    )
    Text(
        text = text,
        style = if (gradient != null) {
            TextStyle(
                brush = Brush.linearGradient(gradient),
                fontFamily = CalSansFamily,
                fontSize = fontSize,
            )
        } else {
            TextStyle(color = color, fontFamily = CalSansFamily, fontSize = fontSize)
        },
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                // Light sitting on the top half, like glass catching a window.
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.White.copy(alpha = 0.34f),
                        0.42f to Color.White.copy(alpha = 0.16f),
                        0.5f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
                // The glint: one diagonal band, left to right, forever.
                val band = size.height * 1.15f
                val x = -band + (size.width + band * 2f) * shift
                drawRect(
                    brush = Brush.linearGradient(
                        0f to Color.Transparent,
                        0.5f to Color.White.copy(alpha = 0.85f),
                        1f to Color.Transparent,
                        start = Offset(x, 0f),
                        end = Offset(x + band, size.height * 0.6f),
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
    )
}

// ── Shared page frame with back arrow ───────────────────────────────────────

@Composable
private fun Stage(
    onBack: () -> Unit,
    content: @Composable BoxScope.(unit: Dp, height: Dp) -> Unit,
) {
    BackHandler(onBack = onBack)
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black).glowBackground()) {
        val unit = minOf(maxWidth, maxHeight * 0.46f)
        val height = maxHeight
        Box(Modifier.fillMaxSize()) { content(unit, height) }
        BackArrow(maxWidth, maxHeight, alpha = { 1f }, modifier = Modifier.align(Alignment.TopStart), onClick = onBack)
    }
}

/** Black scrim over the system navigation area, so the page's bottom edge fades out. */
@Composable
private fun BoxScope.BottomFade(height: Dp) {
    Box(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(height)
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black, Color.Black)))
    )
}

@Composable
private fun NextPill(unit: Dp, label: String = "Continue", onClick: () -> Unit) {
    AuthPill(
        label = label, width = unit, primary = true, enabled = true, loading = false, dimmed = false,
        onClick = onClick, heightFactor = 0.14f, fontFactor = 0.044f,
    )
}

@Composable
private fun Words(text: String, size: Float, color: Color = Color.White, modifier: Modifier = Modifier) {
    Text(
        text, modifier = modifier, color = color, fontFamily = CalSansFamily, textAlign = TextAlign.Center,
        fontSize = size.sp, lineHeight = (size * 1.3f).sp,
    )
}

private fun yearsBack(p: OnboardingProfile): Int =
    (p.screenTimeHours / WAKING_HOURS * (LIFESPAN - p.age).coerceAtLeast(1) * CUT).roundToInt().coerceAtLeast(1)

// ── Good news ───────────────────────────────────────────────────────────────

@Composable
private fun NewsPage(profile: OnboardingProfile, onBack: () -> Unit, onNext: () -> Unit) = Stage(onBack) { unit, height ->
    var phase by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { delay(200); phase = 1; delay(1200); phase = 2; delay(2200); phase = 3 }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The reel shrinks with the screen so the copy above and below always fits.
    val reel = minOf(unit * 1.35f, height * 0.42f)

    // Measured, not laid over: the copy scrolls inside what the dock leaves.
    Column(
        Modifier.fillMaxSize().padding(horizontal = unit * 0.08f),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Centred in the room the dock leaves, so the copy sits as far from the top as the bottom.
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RevealText("Now the bright side. With Koma\nyou could take back", fontSize = (unit.value * 0.056f).sp,
                    lineHeight = (unit.value * 0.073f).sp, start = phase >= 1)
                Spacer(Modifier.height(height * 0.025f))
                BlurInOut(visible = phase >= 2) { YearsRoller(yearsBack(profile), phase >= 2, reel) }
                Spacer(Modifier.height(height * 0.025f))
                RevealText("of waking life from the scroll,\nand spend it on the things\nyou keep meaning to do.",
                    fontSize = (unit.value * 0.056f).sp, lineHeight = (unit.value * 0.073f).sp, start = phase >= 3)
            }
        }
        BlurInOut(
            visible = phase >= 3, delayMillis = 800, keepComposed = false,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Words("An estimate, assuming you trim screen time by 30%.", unit.value * 0.034f, IntroDim)
                Spacer(Modifier.height(unit * 0.06f))
                NextPill(unit, onClick = onNext)
            }
        }
        Spacer(Modifier.height(nav + height * 0.02f))
    }
}

// ── Phone mockup (works for any app) ────────────────────────────────────────
// One shared phone frame. Its screens are built from the person's own apps, their
// real icons and names, so nothing here is tied to one particular app.

/** One installed app as the usage step saw it. */
internal data class AppUse(
    val pkg: String,
    val label: String,
    val icon: ImageBitmap,
    val todayMin: Int,
    val weekMs: Long,
)

/** Width / height of the phone. */
private const val KOMA_PHONE_ASPECT = 0.47f
/** Part of the phone's width kept clear at the top for the status bar and camera pill. */
private const val KOMA_PHONE_TOP_INSET = 0.17f
/** How many of the most-used apps are picked to begin with. */
private const val PICKED_APPS = 6

private val PhoneBody = Color(0xFF0C0C0E)
private val PhoneRing = Color(0xFF3A3A3F)
private val PhoneSkeleton = Color.White.copy(alpha = 0.09f)
private val PhoneAccentFallback = Color(0xFF7A7A85)

/**
 * Where the phone sits and where the black fade starts and ends.
 *
 * The phone is wide and tall, so its lower part runs off the bottom of the screen.
 * The fade starts 40% of the way down the phone and is solid black by the time it
 * reaches the Continue button, so roughly the bottom 40% of the phone is hidden.
 */
private class PhoneLayout(val width: Dp, val top: Dp, val fadeTop: Dp, val solidFrom: Dp)

private fun komaPhoneLayout(unit: Dp, screenHeight: Dp, top: Dp, bottomUi: Dp): PhoneLayout {
    val w = minOf(unit * 0.9f, (screenHeight - top) / 0.6f * KOMA_PHONE_ASPECT)
    val h = w / KOMA_PHONE_ASPECT
    val fadeTop = top + h * 0.40f
    val solidFrom = maxOf(minOf(top + h * 0.70f, screenHeight - bottomUi), fadeTop + 48.dp)
    return PhoneLayout(w, top, fadeTop, solidFrom)
}

/** Black that rises from the bottom of the screen and covers the lower part of the phone. */
@Composable
private fun BoxScope.KomaPhoneFade(
    screenHeight: Dp,
    fadeTop: Dp,
    solidFrom: Dp,
    blockTouches: Boolean = false,
) {
    val total = (screenHeight - fadeTop).coerceAtLeast(1.dp)
    val solid = ((solidFrom - fadeTop) / total).coerceIn(0.05f, 0.98f)
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(total)
            .background(
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    solid * 0.45f to Color.Black.copy(alpha = 0.45f),
                    solid * 0.80f to Color.Black.copy(alpha = 0.85f),
                    solid to Color.Black,
                    1f to Color.Black,
                )
            )
    )
    // Only the solid part blocks taps; rows still showing through the gradient stay usable.
    if (blockTouches) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height((screenHeight - solidFrom).coerceAtLeast(1.dp))
                .pointerInput(Unit) { detectTapGestures { } },
        )
    }
}

/** The phone itself: body, rounded screen, status bar and camera pill. [content] draws inside the screen. */
@Composable
private fun KomaPhone(
    width: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.(w: Dp) -> Unit,
) {
    val height = width / KOMA_PHONE_ASPECT
    val corner = width * 0.13f
    val bezel = width * 0.026f
    Box(
        modifier = modifier
            .size(width, height)
            .clip(RoundedCornerShape(corner))
            .background(PhoneBody),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(bezel)
                .clip(RoundedCornerShape(corner - bezel))
                .background(Color.Black),
        ) {
            content(width)
            KomaPhoneStatusBar(width)
        }
        // The frame ring goes last so nothing inside can cover it.
        Box(Modifier.fillMaxSize().border(width * 0.012f, PhoneRing, RoundedCornerShape(corner)))
    }
}

@Composable
private fun BoxScope.KomaPhoneStatusBar(w: Dp) {
    val tint = Color.White.copy(alpha = 0.9f)
    Row(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(horizontal = w * 0.075f)
            .padding(top = w * 0.045f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("9:41", color = tint, fontFamily = CalSansFamily, fontSize = (w.value * 0.042f).sp)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(w * 0.008f)) {
            for (i in 1..4) {
                Box(
                    Modifier
                        .width(w * 0.012f)
                        .height(w * (0.01f + 0.008f * i))
                        .clip(RoundedCornerShape(50))
                        .background(tint),
                )
            }
        }
        Spacer(Modifier.width(w * 0.03f))
        Box(Modifier.width(w * 0.06f).height(w * 0.03f).clip(RoundedCornerShape(w * 0.01f)).background(tint))
    }
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .padding(top = w * 0.03f)
            .width(w * 0.26f)
            .height(w * 0.07f)
            .clip(CircleShape)
            .background(Color(0xFF161618)),
    )
}

/** A soft grey bar standing in for a line of text. */
@Composable
private fun KomaBone(width: Dp, height: Dp) {
    Box(Modifier.size(width, height).clip(RoundedCornerShape(50)).background(PhoneSkeleton))
}

/** One colour taken from an app's icon, so the sample feed echoes whichever app it is about. */
private fun iconAccent(icon: ImageBitmap): Color = runCatching {
    val bmp = icon.asAndroidBitmap()
    val hsv = FloatArray(3)
    val weight = FloatArray(12)
    val hueSum = FloatArray(12)
    val count = IntArray(12)
    var y = 0
    while (y < bmp.height) {
        var x = 0
        while (x < bmp.width) {
            val px = bmp.getPixel(x, y)
            if (android.graphics.Color.alpha(px) > 200) {
                android.graphics.Color.colorToHSV(px, hsv)
                if (hsv[1] > 0.35f && hsv[2] > 0.25f) {
                    val bucket = (hsv[0] / 30f).toInt().coerceIn(0, 11)
                    weight[bucket] += hsv[1] * hsv[2]
                    hueSum[bucket] += hsv[0]
                    count[bucket] += 1
                }
            }
            x += 6
        }
        y += 6
    }
    val best = weight.indices.maxByOrNull { weight[it] } ?: 0
    if (count[best] == 0) PhoneAccentFallback else Color.hsv(hueSum[best] / count[best], 0.75f, 0.95f)
}.getOrDefault(PhoneAccentFallback)

/**
 * What the phone shows for each "How it works" scene:
 *  0 · the home screen, with the most-used app picked out
 *  1 · a generic scrolling feed under that app's name and icon
 *  2 · the home screen, the app gets locked, is tapped and opens on its blocked screen
 *  3 · the same feed dimmed, with Koma's nudge sliding in on top
 */
@Composable
private fun KomaPhoneScenes(apps: List<AppUse>, focus: AppUse?, scene: Int, w: Dp) {
    val dim by animateFloatAsState(if (scene == 3) 0.3f else 1f, tween(700), label = "feedDim")
    // Keyed by the scene itself, so a scene that is fading out keeps its own content.
    Crossfade(
        targetState = scene,
        modifier = Modifier.fillMaxSize(),
        animationSpec = tween(450),
        label = "phoneScene",
    ) { s ->
        when (s) {
            0 -> KomaPhoneHome(apps, focus, locked = false, w = w)
            2 -> KomaPhoneBlockedDemo(apps, focus, w)
            else -> KomaPhoneFeed(focus, moving = s == 1, dim = dim, w = w)
        }
    }
}

private fun blockedEase(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * The home screen, then: lock → tap → the app opens full screen on its blocked page.
 * The opening is a circle that grows from the icon (same trick as a real app launch):
 * it starts exactly icon-sized, round, in the icon's colour, and ends as the full screen.
 */
@Composable
private fun KomaPhoneBlockedDemo(apps: List<AppUse>, focus: AppUse?, w: Dp) {
    val view = LocalView.current
    var locked by remember { mutableStateOf(false) }
    val tap = remember { Animatable(0f) }
    val open = remember { Animatable(0f) }
    val accent = remember(focus?.pkg) { focus?.icon?.let { iconAccent(it) } ?: PhoneAccentFallback }
    val showBlocked by remember { derivedStateOf { open.value > 0.3f } }

    LaunchedEffect(focus?.pkg) {
        delay(400)
        locked = true
        view.buzz(Haptic.Soft)
        if (focus == null) return@LaunchedEffect
        delay(1080)
        view.buzz(Haptic.Tick)
        launch { tap.animateTo(1f, tween(460, easing = LinearOutSlowInEasing)) }
        delay(180)
        open.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Where the first icon sits on the home grid (KomaPhoneHome puts the focus app first).
        val cell = (maxWidth - w * 0.08f) / 4f
        val iconSize = w * 0.17f
        val cx = w * 0.04f + cell / 2f
        val cy = w * (KOMA_PHONE_TOP_INSET + 0.05f) + iconSize / 2f

        KomaPhoneHome(apps, focus, locked, w)

        if (focus != null) {
            // The tap: a soft disc and ring spreading out of the icon.
            val r = iconSize * 0.75f
            Box(
                Modifier
                    .offset(x = cx - r, y = cy - r)
                    .size(r * 2f)
                    .graphicsLayer {
                        val t = tap.value
                        val s = 0.5f + 0.9f * t
                        scaleX = s
                        scaleY = s
                        alpha = if (t <= 0f || t >= 1f) 0f else (1f - t) * 0.6f
                    }
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(w * 0.006f, Color.White, CircleShape),
            )

            // The app opening: grows out of the icon until it is the whole screen.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = open.value
                        alpha = if (p <= 0f) 0f else 1f
                        transformOrigin = TransformOrigin(cx.toPx() / size.width, cy.toPx() / size.height)
                        val sx = iconSize.toPx() / size.width
                        val sy = iconSize.toPx() / size.height
                        scaleX = sx + (1f - sx) * p
                        scaleY = sy + (1f - sy) * p
                        // 50% corners on a screen-shaped box, squeezed to icon size, is a circle.
                        shape = RoundedCornerShape(percent = (50 - 44 * p).toInt())
                        clip = true
                    }
                    .background(Color(0xFF08080B))
                    .background(Brush.verticalGradient(listOf(accent.copy(alpha = 0.42f), Color.Transparent)))
                    // Starts as the icon's own colour so the circle reads as the icon itself.
                    .drawBehind { drawRect(accent, alpha = (1f - open.value * 2.2f).coerceIn(0f, 1f)) },
            )

            if (showBlocked) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = blockedEase((open.value - 0.35f) / 0.5f) },
                ) {
                    KomaBlockedContent(focus, accent, w)
                }
            }
        }
    }
}

/** The blocked page itself: glow, logo with a frosted lower third, lock, message, countdown. */
@Composable
private fun KomaBlockedContent(app: AppUse, accent: Color, w: Dp) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val iconIn = remember { Animatable(0f) }
    val lockIn = remember { Animatable(0f) }
    val shake = remember { Animatable(1f) } // 1 = at rest
    var seconds by remember { mutableStateOf(15 * 60) }

    fun wiggle() {
        scope.launch {
            shake.snapTo(0f)
            shake.animateTo(1f, tween(700, easing = LinearEasing))
        }
    }

    LaunchedEffect(Unit) {
        launch { iconIn.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 160f)) }
        delay(420)
        launch { lockIn.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 420f)) }
        delay(160)
        view.buzz(Haptic.Strong) // the lock lands
        wiggle()
    }
    LaunchedEffect(Unit) {
        while (seconds > 0) {
            delay(1000)
            seconds -= 1
        }
    }

    val inf = rememberInfiniteTransition(label = "blocked")
    val drift by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Reverse), label = "drift",
    )
    val pulse by inf.animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "pulse",
    )
    val bob by inf.animateFloat(
        -1f, 1f, infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "bob",
    )

    val iconSize = w * 0.30f
    val lockSize = w * 0.10f

    Box(Modifier.fillMaxSize()) {
        // Two slow colour glows that drift about behind everything.
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val a = size.width
                    val c1 = Offset(a * (0.25f + 0.5f * drift), a * 0.45f)
                    drawCircle(
                        Brush.radialGradient(listOf(accent.copy(alpha = 0.38f), Color.Transparent), c1, a * 0.8f),
                        radius = a * 0.8f, center = c1,
                    )
                    val c2 = Offset(a * (0.85f - 0.55f * drift), a * 0.95f)
                    drawCircle(
                        Brush.radialGradient(listOf(SkipGradient[1].copy(alpha = 0.22f), Color.Transparent), c2, a * 0.7f),
                        radius = a * 0.7f, center = c2,
                    )
                },
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(top = w * (KOMA_PHONE_TOP_INSET + 0.035f)),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(iconSize), contentAlignment = Alignment.Center) {
                // Rings pulsing out from behind the logo, once the lock has landed.
                Box(
                    Modifier
                        .fillMaxSize()
                        .drawBehind {
                            for (k in 0..1) {
                                val ph = (pulse + k * 0.5f) % 1f
                                drawCircle(
                                    accent,
                                    radius = size.minDimension / 2f * (1f + 0.7f * ph),
                                    alpha = (1f - ph) * 0.28f * lockIn.value.coerceIn(0f, 1f),
                                    style = Stroke(width = 1.5.dp.toPx()),
                                )
                            }
                        },
                )
                // Logo + lock, together, so the "no" shake moves them as one.
                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 0.72f + 0.28f * iconIn.value
                            scaleX = s
                            scaleY = s
                            alpha = iconIn.value.coerceIn(0f, 1f)
                            val k = shake.value
                            val wob = sin(k * 6f * PI.toFloat()) * (1f - k)
                            rotationZ = wob * 9f
                            translationX = wob * 6.dp.toPx()
                            translationY = bob * 3.dp.toPx()
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            view.buzz(Haptic.Soft)
                            wiggle()
                        },
                ) {
                    KomaBlockedLogo(app, w)
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = lockSize / 2f)
                            .graphicsLayer {
                                val l = lockIn.value
                                val s = 1f + 0.9f * (1f - l)
                                scaleX = s
                                scaleY = s
                                alpha = l.coerceIn(0f, 1f)
                                translationY = -(1f - l) * 18.dp.toPx()
                            }
                            .size(lockSize)
                            .clip(CircleShape)
                            .background(Color(0xFF16121F))
                            .border(w * 0.005f, Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Lock, null, tint = KomaColors.Sage,
                            modifier = Modifier.size(lockSize * 0.52f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(lockSize / 2f + w * 0.045f))
            Box(Modifier.fillMaxWidth().padding(horizontal = w * 0.08f), Alignment.TopCenter) {
                RevealText(
                    "${app.label} is blocked",
                    fontSize = (w.value * 0.066f).sp,
                    lineHeight = (w.value * 0.084f).sp,
                    delayMillis = 450,
                )
            }
            Spacer(Modifier.height(w * 0.015f))
            BlurInOut(
                visible = true,
                delayMillis = 1100,
                maxBlur = 8.dp,
                rise = 6.dp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = w * 0.1f),
            ) {
                Words("Koma is keeping it closed for now.", w.value * 0.037f, IntroDim)
            }
            Spacer(Modifier.height(w * 0.03f))
            BlurInOut(visible = true, delayMillis = 1400, maxBlur = 8.dp, rise = 6.dp) {
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .padding(horizontal = w * 0.045f, vertical = w * 0.024f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .size(w * 0.02f)
                            .graphicsLayer {
                                alpha = 0.4f + 0.6f * ((sin(pulse * 2f * PI.toFloat()) + 1f) / 2f)
                            }
                            .clip(CircleShape)
                            .background(KomaColors.Sage),
                    )
                    Spacer(Modifier.width(w * 0.025f))
                    Text(
                        "Opens again in %d:%02d".format(seconds / 60, seconds % 60),
                        color = Color.White,
                        fontFamily = CalSansFamily,
                        fontSize = (w.value * 0.036f).sp,
                    )
                }
            }
        }
    }
}

/**
 * The app's logo, big. The top is sharp; the lower third is a blurred copy that fades
 * towards the bottom, so the logo seems to dissolve into frosted glass under the lock.
 * (Below Android 12 the blur is skipped and the logo just fades out at the bottom.)
 */
@Composable
private fun KomaBlockedLogo(app: AppUse, w: Dp) {
    Box(Modifier.fillMaxSize()) {
        Image(
            app.icon, null,
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(0f to Color.Black, 0.5f to Color.Black, 0.8f to Color.Transparent),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .clip(CircleShape),
        )
        Image(
            app.icon, null,
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            0.75f to Color.Black,
                            1f to Color.Black.copy(alpha = 0.55f),
                        ),
                        blendMode = BlendMode.DstIn,
                    )
                }
                .blur(w * 0.026f, BlurredEdgeTreatment(CircleShape)),
        )
    }
}

@Composable
private fun KomaPhoneHome(apps: List<AppUse>, focus: AppUse?, locked: Boolean, w: Dp) {
    val ordered = remember(apps, focus) {
        (if (focus == null) apps else listOf(focus) + apps.filter { it.pkg != focus.pkg }).take(20)
    }
    // Everything else dims a moment after the scene appears, so the eye lands on the focus app.
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(800); settled = true }
    val dim by animateFloatAsState(if (settled) 0.3f else 1f, tween(700), label = "homeDim")
    val ring by rememberInfiniteTransition(label = "homeRing").animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "homeRingAlpha",
    )
    val slots: List<AppUse?> = if (ordered.isEmpty()) List(20) { null } else ordered

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = w * 0.04f)
            .padding(top = w * (KOMA_PHONE_TOP_INSET + 0.05f)),
        verticalArrangement = Arrangement.spacedBy(w * 0.045f),
    ) {
        slots.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                for (i in 0 until 4) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        if (i < row.size) {
                            val app = row[i]
                            KomaHomeIcon(
                                app = app,
                                focused = focus != null && app?.pkg == focus.pkg,
                                locked = locked,
                                dim = dim,
                                ring = ring,
                                w = w,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KomaHomeIcon(
    app: AppUse?, focused: Boolean, locked: Boolean, dim: Float, ring: Float, w: Dp,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer { alpha = if (focused) 1f else dim },
    ) {
        Box(Modifier.size(w * 0.17f)) {
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (focused) {
                            Modifier
                                .border(
                                    w * 0.01f,
                                    KomaColors.Sage.copy(alpha = if (locked) 0.9f else ring),
                                    CircleShape,
                                )
                                .padding(w * 0.014f)
                        } else Modifier
                    )
                    .clip(CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (app != null) {
                    Image(app.icon, null, Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize().background(PhoneSkeleton))
                }
            }
            if (locked && focused) {
                Box(
                    Modifier
                        .align(Alignment.TopStart)
                        .offset(x = -w * 0.012f, y = -w * 0.012f)
                        .size(w * 0.068f)
                        .clip(CircleShape)
                        .background(Color(0xFF16121F))
                        .border(w * 0.004f, Color.White.copy(alpha = 0.18f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Filled.Lock, null, tint = KomaColors.Sage,
                        modifier = Modifier.size(w * 0.04f),
                    )
                }
            }
        }
        Spacer(Modifier.height(w * 0.014f))
        Text(
            text = app?.label.orEmpty(),
            color = Color.White,
            fontFamily = CalSansFamily,
            fontSize = (w.value * 0.034f).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** A made-up feed that scrolls forever. It looks like any feed or inbox, so it suits any app. */
@Composable
private fun KomaPhoneFeed(app: AppUse?, moving: Boolean, dim: Float, w: Dp) {
    val accent = remember(app?.pkg) { app?.icon?.let { iconAccent(it) } ?: PhoneAccentFallback }
    val scroll = remember { Animatable(0f) }
    LaunchedEffect(moving) {
        if (moving) {
            while (true) {
                scroll.animateTo(scroll.value + 1f, tween(6500, easing = LinearEasing))
            }
        }
    }
    val cardH = w * 0.98f
    val header = w * (KOMA_PHONE_TOP_INSET + 0.14f)

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = dim }) {
        Box(Modifier.fillMaxSize().padding(top = header).clipToBounds()) {
            // Identical cards, shifted by exactly one card each loop, so the scroll never visibly restarts.
            Box(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationY = -(scroll.value % 1f) * cardH.toPx() },
            ) {
                for (i in 0..3) {
                    KomaFeedCard(w, cardH, accent, Modifier.offset(y = cardH * i))
                }
            }
        }
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(header).background(Color.Black)) {
            Row(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(w * 0.14f)
                    .padding(horizontal = w * 0.05f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (app != null) {
                    Image(app.icon, null, Modifier.size(w * 0.085f).clip(CircleShape))
                } else {
                    Box(Modifier.size(w * 0.085f).clip(CircleShape).background(accent))
                }
                Spacer(Modifier.width(w * 0.03f))
                Text(
                    text = app?.label ?: "Your app",
                    color = Color.White,
                    fontFamily = CalSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (w.value * 0.056f).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.size(w * 0.05f).clip(CircleShape).background(PhoneSkeleton))
                Spacer(Modifier.width(w * 0.03f))
                Box(Modifier.size(w * 0.05f).clip(CircleShape).background(PhoneSkeleton))
            }
        }
    }
}

@Composable
private fun KomaFeedCard(w: Dp, cardH: Dp, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .height(cardH)
            .padding(horizontal = w * 0.05f),
        verticalArrangement = Arrangement.spacedBy(w * 0.03f),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(w * 0.5f)
                .clip(RoundedCornerShape(w * 0.04f))
                .background(Brush.linearGradient(listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.1f)))),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(w * 0.08f).clip(CircleShape).background(PhoneSkeleton))
            Spacer(Modifier.width(w * 0.03f))
            Column(verticalArrangement = Arrangement.spacedBy(w * 0.015f)) {
                KomaBone(w * 0.5f, w * 0.03f)
                KomaBone(w * 0.3f, w * 0.024f)
            }
        }
        repeat(2) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(w * 0.1f).clip(CircleShape).background(PhoneSkeleton))
                Spacer(Modifier.width(w * 0.03f))
                Column(verticalArrangement = Arrangement.spacedBy(w * 0.018f)) {
                    KomaBone(w * 0.45f, w * 0.028f)
                    KomaBone(w * 0.62f, w * 0.024f)
                }
            }
        }
    }
}

/** Koma's nudge, sliding down over the dimmed feed. */
@Composable
private fun BoxScope.KomaPhoneNudge(app: AppUse?, w: Dp) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(350)
        enter.animateTo(1f, tween(650, easing = LinearOutSlowInEasing))
    }
    val name = app?.label ?: "this app"
    val minutes = app?.todayMin ?: 0
    val body = if (minutes > 0) {
        "You have had ${clockText(minutes / 60f)} of $name today. Stretch, sip some water?"
    } else {
        "You have been on $name for a while. Stretch, sip some water?"
    }
    val shape = RoundedCornerShape(w * 0.075f)
    Row(
        Modifier
            .align(Alignment.TopCenter)
            .padding(top = w * (KOMA_PHONE_TOP_INSET + 0.015f))
            .padding(horizontal = w * 0.035f)
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.value
                translationY = -(1f - enter.value) * 40.dp.toPx()
            }
            .clip(shape)
            .background(Brush.linearGradient(SkipGradient))
            .border(w * 0.004f, Color.White.copy(alpha = 0.28f), shape)
            .padding(w * 0.04f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(w * 0.1f).clip(CircleShape).background(Color(0xFF16121F)),
            contentAlignment = Alignment.Center,
        ) {
            Image(painterResource(R.drawable.koma_mark), null, Modifier.size(w * 0.072f))
        }
        Spacer(Modifier.width(w * 0.035f))
        Column {
            Text(
                "Look up for a second • now",
                color = Color(0xFF16121F), fontFamily = CalSansFamily, fontWeight = FontWeight.Medium,
                fontSize = (w.value * 0.042f).sp,
            )
            Spacer(Modifier.height(w * 0.008f))
            Text(
                body,
                color = Color(0xFF2A2540), fontFamily = CalSansFamily,
                fontSize = (w.value * 0.037f).sp, lineHeight = (w.value * 0.05f).sp,
            )
        }
    }
}

// ── Most used apps ──────────────────────────────────────────────────────────

@Composable
private fun AppsPage(
    apps: List<AppUse>, removed: List<String>, onRemove: (String) -> Unit,
    onBack: () -> Unit, onNext: () -> Unit, onReload: () -> Unit,
) = Stage(onBack) { unit, height ->
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(usageAllowed(context)) }
    // Back from the system toggle: swap the examples for the real list straight away.
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = usageAllowed(context)
                if (now != granted) {
                    granted = now
                    if (now) onReload()
                }
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    // The six most-used apps are picked to begin with; the person can drop any of them.
    val picked = apps.take(PICKED_APPS)
    val left = picked.count { it.pkg !in removed }
    val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val layout = komaPhoneLayout(unit, height, top = height * 0.225f, bottomUi = nav + height * 0.085f)

    Box(Modifier.fillMaxSize()) {
        KomaPhone(layout.width, Modifier.align(Alignment.TopCenter).offset(y = layout.top)) { w ->
            KomaPhoneList(granted, picked, removed, onRemove, w) { openUsageSettings(context) }
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(height * 0.13f))
            Words("These apps take up\nmost of your time", unit.value * 0.056f)
        }

        KomaPhoneFade(height, layout.fadeTop, layout.solidFrom, blockTouches = true)

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(horizontal = unit * 0.08f)
                .padding(bottom = nav + height * 0.02f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Words("$left ${if (left == 1) "app" else "apps"} selected", unit.value * 0.038f, IntroDim)
            Spacer(Modifier.height(unit * 0.035f))
            NextPill(unit, onClick = onNext)
        }
    }
}

/** Usage access, right inside the phone, so it can be switched on without going back a page. */
@Composable
private fun KomaPhoneUsageRow(w: Dp, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(w * 0.045f))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable(role = Role.Switch, onClick = onClick)
            .padding(horizontal = w * 0.045f, vertical = w * 0.03f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                "Usage access", color = Color.White, fontFamily = CalSansFamily,
                fontSize = (w.value * 0.042f).sp,
            )
            Text(
                if (on) "Showing your real apps" else "Turn on to see your apps",
                color = IntroDim, fontFamily = CalSansFamily, fontSize = (w.value * 0.032f).sp,
            )
        }
        Switch(checked = on, onCheckedChange = { onClick() }, modifier = Modifier.scale(0.8f))
    }
}

private fun openUsageSettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
}

/** The app rows inside the phone. They arrive one by one; removing one folds it away. */
@Composable
private fun KomaPhoneList(
    granted: Boolean,
    picked: List<AppUse>,
    removed: List<String>,
    onRemove: (String) -> Unit,
    w: Dp,
    onAsk: () -> Unit,
) {
    val left = picked.count { it.pkg !in removed }
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = w * 0.05f)
            .padding(top = w * (KOMA_PHONE_TOP_INSET + 0.02f)),
    ) {
        // Already granted on the review step? Then there is nothing to ask for here.
        if (!granted) {
            KomaPhoneUsageRow(w, on = false, onClick = onAsk)
            Spacer(Modifier.height(w * 0.035f))
            Words(
                "Usage access is off, so there are no times yet.\nTurn it on above to fill in your week.",
                w.value * 0.034f, IntroDim,
                Modifier.fillMaxWidth().padding(horizontal = w * 0.02f).padding(bottom = w * 0.03f),
            )
        }
        if (left == 0) {
            Words(
                "Nothing left on the list.",
                w.value * 0.04f, IntroDim, Modifier.fillMaxWidth().padding(w * 0.08f),
            )
        }
        val topPkg = picked.firstOrNull { it.pkg !in removed && it.weekMs > 0L }?.pkg
        picked.forEachIndexed { index, app ->
            key(app.pkg) {
                AnimatedVisibility(
                    visible = app.pkg !in removed,
                    exit = fadeOut(tween(220)) + shrinkVertically(tween(280)),
                ) {
                    BlurInOut(
                        visible = true,
                        delayMillis = 450 + index * 170,
                        durationIn = 650,
                        maxBlur = 8.dp,
                        rise = 10.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        KomaPhoneAppRow(app, w, top = app.pkg == topPkg) { onRemove(app.pkg) }
                    }
                }
            }
        }

        // Their own week, added up: what is still going to these apps in seven days.
        val weekHours = picked.filter { it.pkg !in removed }.sumOf { it.weekMs } / 3_600_000f
        if (left > 0 && weekHours >= 0.1f) {
            Spacer(Modifier.height(w * 0.05f))
            BlurInOut(
                visible = true,
                delayMillis = 450 + left * 170,
                durationIn = 520,
                maxBlur = 8.dp,
                rise = 8.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // The whole week in days: 24 h is one. One decimal, no trailing ".0".
                val tenths = (weekHours / 24f * 10f).roundToInt().coerceAtLeast(1)
                val daysText = if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10}.${tenths % 10}"
                val number = SpanStyle(color = WeekNumberColor, fontWeight = FontWeight.Bold)
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = w * 0.03f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        buildAnnotatedString {
                            append("That's ")
                            withStyle(number) { append(clockText(weekHours)) }
                            append(" a week")
                        },
                        color = Color.White,
                        fontFamily = CalSansFamily,
                        fontSize = (w.value * 0.05f).sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(w * 0.016f))
                    Text(
                        buildAnnotatedString {
                            append("Like ")
                            withStyle(number) { append(daysText) }
                            append(if (tenths == 10) " full day" else " full days")
                            append(" out of every 7")
                        },
                        color = IntroDim,
                        fontFamily = CalSansFamily,
                        fontSize = (w.value * 0.038f).sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun KomaPhoneAppRow(app: AppUse, w: Dp, top: Boolean, onRemove: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(w * 0.145f)
            .clip(if (top) CircleShape else RoundedCornerShape(w * 0.035f))
            .background(
                if (top) Brush.horizontalGradient(
                    listOf(WasteRed.copy(alpha = 0.42f), WasteRedEnd.copy(alpha = 0.16f)),
                ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)),
            )
            .padding(horizontal = w * 0.05f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(app.icon, null, Modifier.size(w * 0.095f).clip(CircleShape))
        Spacer(Modifier.width(w * 0.04f))
        Column(Modifier.weight(1f)) {
            Text(
                app.label,
                color = Color.White,
                fontFamily = CalSansFamily,
                fontSize = (w.value * 0.046f).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (app.weekMs > 0L) "${clockText(app.weekMs / 3_600_000f)} in 7 days"
                else "No usage time yet",
                color = if (top) Color(0xFFFFC2A8) else IntroDim,
                fontFamily = CalSansFamily, fontSize = (w.value * 0.034f).sp,
            )
        }
        // Roomy tap area around a small round button.
        Box(
            Modifier.size(w * 0.12f).clip(CircleShape)
                .clickable(role = Role.Button, onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(w * 0.085f).clip(CircleShape).background(Color.White.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Close, "Remove ${app.label}", tint = Color.White, modifier = Modifier.size(w * 0.042f))
            }
        }
    }
}

// ── How it works ────────────────────────────────────────────────────────────

@Composable
private fun HowPage(
    apps: List<AppUse>,
    app: AppUse?,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    var scene by rememberSaveable { mutableStateOf(0) }
    // The phone keeps showing the last phone scene while it fades out after the nudge.
    var phoneScene by remember { mutableStateOf(scene.coerceIn(0, 3)) }
    LaunchedEffect(scene) { if (scene in 0..3) phoneScene = scene }
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var notify by remember { mutableStateOf(notificationsAllowed(context)) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        notify = notificationsAllowed(context)
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) notify = notificationsAllowed(context)
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val name = app?.label ?: "a favourite app"

    fun advance() {
        if (scene in 0..3) scene += 1 else onNext()
    }

    fun askNotify() {
        if (notify) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ask.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                )
            }
        }
    }

    Stage({ if (scene > 0) scene -= 1 else onBack() }) { unit, height ->
        val nav = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val layout = komaPhoneLayout(unit, height, top = height * 0.335f, bottomUi = nav + height * 0.085f)

        Box(Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = scene in 0..3,
                enter = fadeIn(tween(700)) + slideInVertically(tween(700)) { it / 12 },
                exit = fadeOut(tween(300)),
                modifier = Modifier.align(Alignment.TopCenter).offset(y = layout.top),
            ) {
                KomaPhone(layout.width) { w ->
                    KomaPhoneScenes(apps, app, phoneScene, w)
                    if (phoneScene == 3) KomaPhoneNudge(app, w)
                }
            }

            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(height * 0.15f))
                Words("How it works", unit.value * 0.046f, IntroDim)
                Spacer(Modifier.height(height * 0.015f))
                val title = when (scene) {
                    0 -> "Almost on autopilot,\nyou open $name."
                    1 -> "The feed starts to\npull you in. Only\nthis time…"
                    2 -> "Here's Koma in action.\nIt locks $name for you."
                    3 -> "Koma taps your\nshoulder before the\nscroll takes over."
                    else -> "Let Koma send these\nnudges? You can mute\nthem whenever you like."
                }
                Box(Modifier.fillMaxWidth().height(height * 0.19f).padding(horizontal = unit * 0.06f), Alignment.TopCenter) {
                    key(scene) { RevealText(title, fontSize = (unit.value * 0.068f).sp, lineHeight = (unit.value * 0.09f).sp) }
                }
                if (scene == 4) {
                    BlurInOut(
                        visible = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = unit * 0.07f),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AccessCard(
                                unit, R.drawable.ic_bell, "Notifications",
                                "So Koma can tap your shoulder when the scroll starts.",
                                checked = notify,
                            ) { askNotify() }
                            Spacer(Modifier.height(unit * 0.03f))
                            GateAction(unit, granted = notify, onSkip = onNext)
                        }
                    }
                }
            }

            KomaPhoneFade(height, layout.fadeTop, layout.solidFrom)

            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .padding(horizontal = unit * 0.08f)
                    .padding(bottom = nav + height * 0.02f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                NextPill(unit, onClick = { advance() })
            }
        }
    }
}

/** Holding page while onboarding is being built, so the real home screen is never opened. */
@Composable
private fun PreviewEnd(onBack: () -> Unit, onRestart: () -> Unit) = Stage(onBack) { unit, _ ->
    Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
        Words("End of onboarding preview", unit.value * 0.06f)
        Spacer(Modifier.height(unit * 0.08f))
        NextPill(unit, "Start again", onRestart)
    }
}
