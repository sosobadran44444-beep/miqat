package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOn
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.alarm.MiqatNotificationHelper
import com.example.audio.AdhanLibraryState
import com.example.data.preferences.UserPreferencesState
import com.example.domain.model.AdhanVoice
import com.example.domain.model.PrayerAlertConfig
import com.example.domain.model.PrayerAlertMode
import com.example.domain.model.PrayerType
import com.example.ui.theme.LocalMiqatTokens

@Composable
fun NotificationPermissionReadinessBanner(
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val tokens = LocalMiqatTokens.current

    var refreshTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasNotification = remember(refreshTick) {
        MiqatNotificationHelper.hasNotificationPermission(context)
    }
    val hasExactAlarm = remember(refreshTick) {
        MiqatNotificationHelper.hasExactAlarmPermission(context)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshTick++
        if (granted) {
            onShowMessage("تم تفعيل إذن الإشعارات بنجاح")
        } else {
            onShowMessage("لم يتم منح إذن الإشعارات؛ يمكنك تفعيله من إعدادات النظام")
        }
    }

    if (hasNotification && hasExactAlarm) return

    Glass3DCard(
        shape = RoundedCornerShape(20.dp),
        isHighlighted = true,
        elevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("permission_readiness_banner")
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
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = Color(0xFF1A1204),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تأمين دقة تنبيهات الأذان",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Text(
                        text = "لتصلك إشعارات الأذان والتنبيه المبكر في وقتها تماماً حتى عند قفل الشاشة:",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!hasNotification && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Button(
                        onClick = {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGold,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grant_notification_permission_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("السماح بالإشعارات", fontWeight = FontWeight.Bold)
                    }
                }

                if (!hasExactAlarm) {
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    MiqatNotificationHelper.createExactAlarmSettingsIntent(context)
                                )
                            }.onFailure {
                                onShowMessage("افتح إعدادات التطبيق لتفعيل المنبهات والتذكيرات")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, tokens.accentGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("grant_exact_alarm_button")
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
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PrayerAlertCustomizerDialog(
    prayerType: PrayerType,
    currentConfig: PrayerAlertConfig,
    defaultPreAdhanMinutes: Int,
    onSave: (PrayerAlertConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    var enabled by remember(prayerType, currentConfig) { mutableStateOf(currentConfig.enabled) }
    var alertMode by remember(prayerType, currentConfig) { mutableStateOf(currentConfig.alertMode) }
    var preOverride by remember(prayerType, currentConfig) { mutableStateOf(currentConfig.preAdhanMinutesOverride) }

    Dialog(onDismissRequest = onDismiss) {
        FadeDialogContent {
            Glass3DCard(
                shape = RoundedCornerShape(24.dp),
                elevation = 18.dp,
                glassOpacityBoost = 0.14f,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("prayer_alert_customizer_dialog_${prayerType.name.lowercase()}")
            ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Glass3DIconOrb(size = 42.dp, isHighlighted = true) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = Color(0xFF1A1204),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "تنبيه صلاة ${prayerType.arabicName}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                        Text(
                            text = "خصص صوت الأذان والتنبيه المبكر لهذه الصلاة",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تفعيل التنبيه لهذه الصلاة",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Switch(
                        checked = enabled && alertMode != PrayerAlertMode.SILENT,
                        onCheckedChange = { checked ->
                            enabled = checked
                            if (checked && alertMode == PrayerAlertMode.SILENT) {
                                alertMode = PrayerAlertMode.FULL_ADHAN
                            } else if (!checked) {
                                alertMode = PrayerAlertMode.SILENT
                            }
                        },
                        modifier = Modifier.testTag("dialog_prayer_enabled_switch")
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "نمط التنبيه عند دخول الوقت",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrayerAlertMode.entries.forEach { mode ->
                        val isSelected = alertMode == mode
                        Glass3DCard(
                            shape = RoundedCornerShape(14.dp),
                            isHighlighted = isSelected,
                            elevation = if (isSelected) 8.dp else 2.dp,
                            onClick = {
                                alertMode = mode
                                enabled = mode != PrayerAlertMode.SILENT
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dialog_mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = when (mode) {
                                            PrayerAlertMode.FULL_ADHAN -> Icons.AutoMirrored.Rounded.VolumeUp
                                            PrayerAlertMode.NOTIFICATION_ONLY -> Icons.Rounded.NotificationsActive
                                            PrayerAlertMode.SILENT -> Icons.AutoMirrored.Rounded.VolumeOff
                                        },
                                        contentDescription = null,
                                        tint = if (isSelected) tokens.accentGold else tokens.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = mode.arabicName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = tokens.onBackground
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "محدد",
                                        tint = tokens.accentGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (enabled && alertMode != PrayerAlertMode.SILENT) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = "تنبيه مبكر قبل الأذان",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold
                    )
                    val defaultText = if (defaultPreAdhanMinutes > 0) {
                        "الافتراضي (${defaultPreAdhanMinutes.toArabicIndic()} د)"
                    } else {
                        "الافتراضي (بدون)"
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = preOverride == null,
                            onClick = { preOverride = null },
                            label = { Text(defaultText) }
                        )
                        listOf(0, 5, 10, 15).forEach { mins ->
                            FilterChip(
                                selected = preOverride == mins,
                                onClick = { preOverride = mins },
                                label = {
                                    Text(if (mins == 0) "بدون" else "قبل ${mins.toArabicIndic()} د")
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = tokens.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(
                                PrayerAlertConfig(
                                    enabled = enabled && alertMode != PrayerAlertMode.SILENT,
                                    alertMode = alertMode,
                                    preAdhanMinutesOverride = preOverride
                                )
                            )
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGold,
                            contentColor = Color(0xFF1A1204)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("dialog_save_prayer_alert_button")
                    ) {
                        Text("حفظ التنبيه", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdhanNotificationsSettingsSection(
    prefs: UserPreferencesState,
    libraryState: AdhanLibraryState,
    isAdhanPlaying: Boolean,
    activeVoiceName: String?,
    onAdhanSoundEnabledChanged: (Boolean) -> Unit,
    onRespectSilentModeChanged: (Boolean) -> Unit,
    onDedicatedFajrChanged: (Boolean) -> Unit,
    onDefaultPreAdhanMinutesSelected: (Int) -> Unit,
    onSelectVoice: (AdhanVoice) -> Unit,
    onPreviewVoice: (AdhanVoice) -> Unit,
    onStopVoicePreview: () -> Unit,
    onDownloadVoice: (AdhanVoice) -> Unit,
    onDeleteVoice: (AdhanVoice) -> Unit,
    onUpdatePrayerConfig: (PrayerType, PrayerAlertConfig) -> Unit,
    onTestAdhan: () -> Unit,
    onTestPreAdhan: () -> Unit,
    onStopAdhan: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    var editingPrayer by remember { mutableStateOf<PrayerType?>(null) }

    editingPrayer?.let { targetPrayer ->
        PrayerAlertCustomizerDialog(
            prayerType = targetPrayer,
            currentConfig = prefs.alertConfigFor(targetPrayer),
            defaultPreAdhanMinutes = prefs.defaultPreAdhanMinutes,
            onSave = { updated -> onUpdatePrayerConfig(targetPrayer, updated) },
            onDismiss = { editingPrayer = null }
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        NotificationPermissionReadinessBanner(onShowMessage = onShowMessage)

        // Master Adhan Sound Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.adhan_enabled_label),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground
                )
                Text(
                    text = "تشغيل صوت الأذان وإظهار إشعار \"بعد إذنك سيب اللي في إيدك وقوم صلّي ♥\" عند دخول الصلاة",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = prefs.adhanSoundEnabled,
                onCheckedChange = onAdhanSoundEnabledChanged,
                modifier = Modifier.testTag("settings_adhan_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Optional Silent Mode Respect Switch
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
                    imageVector = Icons.Rounded.DoNotDisturbOn,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "احترام الوضع الصامت والاهتزاز",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Text(
                        text = if (prefs.respectSilentMode) {
                            "مفعّل: يُكتم صوت الأذان إذا كان الهاتف صامتاً أو اهتزازاً"
                        } else {
                            "إيقاف (افتراضي): يعمل صوت الأذان دائماً حتى لو الهاتف صامتاً"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = prefs.respectSilentMode,
                onCheckedChange = onRespectSilentModeChanged,
                modifier = Modifier.testTag("settings_respect_silent_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Dedicated Fajr Tone Toggle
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
                    imageVector = Icons.Rounded.WbTwilight,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "أذان الفجر المخصص (الصلاة خير من النوم)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Text(
                        text = "تفضيل نسخة الفجر لصوت المؤذن عند أذان صلاة الفجر",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = prefs.useDedicatedFajrAdhan,
                onCheckedChange = onDedicatedFajrChanged,
                modifier = Modifier.testTag("settings_dedicated_fajr_switch")
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Default Pre-Adhan Early Reminder Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "التنبيه المبكر قبل الأذان",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = tokens.onBackground
                )
            }
            Text(
                text = "إشعار تمهيدي قبل دخول الوقت للاستعداد والوضوء (يمكن تغييره لكل صلاة)",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(0, 5, 10, 15).forEach { mins ->
                    FilterChip(
                        selected = prefs.defaultPreAdhanMinutes == mins,
                        onClick = { onDefaultPreAdhanMinutesSelected(mins) },
                        label = {
                            Text(
                                text = if (mins == 0) "بدون تنبيه مبكر" else "قبل ${mins.toArabicIndic()} دقائق"
                            )
                        },
                        modifier = Modifier.testTag("pre_adhan_chip_$mins")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Muezzin Adhan Voice Library (with Offline Download & Live Preview)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "مكتبة أصوات الأذان (${AdhanVoice.entries.size.toArabicIndic()} صوتاً عبر منبه الهاتف وبدون نت)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.accentGold
            )
            Text(
                text = "تعمل جميع أصوات الأذان والتنبيه المبكر والأذكار تلقائياً عبر قناة منبه الهاتف (وليس الوسائط) مع دعم نغمة منبه جهازك",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.onSurfaceVariant
            )

            AdhanVoice.entries.forEach { voice ->
                val isSelected = prefs.selectedAdhanVoice == voice
                val isDownloaded = libraryState.isDownloaded(voice)
                val isDownloading = libraryState.isDownloading(voice)
                val isPreviewing = libraryState.isPreviewing(voice)
                val isBuffering = isPreviewing && libraryState.isPreviewBuffering

                Glass3DCard(
                    shape = RoundedCornerShape(16.dp),
                    isHighlighted = isSelected,
                    elevation = if (isSelected) 9.dp else 3.dp,
                    onClick = { onSelectVoice(voice) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("adhan_voice_card_${voice.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Glass3DIconOrb(
                                size = 34.dp,
                                shape = CircleShape,
                                isHighlighted = isSelected
                            ) {
                                Icon(
                                    imageVector = if (isSelected) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = if (isSelected) Color(0xFF1A1204) else tokens.accentGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = voice.arabicName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = voice.muezzinName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Glass3DPill(isHighlighted = isDownloaded) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isDownloaded) {
                                                Icons.Rounded.CloudDone
                                            } else {
                                                Icons.Rounded.CloudDownload
                                            },
                                            contentDescription = null,
                                            tint = tokens.accentGold,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = when {
                                                voice.usesPhoneAlarmRingtone -> "نغمة منبه جهازك الرسمية • عبر قناة المنبه"
                                                voice.isBundledOfflineOnly -> "أذان كامل مدمج • يعمل دائماً بدون نت"
                                                isDownloaded -> "محفوظ • يعمل بدون نت"
                                                else -> "أذان كامل مدمج • اضغط تحميل لتسجيل المؤذن"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isDownloaded) tokens.accentGold else tokens.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (isPreviewing) onStopVoicePreview() else onPreviewVoice(voice)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("preview_voice_${voice.name.lowercase()}")
                            ) {
                                if (isBuffering) {
                                    CircularProgressIndicator(
                                        color = tokens.accentGold,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPreviewing) {
                                            "إيقاف معاينة ${voice.arabicName}"
                                        } else {
                                            "معاينة ${voice.arabicName}"
                                        },
                                        tint = tokens.accentGold
                                    )
                                }
                            }

                            if (!voice.isBundledOfflineOnly) {
                                if (isDownloading) {
                                    CircularProgressIndicator(
                                        color = tokens.accentGold,
                                        strokeWidth = 2.2.dp,
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp)
                                            .size(20.dp)
                                    )
                                } else if (isDownloaded) {
                                    IconButton(
                                        onClick = {
                                            onDeleteVoice(voice)
                                            onShowMessage("تم حذف الصوت المحفوظ من الجهاز")
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("delete_voice_${voice.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف ${voice.arabicName} من التحميلات",
                                            tint = tokens.onSurfaceVariant
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { onDownloadVoice(voice) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("download_voice_${voice.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDownload,
                                            contentDescription = "تحميل ${voice.arabicName} بدون نت",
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

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Per-Prayer Quick Customizer Matrix
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "تخصيص التنبيهات لكل صلاة",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = tokens.accentGold
            )
            UserPreferencesState.alertablePrayers.forEach { prayerType ->
                val cfg = prefs.alertConfigFor(prayerType)
                val lead = cfg.effectivePreAdhanMinutes(prefs.defaultPreAdhanMinutes)
                val summary = buildString {
                    append(
                        if (cfg.isPrayerAlarmActive()) cfg.alertMode.shortLabel else "صامت"
                    )
                    if (cfg.isPrayerAlarmActive() && lead > 0) {
                        append(" • قبل ${lead.toArabicIndic()} د")
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { editingPrayer = prayerType }
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                        .testTag("settings_prayer_rule_${prayerType.name.lowercase()}"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (cfg.isPrayerAlarmActive()) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = null,
                            tint = if (cfg.isPrayerAlarmActive()) tokens.accentGold else tokens.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = prayerType.arabicName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                    }
                    Glass3DPill(isHighlighted = cfg.isPrayerAlarmActive()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cfg.isPrayerAlarmActive()) tokens.accentGold else tokens.onSurfaceVariant
                            )
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "تعديل تنبيه ${prayerType.arabicName}",
                                tint = tokens.accentGold,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        // Test Controls
        if (isAdhanPlaying) {
            Button(
                onClick = onStopAdhan,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = activeVoiceName?.let { "إيقاف ($it)" }
                        ?: stringResource(id = R.string.stop_adhan_button)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTestAdhan,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_test_adhan_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تجربة الأذان")
                }

                OutlinedButton(
                    onClick = {
                        onTestPreAdhan()
                        onShowMessage("تم إرسال إشعار التنبيه المبكر التجريبي")
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_test_pre_adhan_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تنبيه مبكر")
                }
            }
        }
    }
}
