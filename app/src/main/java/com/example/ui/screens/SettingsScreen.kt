package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ViewQuilt
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.data.preferences.UserPreferencesState
import com.example.domain.model.AccentColorOption
import com.example.domain.model.AppBackgroundStyle
import com.example.domain.model.AppThemePalette
import com.example.domain.model.AsrJuristicMethod
import com.example.domain.model.BuiltInCities
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CuratedThemePresets
import com.example.domain.model.HomeClockStyle
import com.example.domain.model.HomeScreenLayoutStyle
import com.example.domain.model.MushafReadingMode
import com.example.domain.model.MushafSurfaceTheme
import com.example.domain.model.ThemeCategory
import com.example.ui.components.AdhanNotificationsSettingsSection
import com.example.ui.components.AnimatedAppBackdrop
import com.example.ui.components.AppUpdatesSettingsSection
import com.example.ui.components.CityPickerDialog
import com.example.ui.components.Glass3DCard
import com.example.ui.components.Glass3DIconOrb
import com.example.ui.components.Glass3DPill
import com.example.ui.components.PrayerTimesCalibrationSheet
import com.example.ui.components.SettingsHomeClockStylesCard
import com.example.ui.components.WidgetCustomizerCard
import com.example.ui.components.toArabicIndic
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.viewmodel.SettingsViewModel
import com.google.android.play.core.appupdate.AppUpdateInfo
import kotlin.math.roundToInt

private enum class SettingsCategoryTab(
    val arabicTitle: String,
    val icon: ImageVector
) {
    OVERVIEW("الأقسام", Icons.Rounded.Dashboard),
    LOCATION("الموقع والمواقيت", Icons.Rounded.Public),
    ADHAN("الأذان والتنبيهات", Icons.Rounded.NotificationsActive),
    THEMES("المظهر والساعة", Icons.Rounded.Palette),
    QURAN_WIDGET("المصحف والودجت", Icons.AutoMirrored.Rounded.MenuBook),
    UPDATES("التحديثات", Icons.Rounded.SystemUpdate),
    ALL("عرض الكل", Icons.Rounded.GridView)
}

private enum class PaletteFilter(val label: String) {
    ALL("الكل"),
    DARK_LUXURY("داكن فاخر"),
    MODERN_SLEEK("مودرن عصري"),
    LIGHT_DAYLIGHT("فاتح نهاري")
}

private enum class ThemeAccordionKey {
    CLOCK, LAYOUT, PRESETS, PALETTES, BACKGROUNDS
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onRequestGps: () -> Unit,
    onShowMessage: (String) -> Unit,
    onStartPlayUpdate: (AppUpdateInfo) -> Unit = {},
    focusUpdatesSectionToken: Int = 0,
    focusSalawatSectionToken: Int = 0,
    modifier: Modifier = Modifier
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isAdhanPlaying by viewModel.isAdhanPlaying.collectAsStateWithLifecycle()
    val activeVoiceName by viewModel.activeAdhanVoiceName.collectAsStateWithLifecycle()
    val libraryState by viewModel.adhanLibraryState.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val isRefreshingPrayerTimes by viewModel.isRefreshingPrayerTimes.collectAsStateWithLifecycle()
    val tokens = LocalMiqatTokens.current

    var showCityDialog by remember { mutableStateOf(false) }
    var showPrayerCalibrationSheet by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(SettingsCategoryTab.OVERVIEW) }
    var paletteFilter by remember { mutableStateOf(PaletteFilter.ALL) }
    var focusedThemeSection by remember { mutableStateOf(ThemeAccordionKey.CLOCK) }

    LaunchedEffect(focusUpdatesSectionToken) {
        if (focusUpdatesSectionToken > 0) {
            activeTab = SettingsCategoryTab.UPDATES
        }
    }

    LaunchedEffect(focusSalawatSectionToken) {
        if (focusSalawatSectionToken > 0) {
            activeTab = SettingsCategoryTab.OVERVIEW
        }
    }

    LaunchedEffect(libraryState.errorMessage) {
        val msg = libraryState.errorMessage ?: return@LaunchedEffect
        onShowMessage(msg)
        viewModel.clearAdhanLibraryError()
    }

    if (showCityDialog) {
        CityPickerDialog(
            cities = BuiltInCities.cities,
            selectedCityName = prefs.cityName,
            onCitySelected = { city ->
                viewModel.selectCity(city)
                onShowMessage("تم تحديث المنطقة إلى ${city.nameAr}")
            },
            onUseGpsClicked = onRequestGps,
            onDismiss = { showCityDialog = false }
        )
    }

    if (showPrayerCalibrationSheet) {
        PrayerTimesCalibrationSheet(
            isFromNetwork = !prefs.offlineOnlyMode,
            isRefreshing = isRefreshingPrayerTimes,
            methodArabicName = prefs.calculationMethod.arabicName,
            cityName = prefs.cityName,
            offsets = prefs.prayerTimeOffsets,
            onRefreshNow = {
                viewModel.refreshPrayerTimesNow { message ->
                    onShowMessage(message)
                }
            },
            onChangeOffset = viewModel::setPrayerTimeOffset,
            onResetAll = {
                viewModel.resetAllPrayerOffsets()
                onShowMessage("تم تصفير جميع فوارق المواقيت")
            },
            onDismiss = { showPrayerCalibrationSheet = false }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 660.dp)
                .fillMaxSize()
        ) {
            // Structured Header & Organized Category Tabs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(id = R.string.settings_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = tokens.onBackground
                        )
                        Text(
                            text = "${prefs.cityName} • ${prefs.appThemePalette.arabicName} • v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Glass3DPill(
                            isHighlighted = activeTab == SettingsCategoryTab.UPDATES,
                            onClick = {
                                activeTab = SettingsCategoryTab.UPDATES
                                viewModel.checkForUpdates(manual = true)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_quick_updates_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = "بحث عن تحديثات",
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "تحديثات",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeTab == SettingsCategoryTab.UPDATES || !tokens.isLight) Color.White else tokens.onBackground
                                )
                            }
                        }

                        Glass3DPill(
                            isHighlighted = true,
                            onClick = onRequestGps,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_quick_gps_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = "تحديد الموقع بالـ GPS",
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "GPS",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(SettingsCategoryTab.entries, key = { it.name }) { tab ->
                        val selected = activeTab == tab
                        Glass3DPill(
                            isHighlighted = selected,
                            onClick = { activeTab = tab },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = null,
                                    tint = if (selected) tokens.accentGold else tokens.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = tab.arabicTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else tokens.onBackground
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                },
                label = "settings_tab_content",
                modifier = Modifier.weight(1f)
            ) { tab ->
                val showThemes = tab == SettingsCategoryTab.THEMES || tab == SettingsCategoryTab.ALL
                val showUpdates = tab == SettingsCategoryTab.UPDATES || tab == SettingsCategoryTab.ALL
                val showAdhan = tab == SettingsCategoryTab.ADHAN || tab == SettingsCategoryTab.ALL
                val showLocation = tab == SettingsCategoryTab.LOCATION || tab == SettingsCategoryTab.ALL
                val showQuranWidget = tab == SettingsCategoryTab.QURAN_WIDGET || tab == SettingsCategoryTab.ALL

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (tab == SettingsCategoryTab.OVERVIEW) {
                        item(key = "settings_overview_hub") {
                            SettingsOrganizedOverviewHub(
                                prefs = prefs,
                                onOpenThemes = { key ->
                                    focusedThemeSection = key
                                    activeTab = SettingsCategoryTab.THEMES
                                },
                                onOpenTab = { destination -> activeTab = destination },
                                onOpenCityPicker = { showCityDialog = true },
                                onOpenCalibration = { showPrayerCalibrationSheet = true },
                                onToggleOfflineMode = viewModel::setOfflineOnlyMode,
                                onToggleSalawatReminder = viewModel::setSalawatReminderEnabled,
                                onSelectSalawatInterval = viewModel::setSalawatReminderIntervalMinutes
                            )
                        }
                    }

                    if (showUpdates) {
                        item(key = "app_updates_section") {
                            SettingsSectionCard(title = "البحث عن تحديثات والإصدار") {
                                AppUpdatesSettingsSection(
                                    prefs = prefs,
                                    updateState = appUpdateState,
                                    onCheckForUpdates = { viewModel.checkForUpdates(manual = true) },
                                    onStartPlayUpdate = onStartPlayUpdate,
                                    onCompletePlayUpdate = viewModel::completePlayUpdate,
                                    onOpenReleaseUrl = { url ->
                                        if (!viewModel.openReleaseUrl(url)) {
                                            onShowMessage("تعذّر فتح رابط التحديث")
                                        }
                                    },
                                    onSaveCustomFeedUrl = { url ->
                                        viewModel.saveCustomUpdateFeedUrl(url, andCheckNow = true)
                                    },
                                    onShowMessage = onShowMessage
                                )
                            }
                        }
                    }

                    if (showThemes) {
                        item(key = "home_clock_styles_section") {
                            SettingsAccordionCard(
                                title = "الساعة وخطوطها (${HomeClockStyle.entries.size.toArabicIndic()} أشكال)",
                                summary = "${prefs.homeClockStyle.arabicName} • ${prefs.clockFontStyle.arabicName}",
                                icon = Icons.Rounded.AccessTime,
                                initiallyExpanded = focusedThemeSection == ThemeAccordionKey.CLOCK,
                                testTag = "accordion_themes_clock"
                            ) {
                                SettingsHomeClockStylesCard(
                                    prefs = prefs,
                                    onSelectClockStyle = { clockStyle ->
                                        viewModel.setHomeClockStyle(clockStyle)
                                        onShowMessage("تم تفعيل شكل الساعة: ${clockStyle.arabicName}")
                                    },
                                    onSelectClockFont = { font ->
                                        viewModel.setClockFontStyle(font)
                                        onShowMessage("تم اختيار خط الساعة: ${font.arabicName}")
                                    },
                                    onToggleShowSeconds = viewModel::setShowClockSeconds
                                )
                            }
                        }

                        item(key = "home_layout_styles_section") {
                            SettingsAccordionCard(
                                title = "تخطيط الشاشة الرئيسية (${HomeScreenLayoutStyle.entries.size.toArabicIndic()} أنماط)",
                                summary = prefs.homeLayoutStyle.arabicName,
                                icon = Icons.AutoMirrored.Rounded.ViewQuilt,
                                initiallyExpanded = focusedThemeSection == ThemeAccordionKey.LAYOUT,
                                testTag = "accordion_themes_layout"
                            ) {
                                HomeLayoutStylesContent(
                                    prefs = prefs,
                                    onSelectLayout = { style ->
                                        viewModel.setHomeLayoutStyle(style)
                                        onShowMessage("تم تغيير شكل الرئيسية إلى: ${style.arabicName}")
                                    }
                                )
                            }
                        }

                        item(key = "curated_theme_presets") {
                            SettingsAccordionCard(
                                title = "باقات الثيم الجاهزة",
                                summary = "تنسيق متكامل بنقرة واحدة",
                                icon = Icons.Rounded.AutoAwesome,
                                initiallyExpanded = focusedThemeSection == ThemeAccordionKey.PRESETS,
                                testTag = "accordion_themes_presets"
                            ) {
                                ThemesStudioPresetsContent(
                                    prefs = prefs,
                                    onApplyPreset = { preset ->
                                        viewModel.applyThemePreset(preset)
                                        onShowMessage("تم تطبيق ثيم: ${preset.title}")
                                    }
                                )
                            }
                        }

                        item(key = "theme_palettes_and_accents") {
                            SettingsAccordionCard(
                                title = "الألوان ومكتبة الثيمات (${AppThemePalette.entries.size.toArabicIndic()})",
                                summary = "${prefs.appThemePalette.arabicName} • ${prefs.appAccentColor.arabicName}",
                                icon = Icons.Rounded.Palette,
                                initiallyExpanded = focusedThemeSection == ThemeAccordionKey.PALETTES,
                                testTag = "accordion_themes_palettes"
                            ) {
                                ThemesPalettesAndAccentsContent(
                                    prefs = prefs,
                                    paletteFilter = paletteFilter,
                                    onFilterChanged = { paletteFilter = it },
                                    onSelectPalette = viewModel::setAppThemePalette,
                                    onSelectAccent = viewModel::setAppAccentColor
                                )
                            }
                        }

                        item(key = "animated_backgrounds_section") {
                            SettingsAccordionCard(
                                title = "الخلفيات المتحركة (${AppBackgroundStyle.entries.size.toArabicIndic()})",
                                summary = prefs.appBackgroundStyle.arabicName,
                                icon = Icons.Rounded.Wallpaper,
                                initiallyExpanded = focusedThemeSection == ThemeAccordionKey.BACKGROUNDS,
                                testTag = "accordion_themes_backgrounds"
                            ) {
                                AnimatedBackgroundsContent(
                                    prefs = prefs,
                                    onSelectBackground = viewModel::setAppBackgroundStyle
                                )
                            }
                        }
                    }

                    if (showAdhan) {
                        item(key = "adhan_settings_section") {
                            SettingsSectionCard(title = "الأذان والتنبيهات المخصصة") {
                                AdhanNotificationsSettingsSection(
                                    prefs = prefs,
                                    libraryState = libraryState,
                                    isAdhanPlaying = isAdhanPlaying,
                                    activeVoiceName = activeVoiceName,
                                    onAdhanSoundEnabledChanged = viewModel::setAdhanSoundEnabled,
                                    onRespectSilentModeChanged = viewModel::setRespectSilentMode,
                                    onDedicatedFajrChanged = viewModel::setUseDedicatedFajrAdhan,
                                    onDefaultPreAdhanMinutesSelected = viewModel::setDefaultPreAdhanMinutes,
                                    onSelectVoice = { voice ->
                                        viewModel.selectAdhanVoice(voice)
                                        onShowMessage("تم اختيار: ${voice.arabicName}")
                                    },
                                    onPreviewVoice = viewModel::previewAdhanVoice,
                                    onStopVoicePreview = viewModel::stopAdhanVoicePreview,
                                    onDownloadVoice = { voice ->
                                        viewModel.downloadAdhanVoice(voice) { _, message ->
                                            onShowMessage(message)
                                        }
                                    },
                                    onDeleteVoice = viewModel::deleteDownloadedAdhanVoice,
                                    onUpdatePrayerConfig = { type, cfg ->
                                        viewModel.updatePrayerAlertConfig(type, cfg)
                                        onShowMessage("تم تحديث تنبيه صلاة ${type.arabicName}")
                                    },
                                    onTestAdhan = viewModel::testAdhan,
                                    onTestPreAdhan = viewModel::testPreAdhanReminder,
                                    onStopAdhan = viewModel::stopAdhan,
                                    onShowMessage = onShowMessage
                                )
                            }
                        }

                        item(key = "salawat_reminder_settings_section") {
                            SettingsSectionCard(title = "تنبيه الصلاة على النبي") {
                                SalawatReminderSettingsRow(
                                    enabled = prefs.salawatReminderEnabled,
                                    intervalMinutes = prefs.salawatReminderIntervalMinutes,
                                    onToggleEnabled = viewModel::setSalawatReminderEnabled,
                                    onSelectInterval = viewModel::setSalawatReminderIntervalMinutes,
                                    testTagPrefix = "settings_adhan_salawat"
                                )
                            }
                        }
                    }

                    if (showLocation) {
                        item(key = "location_gps_section") {
                            SettingsSectionCard(title = "الموقع والـ GPS (كل المناطق)") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showCityDialog = true }
                                        .padding(vertical = 6.dp)
                                        .testTag("settings_city_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Glass3DIconOrb(size = 42.dp) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationCity,
                                                contentDescription = null,
                                                tint = tokens.accentGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text(
                                                text = "${prefs.cityName}، ${prefs.countryName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.onBackground
                                            )
                                            Text(
                                                text = "اضغط للبحث في كل المناطق أو التحديث بالـ GPS",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = tokens.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onRequestGps,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tokens.accentGold,
                                            contentColor = Color(0xFF1A1204)
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MyLocation,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تحديث بالـ GPS", fontWeight = FontWeight.Bold)
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = tokens.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showCityDialog = true }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Public,
                                                contentDescription = null,
                                                tint = tokens.accentGold,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "اختر منطقة",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "prayer_times_sync_calibration_section") {
                            SettingsSectionCard(title = "تحديث وضبط مواقيت الصلاة") {
                                Text(
                                    text = "حدّث مواقيت الصلاة مباشرة لمدينة ${prefs.cityName} أو عدّل الدقائق يدوياً لمطابقة مسجدك القريب",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            viewModel.refreshPrayerTimesNow { message ->
                                                onShowMessage(message)
                                            }
                                        },
                                        enabled = !isRefreshingPrayerTimes,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tokens.accentGold,
                                            contentColor = Color(0xFF1A1204)
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("settings_refresh_prayer_times_button")
                                    ) {
                                        if (isRefreshingPrayerTimes) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                color = Color(0xFF1A1204),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isRefreshingPrayerTimes) "جاري التحديث…" else "تحديث المواقيت",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = tokens.surfaceVariant.copy(alpha = 0.5f),
                                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { showPrayerCalibrationSheet = true }
                                            .testTag("settings_calibrate_prayer_times_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "تعديل الدقائق",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = tokens.onBackground
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "offline_mode_section") {
                            SettingsSectionCard(title = "العمل بدون إنترنت والبيانات المحلية") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = "العمل بدون نت (الوضع المحلي)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "القرآن الكريم كاملاً (١١٤ سورة والتفسير الميسر) ومواقيت الصلاة والقبلة والطقس المحفوظ تعمل تلقائياً دون إنترنت",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Switch(
                                        checked = prefs.offlineOnlyMode,
                                        onCheckedChange = viewModel::setOfflineOnlyMode,
                                        modifier = Modifier.testTag("settings_offline_switch")
                                    )
                                }
                            }
                        }

                        item(key = "calculation_method_section") {
                            SettingsAccordionCard(
                                title = stringResource(id = R.string.calculation_method),
                                summary = prefs.calculationMethod.arabicName,
                                icon = Icons.Rounded.Calculate,
                                initiallyExpanded = false,
                                testTag = "accordion_calculation_method"
                            ) {
                                CalculationMethod.entries.forEachIndexed { index, method ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.setCalculationMethod(method) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = prefs.calculationMethod == method,
                                            onClick = { viewModel.setCalculationMethod(method) }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = method.arabicName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (index < CalculationMethod.entries.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }

                        item(key = "asr_method_section") {
                            SettingsAccordionCard(
                                title = stringResource(id = R.string.asr_method),
                                summary = prefs.asrMethod.arabicName,
                                icon = Icons.Rounded.Schedule,
                                initiallyExpanded = false,
                                testTag = "accordion_asr_method"
                            ) {
                                AsrJuristicMethod.entries.forEachIndexed { index, asr ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.setAsrMethod(asr) }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = prefs.asrMethod == asr,
                                            onClick = { viewModel.setAsrMethod(asr) }
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = asr.arabicName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (index < AsrJuristicMethod.entries.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }

                    if (showQuranWidget) {
                        item(key = "quran_settings_section") {
                            SettingsAccordionCard(
                                title = "إعدادات المصحف والقراءة",
                                summary = "خط ${prefs.quranFontSizeSp.roundToInt().toArabicIndic()} • صفحة ${(prefs.mushafPageZoom * 100).roundToInt().toArabicIndic()}٪ • ${prefs.mushafReadingMode.arabicName}",
                                icon = Icons.AutoMirrored.Rounded.MenuBook,
                                initiallyExpanded = true,
                                testTag = "accordion_quran_settings"
                            ) {
                                Text(
                                    text = "${stringResource(id = R.string.quran_font_size)}: ${prefs.quranFontSizeSp.roundToInt()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Slider(
                                    value = prefs.quranFontSizeSp,
                                    onValueChange = viewModel::setFontSize,
                                    valueRange = 18f..36f,
                                    steps = 8,
                                    modifier = Modifier.testTag("settings_font_slider")
                                )
                                Text(
                                    text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = prefs.quranFontSizeSp.sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "حجم خط صفحة المصحف",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${(prefs.mushafPageZoom * 100).roundToInt().toArabicIndic()}٪",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = tokens.accentGold
                                    )
                                }
                                Slider(
                                    value = prefs.mushafPageZoom.coerceIn(1f, 2.6f),
                                    onValueChange = viewModel::setMushafPageZoom,
                                    valueRange = 1f..2.6f,
                                    modifier = Modifier.testTag("settings_mushaf_page_zoom_slider")
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(modifier = Modifier.height(10.dp))

                                Text(
                                    text = "طريقة تصفح صفحات المصحف",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "اختر بين تقليب الصفحات الجانبي أو التمرير المتصل كمنشورات فيسبوك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MushafReadingMode.entries.forEach { mode ->
                                        FilterChip(
                                            selected = prefs.mushafReadingMode == mode,
                                            onClick = { viewModel.setMushafReadingMode(mode) },
                                            label = { Text(mode.arabicName) },
                                            modifier = Modifier.testTag("settings_mushaf_mode_${mode.name.lowercase()}")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(id = R.string.mushaf_theme),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MushafSurfaceTheme.entries.forEach { surfaceTheme ->
                                        FilterChip(
                                            selected = prefs.mushafSurfaceTheme == surfaceTheme,
                                            onClick = { viewModel.setMushafSurfaceTheme(surfaceTheme) },
                                            label = { Text(surfaceTheme.arabicName) }
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "widget_customizer_section") {
                            SettingsAccordionCard(
                                title = stringResource(id = R.string.widget_settings_title),
                                summary = "${prefs.widgetTheme.arabicName} • ${prefs.widgetClockShape.arabicName}",
                                icon = Icons.Rounded.Widgets,
                                initiallyExpanded = true,
                                testTag = "accordion_widget_settings"
                            ) {
                                WidgetCustomizerCard(
                                    prefs = prefs,
                                    onThemeSelected = viewModel::setWidgetTheme,
                                    onClockShapeSelected = viewModel::setWidgetClockShape,
                                    onClockFontSelected = viewModel::setClockFontStyle,
                                    onClockSizeSelected = viewModel::setWidgetClockSize,
                                    onUse24HourChanged = viewModel::setWidgetUse24Hour,
                                    onShowCityChanged = viewModel::setWidgetShowCity,
                                    onShowHijriChanged = viewModel::setWidgetShowHijriDate,
                                    onShowGregorianChanged = viewModel::setWidgetShowGregorianDate,
                                    onShowPrayerStripChanged = viewModel::setWidgetShowPrayerStrip,
                                    onShowMessage = onShowMessage
                                )
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(10.dp)) }
                }
            }
        }
    }
}

@Composable
private fun SettingsOrganizedOverviewHub(
    prefs: UserPreferencesState,
    onOpenThemes: (ThemeAccordionKey) -> Unit,
    onOpenTab: (SettingsCategoryTab) -> Unit,
    onOpenCityPicker: () -> Unit,
    onOpenCalibration: () -> Unit,
    onToggleOfflineMode: (Boolean) -> Unit,
    onToggleSalawatReminder: (Boolean) -> Unit,
    onSelectSalawatInterval: (Int) -> Unit
) {
    val tokens = LocalMiqatTokens.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionCard(title = "١. الصلاة والمواقيت والموقع") {
            SettingsDirectoryRow(
                icon = Icons.Rounded.LocationCity,
                title = "المدينة والموقع الجغرافي",
                subtitle = "${prefs.cityName}، ${prefs.countryName}",
                onClick = onOpenCityPicker,
                testTag = "overview_row_city"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            SettingsDirectoryRow(
                icon = Icons.Rounded.Calculate,
                title = "طريقة الحساب وتعديل الدقائق",
                subtitle = "${prefs.calculationMethod.arabicName} • ${prefs.asrMethod.arabicName}",
                onClick = onOpenCalibration,
                testTag = "overview_row_calculation"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(size = 42.dp) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "العمل بدون إنترنت",
                            style = MaterialTheme.typography.titleSmall,
                            fontSize = 16.sp,
                            lineHeight = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                        Text(
                            text = if (prefs.offlineOnlyMode) "مفعّل (محلي فقط)" else "متصل لتحديث المواقيت والطقس",
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = tokens.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = prefs.offlineOnlyMode,
                    onCheckedChange = onToggleOfflineMode,
                    modifier = Modifier.testTag("settings_offline_switch")
                )
            }
        }

        SettingsSectionCard(title = "٢. الأذان والتنبيهات") {
            SettingsDirectoryRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "صوت الأذان والتنبيه المبكر",
                subtitle = "${prefs.selectedAdhanVoice.arabicName} • قبل الأذان بـ ${prefs.defaultPreAdhanMinutes.toArabicIndic()} د",
                onClick = { onOpenTab(SettingsCategoryTab.ADHAN) },
                testTag = "overview_row_adhan"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            SalawatReminderSettingsRow(
                enabled = prefs.salawatReminderEnabled,
                intervalMinutes = prefs.salawatReminderIntervalMinutes,
                onToggleEnabled = onToggleSalawatReminder,
                onSelectInterval = onSelectSalawatInterval,
                testTagPrefix = "overview_salawat"
            )
        }

        SettingsSectionCard(title = "٣. المظهر والساعة والشاشة الرئيسية") {
            SettingsDirectoryRow(
                icon = Icons.Rounded.AccessTime,
                title = "استايلات وخطوط الساعة",
                subtitle = "${prefs.homeClockStyle.arabicName} • ${prefs.clockFontStyle.arabicName}",
                onClick = { onOpenThemes(ThemeAccordionKey.CLOCK) },
                testTag = "overview_row_clock"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            SettingsDirectoryRow(
                icon = Icons.AutoMirrored.Rounded.ViewQuilt,
                title = "شكل الشاشة الرئيسية",
                subtitle = prefs.homeLayoutStyle.arabicName,
                onClick = { onOpenThemes(ThemeAccordionKey.LAYOUT) },
                testTag = "overview_row_layout"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            SettingsDirectoryRow(
                icon = Icons.Rounded.Palette,
                title = "الثيمات والألوان والخلفيات المتحركة",
                subtitle = "${prefs.appThemePalette.arabicName} • ${prefs.appBackgroundStyle.arabicName}",
                onClick = { onOpenThemes(ThemeAccordionKey.PALETTES) },
                testTag = "overview_row_themes"
            )
        }

        SettingsSectionCard(title = "٤. المصحف والقراءة والودجت") {
            SettingsDirectoryRow(
                icon = Icons.AutoMirrored.Rounded.MenuBook,
                title = "إعدادات المصحف والقراءة",
                subtitle = "حجم الخط ${prefs.quranFontSizeSp.roundToInt().toArabicIndic()} • خط الصفحة ${(prefs.mushafPageZoom * 100).roundToInt().toArabicIndic()}٪ • ${prefs.mushafReadingMode.arabicName}",
                onClick = { onOpenTab(SettingsCategoryTab.QURAN_WIDGET) },
                testTag = "overview_row_quran"
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            SettingsDirectoryRow(
                icon = Icons.Rounded.Widgets,
                title = "ودجت الشاشة الرئيسية",
                subtitle = "${prefs.widgetTheme.arabicName} • ${prefs.widgetClockShape.arabicName}",
                onClick = { onOpenTab(SettingsCategoryTab.QURAN_WIDGET) },
                testTag = "overview_row_widget"
            )
        }

        SettingsSectionCard(title = "٥. التحديثات والإصدار") {
            SettingsDirectoryRow(
                icon = Icons.Rounded.SystemUpdate,
                title = "البحث عن تحديثات التطبيق",
                subtitle = "الإصدار الحالي ${BuildConfig.VERSION_NAME} • سجل المزايا الجديدة",
                onClick = { onOpenTab(SettingsCategoryTab.UPDATES) },
                testTag = "overview_row_updates"
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SalawatReminderSettingsRow(
    enabled: Boolean,
    intervalMinutes: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectInterval: (Int) -> Unit,
    testTagPrefix: String
) {
    val tokens = LocalMiqatTokens.current
    val options = remember {
        listOf(
            15 to "كل ١٥ دقيقة",
            30 to "كل ٣٠ دقيقة",
            60 to "كل ٦٠ دقيقة"
        )
    }
    val statusText = remember(enabled, intervalMinutes) {
        if (!enabled) {
            "متوقف • اللهم صلِّ على نبينا محمد"
        } else {
            options.firstOrNull { it.first == intervalMinutes }?.second ?: "كل ٦٠ دقيقة"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 6.dp)
            .testTag("${testTagPrefix}_row"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Glass3DIconOrb(size = 42.dp, isHighlighted = enabled) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (enabled) Color(0xFF1A1204) else tokens.accentGold,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "تنبيه الصلاة على النبي",
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 16.sp,
                        lineHeight = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = tokens.onSurfaceVariant
                    )
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggleEnabled,
                modifier = Modifier.testTag("${testTagPrefix}_switch")
            )
        }

        AnimatedVisibility(
            visible = enabled,
            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                options.forEach { (minutes, label) ->
                    val selected = intervalMinutes == minutes
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectInterval(minutes) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("${testTagPrefix}_interval_$minutes")
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsDirectoryRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    val tokens = LocalMiqatTokens.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 6.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            Glass3DIconOrb(size = 42.dp) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontSize = 16.sp,
                    lineHeight = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = tokens.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
            contentDescription = title,
            tint = tokens.accentGold,
            modifier = Modifier.size(24.dp)
        )
    }
}

@Composable
private fun SettingsAccordionCard(
    title: String,
    summary: String,
    icon: ImageVector,
    initiallyExpanded: Boolean,
    testTag: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    var expanded by remember(initiallyExpanded) { mutableStateOf(initiallyExpanded) }

    Glass3DCard(
        shape = RoundedCornerShape(22.dp),
        isHighlighted = expanded,
        elevation = if (expanded) 9.dp else 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(size = 38.dp, isHighlighted = expanded) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (expanded) Color(0xFF1A1204) else tokens.accentGold,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = tokens.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "طي القسم" else "عرض القسم",
                    tint = tokens.accentGold
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(150))
            ) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Spacer(modifier = Modifier.height(12.dp))
                    content()
                }
            }
        }
    }
}

@Composable
private fun HomeLayoutStylesContent(
    prefs: UserPreferencesState,
    onSelectLayout: (HomeScreenLayoutStyle) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "اختر تصميم الشاشة الرئيسية الأنسب لك — يمكنك تغييره في أي وقت",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onSurfaceVariant
        )
        HomeScreenLayoutStyle.entries.forEach { style ->
            val isSelected = prefs.homeLayoutStyle == style
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) tokens.activeCardStart.copy(alpha = 0.55f) else tokens.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(
                    if (isSelected) 1.8.dp else 1.dp,
                    if (isSelected) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectLayout(style) }
                    .testTag("settings_home_layout_${style.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Glass3DIconOrb(
                        size = 34.dp,
                        shape = CircleShape,
                        isHighlighted = isSelected
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ViewQuilt,
                            contentDescription = null,
                            tint = if (isSelected) Color(0xFF1A1305) else tokens.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = style.arabicName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected || !tokens.isLight) Color.White else tokens.onBackground
                        )
                        Text(
                            text = style.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) Color.White.copy(alpha = 0.85f) else tokens.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemesStudioPresetsContent(
    prefs: UserPreferencesState,
    onApplyPreset: (com.example.domain.model.ThemePresetCombo) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = "باقات متكاملة تجمع الألوان والخلفية المتحركة ولون الإضاءة بتناغم فوري",
            style = MaterialTheme.typography.bodySmall,
            color = tokens.onSurfaceVariant
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(CuratedThemePresets.combos, key = { it.id }) { preset ->
                val isSelected = prefs.appThemePalette == preset.palette &&
                    prefs.appBackgroundStyle == preset.background
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(preset.palette.surfaceHex).copy(alpha = 0.85f),
                    shadowElevation = if (isSelected) 10.dp else 4.dp,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.dp,
                        if (isSelected) Color(preset.palette.primaryHex) else Color.White.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .width(172.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onApplyPreset(preset) }
                        .testTag("theme_preset_${preset.id}")
                ) {
                    Box(
                        modifier = Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(preset.palette.activeCardStartHex).copy(alpha = 0.45f),
                                    Color(preset.palette.backgroundHex).copy(alpha = 0.90f)
                                )
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(13.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.palette.primaryHex))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(Color(preset.background.secondaryPreviewHex))
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "محدد",
                                        tint = Color(preset.palette.primaryHex),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (preset.palette.isLight) Color(0xFF171626) else Color.White
                            )
                            Text(
                                text = preset.subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (preset.palette.isLight) Color(0xFF565468) else Color.White.copy(alpha = 0.78f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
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
private fun ThemesPalettesAndAccentsContent(
    prefs: UserPreferencesState,
    paletteFilter: PaletteFilter,
    onFilterChanged: (PaletteFilter) -> Unit,
    onSelectPalette: (AppThemePalette) -> Unit,
    onSelectAccent: (AccentColorOption) -> Unit
) {
    val filteredPalettes = remember(paletteFilter) {
        when (paletteFilter) {
            PaletteFilter.ALL -> AppThemePalette.entries
            PaletteFilter.DARK_LUXURY -> AppThemePalette.entries.filter { it.category == ThemeCategory.DARK_LUXURY }
            PaletteFilter.MODERN_SLEEK -> AppThemePalette.entries.filter { it.category == ThemeCategory.MODERN_SLEEK }
            PaletteFilter.LIGHT_DAYLIGHT -> AppThemePalette.entries.filter { it.category == ThemeCategory.LIGHT_DAYLIGHT }
        }
    }

    Column {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(PaletteFilter.entries, key = { it.name }) { filter ->
                FilterChip(
                    selected = paletteFilter == filter,
                    onClick = { onFilterChanged(filter) },
                    label = { Text(filter.label) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            filteredPalettes.forEach { palette ->
                val isSelected = prefs.appThemePalette == palette
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(palette.surfaceHex).copy(alpha = 0.88f),
                    shadowElevation = if (isSelected) 10.dp else 4.dp,
                    border = BorderStroke(
                        if (isSelected) 2.2.dp else 1.1.dp,
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isSelected) 0.85f else 0.35f),
                                Color(palette.primaryHex).copy(alpha = if (isSelected) 1f else 0.45f)
                            )
                        )
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectPalette(palette) }
                        .testTag("theme_palette_${palette.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.12f)
                                )
                            )
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(palette.backgroundHex))
                                            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(palette.primaryHex))
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(palette.activeCardStartHex))
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "محدد",
                                        tint = Color(palette.primaryHex),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = palette.arabicName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (palette.isLight) Color(0xFF171626) else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "لون التمييز والإضاءة (${AccentColorOption.entries.size.toArabicIndic()} لوناً)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AccentColorOption.entries.forEach { accent ->
                val isSelected = prefs.appAccentColor == accent
                val swatchColor = accent.colorHex?.let { Color(it) }
                    ?: Color(prefs.appThemePalette.primaryHex)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectAccent(accent) }
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("accent_color_${accent.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.White.copy(alpha = 0.45f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "محدد",
                                tint = Color(0xFF1A1305),
                                modifier = Modifier.size(18.dp)
                            )
                        } else if (accent == AccentColorOption.PALETTE_DEFAULT) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color(0xFF1A1305),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = accent.arabicName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnimatedBackgroundsContent(
    prefs: UserPreferencesState,
    onSelectBackground: (AppBackgroundStyle) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Wallpaper,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "اختر خلفية متحركة للتطبيق بالكامل (معاينة حية)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            maxItemsInEachRow = 2,
            modifier = Modifier.fillMaxWidth()
        ) {
            AppBackgroundStyle.entries.forEach { bgStyle ->
                val isSelected = prefs.appBackgroundStyle == bgStyle
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    shadowElevation = if (isSelected) 10.dp else 4.dp,
                    border = BorderStroke(
                        width = if (isSelected) 2.2.dp else 1.2.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isSelected) 0.85f else 0.42f),
                                if (isSelected) Color(bgStyle.secondaryPreviewHex) else MaterialTheme.colorScheme.outlineVariant
                            )
                        )
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(94.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelectBackground(bgStyle) }
                        .testTag("bg_style_${bgStyle.name.lowercase()}")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedAppBackdrop(
                            style = bgStyle,
                            tokens = tokens,
                            isPreview = true,
                            timeZoneId = prefs.timeZoneId,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = 0.16f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.42f)
                                        )
                                    )
                                )
                        )
                        if (isSelected) {
                            Glass3DIconOrb(
                                size = 24.dp,
                                shape = CircleShape,
                                isHighlighted = true,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "محدد",
                                    tint = Color(0xFF1A1305),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = bgStyle.arabicName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(24.dp),
        elevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = tokens.accentGold
            )
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}
