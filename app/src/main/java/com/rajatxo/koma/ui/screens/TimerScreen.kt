package com.rajatxo.koma.ui.screens

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.TextUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.layout.statusBarsPadding
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.layer.GraphicsLayer
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.core.GlasmioTheme
import io.github.neoruaa.glasmio.glass.GlasmioBackdropProvider
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import io.github.neoruaa.glasmio.glass.glassBackdropSource
import io.github.neoruaa.glasmio.glass.render.backdrops.LayerBackdrop
import io.github.neoruaa.glasmio.glass.render.backdrops.rememberLayerBackdrop
import io.github.neoruaa.glasmio.glass.trackBackdropPosition
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateDp
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.vector.PathParser
import com.rajatxo.koma.ui.foundation.telegramNavMetrics
import com.rajatxo.koma.ui.komaDesignWidth
import com.rajatxo.koma.ui.komaIsLandscape
import com.rajatxo.koma.ui.components.glassFace
import com.rajatxo.koma.ui.theme.CalSansFamily
import com.rajatxo.koma.ui.theme.KomaColors
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.rajatxo.koma.R
import com.rajatxo.koma.service.FocusService
import kotlin.math.*
import kotlinx.coroutines.delay
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Job

private const val CenterY = 0.32f      // watch centre, fraction of screen height
internal const val WidthF = 0.72f      // case diameter, fraction of screen width
private const val Dial = 0.835f        // dial radius, fraction of case radius
private const val ColorRadius = 0.73f  // colour ends where the minute hand tip reaches
private const val Speed = 1f           // testing: 60f makes one minute pass each second

// The controls stack, as fractions of the screen height (top to bottom).
private const val TagHeightF = 0.056f      // the "Tag" word
private const val ModeHeightF = 0.039f     // Pomodoro | Timer | Stopwatch, and the presets in their place
private const val PillHeightF = 0.0635f    // the time capsule; the − / + buttons follow it

private val Green = Color(0xFFE3EF26)
private val Red = Color(0xFFDC0000)
private val Yellow = Color(0xFFF9D65C)
private val Orange = Color(0xFFF59B45)
private val Layers = listOf(Red, Yellow, Orange) // 1st, 2nd, 3rd hour

private val Tick = Color(0xFF2E3136)
private val Ink = Color(0xFF0B0C0E)

/** Watch radius for a screen width, shared with the chain warm-up. */
fun watchRadius(screenWidth: Float): Float = screenWidth * WidthF / 2f

/** True while the watch fills the screen. Hide the title and the nav bar with this. */
var timerIsFullScreen by mutableStateOf(false)
    private set

private const val FullScreenMillis = 1300     // same feel as the page opening
private const val HeadFadeOutMillis = 160     // the full-screen words leave in a blink, not with the glide

@Composable
fun TimerScreen() {
    val context = LocalContext.current
    val resources = context.resources
    val view = LocalView.current
    // Decode off the main thread so launch draws the splash without waiting for the big PNG.
    val watch by produceState<ImageBitmap?>(null, resources) {
        value = withContext(Dispatchers.Default) {
            BitmapFactory.decodeResource(resources, R.drawable.watch_silver).asImageBitmap()
        }
    }
    // A run that outlived this process (task swiped away, phone restarted) is read once, before
    // the first frame, so the page opens on the session instead of working its way back to it.
    // shortcut: a break in progress is not saved, so a run restored mid-break loses that pause
    val savedRun = remember { FocusService.loadRun(context)?.takeIf { FocusService.running(context) } }

    // The wheel's position is the only source of truth; a float so it can glide.
    val scope = rememberCoroutineScope()
    var expanded by rememberSaveable { mutableStateOf(false) }   // time card open / closed

    // The tag (Study / Work / Others) is remembered between launches.
    val prefs = remember { context.getSharedPreferences(TimerPrefs, Context.MODE_PRIVATE) }
    val settingsPrefs = remember { context.getSharedPreferences(SettingsPrefs, Context.MODE_PRIVATE) }
    val reduceMotion = remember { settingsPrefs.getBoolean(ReduceMotionKey, false) }
    var liquidGlass by remember { mutableStateOf(settingsPrefs.getBoolean(LiquidGlassKey, false)) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }   // top-right three-dot card
    var tag by remember { mutableStateOf(prefs.getString(TagPref, null)?.takeIf { it in TimerTags } ?: TagPlaceholder) }
    var tagOpen by rememberSaveable { mutableStateOf(false) }    // tag card open / closed
    var mode by rememberSaveable { mutableIntStateOf(0) }        // 0 = Timer, 1 = Pomodoro, 2 = Stopwatch

    // A break pauses the focus clock. breakEnd is 0 when no break is running.
    var breakStart by rememberSaveable { mutableLongStateOf(0L) }
    var breakEnd by rememberSaveable { mutableLongStateOf(0L) }
    var breakOpen by rememberSaveable { mutableStateOf(false) }  // break card open / closed
    var cancelOpen by rememberSaveable { mutableStateOf(false) } // "lift to leave" page open / closed
    val breakPos = remember { Animatable(4f).apply { updateBounds(0f, BreakStops.lastIndex.toFloat()) } }  // starts on 5m
    val breakGoal = remember { mutableIntStateOf(4) }
    val lastStop = TimerStops.lastIndex
    val pos = remember {
        val start = TimerStops.indexOf(savedRun?.first ?: 30).coerceIn(0, lastStop)
        Animatable(start.toFloat()).apply { updateBounds(0f, lastStop.toFloat()) }
    }
    val stop by remember { derivedStateOf { pos.value.roundToInt().coerceIn(0, lastStop) } }
    val minutes = TimerStops[stop]
    val total = if (minutes < 0) 1440 * 60f else minutes * 60f   // ∞ runs the full dial

    var startedAt by rememberSaveable {
        mutableLongStateOf(
            savedRun?.let { SystemClock.elapsedRealtime() - (System.currentTimeMillis() - it.second) } ?: 0L,
        )
    }
    var done by rememberSaveable { mutableStateOf(false) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    val running = startedAt > 0L
    val needsGold = running || done
    val onBreak = breakEnd > 0L
    val clock = if (onBreak) breakStart else now      // the focus clock stands still during a break
    val elapsed = if (running) ((clock - startedAt) / 1000f * Speed).coerceIn(0f, total) else 0f
    val breakLeft = if (onBreak) ceil((breakEnd - now) / 1000f).toInt().coerceAtLeast(0) else 0

    LaunchedEffect(startedAt) {
        while (startedAt > 0L) {
            now = SystemClock.elapsedRealtime()
            if (breakEnd > 0L) {
                if (now >= breakEnd) {
                    // the break is over: push the start forward by the time spent on it
                    startedAt += breakEnd - breakStart
                    breakStart = 0L
                    breakEnd = 0L
                }
            } else if ((now - startedAt) * Speed >= total * 1000f) {
                done = true
                startedAt = 0L
            }
            delay(50)
        }
    }

    // One haptic per notch, and a new duration always resets the run.
    var tickedAt by remember { mutableIntStateOf(stop) }
    val tick = rememberTicker()
    LaunchedEffect(stop) {
        if (stop == tickedAt) return@LaunchedEffect
        tickedAt = stop
        startedAt = 0L
        done = false
        breakStart = 0L
        breakEnd = 0L
        tick()
    }

    // a restored run opens on the full screen straight away, with no detour through the home page
    var full by rememberSaveable { mutableStateOf(savedRun != null) }
    // the service owns the track, so the note stays gold after the page has been rebuilt
    var musicOn by remember { mutableStateOf(FocusService.playing) }
    // once done the service is gone, so the note plays the track from the page itself
    var funTrack by remember { mutableStateOf<MediaPlayer?>(null) }
    DisposableEffect(Unit) { onDispose { runCatching { funTrack?.release() } } }
    val toggleMusic = {
        if (!done) {
            musicOn = !musicOn
        } else if (musicOn) {
            runCatching { funTrack?.pause() }
            musicOn = false
        } else {
            val p = funTrack ?: localTrack(context)?.also { funTrack = it }
            if (p != null) {
                runCatching { p.start() }
                musicOn = true
            }
        }
    }
    val chime = remember { DoneChime(context) }
    DisposableEffect(Unit) { onDispose { chime.release() } }
    LaunchedEffect(done) {
        if (done) {
            musicOn = false      // the track is already silent: the note goes grey
            chime.play()         // the little reward
        }
    }
    val hasMusic = remember { runCatching { context.assets.open(FocusService.MusicAsset).close() }.isSuccess }
    // The music lives in the service, not here: it must not stop when the task is swiped away.
    var musicSettled by remember { mutableStateOf(false) }
    LaunchedEffect(full, musicOn, startedAt) {
        if (startedAt <= 0L) {
            musicSettled = false
            return@LaunchedEffect   // nothing to play before a session starts
        }
        if (!full) return@LaunchedEffect
        // Starting the session already applies musicOn; only later toggles need a service call.
        if (!musicSettled) {
            musicSettled = true
            return@LaunchedEffect
        }
        if (musicOn) FocusService.musicOn(context) else FocusService.musicOff(context)
    }
    // One place keeps the saved run and the shade's countdown in step with the page.
    LaunchedEffect(startedAt, minutes) {
        if (startedAt > 0L) {
            FocusService.saveRun(
                context, minutes, System.currentTimeMillis() - (SystemClock.elapsedRealtime() - startedAt),
            )
            // no music state here: the track is only changed by the note toggle or a new session
            FocusService.start(context)
        } else {
            FocusService.clearRun(context)
            // when done, the service fades the music out and stops itself
            if (!done) FocusService.stop(context)
        }
    }

    val progress = animateFloatAsState(
        targetValue = if (full) 1f else 0f,
        animationSpec = tween(FullScreenMillis, easing = CubicBezierEasing(0.45f, 0f, 0.2f, 1f)),
        label = "fullScreen",
    )
    val showControls by remember { derivedStateOf { progress.value < 0.999f } }
    // stays composed while the page fades back out, so the exit is the reverse of the entry
    val fullUi by remember { derivedStateOf { full || progress.value > 0.001f } }
    // the cross, name, music icon, quote and capsule: fade in with the page, out fast on the cross
    val headFade = remember { Animatable(0f) }
    LaunchedEffect(full) {
        headFade.animateTo(
            if (full) 1f else 0f,
            tween(
                if (full) FullScreenMillis else HeadFadeOutMillis,
                easing = CubicBezierEasing(0.45f, 0f, 0.2f, 1f),
            ),
        )
    }
    // The hold button disappears the moment the hold completes: no label, straight into full screen.
    val startAlpha by animateFloatAsState(if (full) 0f else 1f, tween(140), label = "startAlpha")
    DisposableEffect(full) {
        timerIsFullScreen = full
        onDispose { timerIsFullScreen = false }
    }

    // How far the session has got decides how much of the metal has turned to gold.
    val goldSpan = if (minutes < 0) 3600f else total   // ∞ turns fully gold over the first hour
    val progressNow = when {
        done -> 1f
        running && goldSpan > 0f -> (elapsed / goldSpan).coerceIn(0f, 1f)
        else -> 0f
    }
    val session = animateFloatAsState(progressNow, tween<Float>(if (running) 120 else 900), label = "session")
    var watchGold by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(watch, needsGold) {
        val source = watch
        if (needsGold && source != null && watchGold == null) {
            watchGold = withContext(Dispatchers.Default) { goldCopy(source.asAndroidBitmap()) }
        }
    }
    // the cross ends the focus and goes back to the timer page
    val leave = {
        runCatching { funTrack?.pause() }
        full = false
        startedAt = 0L
        done = false
        breakStart = 0L
        breakEnd = 0L
        breakOpen = false
        cancelOpen = false
    }

    BackHandler(enabled = full) {
        when {
            cancelOpen -> cancelOpen = false
            breakOpen -> breakOpen = false
            done -> leave()
            else -> cancelOpen = true
        }
    }
    // the time ran out while the page was open: nothing left to cancel, show Done
    LaunchedEffect(done) { if (done) cancelOpen = false }

    val startOrStop = {
        if (startedAt > 0L) {
            startedAt = 0L
            full = false
        } else if (total > 0f) {
            full = true
            done = false
            musicOn = false     // every session starts silent: the note is opt-in, never remembered
            now = SystemClock.elapsedRealtime()
            startedAt = now
        }
    }

    // Seconds left, as shown on the dial. It glides when a time is picked.
    val shown by animateFloatAsState(
        targetValue = if (done) 0f else total - elapsed,
        animationSpec = if (running) snap<Float>() else tween<Float>(700),
        label = "remaining",
    )
    val hourAngle by animateFloatAsState(-floor((shown + 0.5f) / 3600f) * 30f, label = "hour")

    // The words on the full screen page.
    val title = if (tag == TagPlaceholder || tag == "Others") "Focus Session" else "$tag Session"
    val focus = focusText(progressNow, elapsed, total, minutes < 0, done, onBreak)

    val backdropLayer = rememberGraphicsLayer()
    var backdropOrigin by remember { mutableStateOf(Offset.Zero) }
    val glasmioBackdrop = if (Build.VERSION.SDK_INT >= 31) rememberLayerBackdrop() else null
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screenW = maxWidth
        val screenH = maxHeight
        val landscape = komaIsLandscape(screenW, screenH)
        val uiW = komaDesignWidth(screenW, screenH)
        val uiPx = with(LocalDensity.current) { uiW.toPx() }
        val r = uiPx * WidthF / 2f
        val c = Offset(
            constraints.maxWidth * if (landscape) 0.26f else 0.5f,
            constraints.maxHeight * if (landscape) 0.50f else CenterY,
        )

        val chains by rememberChainScene(r)
        // The watch, fog and chains appear as one picture. If any part is still loading,
        // hold the fog back rather than showing fog first and the clock arriving later.
        val ready = chains != null && watch != null
        var goldChains by remember(chains) { mutableStateOf<ChainScene?>(null) }
        LaunchedEffect(chains, needsGold) {
            val scene = chains
            if (needsGold && scene != null && goldChains == null) {
                goldChains = withContext(Dispatchers.Default) { scene.withGold() }
            }
        }
        val shownChains = goldChains ?: chains
        val sceneIn = remember { Animatable(if (ready) 1f else 0f) }
        LaunchedEffect(ready) {
            if (ready && sceneIn.value < 1f) sceneIn.animateTo(1f, tween(260))
        }
        // A session restored mid-run skips the opening camera move: re-entering the full screen
        // should not look like the watch is still settling.
        val chainTime = rememberChainTime(ready, if (startedAt > 0L) 3f else 0f, motion = !reduceMotion)

        // The backdrop is recorded each frame so the three-dot card can show it back, blurred.
        Box(
            Modifier
                .fillMaxSize()
                .then(
                    if (glasmioBackdrop != null) {
                        Modifier
                            .glassBackdropSource(glasmioBackdrop)
                            .trackBackdropPosition(glasmioBackdrop)
                    } else {
                        Modifier
                    },
                )
                .onGloballyPositioned { backdropOrigin = it.positionInRoot() }
                .drawWithContent {
                    // only pay for the extra layer while the test card actually needs it
                    if (menuOpen && liquidGlass && Build.VERSION.SDK_INT >= 31) {
                        backdropLayer.record { this@drawWithContent.drawContent() }
                        drawLayer(backdropLayer)
                    } else {
                        drawContent()
                    }
                },
        ) {
        TimerBackground(animated = !reduceMotion, visible = ready)

        Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = sceneIn.value }) {
            if (sceneIn.value <= 0.001f) return@Canvas
            val watchBitmap = watch ?: return@Canvas
            val t = chainTime.floatValue
            val m = progress.value
            val gold = goldAmount(session.value)
            chainsBehind(shownChains, t, c, r, m, gold)
            fullMotion(c, m) { watchMotion(t, c) {
                goldReveal(
                    watchBitmap, watchGold, gold,
                    dstOffset = IntOffset((c.x - r * 1.05f).roundToInt(), (c.y - r * 1.75f).roundToInt()),
                    dstSize = IntSize((r * 2.1f).roundToInt(), (r * 2.8f).roundToInt()),
                )
                val d = r * Dial

                // Colour arcs are parked for now — plain ticks.
                dial(c, d)
                ticks(c, d) { null }
                numbers(c, d)

                hand(c, d, hourAngle, 0.52f, HourShape)
                hand(c, d, -shown / 10f, 0.73f, MinuteShape)
                rotate(if (running) -shown * 6f else 0f, c) {
                    val base = c + Offset(0f, d * 0.18f)
                    val tip = c - Offset(0f, d * 0.72f)
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color(0xFF141618), FocusGold), start = base, end = tip),
                        start = base, end = tip, strokeWidth = d * 0.008f, cap = StrokeCap.Round,
                    )
                }
                drawCircle(Color(0xFF5A5E64), d * 0.045f, c)
                drawCircle(Ink, d * 0.018f, c)
                glass(c, r * Dial)
                // polished edge of the case catching the light
                crescent(c, r * 0.965f, 288f, 58f, r * 0.040f, 0.12f)
                crescent(c, r * 0.972f, 294f, 46f, r * 0.014f, 0.65f)
                crescent(c, r * 0.972f, 118f, 36f, r * 0.011f, 0.35f)
            } }
            chainsFront(shownChains, t, c, r, m, gold)
            goldDust(t, session.value, r, m)
            // after 95% the metal is pure gold and a few places catch the light
            goldShine(t, ((session.value - PureGoldAt) / 0.03f).coerceIn(0f, 1f), c, r, m)
        }
        }

        // Fixed black fade at the bottom: by the red-line height (55% down) the
        // chain is still 15% visible, and it is solid black from 65%.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * 0.55f)
                .graphicsLayer { alpha = 1f - progress.value }
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,      // 45% down
                        0.09f to Color(0x33000000),  // 50% down
                        0.18f to Color(0xD9000000),  // 55% down — 15% chain left
                        0.36f to Color.Black,        // 65% down
                        1f to Color.Black,
                    ),
                ),
        )

        // full screen: black fading up from the bottom, behind the break capsule
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(maxHeight * 0.30f)
                .graphicsLayer { alpha = progress.value }
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.40f to Color(0x66000000),
                        0.75f to Color(0xE6000000),
                        1f to Color.Black,
                    ),
                ),
        )

        // Tag, Timer / Pomodoro (or the presets), the timer and Start — top to bottom, placed from the design.
        // Every size is a fraction of the screen, so it sits in the same spot on any phone.
        // The stack grows upward from Start, so opening the time card never moves Start.
        // Same width as the bottom nav bar, so every left and right edge lines up with it.
        // (Hoisted: a Column's content lambda cannot read the BoxWithConstraints scope.)
        val contentW = telegramNavMetrics(maxWidth, maxHeight).barWidth
        val tagH = maxHeight * TagHeightF          // the tag word
        val modeH = maxHeight * ModeHeightF        // and the three mode labels right under it
        val gapCapsule = maxHeight * 0.0149f
        val pillH = maxHeight * PillHeightF
        val openH = maxHeight * 0.138f
        val gapStart = maxHeight * 0.024f
        val startH = maxHeight * 0.0655f
        if (showControls) {
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = if (landscape) screenW * 0.52f else 0.dp,
                        // Keep Start above the nav capsule even when the system nav inset is large.
                        bottom = maxOf(
                            maxHeight * 0.1551f,
                            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                                maxHeight * 0.024f + telegramNavMetrics(maxWidth, maxHeight).barHeight,
                        ),
                    )   // Start's bottom edge sits at 84.5% down on phones
                    .graphicsLayer {
                        alpha = (1f - progress.value * 2f).coerceAtLeast(0f)
                        translationY = progress.value * 48.dp.toPx()
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopBlock(
                    width = contentW,
                    tagH = tagH,
                    rowH = modeH,
                    tag = tag,
                    tagOpen = tagOpen,
                    onTagToggle = {
                        tagOpen = !tagOpen
                        if (tagOpen) expanded = false
                    },
                    onTagPick = { picked ->
                        tag = picked
                        prefs.edit().putString(TagPref, picked).apply()
                        tagOpen = false
                        tick()
                    },
                    mode = mode,
                    onMode = { mode = it; tick() },
                    showPresets = expanded,
                    activeMinutes = minutes,
                    onPreset = { m ->
                        scope.launch {
                            pos.animateTo(
                                TimerStops.indexOf(m).toFloat(),
                                spring(dampingRatio = 0.9f, stiffness = 380f),
                            )
                        }
                    },
                )
                Spacer(Modifier.height(gapCapsule))
                TimerCapsule(
                    pos = pos,
                    expanded = expanded,
                    onToggle = {
                        expanded = !expanded
                        if (expanded) tagOpen = false
                    },
                    width = contentW,
                    pillH = pillH,
                    openH = openH,
                )
                Spacer(Modifier.height(gapStart))
                // One tap, one haptic, straight to full screen.
                FocusButton(
                    modifier = Modifier
                        .width(contentW)
                        .height(startH)
                        .graphicsLayer { alpha = startAlpha },
                    fontSize = (startH.value * 0.32f).sp,
                    onClick = {
                        view.performHapticFeedback(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                            else HapticFeedbackConstants.LONG_PRESS,
                        )
                        expanded = false
                        tagOpen = false
                        if (startedAt == 0L) startOrStop()
                    },
                )
            }
        }

        if (showControls) {
            val dotSize = screenW * 0.115f
            val edgePad = screenW * 0.05f
            val topPad = screenH * 0.012f
            if (menuOpen) {
                // tap anywhere else closes the card
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { menuOpen = false },
                )
            }
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = topPad, end = edgePad)
                    .graphicsLayer { alpha = (1f - progress.value * 2f).coerceAtLeast(0f) },
            ) {
                DotsButton(
                    diameter = dotSize,
                    onClick = {
                        menuOpen = !menuOpen
                        if (menuOpen) { tagOpen = false; expanded = false }
                    },
                )
            }
            AnimatedVisibility(
                visible = menuOpen,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = topPad + dotSize + screenH * 0.010f, end = edgePad),
                enter = fadeIn(tween(140)) + scaleIn(
                    initialScale = 0.86f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                    transformOrigin = TransformOrigin(1f, 0f),
                ),
                exit = fadeOut(tween(110)) + scaleOut(
                    targetScale = 0.92f,
                    animationSpec = tween(110),
                    transformOrigin = TransformOrigin(1f, 0f),
                ),
            ) {
                val onLiquidChange: (Boolean) -> Unit = {
                    liquidGlass = it
                    settingsPrefs.edit().putBoolean(LiquidGlassKey, it).apply()
                }
                // Glasmio needs Android 12+; older phones keep the plain card and the app works.
                val glassBackdrop = glasmioBackdrop
                if (liquidGlass && glassBackdrop != null) {
                    GlasmioGlassCard(
                        width = screenW * 0.60f,
                        backdrop = glassBackdrop,
                        liquidEnabled = liquidGlass,
                        onLiquidChange = onLiquidChange,
                    )
                } else {
                    GlassTestCard(
                        width = screenW * 0.60f,
                        backdrop = null,
                        backdropOrigin = backdropOrigin,
                        liquidEnabled = liquidGlass,
                        onLiquidChange = onLiquidChange,
                    )
                }
            }
        }

        if (fullUi) {
            // the break card closes on a tap anywhere, not on a cross: this sits under the card,
            // so its own buttons still get the tap
            if (breakOpen) {
                Box(
                    Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { breakOpen = false },
                )
            }
            // a soft shade behind the words, so they read over the chains
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(screenH * 0.27f)
                    .graphicsLayer { alpha = headFade.value }
                    // Slow, even ramp with a long tail: no band where the shade stops.
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xC4000000),
                            0.38f to Color(0x8F000000),
                            0.62f to Color(0x4D000000),
                            0.82f to Color(0x1F000000),
                            1f to Color.Transparent,
                        ),
                    ),
            )
            // where the nav bar sits: Take a break, and Done when the time is up
            val navH = telegramNavMetrics(screenW, screenH).barHeight
            val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            val breakH = startH * 0.9f
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = if (landscape) screenW * 0.52f else 0.dp,
                        bottom = (systemBottom + screenH * 0.012f + (navH - breakH) / 2f).coerceAtLeast(0.dp),
                    )
                    .graphicsLayer { alpha = headFade.value },
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = focus.stat,
                    modifier = Modifier.padding(bottom = breakH + uiW * 0.035f),
                    color = FocusGold,
                    fontFamily = CalSansFamily,
                    fontSize = (uiW.value * 0.044f).sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                BreakDock(
                    width = contentW,
                    capsuleH = breakH,
                    openH = screenH * 0.18f,
                    done = done,
                    onBreak = onBreak,
                    breakLeft = breakLeft,
                    open = breakOpen,
                    onToggle = { breakOpen = !breakOpen },
                    pos = breakPos,
                    goal = breakGoal,
                    onStart = { minutesChosen ->
                        val t0 = SystemClock.elapsedRealtime()
                        now = t0
                        breakStart = t0
                        breakEnd = t0 + minutesChosen * 60_000L
                        breakOpen = false
                    },
                    onResume = {
                        val t0 = SystemClock.elapsedRealtime()
                        now = t0
                        startedAt += t0 - breakStart
                        breakStart = 0L
                        breakEnd = 0L
                    },
                    onDone = { leave() },
                )
            }
        }

        // height of the "% focused · time left" line above the bottom edge: the circle sits on it
        val dockH = startH * 0.9f
        val dockBottom = (
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + screenH * 0.012f +
                (telegramNavMetrics(screenW, screenH).barHeight - dockH) / 2f
            ).coerceAtLeast(0.dp)
        val statCentre = dockBottom + dockH + uiW * 0.035f + 12.dp

        // last child of BoxWithConstraints, so it sits above everything
        AnimatedVisibility(
            visible = cancelOpen,
            enter = fadeIn(tween(220)),
            // long and even after leaving, so the page melts into the timer page; quick on Cancel
            exit = fadeOut(tween(if (full) 300 else 700, easing = LinearEasing)),
        ) {
            LiftToLeave(
                centre = statCentre,
                scale = if (screenW >= 600.dp) (uiW.value / 420f).coerceIn(1.15f, 1.5f) else 1f,
                onLeave = leave,
                onCancel = { cancelOpen = false },
            )
        }

        // above the leaving page's dim: the name and quote blur into "Leave Early?" and its line in place
        if (fullUi) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = uiW * 0.04f)
                    .graphicsLayer { alpha = headFade.value },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.fillMaxWidth().height(uiW * 0.11f)) {
                    // the cross ends the focus and goes back to the timer page
                    Canvas(
                        Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = uiW * 0.05f)
                            .size(uiW * 0.11f)
                            // the leaving page has its own Cancel: no second cross to poke at
                            .graphicsLayer { alpha = if (cancelOpen) 0f else 1f }
                            .clip(CircleShape)
                            .clickable {
                                if (done) {
                                    leave()
                                } else {
                                    breakOpen = false
                                    cancelOpen = true
                                }
                            },
                    ) {
                        drawCircle(Color.White.copy(alpha = 0.10f))
                        val a = size.width * 0.36f
                        val b = size.width * 0.64f
                        drawLine(Color.White, Offset(a, a), Offset(b, b), size.width * 0.045f, StrokeCap.Round)
                        drawLine(Color.White, Offset(b, a), Offset(a, b), size.width * 0.045f, StrokeCap.Round)
                    }
                    BlurSwap(
                        target = if (cancelOpen) LeaveEarly else title,
                        modifier = Modifier.align(Alignment.Center),
                        label = "sessionTitle",
                    ) { text, swapMod ->
                        val leaving = text == LeaveEarly
                        Text(
                            text = text,
                            modifier = swapMod,
                            color = if (leaving) Color(0xFFFF453A) else KomaColors.Cream,
                            fontFamily = CalSansFamily,
                            fontSize = (uiW.value * 0.085f).sp,   // same as the page title
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    // music on / off, top right (only once a track is in assets/music)
                    if (hasMusic) {
                        SvgIcon(
                            data = MusicPath,
                            viewBox = 20f,
                            box = uiW * 0.075f,
                            color = if (musicOn) FocusGold else Color.White.copy(alpha = 0.45f),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = uiW * 0.05f)
                                // the leaving page hides it too, like the cross
                                .graphicsLayer { alpha = if (cancelOpen) 0f else 1f }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { toggleMusic() },
                        )
                    }
                }
                Spacer(Modifier.height(uiW * 0.04f))
                FocusQuote(
                    line = if (cancelOpen) LeaveQuote else focus.line,
                    size = uiW,
                )
            }
        }

    }
}

// ───────────────────────── controls ─────────────────────────

private val ChipGrey = Color(0xFFAEAEAE)       // same grey as the Subscribe button
private val ChipGreySelected = Color(0xFFE6E6E6)
private val ChipInk = Color(0xFF1D1D1D)        // near-black text on the chips

private const val TimerPrefs = "koma_timer"
private const val TagPref = "tag"
private val TimerTags = listOf("Study", "Work", "Others")
private const val TagPlaceholder = "Tag"     // shown until a tag is picked
private val TagCyan = Color(0xFF9EF9FF)      // the tag header ink

/** Every stop the timer can land on, in minutes. -1 is ∞. Steps get coarser the longer it gets. */
private val TimerStops: List<Int> = buildList {
    add(2)                      // 2m
    addAll(5..120 step 5)       // 5m … 2h
    addAll(135..240 step 15)    // 2h15 … 4h
    addAll(270..480 step 30)    // 4h30 … 8h
    addAll(540..1440 step 60)   // 9h … 24h
    add(-1)                     // ∞
}


private const val PlusIcon =
    "M6 2a.5.5 0 0 1 .5.5v3h3a.5.5 0 0 1 0 1h-3v3a.5.5 0 0 1-1 0v-3h-3a.5.5 0 0 1 0-1h3v-3A.5.5 0 0 1 6 2"
private const val MinusIcon = "M2 6a.5.5 0 0 1 .5-.5h7a.5.5 0 0 1 0 1h-7A.5.5 0 0 1 2 6"
private const val TagIcon =
    "M2 1a1 1 0 0 0-1 1v4.586a1 1 0 0 0 .293.707l7 7a1 1 0 0 0 1.414 0l4.586-4.586a1 1 0 0 0 0-1.414l-7-7A1 1 0 0 0 6.586 1zm4 3.5a1.5 1.5 0 1 1-3 0 1.5 1.5 0 0 1 3 0"

/** Draws an SVG path (given as its `d` string) scaled from its viewBox to [box]. */
@Composable
private fun SvgIcon(data: String, viewBox: Float, box: Dp, color: Color = Color.White, modifier: Modifier = Modifier) {
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(modifier.size(box)) {
        val k = size.minDimension / viewBox
        withTransform({ scale(scaleX = k, scaleY = k, pivot = Offset.Zero) }) {
            drawPath(path, color)
        }
    }
}

private val RulerLabels = mapOf(60 to "1h", 120 to "2h", 240 to "4h", 480 to "8h", 720 to "12h", 1440 to "24h", -1 to "∞")

private fun stopLabel(minutes: Int): String = when {
    minutes < 0 -> "∞"
    minutes == 0 -> "0"
    minutes < 60 -> "${minutes}m"
    minutes % 60 == 0 -> "${minutes / 60}h"
    else -> "${minutes / 60}h ${minutes % 60}m"
}

/** One grey capsule with dark text. Used for the presets, Timer / Pomodoro and the tags. */
@Composable
private fun GreyChip(label: String, selected: Boolean, height: Dp, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(height)
            .clip(CircleShape)
            .background(if (selected) ChipGreySelected else ChipGrey)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = ChipInk,
            fontFamily = CalSansFamily,
            fontSize = (height.value * 0.42f).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** 15m · 30m · 1h · 2h — shown under the tag while the time card is open. */
@Composable
private fun PresetRow(width: Dp, height: Dp, active: Int, onPick: (Int) -> Unit) {
    Row(
        Modifier.width(width).height(height),
        horizontalArrangement = Arrangement.spacedBy(width * 0.033f),
    ) {
        for (m in listOf(15, 30, 60, 120)) {
            GreyChip(stopLabel(m), active == m, height, Modifier.weight(1f)) { onPick(m) }
        }
    }
}

/** Pomodoro · Timer · Stopwatch, left to right: 8 | 5 | 9 letters balances the three branches. */
private val ModeLabels = listOf("Pomodoro", "Timer", "Stopwatch")
private val ModeValues = listOf(1, 0, 2)                  // mode: 0 = Timer, 1 = Pomodoro, 2 = Stopwatch
private val ModeIdle = Color(0xFF8E8E8E)                  // a label that is not selected
private val ModeBar = Color.White.copy(alpha = 0.30f)

/**
 * Pomodoro · Timer · Stopwatch, spread edge to edge with Timer held at the centre and a thin
 * separator in each gap. Every label gets its measured width so the branches end over its centre.
 */
@Composable
private fun ModeRow(
    width: Dp,
    height: Dp,
    active: Int,
    onPick: (Int) -> Unit,
    textSize: TextUnit,
    labelWidths: List<Dp>,
    sepW: Dp,
) {
    val w0 = labelWidths.getOrElse(0) { width / 3f }
    val w1 = labelWidths.getOrElse(1) { width / 3f }
    val w2 = labelWidths.getOrElse(2) { width / 3f }
    val x0 = 0.dp
    val x1 = (width - w1) / 2f
    val x2 = width - w2
    val xs = listOf(x0, x1, x2)
    val sep1X = (x0 + w0 + x1) / 2f - sepW / 2f
    val sep2X = (x1 + w1 + x2) / 2f - sepW / 2f
    val sepXs = listOf(sep1X, sep2X)

    Box(Modifier.width(width).height(height)) {
        sepXs.forEach { sx ->
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = sx)
                    .width(sepW)
                    .height(height * 0.46f)
                    .clip(CircleShape)
                    .background(ModeBar),
            )
        }
        ModeLabels.forEachIndexed { i, label ->
            val value = ModeValues.getOrElse(i) { i }
            val selected = value == active
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = xs[i])
                    .width(labelWidths.getOrElse(i) { width / 3f })
                    .height(height)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                        onPick(value)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (selected) Color.Unspecified else ModeIdle,
                    fontFamily = CalSansFamily,
                    fontSize = textSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                    style = if (selected) {
                        TextStyle(brush = Brush.linearGradient(listOf(FocusGold, Color(0xFFFFF8E7))))
                    } else {
                        TextStyle()
                    },
                )
            }
        }
    }
}

/** Top-right three-dot button that opens the glass test card. */
@Composable
private fun DotsButton(diameter: Dp, onClick: () -> Unit) {
    Box(
        Modifier
            .size(diameter)
            .glassFace(diameter / 2f, diameter)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(diameter * 0.44f)) {
            val r = size.minDimension * 0.13f
            val cy = size.height / 2f
            for (i in -1..1) {
                drawCircle(Color.White, r, Offset(size.width / 2f + i * size.width * 0.32f, cy))
            }
        }
    }
}

/** Glasmio's full liquid-glass surface over the recorded Focus backdrop (temporary trial). */
@Composable
private fun GlasmioGlassCard(
    width: Dp,
    backdrop: LayerBackdrop,
    liquidEnabled: Boolean,
    onLiquidChange: (Boolean) -> Unit,
) {
    val corner = 26.dp
    GlasmioTheme(isDark = true) {
        GlasmioBackdropProvider(backdrop = backdrop) {
            GlassSurface(
                modifier = Modifier.width(width),
                shape = ContinuousRoundedRectangle(corner),
                material = NavigationGlassMaterial.RegularMedium,
                onClick = {},
            ) {
                GlassCardContent(
                    width = width,
                    status = "Glasmio liquid glass",
                    checked = liquidEnabled,
                    onCheckedChange = onLiquidChange,
                )
            }
        }
    }
}

/**
 * Plain fallback card under the three-dot when Liquid glass is off.
 */
@Composable
private fun GlassTestCard(
    width: Dp,
    backdrop: GraphicsLayer?,
    backdropOrigin: Offset,
    liquidEnabled: Boolean,
    onLiquidChange: (Boolean) -> Unit,
) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    val corner = 26.dp
    val shape = RoundedCornerShape(corner)
    Box(
        Modifier
            .width(width)
            .shadow(22.dp, shape, clip = false)
            .onGloballyPositioned { origin = it.positionInRoot() }
            .clip(shape),
    ) {
        if (backdrop != null) {
            Canvas(
                Modifier
                    .matchParentSize()
                    .blur(32.dp, BlurredEdgeTreatment.Unbounded),
            ) {
                val off = backdropOrigin - origin
                translate(left = off.x, top = off.y) { drawLayer(backdrop) }
                drawRect(Color.White.copy(alpha = 0.14f), blendMode = BlendMode.Overlay)
            }
        }
        Box(
            Modifier
                .matchParentSize()
                .glassFace(corner, width * 0.4f, bodyDark = if (backdrop != null) 0.16f else 0.42f),
        )
        LiquidTouchHighlight(Modifier.matchParentSize())
        GlassCardContent(
            width = width,
            status = if (liquidEnabled) "Needs Android 12+" else "Plain smoked glass",
            checked = liquidEnabled,
            onCheckedChange = onLiquidChange,
        )
    }
}

@Composable
private fun GlassCardContent(
    width: Dp,
    status: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = width * 0.075f, vertical = width * 0.06f),
    ) {
        Text(
            text = "Glass test",
            color = KomaColors.Cream,
            fontFamily = CalSansFamily,
            fontSize = (width.value * 0.085f).sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(width * 0.02f))
        Text(
            text = status,
            color = KomaColors.Muted,
            fontFamily = CalSansFamily,
            fontSize = (width.value * 0.06f).sp,
        )
        Spacer(Modifier.height(width * 0.04f))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Liquid glass",
                color = KomaColors.Cream,
                fontFamily = CalSansFamily,
                fontSize = (width.value * 0.07f).sp,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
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
    }
}

/**
 * A soft glass highlight that springs in under a finger and follows it while held, then fades.
 * Observes pointer events on the initial pass without consuming, so switches and rows still click.
 */
@Composable
private fun LiquidTouchHighlight(modifier: Modifier) {
    var pos by remember { mutableStateOf(Offset.Zero) }
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.6f) }
    val scope = rememberCoroutineScope()
    Canvas(
        modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pos = down.position
                scope.launch { scale.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 500f)) }
                scope.launch { alpha.animateTo(1f, tween(90)) }
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Initial)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    pos = ch.position
                }
                scope.launch { alpha.animateTo(0f, tween(280)) }
                scope.launch { scale.animateTo(0.6f, spring(dampingRatio = 0.7f, stiffness = 300f)) }
            }
        },
    ) {
        val a = alpha.value
        if (a <= 0.01f) return@Canvas
        val r = 74.dp.toPx() * scale.value
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.White.copy(alpha = 0.30f * a),
                0.55f to Color.White.copy(alpha = 0.12f * a),
                1f to Color.Transparent,
                center = pos, radius = r,
            ),
            radius = r, center = pos,
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.82f to Color.Transparent,
                0.93f to Color.White.copy(alpha = 0.20f * a),
                1f to Color.Transparent,
                center = pos, radius = r,
            ),
            radius = r, center = pos,
        )
    }
}

/** A small filled triangle pointing down, with softened corners. *//** A small filled triangle pointing down, with softened corners. */
private fun DrawScope.tagCaret(color: Color) {
    val w = size.width
    val h = size.height
    val triangle = Path().apply {
        moveTo(w * 0.08f, h * 0.28f)
        lineTo(w * 0.92f, h * 0.28f)
        lineTo(w * 0.50f, h * 0.78f)
        close()
    }
    drawPath(triangle, color)
    drawPath(triangle, color, style = Stroke(w * 0.12f, join = StrokeJoin.Round))
}

/**
 * The top block, always the same height so nothing below it moves, top to bottom:
 *  - the tag word ("Tag" until one is picked);
 *  - Pomodoro | Timer | Stopwatch directly below it;
 *  - while the time card is open the row gives way to the presets (15m · 30m · 1h · 2h);
 *  - tapping the tag grows it into a card that fills the whole block, and the row fades out.
 */
@Composable
private fun TopBlock(
    width: Dp,
    tagH: Dp,
    rowH: Dp,
    tag: String,
    tagOpen: Boolean,
    onTagToggle: () -> Unit,
    onTagPick: (String) -> Unit,
    mode: Int,
    onMode: (Int) -> Unit,
    showPresets: Boolean,
    activeMinutes: Int,
    onPreset: (Int) -> Unit,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val sepW = 1.dp
    val minGap = width * 0.03f
    val tagStyle = TextStyle(
        fontFamily = CalSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = (tagH.value * 0.53f).sp,
    )
    // The three mode labels are smaller than the tag so the branches stay balanced and the row fits.
    val desiredModeSp = tagStyle.fontSize.value * 0.78f
    val modeBase = tagStyle.copy(fontSize = desiredModeSp.sp)
    val modeSize = remember(width, desiredModeSp, density) {
        val widths = ModeLabels.map { measurer.measure(it, modeBase).size.width.toFloat() }
        val need = widths.getOrElse(1) { 0f } + 2f * maxOf(widths.getOrElse(0) { 0f }, widths.getOrElse(2) { 0f })
        val avail = with(density) {
            (width - minGap * 2f - 1.dp).coerceAtLeast(1.dp).toPx()
        }
        val scale = if (need > 0f && need > avail) (avail / need).coerceAtLeast(0.1f) else 1f
        (desiredModeSp * scale).sp
    }
    val labelWidths = ModeLabels.map { label ->
        with(density) {
            measurer.measure(label, modeBase.copy(fontSize = modeSize)).size.width.toDp()
        }
    }


    val tagGap = tagH * 0.30f                 // breathing room between the tag and the mode row
    val areaH = tagH + tagGap + rowH
    Box(Modifier.width(width).height(areaH)) {
        AnimatedVisibility(
            visible = !tagOpen && !showPresets,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(200, delayMillis = 90)),
            exit = fadeOut(tween(110)),
        ) { ModeRow(width, rowH, mode, onMode, modeSize, labelWidths, sepW) }

        AnimatedVisibility(
            visible = !tagOpen && showPresets,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = fadeIn(tween(200, delayMillis = 90)),
            exit = fadeOut(tween(110)),
        ) { PresetRow(width, rowH, activeMinutes, onPreset) }

        TagCard(
            tag = tag,
            open = tagOpen,
            onToggle = onTagToggle,
            onPick = onTagPick,
            width = width,
            labelH = tagH,
            openH = areaH,
            chipH = rowH * 0.9f,
            textSize = tagStyle.fontSize,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
}

/**
 * Tag ▾  — a plain, big word. Tap it: it grows downward into a card that says "Select tags", with
 * Study · Work · Others under it. Picking one closes the card back to the word.
 */
@Composable
private fun TagCard(
    tag: String,
    open: Boolean,
    onToggle: () -> Unit,
    onPick: (String) -> Unit,
    width: Dp,
    labelH: Dp,
    openH: Dp,
    chipH: Dp,
    textSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val titleSize = (labelH.value * 0.44f).sp       // "Select tags" inside the open card
    val label = if (tag == TagPlaceholder) "Tag" else "Tag : $tag"
    val labelPx = remember(label, textSize) {
        measurer.measure(
            label,
            TextStyle(fontFamily = CalSansFamily, fontWeight = FontWeight.SemiBold, fontSize = textSize),
        ).size.width
    }
    val icon = labelH * 0.42f
    val iconGap = labelH * 0.14f
    val caret = labelH * 0.30f
    val caretGap = labelH * 0.16f
    val padH = labelH * 0.50f
    // the closed word is only as wide as its icon, word and caret, and glides when the tag changes
    val closedW by animateDpAsState(
        padH * 2 + icon + iconGap + with(density) { labelPx.toDp() } + caretGap + caret,
        tween(200),
        label = "tagWidth",
    )

    val transition = updateTransition(open, label = "tag")
    val grow by transition.animateFloat(
        transitionSpec = { spring(dampingRatio = 0.86f, stiffness = 360f) },
        label = "tagOpen",
    ) { if (it) 1f else 0f }
    val o = grow.coerceIn(0f, 1f)
    val w = closedW + (width - closedW) * grow.coerceAtLeast(0f)
    val h = labelH + (openH - labelH) * grow.coerceAtLeast(0f)

    Box(
        modifier
            .width(w)
            .height(h)
            .clickable(
                enabled = !open,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onToggle() },
    ) {
        // the black face is not there for the plain word: it appears as the word opens into the card
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = o }
                .glassFace(labelH / 2f, labelH),
        )

        // closed: the word and its caret
        if (o < 0.5f) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(labelH)
                    .graphicsLayer { alpha = (1f - o * 3f).coerceIn(0f, 1f) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SvgIcon(TagIcon, 16f, icon, KomaColors.Cream)
                Spacer(Modifier.width(iconGap))
                Text(
                    text = label,
                    color = TagCyan,
                    fontFamily = CalSansFamily,
                    fontSize = textSize,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(Modifier.width(caretGap))
                Canvas(Modifier.size(caret)) { tagCaret(KomaColors.Cream) }
            }
        }

        // open: the title and the three options
        if (grow > 0.02f) {
            Column(
                Modifier
                    .align(Alignment.TopCenter)
                    .requiredSize(width, openH)
                    .graphicsLayer { alpha = ((o - 0.4f) / 0.6f).coerceIn(0f, 1f) }
                    .padding(horizontal = labelH * 0.5f)
                    .padding(bottom = openH * 0.09f),
            ) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onToggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Select tags",
                        color = Color(0xFF8E8E8E),
                        fontFamily = CalSansFamily,
                        fontSize = titleSize,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().height(chipH),
                    horizontalArrangement = Arrangement.spacedBy(width * 0.033f),
                ) {
                    for (t in TimerTags) {
                        GreyChip(t, t == tag, chipH, Modifier.weight(1f)) { onPick(t) }
                    }
                }
            }
        }
    }
}

/**
 * [−] [ 30m ] [+]. Tap the time: the capsule grows upward into a card, the − and + fade away,
 * and a ruler appears inside it. Drag the ruler sideways and it keeps gliding, then settles.
 */
@Composable
private fun TimerCapsule(
    pos: Animatable<Float, AnimationVector1D>,
    expanded: Boolean,
    onToggle: () -> Unit,
    width: Dp,
    pillH: Dp,
    openH: Dp,
) {
    val scope = rememberCoroutineScope()
    val last = TimerStops.lastIndex
    val circle = pillH * 0.81f
    val gap = width * 0.04f
    val goal = remember { mutableIntStateOf(pos.value.roundToInt()) }
    val current by remember { derivedStateOf { pos.value.roundToInt().coerceIn(0, last) } }

    fun glide(i: Int) {
        val target = i.coerceIn(0, last)
        goal.intValue = target
        scope.launch { pos.animateTo(target.toFloat(), spring(dampingRatio = 0.9f, stiffness = 380f)) }
    }
    fun step(d: Int) = glide((if (pos.isRunning) goal.intValue else pos.value.roundToInt()) + d)

    val transition = updateTransition(expanded, label = "capsule")
    val open by transition.animateFloat(
        transitionSpec = { spring(dampingRatio = 0.86f, stiffness = 360f) },
        label = "open",
    ) { if (it) 1f else 0f }
    val o = open.coerceIn(0f, 1f)

    val pillW = width - (circle + gap) * 2
    val w = pillW + (width - pillW) * open.coerceAtLeast(0f)
    val h = pillH + (openH - pillH) * open.coerceAtLeast(0f)
    val sideAlpha = (1f - o * 1.6f).coerceIn(0f, 1f)

    Box(Modifier.width(width).height(h)) {
        // − and + (fade and slide away while the card opens)
        RoundStep(
            plus = false, diameter = circle, enabled = !expanded && current > 0, onStep = { step(-1) },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = (pillH - circle) / 2f)
                .graphicsLayer {
                    alpha = sideAlpha
                    translationX = -(circle.toPx() * 0.25f) * o
                    scaleX = 1f - 0.25f * o
                    scaleY = 1f - 0.25f * o
                },
        )
        RoundStep(
            plus = true, diameter = circle, enabled = !expanded && current < last, onStep = { step(1) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = (pillH - circle) / 2f)
                .graphicsLayer {
                    alpha = sideAlpha
                    translationX = (circle.toPx() * 0.25f) * o
                    scaleX = 1f - 0.25f * o
                    scaleY = 1f - 0.25f * o
                },
        )

        // the capsule, growing into the card
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .width(w)
                .fillMaxHeight()
                .glassFace(pillH / 2f, pillH),
        ) {
            // closed: the time, as before
            if (open < 0.4f) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(pillH)
                        .graphicsLayer { alpha = (1f - o * 2.5f).coerceIn(0f, 1f) }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onToggle() },
                    contentAlignment = Alignment.Center,
                ) { TimeSwap(current, pillH) }
            }
            // open: the same bars-and-needle timeline as the break picker, in white on the dark card
            if (open > 0.02f) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .requiredSize(width, openH)
                        .graphicsLayer { alpha = ((o - 0.35f) / 0.65f).coerceIn(0f, 1f) },
                ) {
                    TimerTimeline(
                        pos = pos,
                        goal = goal,
                        current = current,
                        width = width,
                        height = openH,
                        pillH = pillH,
                        onToggle = onToggle,
                    )
                }
            }
        }
    }
}

/** With the − / + buttons the old text blurs out and slides away and the new one blurs in. */
@Composable
private fun TimeSwap(index: Int, pillH: Dp) {
    AnimatedContent(
        targetState = index,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (fadeIn(tween(90)) + slideInVertically(tween(130)) { dir * it / 2 }) togetherWith
                (fadeOut(tween(60)) + slideOutVertically(tween(110)) { -dir * it / 2 }) using
                SizeTransform(clip = false)
        },
        label = "time",
    ) { i ->
        val blur by transition.animateDp(transitionSpec = { tween(100) }, label = "blur") {
            if (it == EnterExitState.Visible) 0.dp else 6.dp
        }
        TimeText(
            i, pillH,
            if (blur > 0.1.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier,
        )
    }
}

@Composable
private fun TimeText(index: Int, pillH: Dp, modifier: Modifier = Modifier, color: Color = KomaColors.Cream) {
    Text(
        text = stopLabel(TimerStops[index]),
        color = color,
        fontFamily = CalSansFamily,
        fontSize = (pillH.value * 0.46f).sp,     // a little larger share, so the thinner capsule keeps a readable time
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        modifier = modifier,
    )
}

/**
 * The main timer's open timeline: the same bars, labels and needle as the break picker.
 * The ink is white on the dark card, and the chosen time stays white with the same
 * short roll-and-blur as the break capsule's number.
 */
@Composable
private fun TimerTimeline(
    pos: Animatable<Float, AnimationVector1D>,
    goal: MutableIntState,
    current: Int,
    width: Dp,
    height: Dp,
    pillH: Dp,
    onToggle: () -> Unit,
) {
    val last = TimerStops.lastIndex
    val density = LocalDensity.current
    val spacing = width * 0.037f
    val spacingPx = with(density) { spacing.toPx() }

    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        fontFamily = CalSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (height.value * 0.085f).sp,
    )
    val labels = remember(labelStyle) { RulerLabels.mapValues { measurer.measure(it.value, labelStyle) } }

    Box(
        Modifier
            .width(width)
            .height(height)
            .rulerDrag(pos, goal, last, spacingPx),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val p = pos.value
            val cx = size.width / 2f
            val baseY = size.height * 0.78f
            val maxBar = size.height * 0.20f
            val needleEnd = baseY + size.height * 0.035f
            val barW = size.height * 0.022f
            waveBars(
                pos = p,
                stops = TimerStops,
                labels = labels,
                spacingPx = spacingPx,
                baseY = baseY,
                maxBar = maxBar,
                barW = barW,
                ink = Color.White,
                appear = 1f,
                labelTop = needleEnd + size.height * 0.015f,
            )
            // the needle matches the other bars' thickness, and runs a little longer under the time
            drawLine(
                Color.White,
                Offset(cx, size.height * 0.39f),
                Offset(cx, needleEnd),
                barW, StrokeCap.Round,
            )
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(pillH)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { onToggle() },
            contentAlignment = Alignment.Center,
        ) {
            TimeHead(current, pillH)
        }
    }
}

/** The open timeline's white time, rolling and blurring only when the stop changes. */
@Composable
private fun TimeHead(index: Int, pillH: Dp) {
    AnimatedContent(
        targetState = index,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (fadeIn(tween(60)) + slideInVertically(tween(95)) { dir * it / 2 }) togetherWith
                (fadeOut(tween(40)) + slideOutVertically(tween(80)) { -dir * it / 2 }) using
                SizeTransform(clip = false)
        },
        label = "timelineTime",
    ) { i ->
        val blur by transition.animateDp(transitionSpec = { tween(80) }, label = "blur") {
            if (it == EnterExitState.Visible) 0.dp else 3.dp
        }
        TimeText(
            i, pillH,
            modifier = if (blur > 0.1.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier,
            color = Color.White,
        )
    }
}

/** Widest width for [text] when every digit is swapped for the widest digit in the font. */
private fun widestTextWidth(text: String, measurer: TextMeasurer, style: TextStyle): Int {
    if (text.none { it.isDigit() }) return measurer.measure(text, style).size.width
    val widest = ('0'..'9').maxBy { measurer.measure(it.toString(), style).size.width }
    return measurer.measure(text.map { if (it.isDigit()) widest else it }.joinToString(""), style).size.width
}

/** Round − / + button. Press and hold to keep stepping. */
@Composable
private fun RoundStep(plus: Boolean, diameter: Dp, enabled: Boolean, onStep: () -> Unit, modifier: Modifier = Modifier) {
    val stepNow by rememberUpdatedState(onStep)
    var pressed by remember { mutableStateOf(false) }
    val fill by animateFloatAsState(if (pressed) 1f else 0f, tween(120), label = "fill")

    Box(
        modifier
            .size(diameter)
            .glassFace(diameter / 2f, diameter)
            .background(Color.White.copy(alpha = 0.12f * fill))
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    // The hold runs inside the gesture's own scope, so it dies with the gesture:
                    // a button that turns itself off mid-hold (minus at 2m) must not keep stepping.
                    onPress = {
                        pressed = true
                        stepNow()
                        try {
                            coroutineScope {
                                val hold = launch {
                                    delay(380)
                                    while (true) { stepNow(); delay(110) }
                                }
                                tryAwaitRelease()
                                hold.cancel()
                            }
                        } finally {
                            pressed = false
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        SvgIcon(
            data = if (plus) PlusIcon else MinusIcon,
            viewBox = 12f,
            box = diameter * 0.60f,
            color = Color.White.copy(alpha = if (enabled) 1f else 0.30f),
        )
    }
}

/** Shared timeline drag physics: snap with the finger, glide on release, settle on a stop. */
@Composable
private fun Modifier.rulerDrag(
    pos: Animatable<Float, AnimationVector1D>,
    goal: MutableIntState,
    last: Int,
    spacingPx: Float,
): Modifier {
    val scope = rememberCoroutineScope()
    val drag = rememberDraggableState { dx ->
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            pos.snapTo((pos.value - dx / spacingPx).coerceIn(0f, last.toFloat()))
        }
    }
    return this.draggable(
        state = drag,
        orientation = Orientation.Horizontal,
        onDragStarted = { pos.stop() },
        onDragStopped = { v ->
            pos.animateDecay(-v / spacingPx, exponentialDecay(frictionMultiplier = 1.8f))
            val settle = pos.value.roundToInt().coerceIn(0, last)
            goal.intValue = settle
            pos.animateTo(settle.toFloat(), spring(dampingRatio = 0.78f, stiffness = 450f))
        },
    )
}

/** Bars that swell under the needle and fade toward the sides, with optional labels under them. */
private fun DrawScope.waveBars(
    pos: Float,
    stops: List<Int>,
    labels: Map<Int, TextLayoutResult>,
    spacingPx: Float,
    baseY: Float,
    maxBar: Float,
    barW: Float,
    ink: Color,
    appear: Float,
    labelTop: Float,
) {
    val last = stops.lastIndex
    val cx = size.width / 2f
    val half = (cx / spacingPx).toInt() + 2
    val from = (pos.roundToInt() - half).coerceAtLeast(0)
    val to = (pos.roundToInt() + half).coerceAtMost(last)

    for (i in from..to) {
        val x = cx + (i - pos) * spacingPx
        val away = abs(x - cx) / cx                                  // 0 at the needle, 1 at the card edge
        val q = (i - pos) / BarSigma
        val bell = exp(-(q * q))                                     // 1 at the needle, falling to 0
        val edge = (1f - away * away).coerceIn(0f, 1f)               // fade toward the sides
        val vis = (appear * 1.6f - away * 0.6f).coerceIn(0f, 1f)
        if (vis <= 0f) continue
        val bar = maxBar * (BarFloor + (1f - BarFloor) * bell) * vis
        drawLine(
            ink.copy(alpha = (edge * (0.26f + 0.42f * bell) * vis).coerceIn(0f, 1f)),
            Offset(x, baseY - bar), Offset(x, baseY),
            barW, StrokeCap.Round,
        )
        labels[stops[i]]?.let { text ->
            drawText(
                text,
                color = ink,
                alpha = (edge * (0.2f + 0.4f * bell) * vis).coerceIn(0f, 1f),
                topLeft = Offset(x - text.size.width / 2f, labelTop),
            )
        }
    }
}

/** One short tick per notch, throttled so a fast drag does not queue vibrations. */
@Composable
private fun rememberTicker(): () -> Unit {
    val context = LocalContext.current
    val vibrator = remember(context) {
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
    return remember(vibrator) {
        var last = 0L
        {
            val now = SystemClock.uptimeMillis()
            if (now - last >= 30L) {
                last = now
                runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(8L, 160)) }
            }
            Unit
        }
    }
}


/** Grey dial, over the PNG dial, so the watch stands off the dark page. */
private fun DrawScope.dial(c: Offset, d: Float) {
    drawCircle(
        Brush.radialGradient(
            listOf(Color(0xFF9DA1A7), Color(0xFF6E7278)),
            center = c - Offset(0f, d * 0.25f), radius = d * 1.3f,
        ),
        d, c,
    )
}

/** Sector from `from` to `to` seconds, anticlockwise from ∞. One turn is one hour. */
private fun DrawScope.sector(c: Offset, d: Float, from: Float, to: Float, color: Color) {
    if (to <= from) return
    val radius = d * ColorRadius
    drawArc(
        color = color,
        startAngle = -90f - from / 10f,
        sweepAngle = -(to - from) / 10f,
        useCenter = true,
        topLeft = c - Offset(radius, radius),
        size = Size(radius * 2, radius * 2),
    )
}

/** Minute marks, inked dark on a light colour and light on a dark one. */
private fun DrawScope.ticks(c: Offset, d: Float, under: (Float) -> Color?) {
    for (m in 0 until 60) {
        val major = m % 5 == 0
        val a = Math.toRadians(m * 6.0)
        fun at(radius: Float) = c - Offset(sin(a).toFloat(), cos(a).toFloat()) * (d * radius)

        val color = when (val under = under(m * 60f)) {
            null -> Tick.copy(alpha = if (major) 1f else 0.5f)
            else -> {
                val luma = 0.3f * under.red + 0.59f * under.green + 0.11f * under.blue
                val ink = if (luma > 0.55f) Ink else Color(0xFFF4F6F8)
                ink.copy(alpha = if (major) 0.9f else 0.55f)
            }
        }
        drawLine(
            color,
            at(if (major) 0.64f else 0.67f), at(0.71f),
            d * if (major) 0.014f else 0.006f, StrokeCap.Round,
        )
    }
}

/** Dark labels: ∞ at the top, then 5…55 running anticlockwise. */
private fun DrawScope.numbers(c: Offset, d: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif", Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        letterSpacing = -0.03f
        color = 0xFF121417.toInt()
    }
    val bounds = android.graphics.Rect()
    val canvas = drawContext.canvas.nativeCanvas
    for (m in 0 until 60 step 5) {
        val label = if (m == 0) "∞" else m.toString()
        paint.textSize = d * if (m == 0) 0.23f else 0.135f
        paint.getTextBounds(label, 0, label.length, bounds)
        val a = Math.toRadians(m * 6.0)
        canvas.drawText(
            label,
            c.x - sin(a).toFloat() * d * 0.845f,
            c.y - cos(a).toFloat() * d * 0.845f - bounds.exactCenterY(),
            paint,
        )
    }
}

// Hand outlines traced from the reference art, as (position, half-width) pairs.
// Position 0 is the pivot and 1 is the tip; negative values are the tail.
private val MinuteShape = floatArrayOf(
    -0.341f, 0.017f, -0.334f, 0.029f, -0.320f, 0.043f, -0.303f, 0.051f,
    -0.289f, 0.052f, -0.275f, 0.051f, -0.256f, 0.044f, -0.242f, 0.033f,
    -0.233f, 0.021f, -0.221f, 0.016f, -0.211f, 0.016f, -0.200f, 0.019f,
    -0.190f, 0.029f, -0.185f, 0.028f, -0.176f, 0.017f, -0.162f, 0.011f,
    -0.079f, 0.009f, -0.070f, 0.010f, -0.058f, 0.015f, -0.049f, 0.027f,
    -0.032f, 0.042f, -0.023f, 0.047f, -0.004f, 0.051f, 0.020f, 0.047f,
    0.027f, 0.043f, 0.074f, 0.030f, 0.140f, 0.018f, 0.199f, 0.011f,
    0.261f, 0.010f, 0.296f, 0.011f, 0.357f, 0.018f, 0.438f, 0.036f,
    0.447f, 0.025f, 0.454f, 0.021f, 0.471f, 0.019f, 0.480f, 0.024f,
    0.492f, 0.039f, 0.499f, 0.045f, 0.513f, 0.052f, 0.525f, 0.055f,
    0.546f, 0.051f, 0.600f, 0.029f, 0.659f, 0.014f, 0.688f, 0.010f,
    0.773f, 0.007f, 0.992f, 0.008f, 0.999f, 0.004f,
)
private val HourShape = floatArrayOf(
    -0.481f, 0.018f, -0.471f, 0.041f, -0.454f, 0.058f, -0.434f, 0.069f,
    -0.401f, 0.075f, -0.384f, 0.073f, -0.364f, 0.065f, -0.347f, 0.054f,
    -0.327f, 0.031f, -0.314f, 0.024f, -0.290f, 0.023f, -0.280f, 0.027f,
    -0.270f, 0.039f, -0.264f, 0.042f, -0.244f, 0.023f, -0.223f, 0.014f,
    -0.120f, 0.013f, -0.100f, 0.018f, -0.067f, 0.061f, -0.050f, 0.074f,
    -0.020f, 0.085f, 0.000f, 0.087f, 0.014f, 0.086f, 0.044f, 0.076f,
    0.090f, 0.045f, 0.137f, 0.025f, 0.191f, 0.014f, 0.241f, 0.015f,
    0.291f, 0.024f, 0.334f, 0.041f, 0.341f, 0.040f, 0.358f, 0.027f,
    0.378f, 0.027f, 0.391f, 0.034f, 0.414f, 0.070f, 0.434f, 0.082f,
    0.468f, 0.088f, 0.488f, 0.083f, 0.565f, 0.041f, 0.618f, 0.024f,
    0.652f, 0.017f, 0.735f, 0.009f, 0.992f, 0.010f, 0.999f, 0.006f,
)

private fun DrawScope.hand(c: Offset, d: Float, angle: Float, len: Float, shape: FloatArray) {
    val l = d * len
    val path = Path().apply {
        moveTo(c.x, c.y - shape[0] * l)
        for (i in shape.indices step 2) lineTo(c.x + shape[i + 1] * l, c.y - shape[i] * l)
        for (i in shape.size - 2 downTo 0 step 2) lineTo(c.x - shape[i + 1] * l, c.y - shape[i] * l)
        close()
    }
    translate(-d * 0.018f, d * 0.03f) {
        rotate(angle, c) { drawPath(path, Color.Black.copy(alpha = 0.22f)) }
    }
    rotate(angle, c) { drawPath(path, Ink) }
}

private fun DrawScope.glass(c: Offset, d: Float) {
    drawCircle(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.10f),
            0.32f to Color.White.copy(alpha = 0.02f),
            0.75f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.04f),
            start = c + Offset(-d * 0.7f, -d * 0.7f),
            end = c + Offset(d * 0.7f, d * 0.7f),
        ),
        d, c,
    )
    // reflections on the domed crystal: thin at both ends, like real glass
    crescent(c, d * 0.90f, 196f, 78f, d * 0.070f, 0.08f)
    crescent(c, d * 0.915f, 200f, 70f, d * 0.026f, 0.42f)
    crescent(c, d * 0.915f, 28f, 46f, d * 0.014f, 0.18f)
    drawCircle(Color.Black.copy(alpha = 0.18f), d * 0.975f, c, style = Stroke(d * 0.05f))
}

/** A curved streak of light that tapers to a point at both ends. Angles are in degrees. */
private fun DrawScope.crescent(c: Offset, radius: Float, from: Float, sweep: Float, width: Float, alpha: Float) {
    val steps = 40
    fun point(i: Int, side: Float): Offset {
        val k = i / steps.toFloat()
        val a = (from + sweep * k) * PI.toFloat() / 180f
        val rr = radius + side * width / 2f * sin(PI.toFloat() * k).coerceAtLeast(0f)
        return Offset(c.x + rr * cos(a), c.y + rr * sin(a))
    }
    val shape = Path().apply {
        val first = point(0, 1f)
        moveTo(first.x, first.y)
        for (i in 1..steps) point(i, 1f).let { lineTo(it.x, it.y) }
        for (i in steps downTo 0) point(i, -1f).let { lineTo(it.x, it.y) }
        close()
    }
    drawPath(shape, Color.White.copy(alpha = alpha))
}

private fun DrawScope.flare(at: Offset, size: Float, strength: Float) {
    drawCircle(
        Brush.radialGradient(
            0f to Color.White.copy(alpha = strength),
            0.18f to Color.White.copy(alpha = strength * 0.3f),
            1f to Color.Transparent,
            center = at, radius = size,
        ),
        size, at, blendMode = BlendMode.Screen,
    )
}


// ───────────────────────── tap to focus ─────────────────────────

private val HoldGreenTop = Color(0xFF3BD671)      // still used by Done
private val HoldGreenBottom = Color(0xFF1FA755)

/** Gold and silver melted into each other: every stop is a blend of its neighbours, no hard edge. */
private val GoldSilverStops = arrayOf(
    0f to Color(0xFFC9CED4),      // silver
    0.18f to Color(0xFFDAD5C6),   // silver warming up
    0.38f to Color(0xFFE8CF8A),   // champagne
    0.56f to Color(0xFFD9AE45),   // gold
    0.76f to Color(0xFFDCCB98),   // gold cooling down
    1f to Color(0xFFC4C9CF),      // silver
)
private val GoldSilverBrush: Brush get() = Brush.horizontalGradient(*GoldSilverStops)
private val GoldGloss = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.34f), 0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.14f),
)
private val GoldInk = Color(0xFF2A2108)          // dark warm brown for text on gold / silver

/** A plain button: one tap, one haptic (from the caller), straight into full screen. */
@Composable
private fun FocusButton(modifier: Modifier, fontSize: TextUnit, onClick: () -> Unit) {
    Box(
        modifier
            .clip(CircleShape)
            .background(GoldSilverBrush)
            .background(GoldGloss)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text("Tap to Focus", color = GoldInk, fontSize = fontSize, fontWeight = FontWeight.SemiBold)
    }
}

// ───────────────────────── full screen ─────────────────────────

/** Crossfades [target] in place with a blur: the old text blurs out, the new one blurs in. */
@Composable
private fun BlurSwap(
    target: String,
    modifier: Modifier = Modifier,
    label: String,
    content: @Composable (text: String, modifier: Modifier) -> Unit,
) {
    AnimatedContent(
        targetState = target,
        modifier = modifier,
        contentAlignment = Alignment.Center,
        transitionSpec = {
            (fadeIn(tween(260)) togetherWith fadeOut(tween(220))) using SizeTransform(clip = false)
        },
        label = label,
    ) { text ->
        val blur by transition.animateDp(
            transitionSpec = { tween(260) },
            label = "$label blur",
        ) { if (it == EnterExitState.Visible) 0.dp else 10.dp }
        content(
            text,
            if (blur > 0.1.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier,
        )
    }
}

/** The line under the session name. Always the same block tall, so nothing under it jumps. */
@Composable
private fun FocusQuote(line: String, size: Dp) {
    BlurSwap(target = line, label = "focusLine") { text, swapMod ->
        val special = text == MagicQuote || text == MuseumQuote
        val leaving = text == LeaveQuote
        Text(
            text = text,
            modifier = swapMod.fillMaxWidth(0.84f),
            color = if (special) Color.Unspecified else QuoteCyan,
            fontFamily = CalSansFamily,
            // a fixed size for the leaving line: 3 lines on a small phone, 2 on a big one
            fontSize = if (leaving) 16.sp else (size.value * 0.046f).sp,
            fontWeight = FontWeight.Medium,
            style = if (special) {
                TextStyle(brush = Brush.linearGradient(listOf(FocusGold, Color(0xFFCBD0D6))))
            } else {
                TextStyle()
            },
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 3,
        )
    }
}

private class FocusText(val stat: AnnotatedString, val line: String)

/** The completion chime: loaded once, played the moment the session shows done. */
private class DoneChime(context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(1)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val id = runCatching {
        context.assets.openFd("sounds/done.mp3").use { pool.load(it, 1) }
    }.getOrDefault(0)

    fun play() {
        if (id != 0) runCatching { pool.play(id, 1f, 1f, 1, 0, 1f) }
    }

    fun release() = runCatching { pool.release() }
}

/** The session's track, played from the page when no service owns it (after done). */
private fun localTrack(context: Context): MediaPlayer? = runCatching {
    val p = MediaPlayer()
    p.setAudioAttributes(
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
    )
    context.assets.openFd(FocusService.MusicAsset)
        .use { p.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
    p.isLooping = true
    p.setVolume(0.7f, 0.7f)     // same level as the service
    p.prepare()
    p
}.getOrNull()

private fun humanTime(seconds: Float): String {
    val s = ceil(seconds.coerceAtLeast(0f)).toInt()
    return when {
        s >= 3600 -> {
            val m = (s % 3600) / 60
            if (m == 0) "${s / 3600}h" else "${s / 3600}h ${m}m"
        }
        s >= 60 -> "${(s + 59) / 60} min"
        else -> "$s sec"
    }
}

/** The owner's own two lines: they are shown in gold-to-silver. */
private const val MagicQuote = "The magic you are looking for is in the work you are avoiding."
private const val LeaveEarly = "Leave Early?"
private const val LeaveQuote = "You came this far on purpose. Do not hand back the gold you have already earned."
private const val MuseumQuote = "Museum of failure or gallery of trying..."

private val BreakLines = listOf(
    "Breathe. Stretch. Look far away for a moment.",
    "Rest is part of the work. Your gold is waiting.",
    "Drink some water. Come back sharper.",
    "A short pause now makes a stronger finish.",
)
private val StartLines = listOf(
    "The first minutes are the hardest. You have already started, and that is the win.",
    "Silver turns to gold slowly, then all at once. Stay with it.",
    "Phone down, mind here. You can do this.",
    "Begin well and the rest will follow.",
)
private val EarlyLines = listOf(
    "You can do it. Every minute you stay, the gold spreads.",
    "“The sun's rays do not burn until brought to a focus.”",
    MagicQuote,
    "Look at that, the first gold is showing. Keep going.",
    "Deep focus is a muscle, and you are building it right now.",
)
private val MidLines = listOf(
    "You are doing great. This is where focus is made.",
    "“It always seems impossible until it's done.”",
    MuseumQuote,
    "Most people quit around here. You are not most people.",
    "Stay with it. The hardest part is also the most worth it.",
)
private val LateLines = listOf(
    "Just a little more. You are so close now.",
    "“Fire tests gold, adversity tests brave men.”",
    "Look how far you have come. Do not stop now.",
    "The hard part is behind you. Keep your eyes on the dial.",
)
private val PushLines = listOf(
    "Final stretch. Give it everything you have got.",
    "Almost there. Finish what you started.",
    "Do not quit now, the gold is yours.",
    "These last minutes are the ones that count.",
)
private val FinalLines = listOf(
    "Less than a minute. Hold on, finish strong!",
    "Last seconds. You have earned this, stay with it.",
    "So close. Do not let go now!",
)
private val GoldLines = listOf(
    "Pure gold. Hold the shine until the very end.",
    "It is all gold now. Stay in it.",
    "Look at it shine. That is your focus.",
)
private val DoneLines = listOf(
    "You did it. You turned the whole clock to gold.",
    "Session complete. That was real focus.",
)

private fun focusText(
    progress: Float, elapsed: Float, total: Float, endless: Boolean, done: Boolean, onBreak: Boolean,
): FocusText {
    val pct = (progress * 100f).toInt().coerceIn(0, 100)
    val span = if (endless) 3600f else total
    val toGold = span * PureGoldAt - elapsed
    val left = total - elapsed
    val stat = buildAnnotatedString {
        fun num(t: String) = withStyle(SpanStyle(color = FocusGold)) { append(t) }
        fun word(t: String) = withStyle(SpanStyle(color = KomaColors.Cream)) { append(t) }
        when {
            done -> { num("100%"); word(" focused · pure gold") }
            else -> {
                num(if (endless) humanTime(elapsed) else "$pct%")
                word(" focused · ")
                when {
                    endless && toGold > 0f -> { num(humanTime(toGold)); word(" to pure gold") }
                    endless -> word("pure gold")
                    // one countdown only: "to pure gold" used to run to 1 sec and then restart as
                    // "left", so the last seconds played twice
                    else -> { num(humanTime(left)); word(" left") }
                }
            }
        }
    }
    val lines = when {
        done -> DoneLines
        onBreak -> BreakLines
        !endless && progress >= 0.5f && left <= 60f -> FinalLines
        !endless && progress >= 0.5f && (left <= 300f || progress >= 0.9f) && progress < PureGoldAt -> PushLines
        progress >= PureGoldAt -> if (!endless && left <= 300f) PushLines else GoldLines
        progress < 0.12f -> StartLines
        progress < 0.40f -> EarlyLines
        progress < 0.70f -> MidLines
        else -> LateLines
    }
    // the line changes every half minute, so it stays long enough to read
    return FocusText(stat, lines[(elapsed / 30f).toInt() % lines.size])
}

// ───────────────────────── take a break ─────────────────────────

private val FocusGold = Color(0xFFE2B04A)             // the same gold as the dust in the chains scene
private val QuoteCyan = Color(0xFF9EF9FF)             // the line under the session name
private val PleaShine = Color(0xFFB39AFF)             // the shine that runs over the "Stop, ..." line


private val BreakGreyTop = Color(0xFF9DA1A7)   // the clock's inner dial, top to bottom
private val BreakGreyBottom = Color(0xFF6E7278)
private val BreakInk = Color(0xFF141618)             // graphite ink, to match the grey capsule

/** 1 … 60 minutes, one notch each. */
private val BreakStops: List<Int> = (1..60).toList()
private val BreakLabels: Map<Int, String> = (5..60 step 5).associateWith { if (it == 60) "1h" else "${it}m" }

/** The filled music note. Off is the same note in grey. */
private const val MusicPath =
    "M10.147 2.022A.5.5 0 0 0 9.5 2.5v9.905a3.25 3.25 0 1 0 .995 2.165l.005-.07V7.177" +
        "l5.853 1.8A.5.5 0 0 0 17 8.5V5.977a2.5 2.5 0 0 0-1.765-2.39z"

private const val DoneBadgePath =
    "M6.347 3.752a2.75 2.75 0 0 1 3.818-1.582l1.283.632a1.25 1.25 0 0 0 1.104 0l1.283-.632" +
        "a2.75 2.75 0 0 1 3.682 1.253l.073.162l.063.167l.46 1.353c.125.368.414.657.782.782" +
        "l1.353.46a2.75 2.75 0 0 1 1.581 3.818l-.63 1.282a1.25 1.25 0 0 0 0 1.105l.63 1.283" +
        "a2.75 2.75 0 0 1-1.581 3.818l-1.354.46a1.25 1.25 0 0 0-.78.782l-.46 1.353" +
        "a2.75 2.75 0 0 1-3.82 1.581l-1.282-.632a1.25 1.25 0 0 0-1.104 0l-1.283.632" +
        "a2.75 2.75 0 0 1-3.818-1.581l-.46-1.354a1.25 1.25 0 0 0-.782-.78l-1.353-.46" +
        "a2.75 2.75 0 0 1-1.582-3.819l.632-1.283a1.25 1.25 0 0 0 0-1.105l-.632-1.282" +
        "a2.75 2.75 0 0 1 1.582-3.818l1.353-.46a1.25 1.25 0 0 0 .782-.782z" +
        "M16.28 8.97a.75.75 0 0 0-1.06 0l-4.47 4.47l-1.97-1.97a.75.75 0 0 0-1.06 1.06" +
        "l2.5 2.5a.75.75 0 0 0 1.06 0l5-5a.75.75 0 0 0 0-1.06"

@Composable
private fun CheckMark(color: Color, box: Dp) {
    // a 24 x 24 badge with the tick cut out of it (even-odd), so the capsule colour shows through
    val path = remember {
        PathParser().parsePathString(DoneBadgePath).toPath().apply { fillType = PathFillType.EvenOdd }
    }
    Canvas(Modifier.size(box)) {
        val k = size.minDimension / 24f
        withTransform({ scale(scaleX = k, scaleY = k, pivot = Offset.Zero) }) {
            drawPath(path, color)
        }
    }
}

// ── Break picker look ────────────────────────────────────────────────────────────────────────
private const val BarSigma = 7.5f        // how many notches the swell reaches on each side of the needle
private const val BarFloor = 0.2f        // far-away bars keep this share of the full height
private const val CapsuleCorner = 44     // corner of the black capsule in % (50 = full pill)
private const val BreakLabelsOn = true   // 5m / 10m / 15m under the bars; false = bars only, like the video

/** Minutes as two fixed digits, with the unit separate: 01m … 59m, 01h for an hour. */
private fun breakNumber(minutes: Int): String = if (minutes == 60) "01" else "%02d".format(minutes)
private fun breakUnit(minutes: Int): String = if (minutes == 60) "h" else "m"

/**
 * Where Hold to Focus was. A capsule: Take a break. Tap it and it grows upward into a
 * card with a ruler from 1 minute to 1 hour. The black Start capsule rises out of the bottom and
 * lands on top of the needle; the focus clock pauses for that long.
 * During a break the capsule counts it down and a tap resumes. When the time is up it becomes Done.
 */
@Composable
private fun BreakDock(
    width: Dp,
    capsuleH: Dp,
    openH: Dp,
    done: Boolean,
    onBreak: Boolean,
    breakLeft: Int,
    open: Boolean,
    onToggle: () -> Unit,
    pos: Animatable<Float, AnimationVector1D>,
    goal: MutableIntState,
    onStart: (Int) -> Unit,
    onResume: () -> Unit,
    onDone: () -> Unit,
) {
    val view = LocalView.current
    val haptics = rememberBreakHaptics()
    val tick = rememberTicker()
    val last = BreakStops.lastIndex
    val minutes by remember { derivedStateOf { BreakStops[pos.value.roundToInt().coerceIn(0, last)] } }

    // the same one-short-tick-per-notch haptic as the main timer timeline
    var seen by remember { mutableIntStateOf(minutes) }
    LaunchedEffect(minutes) {
        if (open && minutes != seen) tick()
        seen = minutes
    }

    val showCard = open && !done && !onBreak
    val expanded = showCard

    // The Start capsule rises out of the bottom and lands on the needle, with a little bounce.
    val lift = remember { Animatable(0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            delay(40)
            var landed = false
            lift.animateTo(1f, spring(dampingRatio = 0.66f, stiffness = 380f)) {
                if (!landed && value >= 1f) {
                    landed = true
                    haptics.land()
                }
            }
        } else if (lift.value > 0f) {
            lift.animateTo(0f, tween(160))
        }
    }

    val grow by animateFloatAsState(
        if (expanded) 1f else 0f, spring(dampingRatio = 0.86f, stiffness = 360f), label = "breakOpen",
    )
    val g = grow.coerceIn(0f, 1f)
    val closedFactor by animateFloatAsState(if (onBreak) 0.62f else 0.5f, tween(260), label = "breakWidth")
    val closedW = width * closedFactor
    val w = closedW + (width - closedW) * grow.coerceAtLeast(0f)
    val h = capsuleH + (openH - capsuleH) * grow.coerceAtLeast(0f)
    val shape = RoundedCornerShape(capsuleH / 2f)
    val ink = when {
        done -> Color.White
        onBreak -> GoldInk
        else -> BreakInk
    }
    val labelSize = (capsuleH.value * 0.36f).sp
    Box(Modifier.width(width).height(openH)) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .width(w)
                .height(h)
                .clip(shape)
                .then(
                    when {
                        onBreak -> Modifier.background(GoldSilverBrush).background(GoldGloss)
                        done -> Modifier.background(
                            Brush.verticalGradient(listOf(HoldGreenTop, HoldGreenBottom)),
                        )
                        else -> Modifier.background(
                            Brush.verticalGradient(listOf(BreakGreyTop, BreakGreyBottom)),
                        )
                    },
                )
                .border(1.dp, Color.White.copy(alpha = if (onBreak) 0.35f else 0.28f), shape)
                .clickable(
                    enabled = !expanded,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (!done) {
                        view.performHapticFeedback(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                            else HapticFeedbackConstants.LONG_PRESS,
                        )
                    }
                    when {
                        done -> onDone()
                        onBreak -> onResume()
                        else -> onToggle()
                    }
                },
        ) {
            // closed: Take a break, Resume with the time left, or Done
            if (g < 0.4f) {
                Row(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(capsuleH)
                        .graphicsLayer { alpha = (1f - g * 3f).coerceIn(0f, 1f) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (done) {
                        CheckMark(ink, capsuleH * 0.40f)
                        Spacer(Modifier.width(capsuleH * 0.12f))
                    }
                    Text(
                        text = when {
                            done -> "Done"
                            onBreak -> "Resume · %d:%02d".format(breakLeft / 60, breakLeft % 60)
                            else -> "Take a break"
                        },
                        color = ink,
                        fontFamily = CalSansFamily,
                        fontSize = labelSize,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }

            // open: the needle, the bars, and the Start capsule riding on top of the needle
            if (grow > 0.02f) {
                val btnH = capsuleH * 0.8f
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .requiredSize(width, openH)
                        .graphicsLayer { alpha = ((g - 0.4f) / 0.6f).coerceIn(0f, 1f) }
                        // the card swallows its own taps, so only the screen around it closes it
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {},
                ) {
                    BreakRuler(
                        pos = pos,
                        goal = goal,
                        lift = lift,
                        minutes = minutes,
                        width = width,
                        height = openH,
                        btnH = btnH,
                        restBottom = (capsuleH - btnH) / 2f,   // sits centred in the closed capsule
                        startW = closedW * 0.92f,
                        endW = width * 0.54f,
                        spacing = width * 0.037f,
                        onStart = {
                            view.performHapticFeedback(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                                else HapticFeedbackConstants.LONG_PRESS,
                            )
                            onStart(minutes)
                        },
                    )
                }
            }
        }
    }
}

/**
 * The break picker. Thin bars slide under a black needle and swell as they come close to it, then
 * shrink and fade toward the sides. The Start capsule is the needle's head: it rises out of the
 * bottom of the card and lands on top of the needle, and its minutes roll and blur as you scroll.
 * Drag anywhere on the card; let go and it keeps gliding, then settles on a minute.
 */
@Composable
private fun BreakRuler(
    pos: Animatable<Float, AnimationVector1D>,
    goal: MutableIntState,
    lift: Animatable<Float, AnimationVector1D>,
    minutes: Int,
    width: Dp,
    height: Dp,
    btnH: Dp,
    restBottom: Dp,
    startW: Dp,
    endW: Dp,
    spacing: Dp,
    onStart: () -> Unit,
) {
    val last = BreakStops.lastIndex
    val density = LocalDensity.current
    val spacingPx = with(density) { spacing.toPx() }
    val hPx = with(density) { height.toPx() }
    val btnHPx = with(density) { btnH.toPx() }
    val startWPx = with(density) { startW.toPx() }
    val endWPx = with(density) { endW.toPx() }
    val shadowPx = with(density) { 2.dp.toPx() }

    // where things sit in the card, top to bottom
    val restTop = btnHPx * 0.2f                                   // capsule once it has landed
    val startTop = hPx - with(density) { restBottom.toPx() } - btnHPx   // capsule before it rises
    val baseY = hPx * 0.74f                                       // bars stand on this line
    val maxBar = hPx * 0.22f                                      // tallest bar, right at the needle
    val needleEnd = baseY + hPx * 0.035f                          // the needle runs a little below the bars
    val needleW = btnHPx * 0.115f
    val barW = hPx * 0.02f

    val measurer = rememberTextMeasurer()
    val labelStyle = TextStyle(
        fontFamily = CalSansFamily,
        fontWeight = FontWeight.Medium,
        fontSize = (height.value * 0.085f).sp,
    )
    val labels = remember(labelStyle) {
        (if (BreakLabelsOn) BreakLabels else emptyMap()).mapValues { measurer.measure(it.value, labelStyle) }
    }
    val fillet = remember { Path() }

    Box(
        Modifier
            .width(width)
            .height(height)
            .rulerDrag(pos, goal, last, spacingPx),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val l = lift.value
            val lc = l.coerceIn(0f, 1f)
            val cx = size.width / 2f
            waveBars(
                pos = pos.value,
                stops = BreakStops,
                labels = labels,
                spacingPx = spacingPx,
                baseY = baseY,
                maxBar = maxBar,
                barW = barW,
                ink = BreakInk,
                appear = lc,
                labelTop = needleEnd + hPx * 0.03f,
            )

            // the needle hangs from the capsule and grows as the capsule rises
            val capBottom = startTop + (restTop - startTop) * l + btnHPx
            if (needleEnd + needleW / 2f > capBottom - 1f) {
                val needleTop = capBottom - btnHPx * 0.25f
                drawLine(
                    Color.Black.copy(alpha = 0.16f * lc),
                    Offset(cx + shadowPx, needleTop + shadowPx), Offset(cx + shadowPx, needleEnd + shadowPx),
                    needleW * 1.35f, StrokeCap.Round,
                )
                drawLine(BreakInk, Offset(cx, needleTop), Offset(cx, needleEnd), needleW, StrokeCap.Round)

                // a small curve where the needle joins the capsule, like the video
                val len = needleEnd - capBottom
                val r = needleW * 1.5f * (len / (needleW * 4f)).coerceIn(0f, 1f)
                if (r > 1f) {
                    val y0 = capBottom - 2f
                    val a = cx - needleW / 2f
                    val b = cx + needleW / 2f
                    fillet.reset()
                    fillet.moveTo(a - r, y0)
                    fillet.cubicTo(a - r / 3f, y0, a, y0 + r / 3f, a, y0 + r)
                    fillet.lineTo(b, y0 + r)
                    fillet.cubicTo(b, y0 + r / 3f, b + r / 3f, y0, b + r, y0)
                    fillet.close()
                    drawPath(fillet, BreakInk)
                }
            }
        }

        // the Start capsule: rises from the bottom, lands on the needle, rolls its minutes
        val shape = RoundedCornerShape(CapsuleCorner)
        val source = remember { MutableInteractionSource() }
        val pressed by source.collectIsPressedAsState()
        val press by animateFloatAsState(if (pressed) 0.95f else 1f, spring(dampingRatio = 0.6f, stiffness = 600f), label = "startPress")
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val l = lift.value
                    val w = (startWPx + (endWPx - startWPx) * l.coerceIn(0f, 1f)).roundToInt()
                    val hh = btnHPx.roundToInt()
                    val placeable = measurable.measure(Constraints.fixed(w, hh))
                    val x = ((constraints.maxWidth - w) / 2f).roundToInt()
                    val y = (startTop + (restTop - startTop) * l).roundToInt()
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.place(x, y) }
                }
                .graphicsLayer { scaleX = press; scaleY = press }
                .shadow(
                    elevation = 8.dp, shape = shape, clip = false,
                    ambientColor = Color.Black.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.35f),
                )
                .clip(shape)
                .background(BreakInk)
                .clickable(interactionSource = source, indication = null) { onStart() },
            contentAlignment = Alignment.Center,
        ) {
            StartLabel(minutes, (btnH.value * 0.38f).sp)
        }
    }
}

/** "Start 25m break", with fixed slots: only the two-digit number rolls and blurs. */
@Composable
private fun StartLabel(minutes: Int, size: TextUnit) {
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val style = TextStyle(
        fontFamily = CalSansFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = size,
        fontFeatureSettings = "tnum",
    )
    val numW = remember(size) { with(density) { widestTextWidth("00", measurer, style).toDp() } }
    val unitW = remember(size) {
        with(density) {
            maxOf(
                measurer.measure("h", style).size.width,
                measurer.measure("m", style).size.width,
            ).toDp()
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Text(
            text = "Start\u00A0",
            color = Color.White, style = style, maxLines = 1,
        )
        Box(Modifier.width(numW), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = minutes,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(60)) + slideInVertically(tween(95)) { dir * it / 2 }) togetherWith
                        (fadeOut(tween(40)) + slideOutVertically(tween(80)) { -dir * it / 2 }) using
                        SizeTransform(clip = false)
                },
                label = "breakMinutes",
            ) { m ->
                val blur by transition.animateDp(transitionSpec = { tween(80) }, label = "blur") {
                    if (it == EnterExitState.Visible) 0.dp else 3.dp
                }
                Text(
                    text = breakNumber(m),
                    modifier = if (blur > 0.1.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier,
                    color = Color.White, style = style, maxLines = 1,
                )
            }
        }
        Box(Modifier.width(unitW), contentAlignment = Alignment.Center) {
            Text(
                text = breakUnit(minutes),
                color = Color.White, style = style, maxLines = 1,
            )
        }
        Text(
            text = "\u00A0break",
            color = Color.White, style = style, maxLines = 1,
        )
    }
}

/** The soft thump when the break capsule lands; timeline ticks use rememberTicker. */
private class BreakHaptics(context: Context) {
    // Resolved on first use, so merely opening the full screen does no vibrator binder work.
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    fun land() {
        runCatching {
            vibrator?.vibrate(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
                else VibrationEffect.createOneShot(24L, 255),
            )
        }
    }
}

@Composable
private fun rememberBreakHaptics(): BreakHaptics {
    val context = LocalContext.current
    return remember(context) { BreakHaptics(context) }
}

// ───────────────────────── lift to leave ─────────────────────────

private val LeaveRed = Color(0xFFDC0000)
private val LeaveRedDeep = Color(0xFF7A0010)
private val LeaveRedHot = Color(0xFFFF5A3C)
private val KnobSize = 64.dp          // the circle the thumb lifts
private val KnobTouch = 88.dp         // touch area around it
private val LiftDistance = 120.dp     // how far to lift before letting go leaves
private val CancelDrop = 62.dp        // Cancel's centre, below the circle's centre
private const val ShimmerMillis = 1600
private const val DragNotches = 12    // haptic ticks on the way up

/**
 * The "lift to leave" page shown over the full screen after the cross is tapped.
 * Lift the circle past [LiftDistance] and let go: [onLeave]. Cancel: [onCancel].
 */
@Composable
internal fun LiftToLeave(centre: Dp, scale: Float = 1f, onLeave: () -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptics = remember(context) { LiftHaptics(context) }
    val leaveNow by rememberUpdatedState(onLeave)

    val threshold = with(density) { LiftDistance.toPx() }
    val knob = KnobSize * scale
    val knobTouch = KnobTouch * scale
    val cancelDrop = CancelDrop * scale
    var raw by remember { mutableFloatStateOf(0f) }        // how far the finger has lifted, px
    var notch by remember { mutableIntStateOf(0) }
    var dragging by remember { mutableStateOf(false) }
    var committed by remember { mutableStateOf(false) }
    var settle by remember { mutableStateOf<Job?>(null) }
    val fly = remember { Animatable(0f) }                  // 0..1, the circle leaving
    val armed by remember(threshold) { derivedStateOf { raw >= threshold } }

    // follows the finger up to the threshold, then resists like rubber
    fun shown() = if (raw <= threshold) raw else threshold + (raw - threshold) * 0.3f
    fun progress() = (raw / threshold).coerceIn(0f, 1f)

    fun springBack() {
        dragging = false
        notch = 0
        settle?.cancel()
        settle = scope.launch {
            animate(raw, 0f, animationSpec = spring(dampingRatio = 0.7f, stiffness = 320f)) { v, _ -> raw = v }
        }
    }

    fun commit() {
        if (committed) return
        committed = true
        dragging = false
        haptics.leave()
        settle?.cancel()
        // started first, then the page leaves at once: the circle melts while the page glides back
        scope.launch { fly.animateTo(1f, tween(550, easing = CubicBezierEasing(0.35f, 0f, 0.35f, 1f))) }
        leaveNow()
    }

    val loop = rememberInfiniteTransition(label = "lift")
    val shimmer = loop.animateFloat(
        0f, 1f, infiniteRepeatable(tween(ShimmerMillis, easing = LinearEasing), RepeatMode.Restart), label = "shimmer",
    )
    val drift = loop.animateFloat(
        0f, 1f, infiniteRepeatable(tween(5000, easing = LinearEasing), RepeatMode.Restart), label = "drift",
    )
    // the plea's violet shine runs at half the speed of Cancel's
    val plea = loop.animateFloat(
        0f, 1f, infiniteRepeatable(tween(ShimmerMillis * 2, easing = LinearEasing), RepeatMode.Restart), label = "plea",
    )

    Box(
        Modifier
            .fillMaxSize()
            // swallows taps, so nothing on the page behind can be pressed
            .pointerInput(Unit) { detectTapGestures { } },
    ) {
        // light dim at the top, easing into solid black over the bottom 30%
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.48f),
                        0.40f to Color.Black.copy(alpha = 0.52f),
                        0.52f to Color.Black.copy(alpha = 0.62f),
                        0.62f to Color.Black.copy(alpha = 0.90f),
                        0.70f to Color.Black,
                        1f to Color.Black,
                    ),
                ),
        )
        // red light rising from the bottom edge
        Canvas(Modifier.fillMaxSize()) {
            redRise(progress(), drift.value, 1f - fly.value)
        }

        // three arrows, lit one after another from the bottom up
        Canvas(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = centre + knob / 2 + 12.dp * scale)
                .size(width = 24.dp * scale, height = 32.dp * scale),
        ) {
            val fade = (1f - progress() * 2.5f).coerceIn(0f, 1f)
            val half = 9.dp.toPx() * scale
            val rise = 7.dp.toPx() * scale
            val step = 10.dp.toPx() * scale
            val stroke = Stroke(2.5.dp.toPx() * scale, cap = StrokeCap.Round, join = StrokeJoin.Round)
            for (i in 0..2) {                            // 0 = bottom arrow
                val local = (shimmer.value - i * 0.14f + 1f) % 1f
                val pulse = if (local < 0.55f) sin(PI.toFloat() * local / 0.55f) else 0f
                val top = 2.dp.toPx() * scale + (2 - i) * step
                val path = Path().apply {
                    moveTo(center.x - half, top + rise)
                    lineTo(center.x, top)
                    lineTo(center.x + half, top + rise)
                }
                drawPath(path, Color.White.copy(alpha = (0.14f + 0.60f * pulse) * fade), style = stroke)
            }
        }

        // stays put: the lift only makes it clearer, fully there at 90% of the way
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (centre - 14.dp * scale).coerceAtLeast(0.dp))
                .fillMaxWidth(0.80f)
                .height(60.dp * scale)
                .graphicsLayer {
                    alpha = (progress() / 0.9f).coerceIn(0f, 1f) * (1f - fly.value * 2f).coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Stop, I believe in you.\nJust a few more minutes, please.",
                modifier = Modifier
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val band = size.width * 0.5f
                        val x = -band + (size.width + 2f * band) * plea.value
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Transparent, PleaShine, Color.Transparent),
                                start = Offset(x - band / 2f, 0f),
                                end = Offset(x + band / 2f, size.height * 0.5f),
                            ),
                            blendMode = BlendMode.SrcAtop,   // the shine only lands on the letters
                        )
                    },
                color = QuoteCyan,
                fontFamily = CalSansFamily,
                fontSize = (18f * scale).sp,
                lineHeight = (25f * scale).sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
        }

        // The touch area stays still; only the circle drawn inside it moves.
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (centre - knobTouch / 2).coerceAtLeast(0.dp))
                .size(knobTouch)
                .semantics {
                    contentDescription = "Lift up to leave focus"
                    onClick(label = "Leave focus") { commit(); true }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = {
                            if (!committed) {
                                settle?.cancel()
                                dragging = true
                                notch = (progress() * DragNotches).toInt()
                                haptics.grab()
                            }
                        },
                        onDragEnd = { if (!committed) { if (armed) commit() else springBack() } },
                        onDragCancel = { if (!committed) springBack() },
                    ) { change, dy ->
                        change.consume()
                        if (committed) return@detectVerticalDragGestures
                        val wasArmed = raw >= threshold
                        raw = (raw - dy).coerceIn(0f, threshold * 2f)
                        val isArmed = raw >= threshold
                        val n = (progress() * DragNotches).toInt()
                        when {
                            isArmed && !wasArmed -> haptics.armed()
                            !isArmed && wasArmed -> haptics.disarmed()
                            !isArmed && n != notch -> haptics.tick(progress())
                        }
                        notch = n
                    }
                }
                // a plain tap gives a little hop, to show that it wants to be lifted
                .pointerInput(Unit) {
                    detectTapGestures {
                        if (committed) return@detectTapGestures
                        haptics.grab()
                        settle?.cancel()
                        settle = scope.launch {
                            animate(raw, threshold * 0.25f, animationSpec = tween(140)) { v, _ -> raw = v }
                            animate(raw, 0f, animationSpec = spring(dampingRatio = 0.5f, stiffness = 300f)) { v, _ -> raw = v }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val press by animateFloatAsState(if (dragging) 1.08f else 1f, label = "press")
            // at the letting-go point the arrow turns to point down, toward Cancel
            val flip by animateFloatAsState(
                if (armed) 180f else 0f, spring(dampingRatio = 0.7f, stiffness = 500f), label = "flip",
            )
            val blur = 46.dp * scale * fly.value      // Android 12 and up; older phones only fade
            Canvas(
                Modifier
                    .requiredSize(knob * 3)      // room around the circle, so the blur is not cut square
                    .graphicsLayer {
                        // on release it glides a little further up, shrinking and melting away
                        val f = fly.value
                        translationY = -(shown() + f * 70.dp.toPx())
                        val s = press * (1f - 0.20f * f)
                        scaleX = s
                        scaleY = s
                        alpha = (1f - f * f).coerceIn(0f, 1f)
                    }
                    .then(if (blur > 0.1.dp) Modifier.blur(blur, BlurredEdgeTreatment.Unbounded) else Modifier),
            ) {
                val d = knob.toPx()
                // red at rest, white once lifted: the red fades as the swipe goes up
                val t = progress()
                drawCircle(
                    Brush.verticalGradient(
                        listOf(
                            lerp(LeaveRedHot, Color.White, t),
                            lerp(LeaveRed, Color(0xFFE4E7EE), t),
                        ),
                        startY = center.y - d / 2f, endY = center.y + d / 2f,
                    ),
                    radius = d / 2f,
                )
                val ink = Color(0xFF14161A)
                val w = 2.5.dp.toPx() * scale
                val tip = center - Offset(0f, d * 0.17f)
                rotate(flip) {
                    drawLine(ink, center + Offset(0f, d * 0.17f), tip, w, StrokeCap.Round)
                    drawLine(ink, tip, tip + Offset(-d * 0.13f, d * 0.13f), w, StrokeCap.Round)
                    drawLine(ink, tip, tip + Offset(d * 0.13f, d * 0.13f), w, StrokeCap.Round)
                }
            }
        }

        // Cancel: plain gold words with a white shine sweeping across them
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (centre - cancelDrop - 20.dp * scale).coerceAtLeast(0.dp))
                .graphicsLayer { alpha = (1f - fly.value * 2f).coerceIn(0f, 1f) }
                .size(width = 120.dp * scale, height = 40.dp * scale)
                .clickable(
                    enabled = !committed,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    if (!committed) {
                        committed = true
                        dragging = false
                        settle?.cancel()
                        // the circle melts away the same way as on a successful lift
                        scope.launch {
                            fly.animateTo(1f, tween(550, easing = CubicBezierEasing(0.35f, 0f, 0.35f, 1f)))
                        }
                        onCancel()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "Cancel",
                modifier = Modifier
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        val band = size.width * 0.5f
                        val x = -band + (size.width + 2f * band) * shimmer.value
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Transparent, Color.White, Color.Transparent),
                                start = Offset(x - band / 2f, 0f),
                                end = Offset(x + band / 2f, size.height * 0.5f),
                            ),
                            blendMode = BlendMode.SrcAtop,   // the shine only lands on the letters
                        )
                    },
                color = FocusGold,
                fontFamily = CalSansFamily,
                fontSize = (18f * scale).sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/** One soft column of light: where it stands, how wide and tall (screen fractions), and its colour. */
private class Beam(val x: Float, val width: Float, val height: Float, val color: Color, val phase: Float)

private val Beams = listOf(
    Beam(0.04f, 0.30f, 0.34f, LeaveRedDeep, 0.0f),
    Beam(0.27f, 0.22f, 0.48f, LeaveRed, 0.35f),
    Beam(0.50f, 0.26f, 0.60f, LeaveRed, 0.7f),
    Beam(0.50f, 0.13f, 0.30f, LeaveRedHot, 0.15f),
    Beam(0.74f, 0.22f, 0.44f, LeaveRed, 0.55f),
    Beam(0.96f, 0.30f, 0.36f, LeaveRedDeep, 0.85f),
)

/** Nothing at rest; a red glow climbs the screen as [lift] goes from 0 to 1. */
private fun DrawScope.redRise(lift: Float, drift: Float, strength: Float) {
    val g = lift * strength
    drawRect(
        Brush.verticalGradient(
            0f to Color.Transparent, 1f to LeaveRed.copy(alpha = 0.60f * g),
            startY = size.height * (0.80f - 0.45f * lift), endY = size.height,
        ),
    )
    for (b in Beams) {
        val wave = sin(2f * PI.toFloat() * (drift + b.phase))
        val radius = size.width * b.width
        val tall = size.height * b.height * (0.30f + 0.70f * lift) * (1f + 0.08f * wave)
        val at = Offset(size.width * (b.x + 0.02f * wave), size.height)
        scale(scaleX = 1f, scaleY = tall / radius, pivot = at) {
            drawCircle(
                Brush.radialGradient(
                    0f to b.color.copy(alpha = 0.75f * g),
                    0.55f to b.color.copy(alpha = 0.28f * g),
                    1f to Color.Transparent,
                    center = at, radius = radius,
                ),
                radius, at, blendMode = BlendMode.Screen,
            )
        }
    }
}

/** Ticks that grow from subtle to strong, a thud when armed, a double beat on leaving. */
private class LiftHaptics(context: Context) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun buzz(millis: Long, amplitude: Int) {
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(millis, amplitude)) }
    }

    fun grab() = buzz(18L, 120)
    // longer as well as harder, so phones without strength control still feel it build
    fun tick(progress: Float) = buzz((14 + 18 * progress).toLong(), (80 + 175 * progress).toInt().coerceIn(1, 255))
    fun armed() = buzz(55L, 255)
    fun disarmed() = buzz(20L, 130)

    fun leave() {
        runCatching {
            vibrator?.vibrate(
                VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 80), intArrayOf(0, 220, 0, 255), -1),
            )
        }
    }
}
