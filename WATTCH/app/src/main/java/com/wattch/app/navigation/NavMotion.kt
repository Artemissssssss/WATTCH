package com.wattch.app.navigation

import android.provider.Settings
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavBackStackEntry

/** Soft ease-out used for everything that enters the screen. */
internal val EaseOutSoft = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/** Entering is slower than leaving, so the new screen never feels held back. */
internal const val ENTER_MS = 320
internal const val EXIT_MS = 160

/**
 * True when the user has switched system animations off
 * (Developer options / "Remove animations"). Everything in the navigation
 * package falls back to instant changes in that case.
 */
@Composable
fun rememberReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }
}

private fun isAuth(route: String?) = route != null && route in Screen.authRoutes

private fun tabIndex(route: String?) = Screen.bottomTabs.indexOfFirst { it.route == route }

/** Moving between the signed-out and signed-in worlds. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.crossesAuth(): Boolean =
    isAuth(initialState.destination.route) != isAuth(targetState.destination.route)

/** 1 = target tab is to the right, -1 = to the left, null = not a tab-to-tab move. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(): Int? {
    val from = tabIndex(initialState.destination.route)
    val to = tabIndex(targetState.destination.route)
    return if (from >= 0 && to >= 0 && from != to) (if (to > from) 1 else -1) else null
}

/**
 * Forward navigation. Tabs slide a short way in the direction of travel,
 * pushed screens slide in from the right, and login/logout fades through.
 */
internal fun AnimatedContentTransitionScope<NavBackStackEntry>.wattchEnter(
    reduceMotion: Boolean
): EnterTransition {
    if (reduceMotion) return EnterTransition.None

    if (crossesAuth()) {
        return fadeIn(tween(300, delayMillis = 80, easing = EaseOutSoft)) +
            scaleIn(tween(300, delayMillis = 80, easing = EaseOutSoft), initialScale = 0.96f)
    }

    val direction = tabDirection() ?: 1
    return fadeIn(tween(ENTER_MS, delayMillis = 60, easing = EaseOutSoft)) +
        slideInHorizontally(tween(ENTER_MS, easing = EaseOutSoft)) { full -> direction * full / 12 }
}

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.wattchExit(
    reduceMotion: Boolean
): ExitTransition {
    if (reduceMotion) return ExitTransition.None

    if (crossesAuth()) {
        return fadeOut(tween(EXIT_MS, easing = FastOutLinearInEasing))
    }

    val direction = tabDirection() ?: 1
    return fadeOut(tween(EXIT_MS, easing = FastOutLinearInEasing)) +
        slideOutHorizontally(tween(EXIT_MS, easing = FastOutLinearInEasing)) { full ->
            -direction * full / 16
        }
}

/** Back navigation: the screen underneath slides back in from the left. */
internal fun wattchPopEnter(reduceMotion: Boolean): EnterTransition {
    if (reduceMotion) return EnterTransition.None
    return fadeIn(tween(ENTER_MS, delayMillis = 60, easing = EaseOutSoft)) +
        slideInHorizontally(tween(ENTER_MS, easing = EaseOutSoft)) { full -> -full / 12 }
}

internal fun wattchPopExit(reduceMotion: Boolean): ExitTransition {
    if (reduceMotion) return ExitTransition.None
    return fadeOut(tween(EXIT_MS, easing = FastOutLinearInEasing)) +
        slideOutHorizontally(tween(EXIT_MS, easing = FastOutLinearInEasing)) { full -> full / 12 }
}
