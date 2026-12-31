package com.example.ui.screens

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface as AndroidSurface
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.UserPreferencesState
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.ui.components.Glass3DCard
import com.example.ui.components.Glass3DIconOrb
import com.example.ui.components.Glass3DPill
import com.example.ui.components.TwilightMosqueSkyline
import com.example.ui.components.toArabicIndic
import com.example.ui.theme.LocalMiqatTokens
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private fun shortestSignedAngleDelta(fromDeg: Float, toDeg: Float): Float {
    var diff = (toDeg - fromDeg) % 360f
    if (diff > 180f) diff -= 360f
    if (diff < -180f) diff += 360f
    return diff
}

private fun smoothCircularAngle(previousDeg: Float, targetDeg: Float, alpha: Float): Float {
    val delta = shortestSignedAngleDelta(previousDeg, targetDeg)
    return ((previousDeg + delta * alpha) % 360f + 360f) % 360f
}

@Composable
fun QiblaScreen(
    preferences: UserPreferencesState,
    onRequestGps: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val tokens = LocalMiqatTokens.current

    val qiblaBearing = remember(preferences.latitude, preferences.longitude) {
        PrayerTimesCalculator.calculateQiblaBearing(preferences.latitude, preferences.longitude)
    }
    val distanceKm = remember(preferences.latitude, preferences.longitude) {
        PrayerTimesCalculator.calculateDistanceToKaabaKm(preferences.latitude, preferences.longitude)
    }
    val cardinalDirection = remember(qiblaBearing) {
        arabicCardinalDirection(qiblaBearing)
    }
    val magneticDeclination = remember(preferences.latitude, preferences.longitude) {
        runCatching {
            GeomagneticField(
                preferences.latitude.toFloat(),
                preferences.longitude.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        }.getOrDefault(0f)
    }

    var smoothedTrueAzimuth by remember { mutableFloatStateOf(0f) }
    var hasFirstReading by remember { mutableStateOf(false) }
    var pitchDeg by remember { mutableFloatStateOf(0f) }
    var rollDeg by remember { mutableFloatStateOf(0f) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var hasCompassSensor by remember { mutableStateOf(false) }
    var showCalibrationGuide by remember { mutableStateOf(false) }

    DisposableEffect(context, magneticDeclination) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        val accelSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magnetSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        hasCompassSensor = rotationSensor != null || (accelSensor != null && magnetSensor != null)

        val gravity = FloatArray(3)
        val geomagnetic = FloatArray(3)
        val rotationMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val inclinationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var hasGravity = false
        var hasMagnet = false

        @Suppress("DEPRECATION")
        fun displayRotation(): Int {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            return wm?.defaultDisplay?.rotation ?: AndroidSurface.ROTATION_0
        }

        fun updateFromMatrix(rawMatrix: FloatArray) {
            when (displayRotation()) {
                AndroidSurface.ROTATION_90 -> SensorManager.remapCoordinateSystem(
                    rawMatrix,
                    SensorManager.AXIS_Y,
                    SensorManager.AXIS_MINUS_X,
                    remappedMatrix
                )
                AndroidSurface.ROTATION_180 -> SensorManager.remapCoordinateSystem(
                    rawMatrix,
                    SensorManager.AXIS_MINUS_X,
                    SensorManager.AXIS_MINUS_Y,
                    remappedMatrix
                )
                AndroidSurface.ROTATION_270 -> SensorManager.remapCoordinateSystem(
                    rawMatrix,
                    SensorManager.AXIS_MINUS_Y,
                    SensorManager.AXIS_X,
                    remappedMatrix
                )
                else -> System.arraycopy(rawMatrix, 0, remappedMatrix, 0, 9)
            }

            SensorManager.getOrientation(remappedMatrix, orientation)
            val magneticAzimuth = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
            val trueAzimuth = ((magneticAzimuth + magneticDeclination) % 360f + 360f) % 360f
            val nextPitch = Math.toDegrees(orientation[1].toDouble()).toFloat().coerceIn(-90f, 90f)
            val nextRoll = Math.toDegrees(orientation[2].toDouble()).toFloat().coerceIn(-90f, 90f)

            if (!hasFirstReading) {
                smoothedTrueAzimuth = trueAzimuth
                pitchDeg = nextPitch
                rollDeg = nextRoll
                hasFirstReading = true
            } else {
                smoothedTrueAzimuth = smoothCircularAngle(smoothedTrueAzimuth, trueAzimuth, alpha = 0.22f)
                pitchDeg += (nextPitch - pitchDeg) * 0.22f
                rollDeg += (nextRoll - rollDeg) * 0.22f
            }
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                when (event.sensor.type) {
                    Sensor.TYPE_ROTATION_VECTOR,
                    Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR -> {
                        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                        updateFromMatrix(rotationMatrix)
                    }
                    Sensor.TYPE_ACCELEROMETER -> {
                        if (!hasGravity) {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                        } else {
                            for (i in 0..2) {
                                gravity[i] = gravity[i] + 0.16f * (event.values[i] - gravity[i])
                            }
                        }
                    }
                    Sensor.TYPE_MAGNETIC_FIELD -> {
                        if (!hasMagnet) {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasMagnet = true
                        } else {
                            for (i in 0..2) {
                                geomagnetic[i] = geomagnetic[i] + 0.16f * (event.values[i] - geomagnetic[i])
                            }
                        }
                    }
                }
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR &&
                    event.sensor.type != Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR &&
                    hasGravity &&
                    hasMagnet
                ) {
                    if (SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)) {
                        updateFromMatrix(rotationMatrix)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD ||
                    sensor?.type == Sensor.TYPE_ROTATION_VECTOR ||
                    sensor?.type == Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR
                ) {
                    sensorAccuracy = accuracy
                }
            }
        }

        if (sensorManager != null && hasCompassSensor) {
            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_GAME)
                sensorManager.registerListener(listener, magnetSensor, SensorManager.SENSOR_DELAY_GAME)
            }
        }

        onDispose {
            sensorManager?.unregisterListener(listener)
        }
    }

    // Continuous unwrapped angle state prevents 359° -> 0° spin-back glitch
    var continuousNeedleTarget by remember { mutableFloatStateOf(qiblaBearing.toFloat()) }
    var continuousDialTarget by remember { mutableFloatStateOf(0f) }

    val desiredNeedle = if (hasCompassSensor) {
        ((qiblaBearing.toFloat() - smoothedTrueAzimuth) % 360f + 360f) % 360f
    } else {
        qiblaBearing.toFloat()
    }
    val desiredDial = if (hasCompassSensor) {
        ((-smoothedTrueAzimuth) % 360f + 360f) % 360f
    } else {
        0f
    }

    LaunchedEffect(desiredNeedle) {
        continuousNeedleTarget += shortestSignedAngleDelta(continuousNeedleTarget, desiredNeedle)
    }
    LaunchedEffect(desiredDial) {
        continuousDialTarget += shortestSignedAngleDelta(continuousDialTarget, desiredDial)
    }

    val animatedNeedleAngle by animateFloatAsState(
        targetValue = continuousNeedleTarget,
        animationSpec = tween(durationMillis = 120, easing = LinearOutSlowInEasing),
        label = "qibla_needle_angle"
    )
    val animatedDialAngle by animateFloatAsState(
        targetValue = continuousDialTarget,
        animationSpec = tween(durationMillis = 120, easing = LinearOutSlowInEasing),
        label = "qibla_dial_angle"
    )

    val signedOffsetDeg = remember(desiredNeedle, hasCompassSensor) {
        if (!hasCompassSensor) 0f
        else if (desiredNeedle > 180f) desiredNeedle - 360f else desiredNeedle
    }
    val isAligned = hasCompassSensor && abs(signedOffsetDeg) <= 4.5f
    val totalTiltDeg = remember(pitchDeg, rollDeg) { hypot(pitchDeg.toDouble(), rollDeg.toDouble()).toFloat() }
    val isPhoneLevel = !hasCompassSensor || totalTiltDeg <= 14f

    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        wasAligned = isAligned
    }

    val needsCalibration = hasCompassSensor && (
        sensorAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
            sensorAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
        )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        TwilightMosqueSkyline(
            topColor = tokens.background.copy(alpha = 0.35f),
            midColor = tokens.surface.copy(alpha = 0.55f),
            bottomColor = Color.Transparent,
            goldColor = tokens.accentGold,
            silhouetteColor = if (tokens.isLight) Color(0xFF1A1638).copy(alpha = 0.2f) else Color(0xFF0A081C).copy(alpha = 0.72f),
            showHorizonGlow = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
        )

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 112.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Glass3DIconOrb(size = 42.dp, shape = CircleShape) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = tokens.accentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "بوصلة القبلة الدقيقة",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground
                )
                Glass3DIconOrb(
                    size = 42.dp,
                    shape = CircleShape,
                    onClick = { showCalibrationGuide = !showCalibrationGuide },
                    modifier = Modifier.testTag("qibla_calibration_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription = "معايرة البوصلة",
                        tint = if (needsCalibration) Color(0xFFF59E0B) else tokens.accentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // Accuracy + Calibration Status Row
            if (hasCompassSensor) {
                val (accLabel, accColor) = when (sensorAccuracy) {
                    SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> "دقة الحساس: عالية ✓" to Color(0xFF34D399)
                    SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> "دقة الحساس: متوسطة" to tokens.accentGold
                    else -> "تحتاج معايرة (حرّك الهاتف بشكل ∞)" to Color(0xFFF59E0B)
                }
                Glass3DPill(
                    isHighlighted = needsCalibration,
                    onClick = { showCalibrationGuide = !showCalibrationGuide },
                    modifier = Modifier.testTag("qibla_calibration_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (needsCalibration) Icons.Rounded.ScreenRotation else Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = accColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = accLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = tokens.onBackground
                        )
                    }
                }
            }

            AnimatedVisibility(visible = showCalibrationGuide || needsCalibration) {
                Glass3DCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ScreenRotation,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = "للحصول على أدق قراءة: ضع الهاتف أفقياً بعيداً عن المعادن، أو لوّح به في الهواء بشكل رقم ٨ بالإنجليزية عدة مرات.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(id = R.string.qibla_direction),
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${qiblaBearing.roundToInt().toArabicIndic()}°",
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.accentGold,
                    modifier = Modifier.testTag("qibla_bearing_text")
                )
                Text(
                    text = "$cardinalDirection • انحراف الشمال الحقيقي ${abs(magneticDeclination).roundToInt().toArabicIndic()}°",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.onBackground
                )
            }

            RoyalKaabaCompassDial(
                needleDegrees = animatedNeedleAngle,
                dialRotationDegrees = animatedDialAngle,
                isAligned = isAligned,
                pitchDeg = pitchDeg,
                rollDeg = rollDeg,
                isPhoneLevel = isPhoneLevel,
                showSpiritBubble = hasCompassSensor,
                goldColor = tokens.accentGold,
                surfaceColor = if (tokens.isLight) Color(0xFF1F1A42) else tokens.surface,
                surfaceVariantColor = if (tokens.isLight) Color(0xFF2B2459) else tokens.surfaceVariant,
                modifier = Modifier.testTag("qibla_compass_dial")
            )

            // Live Turn Direction / Alignment Feedback Card
            if (hasCompassSensor) {
                val guidanceTitle: String
                val guidanceIcon = when {
                    isAligned -> {
                        guidanceTitle = "أنت متجه الآن نحو القبلة المشرفة تماماً"
                        Icons.Rounded.CheckCircle
                    }
                    signedOffsetDeg > 0f -> {
                        guidanceTitle = "أدِر الهاتف يميناً بمقدار ${abs(signedOffsetDeg).roundToInt().toArabicIndic()}° نحو الكعبة"
                        Icons.AutoMirrored.Rounded.RotateRight
                    }
                    else -> {
                        guidanceTitle = "أدِر الهاتف يساراً بمقدار ${abs(signedOffsetDeg).roundToInt().toArabicIndic()}° نحو الكعبة"
                        Icons.AutoMirrored.Rounded.RotateLeft
                    }
                }
                Glass3DCard(
                    shape = RoundedCornerShape(18.dp),
                    isHighlighted = isAligned,
                    elevation = if (isAligned) 12.dp else 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = guidanceIcon,
                                contentDescription = null,
                                tint = if (isAligned) Color(0xFF34D399) else tokens.accentGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = guidanceTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (isAligned) Color.White else tokens.onBackground,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (!isPhoneLevel) {
                            Text(
                                text = "اجعل الهاتف مستوياً أفقياً لتوسيط فقاعة الاستواء داخل البوصلة",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentGold
                            )
                        }
                    }
                }
            }

            // Bottom Location & Distance 3D Glass Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Glass3DCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = tokens.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${preferences.cityName}، ${preferences.countryName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.onBackground
                            )
                        }
                        Text(
                            text = "${distanceKm.toArabicIndic()} كم",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold
                        )
                    }
                }

                Glass3DIconOrb(
                    size = 50.dp,
                    shape = RoundedCornerShape(18.dp),
                    onClick = onRequestGps,
                    modifier = Modifier.testTag("qibla_gps_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = "تحديد الموقع بالـ GPS",
                        tint = tokens.accentGold,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (!hasCompassSensor) {
                Glass3DCard(
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = tokens.accentGold
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.compass_sensor_unavailable),
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoyalKaabaCompassDial(
    needleDegrees: Float,
    dialRotationDegrees: Float,
    isAligned: Boolean,
    pitchDeg: Float,
    rollDeg: Float,
    isPhoneLevel: Boolean,
    showSpiritBubble: Boolean,
    goldColor: Color,
    surfaceColor: Color,
    surfaceVariantColor: Color,
    modifier: Modifier = Modifier
) {
    val cardinalPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }
    val degPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
    }
    val alignmentGreen = Color(0xFF34D399)
    val activeAccent = if (isAligned) alignmentGreen else goldColor

    Box(
        modifier = modifier
            .fillMaxWidth(0.86f)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 10.dp.toPx()

            // Outer ambient halo + 3D bottom drop shadow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.50f), Color.Transparent),
                    center = Offset(center.x, center.y + 8.dp.toPx()),
                    radius = radius * 1.06f
                ),
                radius = radius * 1.06f,
                center = Offset(center.x, center.y + 8.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = if (isAligned) 0.42f else 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = radius * 1.12f
                ),
                radius = radius * 1.12f,
                center = center
            )

            // Translucent 3D crystal glass compass face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        surfaceVariantColor.copy(alpha = 0.56f),
                        surfaceColor.copy(alpha = 0.42f),
                        Color.Black.copy(alpha = 0.46f)
                    ),
                    center = Offset(center.x - radius * 0.2f, center.y - radius * 0.2f),
                    radius = radius * 1.1f
                ),
                radius = radius,
                center = center
            )

            // Upper-left 3D glass dome specular glare arc
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent
                    )
                ),
                topLeft = Offset(center.x - radius * 0.72f, center.y - radius * 0.88f),
                size = Size(radius * 1.44f, radius * 0.68f)
            )

            // Fixed Top Heading Notch (Phone Forward Index)
            val topNotch = Path().apply {
                moveTo(center.x, center.y - radius - 2.dp.toPx())
                lineTo(center.x - 7.dp.toPx(), center.y - radius - 12.dp.toPx())
                lineTo(center.x + 7.dp.toPx(), center.y - radius - 12.dp.toPx())
                close()
            }
            drawPath(topNotch, color = activeAccent)

            // 3D beveled metallic bezel rings
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.82f),
                        activeAccent,
                        activeAccent.copy(alpha = 0.40f)
                    ),
                    start = Offset(center.x - radius, center.y - radius),
                    end = Offset(center.x + radius, center.y + radius)
                ),
                radius = radius,
                center = center,
                style = Stroke(width = if (isAligned) 4.4.dp.toPx() else 3.dp.toPx())
            )
            drawCircle(
                color = activeAccent.copy(alpha = 0.55f),
                radius = radius * 0.94f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = activeAccent.copy(alpha = 0.30f),
                radius = radius * 0.68f,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Rotating dial ticks & cardinal letters (True North aligned)
            rotate(degrees = dialRotationDegrees, pivot = center) {
                for (deg in 0 until 360 step 5) {
                    val rad = Math.toRadians((deg - 90).toDouble())
                    val isCardinal = deg % 90 == 0
                    val isMajor = deg % 30 == 0
                    val innerR = when {
                        isCardinal -> radius * 0.80f
                        isMajor -> radius * 0.84f
                        else -> radius * 0.89f
                    }
                    val outerR = radius * 0.93f
                    val start = Offset(
                        center.x + (innerR * cos(rad)).toFloat(),
                        center.y + (innerR * sin(rad)).toFloat()
                    )
                    val end = Offset(
                        center.x + (outerR * cos(rad)).toFloat(),
                        center.y + (outerR * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = when {
                            deg == 0 -> goldColor
                            isMajor -> Color.White.copy(alpha = 0.88f)
                            else -> Color.White.copy(alpha = 0.36f)
                        },
                        start = start,
                        end = end,
                        strokeWidth = if (isCardinal) 2.6.dp.toPx() else if (isMajor) 1.6.dp.toPx() else 0.9.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Draw Cardinal labels (ش/N, ق/E, ج/S, غ/W) + degree numbers inside bezel
                drawIntoCanvas { canvas ->
                    cardinalPaint.textSize = 15.dp.toPx()
                    degPaint.textSize = 10.dp.toPx()
                    degPaint.color = Color.White.copy(alpha = 0.76f).toArgb()

                    val labels = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
                    val textR = radius * 0.71f
                    labels.forEach { (deg, ch) ->
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val x = center.x + (textR * cos(rad)).toFloat()
                        val y = center.y + (textR * sin(rad)).toFloat() + 5.dp.toPx()
                        cardinalPaint.color = if (deg == 0) goldColor.toArgb() else Color.White.toArgb()
                        canvas.nativeCanvas.drawText(ch, x, y, cardinalPaint)
                    }
                    listOf(30, 60, 120, 150, 210, 240, 300, 330).forEach { deg ->
                        val rad = Math.toRadians((deg - 90).toDouble())
                        val numR = radius * 0.74f
                        val x = center.x + (numR * cos(rad)).toFloat()
                        val y = center.y + (numR * sin(rad)).toFloat() + 3.5.dp.toPx()
                        canvas.nativeCanvas.drawText(deg.toString(), x, y, degPaint)
                    }
                }
            }

            // Spirit-Level Reticle & Bubble (indicates how flat the phone is held)
            if (showSpiritBubble) {
                val bubbleCenter = Offset(center.x, center.y + radius * 0.44f)
                val reticleR = radius * 0.12f
                drawCircle(
                    color = Color.Black.copy(alpha = 0.38f),
                    radius = reticleR,
                    center = bubbleCenter
                )
                drawCircle(
                    color = (if (isPhoneLevel) alignmentGreen else goldColor).copy(alpha = 0.55f),
                    radius = reticleR,
                    center = bubbleCenter,
                    style = Stroke(width = 1.dp.toPx())
                )
                val dx = (rollDeg / 45f).coerceIn(-0.85f, 0.85f) * reticleR * 0.75f
                val dy = (-pitchDeg / 45f).coerceIn(-0.85f, 0.85f) * reticleR * 0.75f
                drawCircle(
                    color = if (isPhoneLevel) alignmentGreen else Color(0xFFF59E0B),
                    radius = 4.2.dp.toPx(),
                    center = Offset(bubbleCenter.x + dx, bubbleCenter.y + dy)
                )
            }

            // Golden 3D Beveled Qibla Needle with glowing tip beacon
            rotate(degrees = needleDegrees, pivot = center) {
                val tipY = center.y - radius * 0.79f
                val tailY = center.y + radius * 0.54f
                val halfW = 11.dp.toPx()

                val rightHalf = Path().apply {
                    moveTo(center.x, tipY)
                    lineTo(center.x + halfW, center.y)
                    lineTo(center.x, center.y)
                    close()
                }
                val leftHalf = Path().apply {
                    moveTo(center.x, tipY)
                    lineTo(center.x - halfW, center.y)
                    lineTo(center.x, center.y)
                    close()
                }
                val tailPath = Path().apply {
                    moveTo(center.x, tailY)
                    lineTo(center.x + halfW * 0.65f, center.y)
                    lineTo(center.x - halfW * 0.65f, center.y)
                    close()
                }
                drawPath(rightHalf, color = activeAccent)
                drawPath(leftHalf, color = Color.White.copy(alpha = 0.88f))
                drawPath(leftHalf, color = activeAccent.copy(alpha = 0.68f))
                drawPath(tailPath, color = activeAccent.copy(alpha = 0.36f))

                // Glowing beacon dot at tip of Qibla needle
                drawCircle(
                    color = activeAccent.copy(alpha = 0.35f),
                    radius = 10.dp.toPx(),
                    center = Offset(center.x, tipY)
                )
                drawCircle(
                    color = if (isAligned) alignmentGreen else Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(center.x, tipY)
                )
            }

            // Translucent glowing 3D crystal platform beneath Kaaba
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(surfaceVariantColor.copy(alpha = 0.82f), surfaceColor.copy(alpha = 0.68f)),
                    center = center,
                    radius = radius * 0.28f
                ),
                radius = radius * 0.28f,
                center = center
            )
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.68f), activeAccent)
                ),
                radius = radius * 0.28f,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )

            // Isometric 3D Faceted Kaaba Cube in center
            val topApex = Offset(center.x, center.y - radius * 0.23f)
            val midCenter = Offset(center.x, center.y - radius * 0.09f)
            val leftTop = Offset(center.x - radius * 0.16f, center.y - radius * 0.16f)
            val rightTop = Offset(center.x + radius * 0.16f, center.y - radius * 0.16f)
            val leftBottom = Offset(center.x - radius * 0.16f, center.y + radius * 0.13f)
            val midBottom = Offset(center.x, center.y + radius * 0.21f)
            val rightBottom = Offset(center.x + radius * 0.16f, center.y + radius * 0.13f)

            val roofPath = Path().apply {
                moveTo(topApex.x, topApex.y)
                lineTo(rightTop.x, rightTop.y)
                lineTo(midCenter.x, midCenter.y)
                lineTo(leftTop.x, leftTop.y)
                close()
            }
            val leftWallPath = Path().apply {
                moveTo(leftTop.x, leftTop.y)
                lineTo(midCenter.x, midCenter.y)
                lineTo(midBottom.x, midBottom.y)
                lineTo(leftBottom.x, leftBottom.y)
                close()
            }
            val rightWallPath = Path().apply {
                moveTo(midCenter.x, midCenter.y)
                lineTo(rightTop.x, rightTop.y)
                lineTo(rightBottom.x, rightBottom.y)
                lineTo(midBottom.x, midBottom.y)
                close()
            }

            drawPath(roofPath, color = Color(0xFF282638))
            drawPath(leftWallPath, color = Color(0xFF151320))
            drawPath(rightWallPath, color = Color(0xFF0A0910))

            // 3D Kiswah Hizam golden bands across left & right faces
            val bandTop = 0.22f
            val bandBot = 0.36f
            fun lerpPt(a: Offset, b: Offset, t: Float) =
                Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

            val hizamLeft = Path().apply {
                val p1 = lerpPt(leftTop, leftBottom, bandTop)
                val p2 = lerpPt(midCenter, midBottom, bandTop)
                val p3 = lerpPt(midCenter, midBottom, bandBot)
                val p4 = lerpPt(leftTop, leftBottom, bandBot)
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
            }
            val hizamRight = Path().apply {
                val p1 = lerpPt(midCenter, midBottom, bandTop)
                val p2 = lerpPt(rightTop, rightBottom, bandTop)
                val p3 = lerpPt(rightTop, rightBottom, bandBot)
                val p4 = lerpPt(midCenter, midBottom, bandBot)
                moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
            }
            drawPath(hizamLeft, color = goldColor)
            drawPath(hizamRight, color = goldColor.copy(alpha = 0.80f))

            // Golden Kaaba door on right perspective face
            val doorPath = Path().apply {
                val tl = Offset(
                    lerpPt(midCenter, rightTop, 0.34f).x,
                    lerpPt(midCenter, rightTop, 0.34f).y + radius * 0.13f
                )
                val tr = Offset(
                    lerpPt(midCenter, rightTop, 0.62f).x,
                    lerpPt(midCenter, rightTop, 0.62f).y + radius * 0.13f
                )
                val br = Offset(tr.x, tr.y + radius * 0.12f)
                val bl = Offset(tl.x, tl.y + radius * 0.12f)
                moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
            }
            drawPath(doorPath, color = goldColor)

            // Crisp 3D edge outlines on Kaaba cube
            drawPath(roofPath, color = activeAccent.copy(alpha = 0.88f), style = Stroke(width = 1.2.dp.toPx()))
            drawPath(leftWallPath, color = activeAccent.copy(alpha = 0.72f), style = Stroke(width = 1.2.dp.toPx()))
            drawPath(rightWallPath, color = activeAccent.copy(alpha = 0.58f), style = Stroke(width = 1.2.dp.toPx()))
        }
    }
}

private fun arabicCardinalDirection(degrees: Double): String {
    val norm = ((degrees % 360.0) + 360.0) % 360.0
    return when {
        norm < 22.5 || norm >= 337.5 -> "شمال"
        norm < 67.5 -> "شمال شرق"
        norm < 112.5 -> "شرق"
        norm < 157.5 -> "جنوب شرق"
        norm < 202.5 -> "جنوب"
        norm < 247.5 -> "جنوب غرب"
        norm < 292.5 -> "غرب"
        else -> "شمال غرب"
    }
}
