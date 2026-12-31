package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.QuranAudioFormatters
import com.example.audio.QuranAudioState
import com.example.data.local.QuranSeedData
import com.example.domain.model.QuranReciter
import com.example.domain.model.QuranRepeatMode
import com.example.domain.model.QuranSleepTimerOption
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens
import kotlin.math.roundToInt

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "quran_eq_transition")
    val h1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 560, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_3"
    )
    val h4 by transition.animateFloat(
        initialValue = 0.70f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_4"
    )
    val heights = if (isPlaying) listOf(h1, h2, h3, h4) else listOf(0.28f, 0.45f, 0.32f, 0.24f)

    Row(
        modifier = modifier.height(20.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        heights.forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height((20f * fraction).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor)
            )
        }
    }
}

/**
 * Compact floating mini-player bar shown across top-level screens or inside the Quran screen
 * whenever a recitation is playing, paused, or buffering.
 */
@Composable
fun QuranGlobalMiniPlayerBar(
    audioState: QuranAudioState,
    onOpenFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextSurah: () -> Unit,
    onPreviousSurah: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val isOffline = audioState.isPlayingOfflineFile || audioState.isUsingOfflineTts

    Glass3DCard(
        shape = RoundedCornerShape(22.dp),
        isHighlighted = true,
        elevation = 16.dp,
        glassOpacityBoost = 0.16f,
        onClick = onOpenFullPlayer,
        modifier = modifier
            .fillMaxWidth()
            .testTag("quran_global_mini_player")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(size = 40.dp, isHighlighted = true) {
                        if (audioState.isPlaying) {
                            AnimatedEqualizerBars(
                                isPlaying = true,
                                barColor = Color(0xFF1A1305)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = Color(0xFF1A1305),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = audioState.surahNameArabic.ifBlank { "تلاوة القرآن الكريم" },
                            fontFamily = AmiriFontFamily,
                            fontSize = 18.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (isOffline) Icons.Rounded.WifiOff else Icons.Rounded.Wifi,
                                contentDescription = null,
                                tint = if (isOffline) Color(0xFF34D399) else tokens.accentGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = when {
                                    audioState.isBuffering -> "جاري التحضير • ${audioState.reciter.arabicName}"
                                    audioState.isUsingOfflineTts -> "قراءة محلية • آية ${(audioState.activeAyahNumber ?: 1).toArabicIndic()}"
                                    audioState.isPlayingOfflineFile -> "بدون إنترنت • ${audioState.reciter.arabicName}"
                                    else -> audioState.reciter.arabicName
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPreviousSurah,
                        modifier = Modifier.testTag("mini_player_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "السورة السابقة",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    if (audioState.isBuffering) {
                        Box(
                            modifier = Modifier.size(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = tokens.accentGold,
                                strokeWidth = 2.2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = onTogglePlayPause,
                            modifier = Modifier.testTag("mini_player_play_pause")
                        ) {
                            Icon(
                                imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = tokens.accentGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onNextSurah,
                        modifier = Modifier.testTag("mini_player_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "السورة التالية",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("mini_player_close")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق المشغّل",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (audioState.durationMs > 0) {
                val progress = (audioState.positionMs.toFloat() / audioState.durationMs.toFloat())
                    .coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = tokens.accentGold,
                    trackColor = Color.White.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }
        }
    }
}

/**
 * Full-featured modal audio player sheet with seekbar, skip ±10s, next/previous Surah,
 * repeat/auto-next modes, speed selector, sleep timer countdown, live reciter switching,
 * offline download control, and quick open-in-Mushaf action.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranAdvancedPlayerSheet(
    audioState: QuranAudioState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Int) -> Unit,
    onSeekRelative: (Int) -> Unit,
    onNextSurah: () -> Unit,
    onPreviousSurah: () -> Unit,
    onCycleRepeatMode: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onSelectSleepTimer: (QuranSleepTimerOption) -> Unit,
    onSelectReciter: (QuranReciter) -> Unit,
    onDownloadCurrentSurah: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteCurrentDownload: () -> Unit,
    onOpenDownloadsManager: () -> Unit,
    onOpenInMushaf: (Int) -> Unit,
    onStop: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeSurahNum = audioState.surahNumber ?: 1
    val activeSurahMeta = remember(activeSurahNum) {
        QuranSeedData.allSurahs.getOrNull(activeSurahNum - 1)
    }
    val isCurrentDownloaded = audioState.isDownloaded(activeSurahNum, audioState.reciter)
    val isCurrentDownloading = audioState.isDownloading(activeSurahNum, audioState.reciter)

    var showSpeedPanel by remember { mutableStateOf(false) }
    var showSleepPanel by remember { mutableStateOf(false) }
    var showReciterPanel by remember { mutableStateOf(false) }

    var isDraggingSlider by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableFloatStateOf(audioState.positionMs.toFloat()) }

    LaunchedEffect(audioState.positionMs, isDraggingSlider) {
        if (!isDraggingSlider) {
            dragPositionMs = audioState.positionMs.toFloat()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A1D17),
        contentColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(44.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(tokens.accentGold.copy(alpha = 0.5f))
            )
        }
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("adv_player_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق المشغّل",
                            tint = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Text(
                        text = "مشغّل التلاوة المتقدّم",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold
                    )

                    IconButton(
                        onClick = onOpenDownloadsManager,
                        modifier = Modifier.testTag("adv_player_downloads_manager_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storage,
                            contentDescription = "إدارة التنزيلات",
                            tint = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }

                // Artistic Emblem Card
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, tokens.accentGold.copy(alpha = 0.45f)),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF173D31),
                                        Color(0xFF0D251E)
                                    )
                                )
                            )
                            .padding(vertical = 22.dp, horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = tokens.accentGold.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.5f)),
                                modifier = Modifier.size(72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    AnimatedEqualizerBars(
                                        isPlaying = audioState.isPlaying,
                                        barColor = tokens.accentGold
                                    )
                                }
                            }

                            Text(
                                text = audioState.surahNameArabic.ifBlank {
                                    activeSurahMeta?.nameArabic ?: "سورة الفاتحة"
                                },
                                fontFamily = AmiriFontFamily,
                                fontSize = 36.sp,
                                lineHeight = 48.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )

                            val metaLabel = buildString {
                                activeSurahMeta?.let {
                                    append(if (it.revelationType == "Meccan") "مكية" else "مدنية")
                                    append(" • ")
                                    append("${it.ayahCount.toArabicIndic()} آية")
                                    append(" • ")
                                }
                                append("سورة رقم ${activeSurahNum.toArabicIndic()}")
                            }
                            Text(
                                text = metaLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )

                            // Status pill (Offline MP3 / Online Stream / Local TTS)
                            val isOffline = audioState.isPlayingOfflineFile || audioState.isUsingOfflineTts
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isOffline) {
                                    Color(0xFF064E3B).copy(alpha = 0.85f)
                                } else {
                                    tokens.accentGold.copy(alpha = 0.18f)
                                },
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isOffline) Color(0xFF34D399) else tokens.accentGold.copy(alpha = 0.55f)
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isOffline) Icons.Rounded.CloudDone else Icons.Rounded.Wifi,
                                        contentDescription = null,
                                        tint = if (isOffline) Color(0xFF34D399) else tokens.accentGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = when {
                                            audioState.isBuffering -> "جاري الاتصال والتحضير…"
                                            audioState.isUsingOfflineTts -> "قراءة محلية بدون إنترنت"
                                            audioState.isPlayingOfflineFile -> "تلاوة محفوظة • بدون إنترنت"
                                            else -> "بث مباشر أونلاين"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOffline) Color(0xFF6EE7B7) else tokens.accentGold
                                    )
                                }
                            }
                        }
                    }
                }

                // Reciter Picker Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.35f)),
                    onClick = { showReciterPanel = !showReciterPanel },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("adv_player_reciter_button")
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = tokens.accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = audioState.reciter.arabicName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = if (showReciterPanel) "إخفاء القراء" else "تغيير القارئ",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold
                        )
                    }
                }

                AnimatedVisibility(visible = showReciterPanel) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(QuranReciter.entries, key = { it.name }) { reciter ->
                            FilterChip(
                                selected = audioState.reciter == reciter,
                                onClick = {
                                    onSelectReciter(reciter)
                                    showReciterPanel = false
                                },
                                label = { Text(reciter.arabicName, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = tokens.accentGold,
                                    selectedLabelColor = Color(0xFF1A1305)
                                ),
                                modifier = Modifier.testTag("adv_reciter_chip_${reciter.name.lowercase()}")
                            )
                        }
                    }
                }

                // Seekbar & Timestamps
                Column(modifier = Modifier.fillMaxWidth()) {
                    val safeDuration = audioState.durationMs.coerceAtLeast(1)
                    val shownPosMs = if (isDraggingSlider) {
                        dragPositionMs.roundToInt().coerceIn(0, safeDuration)
                    } else {
                        audioState.positionMs.coerceIn(0, safeDuration)
                    }
                    Slider(
                        value = if (audioState.durationMs > 0) {
                            (shownPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        },
                        onValueChange = { fraction ->
                            if (!audioState.isUsingOfflineTts && audioState.durationMs > 0) {
                                isDraggingSlider = true
                                dragPositionMs = fraction * safeDuration
                            }
                        },
                        onValueChangeFinished = {
                            if (isDraggingSlider) {
                                isDraggingSlider = false
                                onSeekTo(dragPositionMs.roundToInt())
                            }
                        },
                        enabled = !audioState.isUsingOfflineTts && audioState.durationMs > 0,
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.accentGold,
                            activeTrackColor = tokens.accentGold,
                            inactiveTrackColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("adv_player_seek_slider")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (audioState.isUsingOfflineTts) {
                                "آية ${audioState.positionMs.toArabicIndic()}"
                            } else {
                                QuranAudioFormatters.formatTimeMs(shownPosMs)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = if (audioState.isUsingOfflineTts) {
                                "${audioState.durationMs.toArabicIndic()} آية"
                            } else {
                                QuranAudioFormatters.formatTimeMs(audioState.durationMs)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }

                // Primary Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPreviousSurah,
                        modifier = Modifier.testTag("adv_player_prev_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "السورة السابقة",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        onClick = { onSeekRelative(-10_000) },
                        enabled = !audioState.isUsingOfflineTts,
                        modifier = Modifier.testTag("adv_player_rewind_10")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Replay10,
                            contentDescription = "الرجوع ١٠ ثوانٍ",
                            tint = if (audioState.isUsingOfflineTts) Color.White.copy(alpha = 0.35f) else Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = tokens.accentGold,
                        shadowElevation = 10.dp,
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(68.dp)
                            .testTag("adv_player_play_pause")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (audioState.isBuffering) {
                                CircularProgressIndicator(
                                    color = Color(0xFF1A1305),
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                    tint = Color(0xFF1A1305),
                                    modifier = Modifier.size(38.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = { onSeekRelative(10_000) },
                        enabled = !audioState.isUsingOfflineTts,
                        modifier = Modifier.testTag("adv_player_forward_10")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Forward10,
                            contentDescription = "التقديم ١٠ ثوانٍ",
                            tint = if (audioState.isUsingOfflineTts) Color.White.copy(alpha = 0.35f) else Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        onClick = onNextSurah,
                        modifier = Modifier.testTag("adv_player_next_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "السورة التالية",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }

                // Advanced Controls Bar: Repeat | Speed | Sleep Timer | Download
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PlayerControlTile(
                        icon = if (audioState.repeatMode == QuranRepeatMode.REPEAT_SURAH) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        label = audioState.repeatMode.arabicLabel,
                        isActive = audioState.repeatMode != QuranRepeatMode.NONE,
                        onClick = onCycleRepeatMode,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adv_player_repeat_button")
                    )
                    PlayerControlTile(
                        icon = Icons.Rounded.Speed,
                        label = QuranAudioFormatters.formatSpeedLabel(audioState.playbackSpeed),
                        isActive = showSpeedPanel || audioState.playbackSpeed != 1.0f,
                        onClick = {
                            showSpeedPanel = !showSpeedPanel
                            if (showSpeedPanel) showSleepPanel = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adv_player_speed_button")
                    )
                    val sleepLabel = when {
                        audioState.sleepTimerRemainingSec > 0 ->
                            QuranAudioFormatters.formatRemainingSeconds(audioState.sleepTimerRemainingSec)
                        audioState.sleepTimerOption == QuranSleepTimerOption.END_OF_SURAH ->
                            "نهاية السورة"
                        else -> "مؤقت النوم"
                    }
                    PlayerControlTile(
                        icon = Icons.Rounded.Bedtime,
                        label = sleepLabel,
                        isActive = showSleepPanel || audioState.sleepTimerOption != QuranSleepTimerOption.OFF,
                        onClick = {
                            showSleepPanel = !showSleepPanel
                            if (showSleepPanel) showSpeedPanel = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("adv_player_sleep_button")
                    )
                }

                // Speed Selector Panel
                AnimatedVisibility(visible = showSpeedPanel) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "سرعة التلاوة",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QuranAudioFormatters.supportedSpeeds) { speed ->
                                    val selected = kotlin.math.abs(audioState.playbackSpeed - speed) < 0.05f
                                    FilterChip(
                                        selected = selected,
                                        onClick = { onSelectSpeed(speed) },
                                        label = { Text(QuranAudioFormatters.formatSpeedLabel(speed)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = tokens.accentGold,
                                            selectedLabelColor = Color(0xFF1A1305)
                                        ),
                                        modifier = Modifier.testTag("speed_chip_$speed")
                                    )
                                }
                            }
                        }
                    }
                }

                // Sleep Timer Selector Panel
                AnimatedVisibility(visible = showSleepPanel) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.06f),
                        border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "مؤقت إيقاف التلاوة تلقائياً",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(QuranSleepTimerOption.entries, key = { it.name }) { opt ->
                                    FilterChip(
                                        selected = audioState.sleepTimerOption == opt,
                                        onClick = {
                                            onSelectSleepTimer(opt)
                                            showSleepPanel = false
                                        },
                                        label = { Text(opt.arabicLabel, maxLines = 1) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = tokens.accentGold,
                                            selectedLabelColor = Color(0xFF1A1305)
                                        ),
                                        modifier = Modifier.testTag("sleep_chip_${opt.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // Download Action Card for Current Surah
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(
                        0.8.dp,
                        if (isCurrentDownloaded) Color(0xFF34D399).copy(alpha = 0.55f)
                        else tokens.accentGold.copy(alpha = 0.28f)
                    ),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isCurrentDownloaded -> Icons.Rounded.CloudDone
                                        else -> Icons.Rounded.DownloadForOffline
                                    },
                                    contentDescription = null,
                                    tint = if (isCurrentDownloaded) Color(0xFF34D399) else tokens.accentGold
                                )
                                Column {
                                    Text(
                                        text = when {
                                            isCurrentDownloaded -> "السورة محفوظة للاستماع بدون نت"
                                            isCurrentDownloading -> "جاري تحميل السورة ${(audioState.downloadProgress * 100).roundToInt().toArabicIndic()}٪"
                                            else -> "تحميل السورة للاستماع بدون نت"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (isCurrentDownloaded) {
                                        val bytes = audioState.fileSizeBytes(activeSurahNum, audioState.reciter)
                                        Text(
                                            text = "الحجم: ${QuranAudioFormatters.formatBytes(bytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF6EE7B7)
                                        )
                                    }
                                }
                            }

                            when {
                                isCurrentDownloaded -> {
                                    IconButton(
                                        onClick = onDeleteCurrentDownload,
                                        modifier = Modifier.testTag("adv_player_delete_download")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "حذف التلاوة المحفوظة",
                                            tint = Color(0xFFFCA5A5)
                                        )
                                    }
                                }
                                isCurrentDownloading -> {
                                    TextButton(
                                        onClick = onCancelDownload,
                                        modifier = Modifier.testTag("adv_player_cancel_download")
                                    ) {
                                        Text("إلغاء", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = onDownloadCurrentSurah,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = tokens.accentGold,
                                            contentColor = Color(0xFF1A1305)
                                        ),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("adv_player_download_button")
                                    ) {
                                        Text("تحميل", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        if (isCurrentDownloading) {
                            LinearProgressIndicator(
                                progress = { audioState.downloadProgress.coerceIn(0f, 1f) },
                                color = tokens.accentGold,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                    }
                }

                // Bottom Utility Row: Open in Mushaf + Stop completely
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenInMushaf(activeSurahNum)
                        },
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("adv_player_open_mushaf")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فتح في المصحف",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onStop()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, Color(0xFFFCA5A5).copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("adv_player_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = null,
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "إيقاف",
                            color = Color(0xFFFCA5A5),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerControlTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) tokens.accentGold.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.06f),
        border = BorderStroke(
            0.9.dp,
            if (isActive) tokens.accentGold else Color.White.copy(alpha = 0.16f)
        ),
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) tokens.accentGold else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isActive) tokens.accentGold else Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Dedicated Offline Downloads Manager bottom sheet allowing users to inspect storage usage,
 * monitor/cancel active download queues, batch-download Juz Amma or popular Surahs, play
 * downloaded Surahs offline, and delete individual or all files for a reciter.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranDownloadsManagerSheet(
    audioState: QuranAudioState,
    selectedReciter: QuranReciter,
    onDismiss: () -> Unit,
    onPlayDownloaded: (Int, QuranReciter) -> Unit,
    onDeleteDownloaded: (Int, QuranReciter) -> Unit,
    onDeleteAllForReciter: (QuranReciter) -> Unit,
    onBatchDownload: (List<Int>, QuranReciter) -> Unit,
    onCancelDownloads: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val downloadedEntries = remember(audioState.downloadedSizesBytes) {
        audioState.downloadedSizesBytes.entries
            .mapNotNull { (key, size) ->
                val parsed = QuranAudioState.parseKey(key) ?: return@mapNotNull null
                Triple(parsed.first, parsed.second, size)
            }
            .sortedWith(compareBy({ it.first != selectedReciter }, { it.second }))
    }

    val activeDownloadParsed = remember(audioState.downloadingSurahKey) {
        audioState.downloadingSurahKey?.let { QuranAudioState.parseKey(it) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A1D17),
        contentColor = Color.White
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "إدارة التنزيلات الصوتية",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold
                        )
                        Text(
                            text = "إجمالي المحفوظ: ${downloadedEntries.size.toArabicIndic()} سورة • ${QuranAudioFormatters.formatBytes(audioState.totalDownloadedBytes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "إغلاق",
                            tint = Color.White
                        )
                    }
                }

                // Active Download Progress Banner
                if (activeDownloadParsed != null) {
                    val (dlReciter, dlSurah) = activeDownloadParsed
                    val surahName = QuranSeedData.allSurahs.getOrNull(dlSurah - 1)?.nameArabic ?: "سورة $dlSurah"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.accentGold.copy(alpha = 0.14f),
                        border = BorderStroke(0.9.dp, tokens.accentGold.copy(alpha = 0.5f)),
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
                                    text = "جاري تحميل $surahName (${dlReciter.arabicName})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(onClick = onCancelDownloads) {
                                    Text("إلغاء الكل", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { audioState.downloadProgress.coerceIn(0f, 1f) },
                                color = tokens.accentGold,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = "التقدّم: ${(audioState.downloadProgress * 100).roundToInt().toArabicIndic()}٪" +
                                    if (audioState.downloadQueueKeys.isNotEmpty()) {
                                        " • في الانتظار: ${audioState.downloadQueueKeys.size.toArabicIndic()} سورة"
                                    } else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.accentGold
                            )
                        }
                    }
                }

                // Quick Batch Download Buttons
                Text(
                    text = "تحميل سريع بصوت ${selectedReciter.arabicName}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onBatchDownload((78..114).toList(), selectedReciter) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tokens.accentGold,
                            contentColor = Color(0xFF1A1305)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("batch_download_juz_amma")
                    ) {
                        Text("جزء عمّ (٣٧)", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            onBatchDownload(listOf(1, 18, 32, 36, 55, 56, 67, 112, 113, 114), selectedReciter)
                        },
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("batch_download_popular")
                    ) {
                        Text("السور الشائعة", color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                HorizontalDivider(color = tokens.accentGold.copy(alpha = 0.2f))

                if (downloadedEntries.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DownloadForOffline,
                            contentDescription = null,
                            tint = tokens.accentGold.copy(alpha = 0.65f),
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "لا توجد سور محفوظة للاستماع بدون إنترنت بعد",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "اضغط على أيقونة التحميل بجانب أي سورة أو اختر تحميل جزء عمّ بالأعلى.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    if (audioState.downloadedCountFor(selectedReciter) > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "محفوظات ${selectedReciter.arabicName}: ${audioState.downloadedCountFor(selectedReciter).toArabicIndic()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            TextButton(
                                onClick = { onDeleteAllForReciter(selectedReciter) },
                                modifier = Modifier.testTag("delete_all_reciter_downloads")
                            ) {
                                Text("حذف الكل", color = Color(0xFFFCA5A5), fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(
                            items = downloadedEntries,
                            key = { "${it.first.name}_${it.second}" }
                        ) { (reciter, surahNum, sizeBytes) ->
                            val surahMeta = QuranSeedData.allSurahs.getOrNull(surahNum - 1)
                            val surahName = surahMeta?.nameArabic ?: "سورة $surahNum"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onPlayDownloaded(surahNum, reciter)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudDone,
                                            contentDescription = null,
                                            tint = Color(0xFF34D399),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column {
                                            Text(
                                                text = surahName,
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${reciter.arabicName} • ${QuranAudioFormatters.formatBytes(sizeBytes)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            onPlayDownloaded(surahNum, reciter)
                                            onDismiss()
                                        }) {
                                            Icon(
                                                imageVector = Icons.Rounded.PlayArrow,
                                                contentDescription = "تشغيل $surahName",
                                                tint = tokens.accentGold
                                            )
                                        }
                                        IconButton(onClick = { onDeleteDownloaded(surahNum, reciter) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف $surahName",
                                                tint = Color(0xFFFCA5A5)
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
    }
}
