package com.rajatxo.koma.ui.screens

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.RenderEffect
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Patterns
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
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
import com.rajatxo.koma.ui.components.BlurRevealText
import com.rajatxo.koma.ui.components.KomaBackground
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The whole first-run flow lives in this one file: intro → sign-in → permissions.
 * [OnboardingScreen] is the only entry point the rest of the app knows about.
 *
 * Auth is handed back through callbacks, so this file stays UI-only:
 *  - [onGoogleIdToken]  receives the Google ID token from the system account picker.
 *  - [onEmailAuth]      receives the email + password from the email page
 *                       (createAccount = true when the person is signing up).
 *  - [onGuest]          fires when the person continues without an account.
 * Returning Result.success moves on to the permissions page; a failure shows its
 * message on the page.
 */
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    onGoogleIdToken: suspend (idToken: String) -> Result<Unit> = { Result.success(Unit) },
    onEmailAuth: suspend (email: String, password: String, createAccount: Boolean) -> Result<Unit> =
        { _, _, _ -> Result.success(Unit) },
    onGuest: () -> Unit = {},
) {
    // 0 = intro + sign-in (one scene), 1 = permissions.
    var page by remember { mutableStateOf(0) }

    Crossfade(
        targetState = page,
        animationSpec = tween(durationMillis = 500),
        label = "onboardingPage",
    ) { current ->
        when (current) {
            0 -> AuthFlow(
                onGoogleIdToken = onGoogleIdToken,
                onEmailAuth = onEmailAuth,
                onGuest = onGuest,
                onFinished = { page = 1 },
            )
            else -> PermissionPage(onComplete = onComplete)
        }
    }
}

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
    var emailOpen by remember { mutableStateOf(false) }
    var startAsNew by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        IntroPage(
            onChoseMode = { startAsNew = it },
            onGoogleIdToken = onGoogleIdToken,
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



/**
 * PermissionPage — first-run onboarding — Koma's welcome, told the way Lutea tells its name.
 *
 * The page is one continuous reveal, matching Lutea's NameCard choreography:
 *
 *   t=0      wordmark "Koma" blur-reveals (per-char, the [BlurRevealText] mechanic)
 *   ~3.2s    Line 1 — "A quieter place to focus." — reveals, then
 *            smoke-dissolves (blur spreads, scale expands, letters drift apart,
 *            alpha fades, drifts up) exactly like Lutea's S1
 *   ~6.0s    Line 2 — "To sit quietly in the background," — reveals, then
 *            smoke-dissolves the same way
 *   ~8.6s    Line 3 — "I need a few permissions." — reveals and STAYS
 *   ~10.0s   the three permission rows + Continue blur-reveal beneath it
 *
 * Then it is the permission surface: notifications, display over other apps,
 * accessibility. Each row opens the right system screen and state is re-read
 * on resume, so returning from Settings updates the row without a reload.
 *
 * Fitting follows the Koma layout laws: [BoxWithConstraints], sizes as
 * fractions of maxWidth/maxHeight, status + navigation bar padding, edge-to-
 * edge set once in MainActivity (not here). The lower half scrolls so the
 * cards never clip on small screens.
 */
@Composable
private fun PermissionPage(onComplete: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var notifications by remember { mutableStateOf(notificationsAllowed(context)) }
    var overlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    var accessibility by remember { mutableStateOf(accessibilityEnabled(context)) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notifications = notificationsAllowed(context)
    }

    // Re-read all three whenever the user returns from a system settings screen.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifications = notificationsAllowed(context)
                overlay = Settings.canDrawOverlays(context)
                accessibility = accessibilityEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ── The reveal choreography flags ───────────────────────────────────────
    // Each flag flips the next step. Delays mirror Lutea's pacing.
    var line1Dismissing by remember { mutableStateOf(false) }
    var line2Shown by remember { mutableStateOf(false) }
    var line2Dismissing by remember { mutableStateOf(false) }
    var line3Shown by remember { mutableStateOf(false) }
    var showCards by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Wordmark reveals at t≈150ms (its own delay); give it room, then start the line sequence.
        delay(3200)             // wordmark + breathing room
        line1Dismissing = true  // line 1 smoke-dissolves; line 2 reveals under it
        delay(2800)             // line 2 reveal + its own dissolve
        line2Shown = true
        delay(600)
        line2Dismissing = true  // line 2 dissolves; line 3 reveals
        delay(2600)
        line3Shown = true
        delay(1400)
        showCards = true        // cards + Continue blur-reveal beneath line 3
    }

    // ── Line 1 smoke-dissolve (Lutea's S1 exit: 5 concurrent properties) ──
    val L1_EXIT = 1500
    val l1Y: Dp by animateDpAsState(
        targetValue = if (line1Dismissing) (-40).dp else 0.dp,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_y",
    )
    val l1Alpha by animateFloatAsState(
        targetValue = if (line1Dismissing) 0f else 1f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_alpha",
    )
    val l1Blur by animateFloatAsState(
        targetValue = if (line1Dismissing) 1f else 0f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_blur",
    )
    val l1BlurPx = with(LocalDensity.current) { (32.dp * l1Blur).toPx() }
    val l1Scale by animateFloatAsState(
        targetValue = if (line1Dismissing) 1.3f else 1f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_scale",
    )
    val l1LetterSpacing by animateFloatAsState(
        targetValue = if (line1Dismissing) 12f else 0f,
        animationSpec = tween(L1_EXIT, easing = LinearOutSlowInEasing),
        label = "l1_letterspacing",
    )

    // ── Line 2 smoke-dissolve (same mechanic, lighter) ──
    val L2_EXIT = 1300
    val l2Y: Dp by animateDpAsState(
        targetValue = if (line2Dismissing) (-40).dp else 0.dp,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_y",
    )
    val l2Alpha by animateFloatAsState(
        targetValue = if (line2Dismissing) 0f else 1f,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_alpha",
    )
    val l2Blur by animateFloatAsState(
        targetValue = if (line2Dismissing) 1f else 0f,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_blur",
    )
    val l2BlurPx = with(LocalDensity.current) { (28.dp * l2Blur).toPx() }
    val l2Scale by animateFloatAsState(
        targetValue = if (line2Dismissing) 1.25f else 1f,
        animationSpec = tween(L2_EXIT, easing = LinearOutSlowInEasing),
        label = "l2_scale",
    )

    // ── Cards + Continue blur-reveal (Lutea's permission-phase mechanic) ──
    val cardsBlur by animateFloatAsState(
        targetValue = if (showCards) 0f else 1f,   // 1=max blur, 0=sharp
        animationSpec = tween(800, easing = LinearOutSlowInEasing),
        label = "cards_blur",
    )
    val cardsBlurPx = with(LocalDensity.current) { (16.dp * cardsBlur).toPx() }
    val line3Blur by animateFloatAsState(
        targetValue = if (line3Shown) 0f else 1f,
        animationSpec = tween(600, easing = LinearOutSlowInEasing),
        label = "line3_blur",
    )
    val line3BlurPx = with(LocalDensity.current) { (12.dp * line3Blur).toPx() }

    KomaBackground(modifier = Modifier.fillMaxSize()) {
        val width = maxWidth
        val height = maxHeight
        val gutters = width * 0.07f
        val ready = notifications && overlay && accessibility

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = gutters)
                .padding(
                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                        height * 0.02f,
                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                        height * 0.02f,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ── Wordmark ──
            Spacer(Modifier.height(height * 0.025f))
            BlurRevealText(
                text = "Koma",
                modifier = Modifier.clearAndSetSemantics {
                    contentDescription = "Koma"
                },
                color = KomaColors.Cream,
                fontSize = (width.value * 0.165f).toInt(),
                fontFamily = CalSansFamily,
                letterSpacing = -0.5f,
                maxBlurDp = 14.dp,
                delayMillis = 150,
                perCharDurationMillis = 1100,
                staggerMillis = 130,
            )

            Spacer(Modifier.height(height * 0.06f))

            // ── The three-line reveal sequence (centered) ──
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height * 0.16f),
                contentAlignment = Alignment.Center,
            ) {
                // ── Line 1 — reveal instance, then smoke-dissolve instance layered on top ──
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    BlurRevealText(
                        text = "A quieter place to focus.",
                        color = KomaColors.Cream,
                        fontSize = (width.value * 0.06f).toInt(),
                        fontWeight = FontWeight.Normal,
                        fontFamily = CalSansFamily,
                        letterSpacing = 0f,
                        delayMillis = 2200,
                        perCharDurationMillis = 300,
                        staggerMillis = 30,
                        maxBlurDp = 10.dp,
                        reverse = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (line1Dismissing) 0f else 1f),
                    )
                    if (line1Dismissing) {
                        Text(
                            text = "A quieter place to focus.",
                            color = KomaColors.Cream,
                            fontSize = (width.value * 0.06f).sp,
                            fontWeight = FontWeight.Normal,
                            fontFamily = CalSansFamily,
                            letterSpacing = l1LetterSpacing.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(l1Alpha)
                                .scale(l1Scale)
                                .offset(y = l1Y)
                                .graphicsLayer {
                                    if (l1BlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        renderEffect = RenderEffect.createBlurEffect(
                                            l1BlurPx, l1BlurPx, Shader.TileMode.DECAL,
                                        ).asComposeRenderEffect()
                                    }
                                },
                        )
                    }
                }

                // ── Line 2 — reveal under line 1, then its own smoke-dissolve ──
                if (line1Dismissing || line2Shown) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = height * 0.075f),
                        contentAlignment = Alignment.Center,
                    ) {
                        BlurRevealText(
                            text = "To sit quietly in the background,",
                            color = KomaColors.Cream,
                            fontSize = (width.value * 0.055f).toInt(),
                            fontWeight = FontWeight.Normal,
                            fontFamily = CalSansFamily,
                            letterSpacing = 0f,
                            delayMillis = 0,
                            perCharDurationMillis = 300,
                            staggerMillis = 30,
                            maxBlurDp = 10.dp,
                            reverse = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (line2Dismissing) 0f else 1f),
                        )
                        if (line2Dismissing) {
                            Text(
                                text = "To sit quietly in the background,",
                                color = KomaColors.Cream,
                                fontSize = (width.value * 0.055f).sp,
                                fontWeight = FontWeight.Normal,
                                fontFamily = CalSansFamily,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(l2Alpha)
                                    .scale(l2Scale)
                                    .offset(y = l2Y)
                                    .graphicsLayer {
                                        if (l2BlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            renderEffect = RenderEffect.createBlurEffect(
                                                l2BlurPx, l2BlurPx, Shader.TileMode.DECAL,
                                            ).asComposeRenderEffect()
                                        }
                                    },
                            )
                        }
                    }
                }
            }

            // ── Line 3 — reveals and STAYS, then the cards appear beneath it ──
            // Lower half: scrolls so the cards never clip on small screens.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (line3Shown) {
                    Text(
                        text = "I need a few permissions.",
                        color = KomaColors.Cream,
                        fontSize = (width.value * 0.062f).sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = CalSansFamily,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                if (line3BlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    renderEffect = RenderEffect.createBlurEffect(
                                        line3BlurPx, line3BlurPx, Shader.TileMode.DECAL,
                                    ).asComposeRenderEffect()
                                }
                            },
                    )
                    Spacer(Modifier.height(height * 0.015f))
                }

                AnimatedVisibility(
                    visible = showCards,
                    enter = fadeIn(tween(600)) +
                        slideInVertically(
                            initialOffsetY = { it / 4 },
                            animationSpec = tween(600),
                        ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            if (cardsBlurPx > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                renderEffect = RenderEffect.createBlurEffect(
                                    cardsBlurPx, cardsBlurPx, Shader.TileMode.DECAL,
                                ).asComposeRenderEffect()
                            }
                        },
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Three permissions let Koma sit quietly in the background. Nothing leaves your phone.",
                            color = KomaColors.Muted,
                            fontSize = (width.value * 0.033f).sp,
                            lineHeight = (width.value * 0.051f).sp,
                            fontFamily = CalSansFamily,
                            fontWeight = FontWeight.Light,
                            textAlign = TextAlign.Center,
                        )

                        Spacer(Modifier.height(height * 0.028f))

                        Column(verticalArrangement = Arrangement.spacedBy(height * 0.013f)) {
                            PermissionRow(
                                icon = R.drawable.ic_bell,
                                title = "Notifications",
                                description = "Gentle reminders when a focus session ends.",
                                granted = notifications,
                                width = width,
                                onGrant = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        notifications = notificationsAllowed(context)
                                    }
                                },
                            )
                            PermissionRow(
                                icon = R.drawable.ic_overlay,
                                title = "Display over other apps",
                                description = "Lets Koma rest above the apps that distract you.",
                                granted = overlay,
                                width = width,
                                onGrant = { openOverlaySettings(context) },
                            )
                            PermissionRow(
                                icon = R.drawable.ic_accessibility,
                                title = "Accessibility",
                                description = "Lets Koma notice when you open an app you chose to pause.",
                                granted = accessibility,
                                width = width,
                                onGrant = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                    }
                                },
                            )
                        }

                        Spacer(Modifier.height(height * 0.024f))

                        // ── Continue ──
                        ContinuePill(
                            enabled = ready,
                            width = width,
                            onClick = onComplete,
                        )

                        Spacer(Modifier.height(height * 0.014f))

                        Text(
                            text = "You can change these anytime in Settings.",
                            color = KomaColors.Muted.copy(alpha = 0.7f),
                            fontSize = (width.value * 0.028f).sp,
                            fontFamily = CalSansFamily,
                            fontWeight = FontWeight.Light,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────────────────────
// Permission surface — rows + Continue, unchanged logic, Koma styling kept.
// ────────────────────────────────────────────────────────────────────────────

@Composable
private fun PermissionRow(
    @DrawableRes icon: Int,
    title: String,
    description: String,
    granted: Boolean,
    width: Dp,
    onGrant: () -> Unit,
) {
    val shape = RoundedCornerShape(width * 0.055f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (granted) KomaColors.Sage.copy(alpha = 0.07f) else KomaColors.Card)
            .border(
                width = 1.dp,
                color = if (granted) KomaColors.Sage.copy(alpha = 0.28f) else KomaColors.Line,
                shape = shape,
            )
            .clickable(
                enabled = !granted,
                role = Role.Button,
                onClick = onGrant,
            )
            .padding(horizontal = width * 0.04f, vertical = width * 0.038f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(width * 0.095f)
                .clip(CircleShape)
                .background(
                    if (granted) KomaColors.Sage.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.05f)
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = if (granted) KomaColors.Sage else KomaColors.Cream.copy(alpha = 0.8f),
                modifier = Modifier.size(width * 0.048f),
            )
        }

        Spacer(Modifier.width(width * 0.035f))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = KomaColors.Cream,
                fontSize = (width.value * 0.038f).sp,
                fontFamily = CalSansFamily,
                fontWeight = FontWeight.Medium,
            )
            Spacer(Modifier.height(width * 0.007f))
            Text(
                text = description,
                color = KomaColors.Muted,
                fontSize = (width.value * 0.030f).sp,
                lineHeight = (width.value * 0.043f).sp,
                fontFamily = CalSansFamily,
                fontWeight = FontWeight.Light,
            )
        }

        Spacer(Modifier.width(width * 0.025f))

        if (granted) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = "Granted",
                tint = KomaColors.Sage,
                modifier = Modifier.size(width * 0.045f),
            )
        } else {
            Text(
                text = "Set up",
                color = KomaColors.Sage,
                fontSize = (width.value * 0.030f).sp,
                fontFamily = CalSansFamily,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** The Continue pill — gentle press scale, sage-tinted when ready. */
@Composable
private fun ContinuePill(
    enabled: Boolean,
    width: Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = if (pressed && enabled) 0.98f else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(width * 0.13f)
            .scale(scale)
            .clip(CircleShape)
            .background(if (enabled) KomaColors.Cream else KomaColors.CardRaised)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Continue",
            color = if (enabled) KomaColors.Ink else KomaColors.Muted,
            fontSize = (width.value * 0.042f).sp,
            fontFamily = CalSansFamily,
            fontWeight = FontWeight.Medium,
        )
    }
}


private fun notificationsAllowed(context: Context): Boolean =
    context.getSystemService(NotificationManager::class.java).areNotificationsEnabled()

private fun accessibilityEnabled(context: Context): Boolean = runCatching {
    val manager = context.getSystemService(AccessibilityManager::class.java)
    manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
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



// ────────────────────────────────────────────────────────────────────────────
// Intro + sign-in — one scene, laid out and animated like Opal's
// ────────────────────────────────────────────────────────────────────────────

/**
 * IntroPage — the mark and the wordmark sit in the middle, then the wordmark blurs
 * out while the mark flies up to the top and the glow fades in behind it.
 *
 *   1. "I'll keep your focus safe." blur-reveals alone, centred on the screen
 *   2. it floats up and dims while "Quick check, have we met before?" blur-reveals under it
 *   3. the two answer pills blur in
 *   4. on either answer the two lines dim and drift up, the pills blur out, and
 *      "Let's get your journey started." + the sign-in options blur in
 *
 * Every y position is `mid + k * width`, with `mid` at 48.6% of the screen height.
 * That is how the K_* numbers below were measured off Opal's recording.
 */

private val IntroBg = Color(0xFF0C0C0C)
private val IntroDim = Color(0xFF8A8A8A)
private val IntroButton = Color(0xFF1E1E1E)
private val IntroGlow = Color(0xFF2B392F)
private val IntroError = Color(0xFFE5736B)

/** OAuth *Web application* client ID from Google Cloud Console (not the Android one). */
private const val GOOGLE_WEB_CLIENT_ID = "YOUR_WEB_CLIENT_ID.apps.googleusercontent.com"

/** How long the splash (mark + "Koma") stays still before anything moves. */
private const val INTRO_HOLD_MS = 1500L

/** The wordmark blurs out first; the commas break away a beat later. */
private const val WORDMARK_FADE_MS = 450
private const val FLIGHT_START_DELAY_MS = 280L

/** How long the three commas take to swirl up and lock together. */
private const val FLIGHT_MS = 2100

// How far the white text is dimmed (alpha over black).
private const val DIM_UNDER_QUESTION = 0.54f
private const val DIM_SIGN_IN = 0.36f

// Vertical layout, as multiples of the screen width from the mid line.
private const val MID = 0.486f
private const val K_LINE1_Q = -0.199f
private const val K_LINE1_SIGN = -0.389f
private const val K_Q1_Q = -0.038f
private const val K_Q2_Q = 0.036f
private const val K_Q1_SIGN = -0.226f
private const val K_Q2_SIGN = -0.152f
private const val K_PILLS = 0.181f
private const val K_LETS = 0f
private const val K_GOOGLE = 0.156f
private const val K_OR = 0.328f
private const val K_EMAIL = 0.487f
private const val K_GUEST = 0.650f
private const val K_ERROR = 0.790f

/** A full-width row of [rowHeight] whose vertical centre sits at [centerY] px. */
private fun Modifier.rowAt(rowHeight: Dp, centerY: () -> Float): Modifier =
    this
        .fillMaxWidth()
        .height(rowHeight)
        .offset { IntOffset(0, (centerY() - rowHeight.toPx() / 2f).roundToInt()) }

@Composable
private fun IntroPage(
    onChoseMode: (isNew: Boolean) -> Unit,
    onGoogleIdToken: suspend (String) -> Result<Unit>,
    onEmail: () -> Unit,
    onGuest: () -> Unit,
    onFinished: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IntroBg),
    ) {
        val width = maxWidth
        val height = maxHeight
        val gutter = width * 0.067f
        val widthPx = with(density) { width.toPx() }
        val midPx = with(density) { (height * MID).toPx() }
        val textRow = width * 0.10f
        val pillRow = width * 0.139f

        // flight = master clock of the mark (0 -> 1, linear; every curve is shaped
        // inside commaPose). fade = the wordmark's blur-out, which plays first.
        val flight = remember { Animatable(0f) }
        val fade = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            delay(INTRO_HOLD_MS)
            launch { fade.animateTo(1f, tween(WORDMARK_FADE_MS, easing = FastOutSlowInEasing)) }
            delay(FLIGHT_START_DELAY_MS)
            flight.animateTo(1f, tween(FLIGHT_MS, easing = LinearEasing))
        }

        // ── Scene state ─────────────────────────────────────────────────────
        var line1Started by remember { mutableStateOf(false) }
        var questionStarted by remember { mutableStateOf(false) }
        var buttonsShown by remember { mutableStateOf(false) }
        var signIn by remember { mutableStateOf(false) }       // false = question, true = sign-in
        var signInEver by remember { mutableStateOf(false) }   // latch: sign-in rows exist
        var googleBusy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(Unit) {
            snapshotFlow { flight.value }.first { it >= 0.72f }
            line1Started = true       // line 1 reveals alone, centred
            delay(1500)
            questionStarted = true    // line 1 floats up + dims, question reveals
            delay(1600)
            buttonsShown = true       // answer pills blur in
        }

        fun showSignIn(isNew: Boolean) {
            onChoseMode(isNew)
            error = null
            signInEver = true
            signIn = true
        }

        BackHandler(enabled = signIn && !googleBusy) { signIn = false }

        // ── Positions + dimming (read only at layout/draw time, no recomposition) ──
        val line1K = animateFloatAsState(
            targetValue = when {
                signIn -> K_LINE1_SIGN
                questionStarted -> K_LINE1_Q
                else -> 0f
            },
            animationSpec = tween(750, easing = FastOutSlowInEasing),
            label = "line1K",
        )
        val line1Dim = animateFloatAsState(
            targetValue = when {
                signIn -> DIM_SIGN_IN
                questionStarted -> DIM_UNDER_QUESTION
                else -> 1f
            },
            animationSpec = tween(650),
            label = "line1Dim",
        )
        val q1K = animateFloatAsState(
            targetValue = if (signIn) K_Q1_SIGN else K_Q1_Q,
            animationSpec = tween(750, easing = FastOutSlowInEasing),
            label = "q1K",
        )
        val q2K = animateFloatAsState(
            targetValue = if (signIn) K_Q2_SIGN else K_Q2_Q,
            animationSpec = tween(750, easing = FastOutSlowInEasing),
            label = "q2K",
        )
        val questionDim = animateFloatAsState(
            targetValue = if (signIn) DIM_SIGN_IN else 1f,
            animationSpec = tween(650),
            label = "questionDim",
        )

        // ── Top glow — fades in as the commas lock together ──
        TopGlow(
            height = height,
            alpha = { smoothStep(norm01(flight.value, 0.45f, 0.95f)) },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        // ── The mark: three commas break apart, swirl up and re-form at the top ──
        val splashSize = width * 0.34f
        val finalSize = width * 0.24f
        val splashTop = height * 0.335f
        val splashGap = height * 0.008f
        KomaCommas(
            flight = { flight.value },
            startCenterX = widthPx / 2f,
            startCenterY = with(density) { (splashTop + splashSize / 2).toPx() },
            startSize = with(density) { splashSize.toPx() },
            endCenterX = widthPx / 2f,
            endCenterY = with(density) { (height * 0.159f).toPx() },
            endSize = with(density) { finalSize.toPx() },
        )

        // ── The wordmark: blur-reveals per character, then blurs away FIRST ──
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = splashTop + splashSize + splashGap)
                .graphicsLayer {
                    val f = fade.value
                    alpha = (1f - f * 1.25f).coerceIn(0f, 1f)
                    scaleX = 1f - 0.06f * f
                    scaleY = 1f - 0.06f * f
                }
                .blur(radius = (22f * fade.value).dp),
        ) {
            BlurRevealText(
                text = "Koma",
                color = Color.White,
                fontSize = (width.value * 0.105f).toInt(),
                fontWeight = FontWeight.SemiBold,
                delayMillis = 200,
                perCharDurationMillis = 300,
                staggerMillis = 30,
                maxBlurDp = 10.dp,
                fillWidth = false,
            )
        }

        // ── Line 1: reveals alone in the middle, then floats up and dims ──
        if (line1Started) {
            Box(
                modifier = Modifier
                    .rowAt(textRow) { midPx + line1K.value * widthPx }
                    .padding(horizontal = gutter)
                    .graphicsLayer { alpha = line1Dim.value },
                contentAlignment = Alignment.Center,
            ) {
                BlurRevealText(
                    text = "I'll keep your focus safe.",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.Medium,
                    delayMillis = 150,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
            }
        }

        // ── The question, blur-revealing under it ──
        if (questionStarted) {
            Box(
                modifier = Modifier
                    .rowAt(textRow) { midPx + q1K.value * widthPx }
                    .padding(horizontal = gutter)
                    .graphicsLayer { alpha = questionDim.value },
                contentAlignment = Alignment.Center,
            ) {
                BlurRevealText(
                    text = "Quick check, have we met",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.Medium,
                    delayMillis = 200,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
            }
            Box(
                modifier = Modifier
                    .rowAt(textRow) { midPx + q2K.value * widthPx }
                    .padding(horizontal = gutter)
                    .graphicsLayer { alpha = questionDim.value },
                contentAlignment = Alignment.Center,
            ) {
                BlurRevealText(
                    text = "before?",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.Medium,
                    delayMillis = 650,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
            }
        }

        // ── The two answers — blur in, and blur out when sign-in takes over ──
        if (buttonsShown) {
            BlurInOut(
                visible = !signIn,
                keepComposed = false,
                delayMillis = if (signInEver) 500 else 0,
                modifier = Modifier.rowAt(pillRow) { midPx + K_PILLS * widthPx },
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(width * 0.03f, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IntroAction("Yes, sign in", width, enabled = !signIn) {
                        showSignIn(isNew = false)
                    }
                    IntroAction("I'm new to Koma", width, enabled = !signIn) {
                        showSignIn(isNew = true)
                    }
                }
            }
        }

        // ── Sign-in: shown for both answers ──
        if (signInEver) {
            val onGoogleClick: () -> Unit = {
                if (!googleBusy) {
                    googleBusy = true
                    error = null
                    scope.launch {
                        requestGoogleIdToken(context)
                            .onSuccess { token ->
                                // token == null means the person closed the picker: stay quiet.
                                if (token != null) {
                                    onGoogleIdToken(token)
                                        .onSuccess { onFinished() }
                                        .onFailure { error = "Couldn't sign you in. Try again." }
                                }
                            }
                            .onFailure { error = "Google sign-in isn't available right now." }
                        googleBusy = false
                    }
                }
            }

            BlurInOut(
                visible = signIn,
                keepComposed = false,
                durationIn = 500,
                modifier = Modifier
                    .rowAt(textRow) { midPx + K_LETS * widthPx }
                    .padding(horizontal = gutter),
            ) {
                BlurRevealText(
                    text = "Let's get your journey started.",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.Medium,
                    delayMillis = 450,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
            }

            // Continue with Google
            BlurInOut(
                visible = signIn,
                keepComposed = false,
                delayMillis = 1100,
                modifier = Modifier
                    .rowAt(pillRow) { midPx + K_GOOGLE * widthPx }
                    .padding(horizontal = gutter),
            ) {
                AuthPill(
                    label = "Continue with Google",
                    width = width,
                    primary = true,
                    enabled = signIn && !googleBusy,
                    loading = googleBusy,
                    dimmed = false,
                    onClick = onGoogleClick,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_google),
                        contentDescription = null,
                        modifier = Modifier.size(width * 0.05f),
                    )
                }
            }

            // — or —
            BlurInOut(
                visible = signIn,
                keepComposed = false,
                delayMillis = 1200,
                modifier = Modifier
                    .rowAt(width * 0.06f) { midPx + K_OR * widthPx }
                    .padding(horizontal = gutter),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.12f)),
                    )
                    Text(
                        text = "or",
                        color = IntroDim,
                        fontSize = (width.value * 0.034f).sp,
                        modifier = Modifier.padding(horizontal = width * 0.03f),
                    )
                    Box(
                        Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.12f)),
                    )
                }
            }

            // Continue with email
            BlurInOut(
                visible = signIn,
                keepComposed = false,
                delayMillis = 1250,
                modifier = Modifier
                    .rowAt(pillRow) { midPx + K_EMAIL * widthPx }
                    .padding(horizontal = gutter),
            ) {
                AuthPill(
                    label = "Continue with email",
                    width = width,
                    primary = false,
                    enabled = signIn && !googleBusy,
                    loading = false,
                    dimmed = googleBusy,
                    onClick = onEmail,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Email,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(width * 0.05f),
                    )
                }
            }

            // Continue as guest
            BlurInOut(
                visible = signIn,
                keepComposed = false,
                delayMillis = 1350,
                modifier = Modifier
                    .rowAt(pillRow) { midPx + K_GUEST * widthPx }
                    .padding(horizontal = gutter),
            ) {
                AuthPill(
                    label = "Continue as guest",
                    width = width,
                    primary = false,
                    enabled = signIn && !googleBusy,
                    loading = false,
                    dimmed = googleBusy,
                    onClick = onGuest,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(width * 0.05f),
                    )
                }
            }

            error?.let { message ->
                Box(
                    modifier = Modifier
                        .rowAt(textRow) { midPx + K_ERROR * widthPx }
                        .padding(horizontal = gutter),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = message,
                        color = IntroError,
                        fontSize = (width.value * 0.034f).sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // ── Back arrow — LAST, so it sits above every row and always gets the tap ──
        val arrowReady by remember { derivedStateOf { flight.value >= 0.88f } }
        BackArrow(
            width = width,
            height = height,
            alpha = { ((flight.value - 0.62f) / 0.3f).coerceIn(0f, 1f) },
            enabled = arrowReady,
            modifier = Modifier.align(Alignment.TopStart),
            onClick = {
                if (signIn) {
                    if (!googleBusy) signIn = false
                } else {
                    backDispatcher?.onBackPressed()
                }
            },
        )
    }
}

/** Dark pill used for the two answers. */
@Composable
private fun IntroAction(
    label: String,
    screenWidth: Dp,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(IntroButton)
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(
                horizontal = screenWidth * 0.055f,
                vertical = screenWidth * 0.032f,
            ),
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = (screenWidth.value * 0.043f).sp,
            maxLines = 1,
            softWrap = false,
        )
    }
}

// ────────────────────────────────────────────────────────────────────────────
// The mark — three commas that break apart, swirl up and lock back together
// ────────────────────────────────────────────────────────────────────────────

/**
 * true  = the embossed (3D) logo, layers koma_comma_1..3
 * false = a flat white mark — ships the same layers until a flat set exists
 */
private const val USE_3D_MARK = true

private val COMMA_LAYERS_3D = intArrayOf(
    R.drawable.koma_comma_1, R.drawable.koma_comma_2, R.drawable.koma_comma_3,
)
private val COMMA_LAYERS_FLAT = COMMA_LAYERS_3D

// Where each comma's centre sits inside its (square) layer, 0..1. Measured off the logo.
// Index 0 = top, 1 = bottom-right, 2 = bottom-left (clockwise).
private val COMMA_CX = floatArrayOf(0.50588f, 0.79005f, 0.20053f)
private val COMMA_CY = floatArrayOf(0.24955f, 0.76619f, 0.75405f)

// The logo's centre of 3-fold symmetry — the point the commas swirl around.
private const val MARK_OX = 0.49884f
private const val MARK_OY = 0.58987f

// ── Choreography (all in master time 0..1) ──
private val COMMA_DELAY = floatArrayOf(0f, 0.07f, 0.14f)   // the top comma leads, the rest follow
private const val COMMA_LOCAL = 0.78f    // how long each comma's own journey lasts
private const val BURST = 1.1f           // how far they fly apart (1 = assembled, 2.1 = ~2x spread)
private const val SPIN_TURNS = 1f        // own spin, in full turns
private const val ORBIT_TURNS = 1f       // swirl around the centre, in full turns
private const val TRAIL_LAG = 0.016f     // motion-trail spacing (0 disables the trail)

private fun norm01(t: Float, a: Float, b: Float): Float = ((t - a) / (b - a)).coerceIn(0f, 1f)
private fun smoothStep(x: Float): Float = x * x * (3f - 2f * x)
private fun inOutCubic(x: Float): Float {
    if (x < 0.5f) return 4f * x * x * x
    val k = -2f * x + 2f
    return 1f - k * k * k / 2f
}
private fun outCubic(x: Float): Float { val k = 1f - x; return 1f - k * k * k }
private fun outQuart(x: Float): Float { val k = 1f - x; return 1f - k * k * k * k }
private fun outBack(x: Float, c: Float = 1.3f): Float {
    val k = x - 1f
    return 1f + (c + 1f) * k * k * k + c * k * k
}

/** Pixel geometry of the flight: where the assembled mark starts, and where it ends. */
private class MarkGeometry(
    val sx: Float, val sy: Float, val s0: Float,
    val ex: Float, val ey: Float, val s1: Float,
)

/** One comma's pose: where its centre is on screen, how far it has turned, how big it is. */
private class CommaPose {
    var x = 0f
    var y = 0f
    var rot = 0f
    var scale = 1f
}

/**
 * Pose of comma [i] at master time [t]. At t = 0 and t = 1 every comma is exactly where it
 * is in the finished logo, so the pieces always recombine into the real mark.
 *
 *  - the whole group travels from the splash spot to the top with one smooth ease and
 *    shrinks to its final size
 *  - each comma has its own clock (staggered), and on it:
 *      burst   flies outward from the centre, holds, then pulls back in with a tiny snap
 *      orbit   swirls once around the logo's centre
 *      spin    turns once on its own axis, fast at the start, settling at the end
 *  - a very small scale pulse when the last comma clicks in
 */
private fun commaPose(i: Int, t: Float, g: MarkGeometry, out: CommaPose) {
    val q = inOutCubic(norm01(t, 0.06f, 0.94f))
    val gx = g.sx + (g.ex - g.sx) * q
    val gy = g.sy + (g.ey - g.sy) * q
    val sz = g.s0 + (g.s1 - g.s0) * q

    val u = norm01(t, COMMA_DELAY[i], COMMA_DELAY[i] + COMMA_LOCAL)
    val rho = when {
        u < 0.25f -> 1f + BURST * outCubic(u / 0.25f)
        u < 0.50f -> 1f + BURST
        else -> 1f + BURST * (1f - outBack(norm01(u, 0.50f, 1f)))
    }
    val orbit = 360f * ORBIT_TURNS * inOutCubic(u)
    val spin = 360f * SPIN_TURNS * outQuart(u)

    val rad = orbit * (PI.toFloat() / 180f)
    val c = cos(rad)
    val s = sin(rad)
    val vx = COMMA_CX[i] - MARK_OX
    val vy = COMMA_CY[i] - MARK_OY
    val pulse = 1f + 0.035f * sin(PI.toFloat() * norm01(t, 0.86f, 1f))

    out.x = gx + ((MARK_OX - 0.5f) + (vx * c - vy * s) * rho) * sz
    out.y = gy + ((MARK_OY - 0.5f) + (vx * s + vy * c) * rho) * sz
    out.rot = orbit + spin
    out.scale = sz / g.s0 * pulse
}

/**
 * The three commas, each its own layer. [flight] is read only while drawing, so the whole
 * animation runs without recomposing anything. Positions are in px; the layers are laid
 * out at the start size and moved with graphicsLayer.
 */
@Composable
private fun KomaCommas(
    flight: () -> Float,
    startCenterX: Float,
    startCenterY: Float,
    startSize: Float,
    endCenterX: Float,
    endCenterY: Float,
    endSize: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val geo = remember(startCenterX, startCenterY, startSize, endCenterX, endCenterY, endSize) {
        MarkGeometry(startCenterX, startCenterY, startSize, endCenterX, endCenterY, endSize)
    }
    val layers = if (USE_3D_MARK) COMMA_LAYERS_3D else COMMA_LAYERS_FLAT
    val baseLeft = startCenterX - startSize / 2f
    val baseTop = startCenterY - startSize / 2f
    val sizeDp = with(density) { startSize.toDp() }

    // Faint copies a few frames behind each comma give the flight its motion trail;
    // the real comma is drawn last, on top.
    val lags = if (TRAIL_LAG > 0f) floatArrayOf(3f, 2f, 1f, 0f) else floatArrayOf(0f)
    val lagAlpha = floatArrayOf(0.08f, 0.15f, 0.26f, 1f)

    Box(modifier = modifier.fillMaxSize()) {
        for (i in 0 until 3) {
            for (n in lags.indices) {
                val lag = lags[n] * TRAIL_LAG
                val ghostAlpha = lagAlpha[lagAlpha.size - lags.size + n]
                val now = remember { CommaPose() }
                val drawn = remember { CommaPose() }
                Image(
                    painter = painterResource(layers[i]),
                    contentDescription = null,
                    modifier = Modifier
                        .size(sizeDp)
                        .offset { IntOffset(baseLeft.roundToInt(), baseTop.roundToInt()) }
                        .graphicsLayer {
                            val t = flight()
                            commaPose(i, (t - lag).coerceAtLeast(0f), geo, drawn)
                            var a = 1f
                            if (lag > 0f) {
                                // ghosts only show while the comma is actually moving
                                commaPose(i, t, geo, now)
                                val moved = hypot(now.x - drawn.x, now.y - drawn.y)
                                a = ghostAlpha * (moved / (0.06f * geo.s0)).coerceIn(0f, 1f)
                            }
                            transformOrigin = TransformOrigin(COMMA_CX[i], COMMA_CY[i])
                            translationX = drawn.x - (baseLeft + COMMA_CX[i] * geo.s0)
                            translationY = drawn.y - (baseTop + COMMA_CY[i] * geo.s0)
                            rotationZ = drawn.rot
                            scaleX = drawn.scale
                            scaleY = drawn.scale
                            alpha = a
                        },
                )
            }
        }
    }
}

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

/** The soft green-grey glow Opal has along the top edge. */
@Composable
private fun TopGlow(height: Dp, alpha: () -> Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height * 0.10f)
            .graphicsLayer { this.alpha = alpha() }
            .background(Brush.verticalGradient(listOf(IntroGlow, Color.Transparent))),
    )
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
    Box(
        modifier = modifier
            .offset(x = width * 0.055f, y = height * 0.087f - size / 2)
            .graphicsLayer { this.alpha = alpha() }
            .size(size)
            .clip(CircleShape)
            .background(IntroButton)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "Back",
            tint = Color.White,
            modifier = Modifier.size(width * 0.058f),
        )
    }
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
) {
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
            .height(width * 0.139f)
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
                onClick = onClick,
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
            fontSize = (width.value * 0.04f).sp,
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
            .background(IntroBg)
            // Swallows taps so nothing underneath fires; tapping empty space drops the keyboard.
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { focus.clearFocus() },
    ) {
        val width = maxWidth
        val height = maxHeight

        TopGlow(height = height, alpha = { 1f }, modifier = Modifier.align(Alignment.TopCenter))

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
                BlurRevealText(
                    text = if (createAccount) "Create your account." else "Welcome back.",
                    color = Color.White,
                    fontSize = (width.value * 0.07f).toInt(),
                    fontWeight = FontWeight.Medium,
                    delayMillis = 100,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
            }

            Spacer(Modifier.height(width * 0.02f))

            BlurInOut(visible = true, delayMillis = 600, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (createAccount) {
                        "Use an email and a password you'll remember."
                    } else {
                        "Sign in with your email and password."
                    },
                    color = IntroDim,
                    fontSize = (width.value * 0.036f).sp,
                    textAlign = TextAlign.Center,
                )
            }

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
) {
    val fontSize = (width.value * 0.04f).sp
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        textStyle = TextStyle(color = Color.White, fontSize = fontSize),
        cursorBrush = SolidColor(Color.White),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = keyboardActions,
        modifier = Modifier
            .fillMaxWidth()
            .height(width * 0.139f)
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
                    Text(text = placeholder, color = IntroDim.copy(alpha = 0.7f), fontSize = fontSize)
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
