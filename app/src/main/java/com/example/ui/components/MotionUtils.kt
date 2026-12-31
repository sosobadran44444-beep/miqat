package com.example.ui.components

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

fun isReduceMotionEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    }.getOrDefault(false)
}

@Composable
fun rememberReduceMotionEnabled(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var reduceMotion by remember(context) { mutableStateOf(isReduceMotionEnabled(context)) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reduceMotion = isReduceMotionEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return reduceMotion
}

fun Modifier.staggeredListItemEnter(
    index: Int,
    reduceMotion: Boolean
): Modifier = if (reduceMotion) {
    this
} else {
    composed {
        val density = LocalDensity.current
        val slideOffsetPx = remember(density) { with(density) { 8.dp.toPx() } }
        val progress = remember { Animatable(0f) }

        LaunchedEffect(Unit) {
            val delayMs = if (index in 0..5) index * 30 else 0
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 140,
                    delayMillis = delayMs,
                    easing = FastOutSlowInEasing
                )
            )
        }

        this.graphicsLayer {
            val value = progress.value
            alpha = value
            translationY = (1f - value) * slideOffsetPx
        }
    }
}

@Composable
fun FadeDialogContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reduceMotion = rememberReduceMotionEnabled()
    if (reduceMotion) {
        Box(modifier = modifier) {
            content()
        }
        return
    }

    val alphaAnim = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        alphaAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 150,
                easing = FastOutSlowInEasing
            )
        )
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
        }
    ) {
        content()
    }
}
