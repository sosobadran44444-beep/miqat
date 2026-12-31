package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.preferences.UserPreferencesState
import com.example.ui.theme.LocalMiqatTokens
import com.example.update.AppReleaseChangelog
import com.example.update.AppUpdateUiState
import com.google.android.play.core.appupdate.AppUpdateInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutoUpdateAvailableBanner(
    updateState: AppUpdateUiState,
    lastSeenVersionCode: Int,
    onCheckUpdatesNow: () -> Unit,
    onStartPlayUpdate: (AppUpdateInfo) -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onOpenRemoteRelease: (String) -> Unit,
    onAcknowledgeNewVersion: (Int) -> Unit,
    onOpenUpdatesSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val hasUnreadLocalUpdate = BuildConfig.VERSION_CODE > lastSeenVersionCode
    val hasActiveRemoteUpdate = updateState is AppUpdateUiState.PlayUpdateAvailable ||
        updateState is AppUpdateUiState.PlayDownloading ||
        updateState is AppUpdateUiState.PlayDownloadedReady ||
        updateState is AppUpdateUiState.RemoteReleaseAvailable

    AnimatedVisibility(
        visible = hasActiveRemoteUpdate || hasUnreadLocalUpdate,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Glass3DCard(
            shape = RoundedCornerShape(20.dp),
            elevation = 10.dp,
            isHighlighted = true,
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("auto_update_banner")
        ) {
            when (updateState) {
                is AppUpdateUiState.PlayUpdateAvailable -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Glass3DIconOrb(size = 40.dp, shape = CircleShape, isHighlighted = true) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = Color(0xFF1A1305),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "يتوفر تحديث جديد للتطبيق",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "إصدار جديد جاهز عبر Google Play (${updateState.availableVersionCode.toArabicIndic()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = { onStartPlayUpdate(updateState.appUpdateInfo) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentGold,
                                contentColor = Color(0xFF1B1404)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("banner_install_play_update")
                        ) {
                            Text("تحديث", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is AppUpdateUiState.PlayDownloading -> {
                    val progress = (updateState.bytesDownloaded.toFloat() / updateState.totalBytes.toFloat())
                        .coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDownload,
                                contentDescription = null,
                                tint = tokens.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "جاري تنزيل التحديث تلقائياً (${(progress * 100).toInt().toArabicIndic()}٪)…",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            color = tokens.accentGold,
                            trackColor = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                is AppUpdateUiState.PlayDownloadedReady -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Glass3DIconOrb(size = 40.dp, shape = CircleShape, isHighlighted = true) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = Color(0xFF1A1305),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "التحديث جاهز للتثبيت",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "أعد تشغيل التطبيق لتطبيق المزايا الجديدة فوراً",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Button(
                            onClick = onCompletePlayUpdate,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentGold,
                                contentColor = Color(0xFF1B1404)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("banner_restart_to_update")
                        ) {
                            Text("تثبيت", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                is AppUpdateUiState.RemoteReleaseAvailable -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Glass3DIconOrb(size = 40.dp, shape = CircleShape, isHighlighted = true) {
                            Icon(
                                imageVector = Icons.Rounded.NewReleases,
                                contentDescription = null,
                                tint = Color(0xFF1A1305),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "يتوفر الإصدار ${updateState.versionName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = updateState.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = { onOpenRemoteRelease(updateState.releaseUrl) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = tokens.accentGold,
                                contentColor = Color(0xFF1B1404)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("banner_open_remote_update")
                        ) {
                            Text("تحديث", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                else -> {
                    val latest = AppReleaseChangelog.latestEntry()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Glass3DIconOrb(size = 34.dp, shape = CircleShape, isHighlighted = true) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFF1A1305),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "تم التحديث إلى الإصدار ${BuildConfig.VERSION_NAME}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = latest.title,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = tokens.accentGold
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onAcknowledgeNewVersion(BuildConfig.VERSION_CODE) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "إخفاء",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "• ${latest.highlights.firstOrNull().orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onAcknowledgeNewVersion(BuildConfig.VERSION_CODE)
                                    onCheckUpdatesNow()
                                    onOpenUpdatesSettings()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentGold,
                                    contentColor = Color(0xFF1B1404)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("banner_check_updates_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("بحث عن تحديثات", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onAcknowledgeNewVersion(BuildConfig.VERSION_CODE) },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("حسناً", color = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppUpdatesSettingsSection(
    prefs: UserPreferencesState,
    updateState: AppUpdateUiState,
    onCheckForUpdates: () -> Unit,
    onStartPlayUpdate: (AppUpdateInfo) -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onOpenReleaseUrl: (String) -> Unit,
    onSaveCustomFeedUrl: (String) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    var showFeedConfig by remember { mutableStateOf(prefs.customUpdateFeedUrl.isNotBlank()) }
    var feedInput by remember(prefs.customUpdateFeedUrl) { mutableStateOf(prefs.customUpdateFeedUrl) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Version Summary + Primary "بحث عن تحديثات" Button
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = tokens.activeCardStart.copy(alpha = 0.35f),
            border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Glass3DIconOrb(size = 42.dp, shape = CircleShape, isHighlighted = true) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = Color(0xFF1A1305),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "تحديثات التطبيق التلقائية",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.onBackground
                            )
                            Text(
                                text = "الإصدار الحالي: ${BuildConfig.VERSION_NAME} • البناء ${BuildConfig.VERSION_CODE.toArabicIndic()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.accentGold,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Button(
                    onClick = onCheckForUpdates,
                    enabled = updateState !is AppUpdateUiState.Checking,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentGold,
                        contentColor = Color(0xFF1B1404)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("check_for_updates_button")
                ) {
                    if (updateState is AppUpdateUiState.Checking) {
                        CircularProgressIndicator(
                            color = Color(0xFF1B1404),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري البحث عن تحديثات…", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("بحث عن تحديثات", fontWeight = FontWeight.Bold)
                    }
                }

                UpdateStateDetailPanel(
                    updateState = updateState,
                    lastCheckEpochMs = prefs.lastUpdateCheckEpochMs,
                    onStartPlayUpdate = onStartPlayUpdate,
                    onCompletePlayUpdate = onCompletePlayUpdate,
                    onOpenReleaseUrl = onOpenReleaseUrl
                )
            }
        }

        // Configurable GitHub Releases / Manifest Link for Automatic Remote Checks
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = tokens.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showFeedConfig = !showFeedConfig }
                        .padding(vertical = 4.dp)
                        .testTag("toggle_update_source_config"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "ربط مصدر التحديثات (GitHub / رابط JSON)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.onBackground
                            )
                            Text(
                                text = if (prefs.customUpdateFeedUrl.isNotBlank()) {
                                    "مربوط: ${prefs.customUpdateFeedUrl}"
                                } else {
                                    "اختياري: للفحص التلقائي عند النشر خارج متجر Play"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = if (showFeedConfig) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (showFeedConfig) "إخفاء" else "عرض",
                        tint = tokens.accentGold
                    )
                }

                AnimatedVisibility(visible = showFeedConfig) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = feedInput,
                            onValueChange = { feedInput = it },
                            label = { Text("اسم المستودع (user/repo) أو رابط JSON") },
                            placeholder = { Text("مثال: username/miqat-app أو https://.../version.json") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_feed_url_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSaveCustomFeedUrl(feedInput)
                                    onShowMessage(
                                        if (feedInput.isBlank()) "تم مسح رابط التحديثات المخصص" else "تم حفظ المصدر وجاري الفحص…"
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = tokens.accentGold,
                                    contentColor = Color(0xFF1B1404)
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("save_update_feed_button")
                            ) {
                                Text("حفظ وفحص الآن", fontWeight = FontWeight.Bold)
                            }
                            if (feedInput.isNotBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        feedInput = ""
                                        onSaveCustomFeedUrl("")
                                        onShowMessage("تم إزالة الرابط المخصص")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text("مسح")
                                }
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Built-in Automatic Changelog Section
        Text(
            text = "سجل التحديثات والمزايا المضافة",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = tokens.accentGold
        )
        AppReleaseChangelog.entries.forEach { release ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = tokens.surfaceVariant.copy(alpha = 0.34f),
                border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = release.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = tokens.onBackground
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = tokens.accentGold.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = "v${release.versionName}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    release.highlights.forEach { item ->
                        Text(
                            text = "• $item",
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
private fun UpdateStateDetailPanel(
    updateState: AppUpdateUiState,
    lastCheckEpochMs: Long,
    onStartPlayUpdate: (AppUpdateInfo) -> Unit,
    onCompletePlayUpdate: () -> Unit,
    onOpenReleaseUrl: (String) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    when (updateState) {
        AppUpdateUiState.Idle -> {
            if (lastCheckEpochMs > 0L) {
                val formatted = remember(lastCheckEpochMs) {
                    SimpleDateFormat("d MMM • hh:mm a", Locale.forLanguageTag("ar")).format(Date(lastCheckEpochMs))
                }
                Text(
                    text = "آخر فحص تلقائي: $formatted",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.onSurfaceVariant
                )
            } else {
                Text(
                    text = "اضغط «بحث عن تحديثات» للتحقق من توفر إصدار أحدث",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.onSurfaceVariant
                )
            }
        }

        AppUpdateUiState.Checking -> Unit

        is AppUpdateUiState.PlayUpdateAvailable -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.accentGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, tokens.accentGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "يتوفر تحديث رسمي عبر Google Play (بناء ${updateState.availableVersionCode.toArabicIndic()})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Button(
                        onClick = { onStartPlayUpdate(updateState.appUpdateInfo) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGold,
                            contentColor = Color(0xFF1B1404)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("تثبيت التحديث الآن", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        is AppUpdateUiState.PlayDownloading -> {
            val progress = (updateState.bytesDownloaded.toFloat() / updateState.totalBytes.toFloat())
                .coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "جاري التنزيل من Google Play: ${(progress * 100).toInt().toArabicIndic()}٪",
                    style = MaterialTheme.typography.labelMedium,
                    color = tokens.accentGold
                )
                LinearProgressIndicator(
                    progress = { progress },
                    color = tokens.accentGold,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        is AppUpdateUiState.PlayDownloadedReady -> {
            Button(
                onClick = onCompletePlayUpdate,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tokens.accentGold,
                    contentColor = Color(0xFF1B1404)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("إعادة تشغيل التطبيق لتثبيت التحديث", fontWeight = FontWeight.Bold)
            }
        }

        is AppUpdateUiState.RemoteReleaseAvailable -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.accentGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, tokens.accentGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "تحديث جديد متاح (${updateState.versionName}) عبر ${updateState.sourceLabel}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.onBackground
                    )
                    Text(
                        text = updateState.releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.onSurfaceVariant
                    )
                    Button(
                        onClick = { onOpenReleaseUrl(updateState.releaseUrl) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGold,
                            contentColor = Color(0xFF1B1404)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فتح صفحة التحديث والتحميل", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        is AppUpdateUiState.UpToDate -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "لديك أحدث إصدار (${updateState.currentVersionName}) • مصدر الفحص: ${updateState.sourceLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.onBackground
                )
            }
        }

        is AppUpdateUiState.SourceSetupNeeded -> {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.NewReleases,
                    contentDescription = null,
                    tint = tokens.accentGold,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = updateState.detailMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.onSurfaceVariant
                )
            }
        }

        is AppUpdateUiState.Error -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = updateState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFDE68A)
                )
            }
        }
    }
}
