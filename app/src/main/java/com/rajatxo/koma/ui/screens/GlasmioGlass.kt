package com.rajatxo.koma.ui.screens

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

internal enum class GlasmioGlassTone { Light, Dark }

/*
 * Live glass sampling for Koma's controls: the source content is recorded into a
 * GraphicsLayer behind the control, then drawBackdrop blurs and refracts it live.
 * Press feedback follows the glasmio sample (spring lift, drag stretch, finger glow).
 */

@Stable
class LiveBackdrop(
    val graphicsLayer: GraphicsLayer,
) : Backdrop {
    override val isCoordinatesDependent: Boolean = true
    var coordinates: LayoutCoordinates? by mutableStateOf(null)

    private var sourceVersion by mutableIntStateOf(0)
    private var consumerVersion by mutableIntStateOf(0)
    private var recording = false

    val version: Int get() = consumerVersion

    fun requestRecord() { sourceVersion++ }

    internal fun readSourceVersion(): Int = sourceVersion
    internal fun setRecording(value: Boolean) { recording = value }
    internal fun notifyRecorded() { consumerVersion++ }

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        @Suppress("UNUSED_VARIABLE") val tick = consumerVersion
        if (recording) return
        val consumer = coordinates ?: return
        val origin = this@LiveBackdrop.coordinates ?: return
        if (!origin.isAttached || !consumer.isAttached) return
        val offset = try {
            origin.localPositionOf(consumer)
        } catch (_: Exception) {
            runCatching { consumer.positionInWindow() - origin.positionInWindow() }.getOrNull()
        } ?: return
        withTransform({ translate(-offset.x, -offset.y) }) {
            runCatching { drawLayer(graphicsLayer) }
        }
    }
}

@Stable
internal class FrameBackdrop : Backdrop {
    override val isCoordinatesDependent: Boolean = true
    var frame: ImageBitmap? by mutableStateOf(null)
    var coordinates: LayoutCoordinates? by mutableStateOf(null)
    var version by mutableIntStateOf(0)

    override fun DrawScope.drawBackdrop(
        density: Density,
        coordinates: LayoutCoordinates?,
        layerBlock: (GraphicsLayerScope.() -> Unit)?,
    ) {
        @Suppress("UNUSED_VARIABLE") val tick = version
        val image = frame ?: return
        val consumer = coordinates ?: return
        val origin = this@FrameBackdrop.coordinates ?: return
        if (!origin.isAttached || !consumer.isAttached) return
        val offset = try {
            origin.localPositionOf(consumer)
        } catch (_: Exception) {
            runCatching { consumer.positionInWindow() - origin.positionInWindow() }.getOrNull()
        } ?: return
        withTransform({ translate(-offset.x, -offset.y) }) {
            drawImage(image, dstOffset = IntOffset.Zero, dstSize = origin.size)
        }
    }
}

internal fun Modifier.frameBackdropSource(backdrop: FrameBackdrop): Modifier =
    this then FrameBackdropSourceElement(backdrop)

private class FrameBackdropSourceElement(
    val backdrop: FrameBackdrop,
) : ModifierNodeElement<FrameBackdropSourceNode>() {
    override fun create() = FrameBackdropSourceNode(backdrop)

    override fun update(node: FrameBackdropSourceNode) {
        node.backdrop = backdrop
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "frameBackdropSource"
        properties["backdrop"] = backdrop
    }

    override fun equals(other: Any?): Boolean =
        other is FrameBackdropSourceElement && other.backdrop === backdrop

    override fun hashCode(): Int = backdrop.hashCode()
}

private class FrameBackdropSourceNode(
    var backdrop: FrameBackdrop,
) : GlobalPositionAwareModifierNode, Modifier.Node() {
    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) backdrop.coordinates = coordinates
    }

    override fun onDetach() {
        backdrop.coordinates = null
    }
}

internal fun DrawScope.recordLiveBackdrop(
    backdrop: LiveBackdrop,
    block: DrawScope.() -> Unit,
): Boolean {
    val recorded = runCatching {
        backdrop.setRecording(true)
        try {
            backdrop.graphicsLayer.record { block() }
        } finally {
            backdrop.setRecording(false)
        }
    }.isSuccess
    if (recorded) backdrop.notifyRecorded()
    return recorded
}

@Composable
internal fun rememberLiveBackdrop(): LiveBackdrop {
    val layer = rememberGraphicsLayer()
    val backdrop = remember(layer) { LiveBackdrop(layer) }
    DisposableEffect(backdrop) { onDispose { backdrop.coordinates = null } }
    return backdrop
}

internal fun Modifier.liveBackdropSource(backdrop: LiveBackdrop): Modifier =
    this then LiveBackdropSourceElement(backdrop)

private class LiveBackdropSourceElement(
    val backdrop: LiveBackdrop,
) : ModifierNodeElement<LiveBackdropSourceNode>() {
    override fun create() = LiveBackdropSourceNode(backdrop)

    override fun update(node: LiveBackdropSourceNode) {
        if (node.backdrop !== backdrop) {
            node.backdrop = backdrop
            node.invalidateDraw()
        }
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "liveBackdropSource"
        properties["backdrop"] = backdrop
    }

    override fun equals(other: Any?): Boolean =
        other is LiveBackdropSourceElement && other.backdrop === backdrop

    override fun hashCode(): Int = backdrop.hashCode()
}

private class LiveBackdropSourceNode(
    var backdrop: LiveBackdrop,
) : DrawModifierNode, GlobalPositionAwareModifierNode, Modifier.Node() {
    override fun ContentDrawScope.draw() {
        @Suppress("UNUSED_VARIABLE") val version = backdrop.readSourceVersion()
        val layer = backdrop.graphicsLayer
        val recorded = runCatching {
            backdrop.setRecording(true)
            try {
                layer.record {
                    this@draw.drawContent()
                }
            } finally {
                backdrop.setRecording(false)
            }
        }.isSuccess
        if (recorded) {
            drawLayer(layer)
            backdrop.notifyRecorded()
        } else {
            drawContent()
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        if (coordinates.isAttached) backdrop.coordinates = coordinates
    }

    override fun onDetach() {
        backdrop.coordinates = null
    }
}

@Composable
internal fun rememberGlassPress(): GlassPress {
    val scope = rememberCoroutineScope()
    return remember(scope) { GlassPress(scope) }
}

@Stable
internal class GlassPress internal constructor(
    private val scope: CoroutineScope,
) {
    private val press = Animatable(0f, 0.001f)
    private val glow = Animatable(0f, 0.001f)
    private val dissipation = Animatable(0f, 0.001f)
    private val position = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
    private var start = Offset.Zero
    private var down = false

    val pressValue: Float get() = press.value
    val glowValue: Float get() = glow.value
    val dissipationValue: Float get() = dissipation.value
    val offset: Offset get() = position.value - start
    val positionValue: Offset get() = position.value

    fun start(at: Offset) {
        down = true
        start = at
        scope.launch {
            launch { press.animateTo(1f, spring(0.5f, 300f, 0.001f)) }
            launch { glow.animateTo(1f, spring(1f, 3947.8418f, 0.001f)) }
            launch { dissipation.snapTo(0f) }
            launch { position.snapTo(at) }
        }
    }

    fun move(to: Offset) {
        if (!down) return
        scope.launch { position.snapTo(to) }
    }

    fun end() {
        if (!down) return
        down = false
        scope.launch {
            launch { press.animateTo(0f, spring(0.5f, 300f, 0.001f)) }
            launch { glow.animateTo(0f, spring(1f, 157.91367f, 0.001f)) }
            launch { dissipation.animateTo(1f, spring(1f, 157.91367f, 0.001f)) }
            launch { position.animateTo(start, spring(0.5f, 300f, Offset.VisibilityThreshold)) }
        }
    }

    val gestureModifier: Modifier
        get() = Modifier.pointerInput(this) {
            awaitEachGesture {
                val downChange = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial,
                )
                start(downChange.position)
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == downChange.id } ?: break
                        if (!change.pressed) break
                        move(change.position)
                    }
                } finally {
                    end()
                }
            }
        }
}

private val LightGlassHighlight = Highlight(
    width = 0.9.dp,
    blurRadius = 0.6.dp,
    alpha = 0.85f,
)
private val DarkGlassHighlight = Highlight(
    width = 0.8.dp,
    blurRadius = 0.6.dp,
    alpha = 0.65f,
)

@Suppress("DEPRECATION")
private fun Modifier.staticGlasmioGlass(
    shape: Shape,
    tone: GlasmioGlassTone,
    elevation: Dp,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.34f else 0.24f),
        spotColor = Color.Black.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.44f else 0.30f),
    )
    .clip(shape)
    .drawWithCache {
        val path = shape.toGlassPath(size, layoutDirection, this)
        val stroke = max(1f, 1.1f * density)
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        val rim = Brush.verticalGradient(
            0f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.78f else 0.62f),
            0.34f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.20f else 0.15f),
            0.72f to Color.White.copy(alpha = 0.07f),
            1f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.32f else 0.24f),
        )
        val keyHighlight = Brush.linearGradient(
            0f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Light) 0.62f else 0.54f),
            0.20f to Color.White.copy(alpha = 0.18f),
            0.52f to Color.Transparent,
            0.84f to Color.White.copy(alpha = 0.02f),
            1f to Color.White.copy(alpha = 0.18f),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        )
        val sheen = Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.10f),
            0.32f to Color.White.copy(alpha = 0.03f),
            0.56f to Color.Transparent,
            0.82f to Color.Transparent,
            1f to Color.White.copy(alpha = 0.05f),
            start = Offset(0f, 0f),
            end = Offset(w, h),
        )
        onDrawBehind {
            clipPath(path) {
                if (tone == GlasmioGlassTone.Light) {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0.30f),
                            0.45f to Color.White.copy(alpha = 0.18f),
                            1f to Color.White.copy(alpha = 0.11f),
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.38f),
                            0.45f to Color.White.copy(alpha = 0.10f),
                            1f to Color.Transparent,
                            center = Offset(w * 0.30f, -h * 0.22f),
                            radius = max(w, h) * 0.85f,
                        ),
                    )
                    drawRect(
                        Brush.verticalGradient(
                            0.66f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.10f),
                        ),
                    )
                } else {
                    drawRect(
                        Brush.verticalGradient(
                            0f to Color(0xFF33333A).copy(alpha = 0.62f),
                            0.38f to Color(0xFF1D1D21).copy(alpha = 0.72f),
                            1f to Color(0xFF0B0B0E).copy(alpha = 0.84f),
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.20f),
                            0.45f to Color.White.copy(alpha = 0.04f),
                            1f to Color.Transparent,
                            center = Offset(w * 0.32f, -h * 0.26f),
                            radius = max(w, h) * 0.82f,
                        ),
                    )
                    drawRect(
                        Brush.radialGradient(
                            0f to Color.White.copy(alpha = 0.08f),
                            1f to Color.Transparent,
                            center = Offset(w * 0.50f, h * 1.08f),
                            radius = max(w * 0.72f, h * 0.82f),
                        ),
                    )
                }
                drawRect(sheen)
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.52f to Color.Black.copy(alpha = 0.05f),
                        1f to Color.Black.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.28f else 0.13f),
                    ),
                    style = Stroke(width = stroke * 2.2f),
                )
            }
            drawPath(path, rim, style = Stroke(width = stroke))
            clipPath(path) {
                drawPath(path, keyHighlight, style = Stroke(width = stroke * 1.25f))
            }
            if (minDim > 0f) {
                val glintY = stroke * 0.75f
                drawLine(
                    brush = Brush.horizontalGradient(
                        0f to Color.Transparent,
                        0.5f to Color.White.copy(alpha = if (tone == GlasmioGlassTone.Dark) 0.24f else 0.34f),
                        1f to Color.Transparent,
                        startX = w * 0.16f,
                        endX = w * 0.84f,
                    ),
                    start = Offset(w * 0.16f, glintY),
                    end = Offset(w * 0.84f, glintY),
                    strokeWidth = stroke * 0.9f,
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
    }

private fun Shape.toGlassPath(size: Size, layoutDirection: LayoutDirection, density: Density): Path =
    when (val outline = createOutline(size, layoutDirection, density)) {
        is Outline.Generic -> outline.path
        is Outline.Rounded -> Path().apply { addRoundRect(outline.roundRect) }
        is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    }

/**
 * Glass face over [backdrop]. [press] animates press lift, drag stretch and the
 * finger-following highlight; surface tint stays below the control's content.
 */
internal fun Modifier.glasmioGlass(
    backdrop: Backdrop?,
    shape: Shape,
    tone: GlasmioGlassTone = GlasmioGlassTone.Dark,
    press: GlassPress? = null,
    blurRadius: Dp = 16.dp,
    elevation: Dp = 6.dp,
): Modifier {
    val light = tone == GlasmioGlassTone.Light
    val live = backdrop != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val layerBlock: (GraphicsLayerScope.() -> Unit)? = press?.let { state ->
        {
            val p = state.pressValue.coerceIn(0f, 1.08f)
            val height = size.height.coerceAtLeast(1f)
            val width = size.width.coerceAtLeast(1f)
            val minDim = size.minDimension.coerceAtLeast(1f)
            val lift = 4.dp.toPx() / height
            val scale = 1f + lift * p
            val off = state.offset
            scaleX = scale
            scaleY = scale
            translationX = minDim * tanh(0.05f * off.x / minDim)
            translationY = minDim * tanh(0.05f * off.y / minDim)
            if (off != Offset.Zero) {
                val dragScale = 4.dp.toPx() / height
                val angle = atan2(off.y, off.x)
                scaleX += dragScale * abs(cos(angle) * off.x / size.maxDimension.coerceAtLeast(1f)) *
                    (width / height).coerceAtMost(1f)
                scaleY += dragScale * abs(sin(angle) * off.y / size.maxDimension.coerceAtLeast(1f)) *
                    (height / width).coerceAtMost(1f)
            }
        }
    }
    val base = this.then(if (press != null) press.gestureModifier else Modifier)
    val liveModifier = if (live) {
        base.drawBackdrop(
            backdrop = backdrop!!,
            shape = { shape },
            effects = {
                colorControls(saturation = if (light) 1.15f else 1.25f)
                blur(blurRadius.toPx(), TileMode.Clamp)
                if (shape is CornerBasedShape) {
                    lens(
                        refractionHeight = minOf(16.dp.toPx(), size.minDimension * 0.42f),
                        refractionAmount = minOf(size.minDimension * 0.16f, 20.dp.toPx()),
                        depthEffect = !light,
                        chromaticAberration = !light,
                    )
                }
            },
            highlight = { if (light) LightGlassHighlight else DarkGlassHighlight },
            shadow = {
                Shadow(
                    radius = elevation,
                    color = Color.Black,
                    alpha = if (light) 0.24f else 0.36f,
                )
            },
            layerBlock = layerBlock,
            onDrawSurface = {
                val outline = shape.createOutline(size, layoutDirection, this)
                drawOutline(outline, if (light) Color.White.copy(alpha = 0.13f) else Color.Black.copy(alpha = 0.36f))
                drawOutline(
                    outline,
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (light) 0.22f else 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.28f, -size.height * 0.15f),
                        radius = size.maxDimension * 0.95f,
                    ),
                )
                drawOutline(
                    outline,
                    Brush.verticalGradient(
                        0.55f to Color.Transparent,
                        1f to Color.Black.copy(alpha = if (light) 0.08f else 0.20f),
                    ),
                )
            },
        )
    } else {
        base.staticGlasmioGlass(shape, tone, elevation)
    }
    return liveModifier.drawWithContent {
        // Observe source recordings so the live backdrop redraws when its content changes.
        val source = backdrop
        @Suppress("UNUSED_VARIABLE") val liveTick = (source as? LiveBackdrop)?.version
        @Suppress("UNUSED_VARIABLE") val frameTick = (source as? FrameBackdrop)?.version
        drawContent()
        if (live && press != null) {
            val glow = press.glowValue
            if (glow > 0.001f) {
                val dissipation = press.dissipationValue
                val p = press.positionValue
                val center = Offset(
                    p.x.coerceIn(0f, size.width),
                    p.y.coerceIn(0f, size.height),
                )
                drawOutline(
                    shape.createOutline(size, layoutDirection, this),
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = (if (light) 0.34f else 0.26f) * glow),
                            Color.White.copy(alpha = 0.10f * glow),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = size.maxDimension * (0.72f + 0.9f * dissipation),
                    ),
                )
            }
        }
    }
}
