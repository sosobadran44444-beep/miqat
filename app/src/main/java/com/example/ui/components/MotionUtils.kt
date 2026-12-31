package com.example.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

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

// ---- glass pane navigation motion ----
private const val ENTER_MS = 280
private const val EXIT_MS = 220
private const val SWEEP_MS = 380
private const val READER_ROUTE_PREFIX = "mushaf_pdf_reader"

private fun isReader(route: String?): Boolean = route?.startsWith(READER_ROUTE_PREFIX) == true

fun glassEnter(
    reduceMotion: Boolean,
    endDirection: Int,
    fromRoute: String?,
    toRoute: String?,
    topLevelRoutes: Set<String>
): EnterTransition = when {
    reduceMotion -> EnterTransition.None
    isReader(toRoute) ->
        fadeIn(tween(ENTER_MS, easing = FastOutSlowInEasing)) +
            scaleIn(tween(ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.94f)
    fromRoute in topLevelRoutes && toRoute in topLevelRoutes ->
        fadeIn(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleIn(tween(ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.96f) +
            slideInVertically(tween(ENTER_MS, easing = FastOutSlowInEasing)) { 18 }
    else ->
        fadeIn(tween(ENTER_MS, easing = FastOutSlowInEasing)) +
            scaleIn(tween(ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.95f) +
            slideInHorizontally(tween(ENTER_MS, easing = FastOutSlowInEasing)) { endDirection * (it / 7) }
}

fun glassExit(
    reduceMotion: Boolean,
    endDirection: Int,
    fromRoute: String?,
    toRoute: String?,
    topLevelRoutes: Set<String>
): ExitTransition = when {
    reduceMotion -> ExitTransition.None
    isReader(toRoute) ->
        fadeOut(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleOut(tween(EXIT_MS, easing = FastOutSlowInEasing), targetScale = 1.02f)
    fromRoute in topLevelRoutes && toRoute in topLevelRoutes ->
        fadeOut(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleOut(tween(EXIT_MS, easing = FastOutSlowInEasing), targetScale = 1.02f)
    else ->
        fadeOut(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleOut(tween(EXIT_MS, easing = FastOutSlowInEasing), targetScale = 1.03f) +
            slideOutHorizontally(tween(EXIT_MS, easing = FastOutSlowInEasing)) { -endDirection * (it / 12) }
}

fun glassPopEnter(
    reduceMotion: Boolean,
    endDirection: Int,
    fromRoute: String?,
    toRoute: String?,
    topLevelRoutes: Set<String>
): EnterTransition = when {
    reduceMotion -> EnterTransition.None
    isReader(fromRoute) ->
        fadeIn(tween(ENTER_MS, easing = FastOutSlowInEasing)) +
            scaleIn(tween(ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.97f)
    fromRoute in topLevelRoutes && toRoute in topLevelRoutes ->
        fadeIn(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleIn(tween(ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.96f) +
            slideInVertically(tween(ENTER_MS, easing = FastOutSlowInEasing)) { 18 }
    else ->
        fadeIn(tween(ENTER_MS, easing = FastOutSlowInEasing)) +
            scaleIn(tween(ENTER_MS, easing = FastOutSlowInEasing), initialScale = 0.95f) +
            slideInHorizontally(tween(ENTER_MS, easing = FastOutSlowInEasing)) { -endDirection * (it / 9) }
}

fun glassPopExit(
    reduceMotion: Boolean,
    endDirection: Int,
    fromRoute: String?,
    toRoute: String?,
    topLevelRoutes: Set<String>
): ExitTransition = when {
    reduceMotion -> ExitTransition.None
    isReader(fromRoute) ->
        fadeOut(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleOut(tween(EXIT_MS, easing = FastOutSlowInEasing), targetScale = 0.94f)
    fromRoute in topLevelRoutes && toRoute in topLevelRoutes ->
        fadeOut(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleOut(tween(EXIT_MS, easing = FastOutSlowInEasing), targetScale = 1.02f)
    else ->
        fadeOut(tween(EXIT_MS, easing = FastOutSlowInEasing)) +
            scaleOut(tween(EXIT_MS, easing = FastOutSlowInEasing), targetScale = 1.03f) +
            slideOutHorizontally(tween(EXIT_MS, easing = FastOutSlowInEasing)) { endDirection * (it / 10) }
}

@Composable
fun GlassSweepOverlay(
    trigger: Int,
    reduceMotion: Boolean,
    isRtl: Boolean,
    modifier: Modifier = Modifier
) {
    if (reduceMotion) return

    val progress = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(SWEEP_MS, easing = LinearOutSlowInEasing))
        progress.snapTo(0f)
    }

    if (progress.value <= 0f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val p = progress.value
        val band = w * 0.95f
        val travel = (w + band) * p
        val left = if (isRtl) w - travel else travel - band

        drawRect(color = Color(0x0DFFFFFF))

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0x14FFFFFF),
                    Color(0x2BFFFFFF),
                    Color(0x14FFFFFF),
                    Color.Transparent
                ),
                start = Offset(left, 0f),
                end = Offset(left + band, 0f)
            )
        )

        val edge = if (isRtl) left else left + band
        drawLine(
            color = Color(0x33F4DCA4),
            start = Offset(edge, 0f),
            end = Offset(edge, h),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = Color(0x1FFFFFFF),
            start = Offset(if (isRtl) edge - 3.dp.toPx() else edge + 3.dp.toPx(), 0f),
            end = Offset(if (isRtl) edge - 3.dp.toPx() else edge + 3.dp.toPx(), h),
            strokeWidth = 1.dp.toPx()
        )
    }
}
