package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HomeScreenLayoutStyle
import com.example.domain.model.PrayerTimeItem
import com.example.domain.model.PrayerType
import com.example.ui.screens.toArabicIndicDigits
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.theme.toComposeFontFamily

@Composable
fun HomeLayoutQuickSelectorStrip(
    currentStyle: HomeScreenLayoutStyle,
    currentClockStyle: com.example.domain.model.HomeClockStyle,
    onOpenSheet: () -> Unit,
    onOpenClockSheet: () -> Unit,
    onCycleStyle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Glass3DPill(
            isHighlighted = false,
            onClick = onOpenSheet,
            modifier = Modifier
                .weight(1f)
                .testTag("home_layout_switcher_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = layoutStyleIcon(currentStyle),
                    contentDescription = "تغيير شكل الشاشة الرئيسية",
                    tint = tokens.accentGold,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = currentStyle.arabicName,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Glass3DPill(
            isHighlighted = true,
            onClick = onOpenClockSheet,
            modifier = Modifier
                .weight(1f)
                .testTag("home_clock_switcher_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = "اختيار شكل الساعة",
                    tint = tokens.accentGold,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "الساعة: ${currentClockStyle.arabicName}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Glass3DPill(
            isHighlighted = false,
            onClick = onCycleStyle,
            modifier = Modifier.testTag("home_layout_cycle_button")
        ) {
            Text(
                text = "تبديل",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.accentGold,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeLayoutStylePickerSheet(
    currentStyle: HomeScreenLayoutStyle,
    onSelectStyle: (HomeScreenLayoutStyle) -> Unit,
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
            Text(
                text = "اختر شكل الشاشة الرئيسية",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = tokens.accentGold
            )
            Text(
                text = "صُممت عدة أشكال مرنة لتناسب مختلف الأذواق وأحجام الخطوط وسهولة الاستخدام",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.onSurfaceVariant
            )

            HomeScreenLayoutStyle.entries.forEach { style ->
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
                        .testTag("home_layout_option_${style.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Glass3DIconOrb(
                            size = 42.dp,
                            shape = RoundedCornerShape(12.dp),
                            isHighlighted = isSelected
                        ) {
                            Icon(
                                imageVector = layoutStyleIcon(style),
                                contentDescription = null,
                                tint = if (isSelected) Color(0xFF1A1305) else tokens.accentGold,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = style.arabicName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = style.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f)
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

@Composable
fun CompactGridHeroAndPrayersSection(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    clockFontStyle: ClockFontStyle,
    allPrayers: List<PrayerTimeItem>,
    onClickHero: () -> Unit,
    onToggleReminder: (PrayerType) -> Unit,
    onCustomizePrayer: (PrayerType) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val clockFont = remember(clockFontStyle) { clockFontStyle.toComposeFontFamily() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact Horizontal Next-Prayer Banner
        Glass3DCard(
            shape = RoundedCornerShape(22.dp),
            isHighlighted = true,
            elevation = 10.dp,
            onClick = onClickHero,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hero_live_clock_pill")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "الصلاة القادمة",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = schedule.nextPrayerName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = nextPrayerTime.toArabicIndicDigits(),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White.copy(alpha = 0.86f)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = schedule.countdownText.toArabicIndicDigits(),
                            fontFamily = clockFont,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.accentGold
                        )
                        Text(
                            text = "الوقت المتبقي",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { schedule.intervalProgress.coerceIn(0.05f, 0.98f) },
                    color = tokens.accentGold,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }

        // 2-Column Compact Grid for all 6 Prayer Times
        allPrayers.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { item ->
                    val isSunrise = item.type == PrayerType.SUNRISE
                    val isNext = item.isNext
                    val isAlarmOn = item.alertConfig.isPrayerAlarmActive()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isNext) tokens.activeCardStart.copy(alpha = 0.75f) else tokens.surface.copy(alpha = 0.65f),
                        border = BorderStroke(
                            if (isNext) 1.6.dp else 0.9.dp,
                            if (isNext) tokens.accentGold else Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(enabled = !isSunrise) { onCustomizePrayer(item.type) }
                            .testTag("prayer_card_${item.type.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = compactPrayerIcon(item.type),
                                        contentDescription = null,
                                        tint = if (isNext) Color(0xFFFFE082) else tokens.accentGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = item.type.arabicName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                if (!isSunrise) {
                                    IconButton(
                                        onClick = { onToggleReminder(item.type) },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .testTag("reminder_toggle_${item.type.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = if (isAlarmOn) Icons.Outlined.Notifications else Icons.Rounded.NotificationsOff,
                                            contentDescription = "تبديل تنبيه ${item.type.arabicName}",
                                            tint = if (isAlarmOn) tokens.accentGold else Color.White.copy(alpha = 0.42f),
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = item.formattedTime.toArabicIndicDigits(),
                                fontFamily = clockFont,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isNext) Color(0xFFFFF5D6) else Color.White
                            )
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun TimelineLargeCardsSection(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    clockFontStyle: ClockFontStyle,
    prayers: List<PrayerTimeItem>,
    onClickHero: () -> Unit,
    onToggleReminder: (PrayerType) -> Unit,
    onCustomizePrayer: (PrayerType) -> Unit,
    onOpenQuran: () -> Unit,
    onOpenAdhkar: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val clockFont = remember(clockFontStyle) { clockFontStyle.toComposeFontFamily() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Bold Accessible Hero Card
        Glass3DCard(
            shape = RoundedCornerShape(24.dp),
            isHighlighted = true,
            elevation = 12.dp,
            onClick = onClickHero,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hero_live_clock_pill")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                tokens.activeCardStart.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "الصلاة القادمة: ${schedule.nextPrayerName}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.accentGold
                )
                Text(
                    text = schedule.countdownText.toArabicIndicDigits(),
                    fontFamily = clockFont,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Text(
                    text = "موعد الأذان: ${nextPrayerTime.toArabicIndicDigits()}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { schedule.intervalProgress.coerceIn(0.05f, 0.98f) },
                    color = tokens.accentGold,
                    trackColor = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }

        // Large-Font Accessible Prayer Cards
        prayers.forEach { item ->
            val isNext = item.isNext
            val isAlarmOn = item.alertConfig.isPrayerAlarmActive()
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isNext) tokens.activeCardStart.copy(alpha = 0.80f) else tokens.surface.copy(alpha = 0.70f),
                border = BorderStroke(
                    if (isNext) 2.dp else 1.dp,
                    if (isNext) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onCustomizePrayer(item.type) }
                    .testTag("prayer_card_${item.type.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Glass3DIconOrb(size = 42.dp, isHighlighted = isNext) {
                            Icon(
                                imageVector = compactPrayerIcon(item.type),
                                contentDescription = null,
                                tint = if (isNext) Color(0xFF1A1305) else tokens.accentGold,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = item.type.arabicName,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isAlarmOn) item.alertConfig.alertMode.shortLabel else "التنبيه مكتوم",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isNext) tokens.accentGold else Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = item.formattedTime.toArabicIndicDigits(),
                            fontFamily = clockFont,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isNext) tokens.accentGold else Color.White
                        )
                        Switch(
                            checked = isAlarmOn,
                            onCheckedChange = { onToggleReminder(item.type) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color(0xFF1A1305),
                                checkedTrackColor = tokens.accentGold
                            ),
                            modifier = Modifier.testTag("reminder_toggle_${item.type.name.lowercase()}")
                        )
                    }
                }
            }
        }

        // Large Quick Worship Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Glass3DCard(
                shape = RoundedCornerShape(18.dp),
                isHighlighted = true,
                onClick = onOpenQuran,
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcut_quran_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = tokens.accentGold
                    )
                    Text(
                        text = "المصحف الشريف",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
            Glass3DCard(
                shape = RoundedCornerShape(18.dp),
                onClick = onOpenAdhkar,
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcut_adhkar_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = tokens.accentGold
                    )
                    Text(
                        text = "الأذكار والصلاة على النبي",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun MinimalZenHomeSection(
    schedule: DailyPrayerSchedule,
    nextPrayerTime: String,
    clockFontStyle: ClockFontStyle,
    prayers: List<PrayerTimeItem>,
    onClickHero: () -> Unit,
    onToggleReminder: (PrayerType) -> Unit,
    onCustomizePrayer: (PrayerType) -> Unit,
    onOpenQuran: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenProphetStories: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val clockFont = remember(clockFontStyle) { clockFontStyle.toComposeFontFamily() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Serene Distraction-Free Typographic Countdown
        Glass3DCard(
            shape = RoundedCornerShape(26.dp),
            onClick = onClickHero,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hero_live_clock_pill")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "وَأَقِمِ الصَّلَاةَ لِذِكْرِي",
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.accentGold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${schedule.nextPrayerName} • ${nextPrayerTime.toArabicIndicDigits()}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = schedule.countdownText.toArabicIndicDigits(),
                    fontFamily = clockFont,
                    fontSize = 38.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = tokens.accentGold
                )
            }
        }

        // Unified Calm Prayer Table Card
        Glass3DCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                prayers.forEachIndexed { idx, item ->
                    val isNext = item.isNext
                    val isAlarmOn = item.alertConfig.isPrayerAlarmActive()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isNext) tokens.accentGold.copy(alpha = 0.14f) else Color.Transparent
                            )
                            .clickable { onCustomizePrayer(item.type) }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                            .testTag("prayer_card_${item.type.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = compactPrayerIcon(item.type),
                                contentDescription = null,
                                tint = if (isNext) tokens.accentGold else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = item.type.arabicName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.Medium,
                                color = if (isNext) tokens.accentGold else Color.White
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = item.formattedTime.toArabicIndicDigits(),
                                fontFamily = clockFont,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isNext) tokens.accentGold else Color.White.copy(alpha = 0.9f)
                            )
                            IconButton(
                                onClick = { onToggleReminder(item.type) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("reminder_toggle_${item.type.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = if (isAlarmOn) Icons.Outlined.Notifications else Icons.Rounded.NotificationsOff,
                                    contentDescription = "تنبيه ${item.type.arabicName}",
                                    tint = if (isAlarmOn) tokens.accentGold else Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    if (idx < prayers.lastIndex) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                    }
                }
            }
        }

        // Calm Essential Worship Shortcuts (2x2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZenShortcutTile(
                title = "المصحف الكامل",
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                onClick = onOpenQuran,
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcut_quran_card")
            )
            ZenShortcutTile(
                title = "اتجاه القبلة",
                icon = Icons.Rounded.Explore,
                onClick = onOpenQibla,
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcut_qibla_card")
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ZenShortcutTile(
                title = "الأذكار والصلاة على النبي",
                icon = Icons.Rounded.Favorite,
                onClick = onOpenAdhkar,
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcut_adhkar_card")
            )
            ZenShortcutTile(
                title = "قصص الأنبياء",
                icon = Icons.Rounded.AutoStories,
                onClick = onOpenProphetStories,
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcut_prophet_stories_card")
            )
        }
    }
}

@Composable
private fun ZenShortcutTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(18.dp),
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tokens.accentGold,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun layoutStyleIcon(style: HomeScreenLayoutStyle): ImageVector = when (style) {
    HomeScreenLayoutStyle.ROYAL_DIAL -> Icons.AutoMirrored.Rounded.ViewQuilt
    HomeScreenLayoutStyle.COMPACT_GRID -> Icons.Rounded.GridView
    HomeScreenLayoutStyle.TIMELINE_CARDS -> Icons.Rounded.ViewAgenda
    HomeScreenLayoutStyle.MINIMAL_ZEN -> Icons.Rounded.Spa
}

private fun compactPrayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.FAJR -> Icons.Rounded.Bedtime
    PrayerType.SUNRISE -> Icons.Rounded.WbTwilight
    PrayerType.DHUHR -> Icons.Rounded.WbSunny
    PrayerType.ASR -> Icons.Rounded.WbSunny
    PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISHA -> Icons.Rounded.NightsStay
}
