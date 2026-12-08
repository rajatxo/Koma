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
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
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
import com.rajatxo.koma.ui.components.BlurRevealText
import com.rajatxo.koma.ui.components.KomaBackground
import com.rajatxo.koma.ui.components.glowBackground
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.ime
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * The whole first-run flow lives in this one file: intro → sign-in → setup
 * questions → permissions. [OnboardingScreen] is the only entry point the rest
 * of the app knows about.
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
    // 0 = intro + sign-in (one scene), 1 = setup questions, 2 = permissions.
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
            1 -> SetupPage(
                onBack = { page = 0 },
                onFinished = { profile ->
                    onProfile(profile)
                    page = 2
                },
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



private val IntroDim = Color(0xFF8A8A8A)
private val IntroButton = Color(0xFF1E1E1E)
private val IntroError = Color(0xFFE5736B)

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
    heightFactor: Float = 0.139f,
    fontFactor: Float = 0.04f,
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
private const val STEP_AGE = 2
private const val STEP_ROLE = 3
private const val STEP_SCREEN = 4
private const val STEP_REVIEW = 5
private const val STEP_FINALE = 6

private const val MIN_AGE = 10
private const val MAX_AGE = 99
private const val LIFESPAN = 80
private const val WAKING_HOURS = 16f

// ── Pacing — tune the whole page's tempo from here ──
/** How long a single letter takes to go from blurred to sharp. */
private const val REVEAL_CHAR_MS = 800
/** A sentence never takes longer than about this to type out; long ones speed up to fit. */
private const val REVEAL_BUDGET_MS = 3600
private const val REVEAL_MIN_STAGGER = 24
private const val REVEAL_MAX_STAGGER = 55
/** Pause after a sentence finishes, before the next one starts. */
private const val PAUSE_SHORT = 900
private const val PAUSE_LONG = 1300
/** How dim a line is while it is carried at the top of the next page. */
private const val CARRY_LEVEL = 0.45f

// ── Text sizes, as fractions of the layout unit ──
private const val T_ASK_BIG = 0.080f
private const val T_ASK = 0.074f
private const val T_BODY = 0.064f
private const val T_SMALL = 0.057f

private fun staggerFor(length: Int): Int =
    (REVEAL_BUDGET_MS / length.coerceAtLeast(1)).coerceIn(REVEAL_MIN_STAGGER, REVEAL_MAX_STAGGER)

/** How long [text] takes to finish revealing. Used to chain sentences with a pause between. */
private fun revealMs(text: String): Int =
    (text.length - 1).coerceAtLeast(0) * staggerFor(text.length) + REVEAL_CHAR_MS

private val RollerColor = Color(0xFFB9F6D8)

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
    ScreenTimeOption("7+ hrs", 8.5f),
    ScreenTimeOption("No idea", 4.5f),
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
 *   name → goal → age → what fills your days → screen time
 *        → "putting your answers together" bar
 *        → finale: an opener, a day count, and a years counter that rolls like a reel.
 *
 * The back arrow is on every page. The finale hands the answers to [onFinished].
 */
@Composable
private fun SetupPage(
    onBack: () -> Unit,
    onFinished: (OnboardingProfile) -> Unit,
) {
    var step by rememberSaveable { mutableStateOf(STEP_NAME) }
    var name by rememberSaveable { mutableStateOf("") }
    var goal by rememberSaveable { mutableStateOf("") }
    var age by rememberSaveable { mutableStateOf(25) }
    var role by rememberSaveable { mutableStateOf("") }
    var screenIndex by rememberSaveable { mutableStateOf(-1) }

    // Lines from steps before this one were restored (rotation etc.), so they skip their reveal.
    val firstStep = remember { step }
    var reviewDone by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val view = LocalView.current
    var locked by remember { mutableStateOf(false) }

    // Layout coordinates used to park the carried line right under the mark.
    val anchors = remember { HashMap<String, LayoutCoordinates>() }
    val viewportRef = remember { arrayOfNulls<LayoutCoordinates>(2) } // [0] viewport, [1] end of content

    val cleanName = name.trim()
    val screenOption = SCREEN_OPTIONS.getOrNull(screenIndex)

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
            delay(380)
            step += 1
            locked = false
        }
    }

    // ── Every sentence, written once so timings can be chained from their lengths ──
    val nameLead = "Let's tune things\nto you."
    val nameAsk = "What should I\ncall you?"
    val nameMeet = "Lovely to meet you, $cleanName."
    val intro = "I'll ask a few easy questions first. Don't worry about getting them " +
        "perfect, I'll set things up based on your answers."
    val goalAsk = "Where do you want to\nput your energy?"
    val ageAsk = "How old are you?"
    val roleAsk = "What fills most of\nyour days?"
    val screenAsk = "On a normal day, how long\nare you on your phone?\nA guess is fine."
    val reviewAsk = "Putting your answers\ntogether…"
    val reviewClosing = "Thanks, $cleanName.\nI know where to start."

    // ── Timeline (ms after each page appears) ──
    val carryStart = 700                       // the answer reveals while the page scrolls up
    val t0Lead = 800
    val t0Ask = t0Lead + revealMs(nameLead) + PAUSE_SHORT
    val t0Widget = t0Ask + revealMs(nameAsk) + 500

    val t1Intro = carryStart + revealMs(nameMeet) + PAUSE_SHORT
    val t1Ask = t1Intro + revealMs(intro) + PAUSE_LONG
    val t1Widget = t1Ask + revealMs(goalAsk) + 500

    val t2Ask = carryStart + revealMs(goal) + PAUSE_SHORT
    val t2Widget = t2Ask + revealMs(ageAsk) + 500

    val t3Ask = carryStart + revealMs("$age") + PAUSE_SHORT
    val t3Widget = t3Ask + revealMs(roleAsk) + 500

    val t4Ask = carryStart + revealMs(role) + PAUSE_SHORT
    val t4Widget = t4Ask + revealMs(screenAsk) + 500

    val t5Ask = carryStart + revealMs(screenOption?.label.orEmpty()) + PAUSE_SHORT
    val t5Bar = t5Ask + revealMs(reviewAsk) + 700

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
        val topSlotPx = with(density) { (height * 0.171f + width * 0.12f).toPx() }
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
                        STEP_AGE -> "a1"
                        STEP_ROLE -> "p2"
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
        LaunchedEffect(step) {
            if (step == STEP_REVIEW) {
                delay(t5Bar.toLong())
                progress.animateTo(1f, tween(3600, easing = FastOutSlowInEasing))
                delay(300)
                reviewDone = true
                delay(revealMs(reviewClosing) + 1900L)
                step = STEP_FINALE
            } else if (step < STEP_REVIEW) {
                reviewDone = false
                progress.snapTo(0f)
            }
        }

        // ── The stack ──
        val fadeEndPx = topSlotPx
        val fadeStartPx = fadeEndPx - with(density) { (height * 0.06f).toPx() }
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
            Spacer(Modifier.height(height * 0.38f))

            val gap = height * 0.032f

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

            // ── Page 3 · age ──
            if (step >= STEP_AGE) {
                Beat(
                    text = ageAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_AGE,
                    lastStep = STEP_ROLE, // short enough to ride along onto the next page too
                    sizeFactor = T_ASK,
                    delayMillis = t2Ask,
                    instant = firstStep > STEP_AGE,
                    anchorKey = "p2",
                    anchors = anchors,
                    modifier = Modifier.padding(top = gap),
                )
                StepSlot(
                    index = STEP_AGE,
                    step = step,
                    answer = "$age",
                    unit = unit,
                    gap = gap,
                    answerDelay = carryStart,
                    widgetDelay = t2Widget,
                    anchorKey = null,
                    anchors = anchors,
                    instant = firstStep > STEP_AGE + 1,
                ) {
                    AgeEntry(
                        age = age,
                        onAge = { age = it },
                        unit = unit,
                        onDone = { choose(Haptic.Strong) { } },
                    )
                }
            }

            // ── Page 4 · what fills your days ──
            if (step >= STEP_ROLE) {
                Beat(
                    text = roleAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_ROLE,
                    lastStep = STEP_ROLE,
                    sizeFactor = T_ASK,
                    delayMillis = t3Ask,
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
                    widgetDelay = t3Widget,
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

            // ── Page 5 · screen time ──
            if (step >= STEP_SCREEN) {
                Beat(
                    text = screenAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_SCREEN,
                    lastStep = STEP_SCREEN,
                    sizeFactor = T_BODY,
                    delayMillis = t4Ask,
                    instant = firstStep > STEP_SCREEN,
                    modifier = Modifier.padding(top = gap),
                )
                StepSlot(
                    index = STEP_SCREEN,
                    step = step,
                    answer = screenOption?.label.orEmpty(),
                    unit = unit,
                    gap = gap,
                    answerDelay = carryStart,
                    widgetDelay = t4Widget,
                    anchorKey = "a4",
                    anchors = anchors,
                    instant = firstStep > STEP_SCREEN + 1,
                ) {
                    ChipGroup(
                        options = SCREEN_OPTIONS.map { it.label },
                        selected = screenOption?.label.orEmpty(),
                        unit = unit,
                        onPick = { picked ->
                            choose { screenIndex = SCREEN_OPTIONS.indexOfFirst { it.label == picked } }
                        },
                    )
                }
            }

            // ── Page 6 · review ──
            if (step >= STEP_REVIEW) {
                Beat(
                    text = reviewAsk,
                    unit = unit,
                    step = step,
                    ownStep = STEP_REVIEW,
                    lastStep = STEP_REVIEW,
                    sizeFactor = T_ASK,
                    delayMillis = t5Ask,
                    modifier = Modifier.padding(top = gap),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = gap),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    BlurInOut(
                        visible = !reviewDone,
                        delayMillis = (t5Bar - 300).coerceAtLeast(0),
                        keepComposed = false,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        ReviewBar(progress = { progress.value }, unit = unit)
                    }
                    if (reviewDone) {
                        Beat(
                            text = reviewClosing,
                            unit = unit,
                            step = step,
                            ownStep = STEP_REVIEW,
                            lastStep = STEP_REVIEW,
                            sizeFactor = T_BODY,
                            delayMillis = 100,
                        )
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
            val hours = screenOption?.hours ?: 4.5f
            val days = (hours * 365f / 24f).roundToInt().coerceAtLeast(1)
            val years = (hours / WAKING_HOURS * (LIFESPAN - age).coerceAtLeast(1))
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
                            age = age,
                            role = role,
                            screenTimeLabel = screenOption?.label.orEmpty(),
                            screenTimeHours = hours,
                        )
                    )
                },
            )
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
    anchorKey: String? = null,
    anchors: MutableMap<String, LayoutCoordinates>? = null,
) {
    val dimAfter = dimAfterMillis ?: if (settle) delayMillis + revealMs(text) + 1100 else null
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
        timedOut -> 0.42f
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
        lineHeight = (unit.value * sizeFactor * 1.28f).sp,
        delayMillis = delayMillis,
        instant = instant,
        color = color,
        modifier = modifier
            .fillMaxWidth()
            .anchor(anchors, anchorKey)
            .graphicsLayer { alpha = level },
    )
}

/**
 * The spot under a question. While the question is open it holds the widget; once
 * answered the widget fades out and the answer — in green — reveals in the same
 * place, then the page scrolls it up under the mark to be carried onto the next page.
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
                .padding(top = gap),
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
                color = KomaColors.Sage,
                anchorKey = anchorKey,
                anchors = anchors,
                modifier = Modifier.padding(top = gap),
            )
        }
    }
}

/**
 * Letter-by-letter blur reveal that wraps and centres like normal text. Each
 * letter starts as a soft smear and sharpens in turn, left to right — slower for
 * short lines, speeding up for long ones so nothing drags. [highlight] recolours
 * one phrase. Line breaks (\n) in [text] are kept.
 */
@Composable
private fun RevealText(
    text: String,
    fontSize: TextUnit,
    modifier: Modifier = Modifier,
    start: Boolean = true,
    delayMillis: Int = 0,
    instant: Boolean = false,
    color: Color = Color.White,
    highlight: String? = null,
    highlightColor: Color = KomaColors.Sage,
    fontWeight: FontWeight = FontWeight.Medium,
    fontFamily: FontFamily? = CalSansFamily,
    lineHeight: TextUnit = TextUnit.Unspecified,
    maxBlur: Dp = 12.dp,
) {
    val staggerMs = staggerFor(text.length)
    val total = revealMs(text).toFloat()
    val clock = remember(text) { Animatable(if (instant) total else 0f) }
    LaunchedEffect(text, start) {
        if (start && clock.value < total) {
            delay(delayMillis.toLong())
            clock.animateTo(total, tween(total.toInt(), easing = LinearEasing))
        }
    }

    val blurPx = with(LocalDensity.current) { maxBlur.toPx() }
    val hlStart = if (highlight != null) text.indexOf(highlight) else -1
    val hlRange = if (highlight != null && hlStart >= 0) {
        hlStart until (hlStart + highlight.length)
    } else {
        IntRange.EMPTY
    }

    val now = clock.value
    val styled = buildAnnotatedString {
        text.forEachIndexed { i, ch ->
            val raw = ((now - i * staggerMs) / REVEAL_CHAR_MS).coerceIn(0f, 1f)
            val r = 1f - (1f - raw) * (1f - raw) // ease-out: soft start, settles gently
            val base = if (i in hlRange) highlightColor else color
            val ghost = 4f * raw * (1f - raw)
            withStyle(
                SpanStyle(
                    color = base.copy(alpha = r),
                    shadow = if (raw >= 1f) {
                        null
                    } else {
                        Shadow(
                            color = base.copy(alpha = ghost * 0.9f),
                            offset = Offset.Zero,
                            blurRadius = (1f - r) * blurPx + 1f,
                        )
                    },
                )
            ) { append(ch) }
        }
    }

    Text(
        text = styled,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        lineHeight = lineHeight,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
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
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
            fontFactor = 0.058f,
            heightFactor = 0.165f,
        )
        Spacer(Modifier.height(unit * 0.04f))
        AuthPill(
            label = "Continue",
            width = unit,
            primary = true,
            enabled = name.isNotBlank(),
            loading = false,
            dimmed = name.isBlank(),
            onClick = onDone,
            heightFactor = 0.15f,
            fontFactor = 0.046f,
        )
    }
}

@Composable
private fun AgeEntry(
    age: Int,
    onAge: (Int) -> Unit,
    unit: Dp,
    onDone: () -> Unit,
) {
    val currentAge by rememberUpdatedState(age)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth(),
        ) {
            StepperButton(symbol = "−", unit = unit) {
                val next = currentAge - 1
                if (next < MIN_AGE) false else { onAge(next); true }
            }
            Text(
                text = "$age",
                color = Color.White,
                fontSize = (unit.value * 0.15f).sp,
                fontFamily = CalSansFamily,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(unit * 0.36f),
            )
            StepperButton(symbol = "+", unit = unit) {
                val next = currentAge + 1
                if (next > MAX_AGE) false else { onAge(next); true }
            }
        }
        Spacer(Modifier.height(unit * 0.05f))
        AuthPill(
            label = "Continue",
            width = unit,
            primary = true,
            enabled = true,
            loading = false,
            dimmed = false,
            onClick = onDone,
            heightFactor = 0.15f,
            fontFactor = 0.046f,
        )
    }
}

/**
 * Round − / + button. Tap to step; hold to keep stepping. [onStep] returns false
 * when the limit is reached. Haptics: a light tap on press, a barely-there tick
 * while repeating, a firm buzz when the limit stops it.
 */
@Composable
private fun StepperButton(
    symbol: String,
    unit: Dp,
    onStep: () -> Boolean,
) {
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val latestStep by rememberUpdatedState(onStep)
    Box(
        modifier = Modifier
            .size(unit * 0.17f)
            .clip(CircleShape)
            .background(IntroButton)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        if (latestStep()) view.buzz(Haptic.Soft) else view.buzz(Haptic.Strong)
                        val repeat = scope.launch {
                            delay(420)
                            while (true) {
                                if (!latestStep()) {
                                    view.buzz(Haptic.Strong)
                                    break
                                }
                                view.buzz(Haptic.Tick)
                                delay(75)
                            }
                        }
                        tryAwaitRelease()
                        repeat.cancel()
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = symbol,
            color = Color.White,
            fontFamily = CalSansFamily,
            fontSize = (unit.value * 0.085f).sp,
            fontWeight = FontWeight.Medium,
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
        horizontalArrangement = Arrangement.spacedBy(unit * 0.026f, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(unit * 0.03f),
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
            .padding(horizontal = unit * 0.058f, vertical = unit * 0.034f),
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

/** Track with a lime → aqua fill. [progress] is read at draw time. */
@Composable
private fun ReviewBar(progress: () -> Float, unit: Dp) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .fillMaxWidth()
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
                        listOf(Color(0xFFD9F27A), Color(0xFF7FE9D0)),
                    )
                ),
        )
    }
}

// ── Finale ──────────────────────────────────────────────────────────────────

/**
 * The reveal at the end: one centred line, then the day count, then the years
 * counter rolling up beneath a lead-in line, then Continue. Each line finishes
 * and holds for a beat before the next begins.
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
    val opener = "Two things to show you.\nA hard one first,\nthen a hopeful one."
    val hard = "The hard part: at this pace you'll spend about $days full days on your phone this year."
    val leadIn = "Over a lifetime, that adds up to roughly"
    val closing = "of your waking hours, spent looking at a screen. Not a verdict, just the math."

    var phase by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        delay(1000)
        phase = 1                                   // centred opener
        delay(revealMs(opener) + 2000L)
        phase = 2                                   // opener leaves, day count reveals
        delay(revealMs(hard) + 1700L)
        phase = 3                                   // lead-in to the counter
        delay(revealMs(leadIn) + 1000L)
        phase = 4                                   // counter rolls
        delay(3600L + 900L)
        phase = 5                                   // closing line
        delay(revealMs(closing) + 1300L)
        phase = 6                                   // footnote + Continue
    }

    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val size = unit.value * 0.06f
    val line = size.sp
    val leading = (size * 1.3f).sp

    Box(modifier = Modifier.fillMaxSize()) {
        // Opener, dead centre.
        AnimatedVisibility(
            visible = phase == 1,
            enter = EnterTransition.None,
            exit = fadeOut(tween(600)),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = width * 0.1f),
        ) {
            RevealText(
                text = opener,
                fontSize = (unit.value * 0.07f).sp,
                lineHeight = (unit.value * 0.07f * 1.3f).sp,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = width * 0.067f)
                .padding(top = height * 0.15f, bottom = bottomInset + height * 0.025f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RevealText(
                    text = hard,
                    start = phase >= 2,
                    highlight = "$days full days",
                    fontSize = line,
                    lineHeight = leading,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(height * 0.035f))

                RevealText(
                    text = leadIn,
                    start = phase >= 3,
                    fontSize = line,
                    lineHeight = leading,
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(height * 0.01f))

                BlurInOut(
                    visible = phase >= 4,
                    durationIn = 1000,
                    maxBlur = 18.dp,
                    rise = 0.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    YearsRoller(target = years, play = phase >= 4, unit = unit)
                }

                Spacer(Modifier.height(height * 0.01f))

                RevealText(
                    text = closing,
                    start = phase >= 5,
                    fontSize = line,
                    lineHeight = leading,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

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
                        text = "An estimate from your answers, an $LIFESPAN-year lifespan and " +
                            "${WAKING_HOURS.roundToInt()} waking hours a day.",
                        color = IntroDim,
                        fontFamily = CalSansFamily,
                        fontSize = (unit.value * 0.032f).sp,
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
                        heightFactor = 0.15f,
                        fontFactor = 0.046f,
                    )
                }
            }
        }
    }
}

/**
 * A years counter that rolls like a slot reel: the centre row is sharp and
 * bright, the rows above and below blur and dim with distance. Every number it
 * passes gives a tick of haptics (a touch firmer near the end), and it lands
 * with a firm buzz.
 */
@Composable
private fun YearsRoller(target: Int, play: Boolean, unit: Dp) {
    val view = LocalView.current
    val from = (target - 14).coerceAtLeast(0)
    val position = remember { Animatable(from.toFloat()) }
    LaunchedEffect(play) {
        if (play && position.value != target.toFloat()) {
            val ticks = launch {
                var previous = floor(position.value).toInt()
                snapshotFlow { floor(position.value).toInt() }.collect { current ->
                    if (current != previous) {
                        previous = current
                        view.buzz(if (target - current <= 2) Haptic.Soft else Haptic.Tick)
                    }
                }
            }
            position.animateTo(target.toFloat(), tween(3600, easing = FastOutSlowInEasing))
            ticks.cancel()
            view.buzz(Haptic.Strong)
        }
    }

    val rowHeight = unit * 0.17f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(rowHeight * 2.7f)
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
            val rowBlur = distance * 7f
            Text(
                text = if (k == 1) "1 year" else "$k years",
                color = RollerColor,
                fontSize = (unit.value * 0.12f).sp,
                fontFamily = CalSansFamily,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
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
