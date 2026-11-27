package com.wattch.app.ui.components

import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wattch.app.ui.theme.ForestGradient
import com.wattch.app.ui.theme.WattchAccent
import kotlinx.coroutines.delay

/** Brand easing: quick start, soft landing. */
val WattchEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** True when the user turned animations off (Developer options or Settings > Remove animations). */
@Composable
fun rememberReduceMotion(): Boolean {
    val ctx = LocalContext.current
    return remember {
        Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

// ---------------------------------------------------------------- entrance

/** Fades and lifts an element in once, staggered by [index]. Rests immediately under reduced motion. */
fun Modifier.enterAnimation(index: Int = 0, distance: Dp = 18.dp): Modifier = composed {
    val reduce = rememberReduceMotion()
    val progress = remember { Animatable(if (reduce) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduce) {
            delay((index * 70L).coerceAtMost(420L))
            progress.animateTo(1f, tween(480, easing = WattchEase))
        }
    }
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { distance.toPx() }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * px
    }
}

// ---------------------------------------------------------------- press feedback

/** Squeezes to 97% while pressed. Pass the same interaction source the clickable uses. */
fun Modifier.pressScale(source: MutableInteractionSource, pressed: Float = 0.97f): Modifier = composed {
    val isPressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(
        if (isPressed) pressed else 1f,
        spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "press"
    )
    scale(s)
}

// ---------------------------------------------------------------- numbers

/** Counts a value up from 0 the first time it appears, then follows changes smoothly. */
@Composable
fun rememberCountUp(target: Double, millis: Int = 900): Double {
    val reduce = rememberReduceMotion()
    var start by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { start = true }
    val v by animateFloatAsState(
        targetValue = if (start || reduce) target.toFloat() else 0f,
        animationSpec = tween(if (reduce) 0 else millis, easing = FastOutSlowInEasing),
        label = "count"
    )
    return v.toDouble()
}

// ---------------------------------------------------------------- skeletons

/** Diagonal light sweep for placeholders. */
fun Modifier.shimmer(): Modifier = composed {
    val reduce = rememberReduceMotion()
    val base = MaterialTheme.colorScheme.surfaceVariant
    val glint = MaterialTheme.colorScheme.surface
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(
        initialValue = -400f, targetValue = 1200f,
        animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "x"
    )
    drawBehind {
        drawRect(
            if (reduce) Brush.linearGradient(listOf(base, base))
            else Brush.linearGradient(listOf(base, glint, base), Offset(x, 0f), Offset(x + 400f, 220f))
        )
    }
}

@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, height: Dp = 16.dp, shape: Shape = RoundedCornerShape(8.dp)) {
    Box(modifier.height(height).clip(shape).shimmer())
}

@Composable
private fun SkeletonCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    WattchCard(modifier) { content() }
}

/** Placeholder with the same layout as DashboardScreen so nothing jumps when content arrives. */
@Composable
fun DashboardSkeleton() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SkeletonBlock(Modifier.fillMaxWidth().height(176.dp), 176.dp, RoundedCornerShape(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            repeat(2) {
                SkeletonCard(Modifier.weight(1f)) {
                    SkeletonBlock(Modifier.width(80.dp), 12.dp)
                    Spacer(Modifier.height(10.dp))
                    SkeletonBlock(Modifier.width(60.dp), 24.dp)
                    Spacer(Modifier.height(8.dp))
                    SkeletonBlock(Modifier.width(70.dp), 12.dp)
                }
            }
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(84.dp), 84.dp, RoundedCornerShape(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            repeat(4) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    SkeletonBlock(Modifier.size(56.dp), 56.dp, RoundedCornerShape(18.dp))
                    Spacer(Modifier.height(8.dp))
                    SkeletonBlock(Modifier.width(48.dp), 10.dp)
                }
            }
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(230.dp), 230.dp, RoundedCornerShape(24.dp))
    }
}

/**
 * Shows [skeleton] for at least [minMillis] on first entry, then crossfades to content.
 * The repositories are in-memory today, so this stops the skeleton flashing for a single frame.
 * Once data loads asynchronously, replace the timer with the real loading flag.
 */
@Composable
fun rememberFirstLoad(minMillis: Long = 650L): Boolean {
    val reduce = rememberReduceMotion()
    var loading by remember { mutableStateOf(!reduce) }
    LaunchedEffect(Unit) { if (!reduce) { delay(minMillis); loading = false } }
    return loading
}

// ---------------------------------------------------------------- brand loaders

/** Five bars that rise and fall, echoing the energy bar chart. Used inside buttons and for inline loading. */
@Composable
fun BarLoader(modifier: Modifier = Modifier, color: Color = Color.White, barHeight: Dp = 18.dp) {
    val t = rememberInfiniteTransition(label = "bars")
    Row(modifier.height(barHeight), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
        repeat(5) { i ->
            val h by t.animateFloat(
                0.3f, 1f,
                infiniteRepeatable(tween(520, delayMillis = i * 90, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "b$i"
            )
            Box(Modifier.width(3.dp).height(barHeight * h).background(color, RoundedCornerShape(2.dp)))
        }
    }
}

/** Small live dot for "Active" style status labels. */
@Composable
fun PulsingDot(modifier: Modifier = Modifier, color: Color = WattchAccent, size: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "dot")
    val ring by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "ring")
    Box(modifier.size(size * 2.2f), contentAlignment = Alignment.Center) {
        Box(Modifier.size(size * (1f + ring * 1.2f)).alpha(1f - ring).background(color, CircleShape))
        Box(Modifier.size(size).background(color, CircleShape))
    }
}

/**
 * Full-screen branded loader for app launch or a heavy transition.
 * The logo breathes while two rings radiate from it.
 */
@Composable
fun WattchLoadingScreen(message: String = "Loading your household…") {
    val reduceMotion = rememberReduceMotion()

    val transition = rememberInfiniteTransition(label = "wattch-loading")

    val breathe by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo-breathe"
    )

    val ring1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = LinearEasing)
        ),
        label = "ring-one"
    )

    val ring2 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1800,
                delayMillis = 900,
                easing = LinearEasing
            )
        ),
        label = "ring-two"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ForestGradient),
        contentAlignment = Alignment.Center
    ) {

        // Top ambient circle
        Box(
            modifier = Modifier
                .size(256.dp)
                .align(Alignment.TopEnd)
                .offset(x = 80.dp, y = (-80).dp)
                .background(
                    Color.White.copy(alpha = 0.035f),
                    CircleShape
                )
        )

        // Bottom ambient circle
        Box(
            modifier = Modifier
                .size(288.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-96).dp, y = 96.dp)
                .background(
                    Color.White.copy(alpha = 0.035f),
                    CircleShape
                )
        )

        // Main loading content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .enterAnimation(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // Logo and expanding rings
            Box(
                modifier = Modifier.size(176.dp),
                contentAlignment = Alignment.Center
            ) {

                if (!reduceMotion) {
                    // First ripple
                    Box(
                        modifier = Modifier
                            .size(80.dp * (0.85f + ring1 * 1.25f))
                            .alpha((1f - ring1) * 0.4f)
                            .background(
                                WattchAccent.copy(alpha = 0.5f),
                                CircleShape
                            )
                    )

                    // Second ripple
                    Box(
                        modifier = Modifier
                            .size(80.dp * (0.85f + ring2 * 1.25f))
                            .alpha((1f - ring2) * 0.4f)
                            .background(
                                WattchAccent.copy(alpha = 0.5f),
                                CircleShape
                            )
                    )
                }

                // Existing WATTCH logo
                WattchLogoMark(
                    modifier = Modifier.scale(
                        if (reduceMotion) 1f else breathe
                    ),
                    size = 80.dp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Brand name
            Text(
                text = "WATTCH",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                letterSpacing = 2.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Loading message
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = WattchAccent
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Existing five-bar loader
            if (reduceMotion) {
                Row(
                    modifier = Modifier.height(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    repeat(5) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(20.dp)
                                .background(
                                    WattchAccent,
                                    RoundedCornerShape(4.dp)
                                )
                        )
                    }
                }
            } else {
                BarLoader(
                    color = WattchAccent,
                    barHeight = 20.dp
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun WattchLoadingScreenPreview() {
    WattchLoadingScreen()
}