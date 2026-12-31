package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.location.LocationHelper
import com.example.domain.model.CityOption
import com.example.domain.model.SkyPhase
import com.example.domain.model.SkyTimeResolver
import com.example.ui.theme.LocalMiqatTokens
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun Int.toArabicIndic(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return this.toString().map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

/**
 * Sleek contemporary Islamic pointed arch silhouette for hero containers.
 */
fun contemporaryMihrabShape(archHeightFraction: Float = 0.14f): Shape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val archDrop = h * archHeightFraction
    val cornerR = w * 0.055f

    moveTo(w * 0.5f, 0f)
    quadraticTo(w * 0.86f, archDrop * 0.28f, w, archDrop)
    lineTo(w, h - cornerR)
    quadraticTo(w, h, w - cornerR, h)
    lineTo(cornerR, h)
    quadraticTo(0f, h, 0f, h - cornerR)
    lineTo(0f, archDrop)
    quadraticTo(w * 0.14f, archDrop * 0.28f, w * 0.5f, 0f)
    close()
}

/**
 * Multi-lobed ornate Islamic Mihrab arch path matching the royal mosque reference silhouette.
 */
fun lobedMihrabArchPath(size: Size): Path = Path().apply {
    val w = size.width
    val h = size.height
    val cornerR = (w * 0.05f).coerceAtMost(24f)

    // Top apex pointed finial
    moveTo(w * 0.5f, 0f)
    // Right upper arch curve to right upper lobe
    cubicTo(w * 0.60f, h * 0.04f, w * 0.68f, h * 0.10f, w * 0.72f, h * 0.17f)
    // Right middle scalloped lobe
    cubicTo(w * 0.80f, h * 0.18f, w * 0.86f, h * 0.24f, w * 0.87f, h * 0.31f)
    // Right lower shoulder lobe down to side wall
    cubicTo(w * 0.94f, h * 0.33f, w, h * 0.38f, w, h * 0.45f)
    lineTo(w, h - cornerR)
    quadraticTo(w, h, w - cornerR, h)
    lineTo(cornerR, h)
    quadraticTo(0f, h, 0f, h - cornerR)
    lineTo(0f, h * 0.45f)
    // Left lower shoulder lobe
    cubicTo(0f, h * 0.38f, w * 0.06f, h * 0.33f, w * 0.13f, h * 0.31f)
    // Left middle scalloped lobe
    cubicTo(w * 0.14f, h * 0.24f, w * 0.20f, h * 0.18f, w * 0.28f, h * 0.17f)
    // Left upper arch curve back to apex
    cubicTo(w * 0.32f, h * 0.10f, w * 0.40f, h * 0.04f, w * 0.5f, 0f)
    close()
}

fun lobedMihrabArchShape(): Shape = GenericShape { size, _ ->
    addPath(lobedMihrabArchPath(size))
}

/**
 * Procedural real-time sky (Sun in morning/noon/asr, Sunset at Maghrib, Moon & Stars at Night)
 * paired with mosque domes & minarets silhouette.
 */
@Composable
fun TwilightMosqueSkyline(
    topColor: Color,
    midColor: Color,
    bottomColor: Color,
    goldColor: Color,
    silhouetteColor: Color,
    modifier: Modifier = Modifier,
    showHorizonGlow: Boolean = true,
    skyPhase: SkyPhase? = null,
    hourFloat: Float? = null
) {
    val transition = rememberInfiniteTransition(label = "skyline_anim")
    val driftPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "skyline_drift"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "skyline_pulse"
    )

    val isDaylight = skyPhase?.isDaylight == true
    val showSun = skyPhase != null && skyPhase != SkyPhase.NIGHT
    val showMoon = skyPhase == null || skyPhase == SkyPhase.NIGHT || skyPhase == SkyPhase.MAGHRIB || skyPhase == SkyPhase.DAWN

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, midColor, bottomColor)
            )
        )

        if (showHorizonGlow) {
            val horizonGlowColor = when (skyPhase) {
                SkyPhase.DAWN, SkyPhase.MAGHRIB -> Color(0xFFFF9854)
                SkyPhase.MORNING, SkyPhase.DHUHR, SkyPhase.ASR -> Color(0xFFFFDF80)
                else -> goldColor
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        horizonGlowColor.copy(alpha = 0.28f + 0.12f * glowPulse),
                        horizonGlowColor.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.72f),
                    radius = w * (0.55f + 0.06f * glowPulse)
                ),
                radius = w * (0.55f + 0.06f * glowPulse),
                center = Offset(w * 0.5f, h * 0.72f)
            )
        }

        // Animated twinkling stars (night / twilight)
        if (!isDaylight) {
            val starAlphaScale = if (skyPhase == SkyPhase.DAWN || skyPhase == SkyPhase.MAGHRIB) 0.45f else 1f
            val starCoords = listOf(
                0.12f to 0.16f, 0.24f to 0.10f, 0.35f to 0.22f,
                0.66f to 0.12f, 0.80f to 0.18f, 0.90f to 0.26f,
                0.16f to 0.34f, 0.76f to 0.30f, 0.48f to 0.14f,
                0.07f to 0.25f, 0.93f to 0.12f
            )
            starCoords.forEachIndexed { idx, (sx, sy) ->
                val twinkle = 0.4f + 0.6f * ((sin(driftPhase * 2f * PI + idx * 1.1) + 1.0) / 2.0).toFloat()
                val radius = (if (idx % 3 == 0) 2.2.dp.toPx() else 1.3.dp.toPx()) * (0.85f + 0.3f * twinkle)
                drawCircle(
                    color = goldColor.copy(alpha = 0.75f * twinkle * starAlphaScale),
                    radius = radius,
                    center = Offset(w * sx, h * sy)
                )
            }
        }

        // Soft drifting clouds (brighter in daytime, subtle wisps at night)
        val cloudAlpha = if (isDaylight) 0.22f else 0.06f
        for (c in 0..2) {
            val cloudProgress = (driftPhase + c * 0.34f) % 1f
            val cx = -w * 0.24f + cloudProgress * w * 1.48f
            val cy = h * (0.18f + c * 0.11f)
            drawOval(
                color = Color.White.copy(alpha = cloudAlpha),
                topLeft = Offset(cx, cy),
                size = Size(w * 0.32f, h * 0.085f)
            )
        }

        // Daytime / Dawn / Sunset glowing Sun with animated rotating beams
        if (showSun && hourFloat != null) {
            val sunProg = SkyTimeResolver.sunArcProgress(hourFloat)
            val sunCenter = Offset(
                w * (0.18f + sunProg * 0.64f),
                h * (0.48f - sin(sunProg * PI).toFloat() * 0.28f)
            )
            val sunR = 16.dp.toPx()
            val sunTint = when (skyPhase) {
                SkyPhase.MAGHRIB -> Color(0xFFFF964F)
                SkyPhase.ASR -> Color(0xFFFFD166)
                else -> Color(0xFFFFEE96)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        sunTint.copy(alpha = 0.42f + 0.14f * glowPulse),
                        Color.Transparent
                    ),
                    center = sunCenter,
                    radius = sunR * 3.4f
                ),
                radius = sunR * 3.4f,
                center = sunCenter
            )
            for (r in 0 until 8) {
                rotate(degrees = driftPhase * 360f + r * 45f, pivot = sunCenter) {
                    drawLine(
                        color = sunTint.copy(alpha = 0.35f + 0.15f * glowPulse),
                        start = Offset(sunCenter.x, sunCenter.y - sunR * 1.2f),
                        end = Offset(sunCenter.x, sunCenter.y - sunR * 2.1f),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, sunTint),
                    center = sunCenter,
                    radius = sunR
                ),
                radius = sunR,
                center = sunCenter
            )
        }

        // Glowing golden crescent moon with breathing halo
        if (showMoon) {
            val moonAlpha = if (skyPhase == SkyPhase.DAWN || skyPhase == SkyPhase.MAGHRIB) 0.55f else 1f
            val moonCenter = Offset(w * 0.75f, h * 0.30f)
            val moonR = 13.dp.toPx()
            drawCircle(
                color = goldColor.copy(alpha = (0.16f + 0.12f * glowPulse) * moonAlpha),
                radius = moonR * (1.8f + 0.35f * glowPulse),
                center = moonCenter
            )
            drawCircle(
                color = goldColor.copy(alpha = moonAlpha),
                radius = moonR,
                center = moonCenter
            )
            drawCircle(
                color = midColor.copy(alpha = moonAlpha),
                radius = moonR * 0.86f,
                center = Offset(moonCenter.x - moonR * 0.36f, moonCenter.y - moonR * 0.20f)
            )
        }

        // Mosque silhouette baseline
        val baseY = h * 0.96f

        // Left minaret
        val leftMinX = w * 0.14f
        val leftMinW = w * 0.055f
        val leftMinTop = h * 0.34f
        drawRect(
            color = silhouetteColor,
            topLeft = Offset(leftMinX - leftMinW / 2f, leftMinTop + h * 0.10f),
            size = Size(leftMinW, baseY - (leftMinTop + h * 0.10f))
        )
        // Left minaret spire
        val leftSpire = Path().apply {
            moveTo(leftMinX, leftMinTop)
            lineTo(leftMinX + leftMinW * 0.65f, leftMinTop + h * 0.11f)
            lineTo(leftMinX - leftMinW * 0.65f, leftMinTop + h * 0.11f)
            close()
        }
        drawPath(leftSpire, color = silhouetteColor)
        drawLine(
            color = goldColor.copy(alpha = 0.85f),
            start = Offset(leftMinX, leftMinTop - 6.dp.toPx()),
            end = Offset(leftMinX, leftMinTop + 2.dp.toPx()),
            strokeWidth = 1.6.dp.toPx()
        )
        // Left minaret balcony
        drawRect(
            color = goldColor.copy(alpha = 0.55f),
            topLeft = Offset(leftMinX - leftMinW * 0.72f, leftMinTop + h * 0.20f),
            size = Size(leftMinW * 1.44f, 3.dp.toPx())
        )

        // Right minaret
        val rightMinX = w * 0.86f
        val rightMinW = w * 0.055f
        val rightMinTop = h * 0.32f
        drawRect(
            color = silhouetteColor,
            topLeft = Offset(rightMinX - rightMinW / 2f, rightMinTop + h * 0.10f),
            size = Size(rightMinW, baseY - (rightMinTop + h * 0.10f))
        )
        val rightSpire = Path().apply {
            moveTo(rightMinX, rightMinTop)
            lineTo(rightMinX + rightMinW * 0.65f, rightMinTop + h * 0.11f)
            lineTo(rightMinX - rightMinW * 0.65f, rightMinTop + h * 0.11f)
            close()
        }
        drawPath(rightSpire, color = silhouetteColor)
        drawLine(
            color = goldColor.copy(alpha = 0.85f),
            start = Offset(rightMinX, rightMinTop - 6.dp.toPx()),
            end = Offset(rightMinX, rightMinTop + 2.dp.toPx()),
            strokeWidth = 1.6.dp.toPx()
        )
        drawRect(
            color = goldColor.copy(alpha = 0.55f),
            topLeft = Offset(rightMinX - rightMinW * 0.72f, rightMinTop + h * 0.20f),
            size = Size(rightMinW * 1.44f, 3.dp.toPx())
        )

        // Side small domes
        listOf(w * 0.28f, w * 0.72f).forEach { dx ->
            val smallDomeR = w * 0.085f
            val domeCenterY = h * 0.76f
            drawCircle(
                color = silhouetteColor,
                radius = smallDomeR,
                center = Offset(dx, domeCenterY)
            )
            drawRect(
                color = silhouetteColor,
                topLeft = Offset(dx - smallDomeR, domeCenterY),
                size = Size(smallDomeR * 2f, baseY - domeCenterY)
            )
        }

        // Grand central dome with subtle golden rim highlight
        val centerDomeX = w * 0.5f
        val centerDomeY = h * 0.64f
        val domeR = w * 0.165f
        val domePath = Path().apply {
            moveTo(centerDomeX, centerDomeY - domeR * 1.25f)
            cubicTo(
                centerDomeX + domeR * 0.75f, centerDomeY - domeR * 0.95f,
                centerDomeX + domeR, centerDomeY - domeR * 0.25f,
                centerDomeX + domeR, centerDomeY + domeR * 0.3f
            )
            lineTo(centerDomeX + domeR, baseY)
            lineTo(centerDomeX - domeR, baseY)
            lineTo(centerDomeX - domeR, centerDomeY + domeR * 0.3f)
            cubicTo(
                centerDomeX - domeR, centerDomeY - domeR * 0.25f,
                centerDomeX - domeR * 0.75f, centerDomeY - domeR * 0.95f,
                centerDomeX, centerDomeY - domeR * 1.25f
            )
            close()
        }
        drawPath(path = domePath, color = silhouetteColor)
        drawPath(
            path = domePath,
            color = goldColor.copy(alpha = 0.55f),
            style = Stroke(width = 1.4.dp.toPx())
        )
        // Central dome spire
        drawLine(
            color = goldColor,
            start = Offset(centerDomeX, centerDomeY - domeR * 1.25f),
            end = Offset(centerDomeX, centerDomeY - domeR * 1.46f),
            strokeWidth = 2.dp.toPx()
        )
        // Lower mosque wall connecting silhouettes cleanly to the bottom edge
        drawRect(
            color = bottomColor,
            topLeft = Offset(0f, h * 0.86f),
            size = Size(w, h * 0.14f)
        )
    }
}

/**
 * Subtle contemporary Islamic 8-point Khatam geometric lattice overlay.
 */
@Composable
fun MashrabiyaLatticeOverlay(
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.08f)
) {
    Box(
        modifier = modifier.drawWithCache {
            val cell = 68.dp.toPx()
            val cols = (size.width / cell).toInt() + 2
            val rows = (size.height / cell).toInt() + 2
            val stroke = Stroke(width = 0.85.dp.toPx())
            val half = cell * 0.26f
            val diag = half * 1.4142135f
            val path = Path().apply {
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
            onDrawBehind {
                drawPath(path = path, color = lineColor, style = stroke)
            }
        }
    )
}

/**
 * Minimalist contemporary architectural divider with centered 3D faceted crystal diamond.
 */
@Composable
fun ContemporaryArchDivider(
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.outlineVariant,
    ornamentColor: Color = MaterialTheme.colorScheme.secondary
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f), color = lineColor.copy(alpha = 0.55f))
        Canvas(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .size(16.dp)
        ) {
            val half = size.minDimension / 2f
            val center = Offset(half, half)
            val top = Offset(half, 0f)
            val right = Offset(size.width, half)
            val bottom = Offset(half, size.height)
            val left = Offset(0f, half)

            // 4 crystal facets for genuine 3D diamond gem appearance
            val facets = listOf(
                Triple(top, left, Color.White.copy(alpha = 0.55f)),
                Triple(top, right, ornamentColor.copy(alpha = 0.45f)),
                Triple(bottom, left, ornamentColor.copy(alpha = 0.24f)),
                Triple(bottom, right, Color.Black.copy(alpha = 0.25f))
            )
            facets.forEach { (p1, p2, col) ->
                val fPath = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    close()
                }
                drawPath(path = fPath, color = col)
            }
            val outerPath = Path().apply {
                moveTo(top.x, top.y)
                lineTo(right.x, right.y)
                lineTo(bottom.x, bottom.y)
                lineTo(left.x, left.y)
                close()
            }
            drawPath(
                path = outerPath,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.85f), ornamentColor)
                ),
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
        HorizontalDivider(modifier = Modifier.weight(1f), color = lineColor.copy(alpha = 0.55f))
    }
}

@Composable
fun OctagonalSurahBadge(
    number: Int,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    strokeColor: Color = MaterialTheme.colorScheme.secondary,
    fillColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
    textColor: Color = MaterialTheme.colorScheme.onPrimaryContainer
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension * 0.46f
            val innerR = outerR * 0.66f

            // Subtle 3D drop shadow underneath the gemstone
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(center.x, center.y + 2.5.dp.toPx()),
                    radius = outerR * 1.15f
                ),
                radius = outerR * 1.15f,
                center = Offset(center.x, center.y + 2.5.dp.toPx())
            )

            val side = this.size.minDimension * 0.64f
            val topLeft = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)

            // Dual-square 8-point crystal star fill + bevel strokes
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.28f), fillColor)
                ),
                topLeft = topLeft,
                size = Size(side, side)
            )
            rotate(degrees = 45f) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.24f), fillColor)
                    ),
                    topLeft = topLeft,
                    size = Size(side, side)
                )
            }

            // 8 triangular crystal facets radiating from center
            for (i in 0 until 8) {
                val a1 = Math.toRadians((i * 45 - 90).toDouble())
                val a2 = Math.toRadians(((i + 1) * 45 - 90).toDouble())
                val p1 = Offset(center.x + (outerR * cos(a1)).toFloat(), center.y + (outerR * sin(a1)).toFloat())
                val p2 = Offset(center.x + (outerR * cos(a2)).toFloat(), center.y + (outerR * sin(a2)).toFloat())
                val facetAlpha = when (i) {
                    0, 7 -> 0.26f
                    1, 6 -> 0.14f
                    2, 5 -> 0.06f
                    else -> 0.02f
                }
                val facetPath = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    close()
                }
                drawPath(path = facetPath, color = Color.White.copy(alpha = facetAlpha))
            }

            val bevelBrush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.78f), strokeColor, strokeColor.copy(alpha = 0.45f))
            )
            drawRect(
                brush = bevelBrush,
                topLeft = topLeft,
                size = Size(side, side),
                style = Stroke(width = 1.3.dp.toPx())
            )
            rotate(degrees = 45f) {
                drawRect(
                    brush = bevelBrush,
                    topLeft = topLeft,
                    size = Size(side, side),
                    style = Stroke(width = 1.3.dp.toPx())
                )
            }
            // Inner glowing crystal bezel ring
            drawCircle(
                color = strokeColor.copy(alpha = 0.35f),
                radius = innerR,
                center = center,
                style = Stroke(width = 0.8.dp.toPx())
            )
        }
        Text(
            text = number.toArabicIndic(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

private enum class RegionFilterGroup(val label: String, val countries: Set<String>) {
    ALL("الكل", emptySet()),
    EGYPT("مصر", setOf("مصر")),
    SAUDI("السعودية", setOf("السعودية")),
    GULF_YEMEN("الخليج واليمن", setOf("الإمارات", "قطر", "الكويت", "البحرين", "عُمان", "اليمن")),
    LEVANT_IRAQ("الشام والعراق", setOf("فلسطين", "الأردن", "العراق", "سوريا", "لبنان")),
    MAGHREB_AFRICA("المغرب وأفريقيا", setOf("تونس", "ليبيا", "الجزائر", "المغرب", "موريتانيا", "السودان", "الصومال", "جيبوتي")),
    GLOBAL("عالمي", emptySet())
}

@Composable
fun CityPickerDialog(
    cities: List<CityOption>,
    selectedCityName: String,
    onCitySelected: (CityOption) -> Unit,
    onUseGpsClicked: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalMiqatTokens.current
    val locationHelper = remember(context) { LocationHelper(context.applicationContext) }
    var query by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf(RegionFilterGroup.ALL) }
    var globalResults by remember { mutableStateOf<List<CityOption>>(emptyList()) }
    var isSearchingGlobal by remember { mutableStateOf(false) }

    LaunchedEffect(query) {
        val q = query.trim()
        if (q.length < 2) {
            globalResults = emptyList()
            isSearchingGlobal = false
            return@LaunchedEffect
        }
        isSearchingGlobal = true
        delay(350L)
        val remote = runCatching { locationHelper.searchGlobalPlaces(q) }.getOrDefault(emptyList())
        globalResults = remote
        isSearchingGlobal = false
    }

    val localFiltered = remember(query, selectedGroup, cities) {
        val q = query.trim()
        val arabCountries = RegionFilterGroup.EGYPT.countries +
            RegionFilterGroup.SAUDI.countries +
            RegionFilterGroup.GULF_YEMEN.countries +
            RegionFilterGroup.LEVANT_IRAQ.countries +
            RegionFilterGroup.MAGHREB_AFRICA.countries

        cities.filter { city ->
            val groupMatch = when (selectedGroup) {
                RegionFilterGroup.ALL -> true
                RegionFilterGroup.GLOBAL -> city.countryAr !in arabCountries
                else -> city.countryAr in selectedGroup.countries
            }
            val queryMatch = q.isEmpty() ||
                city.nameAr.contains(q, ignoreCase = true) ||
                city.countryAr.contains(q, ignoreCase = true)
            groupMatch && queryMatch
        }
    }

    val combinedResults = remember(localFiltered, globalResults, query) {
        if (query.trim().length < 2 || globalResults.isEmpty()) {
            localFiltered
        } else {
            val existingKeys = localFiltered.map { "${it.nameAr}-${it.countryAr}" }.toSet()
            localFiltered + globalResults.filter { "${it.nameAr}-${it.countryAr}" !in existingKeys }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        FadeDialogContent {
            Glass3DCard(
                shape = RoundedCornerShape(28.dp),
                glassOpacityBoost = 0.30f,
                elevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "اختيار المنطقة والمدينة",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                        Text(
                            text = "يدعم جميع المحافظات والمناطق حول العالم",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                    Glass3DIconOrb(
                        size = 38.dp,
                        onClick = onDismiss
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = tokens.onBackground,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        onUseGpsClicked()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentGold,
                        contentColor = Color(0xFF1A1204)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_gps_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "تحديد موقعي الحالي بالـ GPS (كل المناطق)",
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("ابحث عن أي محافظة، قرية، حي أو مدينة…") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (isSearchingGlobal) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = tokens.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("city_search_input")
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(RegionFilterGroup.entries, key = { it.name }) { group ->
                        FilterChip(
                            selected = selectedGroup == group,
                            onClick = { selectedGroup = group },
                            label = { Text(group.label, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                ) {
                    if (combinedResults.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = if (isSearchingGlobal) {
                                        "جاري البحث في المناطق العالمية…"
                                    } else {
                                        "اكتب اسم المنطقة أو اضغط زر الـ GPS بالأعلى"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            combinedResults,
                            key = { "${it.nameAr}-${it.countryAr}-${it.latitude}-${it.longitude}" }
                        ) { city ->
                            val isSelected = city.nameAr == selectedCityName
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onCitySelected(city)
                                        onDismiss()
                                    }
                                    .padding(vertical = 11.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = city.nameAr,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) tokens.accentGold else tokens.onBackground
                                    )
                                    Text(
                                        text = city.countryAr,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.onSurfaceVariant
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "محددة",
                                        tint = tokens.accentGold
                                    )
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }
                    }
                }
            }
        }
        }
    }
}
