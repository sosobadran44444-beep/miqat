package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HomeClockStyle
import com.example.domain.model.SkyTimeResolver
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.ui.screens.toArabicIndicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.theme.MiqatVisualTokens
import com.example.ui.theme.toComposeFontFamily
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

internal data class ClockReadout(
    val hour24: Int,
    val hour12: Int,
    val minute: Int,
    val second: Int,
    val hourStr: String,
    val minuteStr: String,
    val secondStr: String,
    val amPm: String,
    val formattedHm: String,
    val formattedHms: String,
    val hourFloat: Float
)

@Composable
internal fun rememberLiveClockReadout(timeZoneId: String, tickKey: Any?): ClockReadout {
    var localEpochSec by remember { mutableLongStateOf(System.currentTimeMillis() / 1000L) }
    LaunchedEffect(timeZoneId, tickKey == null) {
        if (tickKey == null) {
            while (true) {
                localEpochSec = System.currentTimeMillis() / 1000L
                val delayMs = 1000L - (System.currentTimeMillis() % 1000L) + 15L
                delay(delayMs.coerceIn(100L, 1050L))
            }
        }
    }
    val activeEpochSec = if (tickKey != null) System.currentTimeMillis() / 1000L else localEpochSec
    return remember(timeZoneId, tickKey, activeEpochSec) {
        val tz = TimeZone.getTimeZone(timeZoneId)
        val cal = Calendar.getInstance(tz)
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val h12 = PrayerTimesCalculator.to12Hour(h24)
        val m = cal.get(Calendar.MINUTE)
        val s = cal.get(Calendar.SECOND)
        val hourStr = String.format(Locale.US, "%02d", h12).toArabicIndicDigits()
        val minuteStr = String.format(Locale.US, "%02d", m).toArabicIndicDigits()
        val secondStr = String.format(Locale.US, "%02d", s).toArabicIndicDigits()
        val amPm = if (h24 < 12) "ص" else "م"
        ClockReadout(
            hour24 = h24,
            hour12 = h12,
            minute = m,
            second = s,
            hourStr = hourStr,
            minuteStr = minuteStr,
            secondStr = secondStr,
            amPm = amPm,
            formattedHm = "$hourStr:$minuteStr",
            formattedHms = "$hourStr:$minuteStr:$secondStr",
            hourFloat = h24 + m / 60f + s / 3600f
        )
    }
}

@Composable
fun StyledHomeHeroClock(
    style: HomeClockStyle,
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    timeZoneId: String,
    clockFontStyle: ClockFontStyle,
    showSeconds: Boolean,
    onClickClock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val clockFont = remember(clockFontStyle) { clockFontStyle.toComposeFontFamily() }
    val readout = rememberLiveClockReadout(timeZoneId, schedule.countdownText)
    val animatedProgress by animateFloatAsState(
        targetValue = schedule.intervalProgress.coerceIn(0.04f, 0.98f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "styled_clock_progress"
    )
    val transition = rememberInfiniteTransition(label = "clock_glow")
    val glowPulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "clock_glow_pulse"
    )
    val colonAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "clock_colon_pulse"
    )
    val remainingLabel = remember(schedule.remainingMinutes) {
        formatClockRemainingArabic(schedule.remainingMinutes)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 18.dp)
    ) {
        AnimatedContent(
            targetState = style,
            transitionSpec = { fadeIn(tween(240)).togetherWith(fadeOut(tween(180))) },
            label = "home_clock_style_switch"
        ) { activeStyle ->
            when (activeStyle) {
                HomeClockStyle.ROYAL_MANDALA_DIAL -> RoyalMandalaClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    animatedProgress = animatedProgress,
                    glowPulse = glowPulse,
                    remainingLabel = remainingLabel,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.ANALOG_LUXURY_WATCH -> AnalogLuxuryWatchClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    glowPulse = glowPulse,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.MIHRAB_ARCH_SANCTUARY -> MihrabArchClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    animatedProgress = animatedProgress,
                    glowPulse = glowPulse,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.NEON_DIGITAL_CHRONO -> NeonDigitalChronoClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    animatedProgress = animatedProgress,
                    colonAlpha = colonAlpha,
                    glowPulse = glowPulse,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.SPLIT_FLAP_RETRO -> SplitFlapRetroClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    animatedProgress = animatedProgress,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.SOLAR_HORIZON_ARC -> SolarHorizonArcClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    remainingLabel = remainingLabel,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.OCTAGONAL_KHATAM_STAR -> OctagonalKhatamStarClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    animatedProgress = animatedProgress,
                    glowPulse = glowPulse,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.DUAL_RADIAL_GAUGE -> DualRadialGaugeClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    animatedProgress = animatedProgress,
                    glowPulse = glowPulse,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.CALLIGRAPHY_MEDALLION -> CalligraphyMedallionClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    glowPulse = glowPulse,
                    tokens = tokens,
                    onClick = onClickClock
                )
                HomeClockStyle.MINIMAL_EDGE_TYPOGRAPHY -> MinimalEdgeTypographyClockCard(
                    schedule = schedule,
                    nextPrayerTime = nextPrayerTime,
                    readout = readout,
                    showSeconds = showSeconds,
                    clockFont = clockFont,
                    animatedProgress = animatedProgress,
                    tokens = tokens,
                    onClick = onClickClock
                )
            }
        }

        // Bottom Floating Next-Prayer Pill
        Surface(
            shape = RoundedCornerShape(50),
            color = tokens.surface,
            border = BorderStroke(1.3.dp, tokens.accentGold.copy(alpha = 0.85f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 15.dp)
                .zIndex(3f)
                .shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = tokens.accentGold.copy(alpha = 0.5f),
                    spotColor = tokens.accentGold.copy(alpha = 0.5f)
                )
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                tokens.surface.copy(alpha = 0.96f),
                                tokens.activeCardStart.copy(alpha = 0.75f),
                                tokens.surface.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "الصلاة القادمة: ${schedule.nextPrayerName} • $remainingLabel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )
            }
        }
    }
}

@Composable
fun CompactAppClockStrip(
    clockStyle: HomeClockStyle,
    clockFontStyle: ClockFontStyle,
    timeZoneId: String,
    showSeconds: Boolean,
    onOpenClockStyles: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val clockFont = remember(clockFontStyle) { clockFontStyle.toComposeFontFamily() }
    val readout = rememberLiveClockReadout(timeZoneId, null)

    Glass3DCard(
        shape = RoundedCornerShape(18.dp),
        isHighlighted = false,
        elevation = 6.dp,
        onClick = onOpenClockStyles,
        modifier = modifier
            .fillMaxWidth()
            .testTag("compact_app_clock_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Glass3DIconOrb(size = 38.dp, isHighlighted = true) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = "تغيير شكل الساعة",
                        tint = Color(0xFF1A1305),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = clockStyle.arabicName,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Text(
                        text = "${clockFontStyle.arabicName} • اضغط لتغيير الاستايل",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (showSeconds) readout.formattedHms else readout.formattedHm,
                    fontFamily = clockFont,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.accentGold
                )
                Text(
                    text = readout.amPm,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun RoyalMandalaClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    animatedProgress: Float,
    glowPulse: Float,
    remainingLabel: String,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        glassOpacityBoost = 0.04f,
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle Live Time Pill at top start
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.25f),
                border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.45f)),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = "${if (showSeconds) readout.formattedHms else readout.formattedHm} ${readout.amPm}",
                    fontFamily = clockFont,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Canvas(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(220.dp)
                    .align(Alignment.Center)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerRadius = size.minDimension * 0.485f
                val arcRadius = size.minDimension * 0.42f

                val rosetteColor = tokens.accentGold.copy(alpha = 0.09f)
                for (i in 0 until 12) {
                    rotate(degrees = i * 30f, pivot = center) {
                        drawOval(
                            color = rosetteColor,
                            topLeft = Offset(center.x - arcRadius * 0.22f, center.y - outerRadius * 1.04f),
                            size = Size(arcRadius * 0.44f, outerRadius * 0.56f),
                            style = Stroke(width = 0.9.dp.toPx())
                        )
                    }
                }
                drawCircle(
                    color = tokens.accentGold.copy(alpha = 0.34f),
                    radius = outerRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawCircle(
                    color = Color.Black.copy(alpha = 0.28f),
                    radius = arcRadius,
                    center = center,
                    style = Stroke(width = 9.5.dp.toPx())
                )
                val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                val sweepDegrees = 360f * animatedProgress
                drawArc(
                    color = tokens.accentGold.copy(alpha = 0.26f * glowPulse),
                    startAngle = -90f,
                    sweepAngle = sweepDegrees,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 17.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to tokens.accentGold.copy(alpha = 0.72f),
                        animatedProgress to Color(0xFFFFE599),
                        1f to tokens.accentGold,
                        center = center
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepDegrees,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                )
                val endAngleRad = Math.toRadians((-90f + sweepDegrees).toDouble())
                val knobCenter = Offset(
                    x = center.x + (arcRadius * cos(endAngleRad)).toFloat(),
                    y = center.y + (arcRadius * sin(endAngleRad)).toFloat()
                )
                drawCircle(
                    color = tokens.accentGold.copy(alpha = 0.42f * glowPulse),
                    radius = 10.dp.toPx(),
                    center = knobCenter
                )
                drawCircle(
                    color = Color(0xFFFFF2C2),
                    radius = 4.6.dp.toPx(),
                    center = knobCenter
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(top = 12.dp, start = 24.dp, end = 24.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = schedule.nextPrayerName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = nextPrayerTime.toArabicIndicDigits(),
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.84f)
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "متبقي على الأذان",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.76f)
                )
                Text(
                    text = schedule.countdownText.toArabicIndicDigits(),
                    fontFamily = clockFont,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    color = tokens.accentGold
                )
            }

            Text(
                text = "الأذان بعد\n$remainingLabel",
                style = MaterialTheme.typography.labelSmall,
                lineHeight = 14.sp,
                color = tokens.onBackground.copy(alpha = 0.74f),
                textAlign = TextAlign.End,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 2.dp)
            )
        }
    }
}

@Composable
private fun AnalogLuxuryWatchClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    glowPulse: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        glassOpacityBoost = 0.05f,
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(196.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension * 0.46f

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                tokens.surfaceVariant.copy(alpha = 0.75f),
                                Color.Black.copy(alpha = 0.55f)
                            ),
                            center = center,
                            radius = radius
                        ),
                        radius = radius,
                        center = center
                    )
                    drawCircle(
                        color = tokens.accentGold.copy(alpha = 0.85f * glowPulse),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = tokens.accentGold.copy(alpha = 0.28f),
                        radius = radius * 0.88f,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )

                    // 60 ticks & 12 major markers
                    for (i in 0 until 60) {
                        val angleRad = Math.toRadians((i * 6.0) - 90.0)
                        val isHour = i % 5 == 0
                        val innerR = if (isHour) radius * 0.79f else radius * 0.87f
                        val outerR = radius * 0.93f
                        drawLine(
                            color = if (isHour) tokens.accentGold else Color.White.copy(alpha = 0.45f),
                            start = Offset(
                                center.x + (innerR * cos(angleRad)).toFloat(),
                                center.y + (innerR * sin(angleRad)).toFloat()
                            ),
                            end = Offset(
                                center.x + (outerR * cos(angleRad)).toFloat(),
                                center.y + (outerR * sin(angleRad)).toFloat()
                            ),
                            strokeWidth = if (isHour) 2.6.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    // Analog Hands
                    val hourAngle = Math.toRadians((((readout.hour24 % 12) + readout.minute / 60.0) * 30.0) - 90.0)
                    val minuteAngle = Math.toRadians(((readout.minute + readout.second / 60.0) * 6.0) - 90.0)
                    val secondAngle = Math.toRadians((readout.second * 6.0) - 90.0)

                    drawLine(
                        color = Color.White,
                        start = center,
                        end = Offset(
                            center.x + (radius * 0.50f * cos(hourAngle)).toFloat(),
                            center.y + (radius * 0.50f * sin(hourAngle)).toFloat()
                        ),
                        strokeWidth = 5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = tokens.accentGold,
                        start = center,
                        end = Offset(
                            center.x + (radius * 0.72f * cos(minuteAngle)).toFloat(),
                            center.y + (radius * 0.72f * sin(minuteAngle)).toFloat()
                        ),
                        strokeWidth = 3.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    if (showSeconds) {
                        drawLine(
                            color = Color(0xFFFF785A),
                            start = Offset(
                                center.x - (radius * 0.16f * cos(secondAngle)).toFloat(),
                                center.y - (radius * 0.16f * sin(secondAngle)).toFloat()
                            ),
                            end = Offset(
                                center.x + (radius * 0.80f * cos(secondAngle)).toFloat(),
                                center.y + (radius * 0.80f * sin(secondAngle)).toFloat()
                            ),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    drawCircle(color = tokens.accentGold, radius = 5.5.dp.toPx(), center = center)
                    drawCircle(color = Color(0xFF1A1204), radius = 2.2.dp.toPx(), center = center)
                }

                // Inner bottom sub-label
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.48f),
                    border = BorderStroke(0.7.dp, tokens.accentGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp)
                ) {
                    Text(
                        text = "${readout.formattedHm} ${readout.amPm}",
                        fontFamily = clockFont,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "العد التنازلي",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = schedule.countdownText.toArabicIndicDigits(),
                        fontFamily = clockFont,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accentGold
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "موعد ${schedule.nextPrayerName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                    Text(
                        text = nextPrayerTime.toArabicIndicDigits(),
                        fontFamily = clockFont,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun MihrabArchClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    animatedProgress: Float,
    glowPulse: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
            ) {
                val w = size.width
                val h = size.height
                val archPath = Path().apply {
                    moveTo(w * 0.14f, h * 0.94f)
                    lineTo(w * 0.14f, h * 0.44f)
                    quadraticTo(w * 0.15f, h * 0.14f, w * 0.50f, h * 0.04f)
                    quadraticTo(w * 0.85f, h * 0.14f, w * 0.86f, h * 0.44f)
                    lineTo(w * 0.86f, h * 0.94f)
                    close()
                }
                drawPath(
                    path = archPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            tokens.activeCardStart.copy(alpha = 0.50f),
                            Color.Black.copy(alpha = 0.36f)
                        )
                    )
                )
                drawPath(
                    path = archPath,
                    color = tokens.accentGold.copy(alpha = 0.30f * glowPulse),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = archPath,
                    color = tokens.accentGold,
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                val innerPath = Path().apply {
                    moveTo(w * 0.19f, h * 0.90f)
                    lineTo(w * 0.19f, h * 0.45f)
                    quadraticTo(w * 0.20f, h * 0.19f, w * 0.50f, h * 0.10f)
                    quadraticTo(w * 0.80f, h * 0.19f, w * 0.81f, h * 0.45f)
                    lineTo(w * 0.81f, h * 0.90f)
                }
                drawPath(
                    path = innerPath,
                    color = tokens.accentGold.copy(alpha = 0.35f),
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.padding(horizontal = 36.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(22.dp)
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (showSeconds) readout.formattedHms else readout.formattedHm,
                        fontFamily = clockFont,
                        fontSize = if (showSeconds) 30.sp else 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = readout.amPm,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                HorizontalDivider(
                    color = tokens.accentGold.copy(alpha = 0.32f),
                    modifier = Modifier.width(140.dp)
                )
                Text(
                    text = "${schedule.nextPrayerName} • ${nextPrayerTime.toArabicIndicDigits()}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Text(
                    text = "متبقي ${schedule.countdownText.toArabicIndicDigits()}",
                    fontFamily = clockFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    color = tokens.accentGold,
                    trackColor = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier
                        .width(150.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun NeonDigitalChronoClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    animatedProgress: Float,
    colonAlpha: Float,
    glowPulse: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF070C14).copy(alpha = 0.84f),
        border = BorderStroke(
            2.dp,
            Brush.linearGradient(
                colors = listOf(
                    tokens.accentGold.copy(alpha = glowPulse),
                    Color(tokens.palette.accentHex).copy(alpha = 0.85f),
                    tokens.accentGold
                )
            )
        ),
        shadowElevation = 14.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = tokens.accentGold.copy(alpha = 0.45f),
                spotColor = Color(tokens.palette.accentHex).copy(alpha = 0.45f)
            )
            .testTag("hero_live_clock_pill")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, bottom = 32.dp, start = 18.dp, end = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = readout.hourStr,
                    fontFamily = clockFont,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = ":",
                    fontFamily = clockFont,
                    fontSize = 46.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.accentGold.copy(alpha = colonAlpha)
                )
                Text(
                    text = readout.minuteStr,
                    fontFamily = clockFont,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    if (showSeconds) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.accentGold.copy(alpha = 0.18f),
                            border = BorderStroke(0.9.dp, tokens.accentGold.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = readout.secondStr,
                                fontFamily = clockFont,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                    }
                    Text(
                        text = readout.amPm,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(tokens.palette.accentHex)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = tokens.accentGold,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(50))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الأذان: ${schedule.nextPrayerName} (${nextPrayerTime.toArabicIndicDigits()})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    text = schedule.countdownText.toArabicIndicDigits(),
                    fontFamily = clockFont,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.accentGold
                )
            }
        }
    }
}

@Composable
private fun SplitFlapRetroClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    animatedProgress: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlipDigitTile(
                    value = readout.hourStr,
                    label = "ساعة",
                    clockFont = clockFont,
                    accentGold = tokens.accentGold
                )
                Text(
                    text = ":",
                    fontFamily = clockFont,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.accentGold
                )
                FlipDigitTile(
                    value = readout.minuteStr,
                    label = "دقيقة",
                    clockFont = clockFont,
                    accentGold = tokens.accentGold
                )
                if (showSeconds) {
                    Text(
                        text = ":",
                        fontFamily = clockFont,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accentGold.copy(alpha = 0.7f)
                    )
                    FlipDigitTile(
                        value = readout.secondStr,
                        label = readout.amPm,
                        clockFont = clockFont,
                        accentGold = tokens.accentGold,
                        compact = true
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tokens.accentGold.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = readout.amPm,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.accentGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.28f),
                border = BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${schedule.nextPrayerName} • ${nextPrayerTime.toArabicIndicDigits()}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = "متبقي ${schedule.countdownText.toArabicIndicDigits()}",
                            fontFamily = clockFont,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.accentGold
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = tokens.accentGold,
                        trackColor = Color.White.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }
    }
}

@Composable
private fun FlipDigitTile(
    value: String,
    label: String,
    clockFont: FontFamily,
    accentGold: Color,
    compact: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF141824),
            border = BorderStroke(1.1.dp, accentGold.copy(alpha = 0.48f)),
            shadowElevation = 8.dp
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(if (compact) 62.dp else 78.dp)
                    .height(if (compact) 64.dp else 76.dp)
            ) {
                Text(
                    text = value,
                    fontFamily = clockFont,
                    fontSize = if (compact) 26.sp else 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                HorizontalDivider(
                    color = Color.Black.copy(alpha = 0.65f),
                    thickness = 1.6.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accentGold.copy(alpha = 0.85f),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SolarHorizonArcClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    remainingLabel: String,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    val phase = SkyTimeResolver.resolvePhase(readout.hourFloat)
    val isDay = phase.isDaylight
    val celestialProgress = if (isDay) {
        SkyTimeResolver.sunArcProgress(readout.hourFloat)
    } else {
        SkyTimeResolver.moonArcProgress(readout.hourFloat)
    }

    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val arcLeft = w * 0.08f
                    val arcWidth = w * 0.84f
                    val arcHeight = h * 1.48f
                    val arcTop = h * 0.14f

                    // Horizon baseline
                    drawLine(
                        color = tokens.accentGold.copy(alpha = 0.35f),
                        start = Offset(w * 0.04f, h * 0.88f),
                        end = Offset(w * 0.96f, h * 0.88f),
                        strokeWidth = 1.5.dp.toPx()
                    )

                    // Dashed/faint full arc
                    drawArc(
                        color = Color.White.copy(alpha = 0.18f),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(arcLeft, arcTop),
                        size = Size(arcWidth, arcHeight),
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Active illuminated arc
                    drawArc(
                        brush = Brush.horizontalGradient(
                            colors = listOf(tokens.accentGold, Color(0xFFFFE58F))
                        ),
                        startAngle = 180f,
                        sweepAngle = 180f * celestialProgress,
                        useCenter = false,
                        topLeft = Offset(arcLeft, arcTop),
                        size = Size(arcWidth, arcHeight),
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Sun or Moon Orb along ellipse
                    val angleRad = Math.toRadians((180.0 + 180.0 * celestialProgress))
                    val cx = arcLeft + arcWidth / 2f + ((arcWidth / 2f) * cos(angleRad)).toFloat()
                    val cy = arcTop + arcHeight / 2f + ((arcHeight / 2f) * sin(angleRad)).toFloat()
                    val orbColor = if (isDay) Color(0xFFFFD54F) else Color(0xFFE2E8F0)
                    drawCircle(
                        color = orbColor.copy(alpha = 0.28f),
                        radius = 16.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(
                        color = orbColor,
                        radius = 8.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(bottom = 18.dp)
                ) {
                    Text(
                        text = phase.arabicLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.accentGold,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = if (showSeconds) readout.formattedHms else readout.formattedHm,
                            fontFamily = clockFont,
                            fontSize = if (showSeconds) 32.sp else 38.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = readout.amPm,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${schedule.nextPrayerName}: ${nextPrayerTime.toArabicIndicDigits()}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "$remainingLabel (${schedule.countdownText.toArabicIndicDigits()})",
                    fontFamily = clockFont,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )
            }
        }
    }
}

@Composable
private fun OctagonalKhatamStarClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    animatedProgress: Float,
    glowPulse: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(224.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val side = size.minDimension * 0.66f
                val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)

                // First square (0 deg) + Second square (45 deg) = 8-pointed Rub el Hizb star
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.26f),
                    topLeft = topLeft,
                    size = Size(side, side),
                    cornerRadius = CornerRadius(14.dp.toPx())
                )
                drawRoundRect(
                    color = tokens.accentGold.copy(alpha = 0.72f * glowPulse),
                    topLeft = topLeft,
                    size = Size(side, side),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx())
                )
                rotate(degrees = 45f, pivot = center) {
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.24f),
                        topLeft = topLeft,
                        size = Size(side, side),
                        cornerRadius = CornerRadius(14.dp.toPx())
                    )
                    drawRoundRect(
                        color = tokens.accentGold.copy(alpha = 0.90f),
                        topLeft = topLeft,
                        size = Size(side, side),
                        cornerRadius = CornerRadius(14.dp.toPx()),
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Inner subtle progress circle
                val ringRadius = size.minDimension * 0.30f
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawArc(
                    color = tokens.accentGold,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${if (showSeconds) readout.formattedHms else readout.formattedHm} ${readout.amPm}",
                    fontFamily = clockFont,
                    fontSize = if (showSeconds) 20.sp else 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "${schedule.nextPrayerName} • ${nextPrayerTime.toArabicIndicDigits()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = schedule.countdownText.toArabicIndicDigits(),
                    fontFamily = clockFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }
    }
}

@Composable
private fun DualRadialGaugeClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    animatedProgress: Float,
    glowPulse: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    val secondsFraction = (readout.second / 60f).coerceIn(0.01f, 1f)
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(218.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.46f
                val innerR = size.minDimension * 0.36f

                // Outer seconds ring
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = outerR,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawArc(
                    color = Color(tokens.palette.accentHex).copy(alpha = 0.90f),
                    startAngle = -90f,
                    sweepAngle = 360f * secondsFraction,
                    useCenter = false,
                    topLeft = Offset(center.x - outerR, center.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                )

                // Inner prayer progress ring
                drawCircle(
                    color = Color.Black.copy(alpha = 0.30f),
                    radius = innerR,
                    center = center,
                    style = Stroke(width = 8.dp.toPx())
                )
                drawArc(
                    color = tokens.accentGold.copy(alpha = 0.95f * glowPulse),
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(center.x - innerR, center.y - innerR),
                    size = Size(innerR * 2f, innerR * 2f),
                    style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = if (showSeconds) readout.formattedHms else readout.formattedHm,
                    fontFamily = clockFont,
                    fontSize = if (showSeconds) 24.sp else 29.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = readout.amPm,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(tokens.palette.accentHex),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${schedule.nextPrayerName} (${nextPrayerTime.toArabicIndicDigits()})",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = schedule.countdownText.toArabicIndicDigits(),
                    fontFamily = clockFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )
            }
        }
    }
}

@Composable
private fun CalligraphyMedallionClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    glowPulse: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        elevation = 12.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp, bottom = 30.dp, start = 16.dp, end = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(222.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseR = size.minDimension * 0.43f
                val lobes = 16
                for (i in 0 until lobes) {
                    val angle = Math.toRadians((i * (360.0 / lobes)))
                    val lobeCenter = Offset(
                        center.x + (baseR * 0.90f * cos(angle)).toFloat(),
                        center.y + (baseR * 0.90f * sin(angle)).toFloat()
                    )
                    drawCircle(
                        color = tokens.accentGold.copy(alpha = 0.22f * glowPulse),
                        radius = baseR * 0.19f,
                        center = lobeCenter,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            tokens.activeCardStart.copy(alpha = 0.55f),
                            tokens.surface.copy(alpha = 0.78f)
                        ),
                        center = center,
                        radius = baseR * 0.88f
                    ),
                    radius = baseR * 0.88f,
                    center = center
                )
                drawCircle(
                    color = tokens.accentGold,
                    radius = baseR * 0.88f,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 34.dp)
            ) {
                Text(
                    text = "الصَّلَاةُ نُورٌ",
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.accentGold,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (showSeconds) readout.formattedHms else readout.formattedHm,
                        fontFamily = clockFont,
                        fontSize = if (showSeconds) 24.sp else 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = readout.amPm,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
                Text(
                    text = "${schedule.nextPrayerName} • ${nextPrayerTime.toArabicIndicDigits()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.86f)
                )
                Text(
                    text = schedule.countdownText.toArabicIndicDigits(),
                    fontFamily = clockFont,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )
            }
        }
    }
}

@Composable
private fun MinimalEdgeTypographyClockCard(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    readout: ClockReadout,
    showSeconds: Boolean,
    clockFont: FontFamily,
    animatedProgress: Float,
    tokens: MiqatVisualTokens,
    onClick: () -> Unit
) {
    Glass3DCard(
        shape = RoundedCornerShape(24.dp),
        elevation = 10.dp,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hero_live_clock_pill")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 18.dp, bottom = 30.dp, start = 18.dp, end = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(5.dp)
                            .height(56.dp)
                            .clip(RoundedCornerShape(50))
                            .background(tokens.accentGold)
                    )
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = readout.formattedHm,
                                fontFamily = clockFont,
                                fontSize = 42.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.padding(bottom = 6.dp)) {
                                if (showSeconds) {
                                    Text(
                                        text = ":${readout.secondStr}",
                                        fontFamily = clockFont,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentGold
                                    )
                                }
                                Text(
                                    text = readout.amPm,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = schedule.nextPrayerName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accentGold
                    )
                    Text(
                        text = nextPrayerTime.toArabicIndicDigits(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Text(
                        text = schedule.countdownText.toArabicIndicDigits(),
                        fontFamily = clockFont,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                color = tokens.accentGold,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
            )
        }
    }
}

private fun formatClockRemainingArabic(totalMinutes: Int): String {
    val hrs = totalMinutes / 60
    val mins = totalMinutes % 60
    return when {
        hrs == 0 -> "${mins.toArabicIndic()} د"
        hrs == 1 && mins == 0 -> "ساعة"
        hrs == 1 -> "ساعة و ${mins.toArabicIndic()} د"
        mins == 0 -> "${hrs.toArabicIndic()} ساعات"
        else -> "${hrs.toArabicIndic()} س ${mins.toArabicIndic()} د"
    }
}
