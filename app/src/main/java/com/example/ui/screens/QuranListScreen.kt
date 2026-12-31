package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.QuranAudioFormatters
import com.example.audio.QuranAudioState
import com.example.data.local.MushafPdfCatalog
import com.example.data.local.SurahEntity
import com.example.data.repository.AyahSearchMatch
import com.example.domain.model.QuranReciter
import com.example.ui.components.ContemporaryArchDivider
import com.example.ui.components.Glass3DCard
import com.example.ui.components.Glass3DIconOrb
import com.example.ui.components.Glass3DPill
import com.example.ui.components.MashrabiyaLatticeOverlay
import com.example.ui.components.OctagonalSurahBadge
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.components.staggeredListItemEnter
import com.example.ui.components.toArabicIndic
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.viewmodel.QuranListViewModel
import com.example.ui.viewmodel.SurahFilter

@Composable
fun QuranListScreen(
    viewModel: QuranListViewModel,
    onOpenPdfSurah: (Int) -> Unit,
    onOpenPdfFull: (Int) -> Unit = {},
    onOpenFullPlayer: () -> Unit = {},
    onOpenDownloadsManager: () -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val reduceMotion = rememberReduceMotionEnabled()

    LaunchedEffect(audioState.errorMessage) {
        val msg = audioState.errorMessage ?: return@LaunchedEffect
        onShowMessage(msg)
        viewModel.clearAudioError()
    }

    val pdfFilters = remember {
        listOf(SurahFilter.ALL, SurahFilter.DOWNLOADED, SurahFilter.MECCAN, SurahFilter.MEDINAN)
    }
    val activeFilter = if (uiState.selectedFilter == SurahFilter.BOOKMARKS) SurahFilter.ALL else uiState.selectedFilter

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (audioState.isActive) 196.dp else 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                PdfMushafHeaderBanner()
            }

            item {
                ContinuePdfReadingCard(
                    lastPage = uiState.lastPdfMushafPage,
                    onContinue = { onOpenPdfFull(uiState.lastPdfMushafPage) },
                    onOpenFullFromStart = { onOpenPdfFull(1) }
                )
            }

            // Reciter Selector Row + Offline Downloads Manager trigger
            item {
                val tokens = LocalMiqatTokens.current
                val downloadedCount = audioState.downloadedCountFor(uiState.selectedReciter)
                val totalStorage = audioState.totalDownloadedBytes
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RecordVoiceOver,
                                contentDescription = null,
                                tint = tokens.accentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "قارئ التلاوة الصوتية",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = tokens.onBackground
                            )
                        }
                        TextButton(
                            onClick = onOpenDownloadsManager,
                            modifier = Modifier.testTag("open_downloads_manager_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = tokens.accentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (downloadedCount > 0) {
                                    "التنزيلات (${downloadedCount.toArabicIndic()})"
                                } else if (totalStorage > 0L) {
                                    "التنزيلات (${QuranAudioFormatters.formatBytes(totalStorage)})"
                                } else {
                                    "إدارة التنزيلات"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold
                            )
                        }
                    }
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(QuranReciter.entries, key = { it.name }) { reciter ->
                            FilterChip(
                                selected = uiState.selectedReciter == reciter,
                                onClick = { viewModel.selectReciter(reciter) },
                                label = { Text(reciter.arabicName) },
                                modifier = Modifier.testTag("reciter_chip_${reciter.name.lowercase()}")
                            )
                        }
                    }
                    AnimatedVisibility(visible = audioState.downloadingSurahKey != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LinearProgressIndicator(
                                progress = { audioState.downloadProgress.coerceIn(0f, 1f) },
                                color = tokens.accentGold,
                                trackColor = Color.White.copy(alpha = 0.2f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                            Text(
                                text = "${(audioState.downloadProgress * 100).toInt().toArabicIndic()}٪",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold
                            )
                        }
                    }
                }
            }

            // Quick open full player card if audio is active
            item {
                AnimatedVisibility(visible = audioState.isActive) {
                    TextButton(
                        onClick = onOpenFullPlayer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_advanced_player_chip")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = LocalMiqatTokens.current.accentGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فتح مشغّل التلاوة المتقدّم (السرعة • التكرار • مؤقت النوم)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = LocalMiqatTokens.current.accentGold
                        )
                    }
                }
            }

            item {
                val tokens = LocalMiqatTokens.current
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = { Text(stringResource(id = R.string.search_surah_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = tokens.surface.copy(alpha = 0.45f),
                        unfocusedContainerColor = tokens.surface.copy(alpha = 0.34f),
                        focusedBorderColor = tokens.accentGold,
                        unfocusedBorderColor = tokens.accentGold.copy(alpha = 0.38f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_surah_input")
                )
            }

            item {
                val downloadedCount = audioState.downloadedCountFor(uiState.selectedReciter)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(pdfFilters) { filter ->
                        val chipLabel = if (filter == SurahFilter.DOWNLOADED && downloadedCount > 0) {
                            "${filter.arabicLabel} (${downloadedCount.toArabicIndic()})"
                        } else {
                            filter.arabicLabel
                        }
                        FilterChip(
                            selected = activeFilter == filter,
                            onClick = { viewModel.onFilterSelected(filter) },
                            label = { Text(chipLabel) },
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            item {
                ContemporaryArchDivider(modifier = Modifier.padding(vertical = 2.dp))
            }

            if (uiState.ayahSearchResults.isNotEmpty()) {
                item(key = "ayah_search_header") {
                    Text(
                        text = "نتائج الآيات (${uiState.ayahSearchResults.size.toArabicIndic()}) • اضغط للفتح في المصحف المصوّر",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = LocalMiqatTokens.current.accentGold,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                    )
                }
                items(
                    uiState.ayahSearchResults,
                    key = { "ayah_match_${it.surahNumber}_${it.ayahNumber}" }
                ) { match ->
                    AyahSearchResultCard(
                        match = match,
                        onClick = { onOpenPdfSurah(match.surahNumber) }
                    )
                }
            }

            if (activeFilter == SurahFilter.DOWNLOADED && uiState.surahs.isEmpty()) {
                item(key = "empty_downloaded_state") {
                    Glass3DCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = LocalMiqatTokens.current.accentGold,
                                modifier = Modifier.size(38.dp)
                            )
                            Text(
                                text = "لا توجد سور محفوظة بصوت ${uiState.selectedReciter.arabicName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Button(
                                onClick = onOpenDownloadsManager,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = LocalMiqatTokens.current.accentGold,
                                    contentColor = Color(0xFF1A1305)
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("فتح مدير التنزيلات والتحميل السريع", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            itemsIndexed(uiState.surahs, key = { _, surah -> surah.number }) { index, surah ->
                val isThisSurahActive = audioState.surahNumber == surah.number
                val isDownloadingThis = audioState.isDownloading(surah.number, uiState.selectedReciter)
                val isQueuedThis = audioState.isQueued(surah.number, uiState.selectedReciter)
                SurahRowCard(
                    surah = surah,
                    isPlayingThis = isThisSurahActive && audioState.isPlaying,
                    isBufferingThis = isThisSurahActive && audioState.isBuffering,
                    isAudioDownloaded = audioState.isDownloaded(surah.number, uiState.selectedReciter),
                    isAudioDownloading = isDownloadingThis,
                    isAudioQueued = isQueuedThis,
                    downloadProgress = if (isDownloadingThis) audioState.downloadProgress else 0f,
                    onClick = { onOpenPdfSurah(surah.number) },
                    onPlayToggle = { viewModel.playOrToggleSurah(surah) },
                    onDownloadAudio = {
                        viewModel.downloadSurahAudio(surah) { msg -> onShowMessage(msg) }
                    },
                    modifier = Modifier.staggeredListItemEnter(index, reduceMotion)
                )
            }
        }
    }
}

@Composable
private fun PdfMushafHeaderBanner() {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(26.dp),
        isHighlighted = true,
        elevation = 12.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF142D25),
                            Color(0xFF0A1B16)
                        )
                    )
                )
        ) {
            MashrabiyaLatticeOverlay(
                modifier = Modifier.matchParentSize(),
                lineColor = Color.White.copy(alpha = 0.06f)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ٱلْقُرْآنُ ٱلْكَرِيمُ",
                    fontFamily = AmiriFontFamily,
                    fontSize = 42.sp,
                    lineHeight = 56.sp,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Glass3DPill(isHighlighted = true) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = tokens.accentGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "المصحف المصوّر (PDF) مقسّم إلى ١١٤ سورة • ٥٦٩ صفحة بدون نت",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinuePdfReadingCard(
    lastPage: Int,
    onContinue: () -> Unit,
    onOpenFullFromStart: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val surahOnPage = remember(lastPage) { MushafPdfCatalog.surahForPage(lastPage) }
    Glass3DCard(
        shape = RoundedCornerShape(22.dp),
        isHighlighted = true,
        elevation = 10.dp,
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("open_pdf_mushaf_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(size = 42.dp, isHighlighted = true) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = Color(0xFF1A1305),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(id = R.string.continue_reading),
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.accentGold,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${surahOnPage.nameArabic} • صفحة ${lastPage.toArabicIndic()}",
                            fontFamily = AmiriFontFamily,
                            fontSize = 30.sp,
                            lineHeight = 42.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentGold,
                        contentColor = Color(0xFF1A1305)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_pdf_mushaf_continue_button")
                ) {
                    Text(
                        text = if (lastPage > 1) "متابعة ص ${lastPage.toArabicIndic()}" else "فتح المصحف الكامل",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (lastPage > 1) {
                    Glass3DPill(
                        isHighlighted = false,
                        onClick = onOpenFullFromStart,
                        modifier = Modifier.testTag("open_pdf_mushaf_start_button")
                    ) {
                        Text(
                            text = "من الصفحة ١",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuranMiniAudioBar(
    audioState: QuranAudioState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onOpenSurah: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(20.dp),
        isHighlighted = true,
        elevation = 14.dp,
        onClick = onOpenSurah,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Glass3DIconOrb(size = 36.dp, isHighlighted = true) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = Color(0xFF1A1305),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = audioState.surahNameArabic.ifEmpty { "تلاوة القرآن" },
                            fontFamily = AmiriFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                audioState.isBuffering -> "جاري تجهيز التلاوة • ${audioState.reciter.arabicName}"
                                audioState.isUsingOfflineTts -> "قراءة محلية بدون نت • آية ${(audioState.activeAyahNumber ?: 1).toArabicIndic()}"
                                audioState.isPlayingOfflineFile -> "تلاوة محفوظة بدون نت • ${audioState.reciter.arabicName}"
                                else -> audioState.reciter.arabicName
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.accentGold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (audioState.isBuffering) {
                        CircularProgressIndicator(
                            color = tokens.accentGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(22.dp)
                        )
                    } else {
                        IconButton(onClick = onTogglePlayPause) {
                            Icon(
                                imageVector = if (audioState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (audioState.isPlaying) "إيقاف مؤقت" else "تشغيل",
                                tint = Color.White
                            )
                        }
                    }
                    IconButton(onClick = onStop) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "إيقاف التلاوة",
                            tint = tokens.accentGold
                        )
                    }
                }
            }
            if (audioState.durationMs > 0) {
                Spacer(modifier = Modifier.height(6.dp))
                val progress = (audioState.positionMs.toFloat() / audioState.durationMs.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { progress },
                    color = tokens.accentGold,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}

@Composable
private fun SurahRowCard(
    surah: SurahEntity,
    isPlayingThis: Boolean,
    isBufferingThis: Boolean,
    isAudioDownloaded: Boolean,
    isAudioDownloading: Boolean,
    isAudioQueued: Boolean,
    downloadProgress: Float,
    onClick: () -> Unit,
    onPlayToggle: () -> Unit,
    onDownloadAudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    val active = isPlayingThis || isBufferingThis
    val primaryColor = if (active || !tokens.isLight) Color.White else tokens.onBackground
    val secondaryColor = if (active) tokens.accentGold else tokens.onSurfaceVariant
    val pdfRange = remember(surah.number) { MushafPdfCatalog.pageRangeForSurah(surah.number) }
    val pageRangeText = if (pdfRange.first == pdfRange.last) {
        "ص ${pdfRange.first.toArabicIndic()}"
    } else {
        "ص ${pdfRange.first.toArabicIndic()}–${pdfRange.last.toArabicIndic()}"
    }

    Glass3DCard(
        shape = RoundedCornerShape(20.dp),
        isHighlighted = active,
        elevation = if (active) 12.dp else 7.dp,
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("surah_card_${surah.number}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                OctagonalSurahBadge(
                    number = surah.number,
                    size = 54.dp,
                    strokeColor = tokens.accentGold,
                    textColor = primaryColor
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = surah.nameArabic,
                        fontFamily = AmiriFontFamily,
                        fontSize = 32.sp,
                        lineHeight = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                    val revLabel = if (surah.revelationType == "Meccan") "مكية" else "مدنية"
                    Text(
                        text = "$revLabel • ${surah.ayahCount.toArabicIndic()} آية • $pageRangeText",
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        color = secondaryColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onDownloadAudio,
                    enabled = !isAudioDownloading && !isAudioQueued,
                    modifier = Modifier.testTag("surah_download_audio_${surah.number}")
                ) {
                    when {
                        isAudioDownloading -> {
                            CircularProgressIndicator(
                                progress = { downloadProgress.coerceIn(0.05f, 1f) },
                                color = tokens.accentGold,
                                strokeWidth = 2.4.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        isAudioQueued -> {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = "في قائمة الانتظار",
                                tint = tokens.accentGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = if (isAudioDownloaded) Icons.Rounded.CloudDone else Icons.Rounded.DownloadForOffline,
                                contentDescription = if (isAudioDownloaded) "التلاوة محفوظة بدون نت" else "تحميل التلاوة للاستماع بدون نت",
                                tint = if (isAudioDownloaded) Color(0xFF34D399) else secondaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Glass3DIconOrb(
                    size = 42.dp,
                    shape = CircleShape,
                    isHighlighted = isPlayingThis,
                    onClick = onPlayToggle,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("surah_play_button_${surah.number}")
                ) {
                    if (isBufferingThis) {
                        CircularProgressIndicator(
                            color = tokens.accentGold,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlayingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlayingThis) "إيقاف مؤقت لتلاوة ${surah.nameArabic}" else "استماع لسورة ${surah.nameArabic}",
                            tint = if (isPlayingThis) Color(0xFF1A1305) else tokens.accentGold,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahSearchResultCard(
    match: AyahSearchMatch,
    onClick: () -> Unit
) {
    val tokens = LocalMiqatTokens.current
    val pdfRange = remember(match.surahNumber) { MushafPdfCatalog.pageRangeForSurah(match.surahNumber) }
    Glass3DCard(
        shape = RoundedCornerShape(18.dp),
        isHighlighted = true,
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ayah_search_result_${match.surahNumber}_${match.ayahNumber}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${match.surahNameArabic} • الآية ${match.ayahNumber.toArabicIndic()}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = tokens.accentGold
                )
                Text(
                    text = "PDF ص ${pdfRange.first.toArabicIndic()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
            Text(
                text = match.textUthmani,
                fontFamily = AmiriFontFamily,
                fontSize = 34.sp,
                lineHeight = 56.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
