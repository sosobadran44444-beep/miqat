package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.alarm.MiqatNotificationHelper
import com.example.data.local.DhikrReminderEntity
import com.example.data.local.ProphetStoriesData
import com.example.domain.model.DhikrVoiceProfile
import com.example.ui.components.ContemporaryArchDivider
import com.example.ui.components.FadeDialogContent
import com.example.ui.components.Glass3DCard
import com.example.ui.components.Glass3DIconOrb
import com.example.ui.components.Glass3DPill
import com.example.ui.components.MashrabiyaLatticeOverlay
import com.example.ui.components.ProphetStoryDetailView
import com.example.ui.components.hadithSectionItems
import com.example.ui.components.prophetStoriesSectionItems
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.components.staggeredListItemEnter
import com.example.ui.components.toArabicIndic
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.viewmodel.AdhkarTab
import com.example.ui.viewmodel.DhikrViewModel
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

val DHIKR_INTERVAL_PRESETS_MINUTES = listOf(5, 10, 15, 20, 30, 45, 60, 90, 120)

fun formatDhikrIntervalLabel(minutes: Int): String {
    return when {
        minutes == 60 -> "كل ساعة"
        minutes == 90 -> "كل ساعة ونصف"
        minutes == 120 -> "كل ساعتين"
        minutes < 60 && minutes in 3..10 -> "كل ${minutes.toArabicIndic()} دقائق"
        minutes < 60 -> "كل ${minutes.toArabicIndic()} دقيقة"
        minutes % 60 == 30 && minutes / 60 == 1 -> "كل ساعة ونصف"
        else -> "كل ${(minutes / 60).toArabicIndic()} ساعات"
    }
}

fun formatDhikrScheduleSummary(item: DhikrReminderEntity): String {
    if (!item.isEnabled) return "التنبيه متوقف"
    val base = if (item.scheduleType == DhikrReminderEntity.SCHEDULE_DAILY_TIME) {
        val period = if (item.dailyHour < 12) "ص" else "م"
        val h12 = when {
            item.dailyHour == 0 -> 12
            item.dailyHour > 12 -> item.dailyHour - 12
            else -> item.dailyHour
        }
        String.format(Locale.US, "يومياً %02d:%02d %s", h12, item.dailyMinute, period)
    } else {
        formatDhikrIntervalLabel(item.intervalMinutes)
    }
    return if (item.voiceEnabled) "$base • بصوت" else "$base • إشعار"
}

@Composable
fun AdhkarScreen(
    viewModel: DhikrViewModel,
    onShowMessage: (String) -> Unit,
    onOpenSalawatSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val reduceMotion = rememberReduceMotionEnabled()
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionRefreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionRefreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val hasNotifPermission = remember(permissionRefreshTick) {
        MiqatNotificationHelper.hasNotificationPermission(context)
    }
    val hasExactAlarm = remember(permissionRefreshTick) {
        MiqatNotificationHelper.hasExactAlarmPermission(context)
    }
    val isBatteryUnrestricted = remember(permissionRefreshTick) {
        MiqatNotificationHelper.isIgnoringBatteryOptimizations(context)
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionRefreshTick++
        if (granted) {
            onShowMessage("تم تفعيل إشعارات الأذكار بنجاح")
        } else {
            onShowMessage("يرجى السماح بالإشعارات لتصلك تنبيهات الأذكار")
        }
    }

    var editingItem by remember { mutableStateOf<DhikrReminderEntity?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedProphetStoryId by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(uiState.selectedTab) {
        if (uiState.selectedTab != AdhkarTab.PROPHET_STORIES) {
            selectedProphetStoryId = null
        }
    }

    val selectedProphetStory = remember(selectedProphetStoryId, uiState.selectedTab) {
        if (uiState.selectedTab == AdhkarTab.PROPHET_STORIES) {
            selectedProphetStoryId?.let { id ->
                ProphetStoriesData.allStories.firstOrNull { it.id == id }
            }
        } else {
            null
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        if (selectedProphetStory != null) {
            ProphetStoryDetailView(
                story = selectedProphetStory,
                allVisibleStories = uiState.filteredProphetStories.ifEmpty { ProphetStoriesData.allStories },
                isFavorite = selectedProphetStory.id in uiState.favoriteProphetIds,
                isSpeakingThis = uiState.isSpeakingVoice && uiState.activeVoiceTitle == selectedProphetStory.prophetName,
                onBack = { selectedProphetStoryId = null },
                onSelectStory = { selectedProphetStoryId = it.id },
                onToggleFavorite = { viewModel.toggleProphetFavorite(selectedProphetStory.id) },
                onSpeakToggle = {
                    if (uiState.isSpeakingVoice && uiState.activeVoiceTitle == selectedProphetStory.prophetName) {
                        viewModel.stopDhikrVoice()
                    } else {
                        viewModel.speakProphetStory(selectedProphetStory)
                        onShowMessage("جاري الاستماع إلى قصة ${selectedProphetStory.prophetName}")
                    }
                },
                onShowMessage = onShowMessage,
                modifier = Modifier.fillMaxSize()
            )
        } else {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = stringResource(id = R.string.adhkar_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item(key = "salawat_reminder_quick_card") {
                val tokens = LocalMiqatTokens.current
                val intervalLabel = when (uiState.salawatReminderIntervalMinutes) {
                    15 -> "كل ١٥ دقيقة"
                    30 -> "كل ٣٠ دقيقة"
                    else -> "كل ٦٠ دقيقة"
                }
                Glass3DCard(
                    shape = RoundedCornerShape(18.dp),
                    isHighlighted = uiState.salawatReminderEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adhkar_salawat_reminder_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenSalawatSettings)
                                .padding(vertical = 2.dp)
                                .testTag("adhkar_salawat_reminder_text")
                        ) {
                            Glass3DIconOrb(size = 38.dp, isHighlighted = uiState.salawatReminderEnabled) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "تنبيه الصلاة على النبي",
                                    tint = if (uiState.salawatReminderEnabled) Color(0xFF1A1204) else tokens.accentGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "اللهم صلِّ على نبينا محمد",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (uiState.salawatReminderEnabled || !tokens.isLight) Color.White else tokens.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (uiState.salawatReminderEnabled) intervalLabel else "متوقف",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (uiState.salawatReminderEnabled) tokens.accentGold else tokens.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.salawatReminderEnabled,
                            onCheckedChange = viewModel::setSalawatReminderEnabled,
                            modifier = Modifier.testTag("adhkar_salawat_reminder_switch")
                        )
                    }
                }
            }

            item {
                AnimatedVisibility(visible = uiState.isSpeakingVoice) {
                    val tokens = LocalMiqatTokens.current
                    Glass3DCard(
                        shape = RoundedCornerShape(18.dp),
                        isHighlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = null,
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "جاري الاستماع: ${uiState.activeVoiceTitle ?: ""}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = viewModel::stopDhikrVoice,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("stop_dhikr_voice_banner_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إيقاف", color = Color.White)
                            }
                        }
                    }
                }
            }

            item(key = "adhkar_hadith_tab_switcher") {
                AdhkarSectionTabs(
                    selectedTab = uiState.selectedTab,
                    adhkarCount = uiState.items.size,
                    hadithCount = uiState.totalHadithCount,
                    prophetCount = uiState.totalProphetStoriesCount,
                    onSelectTab = viewModel::onTabSelected
                )
            }

            if (uiState.selectedTab == AdhkarTab.ADHKAR_TASBIH) {
                item(key = "dhikr_background_readiness") {
                    DhikrBackgroundReadinessCard(
                        hasNotifPermission = hasNotifPermission,
                        hasExactAlarm = hasExactAlarm,
                        isBatteryUnrestricted = isBatteryUnrestricted,
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestExactAlarm = {
                            runCatching {
                                context.startActivity(
                                    MiqatNotificationHelper.createExactAlarmSettingsIntent(context)
                                )
                            }.onFailure {
                                onShowMessage("افتح إعدادات التطبيق لتفعيل المنبهات والتذكيرات")
                            }
                        },
                        onRequestBatteryUnrestricted = {
                            runCatching {
                                context.startActivity(
                                    MiqatNotificationHelper.createBatteryOptimizationSettingsIntent(context)
                                )
                            }.onFailure {
                                onShowMessage("اختر «غير مقيد» للبطارية من إعدادات التطبيق")
                            }
                        }
                    )
                }

                item {
                    ContemporaryTasbihSanctuary(
                        activeItem = uiState.activeTasbihItem,
                        allItems = uiState.items,
                        activeIndex = uiState.activeIndex,
                        totalTasbihCount = uiState.totalTasbihCount,
                        autoRotateOnTap = uiState.autoRotateOnTap,
                        speakOnTap = uiState.speakOnTap,
                        isSpeakingVoice = uiState.isSpeakingVoice,
                        onIncrement = viewModel::incrementActiveTasbih,
                        onReset = viewModel::resetActiveTasbih,
                        onSelectPrevious = viewModel::selectPreviousTasbih,
                        onSelectNext = viewModel::selectNextTasbih,
                        onSelectItem = viewModel::selectForTasbih,
                        onToggleAutoRotate = viewModel::toggleAutoRotateOnTap,
                        onToggleSpeakOnTap = viewModel::toggleSpeakOnTap,
                        onSpeakNow = {
                            val active = uiState.activeTasbihItem ?: return@ContemporaryTasbihSanctuary
                            if (uiState.isSpeakingVoice) {
                                viewModel.stopDhikrVoice()
                            } else {
                                viewModel.speakDhikrNow(active)
                            }
                        }
                    )
                }

                item(key = "dhikr_voice_profile_selector") {
                    DhikrVoiceProfileSelectorCard(
                        selectedProfile = uiState.selectedVoiceProfile,
                        isSpeakingVoice = uiState.isSpeakingVoice,
                        activeVoiceTitle = uiState.activeVoiceTitle,
                        onSelectProfile = { profile ->
                            viewModel.selectDhikrVoiceProfile(profile)
                            onShowMessage("تم اختيار: ${profile.arabicName}")
                        },
                        onPreviewProfile = { profile ->
                            if (uiState.isSpeakingVoice && uiState.activeVoiceTitle == profile.arabicName) {
                                viewModel.stopDhikrVoice()
                            } else {
                                viewModel.previewDhikrVoiceProfile(profile)
                            }
                        }
                    )
                }

                item {
                    Column(modifier = Modifier.padding(top = 4.dp)) {
                        ContemporaryArchDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "الأذكار (${uiState.items.size.toArabicIndic()}) ومواعيد التنبيه",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            TextButton(onClick = { showAddDialog = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("ذكر جديد")
                            }
                        }
                    }
                }

                itemsIndexed(uiState.items, key = { _, item -> item.id }) { index, item ->
                    DhikrReminderCard(
                        item = item,
                        isSelectedForTasbih = uiState.activeTasbihItem?.id == item.id,
                        onToggleEnabled = {
                            if (!item.isEnabled && !hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            viewModel.toggleReminder(item)
                        },
                        onSelectTasbih = { viewModel.selectForTasbih(item.id) },
                        onSpeakNow = {
                            viewModel.speakDhikrNow(item)
                            onShowMessage("جاري ترديد: ${item.title}")
                        },
                        onEditSchedule = { editingItem = item },
                        onTestNow = {
                            if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                viewModel.testDhikrNotification(item)
                                onShowMessage("تم إرسال تنبيه: ${item.title}")
                            }
                        },
                        onDelete = if (item.isCustom) {
                            { viewModel.deleteCustomDhikr(item) }
                        } else null,
                        modifier = Modifier.staggeredListItemEnter(index, reduceMotion)
                    )
                }
            } else if (uiState.selectedTab == AdhkarTab.HADITH_SHARIF) {
                hadithSectionItems(
                    hadiths = uiState.filteredHadiths,
                    totalHadithCount = uiState.totalHadithCount,
                    selectedCategory = uiState.selectedHadithCategory,
                    searchQuery = uiState.hadithSearchQuery,
                    favoriteIds = uiState.favoriteHadithIds,
                    showFavoritesOnly = uiState.showFavoriteHadithsOnly,
                    isSpeakingVoice = uiState.isSpeakingVoice,
                    activeVoiceTitle = uiState.activeVoiceTitle,
                    onSearchChanged = viewModel::onHadithSearchChanged,
                    onCategorySelected = viewModel::onHadithCategorySelected,
                    onToggleFavoritesOnly = viewModel::toggleShowFavoriteHadithsOnly,
                    onClearFilters = viewModel::clearHadithFilters,
                    onToggleFavorite = viewModel::toggleHadithFavorite,
                    onSpeakHadith = viewModel::speakHadith,
                    onStopVoice = viewModel::stopDhikrVoice,
                    onShowMessage = onShowMessage
                )
            } else {
                prophetStoriesSectionItems(
                    stories = uiState.filteredProphetStories,
                    totalCount = uiState.totalProphetStoriesCount,
                    selectedCategory = uiState.selectedProphetCategory,
                    searchQuery = uiState.prophetSearchQuery,
                    favoriteIds = uiState.favoriteProphetIds,
                    showFavoritesOnly = uiState.showFavoriteProphetsOnly,
                    onSearchChanged = viewModel::onProphetSearchChanged,
                    onCategorySelected = viewModel::onProphetCategorySelected,
                    onToggleFavoritesOnly = viewModel::toggleShowFavoriteProphetsOnly,
                    onClearFilters = viewModel::clearProphetFilters,
                    onSelectStory = { story -> selectedProphetStoryId = story.id }
                )
            }
        }
        }

        if (uiState.selectedTab == AdhkarTab.ADHKAR_TASBIH && selectedProphetStory == null) {
            Glass3DIconOrb(
                size = 58.dp,
                shape = RoundedCornerShape(18.dp),
                isHighlighted = true,
                onClick = { showAddDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 104.dp)
                    .testTag("add_custom_dhikr_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(id = R.string.add_custom_dhikr),
                    tint = Color(0xFF1A1305),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }

    editingItem?.let { item ->
        DhikrScheduleDialog(
            initialTitle = item.title,
            initialText = item.dhikrText,
            isNewCustom = false,
            initialScheduleType = item.scheduleType,
            initialIntervalMinutes = item.intervalMinutes,
            initialHour = item.dailyHour,
            initialMinute = item.dailyMinute,
            initialVoiceEnabled = item.voiceEnabled,
            onDismiss = { editingItem = null },
            onSave = { _, _, type, interval, hour, minute, voiceEnabled ->
                viewModel.updateSchedule(item, type, interval, hour, minute, voiceEnabled)
                editingItem = null
                onShowMessage("تم حفظ موعد تذكير ${item.title}")
            }
        )
    }

    if (showAddDialog) {
        DhikrScheduleDialog(
            initialTitle = "",
            initialText = "",
            isNewCustom = true,
            initialScheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL,
            initialIntervalMinutes = 15,
            initialHour = 9,
            initialMinute = 0,
            initialVoiceEnabled = true,
            onDismiss = { showAddDialog = false },
            onSave = { title, text, type, interval, hour, minute, voiceEnabled ->
                viewModel.addCustomDhikr(title, text, type, interval, hour, minute, voiceEnabled)
                showAddDialog = false
                onShowMessage("تمت إضافة الذكر وجدولة التنبيه")
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DhikrBackgroundReadinessCard(
    hasNotifPermission: Boolean,
    hasExactAlarm: Boolean,
    isBatteryUnrestricted: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onRequestBatteryUnrestricted: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val allReady = hasNotifPermission && hasExactAlarm && isBatteryUnrestricted

    if (allReady) {
        Glass3DCard(
            shape = RoundedCornerShape(16.dp),
            isHighlighted = false,
            elevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dhikr_background_ready_badge")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "تنبيه «صلِّ على النبي ﷺ» مفعّل بالصوت حتى عند إغلاق التطبيق",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.onBackground
                )
            }
        }
        return
    }

    Glass3DCard(
        shape = RoundedCornerShape(20.dp),
        isHighlighted = true,
        elevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_background_readiness_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Glass3DIconOrb(size = 38.dp, isHighlighted = true) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = Color(0xFF1A1204),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تشغيل «صلِّ على النبي ﷺ» والتطبيق مغلق",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Text(
                        text = "فعّل الأذونات التالية ليصدح التذكير في وقته حتى عند إغلاق التطبيق أو قفل الشاشة:",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.onSurfaceVariant
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Button(
                        onClick = onRequestNotifications,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGold,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dhikr_grant_notif_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("الإشعارات", fontWeight = FontWeight.Bold)
                    }
                }

                if (!hasExactAlarm) {
                    OutlinedButton(
                        onClick = onRequestExactAlarm,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, tokens.accentGold.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dhikr_grant_exact_alarm_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AlarmOn,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("المنبهات الدقيقة", color = tokens.accentGold, fontWeight = FontWeight.Bold)
                    }
                }

                if (!isBatteryUnrestricted) {
                    OutlinedButton(
                        onClick = onRequestBatteryUnrestricted,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, tokens.accentGold.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dhikr_grant_battery_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إلغاء تقييد البطارية", color = tokens.accentGold, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdhkarSectionTabs(
    selectedTab: AdhkarTab,
    adhkarCount: Int,
    hadithCount: Int,
    prophetCount: Int,
    onSelectTab: (AdhkarTab) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isAdhkar = selectedTab == AdhkarTab.ADHKAR_TASBIH
            Surface(
                onClick = { onSelectTab(AdhkarTab.ADHKAR_TASBIH) },
                shape = RoundedCornerShape(15.dp),
                color = if (isAdhkar) tokens.accentGold.copy(alpha = 0.24f) else Color.Transparent,
                border = if (isAdhkar) BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.55f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("tab_adhkar_tasbih")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isAdhkar) tokens.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "الأذكار (${adhkarCount.toArabicIndic()})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isAdhkar) tokens.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val isHadith = selectedTab == AdhkarTab.HADITH_SHARIF
            Surface(
                onClick = { onSelectTab(AdhkarTab.HADITH_SHARIF) },
                shape = RoundedCornerShape(15.dp),
                color = if (isHadith) tokens.accentGold.copy(alpha = 0.24f) else Color.Transparent,
                border = if (isHadith) BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.55f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("tab_hadith_sharif")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                        contentDescription = null,
                        tint = if (isHadith) tokens.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "الأحاديث (${hadithCount.toArabicIndic()})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isHadith) tokens.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            val isProphets = selectedTab == AdhkarTab.PROPHET_STORIES
            Surface(
                onClick = { onSelectTab(AdhkarTab.PROPHET_STORIES) },
                shape = RoundedCornerShape(15.dp),
                color = if (isProphets) tokens.accentGold.copy(alpha = 0.24f) else Color.Transparent,
                border = if (isProphets) BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.55f)) else null,
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("tab_prophet_stories")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = if (isProphets) tokens.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "قصص الأنبياء (${prophetCount.toArabicIndic()})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isProphets) tokens.accentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ContemporaryTasbihSanctuary(
    activeItem: DhikrReminderEntity?,
    allItems: List<DhikrReminderEntity>,
    activeIndex: Int,
    totalTasbihCount: Int,
    autoRotateOnTap: Boolean,
    speakOnTap: Boolean,
    isSpeakingVoice: Boolean,
    onIncrement: () -> Unit,
    onReset: () -> Unit,
    onSelectPrevious: () -> Unit,
    onSelectNext: () -> Unit,
    onSelectItem: (Int) -> Unit,
    onToggleAutoRotate: () -> Unit,
    onToggleSpeakOnTap: () -> Unit,
    onSpeakNow: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val tokens = LocalMiqatTokens.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val density = LocalDensity.current.density
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "tasbih_press_scale"
    )
    val pressTiltX by animateFloatAsState(
        targetValue = if (isPressed) 9f else 0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "tasbih_press_tilt"
    )

    Glass3DCard(
        shape = RoundedCornerShape(28.dp),
        isHighlighted = true,
        elevation = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            MashrabiyaLatticeOverlay(
                modifier = Modifier.matchParentSize(),
                lineColor = tokens.accentGold.copy(alpha = 0.12f)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Glass3DPill {
                            Text(
                                text = activeItem?.title ?: "المسبحة الإلكترونية",
                                style = MaterialTheme.typography.labelLarge,
                                color = tokens.accentGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        if (allItems.isNotEmpty()) {
                            Text(
                                text = "${activeIndex.toArabicIndic()}/${allItems.size.toArabicIndic()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Glass3DIconOrb(
                            size = 38.dp,
                            shape = CircleShape,
                            isHighlighted = isSpeakingVoice,
                            onClick = onSpeakNow,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tasbih_speak_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeakingVoice) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = if (isSpeakingVoice) "إيقاف قراءة الذكر" else "استماع للذكر بصوت",
                                tint = if (isSpeakingVoice) Color(0xFF1A1305) else tokens.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Glass3DIconOrb(
                            size = 38.dp,
                            shape = CircleShape,
                            onClick = onReset,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("tasbih_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "تصفير العداد",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                AnimatedContent(
                    targetState = activeItem?.dhikrText ?: "اللَّهُمَّ صَلِّ وَسَلِّمْ وَبَارِكْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                    transitionSpec = {
                        (fadeIn() + slideInVertically { it / 4 }) togetherWith
                            (fadeOut() + slideOutVertically { -it / 4 })
                    },
                    label = "tasbih_dhikr_text_anim"
                ) { dhikrText ->
                    Text(
                        text = dhikrText,
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                            .testTag("tasbih_active_dhikr_text")
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Navigation arrows + 3D Interactive Faceted Crystal Tasbih Gem
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Glass3DIconOrb(
                        size = 44.dp,
                        shape = CircleShape,
                        onClick = onSelectPrevious,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tasbih_prev_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "الذكر السابق",
                            tint = tokens.accentGold
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Box(
                        modifier = Modifier
                            .size(146.dp)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                scaleX = pressScale
                                scaleY = pressScale
                                rotationX = pressTiltX
                            }
                            .clip(CircleShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = androidx.compose.material3.ripple(color = tokens.accentGold),
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onIncrement()
                                }
                            )
                            .testTag("tasbih_tap_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerR = size.minDimension * 0.45f

                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent),
                                    center = Offset(center.x, center.y + 6.dp.toPx()),
                                    radius = outerR * 1.15f
                                ),
                                radius = outerR * 1.15f,
                                center = Offset(center.x, center.y + 6.dp.toPx())
                            )

                            val side = size.minDimension * 0.68f
                            val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)

                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.28f), tokens.accentGold.copy(alpha = 0.14f))
                                ),
                                topLeft = topLeft,
                                size = Size(side, side)
                            )
                            rotate(degrees = 45f) {
                                drawRect(
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color.White.copy(alpha = 0.24f), tokens.accentGold.copy(alpha = 0.14f))
                                    ),
                                    topLeft = topLeft,
                                    size = Size(side, side)
                                )
                            }

                            for (i in 0 until 8) {
                                val a1 = Math.toRadians((i * 45 - 90).toDouble())
                                val a2 = Math.toRadians(((i + 1) * 45 - 90).toDouble())
                                val p1 = Offset(center.x + (outerR * cos(a1)).toFloat(), center.y + (outerR * sin(a1)).toFloat())
                                val p2 = Offset(center.x + (outerR * cos(a2)).toFloat(), center.y + (outerR * sin(a2)).toFloat())
                                val facetAlpha = when (i) {
                                    0, 7 -> 0.30f
                                    1, 6 -> 0.16f
                                    2, 5 -> 0.06f
                                    else -> 0.02f
                                }
                                val path = Path().apply {
                                    moveTo(center.x, center.y)
                                    lineTo(p1.x, p1.y)
                                    lineTo(p2.x, p2.y)
                                    close()
                                }
                                drawPath(path = path, color = Color.White.copy(alpha = facetAlpha))
                            }

                            val bevelStroke = Brush.linearGradient(
                                colors = listOf(Color.White.copy(alpha = 0.85f), tokens.accentGold, tokens.accentGold.copy(alpha = 0.35f))
                            )
                            drawRect(
                                brush = bevelStroke,
                                topLeft = topLeft,
                                size = Size(side, side),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                            rotate(degrees = 45f) {
                                drawRect(
                                    brush = bevelStroke,
                                    topLeft = topLeft,
                                    size = Size(side, side),
                                    style = Stroke(width = 1.6.dp.toPx())
                                )
                            }
                            drawOval(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.38f), Color.Transparent)
                                ),
                                topLeft = Offset(center.x - outerR * 0.55f, center.y - outerR * 0.72f),
                                size = Size(outerR * 1.1f, outerR * 0.48f)
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = (activeItem?.tasbihCount ?: 0).toArabicIndic(),
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = null,
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "سبّح",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF6E3AE),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Glass3DIconOrb(
                        size = 44.dp,
                        shape = CircleShape,
                        onClick = onSelectNext,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tasbih_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "الذكر التالي",
                            tint = tokens.accentGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "إجمالي التسبيحات: ${totalTasbihCount.toArabicIndic()} • ${allItems.size.toArabicIndic()} ذكر",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentGold
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = autoRotateOnTap,
                        onClick = onToggleAutoRotate,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Autorenew,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("تغيير الذكر كل تسبيحة") },
                        modifier = Modifier.testTag("tasbih_auto_rotate_chip")
                    )
                    FilterChip(
                        selected = speakOnTap,
                        onClick = onToggleSpeakOnTap,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("نطق بالصوت") },
                        modifier = Modifier.testTag("tasbih_voice_on_tap_chip")
                    )
                }

                if (allItems.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(allItems, key = { "quick_${it.id}" }) { item ->
                            FilterChip(
                                selected = activeItem?.id == item.id,
                                onClick = { onSelectItem(item.id) },
                                label = {
                                    Text(
                                        text = item.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("tasbih_quick_chip_${item.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DhikrReminderCard(
    item: DhikrReminderEntity,
    isSelectedForTasbih: Boolean,
    onToggleEnabled: () -> Unit,
    onSelectTasbih: () -> Unit,
    onSpeakNow: () -> Unit,
    onEditSchedule: () -> Unit,
    onTestNow: () -> Unit,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val primaryText = if (isSelectedForTasbih || !tokens.isLight) Color.White else tokens.onBackground
    val secondaryText = if (isSelectedForTasbih) tokens.accentGold else tokens.onSurfaceVariant

    Glass3DCard(
        shape = RoundedCornerShape(20.dp),
        isHighlighted = isSelectedForTasbih,
        elevation = if (isSelectedForTasbih) 12.dp else 7.dp,
        onClick = onSelectTasbih,
        modifier = modifier
            .fillMaxWidth()
            .testTag("dhikr_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold
                    )
                    Text(
                        text = formatDhikrScheduleSummary(item),
                        style = MaterialTheme.typography.labelMedium,
                        color = secondaryText
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (onDelete != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "حذف الذكر",
                                tint = secondaryText
                            )
                        }
                    }
                    Switch(
                        checked = item.isEnabled,
                        onCheckedChange = { onToggleEnabled() },
                        modifier = Modifier.testTag("dhikr_switch_${item.id}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = item.dhikrText,
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = primaryText
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onSpeakNow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dhikr_speak_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = tokens.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("استماع", color = primaryText, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onEditSchedule,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dhikr_schedule_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = tokens.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("الموعد", color = primaryText, maxLines = 1)
                }

                OutlinedButton(
                    onClick = onTestNow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.45f)),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dhikr_test_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = tokens.accentGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تجربة", color = primaryText, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DhikrVoiceProfileSelectorCard(
    selectedProfile: DhikrVoiceProfile,
    isSpeakingVoice: Boolean,
    activeVoiceTitle: String?,
    onSelectProfile: (DhikrVoiceProfile) -> Unit,
    onPreviewProfile: (DhikrVoiceProfile) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    var expanded by remember { mutableStateOf(false) }

    Glass3DCard(
        shape = RoundedCornerShape(22.dp),
        isHighlighted = true,
        elevation = 9.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dhikr_voice_selector_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = !expanded }
                    .padding(vertical = 2.dp)
                    .testTag("dhikr_voice_selector_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(size = 40.dp, isHighlighted = true) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = Color(0xFF1A1305),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "أصوات الأذكار والصلاة على النبي (${DhikrVoiceProfile.entries.size.toArabicIndic()})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                        Text(
                            text = selectedProfile.arabicName,
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.accentGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "إخفاء الأصوات" else "عرض الأصوات",
                    tint = tokens.accentGold
                )
            }

            Glass3DPill(isHighlighted = true) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = tokens.accentGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "عبر قناة المنبه بدون رنين الهاتف • ينطق الذكر فقط بأصوات متنوعة",
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.accentGold
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DhikrVoiceProfile.entries.forEach { profile ->
                        val isSelected = selectedProfile == profile
                        val isPreviewing = isSpeakingVoice && activeVoiceTitle == profile.arabicName
                        Glass3DCard(
                            shape = RoundedCornerShape(14.dp),
                            isHighlighted = isSelected,
                            elevation = if (isSelected) 7.dp else 2.dp,
                            onClick = { onSelectProfile(profile) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dhikr_voice_profile_${profile.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = null,
                                        tint = if (isSelected) tokens.accentGold else tokens.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.arabicName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = tokens.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = profile.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onPreviewProfile(profile) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("dhikr_voice_preview_${profile.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPreviewing) "إيقاف المعاينة" else "معاينة ${profile.arabicName}",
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DhikrScheduleDialog(
    initialTitle: String,
    initialText: String,
    isNewCustom: Boolean,
    initialScheduleType: String,
    initialIntervalMinutes: Int,
    initialHour: Int,
    initialMinute: Int,
    initialVoiceEnabled: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Int, Int, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle) }
    var text by remember { mutableStateOf(initialText) }
    var scheduleType by remember { mutableStateOf(initialScheduleType) }
    var intervalMinutes by remember { mutableIntStateOf(initialIntervalMinutes) }
    var hour by remember { mutableIntStateOf(initialHour) }
    var minute by remember { mutableIntStateOf(initialMinute) }
    var voiceEnabled by remember { mutableStateOf(initialVoiceEnabled) }

    Dialog(onDismissRequest = onDismiss) {
        FadeDialogContent {
            Glass3DCard(
                shape = RoundedCornerShape(26.dp),
                glassOpacityBoost = 0.30f,
                elevation = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isNewCustom) "إضافة ذكر وتحديد موعده" else "تحديد موعد التذكير",
                    style = MaterialTheme.typography.titleLarge,
                    color = LocalMiqatTokens.current.onBackground
                )

                if (isNewCustom) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان الذكر (مثال: الصلاة على النبي ﷺ)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("نص الذكر") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "نوع التوقيت",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = scheduleType == DhikrReminderEntity.SCHEDULE_INTERVAL,
                        onClick = { scheduleType = DhikrReminderEntity.SCHEDULE_INTERVAL },
                        label = { Text("تكرار دوري") }
                    )
                    FilterChip(
                        selected = scheduleType == DhikrReminderEntity.SCHEDULE_DAILY_TIME,
                        onClick = { scheduleType = DhikrReminderEntity.SCHEDULE_DAILY_TIME },
                        label = { Text("وقت يومي محدد") }
                    )
                }

                if (scheduleType == DhikrReminderEntity.SCHEDULE_INTERVAL) {
                    Text(
                        text = "التكرار (من ٥ دقائق إلى ساعتين)",
                        style = MaterialTheme.typography.labelMedium,
                        color = LocalMiqatTokens.current.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DHIKR_INTERVAL_PRESETS_MINUTES.forEach { mins ->
                            FilterChip(
                                selected = intervalMinutes == mins,
                                onClick = { intervalMinutes = mins },
                                label = { Text(formatDhikrIntervalLabel(mins)) },
                                modifier = Modifier.testTag("dhikr_interval_chip_$mins")
                            )
                        }
                    }
                } else {
                    val displayHour12 = com.example.domain.prayer.PrayerTimesCalculator.to12Hour(hour)
                    val isPm = hour >= 12
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("الساعة (١٢)", style = MaterialTheme.typography.labelSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = {
                                        val next12 = if (displayHour12 <= 1) 12 else displayHour12 - 1
                                        hour = if (isPm) (if (next12 == 12) 12 else next12 + 12) else (if (next12 == 12) 0 else next12)
                                    }) { Text("-") }
                                    Text(
                                        text = String.format(Locale.US, "%02d", displayHour12),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = {
                                        val next12 = if (displayHour12 >= 12) 1 else displayHour12 + 1
                                        hour = if (isPm) (if (next12 == 12) 12 else next12 + 12) else (if (next12 == 12) 0 else next12)
                                    }) { Text("+") }
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("الدقيقة", style = MaterialTheme.typography.labelSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(onClick = { minute = (minute + 55) % 60 }) { Text("-") }
                                    Text(
                                        text = String.format(Locale.US, "%02d", minute),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = { minute = (minute + 5) % 60 }) { Text("+") }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                        ) {
                            FilterChip(
                                selected = !isPm,
                                onClick = { if (isPm) hour -= 12 },
                                label = { Text("صباحاً (ص)") }
                            )
                            FilterChip(
                                selected = isPm,
                                onClick = { if (!isPm) hour += 12 },
                                label = { Text("مساءً (م)") }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "نطق الذكر بالصوت عند التذكير",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "يقرأ الذكر مسموعاً تلقائياً مع التنبيه",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalMiqatTokens.current.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = voiceEnabled,
                        onCheckedChange = { voiceEnabled = it },
                        modifier = Modifier.testTag("dhikr_voice_enabled_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isNewCustom || text.isNotBlank(),
                        onClick = {
                            onSave(title, text, scheduleType, intervalMinutes, hour, minute, voiceEnabled)
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ الموعد")
                    }
                }
            }
        }
        }
    }
}
