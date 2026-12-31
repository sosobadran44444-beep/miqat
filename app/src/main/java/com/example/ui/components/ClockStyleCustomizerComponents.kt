package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.UserPreferencesState
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.HomeClockStyle
import com.example.domain.model.PrayerType
import com.example.ui.screens.toArabicIndicDigits
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.theme.toComposeFontFamily
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeClockStylePickerSheet(
    currentStyle: HomeClockStyle,
    currentFont: ClockFontStyle,
    showSeconds: Boolean,
    onSelectStyle: (HomeClockStyle) -> Unit,
    onSelectFont: (ClockFontStyle) -> Unit,
    onToggleShowSeconds: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        contentColor = tokens.onBackground
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "استوديو أشكال الساعة (${HomeClockStyle.entries.size.toArabicIndic()} استايلات)",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.accentGold
                        )
                        Text(
                            text = "اختر شكل الساعة وخط الأرقام المناسب للشاشة الرئيسية والتطبيق",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = tokens.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = tokens.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "إظهار الثواني في الساعة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.onBackground
                            )
                            Text(
                                text = "عدّاد الثواني المباشر أو حركة عقرب الثواني",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = showSeconds,
                            onCheckedChange = onToggleShowSeconds,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1A1305),
                                checkedTrackColor = tokens.accentGold
                            ),
                            modifier = Modifier.testTag("clock_show_seconds_switch")
                        )
                    }
                }
            }

            item {
                Text(
                    text = "خط الأرقام والساعة (${ClockFontStyle.entries.size.toArabicIndic()} خطاً)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ClockFontStyle.entries, key = { it.name }) { fontOption ->
                        val selected = currentFont == fontOption
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) tokens.activeCardStart.copy(alpha = 0.72f) else tokens.surfaceVariant.copy(alpha = 0.42f),
                            border = BorderStroke(
                                if (selected) 1.8.dp else 1.dp,
                                if (selected) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectFont(fontOption) }
                                .testTag("clock_sheet_font_${fontOption.name.lowercase()}")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = fontOption.sampleText,
                                    fontFamily = fontOption.toComposeFontFamily(),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) tokens.accentGold else Color.White
                                )
                                Text(
                                    text = fontOption.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color.White else tokens.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "تصاميم الساعة المتاحة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground
                )
            }

            items(HomeClockStyle.entries, key = { it.name }) { style ->
                val isSelected = currentStyle == style
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) tokens.activeCardStart.copy(alpha = 0.65f) else tokens.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(
                        if (isSelected) 1.8.dp else 1.dp,
                        if (isSelected) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            onSelectStyle(style)
                            onDismiss()
                        }
                        .testTag("home_clock_style_${style.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HomeClockMiniGlyph(
                            style = style,
                            accentColor = tokens.accentGold,
                            isSelected = isSelected
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = style.arabicName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = style.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "مفعل",
                                tint = tokens.accentGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsHomeClockStylesCard(
    prefs: UserPreferencesState,
    onSelectClockStyle: (HomeClockStyle) -> Unit,
    onSelectClockFont: (ClockFontStyle) -> Unit,
    onToggleShowSeconds: (Boolean) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        CompactAppClockStrip(
            clockStyle = prefs.homeClockStyle,
            clockFontStyle = prefs.clockFontStyle,
            timeZoneId = prefs.timeZoneId,
            showSeconds = prefs.showClockSeconds,
            onOpenClockStyles = {
                val all = HomeClockStyle.entries
                val next = all[(prefs.homeClockStyle.ordinal + 1) % all.size]
                onSelectClockStyle(next)
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "إظهار الثواني في الساعة",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = tokens.onBackground
            )
            Switch(
                checked = prefs.showClockSeconds,
                onCheckedChange = onToggleShowSeconds
            )
        }

        Text(
            text = "استايلات الساعة (${HomeClockStyle.entries.size.toArabicIndic()} أشكال)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.onBackground
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            HomeClockStyle.entries.forEach { style ->
                val selected = prefs.homeClockStyle == style
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) tokens.activeCardStart.copy(alpha = 0.65f) else tokens.surfaceVariant.copy(alpha = 0.42f),
                    border = BorderStroke(
                        if (selected) 1.8.dp else 1.dp,
                        if (selected) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectClockStyle(style) }
                        .testTag("settings_clock_style_${style.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HomeClockMiniGlyph(
                            style = style,
                            accentColor = tokens.accentGold,
                            isSelected = selected
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = style.arabicName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (selected || !tokens.isLight) Color.White else tokens.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (selected) "مفعل الآن" else "اضغط للتطبيق",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) tokens.accentGold else tokens.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

        Text(
            text = "خط الساعة (${ClockFontStyle.entries.size.toArabicIndic()} خطاً)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.onBackground
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(ClockFontStyle.entries, key = { it.name }) { fontOption ->
                val selected = prefs.clockFontStyle == fontOption
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) tokens.activeCardStart.copy(alpha = 0.65f) else tokens.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(
                        if (selected) 1.8.dp else 1.dp,
                        if (selected) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectClockFont(fontOption) }
                        .testTag("settings_clock_font_${fontOption.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = fontOption.sampleText,
                            fontFamily = fontOption.toComposeFontFamily(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) tokens.accentGold else Color.White
                        )
                        Text(
                            text = fontOption.arabicName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) Color.White else tokens.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesCalibrationSheet(
    isFromNetwork: Boolean,
    isRefreshing: Boolean,
    methodArabicName: String,
    cityName: String,
    offsets: Map<PrayerType, Int>,
    onRefreshNow: () -> Unit,
    onChangeOffset: (PrayerType, Int) -> Unit,
    onResetAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = tokens.surface,
        contentColor = tokens.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تحديث وضبط مواقيت الصلاة",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = tokens.accentGold
                    )
                    Text(
                        text = "$cityName • $methodArabicName",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "إغلاق")
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = tokens.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isFromNetwork) "المصدر: مواقيت متزامنة بدقة" else "المصدر: الحساب الفلكي المحلي",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                        Text(
                            text = "إعادة المزامنة الآن مع الخادم الفلكي وتحديث المنبهات والودجت",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRefreshNow,
                        enabled = !isRefreshing,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGold,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("sheet_refresh_prayer_times_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isRefreshing) "جاري التحديث…" else "تحديث الآن",
                            fontWeight = FontWeight.Bold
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
                    text = "تعديل الدقائق يدوياً حسب المسجد القريب (±٣٠ د)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground
                )
                if (offsets.values.any { it != 0 }) {
                    TextButton(onClick = onResetAll) {
                        Icon(
                            imageVector = Icons.Rounded.Restore,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تصفير", color = tokens.accentGold, fontWeight = FontWeight.Bold)
                    }
                }
            }

            PrayerType.entries.forEach { prayerType ->
                val currentDelta = offsets[prayerType] ?: 0
                val deltaText = when {
                    currentDelta > 0 -> "+${currentDelta.toArabicIndic()} د"
                    currentDelta < 0 -> "${currentDelta.toArabicIndic()} د"
                    else -> "تلقائي"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tokens.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.12f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = prayerType.arabicName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = { onChangeOffset(prayerType, (currentDelta - 1).coerceIn(-30, 30)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("offset_minus_${prayerType.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "إنقاص دقيقة لصلاة ${prayerType.arabicName}",
                                    tint = tokens.accentGold
                                )
                            }
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (currentDelta == 0) tokens.onSurfaceVariant else tokens.accentGold,
                                modifier = Modifier.width(54.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            IconButton(
                                onClick = { onChangeOffset(prayerType, (currentDelta + 1).coerceIn(-30, 30)) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("offset_plus_${prayerType.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "زيادة دقيقة لصلاة ${prayerType.arabicName}",
                                    tint = tokens.accentGold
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
fun HomeClockMiniGlyph(
    style: HomeClockStyle,
    accentColor: Color,
    isSelected: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) accentColor.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, if (isSelected) accentColor else Color.White.copy(alpha = 0.18f)),
        modifier = Modifier.size(44.dp)
    ) {
        Canvas(modifier = Modifier.padding(6.dp)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension * 0.44f
            when (style) {
                HomeClockStyle.ROYAL_MANDALA_DIAL -> {
                    drawCircle(color = accentColor.copy(alpha = 0.35f), radius = r, center = c, style = Stroke(2.dp.toPx()))
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 240f,
                        useCenter = false,
                        topLeft = Offset(c.x - r, c.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                HomeClockStyle.ANALOG_LUXURY_WATCH -> {
                    drawCircle(color = accentColor, radius = r, center = c, style = Stroke(1.8.dp.toPx()))
                    drawLine(color = Color.White, start = c, end = Offset(c.x, c.y - r * 0.65f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color = accentColor, start = c, end = Offset(c.x + r * 0.55f, c.y), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
                }
                HomeClockStyle.MIHRAB_ARCH_SANCTUARY -> {
                    val p = Path().apply {
                        moveTo(size.width * 0.2f, size.height * 0.9f)
                        lineTo(size.width * 0.2f, size.height * 0.45f)
                        quadraticTo(size.width * 0.5f, size.height * 0.02f, size.width * 0.8f, size.height * 0.45f)
                        lineTo(size.width * 0.8f, size.height * 0.9f)
                    }
                    drawPath(p, color = accentColor, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                HomeClockStyle.NEON_DIGITAL_CHRONO -> {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(size.width * 0.08f, size.height * 0.22f),
                        size = Size(size.width * 0.84f, size.height * 0.56f),
                        cornerRadius = CornerRadius(6.dp.toPx()),
                        style = Stroke(2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF38BDF8), radius = 2.5.dp.toPx(), center = c)
                }
                HomeClockStyle.SPLIT_FLAP_RETRO -> {
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(size.width * 0.08f, size.height * 0.22f),
                        size = Size(size.width * 0.36f, size.height * 0.56f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(1.5.dp.toPx())
                    )
                    drawRoundRect(
                        color = accentColor,
                        topLeft = Offset(size.width * 0.56f, size.height * 0.22f),
                        size = Size(size.width * 0.36f, size.height * 0.56f),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
                HomeClockStyle.SOLAR_HORIZON_ARC -> {
                    drawLine(color = accentColor.copy(alpha = 0.5f), start = Offset(0f, size.height * 0.8f), end = Offset(size.width, size.height * 0.8f), strokeWidth = 1.4.dp.toPx())
                    drawArc(
                        color = accentColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(size.width * 0.1f, size.height * 0.28f),
                        size = Size(size.width * 0.8f, size.height * 1.0f),
                        style = Stroke(2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFFFFD54F), radius = 3.dp.toPx(), center = Offset(size.width * 0.5f, size.height * 0.28f))
                }
                HomeClockStyle.OCTAGONAL_KHATAM_STAR -> {
                    val side = size.minDimension * 0.62f
                    val tl = Offset(c.x - side / 2f, c.y - side / 2f)
                    drawRect(color = accentColor, topLeft = tl, size = Size(side, side), style = Stroke(1.5.dp.toPx()))
                    rotate(45f, c) {
                        drawRect(color = accentColor, topLeft = tl, size = Size(side, side), style = Stroke(1.5.dp.toPx()))
                    }
                }
                HomeClockStyle.DUAL_RADIAL_GAUGE -> {
                    drawCircle(color = Color(0xFF38BDF8), radius = r, center = c, style = Stroke(1.6.dp.toPx()))
                    drawCircle(color = accentColor, radius = r * 0.64f, center = c, style = Stroke(2.2.dp.toPx()))
                }
                HomeClockStyle.CALLIGRAPHY_MEDALLION -> {
                    for (i in 0 until 8) {
                        val a = Math.toRadians(i * 45.0)
                        drawCircle(
                            color = accentColor.copy(alpha = 0.7f),
                            radius = r * 0.26f,
                            center = Offset(c.x + (r * 0.8f * cos(a)).toFloat(), c.y + (r * 0.8f * sin(a)).toFloat()),
                            style = Stroke(1.dp.toPx())
                        )
                    }
                    drawCircle(color = accentColor, radius = r * 0.7f, center = c, style = Stroke(1.8.dp.toPx()))
                }
                HomeClockStyle.MINIMAL_EDGE_TYPOGRAPHY -> {
                    drawLine(color = accentColor, start = Offset(size.width * 0.2f, size.height * 0.2f), end = Offset(size.width * 0.2f, size.height * 0.8f), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color = Color.White, start = Offset(size.width * 0.36f, size.height * 0.4f), end = Offset(size.width * 0.86f, size.height * 0.4f), strokeWidth = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(color = accentColor.copy(alpha = 0.6f), start = Offset(size.width * 0.36f, size.height * 0.66f), end = Offset(size.width * 0.7f, size.height * 0.66f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                }
            }
        }
    }
}
