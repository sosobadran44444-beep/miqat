package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OfflineBolt
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.alarm.MiqatNotificationHelper
import com.example.data.preferences.UserPreferencesState
import com.example.domain.model.ClockFontStyle
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.HomeScreenLayoutStyle
import com.example.domain.model.NearbyMosqueInfo
import com.example.domain.model.PrayerAlertMode
import com.example.domain.model.PrayerTimeItem
import com.example.domain.model.PrayerType
import com.example.domain.model.WeatherInfo
import com.example.domain.prayer.PrayerTimesCalculator
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.CompactAppClockStrip
import com.example.ui.components.CompactGridHeroAndPrayersSection
import com.example.ui.components.Glass3DCard
import com.example.ui.components.Glass3DIconOrb
import com.example.ui.components.Glass3DPill
import com.example.ui.components.HomeClockStylePickerSheet
import com.example.ui.components.HomeLayoutQuickSelectorStrip
import com.example.ui.components.HomeLayoutStylePickerSheet
import com.example.ui.components.MinimalZenHomeSection
import com.example.ui.components.NotificationPermissionReadinessBanner
import com.example.ui.components.PrayerAlertCustomizerDialog
import com.example.ui.components.PrayerTimesCalibrationSheet
import com.example.ui.components.StyledHomeHeroClock
import com.example.ui.components.TimelineLargeCardsSection
import com.example.ui.components.toArabicIndic
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.theme.toComposeFontFamily
import com.example.ui.viewmodel.PrayerUiState
import com.example.ui.viewmodel.PrayerViewModel

fun String.toArabicIndicDigits(): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return map { ch ->
        if (ch in '0'..'9') arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerTimesScreen(
    viewModel: PrayerViewModel,
    onOpenQibla: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenAdhkar: () -> Unit = {},
    onOpenProphetStories: () -> Unit = {},
    onOpenWidgetSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val weatherState by viewModel.weatherState.collectAsStateWithLifecycle()
    val isRefreshingWeather by viewModel.isRefreshingWeather.collectAsStateWithLifecycle()
    val isRefreshingPrayerTimes by viewModel.isRefreshingPrayerTimes.collectAsStateWithLifecycle()
    val nearbyMosques by viewModel.nearbyMosques.collectAsStateWithLifecycle()
    val isLoadingMosques by viewModel.isLoadingMosques.collectAsStateWithLifecycle()
    val statusMsg by viewModel.locationStatusMessage.collectAsStateWithLifecycle()
    val isAdhanPlaying by viewModel.isAdhanPlaying.collectAsStateWithLifecycle()
    val activeVoiceName by viewModel.activeAdhanVoiceName.collectAsStateWithLifecycle()

    var showCityDialog by remember { mutableStateOf(false) }
    var showMosquesSheet by remember { mutableStateOf(false) }
    var showLayoutPickerSheet by remember { mutableStateOf(false) }
    var showClockPickerSheet by remember { mutableStateOf(false) }
    var showPrayerCalibrationSheet by remember { mutableStateOf(false) }
    var editingPrayer by remember { mutableStateOf<PrayerType?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onShowMessage("جاري تحديد منطقتك بالـ GPS…")
            viewModel.refreshLocationFromGps()
        } else {
            onShowMessage("تم رفض إذن الموقع؛ يمكنك اختيار المنطقة يدوياً")
        }
    }

    val requestGpsPermissions: () -> Unit = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            onShowMessage("لن تظهر تنبيهات الأذان دون السماح بالإشعارات")
        }
    }

    LaunchedEffect(statusMsg) {
        val msg = statusMsg ?: return@LaunchedEffect
        onShowMessage(msg)
        viewModel.clearStatusMessage()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        when (val state = uiState) {
            PrayerUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = LocalMiqatTokens.current.accentGold)
                }
            }

            is PrayerUiState.Ready -> {
                val schedule = state.schedule
                if (showCityDialog) {
                    CityPickerDialog(
                        cities = viewModel.availableCities,
                        selectedCityName = schedule.cityName,
                        onCitySelected = viewModel::selectCity,
                        onUseGpsClicked = requestGpsPermissions,
                        onDismiss = { showCityDialog = false }
                    )
                }

                editingPrayer?.let { targetPrayer ->
                    PrayerAlertCustomizerDialog(
                        prayerType = targetPrayer,
                        currentConfig = prefs.alertConfigFor(targetPrayer),
                        defaultPreAdhanMinutes = prefs.defaultPreAdhanMinutes,
                        onSave = { updated ->
                            if (updated.isPrayerAlarmActive() &&
                                !MiqatNotificationHelper.hasNotificationPermission(context) &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.updatePrayerAlertConfig(targetPrayer, updated)
                        },
                        onDismiss = { editingPrayer = null }
                    )
                }

                if (showMosquesSheet) {
                    NearbyMosquesModalSheet(
                        schedule = schedule,
                        mosques = nearbyMosques,
                        isLoading = isLoadingMosques,
                        offlineOnly = prefs.offlineOnlyMode,
                        onRefresh = viewModel::refreshNearbyMosques,
                        onDismiss = { showMosquesSheet = false }
                    )
                }

                if (showLayoutPickerSheet) {
                    HomeLayoutStylePickerSheet(
                        currentStyle = prefs.homeLayoutStyle,
                        onSelectStyle = { style ->
                            viewModel.setHomeLayoutStyle(style)
                            onShowMessage("تم التبديل إلى: ${style.arabicName}")
                        },
                        onDismiss = { showLayoutPickerSheet = false }
                    )
                }

                if (showClockPickerSheet) {
                    HomeClockStylePickerSheet(
                        currentStyle = prefs.homeClockStyle,
                        currentFont = prefs.clockFontStyle,
                        showSeconds = prefs.showClockSeconds,
                        onSelectStyle = { clockStyle ->
                            viewModel.setHomeClockStyle(clockStyle)
                            onShowMessage("تم تفعيل شكل الساعة: ${clockStyle.arabicName}")
                        },
                        onSelectFont = { font ->
                            viewModel.setClockFontStyle(font)
                            onShowMessage("تم تغيير خط الساعة إلى: ${font.arabicName}")
                        },
                        onToggleShowSeconds = viewModel::setShowClockSeconds,
                        onDismiss = { showClockPickerSheet = false }
                    )
                }

                if (showPrayerCalibrationSheet) {
                    PrayerTimesCalibrationSheet(
                        isFromNetwork = schedule.isFromNetwork,
                        isRefreshing = isRefreshingPrayerTimes,
                        methodArabicName = prefs.calculationMethod.arabicName,
                        cityName = schedule.cityName,
                        offsets = prefs.prayerTimeOffsets,
                        onRefreshNow = viewModel::refreshPrayerTimes,
                        onChangeOffset = viewModel::setPrayerTimeOffset,
                        onResetAll = viewModel::resetAllPrayerOffsets,
                        onDismiss = { showPrayerCalibrationSheet = false }
                    )
                }

                PrayerScheduleContent(
                    schedule = schedule,
                    prefs = prefs,
                    weather = weatherState,
                    isRefreshingWeather = isRefreshingWeather,
                    isRefreshingPrayerTimes = isRefreshingPrayerTimes,
                    nearestMosque = nearbyMosques.firstOrNull(),
                    isLoadingMosques = isLoadingMosques,
                    onRefreshWeather = viewModel::refreshWeather,
                    onRefreshPrayerTimes = viewModel::refreshPrayerTimes,
                    onOpenPrayerCalibration = { showPrayerCalibrationSheet = true },
                    isAdhanPlaying = isAdhanPlaying,
                    activeVoiceName = activeVoiceName,
                    onCityClick = { showCityDialog = true },
                    onGpsClick = requestGpsPermissions,
                    onOpenNearestMosques = {
                        if (nearbyMosques.isEmpty() && !prefs.offlineOnlyMode) {
                            viewModel.refreshNearbyMosques()
                        }
                        showMosquesSheet = true
                    },
                    onOpenLayoutPicker = { showLayoutPickerSheet = true },
                    onOpenClockPicker = { showClockPickerSheet = true },
                    onCycleLayoutStyle = {
                        val all = HomeScreenLayoutStyle.entries
                        val next = all[(prefs.homeLayoutStyle.ordinal + 1) % all.size]
                        viewModel.setHomeLayoutStyle(next)
                        onShowMessage("تم التبديل إلى: ${next.arabicName}")
                    },
                    onToggleReminder = { prayerType ->
                        if (!MiqatNotificationHelper.hasNotificationPermission(context) &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.toggleReminder(prayerType)
                    },
                    onCustomizePrayer = { prayerType -> editingPrayer = prayerType },
                    onTestAdhan = {
                        if (!MiqatNotificationHelper.hasNotificationPermission(context) &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.testAdhanNow()
                    },
                    onStopAdhan = viewModel::stopAdhanNow,
                    onOpenQibla = onOpenQibla,
                    onOpenQuran = onOpenQuran,
                    onOpenAdhkar = onOpenAdhkar,
                    onOpenProphetStories = onOpenProphetStories,
                    onOpenWidgetSettings = onOpenWidgetSettings,
                    onShowMessage = onShowMessage
                )
            }
        }
    }
}

@Composable
private fun PrayerScheduleContent(
    schedule: DailyPrayerSchedule,
    prefs: UserPreferencesState,
    weather: WeatherInfo?,
    isRefreshingWeather: Boolean,
    isRefreshingPrayerTimes: Boolean,
    nearestMosque: NearbyMosqueInfo?,
    isLoadingMosques: Boolean,
    onRefreshWeather: () -> Unit,
    onRefreshPrayerTimes: () -> Unit,
    onOpenPrayerCalibration: () -> Unit,
    isAdhanPlaying: Boolean,
    activeVoiceName: String?,
    onCityClick: () -> Unit,
    onGpsClick: () -> Unit,
    onOpenNearestMosques: () -> Unit,
    onOpenLayoutPicker: () -> Unit,
    onOpenClockPicker: () -> Unit,
    onCycleLayoutStyle: () -> Unit,
    onToggleReminder: (PrayerType) -> Unit,
    onCustomizePrayer: (PrayerType) -> Unit,
    onTestAdhan: () -> Unit,
    onStopAdhan: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenQuran: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenProphetStories: () -> Unit,
    onOpenWidgetSettings: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val qiblaBearing = remember(schedule.latitude, schedule.longitude) {
        PrayerTimesCalculator.calculateQiblaBearing(schedule.latitude, schedule.longitude)
    }
    val qiblaAngle = qiblaBearing.toInt()
    val qiblaCardinal = remember(qiblaBearing) {
        PrayerTimesCalculator.formatQiblaCardinalArabic(qiblaBearing)
    }
    val mainFivePrayers = remember(schedule.prayers) {
        schedule.prayers.filter { it.type != PrayerType.SUNRISE }
    }
    val sunriseItem = remember(schedule.prayers) {
        schedule.prayers.firstOrNull { it.type == PrayerType.SUNRISE }
    }
    val nextPrayerFormattedTime = remember(schedule) {
        schedule.prayers.firstOrNull { it.isNext }?.formattedTime
            ?: schedule.prayers.firstOrNull()?.formattedTime.orEmpty()
    }

    LazyColumn(
        modifier = Modifier
            .widthIn(max = 640.dp)
            .fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Top Bar matching the mockup: Bell orb (start), Location + Chevron (center), Settings sliders orb (end)
        item {
            SanctuaryTopHeaderBar(
                schedule = schedule,
                isAdhanPlaying = isAdhanPlaying,
                onCityClick = onCityClick,
                onBellClick = {
                    if (isAdhanPlaying) {
                        onStopAdhan()
                    } else {
                        onTestAdhan()
                        onShowMessage("جاري تشغيل تجربة الأذان بصوت الشيخ…")
                    }
                },
                onSettingsClick = onOpenWidgetSettings
            )
        }

        item {
            HomeLayoutQuickSelectorStrip(
                currentStyle = prefs.homeLayoutStyle,
                currentClockStyle = prefs.homeClockStyle,
                onOpenSheet = onOpenLayoutPicker,
                onOpenClockSheet = onOpenClockPicker,
                onCycleStyle = onCycleLayoutStyle
            )
        }

        // Active Adhan Banner when ringing
        item {
            AnimatedVisibility(visible = isAdhanPlaying) {
                Glass3DCard(
                    shape = RoundedCornerShape(18.dp),
                    isHighlighted = true,
                    elevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Glass3DIconOrb(size = 36.dp, isHighlighted = true) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = Color(0xFF1A1204),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "بعد إذنك سيب اللي في إيدك وقوم صلّي ♥",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (!activeVoiceName.isNullOrBlank()) {
                                    Text(
                                        text = activeVoiceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f)
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = onStopAdhan,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentGold,
                                contentColor = Color(0xFF1A1204)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إيقاف", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        when (prefs.homeLayoutStyle) {
            HomeScreenLayoutStyle.ROYAL_DIAL -> {
                item {
                    StyledHomeHeroClock(
                        style = prefs.homeClockStyle,
                        schedule = schedule,
                        nextPrayerTime = nextPrayerFormattedTime,
                        timeZoneId = prefs.timeZoneId,
                        clockFontStyle = prefs.clockFontStyle,
                        showSeconds = prefs.showClockSeconds,
                        onClickClock = onOpenClockPicker
                    )
                }

                items(mainFivePrayers, key = { it.type.name }) { item ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        SanctuaryPrayerRowCard(
                            item = item,
                            clockFontStyle = prefs.clockFontStyle,
                            onToggleReminder = { onToggleReminder(item.type) },
                            onCustomizePrayer = { onCustomizePrayer(item.type) }
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NearestMosqueBentoCard(
                            nearestMosque = nearestMosque,
                            isLoading = isLoadingMosques,
                            offlineOnly = prefs.offlineOnlyMode,
                            onClick = onOpenNearestMosques,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_nearest_mosque_card")
                        )

                        QiblaBearingBentoCard(
                            angleDeg = qiblaAngle,
                            cardinalDirection = qiblaCardinal,
                            onClick = onOpenQibla,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_qibla_card")
                        )
                    }
                }
            }

            HomeScreenLayoutStyle.COMPACT_GRID -> {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        CompactAppClockStrip(
                            clockStyle = prefs.homeClockStyle,
                            clockFontStyle = prefs.clockFontStyle,
                            timeZoneId = prefs.timeZoneId,
                            showSeconds = prefs.showClockSeconds,
                            onOpenClockStyles = onOpenClockPicker
                        )
                    }
                }

                item {
                    CompactGridHeroAndPrayersSection(
                        schedule = schedule,
                        nextPrayerTime = nextPrayerFormattedTime,
                        clockFontStyle = prefs.clockFontStyle,
                        allPrayers = schedule.prayers,
                        onClickHero = onOpenClockPicker,
                        onToggleReminder = onToggleReminder,
                        onCustomizePrayer = onCustomizePrayer
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NearestMosqueBentoCard(
                            nearestMosque = nearestMosque,
                            isLoading = isLoadingMosques,
                            offlineOnly = prefs.offlineOnlyMode,
                            onClick = onOpenNearestMosques,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_nearest_mosque_card")
                        )

                        QiblaBearingBentoCard(
                            angleDeg = qiblaAngle,
                            cardinalDirection = qiblaCardinal,
                            onClick = onOpenQibla,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_qibla_card")
                        )
                    }
                }
            }

            HomeScreenLayoutStyle.TIMELINE_CARDS -> {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        CompactAppClockStrip(
                            clockStyle = prefs.homeClockStyle,
                            clockFontStyle = prefs.clockFontStyle,
                            timeZoneId = prefs.timeZoneId,
                            showSeconds = prefs.showClockSeconds,
                            onOpenClockStyles = onOpenClockPicker
                        )
                    }
                }

                item {
                    TimelineLargeCardsSection(
                        schedule = schedule,
                        nextPrayerTime = nextPrayerFormattedTime,
                        clockFontStyle = prefs.clockFontStyle,
                        prayers = mainFivePrayers,
                        onClickHero = onOpenClockPicker,
                        onToggleReminder = onToggleReminder,
                        onCustomizePrayer = onCustomizePrayer,
                        onOpenQuran = onOpenQuran,
                        onOpenAdhkar = onOpenAdhkar
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NearestMosqueBentoCard(
                            nearestMosque = nearestMosque,
                            isLoading = isLoadingMosques,
                            offlineOnly = prefs.offlineOnlyMode,
                            onClick = onOpenNearestMosques,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_nearest_mosque_card")
                        )

                        QiblaBearingBentoCard(
                            angleDeg = qiblaAngle,
                            cardinalDirection = qiblaCardinal,
                            onClick = onOpenQibla,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("shortcut_qibla_card")
                        )
                    }
                }
            }

            HomeScreenLayoutStyle.MINIMAL_ZEN -> {
                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        CompactAppClockStrip(
                            clockStyle = prefs.homeClockStyle,
                            clockFontStyle = prefs.clockFontStyle,
                            timeZoneId = prefs.timeZoneId,
                            showSeconds = prefs.showClockSeconds,
                            onOpenClockStyles = onOpenClockPicker
                        )
                    }
                }

                item {
                    MinimalZenHomeSection(
                        schedule = schedule,
                        nextPrayerTime = nextPrayerFormattedTime,
                        clockFontStyle = prefs.clockFontStyle,
                        prayers = mainFivePrayers,
                        onClickHero = onOpenClockPicker,
                        onToggleReminder = onToggleReminder,
                        onCustomizePrayer = onCustomizePrayer,
                        onOpenQuran = onOpenQuran,
                        onOpenQibla = onOpenQibla,
                        onOpenAdhkar = onOpenAdhkar,
                        onOpenProphetStories = onOpenProphetStories
                    )
                }

                item {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                        NearestMosqueBentoCard(
                            nearestMosque = nearestMosque,
                            isLoading = isLoadingMosques,
                            offlineOnly = prefs.offlineOnlyMode,
                            onClick = onOpenNearestMosques,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("shortcut_nearest_mosque_card")
                        )
                    }
                }
            }
        }

        // Quick Actions Strip (avoiding duplicate testTags already placed in Timeline/Minimal tiles)
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (sunriseItem != null && prefs.homeLayoutStyle != HomeScreenLayoutStyle.COMPACT_GRID) {
                    item {
                        ModernQuickActionChip(
                            label = "الشروق ${sunriseItem.formattedTime.toArabicIndicDigits()}",
                            icon = Icons.Rounded.WbTwilight,
                            onClick = {}
                        )
                    }
                }
                item {
                    ModernQuickActionChip(
                        label = if (isRefreshingPrayerTimes) "جاري تحديث المواقيت…" else "تحديث المواقيت",
                        icon = Icons.Rounded.Refresh,
                        highlighted = schedule.isFromNetwork,
                        onClick = onRefreshPrayerTimes,
                        modifier = Modifier.testTag("home_refresh_prayer_times_button")
                    )
                }
                item {
                    ModernQuickActionChip(
                        label = "ضبط الدقائق",
                        icon = Icons.Rounded.Tune,
                        onClick = onOpenPrayerCalibration,
                        modifier = Modifier.testTag("home_calibrate_prayer_times_button")
                    )
                }
                item {
                    ModernQuickActionChip(
                        label = "تحديث الـ GPS",
                        icon = Icons.Rounded.MyLocation,
                        onClick = onGpsClick,
                        modifier = Modifier.testTag("gps_refresh_button")
                    )
                }
                if (prefs.homeLayoutStyle == HomeScreenLayoutStyle.ROYAL_DIAL ||
                    prefs.homeLayoutStyle == HomeScreenLayoutStyle.COMPACT_GRID
                ) {
                    item {
                        ModernQuickActionChip(
                            label = "المصحف الكامل",
                            icon = Icons.AutoMirrored.Rounded.MenuBook,
                            onClick = onOpenQuran,
                            modifier = Modifier.testTag("shortcut_quran_card")
                        )
                    }
                    item {
                        ModernQuickActionChip(
                            label = "الأذكار والحديث",
                            icon = Icons.Rounded.Favorite,
                            onClick = onOpenAdhkar,
                            modifier = Modifier.testTag("shortcut_adhkar_card")
                        )
                    }
                }
                if (prefs.homeLayoutStyle != HomeScreenLayoutStyle.MINIMAL_ZEN) {
                    item {
                        ModernQuickActionChip(
                            label = "قصص الأنبياء",
                            icon = Icons.Rounded.AutoStories,
                            onClick = onOpenProphetStories,
                            modifier = Modifier.testTag("shortcut_prophet_stories_card")
                        )
                    }
                }
                item {
                    ModernQuickActionChip(
                        label = if (isAdhanPlaying) "إيقاف الأذان" else "تجربة الأذان",
                        icon = if (isAdhanPlaying) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                        highlighted = isAdhanPlaying,
                        onClick = if (isAdhanPlaying) onStopAdhan else onTestAdhan,
                        modifier = Modifier.testTag("shortcut_test_adhan_card")
                    )
                }
                item {
                    ModernQuickActionChip(
                        label = "الثيمات والودجت",
                        icon = Icons.Rounded.Widgets,
                        onClick = onOpenWidgetSettings,
                        modifier = Modifier.testTag("open_widget_customizer_banner")
                    )
                }
            }
        }

        if (weather != null) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                    RoyalWeatherCard(
                        weather = weather,
                        isRefreshing = isRefreshingWeather,
                        onRefresh = onRefreshWeather
                    )
                }
            }
        }

        item {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                NotificationPermissionReadinessBanner(onShowMessage = onShowMessage)
            }
        }
    }
}

@Composable
private fun SanctuaryTopHeaderBar(
    schedule: DailyPrayerSchedule,
    isAdhanPlaying: Boolean,
    onCityClick: () -> Unit,
    onBellClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val combinedDate = remember(schedule) {
        val dayPrefix = if (schedule.dayOfWeekArabic.isNotBlank()) "${schedule.dayOfWeekArabic}، " else ""
        "${dayPrefix}${schedule.hijriDateArabic} | ${schedule.gregorianDateArabic}".toArabicIndicDigits()
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Start (Right in RTL): Notification Bell Orb with subtle gold badge dot
            Box(contentAlignment = Alignment.TopEnd) {
                Glass3DIconOrb(
                    size = 42.dp,
                    shape = CircleShape,
                    isHighlighted = isAdhanPlaying,
                    onClick = onBellClick,
                    modifier = Modifier.testTag("header_bell_button")
                ) {
                    Icon(
                        imageVector = if (isAdhanPlaying) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                        contentDescription = "تنبيهات الأذان",
                        tint = if (isAdhanPlaying) Color(0xFF1A1305) else tokens.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp, end = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(tokens.accentGold)
                )
            }

            // Center: Clickable Location Pin + City, Country + Chevron
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onCityClick)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("city_selector_chip")
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "${schedule.cityName}، ${schedule.countryName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "تغيير المنطقة",
                    tint = tokens.onBackground.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // End (Left in RTL): Sliders / Settings Orb
            Glass3DIconOrb(
                size = 42.dp,
                shape = CircleShape,
                onClick = onSettingsClick,
                modifier = Modifier.testTag("header_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "إعدادات ومظهر التطبيق",
                    tint = tokens.onBackground,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = combinedDate,
            style = MaterialTheme.typography.labelMedium,
            color = tokens.onBackground.copy(alpha = 0.82f),
            textAlign = TextAlign.Center
        )
    }
}


@Composable
private fun SanctuaryPrayerRowCard(
    item: PrayerTimeItem,
    clockFontStyle: ClockFontStyle,
    onToggleReminder: () -> Unit,
    onCustomizePrayer: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val clockFontFamily = remember(clockFontStyle) { clockFontStyle.toComposeFontFamily() }
    val isNext = item.isNext
    val cfg = item.alertConfig
    val isAlarmOn = cfg.isPrayerAlarmActive()

    val rowScale by animateFloatAsState(
        targetValue = if (isNext) 1.012f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "prayer_row_scale"
    )

    val rowBrush = if (isNext) {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF474E24).copy(alpha = 0.85f),
                Color(0xFF2D462B).copy(alpha = 0.82f),
                Color(0xFF3E4A24).copy(alpha = 0.86f)
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                tokens.surfaceVariant.copy(alpha = 0.42f),
                tokens.surface.copy(alpha = 0.56f)
            )
        )
    }

    val borderStroke = if (isNext) {
        BorderStroke(1.6.dp, tokens.accentGold)
    } else {
        BorderStroke(0.9.dp, Color.White.copy(alpha = 0.14f))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
        border = borderStroke,
        shadowElevation = if (isNext) 10.dp else 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .scale(rowScale)
            .shadow(
                elevation = if (isNext) 12.dp else 0.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = if (isNext) tokens.accentGold.copy(alpha = 0.55f) else Color.Transparent,
                spotColor = if (isNext) tokens.accentGold.copy(alpha = 0.55f) else Color.Transparent
            )
            .clip(RoundedCornerShape(16.dp))
            .background(rowBrush)
            .clickable(onClick = onCustomizePrayer)
            .testTag("prayer_card_${item.type.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Start (Right in RTL): Bell Customize Icon + Switch Toggle (matching mockup)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onCustomizePrayer,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("customize_prayer_${item.type.name.lowercase()}")
                ) {
                    Icon(
                        imageVector = if (isAlarmOn) Icons.Outlined.Notifications else Icons.Rounded.NotificationsOff,
                        contentDescription = "تخصيص تنبيه ${item.type.arabicName}",
                        tint = if (isAlarmOn) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.42f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                SanctuaryPillSwitch(
                    checked = isAlarmOn,
                    isHighlighted = isNext,
                    onClick = onToggleReminder,
                    modifier = Modifier.testTag("reminder_toggle_${item.type.name.lowercase()}")
                )
            }

            // Center: Sun/Crescent Icon + Prayer Name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = prayerIcon(item.type),
                    contentDescription = null,
                    tint = if (isNext) Color(0xFFFFD86B) else tokens.accentGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.type.arabicName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = Color.White
                )
            }

            // End (Left in RTL): 12h Time in Arabic-Indic digits
            Text(
                text = item.formattedTime.toArabicIndicDigits(),
                fontFamily = clockFontFamily,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isNext) Color(0xFFFFF5D6) else Color.White.copy(alpha = 0.92f),
                modifier = Modifier.padding(end = 4.dp)
            )
        }
    }
}

@Composable
private fun SanctuaryPillSwitch(
    checked: Boolean,
    isHighlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val trackColor by animateColorAsState(
        targetValue = when {
            checked && isHighlighted -> tokens.accentGold.copy(alpha = 0.55f)
            checked -> Color(0xFF476A60)
            else -> Color.White.copy(alpha = 0.16f)
        },
        animationSpec = tween(220),
        label = "switch_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = when {
            checked && isHighlighted -> Color(0xFFFFE082)
            checked -> Color(0xFFD5E6E0)
            else -> Color(0xFF9EB5AE)
        },
        animationSpec = tween(220),
        label = "switch_thumb"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 18.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "switch_offset"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(42.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .border(0.8.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50)),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(thumbColor)
            )
        }
    }
}

@Composable
private fun NearestMosqueBentoCard(
    nearestMosque: NearbyMosqueInfo?,
    isLoading: Boolean,
    offlineOnly: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val subtitleText = when {
        nearestMosque != null -> "${nearestMosque.name} - ${formatDistanceArabic(nearestMosque.distanceMeters)}"
        isLoading -> "جاري تحديد أقرب مسجد…"
        offlineOnly -> "وضع بدون إنترنت • فتح الخريطة"
        else -> "اضغط لعرض أقرب المساجد"
    }

    Glass3DCard(
        shape = RoundedCornerShape(18.dp),
        elevation = 6.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Glass3DIconOrb(
                size = 38.dp,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = "أقرب مسجد",
                    tint = tokens.accentGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "أقرب مسجد",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun QiblaBearingBentoCard(
    angleDeg: Int,
    cardinalDirection: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(18.dp),
        elevation = 6.dp,
        onClick = onClick,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "اتجاه القبلة",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = "${angleDeg.toArabicIndic()}° $cardinalDirection",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Glass3DIconOrb(
                size = 38.dp,
                shape = CircleShape
            ) {
                Icon(
                    imageVector = Icons.Rounded.Explore,
                    contentDescription = "اتجاه القبلة",
                    tint = tokens.accentGold,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NearbyMosquesModalSheet(
    schedule: DailyPrayerSchedule,
    mosques: List<NearbyMosqueInfo>,
    isLoading: Boolean,
    offlineOnly: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalMiqatTokens.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "أقرب المساجد حول ${schedule.cityName}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "بيانات حية من خرائط الشوارع المفتوحة",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh, enabled = !isLoading && !offlineOnly) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "تحديث المساجد",
                            tint = tokens.accentGold
                        )
                    }
                }
            }

            if (mosques.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = when {
                                isLoading -> "جاري البحث عن أقرب المساجد من موقعك…"
                                offlineOnly -> "أنت في الوضع بدون إنترنت — يمكنك فتح خرائط الجهاز مباشرة"
                                else -> "لم يتم العثور على بيانات مساجد في النطاق الحالي"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = {
                                val uri = Uri.parse("geo:${schedule.latitude},${schedule.longitude}?q=مسجد")
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                runCatching { context.startActivity(intent) }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentGold,
                                contentColor = Color(0xFF1A1204)
                            )
                        ) {
                            Icon(imageVector = Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("فتح أقرب مسجد في الخرائط", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                mosques.take(5).forEachIndexed { idx, mosque ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val uri = Uri.parse(
                                    "geo:${mosque.latitude},${mosque.longitude}?q=${Uri.encode(mosque.name)}"
                                )
                                val intent = Intent(Intent.ACTION_VIEW, uri)
                                runCatching { context.startActivity(intent) }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mosque,
                                    contentDescription = null,
                                    tint = tokens.accentGold
                                )
                                Column {
                                    Text(
                                        text = "${(idx + 1).toArabicIndic()}. ${mosque.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "يبعد ${formatDistanceArabic(mosque.distanceMeters)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "عرض على الخريطة",
                                tint = tokens.accentGold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDistanceArabic(meters: Int): String = if (meters < 1000) {
    "${meters.toArabicIndic()} م"
} else {
    val km = meters / 1000.0
    val formatted = String.format(java.util.Locale.US, "%.1f", km).toArabicIndicDigits()
    "$formatted كم"
}

@Composable
private fun ModernQuickActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val tokens = LocalMiqatTokens.current
    Glass3DPill(
        isHighlighted = highlighted,
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlighted) Color.White else tokens.accentGold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (highlighted) Color.White else tokens.onBackground
            )
        }
    }
}

private fun prayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.FAJR -> Icons.Rounded.Bedtime
    PrayerType.SUNRISE -> Icons.Rounded.WbTwilight
    PrayerType.DHUHR -> Icons.Rounded.WbSunny
    PrayerType.ASR -> Icons.Rounded.WbSunny
    PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISHA -> Icons.Rounded.NightsStay
}

@Composable
private fun RoyalWeatherCard(
    weather: WeatherInfo,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weather_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(
                        size = 48.dp,
                        shape = RoundedCornerShape(15.dp)
                    ) {
                        Icon(
                            imageVector = weatherConditionIcon(weather.weatherCode, weather.isDay),
                            contentDescription = weather.conditionArabic,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${weather.temperatureC.toArabicIndic()}°م",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = tokens.onBackground
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = weather.conditionArabic,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold
                            )
                        }
                        Text(
                            text = "المحسوسة ${weather.feelsLikeC.toArabicIndic()}° • العظمى ${weather.highC.toArabicIndic()}° / الصغرى ${weather.lowC.toArabicIndic()}°",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isRefreshing,
                    modifier = Modifier.testTag("weather_refresh_button")
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            color = tokens.accentGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "تحديث الطقس",
                            tint = tokens.accentGold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "رطوبة ${weather.humidityPercent.toArabicIndic()}٪",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Air,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "رياح ${weather.windSpeedKmh.toArabicIndic()} كم/س",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                }

                Glass3DPill {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OfflineBolt,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = weather.sourceType.badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun weatherConditionIcon(code: Int, isDay: Boolean): ImageVector = when (code) {
    0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    1, 2 -> Icons.Rounded.WbCloudy
    3, 45, 48 -> Icons.Rounded.Cloud
    51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> Icons.Rounded.Grain
    71, 73, 75, 77, 85, 86 -> Icons.Rounded.AcUnit
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
}
