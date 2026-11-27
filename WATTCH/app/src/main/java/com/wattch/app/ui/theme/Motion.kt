package com.wattch.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ==========================================
// WATTCH MOTION SETTINGS
// ==========================================

object Motion {
    const val Fast = 140
    const val Standard = 260
    const val Enter = 380
    const val Chart = 550

    const val StaggerStep = 40
    const val StaggerMax = 8

    val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val Exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)
}

// ==========================================
// REDUCE MOTION
// ==========================================

val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberSystemReduceMotion(): Boolean {
    val context = LocalContext.current

    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

// ==========================================
// BUTTON PRESS ANIMATION
// ==========================================

fun Modifier.pressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.97f
): Modifier = composed {

    val reduce = LocalReduceMotion.current
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pressScale"
    )

    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

// ==========================================
// STAGGERED ENTRANCE ANIMATION
// ==========================================

fun Modifier.staggeredEnter(
    index: Int = 0,
    offsetY: Dp = 12.dp
): Modifier = composed {

    val reduce = LocalReduceMotion.current

    val progress = remember {
        Animatable(if (reduce) 1f else 0f)
    }

    LaunchedEffect(reduce) {
        if (reduce) {
            progress.snapTo(1f)
        } else {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = Motion.Enter,
                    delayMillis = index.coerceIn(0, Motion.StaggerMax) *
                            Motion.StaggerStep,
                    easing = Motion.Emphasized
                )
            )
        }
    }

    val px = with(LocalDensity.current) {
        offsetY.toPx()
    }

    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * px
    }
}

// ==========================================
// SKELETON SHIMMER ANIMATION
// ==========================================

fun Modifier.shimmer(): Modifier = composed {

    val reduce = LocalReduceMotion.current

    val base = MaterialTheme.colorScheme.surfaceVariant

    val dark = base.luminance() < 0.5f

    val highlight = if (dark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.White.copy(alpha = 0.55f)
    }

    if (reduce) {
        drawBehind {
            drawRect(base)
        }
    } else {
        val transition = rememberInfiniteTransition(
            label = "shimmer"
        )

        val p by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = 1500,
                    easing = LinearEasing
                )
            ),
            label = "shimmerPhase"
        )

        drawBehind {
            val w = size.width.coerceAtLeast(1f)
            val x = -w + p * 3f * w

            drawRect(base)

            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        highlight,
                        Color.Transparent
                    ),
                    start = Offset(x, 0f),
                    end = Offset(x + w, 0f)
                )
            )
        }
    }
}