package dev.asfakul.yumeiro.ui.components.litestream

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import dev.asfakul.yumeiro.ui.components.litestream.ScreenRoute
import dev.asfakul.yumeiro.ui.theme.LiteStreamMotion
import kotlinx.coroutines.CancellationException

/**
 * LOCKED 1:1 Predictive Back Container + 1st-Party Google M3 Forward Transitions:
 * - Predictive Back: Scales outgoing screen 1.0f -> 0.89f, shifts away from swiped edge,
 *   rounds corners 0.dp -> 28.dp, reveals live previous screen underneath, and drives
 *   [onBackProgressChange] 1:1 so the root MorphingBottomBar interpolates simultaneously.
 * - Forward Standard Screens: M3 Shared Axis X (±30.dp glide + 30%/70% fade, 260ms).
 * - Forward Video Player: M3 Container Transform (scale/clip expansion, 310ms).
 */
@Composable
fun PredictiveBackContainer(
    currentRoute: ScreenRoute,
    previousRoute: ScreenRoute?,
    canGoBack: Boolean,
    playerOriginBounds: Rect?,
    onBackProgressChange: (Float) -> Unit,
    onCommitBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (ScreenRoute) -> Unit
) {
    var backProgress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val density = LocalDensity.current

    PredictiveBackHandler(enabled = canGoBack) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                swipeEdge = backEvent.swipeEdge
                backProgress = backEvent.progress
                onBackProgressChange(backEvent.progress)
            }
            // Gesture committed
            backProgress = 0f
            onBackProgressChange(0f)
            onCommitBack()
        } catch (_: CancellationException) {
            // Gesture cancelled — snap back cleanly
            backProgress = 0f
            onBackProgressChange(0f)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Live previous screen peeking underneath during active 1:1 predictive back scrub
        if (backProgress > 0.001f && previousRoute != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val underScale = lerp(0.96f, 1f, backProgress)
                        scaleX = underScale
                        scaleY = underScale
                        alpha = lerp(0.75f, 1f, backProgress)
                    }
            ) {
                content(previousRoute)
            }
        }

        // Active foreground screen with M3 Shared Axis X / Container Transform & 1:1 Back transform
        val cornerDp = lerp(0f, LiteStreamMotion.BACK_MAX_CORNER_DP, backProgress).dp
        val outScale = lerp(1f, LiteStreamMotion.BACK_MIN_SCALE, backProgress)
        val shiftSign = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val shiftPx = with(density) { (22.dp * backProgress).toPx() * shiftSign }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = outScale
                    scaleY = outScale
                    translationX = shiftPx
                }
                .clip(RoundedCornerShape(cornerDp))
        ) {
            AnimatedContent(
                targetState = currentRoute,
                transitionSpec = {
                    buildForwardTransition(
                        from = initialState,
                        to = targetState,
                        densityPx = with(density) { LiteStreamMotion.SHARED_AXIS_SLIDE_DP.dp.toPx().toInt() },
                        hasOrigin = playerOriginBounds != null
                    )
                },
                label = "LiteStreamScreenTransition"
            ) { route ->
                content(route)
            }
        }
    }
}

private fun buildForwardTransition(
    from: ScreenRoute,
    to: ScreenRoute,
    densityPx: Int,
    hasOrigin: Boolean
): ContentTransform {
    // Root tab switches stay crisp and instant-feeling (fade-through)
    if (from.isRootTab && to.isRootTab) {
        return fadeIn(tween(150)) togetherWith fadeOut(tween(120))
    }

    // Video Player uses M3 Container Transform expansion (310ms)
    if (to is ScreenRoute.Player) {
        val enter = scaleIn(
            initialScale = if (hasOrigin) 0.86f else 0.92f,
            animationSpec = tween(
                durationMillis = LiteStreamMotion.CONTAINER_TRANSFORM_DURATION_MS,
                easing = LiteStreamMotion.EmphasizedDecelerate
            )
        ) + fadeIn(tween(160))
        val exit = fadeOut(tween(180))
        return enter togetherWith exit
    }

    // All other forward navigations use 1st-party Google M3 Shared Axis X (260ms, ±30dp)
    val enter = slideInHorizontally(
        initialOffsetX = { densityPx },
        animationSpec = tween(
            durationMillis = LiteStreamMotion.SHARED_AXIS_DURATION_MS,
            easing = LiteStreamMotion.EmphasizedDecelerate
        )
    ) + fadeIn(
        animationSpec = tween(
            durationMillis = 180,
            delayMillis = 70
        )
    )
    val exit = slideOutHorizontally(
        targetOffsetX = { -densityPx },
        animationSpec = tween(
            durationMillis = LiteStreamMotion.SHARED_AXIS_DURATION_MS,
            easing = LiteStreamMotion.EmphasizedDecelerate
        )
    ) + fadeOut(animationSpec = tween(durationMillis = 80))

    return enter togetherWith exit
}
