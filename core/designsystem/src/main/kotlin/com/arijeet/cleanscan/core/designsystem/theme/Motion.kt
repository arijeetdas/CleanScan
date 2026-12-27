package com.arijeet.cleanscan.core.designsystem.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

val LocalReducedMotion = staticCompositionLocalOf { false }

fun Context.isReducedMotionEnabled(): Boolean {
    val scale = runCatching {
        Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }.getOrDefault(1f)
    return scale == 0f
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) { context.isReducedMotionEnabled() }
}

/**
 * Spatial spring with subtle Material 3 Expressive overshoot, degrading to a fast damped tween
 * when system reduced motion is enabled.
 */
fun <T> expressiveSpatialSpec(reducedMotion: Boolean): AnimationSpec<T> =
    if (reducedMotion) {
        tween(durationMillis = 100)
    } else {
        spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMediumLow,
        )
    }

/**
 * Damped effects spring for color and alpha transitions.
 */
fun <T> expressiveEffectsSpec(reducedMotion: Boolean): AnimationSpec<T> =
    if (reducedMotion) {
        tween(durationMillis = 80)
    } else {
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        )
    }
