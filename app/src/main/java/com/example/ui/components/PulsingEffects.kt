package com.example.ui.components

import android.animation.ValueAnimator
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.todayDateKey
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * Tracks whether the host lifecycle is currently RESUMED so polling loops and
 * infinite decorative animations pause cleanly when backgrounded or covered.
 */
@Composable
fun rememberIsAppResumed(): State<Boolean> {
    val lifecycleOwner = LocalLifecycleOwner.current
    val state = remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, _ ->
            state.value = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    return state
}

/**
 * Returns today's "yyyy-MM-dd" date key and refreshes automatically when the app resumes
 * or crosses local midnight, preventing stale dates on screens left open overnight.
 */
@Composable
fun rememberTodayDateKey(): String {
    val isResumed by rememberIsAppResumed()
    var key by remember { mutableStateOf(todayDateKey()) }
    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        key = todayDateKey()
        while (true) {
            val now = Calendar.getInstance()
            val nextMidnight = (now.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 1)
                set(Calendar.MILLISECOND, 0)
            }
            val waitMs = (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
            delay(waitMs)
            key = todayDateKey()
        }
    }
    return key
}

/**
 * Returns false when the user disabled system animations (animator duration scale == 0f),
 * avoiding wasted animation frames on low-power or accessibility configurations.
 */
@Composable
fun rememberAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    val isResumed by rememberIsAppResumed()
    return remember(context, isResumed) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true)
        } else {
            runCatching {
                Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
            }.getOrDefault(true)
        }
    }
}

/**
 * Lifecycle- and system-animator-aware infinite float pulse.
 * Returns [staticValue] without creating an [InfiniteTransition] when backgrounded
 * or when system animations are disabled.
 */
@Composable
fun rememberLifecycleGatedPulse(
    initialValue: Float,
    targetValue: Float,
    durationMillis: Int,
    easing: Easing = FastOutSlowInEasing,
    repeatMode: RepeatMode = RepeatMode.Reverse,
    staticValue: Float = initialValue,
    label: String = "gatedPulse"
): Float {
    val isResumed by rememberIsAppResumed()
    val animEnabled = rememberAnimationsEnabled()
    return if (isResumed && animEnabled) {
        val transition = rememberInfiniteTransition(label = label)
        val value by transition.animateFloat(
            initialValue = initialValue,
            targetValue = targetValue,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = easing),
                repeatMode = repeatMode
            ),
            label = "${label}_val"
        )
        value
    } else {
        staticValue
    }
}

/**
 * Subtle iOS-style live pulsing dot with an expanding translucent halo ring.
 * Ideal for active focus sessions, Material You wallpaper sync status,
 * Auto-Guía live health indicators, and urgent signals.
 */
@Composable
fun PulsingHaloDot(
    color: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 8.dp,
    haloSize: Dp = 20.dp,
    durationMillis: Int = 2100
) {
    val isResumed by rememberIsAppResumed()
    val animEnabled = rememberAnimationsEnabled()
    val haloScale: Float
    val haloAlpha: Float
    if (isResumed && animEnabled) {
        val transition = rememberInfiniteTransition(label = "pulsingHaloDot")
        val s by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "haloScale"
        )
        val a by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 0.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "haloAlpha"
        )
        haloScale = s
        haloAlpha = a
    } else {
        haloScale = 0.72f
        haloAlpha = 0.25f
    }

    Box(
        modifier = modifier.size(haloSize),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(haloSize)
                .graphicsLayer {
                    scaleX = haloScale
                    scaleY = haloScale
                    alpha = haloAlpha
                }
                .clip(CircleShape)
                .background(color)
        )
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(color)
        )
    }
}

/**
 * Gentle breathing scale + alpha pulse composable value helper for targeted accents
 * (active focus timer pill, live sync indicators, or active tab pill rim).
 */
@Composable
fun rememberSubtlePulse(
    minScale: Float = 0.96f,
    maxScale: Float = 1.04f,
    durationMillis: Int = 1800,
    label: String = "subtlePulse"
): Float {
    return rememberLifecycleGatedPulse(
        initialValue = minScale,
        targetValue = maxScale,
        durationMillis = durationMillis,
        easing = FastOutSlowInEasing,
        repeatMode = RepeatMode.Reverse,
        staticValue = (minScale + maxScale) * 0.5f,
        label = label
    )
}
