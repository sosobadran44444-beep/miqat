package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppBackgroundStyle
import com.example.domain.model.SkyPhase
import com.example.domain.model.SkyTimeResolver
import com.example.ui.theme.MiqatVisualTokens
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private fun resolveHourFloat(timeZoneId: String?): Float {
    val tz = if (timeZoneId.isNullOrBlank()) TimeZone.getDefault() else TimeZone.getTimeZone(timeZoneId)
    val cal = Calendar.getInstance(tz)
    return cal.get(Calendar.HOUR_OF_DAY) +
        cal.get(Calendar.MINUTE) / 60f +
        cal.get(Calendar.SECOND) / 3600f
}

@Composable
fun AnimatedAppBackdrop(
    style: AppBackgroundStyle,
    tokens: MiqatVisualTokens,
    modifier: Modifier = Modifier,
    isPreview: Boolean = false,
    timeZoneId: String? = null
) {
    val transition = rememberInfiniteTransition(label = "miqat_bg_anim")
    val phaseFastState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase_fast"
    )
    val phaseSlowState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase_slow"
    )
    val pulseState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    var liveHourFloat by remember(timeZoneId) { mutableFloatStateOf(resolveHourFloat(timeZoneId)) }
    LaunchedEffect(style, isPreview, timeZoneId) {
        if (style == AppBackgroundStyle.REALISTIC_LIVING_SKY && !isPreview) {
            while (true) {
                liveHourFloat = resolveHourFloat(timeZoneId)
                delay(30_000L)
            }
        }
    }

    val baseBg = if (isPreview) Color(style.primaryPreviewHex) else tokens.background
    val baseAccent = if (isPreview) Color(style.secondaryPreviewHex) else tokens.accentGold
    val intensity = if (!isPreview && tokens.isLight) 0.55f else 1f

    Canvas(modifier = modifier.fillMaxSize()) {
        val phaseFast = phaseFastState.value
        val phaseSlow = phaseSlowState.value
        val pulse = pulseState.value

        if (style != AppBackgroundStyle.REALISTIC_LIVING_SKY) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        baseBg,
                        Color(style.primaryPreviewHex).copy(alpha = if (isPreview) 1f else if (tokens.isLight) 0.16f else 0.55f),
                        baseBg
                    )
                )
            )
        }

        when (style) {
            AppBackgroundStyle.REALISTIC_LIVING_SKY -> {
                val effectiveHour = if (isPreview) {
                    (phaseSlow * 24f + 9f) % 24f
                } else {
                    liveHourFloat
                }
                drawRealisticLivingSky(
                    hourFloat = effectiveHour,
                    phaseFast = phaseFast,
                    phaseSlow = phaseSlow,
                    pulse = pulse,
                    isPreview = isPreview,
                    isLightTheme = !isPreview && tokens.isLight
                )
            }
            AppBackgroundStyle.GLASS_AURORA_MESH -> drawGlassAuroraMesh(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                secondary = Color(style.secondaryPreviewHex),
                intensity = intensity
            )
            AppBackgroundStyle.MINIMAL_ZEN_SILK -> drawMinimalZenSilk(
                phaseFast = phaseFast,
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                secondary = Color(style.secondaryPreviewHex),
                intensity = intensity
            )
            AppBackgroundStyle.FLOATING_LANTERNS -> drawFloatingLanterns(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.DAYLIGHT_SUNBEAMS -> drawDaylightSunbeams(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.TWILIGHT_MOSQUE -> drawTwilightStarsAndMotes(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                tint = Color(style.primaryPreviewHex),
                intensity = intensity
            )
            AppBackgroundStyle.CELESTIAL_AURORA -> drawCelestialAurora(
                phaseFast = phaseFast,
                phaseSlow = phaseSlow,
                accent = baseAccent,
                secondary = Color(style.secondaryPreviewHex),
                intensity = intensity
            )
            AppBackgroundStyle.KAABA_GOLDEN_RAYS -> drawGoldenRays(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.DESERT_DUNES_MOON -> drawDesertDunesMoon(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                duneTint = Color(style.secondaryPreviewHex),
                intensity = intensity
            )
            AppBackgroundStyle.ISLAMIC_GEOMETRY_FLOW -> drawIslamicGeometryFlow(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.DAWN_CLOUDS -> drawDawnClouds(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.RAINY_BLESSING -> drawRainyBlessing(
                phaseFast = phaseFast,
                pulse = pulse,
                accent = Color(style.secondaryPreviewHex),
                intensity = intensity
            )
            AppBackgroundStyle.SEA_REFLECTION_NIGHT -> drawSeaMoonReflection(
                phaseFast = phaseFast,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.MEDINA_GREEN_DOME -> drawGreenDomeMotes(
                phaseFast = phaseFast,
                phaseSlow = phaseSlow,
                pulse = pulse,
                emerald = Color(0xFF34D399),
                gold = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.EMERALD_SANCTUARY -> drawEmeraldSanctuary(
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
            AppBackgroundStyle.ROYAL_CONSTELLATION -> drawRoyalConstellation(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
        }

        if (!isPreview) {
            drawVolumetricGlassOrbs(
                phaseSlow = phaseSlow,
                pulse = pulse,
                accent = baseAccent,
                intensity = intensity
            )
        }
    }
}

private fun DrawScope.drawRealisticLivingSky(
    hourFloat: Float,
    phaseFast: Float,
    phaseSlow: Float,
    pulse: Float,
    isPreview: Boolean,
    isLightTheme: Boolean
) {
    val w = size.width
    val h = size.height
    val phase = SkyTimeResolver.resolvePhase(hourFloat)

    val (topColor, midColor, bottomColor) = when (phase) {
        SkyPhase.DAWN -> Triple(
            Color(0xFF171E45),
            Color(0xFF4F3468),
            Color(0xFFD67C5E)
        )
        SkyPhase.MORNING -> Triple(
            Color(0xFF0E5394),
            Color(0xFF1F74BA),
            Color(0xFF234A78)
        )
        SkyPhase.DHUHR -> Triple(
            Color(0xFF0B5CA8),
            Color(0xFF1C78C4),
            Color(0xFF16355C)
        )
        SkyPhase.ASR -> Triple(
            Color(0xFF16477C),
            Color(0xFF3E5A8A),
            Color(0xFF6B474D)
        )
        SkyPhase.MAGHRIB -> Triple(
            Color(0xFF15193E),
            Color(0xFF642C57),
            Color(0xFFC75B39)
        )
        SkyPhase.NIGHT -> Triple(
            Color(0xFF06091A),
            Color(0xFF0E1638),
            Color(0xFF18224A)
        )
    }

    val skyColors = if (isLightTheme) {
        listOf(
            lerp(topColor, Color(0xFFF6F2EA), 0.35f),
            lerp(midColor, Color(0xFFF6F2EA), 0.45f),
            lerp(bottomColor, Color(0xFFF6F2EA), 0.55f)
        )
    } else {
        listOf(topColor, midColor, bottomColor)
    }

    drawRect(brush = Brush.verticalGradient(colors = skyColors))

    // Night stars & shooting star (strong at NIGHT, fading softly during DAWN & MAGHRIB)
    val starAlphaMultiplier = when (phase) {
        SkyPhase.NIGHT -> 1f
        SkyPhase.DAWN, SkyPhase.MAGHRIB -> 0.42f
        else -> 0f
    }
    if (starAlphaMultiplier > 0f) {
        for (i in 0 until 36) {
            val sx = ((i * 73 + 17) % 100) / 100f
            val sy = ((i * 43 + 9) % 74) / 100f
            val tw = 0.3f + 0.7f * ((sin(phaseFast * 2f * PI + i * 1.15) + 1.0) / 2.0).toFloat()
            val starRadius = (1.0f + (i % 3) * 0.65f).dp.toPx() * (0.85f + 0.3f * tw)
            drawCircle(
                color = Color(0xFFFBE9B4).copy(alpha = 0.80f * tw * starAlphaMultiplier),
                radius = starRadius,
                center = Offset(w * sx, h * sy)
            )
            if (i % 9 == 0) {
                // 4-point diamond star glint
                val glintLen = starRadius * 2.6f
                val cx = w * sx
                val cy = h * sy
                drawLine(
                    color = Color.White.copy(alpha = 0.45f * tw * starAlphaMultiplier),
                    start = Offset(cx - glintLen, cy),
                    end = Offset(cx + glintLen, cy),
                    strokeWidth = 0.9.dp.toPx()
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.45f * tw * starAlphaMultiplier),
                    start = Offset(cx, cy - glintLen),
                    end = Offset(cx, cy + glintLen),
                    strokeWidth = 0.9.dp.toPx()
                )
            }
        }

        // Animated shooting star streaking across night sky
        if (phase == SkyPhase.NIGHT && !isPreview) {
            val meteorWindow = if (phaseFast in 0.14f..0.30f) {
                (phaseFast - 0.14f) / 0.16f
            } else if (phaseFast in 0.66f..0.82f) {
                (phaseFast - 0.66f) / 0.16f
            } else -1f

            if (meteorWindow in 0f..1f) {
                val startX = w * 0.85f - meteorWindow * w * 0.65f
                val startY = h * 0.08f + meteorWindow * h * 0.24f
                val tailDx = w * 0.14f
                val tailDy = -h * 0.05f
                val meteorAlpha = sin(meteorWindow * PI).toFloat()
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.9f * meteorAlpha),
                            Color(0xFFF7D47A).copy(alpha = 0.4f * meteorAlpha),
                            Color.Transparent
                        ),
                        start = Offset(startX, startY),
                        end = Offset(startX + tailDx, startY + tailDy)
                    ),
                    start = Offset(startX, startY),
                    end = Offset(startX + tailDx, startY + tailDy),
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.95f * meteorAlpha),
                    radius = 2.6.dp.toPx(),
                    center = Offset(startX, startY)
                )
            }
        }
    }

    // Celestial Body: SUN (Dawn -> Morning -> Dhuhr -> Asr -> Maghrib) OR MOON (Night / Twilight)
    if (phase != SkyPhase.NIGHT) {
        val sunProgress = SkyTimeResolver.sunArcProgress(hourFloat)
        val sunX = w * (0.16f + sunProgress * 0.68f)
        val arcElevation = sin(sunProgress * PI).toFloat()
        val sunY = h * (if (isPreview) 0.34f - arcElevation * 0.18f else 0.40f - arcElevation * 0.26f)
        val sunRadius = (size.minDimension * if (isPreview) 0.13f else 0.085f).coerceAtLeast(16.dp.toPx())

        val sunCoreColor = when (phase) {
            SkyPhase.DAWN -> Color(0xFFFFD08A)
            SkyPhase.ASR -> Color(0xFFFFCA58)
            SkyPhase.MAGHRIB -> Color(0xFFFF8F4A)
            else -> Color(0xFFFFF3B8)
        }
        val sunGlowColor = when (phase) {
            SkyPhase.DAWN, SkyPhase.MAGHRIB -> Color(0xFFFF9248)
            SkyPhase.ASR -> Color(0xFFF6B942)
            else -> Color(0xFFF9D966)
        }

        // Horizon atmospheric warm glow at Dawn / Asr / Maghrib
        if (phase == SkyPhase.DAWN || phase == SkyPhase.ASR || phase == SkyPhase.MAGHRIB) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sunGlowColor.copy(alpha = 0.30f + 0.08f * pulse),
                        Color.Transparent
                    ),
                    center = Offset(sunX, h * 0.72f),
                    radius = w * 0.9f
                ),
                radius = w * 0.9f,
                center = Offset(sunX, h * 0.72f)
            )
        }

        // Wide volumetric sun halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    sunGlowColor.copy(alpha = 0.42f + 0.10f * pulse),
                    sunGlowColor.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                center = Offset(sunX, sunY),
                radius = sunRadius * 5.2f
            ),
            radius = sunRadius * 5.2f,
            center = Offset(sunX, sunY)
        )

        // Rotating animated sunbeams
        val rayCount = 12
        val baseSpin = phaseSlow * 360f
        for (i in 0 until rayCount) {
            val angle = baseSpin + i * (360f / rayCount)
            rotate(degrees = angle, pivot = Offset(sunX, sunY)) {
                val beamLen = sunRadius * (3.1f + 0.5f * pulse + (i % 2) * 0.6f)
                val rayPath = Path().apply {
                    moveTo(sunX - sunRadius * 0.18f, sunY)
                    lineTo(sunX + sunRadius * 0.18f, sunY)
                    lineTo(sunX + sunRadius * 0.65f, sunY - beamLen)
                    lineTo(sunX - sunRadius * 0.65f, sunY - beamLen)
                    close()
                }
                drawPath(
                    path = rayPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            sunGlowColor.copy(alpha = 0.16f + 0.06f * pulse)
                        ),
                        startY = sunY - beamLen,
                        endY = sunY
                    )
                )
            }
        }

        // Radiant sun disc + specular rim
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, sunCoreColor, sunGlowColor),
                center = Offset(sunX, sunY),
                radius = sunRadius
            ),
            radius = sunRadius,
            center = Offset(sunX, sunY)
        )
    }

    if (phase == SkyPhase.NIGHT || phase == SkyPhase.MAGHRIB || phase == SkyPhase.DAWN) {
        val moonAlpha = when (phase) {
            SkyPhase.NIGHT -> 1f
            SkyPhase.MAGHRIB -> 0.72f
            SkyPhase.DAWN -> 0.45f
            SkyPhase.MORNING, SkyPhase.DHUHR, SkyPhase.ASR -> 0f
        }
        val moonProgress = SkyTimeResolver.moonArcProgress(hourFloat)
        val moonX = w * (0.20f + moonProgress * 0.62f)
        val moonArc = sin(moonProgress * PI).toFloat()
        val moonY = h * (if (isPreview) 0.25f else 0.34f - moonArc * 0.19f)
        val moonR = (size.minDimension * if (isPreview) 0.11f else 0.072f).coerceAtLeast(14.dp.toPx())

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFF6DE94).copy(alpha = (0.34f + 0.10f * pulse) * moonAlpha),
                    Color(0xFF9FB8FF).copy(alpha = 0.10f * moonAlpha),
                    Color.Transparent
                ),
                center = Offset(moonX, moonY),
                radius = moonR * 3.8f
            ),
            radius = moonR * 3.8f,
            center = Offset(moonX, moonY)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF8DF).copy(alpha = moonAlpha),
                    Color(0xFFEBC86C).copy(alpha = moonAlpha)
                ),
                center = Offset(moonX + moonR * 0.2f, moonY - moonR * 0.2f),
                radius = moonR
            ),
            radius = moonR,
            center = Offset(moonX, moonY)
        )
        // Crescent shadow cut matching sky tone
        drawCircle(
            color = topColor.copy(alpha = 0.94f * moonAlpha),
            radius = moonR * 0.82f,
            center = Offset(moonX - moonR * 0.38f, moonY - moonR * 0.18f)
        )
    }

    // Drifting multi-puff atmospheric clouds
    val cloudColor = when (phase) {
        SkyPhase.NIGHT -> Color(0xFF8FA7D9).copy(alpha = 0.08f)
        SkyPhase.DAWN, SkyPhase.MAGHRIB -> Color(0xFFFFCFA8).copy(alpha = 0.17f)
        SkyPhase.ASR -> Color(0xFFFFECC4).copy(alpha = 0.18f)
        else -> Color.White.copy(alpha = 0.20f)
    }
    val cloudCount = if (isPreview) 3 else 5
    for (c in 0 until cloudCount) {
        val speed = if (c % 2 == 0) phaseSlow else (phaseSlow + 0.35f) % 1f
        val progress = (speed + c * 0.21f) % 1f
        val cx = -w * 0.32f + progress * w * 1.64f
        val cy = h * (0.14f + (c % 3) * 0.16f + sin(phaseSlow * 2f * PI + c).toFloat() * 0.012f)
        val cloudW = w * (0.28f + (c % 3) * 0.08f)
        val cloudH = cloudW * 0.26f

        drawOval(
            color = cloudColor,
            topLeft = Offset(cx - cloudW * 0.5f, cy),
            size = Size(cloudW, cloudH)
        )
        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.65f,
            center = Offset(cx - cloudW * 0.18f, cy + cloudH * 0.18f)
        )
        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.80f,
            center = Offset(cx + cloudW * 0.06f, cy + cloudH * 0.06f)
        )
        drawCircle(
            color = cloudColor,
            radius = cloudH * 0.55f,
            center = Offset(cx + cloudW * 0.28f, cy + cloudH * 0.26f)
        )
    }

    // Gentle readability scrim on full screen so 3D glass text remains high-contrast even at midday
    if (!isPreview && !isLightTheme && phase.isDaylight) {
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0x3D071224),
                    Color(0x78071022)
                )
            )
        )
    }
}

private fun DrawScope.drawVolumetricGlassOrbs(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val orbConfigs = listOf(
        Triple(0.18f, 0.24f, 0.14f),
        Triple(0.84f, 0.42f, 0.18f),
        Triple(0.24f, 0.72f, 0.15f),
        Triple(0.76f, 0.84f, 0.12f)
    )
    orbConfigs.forEachIndexed { idx, (px, py, radiusFraction) ->
        val driftX = sin(phaseSlow * 2f * PI + idx * 1.4).toFloat() * w * 0.04f
        val driftY = cos(phaseSlow * 2f * PI + idx * 1.1).toFloat() * h * 0.025f
        val center = Offset(w * px + driftX, h * py + driftY)
        val radius = size.minDimension * radiusFraction * (0.95f + 0.08f * pulse)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.08f * intensity),
                    accent.copy(alpha = 0.06f * intensity),
                    Color.Transparent
                ),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f * intensity),
                    accent.copy(alpha = 0.05f * intensity),
                    Color.Transparent
                ),
                start = Offset(center.x - radius, center.y - radius),
                end = Offset(center.x + radius, center.y + radius)
            ),
            radius = radius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

private fun DrawScope.drawTwilightStarsAndMotes(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    tint: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val drift = sin(phaseSlow * 2f * PI).toFloat() * w * 0.08f

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.16f + 0.08f * pulse) * intensity),
                tint.copy(alpha = 0.08f * intensity),
                Color.Transparent
            ),
            center = Offset(w * 0.5f + drift, h * 0.22f),
            radius = w * 0.72f
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.5f + drift, h * 0.22f)
    )

    for (i in 0 until 28) {
        val sx = ((i * 73 + 19) % 100) / 100f
        val sy = ((i * 41 + 11) % 88) / 100f
        val tw = 0.35f + 0.65f * ((sin((phaseSlow * 2f * PI) + i * 0.9) + 1.0) / 2.0).toFloat()
        val r = (1.1f + (i % 3) * 0.7f).dp.toPx()
        drawCircle(
            color = accent.copy(alpha = 0.58f * tw * intensity),
            radius = r,
            center = Offset(w * sx, h * sy)
        )
    }

    // Floating warm golden motes rising slowly
    for (i in 0 until 12) {
        val x = ((i * 89 + 23) % 100) / 100f * w + sin((phaseSlow * 2 * PI + i)).toFloat() * 14.dp.toPx()
        val yProgress = (1f - ((phaseSlow + i * 0.083f) % 1f))
        val y = h * (0.15f + 0.80f * yProgress)
        val alpha = sin(yProgress * PI).toFloat() * 0.35f * intensity
        drawCircle(
            color = accent.copy(alpha = alpha),
            radius = (2.2f + (i % 2)).dp.toPx(),
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawCelestialAurora(
    phaseFast: Float,
    phaseSlow: Float,
    accent: Color,
    secondary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    for (band in 0..2) {
        val yBase = h * (0.18f + band * 0.24f)
        val waveShift = phaseSlow * 2f * PI.toFloat() + band * 1.4f
        val path = Path().apply {
            moveTo(0f, yBase)
            val steps = 8
            for (s in 1..steps) {
                val x = w * s / steps
                val y = yBase + sin(waveShift + s * 0.9f) * h * 0.09f
                lineTo(x, y)
            }
            lineTo(w, yBase + h * 0.25f)
            lineTo(0f, yBase + h * 0.25f)
            close()
        }
        val color = if (band % 2 == 0) secondary else accent
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    color.copy(alpha = 0.20f * intensity),
                    color.copy(alpha = 0.04f * intensity),
                    Color.Transparent
                )
            )
        )
    }
    // Twinkling polar stars
    for (i in 0 until 20) {
        val sx = ((i * 59 + 13) % 100) / 100f
        val sy = ((i * 37 + 7) % 70) / 100f
        val tw = 0.3f + 0.7f * ((sin(phaseFast * 2f * PI + i * 1.3) + 1.0) / 2.0).toFloat()
        drawCircle(
            color = Color.White.copy(alpha = 0.45f * tw * intensity),
            radius = (1.2f + i % 2).dp.toPx(),
            center = Offset(w * sx, h * sy)
        )
    }
}

private fun DrawScope.drawGoldenRays(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val origin = Offset(w * 0.5f, -h * 0.06f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.28f + 0.08f * pulse) * intensity),
                accent.copy(alpha = 0.08f * intensity),
                Color.Transparent
            ),
            center = origin,
            radius = h * 0.78f
        ),
        radius = h * 0.78f,
        center = origin
    )

    val rayCount = 9
    for (i in 0 until rayCount) {
        val baseAngle = (i - rayCount / 2) * 11f + sin(phaseSlow * 2f * PI).toFloat() * 6f
        rotate(degrees = baseAngle, pivot = origin) {
            val path = Path().apply {
                moveTo(origin.x, origin.y)
                lineTo(origin.x - w * 0.065f, h * 1.05f)
                lineTo(origin.x + w * 0.065f, h * 1.05f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        accent.copy(alpha = (0.14f + 0.04f * pulse) * intensity),
                        Color.Transparent
                    )
                )
            )
        }
    }

    for (i in 0 until 16) {
        val px = ((i * 67 + 29) % 100) / 100f * w
        val py = ((phaseSlow + i * 0.0625f) % 1f) * h
        drawCircle(
            color = accent.copy(alpha = 0.36f * intensity),
            radius = (1.5f + i % 2).dp.toPx(),
            center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawDesertDunesMoon(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    duneTint: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val moonX = w * (0.72f + sin(phaseSlow * 2f * PI).toFloat() * 0.04f)
    val moonY = h * 0.20f
    val moonR = (size.minDimension * 0.08f).coerceAtLeast(14.dp.toPx())

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.28f + 0.07f * pulse) * intensity),
                Color.Transparent
            ),
            center = Offset(moonX, moonY),
            radius = moonR * 3.4f
        ),
        radius = moonR * 3.4f,
        center = Offset(moonX, moonY)
    )
    drawCircle(color = accent.copy(alpha = 0.85f * intensity), radius = moonR, center = Offset(moonX, moonY))
    drawCircle(
        color = Color(0xFF281A38).copy(alpha = 0.92f),
        radius = moonR * 0.86f,
        center = Offset(moonX - moonR * 0.32f, moonY - moonR * 0.16f)
    )

    // Drifting desert dunes
    val shift = sin(phaseSlow * 2f * PI).toFloat() * w * 0.05f
    for (layer in 0..2) {
        val baseY = h * (0.66f + layer * 0.11f)
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY)
            cubicTo(
                w * 0.28f + shift, baseY - h * 0.09f,
                w * 0.68f - shift, baseY + h * 0.07f,
                w, baseY - h * 0.03f
            )
            lineTo(w, h)
            close()
        }
        drawPath(
            path = path,
            color = duneTint.copy(alpha = (0.12f + layer * 0.07f) * intensity)
        )
    }
}

private fun DrawScope.drawIslamicGeometryFlow(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val cell = (size.minDimension * 0.28f).coerceAtLeast(48.dp.toPx())
    val cols = (w / cell).toInt() + 2
    val rows = (h / cell).toInt() + 2
    val rot = phaseSlow * 90f
    val stroke = Stroke(width = 1.1.dp.toPx())
    val side = cell * (0.50f + 0.06f * pulse)

    for (r in 0..rows) {
        for (c in 0..cols) {
            val cx = c * cell
            val cy = r * cell
            val topLeft = Offset(cx - side / 2f, cy - side / 2f)
            val box = Size(side, side)
            rotate(degrees = rot, pivot = Offset(cx, cy)) {
                drawRect(
                    color = accent.copy(alpha = 0.14f * intensity),
                    topLeft = topLeft,
                    size = box,
                    style = stroke
                )
            }
            rotate(degrees = rot + 45f, pivot = Offset(cx, cy)) {
                drawRect(
                    color = accent.copy(alpha = 0.18f * intensity),
                    topLeft = topLeft,
                    size = box,
                    style = stroke
                )
            }
        }
    }
}

private fun DrawScope.drawDawnClouds(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.28f + 0.08f * pulse) * intensity),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, h * 0.85f),
            radius = w * 0.8f
        ),
        radius = w * 0.8f,
        center = Offset(w * 0.5f, h * 0.85f)
    )

    for (i in 0 until 6) {
        val progress = (phaseSlow + i * 0.17f) % 1f
        val cx = -w * 0.25f + progress * w * 1.5f
        val cy = h * (0.14f + (i % 4) * 0.18f)
        val cloudW = w * (0.36f + (i % 2) * 0.14f)
        val cloudH = h * 0.09f
        drawOval(
            color = Color.White.copy(alpha = 0.09f * intensity),
            topLeft = Offset(cx - cloudW / 2f, cy),
            size = Size(cloudW, cloudH)
        )
        drawOval(
            color = accent.copy(alpha = 0.07f * intensity),
            topLeft = Offset(cx - cloudW * 0.35f, cy - cloudH * 0.25f),
            size = Size(cloudW * 0.7f, cloudH * 0.85f)
        )
    }
}

private fun DrawScope.drawRainyBlessing(
    phaseFast: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.14f + 0.06f * pulse) * intensity),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, h * 0.15f),
            radius = w * 0.7f
        ),
        radius = w * 0.7f,
        center = Offset(w * 0.5f, h * 0.15f)
    )

    for (i in 0 until 32) {
        val startX = ((i * 53 + 17) % 100) / 100f * w
        val speedFactor = 1f + (i % 3) * 0.5f
        val fall = ((phaseFast * speedFactor + i * 0.09f) % 1f)
        val y = fall * (h + 60.dp.toPx()) - 40.dp.toPx()
        val x = startX - fall * w * 0.08f
        val len = (18 + (i % 3) * 10).dp.toPx()
        drawLine(
            color = accent.copy(alpha = 0.28f * intensity),
            start = Offset(x, y),
            end = Offset(x - len * 0.18f, y + len),
            strokeWidth = 1.4.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSeaMoonReflection(
    phaseFast: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    // Moon orb + shimmering vertical reflection path over gentle night waves
    val moonCenter = Offset(w * 0.5f, h * 0.20f)
    val moonR = (size.minDimension * 0.07f).coerceAtLeast(12.dp.toPx())
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.30f + 0.08f * pulse) * intensity),
                Color.Transparent
            ),
            center = moonCenter,
            radius = moonR * 3.2f
        ),
        radius = moonR * 3.2f,
        center = moonCenter
    )
    drawCircle(color = accent.copy(alpha = 0.85f * intensity), radius = moonR, center = moonCenter)

    for (row in 0..8) {
        val y = h * (0.48f + row * 0.06f)
        val waveW = w * (0.28f - row * 0.015f).coerceAtLeast(0.10f)
        val sway = sin(phaseFast * 2f * PI + row * 0.9).toFloat() * 14.dp.toPx()
        drawLine(
            color = accent.copy(alpha = (0.30f - row * 0.02f) * intensity),
            start = Offset(w * 0.5f - waveW / 2f + sway, y),
            end = Offset(w * 0.5f + waveW / 2f + sway, y),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }

    // Gentle undulating sea horizon waves
    for (wave in 0..2) {
        val baseY = h * (0.58f + wave * 0.14f)
        val path = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY)
            for (s in 1..6) {
                val x = w * s / 6f
                val y = baseY + sin(phaseFast * 2f * PI + s + wave).toFloat() * 8.dp.toPx()
                lineTo(x, y)
            }
            lineTo(w, h)
            close()
        }
        drawPath(
            path = path,
            color = Color(0xFF1A436B).copy(alpha = (0.22f + wave * 0.08f) * intensity)
        )
    }
}

private fun DrawScope.drawGreenDomeMotes(
    phaseFast: Float,
    phaseSlow: Float,
    pulse: Float,
    emerald: Color,
    gold: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                emerald.copy(alpha = (0.22f + 0.08f * pulse) * intensity),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, h * 0.45f),
            radius = w * 0.72f
        ),
        radius = w * 0.72f,
        center = Offset(w * 0.5f, h * 0.45f)
    )

    for (i in 0 until 18) {
        val rise = 1f - ((phaseSlow + i * 0.055f) % 1f)
        val x = ((i * 71 + 19) % 100) / 100f * w + cos(phaseFast * 2f * PI + i).toFloat() * 10.dp.toPx()
        val y = h * rise
        val alpha = sin(rise * PI).toFloat() * 0.45f * intensity
        val color = if (i % 3 == 0) gold else emerald
        drawCircle(
            color = color.copy(alpha = alpha),
            radius = (2.0f + i % 3).dp.toPx(),
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawEmeraldSanctuary(
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height

    // Deep forest emerald radial ambient depth
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFF155442).copy(alpha = (0.46f + 0.06f * pulse) * intensity),
                Color(0xFF0C382B).copy(alpha = 0.24f * intensity),
                Color.Transparent
            ),
            center = Offset(w * 0.5f, h * 0.30f),
            radius = w * 0.85f
        ),
        radius = w * 0.85f,
        center = Offset(w * 0.5f, h * 0.30f)
    )

    // Warm subtle golden ambient light behind the bottom & hero
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.10f + 0.03f * pulse) * intensity),
                Color.Transparent
            ),
            center = Offset(w * 0.12f, h * 0.88f),
            radius = w * 0.55f
        ),
        radius = w * 0.55f,
        center = Offset(w * 0.12f, h * 0.88f)
    )

    // Delicate Mashrabiya geometric lattice along margins (lightweight 8-point diamonds)
    val cell = 84.dp.toPx()
    val cols = (w / cell).toInt() + 1
    val rows = (h / cell).toInt() + 1
    val stroke = Stroke(width = 0.75.dp.toPx())
    val half = cell * 0.25f
    val diag = half * 1.414f
    val lineCol = accent.copy(alpha = 0.065f * intensity)
    val latticePath = Path().apply {
        for (r in 0 until rows) {
            val cy = r * cell
            for (c in 0 until cols) {
                val cx = c * cell
                moveTo(cx - half, cy - half)
                lineTo(cx + half, cy - half)
                lineTo(cx + half, cy + half)
                lineTo(cx - half, cy + half)
                close()
                moveTo(cx, cy - diag)
                lineTo(cx + diag, cy)
                lineTo(cx, cy + diag)
                lineTo(cx - diag, cy)
                close()
            }
        }
    }
    drawPath(path = latticePath, color = lineCol, style = stroke)
}

private fun DrawScope.drawRoyalConstellation(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val basePoints = listOf(
        0.16f to 0.16f, 0.34f to 0.24f, 0.54f to 0.15f, 0.78f to 0.22f,
        0.86f to 0.44f, 0.64f to 0.52f, 0.38f to 0.46f, 0.18f to 0.60f,
        0.46f to 0.74f, 0.74f to 0.76f, 0.25f to 0.86f, 0.85f to 0.88f
    )
    val animatedPoints = basePoints.mapIndexed { idx, (px, py) ->
        val dx = sin(phaseSlow * 2f * PI + idx * 0.7).toFloat() * 8.dp.toPx()
        val dy = cos(phaseSlow * 2f * PI + idx * 0.5).toFloat() * 6.dp.toPx()
        Offset(w * px + dx, h * py + dy)
    }

    val edges = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 1, 6 to 7, 7 to 8, 8 to 9, 9 to 5, 8 to 10, 9 to 11
    )
    edges.forEach { (a, b) ->
        drawLine(
            color = accent.copy(alpha = (0.16f + 0.08f * pulse) * intensity),
            start = animatedPoints[a],
            end = animatedPoints[b],
            strokeWidth = 1.dp.toPx()
        )
    }
    animatedPoints.forEachIndexed { idx, pt ->
        drawCircle(
            color = accent.copy(alpha = (0.45f + 0.35f * pulse) * intensity),
            radius = (2.2f + idx % 2).dp.toPx(),
            center = pt
        )
    }
}

private fun DrawScope.drawGlassAuroraMesh(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    secondary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val blobs = listOf(
        Triple(0.22f + 0.14f * sin(phaseSlow * 2f * PI).toFloat(), 0.24f, accent),
        Triple(0.78f - 0.12f * cos(phaseSlow * 2f * PI).toFloat(), 0.38f, secondary),
        Triple(0.45f + 0.10f * cos(phaseSlow * 2f * PI).toFloat(), 0.78f, accent)
    )
    blobs.forEachIndexed { idx, (bx, by, col) ->
        val c = Offset(w * bx, h * (by + 0.05f * sin(phaseSlow * 2f * PI + idx).toFloat()))
        val r = w * (0.52f + 0.08f * pulse)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(col.copy(alpha = 0.24f * intensity), Color.Transparent),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
    }
}

private fun DrawScope.drawMinimalZenSilk(
    phaseFast: Float,
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    secondary: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    for (band in 0..3) {
        val baseY = h * (0.26f + band * 0.18f)
        val path = Path().apply {
            moveTo(0f, baseY)
            for (step in 1..8) {
                val x = w * step / 8f
                val wave = sin(phaseFast * 2f * PI + step * 0.75 + band * 1.1).toFloat() * 18.dp.toPx()
                lineTo(x, baseY + wave)
            }
        }
        val col = if (band % 2 == 0) accent else secondary
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    col.copy(alpha = (0.24f + 0.10f * pulse) * intensity),
                    Color.Transparent
                )
            ),
            style = Stroke(width = (3.0f - band * 0.4f).dp.toPx(), cap = StrokeCap.Round)
        )
    }
    val glowPos = Offset(
        w * (0.5f + 0.25f * sin(phaseSlow * 2f * PI).toFloat()),
        h * 0.35f
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(secondary.copy(alpha = 0.18f * intensity), Color.Transparent),
            center = glowPos,
            radius = w * 0.6f
        ),
        radius = w * 0.6f,
        center = glowPos
    )
}

private fun DrawScope.drawFloatingLanterns(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    for (i in 0 until 12) {
        val progress = (phaseSlow + i * 0.083f) % 1f
        val x = w * (((i * 37 + 13) % 86 + 7) / 100f) + sin(progress * 2f * PI + i).toFloat() * 12.dp.toPx()
        val y = h * (1.06f - progress * 1.15f)
        val r = (5 + i % 4 * 2).dp.toPx()
        val alpha = sin(progress * PI).toFloat().coerceIn(0f, 1f) * intensity
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.36f * alpha), Color.Transparent),
                center = Offset(x, y),
                radius = r * 4.5f
            ),
            radius = r * 4.5f,
            center = Offset(x, y)
        )
        drawCircle(
            color = accent.copy(alpha = (0.65f + 0.25f * pulse) * alpha),
            radius = r * 0.6f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawDaylightSunbeams(
    phaseSlow: Float,
    pulse: Float,
    accent: Color,
    intensity: Float
) {
    val w = size.width
    val h = size.height
    val sunCenter = Offset(w * 0.82f, h * 0.12f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accent.copy(alpha = (0.34f + 0.10f * pulse) * intensity),
                accent.copy(alpha = 0.10f * intensity),
                Color.Transparent
            ),
            center = sunCenter,
            radius = w * 0.85f
        ),
        radius = w * 0.85f,
        center = sunCenter
    )
    for (ray in 0..4) {
        val spread = 0.15f + ray * 0.17f + 0.03f * sin(phaseSlow * 2f * PI + ray).toFloat()
        val path = Path().apply {
            moveTo(sunCenter.x, sunCenter.y)
            lineTo(w * (spread - 0.14f), h)
            lineTo(w * (spread + 0.05f), h)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.14f * intensity),
                    accent.copy(alpha = 0.06f * intensity),
                    Color.Transparent
                )
            )
        )
    }
}

