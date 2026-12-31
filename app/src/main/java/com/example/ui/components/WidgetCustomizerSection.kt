package com.example.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.preferences.UserPreferencesState
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.PrayerType
import com.example.domain.model.WidgetClockShape
import com.example.domain.model.WidgetClockSize
import com.example.domain.model.WidgetThemeStyle
import com.example.domain.prayer.HijriDateHelper
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.ui.theme.toComposeFontFamily
import com.example.widget.MiqatWidgetProvider
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetCustomizerCard(
    prefs: UserPreferencesState,
    onThemeSelected: (WidgetThemeStyle) -> Unit,
    onClockShapeSelected: (WidgetClockShape) -> Unit,
    onClockFontSelected: (ClockFontStyle) -> Unit,
    onClockSizeSelected: (WidgetClockSize) -> Unit,
    onUse24HourChanged: (Boolean) -> Unit,
    onShowCityChanged: (Boolean) -> Unit,
    onShowHijriChanged: (Boolean) -> Unit,
    onShowGregorianChanged: (Boolean) -> Unit,
    onShowPrayerStripChanged: (Boolean) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        WidgetLivePreview(prefs = prefs)

        Button(
            onClick = {
                val manager = AppWidgetManager.getInstance(context)
                val provider = ComponentName(context, MiqatWidgetProvider::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
                    val requested = manager.requestPinAppWidget(provider, null, null)
                    if (requested) {
                        onShowMessage("أكّد إضافة التطبيق المصغر إلى الشاشة الرئيسية")
                    } else {
                        onShowMessage("يمكنك إضافته عبر الضغط المطوّل على الشاشة الرئيسية -> التطبيقات المصغرة")
                    }
                } else {
                    onShowMessage("أضف تطبيق شوامل الامان المصغر بالضغط المطوّل على الشاشة الرئيسية -> Widgets")
                }
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pin_widget_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(id = R.string.add_widget_button))
        }

        Text(
            text = "شكل الساعة في الشاشة الرئيسية",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WidgetClockShape.entries.forEach { shapeOption ->
                FilterChip(
                    selected = prefs.widgetClockShape == shapeOption,
                    onClick = { onClockShapeSelected(shapeOption) },
                    label = { Text(shapeOption.arabicName) },
                    modifier = Modifier.testTag("widget_clock_shape_${shapeOption.name.lowercase()}")
                )
            }
        }

        Text(
            text = "خط الساعة (${ClockFontStyle.entries.size.toArabicIndic()} خطاً)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ClockFontStyle.entries.forEach { fontOption ->
                val selected = prefs.clockFontStyle == fontOption
                Glass3DCard(
                    shape = RoundedCornerShape(14.dp),
                    isHighlighted = selected,
                    elevation = if (selected) 8.dp else 3.dp,
                    onClick = { onClockFontSelected(fontOption) },
                    modifier = Modifier.testTag("clock_font_${fontOption.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = fontOption.sampleText,
                            fontFamily = fontOption.toComposeFontFamily(),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = fontOption.arabicName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Text(
            text = "ألوان التطبيق المصغر (٨ ألوان)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WidgetThemeStyle.entries.forEach { style ->
                val selected = prefs.widgetTheme == style
                Glass3DCard(
                    shape = RoundedCornerShape(14.dp),
                    isHighlighted = selected,
                    elevation = if (selected) 8.dp else 3.dp,
                    onClick = { onThemeSelected(style) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Color(style.previewColorHex))
                                .border(1.dp, MaterialTheme.colorScheme.secondary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = if (style == WidgetThemeStyle.PARCHMENT) Color(0xFF141E1C) else Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                        Text(
                            text = style.arabicName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (prefs.widgetClockShape != WidgetClockShape.ANALOG_CLASSIC) {
            Text(
                text = "حجم الساعة",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WidgetClockSize.entries.forEach { size ->
                    FilterChip(
                        selected = prefs.widgetClockSize == size,
                        onClick = { onClockSizeSelected(size) },
                        label = { Text(size.arabicName) }
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        if (prefs.widgetClockShape != WidgetClockShape.ANALOG_CLASSIC) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "نظام التوقيت",
                    style = MaterialTheme.typography.bodyMedium
                )
                Glass3DPill(isHighlighted = true) {
                    Text(
                        text = "١٢ ساعة (ص / م)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
        WidgetToggleRow("إظهار اسم المدينة", prefs.widgetShowCity, onShowCityChanged)
        WidgetToggleRow("إظهار التاريخ الهجري", prefs.widgetShowHijriDate, onShowHijriChanged)
        WidgetToggleRow("إظهار التاريخ الميلادي", prefs.widgetShowGregorianDate, onShowGregorianChanged)
        WidgetToggleRow("إظهار شريط مواقيت الصلاة", prefs.widgetShowPrayerStrip, onShowPrayerStripChanged)
    }
}

@Composable
private fun WidgetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun WidgetLivePreview(prefs: UserPreferencesState) {
    val tz = remember(prefs.timeZoneId) { TimeZone.getTimeZone(prefs.timeZoneId) }
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(prefs.timeZoneId) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }
    val cal = remember(tz, nowMillis) {
        Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    }
    val hijri = remember(cal.get(Calendar.DAY_OF_YEAR)) { HijriDateHelper.formatHijriArabic(cal) }
    val gregorian = remember(cal.get(Calendar.DAY_OF_YEAR)) { HijriDateHelper.formatGregorianArabic(cal) }
    val times = remember(prefs.latitude, prefs.longitude, prefs.calculationMethod, prefs.asrMethod, prefs.prayerTimeOffsets) {
        PrayerTimesCalculator.applyOffsets(
            baseMinutes = PrayerTimesCalculator.calculateTimesMinutes(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1,
                day = cal.get(Calendar.DAY_OF_MONTH),
                latitude = prefs.latitude,
                longitude = prefs.longitude,
                timeZoneId = prefs.timeZoneId,
                method = prefs.calculationMethod,
                asrMethod = prefs.asrMethod
            ),
            offsets = prefs.prayerTimeOffsets
        )
    }
    val nowMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    val ordered = listOf(PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA)
    val nextPrayer = ordered.firstOrNull { (times[it] ?: 0) > nowMins } ?: PrayerType.FAJR

    val bgBrush: Brush
    val primaryColor: Color
    val secondaryColor: Color
    val accentColor: Color
    val borderColor: Color

    when (prefs.widgetTheme) {
        WidgetThemeStyle.ROYAL_INDIGO -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF2B2459), Color(0xFF13102B)))
            primaryColor = Color.White
            secondaryColor = Color(0xCCDFD8F5)
            accentColor = Color(0xFFE8B954)
            borderColor = Color(0x80E8B954)
        }
        WidgetThemeStyle.EMERALD -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF0B463F), Color(0xFF05211D)))
            primaryColor = Color.White
            secondaryColor = Color(0xCCF5EFE2)
            accentColor = Color(0xFFE5BC6E)
            borderColor = Color(0x66C69749)
        }
        WidgetThemeStyle.SAPPHIRE -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF1C3059), Color(0xFF0A1429)))
            primaryColor = Color.White
            secondaryColor = Color(0xCCD3E4FA)
            accentColor = Color(0xFFE6BA58)
            borderColor = Color(0x80E6BA58)
        }
        WidgetThemeStyle.PLUM -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF3E2459), Color(0xFF1D0E2B)))
            primaryColor = Color.White
            secondaryColor = Color(0xCCEAD8FA)
            accentColor = Color(0xFFF0B87A)
            borderColor = Color(0x80F0B87A)
        }
        WidgetThemeStyle.BRONZE -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF452B1D), Color(0xFF1F120B)))
            primaryColor = Color.White
            secondaryColor = Color(0xCCF5E0CC)
            accentColor = Color(0xFFF4BD58)
            borderColor = Color(0x80F4BD58)
        }
        WidgetThemeStyle.TURQUOISE -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFF184450), Color(0xFF082026)))
            primaryColor = Color.White
            secondaryColor = Color(0xCCCEEEF0)
            accentColor = Color(0xFFE8C472)
            borderColor = Color(0x80E8C472)
        }
        WidgetThemeStyle.PARCHMENT -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xFFFFFDF9), Color(0xFFEFE8DA)))
            primaryColor = Color(0xFF141E1C)
            secondaryColor = Color(0xFF4F5E59)
            accentColor = Color(0xFF0B463F)
            borderColor = Color(0x80C69749)
        }
        WidgetThemeStyle.MIDNIGHT -> {
            bgBrush = Brush.linearGradient(listOf(Color(0xE6081211), Color(0xF00F1D1B)))
            primaryColor = Color.White
            secondaryColor = Color(0xBFFFFFFF)
            accentColor = Color(0xFF4BC4B2)
            borderColor = Color(0x594BC4B2)
        }
    }

    val hour24 = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val second = cal.get(Calendar.SECOND)
    val hourStr = String.format(Locale.US, "%02d", PrayerTimesCalculator.to12Hour(hour24))
    val minuteStr = String.format(Locale.US, "%02d", minute)
    val amPmStr = if (hour24 < 12) "ص" else "م"
    val clockFontFamily = remember(prefs.clockFontStyle) { prefs.clockFontStyle.toComposeFontFamily() }

    val pulseTransition = rememberInfiniteTransition(label = "widget_preview_pulse")
    val colonAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "widget_colon_alpha"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 10.dp,
        border = BorderStroke(
            1.4.dp,
            Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.70f), borderColor)
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgBrush)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (prefs.widgetShowCity) {
                        Text(
                            text = prefs.cityName,
                            style = MaterialTheme.typography.labelLarge,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    if (prefs.widgetShowHijriDate) {
                        Text(
                            text = hijri,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedContent(
                        targetState = Pair(prefs.widgetClockShape, prefs.clockFontStyle),
                        transitionSpec = { fadeIn(tween(220)).togetherWith(fadeOut(tween(180))) },
                        label = "widget_clock_shape_anim"
                    ) { (shape, _) ->
                        when (shape) {
                            WidgetClockShape.ANALOG_CLASSIC -> {
                                AnalogClockPreview(
                                    hour24 = hour24,
                                    minute = minute,
                                    second = second,
                                    accentColor = accentColor,
                                    handColor = primaryColor
                                )
                            }
                            WidgetClockShape.ARCH_DIGITAL -> {
                                Surface(
                                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 10.dp, bottomEnd = 10.dp),
                                    color = Color.Black.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f))
                                ) {
                                    DigitalClockPreviewRow(
                                        hourStr = hourStr,
                                        minuteStr = minuteStr,
                                        colonAlpha = colonAlpha,
                                        amPmStr = amPmStr,
                                        use24Hour = false,
                                        spSize = prefs.widgetClockSize.spValue,
                                        fontFamily = clockFontFamily,
                                        primaryColor = primaryColor,
                                        accentColor = accentColor,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            WidgetClockShape.CIRCULAR_DIAL -> {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.22f),
                                    border = BorderStroke(1.3.dp, accentColor.copy(alpha = 0.8f))
                                ) {
                                    DigitalClockPreviewRow(
                                        hourStr = hourStr,
                                        minuteStr = minuteStr,
                                        colonAlpha = colonAlpha,
                                        amPmStr = amPmStr,
                                        use24Hour = false,
                                        spSize = (prefs.widgetClockSize.spValue - 4f).coerceAtLeast(20f),
                                        fontFamily = clockFontFamily,
                                        primaryColor = primaryColor,
                                        accentColor = accentColor,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                                    )
                                }
                            }
                            WidgetClockShape.OCTAGON_STAR -> {
                                Surface(
                                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 4.dp, bottomStart = 4.dp, bottomEnd = 18.dp),
                                    color = Color.Black.copy(alpha = 0.28f),
                                    border = BorderStroke(1.3.dp, accentColor.copy(alpha = 0.8f))
                                ) {
                                    DigitalClockPreviewRow(
                                        hourStr = hourStr,
                                        minuteStr = minuteStr,
                                        colonAlpha = colonAlpha,
                                        amPmStr = amPmStr,
                                        use24Hour = false,
                                        spSize = prefs.widgetClockSize.spValue,
                                        fontFamily = clockFontFamily,
                                        primaryColor = primaryColor,
                                        accentColor = accentColor,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            WidgetClockShape.SPLIT_CARD -> {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF0E1320).copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                                ) {
                                    DigitalClockPreviewRow(
                                        hourStr = hourStr,
                                        minuteStr = minuteStr,
                                        colonAlpha = colonAlpha,
                                        amPmStr = amPmStr,
                                        use24Hour = false,
                                        spSize = prefs.widgetClockSize.spValue,
                                        fontFamily = clockFontFamily,
                                        primaryColor = primaryColor,
                                        accentColor = accentColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            WidgetClockShape.NEON_RING -> {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color(0xFF040C18).copy(alpha = 0.85f),
                                    border = BorderStroke(1.8.dp, Color(0xFF38BDF8))
                                ) {
                                    DigitalClockPreviewRow(
                                        hourStr = hourStr,
                                        minuteStr = minuteStr,
                                        colonAlpha = colonAlpha,
                                        amPmStr = amPmStr,
                                        use24Hour = false,
                                        spSize = prefs.widgetClockSize.spValue,
                                        fontFamily = clockFontFamily,
                                        primaryColor = primaryColor,
                                        accentColor = Color(0xFF38BDF8),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            WidgetClockShape.MINIMAL_BOLD -> {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f))
                                ) {
                                    DigitalClockPreviewRow(
                                        hourStr = hourStr,
                                        minuteStr = minuteStr,
                                        colonAlpha = colonAlpha,
                                        amPmStr = amPmStr,
                                        use24Hour = false,
                                        spSize = prefs.widgetClockSize.spValue,
                                        fontFamily = clockFontFamily,
                                        primaryColor = primaryColor,
                                        accentColor = accentColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            WidgetClockShape.DIGITAL_CLASSIC -> {
                                DigitalClockPreviewRow(
                                    hourStr = hourStr,
                                    minuteStr = minuteStr,
                                    colonAlpha = colonAlpha,
                                    amPmStr = amPmStr,
                                    use24Hour = false,
                                    spSize = prefs.widgetClockSize.spValue,
                                    fontFamily = clockFontFamily,
                                    primaryColor = primaryColor,
                                    accentColor = accentColor
                                )
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        if (prefs.widgetShowGregorianDate) {
                            Text(
                                text = gregorian,
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = accentColor.copy(alpha = 0.2f),
                            border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.55f))
                        ) {
                            val nextTime = PrayerTimesCalculator.formatMinutesArabic12h(times[nextPrayer] ?: 0)
                            Text(
                                text = "القادمة: ${nextPrayer.arabicName} $nextTime",
                                style = MaterialTheme.typography.labelSmall,
                                color = primaryColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (prefs.widgetShowPrayerStrip) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ordered.forEach { p ->
                            val isNext = p == nextPrayer
                            val mins = times[p] ?: 0
                            val h = mins / 60
                            val m = mins % 60
                            val tStr = PrayerTimesCalculator.formatCompact12h(h, m)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = p.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isNext) accentColor else secondaryColor
                                )
                                Text(
                                    text = tStr,
                                    fontFamily = clockFontFamily,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isNext) accentColor else primaryColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DigitalClockPreviewRow(
    hourStr: String,
    minuteStr: String,
    colonAlpha: Float,
    amPmStr: String,
    use24Hour: Boolean,
    spSize: Float,
    fontFamily: androidx.compose.ui.text.font.FontFamily,
    primaryColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(verticalAlignment = Alignment.Bottom, modifier = modifier) {
        Text(
            text = hourStr,
            fontFamily = fontFamily,
            fontSize = spSize.sp,
            fontWeight = FontWeight.Bold,
            color = primaryColor
        )
        Text(
            text = ":",
            fontFamily = fontFamily,
            fontSize = spSize.sp,
            fontWeight = FontWeight.Bold,
            color = primaryColor.copy(alpha = colonAlpha)
        )
        Text(
            text = minuteStr,
            fontFamily = fontFamily,
            fontSize = spSize.sp,
            fontWeight = FontWeight.Bold,
            color = primaryColor
        )
        if (!use24Hour) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = amPmStr,
                style = MaterialTheme.typography.labelMedium,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun AnalogClockPreview(
    hour24: Int,
    minute: Int,
    second: Int,
    accentColor: Color,
    handColor: Color
) {
    Canvas(modifier = Modifier.size(72.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension / 2f - 2.dp.toPx()

        drawCircle(color = Color.Black.copy(alpha = 0.22f), radius = r, center = c)
        drawCircle(color = accentColor, radius = r, center = c, style = Stroke(width = 1.8.dp.toPx()))

        for (i in 0 until 12) {
            val rad = Math.toRadians((i * 30 - 90).toDouble())
            val startR = r * 0.80f
            val endR = r * 0.92f
            drawLine(
                color = accentColor,
                start = Offset(c.x + (startR * cos(rad)).toFloat(), c.y + (startR * sin(rad)).toFloat()),
                end = Offset(c.x + (endR * cos(rad)).toFloat(), c.y + (endR * sin(rad)).toFloat()),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val hourAngle = Math.toRadians((((hour24 % 12) + minute / 60.0) * 30.0) - 90.0)
        val minAngle = Math.toRadians((minute * 6.0) - 90.0)
        val secAngle = Math.toRadians((second * 6.0) - 90.0)

        drawLine(
            color = handColor,
            start = c,
            end = Offset(c.x + (r * 0.50f * cos(hourAngle)).toFloat(), c.y + (r * 0.50f * sin(hourAngle)).toFloat()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = accentColor,
            start = c,
            end = Offset(c.x + (r * 0.72f * cos(minAngle)).toFloat(), c.y + (r * 0.72f * sin(minAngle)).toFloat()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFF7A59),
            start = c,
            end = Offset(c.x + (r * 0.80f * cos(secAngle)).toFloat(), c.y + (r * 0.80f * sin(secAngle)).toFloat()),
            strokeWidth = 1.1.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = accentColor, radius = 3.dp.toPx(), center = c)
    }
}
