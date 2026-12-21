package com.rajatxo.koma.ui.screens

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.rajatxo.koma.R
import kotlin.math.min

// ── Lutea playlist cover scroll-away constants (Mochy's CoverSoft) ──
private const val COVER_HEIGHT_FRACTION = 0.60f
private const val COVER_FOLLOW = 0.8f
private const val COVER_ZOOM = 0.22f
private const val COVER_FADE_FROM = 0.2f
private const val COVER_FADE_TO = 0.85f
private const val COVER_DIM = 0.22f
private const val DISSOLVE_RAMP_TO = 0.8f
private const val BLUR_MAX_RADIUS_PX = 30f
private const val BLUR_IN_TO = 0.55f
private val ZoomOrigin = TransformOrigin(0.5f, 0.35f)

// Test covers for now — swap for real Detox artwork later.
private val DetoxCovers = listOf(
    R.drawable.detox_cover_1,
    R.drawable.detox_cover_2,
    R.drawable.detox_cover_3,
    R.drawable.detox_cover_4,
)

private fun smoothstep(from: Float, to: Float, x: Float): Float {
    val t = ((x - from) / (to - from)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Detox tab page. The "Detox" title top-left and bottom nav are owned by HomeScreen.
 *
 * A full-bleed, swipeable cover carousel at the top (four test images for now).
 * Scrolling up rides the cover away and blurs it exactly like Lutea's playlist page;
 * the space below is ready for the blocker cards.
 */
@Composable
fun BlockerScreen(modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val screenW = maxWidth
        val screenH = maxHeight
        val density = LocalDensity.current
        // Same square cover rule as the Lutea playlist page: full width on a phone,
        // never taller than 60% of the screen.
        val coverH = minOf(screenW, screenH * COVER_HEIGHT_FRACTION)
        val coverPx = with(density) { coverH.toPx() }.coerceAtLeast(1f)

        val listState = rememberLazyListState()
        val progress = remember(listState, coverPx) {
            derivedStateOf {
                val offset = listState.firstVisibleItemScrollOffset.toFloat()
                if (listState.firstVisibleItemIndex == 0) {
                    (offset / coverPx).coerceIn(0f, 1f)
                } else {
                    1f
                }
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "cover") {
                DetoxCoverCarousel(
                    height = coverH,
                    scrollProgress = { progress.value },
                )
            }
            // Blocker cards land here next; this spacer gives the cover room to scroll
            // away and blur for now.
            item(key = "content") {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(screenH),
                )
            }
        }
    }
}

@Composable
private fun DetoxCoverCarousel(
    height: Dp,
    scrollProgress: () -> Float,
) {
    val pagerState = rememberPagerState(pageCount = { DetoxCovers.size })
    val canBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .graphicsLayer {
                val p = scrollProgress().coerceIn(0f, 1f)
                translationY = p * size.height * -COVER_FOLLOW
                val zoom = 1f + p * COVER_ZOOM
                scaleX = zoom
                scaleY = zoom
                transformOrigin = ZoomOrigin
                alpha = 1f - smoothstep(COVER_FADE_FROM, COVER_FADE_TO, p)
                compositingStrategy =
                    if (p > 0f) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }
            .drawWithContent {
                drawContent()
                val p = scrollProgress().coerceIn(0f, 1f)
                if (p > 0f) {
                    drawRect(Color.Black.copy(alpha = COVER_DIM * p))
                    val clear = 0.1f + 0.45f * smoothstep(0f, DISSOLVE_RAMP_TO, p)
                    val top = size.height * (1f - clear)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color.Black,
                            1f to Color.Transparent,
                            startY = top,
                            endY = size.height,
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, top),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - top),
                        blendMode = BlendMode.DstIn,
                    )
                }
            },
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            Image(
                painter = painterResource(DetoxCovers[page]),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (canBlur) {
                            val p = scrollProgress().coerceIn(0f, 1f)
                            val amount = smoothstep(0f, BLUR_IN_TO, p)
                            if (amount > 0.01f) {
                                val r = BLUR_MAX_RADIUS_PX * amount
                                renderEffect = RenderEffect.createBlurEffect(
                                    r, r, Shader.TileMode.CLAMP,
                                ).asComposeRenderEffect()
                            } else {
                                renderEffect = null
                            }
                        }
                    },
            )
        }

        // Top/bottom scrims so the Detox title and nav stay readable over bright covers.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.38f),
                        0.28f to Color.Transparent,
                        0.70f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.55f),
                    )
                ),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = height * 0.055f),
            horizontalArrangement = Arrangement.spacedBy(height * 0.018f),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(DetoxCovers.size) { i ->
                val active = pagerState.currentPage == i
                Box(
                    Modifier
                        .size(if (active) height * 0.018f else height * 0.013f)
                        .background(
                            Color.White.copy(alpha = if (active) 0.95f else 0.42f),
                            CircleShape,
                        ),
                )
            }
        }
    }
}
