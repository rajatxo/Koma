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
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.rajatxo.koma.R
import com.rajatxo.koma.ui.components.BlurRevealText
import com.rajatxo.koma.ui.components.KomaBackground
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * The whole first-run flow lives in this one file: the intro, the question and
 * the permission surface. New pages go in here too — [OnboardingScreen] is the
 * only entry point the rest of the app knows about.
 */
@Composable
fun OnboardingScreen(onComplete: () -> Unit) {
    // 0 = intro (mark + question), 1 = permissions.
    var page by remember { mutableStateOf(0) }

    Crossfade(
        targetState = page,
        animationSpec = tween(durationMillis = 500),
        label = "onboardingPage",
    ) { current ->
        when (current) {
            0 -> IntroPage(onFinished = { page = 1 })
            else -> PermissionPage(onComplete = onComplete)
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
// Intro pages
// ────────────────────────────────────────────────────────────────────────────

/**
 * IntroPage — the mark and the wordmark sit in the middle, then the wordmark blurs
 * out while the mark flies up to the gem slot and the question blur-reveals.
 *
 * Every text uses Lutea's per-character blur-reveal ([BlurRevealText]):
 *
 *   t≈0.25s   the wordmark "Koma" blur-reveals per char
 *   t≈1.6s    the mark flies to the gem slot; the wordmark blurs away
 *   mid-flight the question mounts — the dim line, then the two question
 *             lines, each blur-revealing per char
 *   +1.8s     the answer pills rise in; their labels blur-reveal
 */

private val IntroBg = Color(0xFF0C0C0C)
private val IntroDim = Color(0xFF8A8A8A)
private val IntroButton = Color(0xFF262626)

/** How long the splash stays still before it moves. */
private const val INTRO_HOLD_MS = 1600L

@Composable
private fun IntroPage(onFinished: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(IntroBg),
    ) {
        val width = maxWidth
        val height = maxHeight
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        // move = the mark's flight, fade = the wordmark's blur-out.
        val move = remember { Animatable(0f) }
        val fade = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            delay(INTRO_HOLD_MS)
            coroutineScope {
                launch {
                    move.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 90f),
                    )
                }
                launch {
                    fade.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                    )
                }
            }
        }

        // The question block mounts once the flight is halfway — from there
        // each line blur-reveals per character, Lutea-style.
        var questionStarted by remember { mutableStateOf(false) }
        var buttonsShown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) {
            snapshotFlow { move.value }.first { it >= 0.45f }
            questionStarted = true
            delay(1800)
            buttonsShown = true
        }

        val p = move.value

        // Where the pair sits on the splash.
        val splashTop = height * 0.33f
        val splashLogo = width * 0.36f
        val splashGap = height * 0.018f

        // The mark: mid-screen -> gem slot at the top.
        val logoSize = lerp(splashLogo, width * 0.30f, p)
        val logoTop = lerp(splashTop, statusTop + height * 0.05f, p)
        Image(
            painter = painterResource(R.drawable.koma_mark),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = logoTop)
                .size(logoSize),
        )

        // The wordmark: blur-reveals per character, then blurs and fades away
        // while the mark flies up.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = splashTop + splashLogo + splashGap)
                .graphicsLayer { alpha = (1f - fade.value * 1.25f).coerceIn(0f, 1f) }
                .blur(radius = (22f * fade.value).dp),
        ) {
            BlurRevealText(
                text = "Koma",
                color = Color.White,
                fontSize = (width.value * 0.105f).toInt(),
                fontWeight = FontWeight.SemiBold,
                delayMillis = 250,
                perCharDurationMillis = 900,
                staggerMillis = 160,
                maxBlurDp = 14.dp,
                fillWidth = false,
            )
        }

        // The question, blur-revealing behind the flight.
        if (questionStarted) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = width * 0.07f)
                    .offset(y = height * 0.40f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                BlurRevealText(
                    text = "I'll keep your focus safe.",
                    color = IntroDim,
                    fontSize = (width.value * 0.052f).toInt(),
                    delayMillis = 150,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
                Spacer(modifier = Modifier.height(height * 0.035f))
                BlurRevealText(
                    text = "Quick check —",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.SemiBold,
                    delayMillis = 900,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
                BlurRevealText(
                    text = "have we met before?",
                    color = Color.White,
                    fontSize = (width.value * 0.062f).toInt(),
                    fontWeight = FontWeight.SemiBold,
                    delayMillis = 1250,
                    perCharDurationMillis = 300,
                    staggerMillis = 30,
                    maxBlurDp = 10.dp,
                )
                Spacer(modifier = Modifier.height(height * 0.045f))
                AnimatedVisibility(
                    visible = buttonsShown,
                    enter = fadeIn(tween(500)) + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(500),
                    ),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(width * 0.03f),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IntroAction("Yes, sign in", width, textDelayMillis = 250, onFinished)
                        IntroAction("I'm new to Koma", width, textDelayMillis = 400, onFinished)
                    }
                }
            }
        }
    }
}

/** Dark pill used for the two answers. */
@Composable
private fun IntroAction(
    label: String,
    screenWidth: Dp,
    textDelayMillis: Int = 0,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(IntroButton)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(
                horizontal = screenWidth * 0.055f,
                vertical = screenWidth * 0.032f,
            ),
    ) {
        BlurRevealText(
            text = label,
            color = Color.White,
            fontSize = (screenWidth.value * 0.043f).toInt(),
            delayMillis = textDelayMillis,
            perCharDurationMillis = 300,
            staggerMillis = 30,
            maxBlurDp = 8.dp,
            fillWidth = false,
        )
    }
}
