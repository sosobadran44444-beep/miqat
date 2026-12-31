package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Rect as AndroidRect
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.collection.LruCache
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.R
import com.example.audio.QuranAudioManager
import com.example.data.local.AyahEntity
import com.example.data.local.MushafPdfCatalog
import com.example.data.local.QuranSeedData
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.QuranRepository
import com.example.domain.model.MushafReadingMode
import com.example.ui.components.OctagonalSurahBadge
import com.example.ui.components.toArabicIndic
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalMiqatTokens
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class PdfPaperMode(val arabicLabel: String) {
    CRISP_WHITE("أبيض ناصع"),
    WARM_PARCHMENT("ورقي دافئ"),
    NIGHT_COMFORT("ليلي مريح")
}

private fun verticalElongationForPage(pageNumber: Int): Float =
    if (pageNumber <= 2) 1.68f else 2.24f

private fun nextMushafZoomStep(current: Float): Float = when {
    current < 1.25f -> 1.35f
    current < 1.55f -> 1.7f
    current < 1.95f -> 2.1f
    current < 2.40f -> 2.6f
    else -> 1f
}

private class MushafPdfEngine {
    private val renderMutex = Mutex()
    private val bitmapCache = LruCache<Long, Bitmap>(3)
    private var fileDescriptor: ParcelFileDescriptor? = null
    private var pdfRenderer: PdfRenderer? = null
    var totalPages: Int = MushafPdfCatalog.TOTAL_PAGES
        private set

    private fun cacheKey(pageNumber: Int, renderW: Int): Long =
        (pageNumber.toLong() shl 16) or (renderW.toLong() and 0xFFFFL)

    private suspend fun ensureOpened(context: Context): PdfRenderer = withContext(Dispatchers.IO) {
        pdfRenderer?.let { return@withContext it }

        val targetFile = File(context.filesDir, MushafPdfCatalog.CACHED_FILE_NAME)
        if (!targetFile.exists() || targetFile.length() < 100_000L) {
            val tempFile = File(context.filesDir, "${MushafPdfCatalog.CACHED_FILE_NAME}.tmp")
            context.assets.open(MushafPdfCatalog.ASSET_FILE_NAME).use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
            if (targetFile.exists()) targetFile.delete()
            tempFile.renameTo(targetFile)
        }

        val pfd = ParcelFileDescriptor.open(targetFile, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        fileDescriptor = pfd
        pdfRenderer = renderer
        totalPages = renderer.pageCount.coerceAtLeast(1)
        renderer
    }

    suspend fun warmup(context: Context): Int = renderMutex.withLock {
        ensureOpened(context)
        totalPages
    }

    suspend fun renderPage(
        context: Context,
        pageNumber: Int,
        targetWidthPx: Int
    ): Bitmap? {
        val renderW = targetWidthPx.coerceIn(1800, 2400)
        val key = cacheKey(pageNumber, renderW)
        bitmapCache.get(key)?.let { return it }

        return renderMutex.withLock {
            bitmapCache.get(key)?.let { return@withLock it }
            val renderer = ensureOpened(context)
            val pageIndex = (pageNumber - 1).coerceIn(0, renderer.pageCount - 1)
            withContext(Dispatchers.IO) {
                val page = renderer.openPage(pageIndex)
                try {
                    val insets = MushafPdfCatalog.cropInsetsForPage(pageNumber)
                    val elongationY = verticalElongationForPage(pageNumber)
                    val pageW = page.width.toFloat().coerceAtLeast(1f)
                    val pageH = page.height.toFloat().coerceAtLeast(1f)
                    val cropLeft = insets.leftFraction * pageW
                    val cropTop = insets.topFraction * pageH
                    val cropW = (insets.widthFraction * pageW).coerceAtLeast(1f)
                    val cropH = (insets.heightFraction * pageH).coerceAtLeast(1f)

                    val scaleX = renderW.toFloat() / cropW
                    val scaleY = scaleX * elongationY
                    val renderH = (cropH * scaleY).roundToInt().coerceAtLeast(1)

                    val bitmap = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(AndroidColor.WHITE)

                    val matrix = Matrix().apply {
                        postTranslate(-cropLeft, -cropTop)
                        postScale(scaleX, scaleY)
                    }
                    val destClip = AndroidRect(0, 0, renderW, renderH)
                    page.render(bitmap, destClip, matrix, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                    bitmapCache.put(key, bitmap)
                    bitmap
                } finally {
                    page.close()
                }
            }
        }
    }

    suspend fun prefetchNeighbors(
        context: Context,
        pageNumber: Int,
        allowedRange: IntRange,
        targetWidthPx: Int
    ) {
        val renderW = targetWidthPx.coerceIn(1800, 2400)
        val next = (pageNumber + 1).coerceAtMost(allowedRange.last)
        val prev = (pageNumber - 1).coerceAtLeast(allowedRange.first)
        if (next != pageNumber && bitmapCache.get(cacheKey(next, renderW)) == null) {
            runCatching { renderPage(context, next, renderW) }
        }
        if (prev != pageNumber && bitmapCache.get(cacheKey(prev, renderW)) == null) {
            runCatching { renderPage(context, prev, renderW) }
        }
    }

    fun close() {
        runCatching { pdfRenderer?.close() }
        runCatching { fileDescriptor?.close() }
        pdfRenderer = null
        fileDescriptor = null
        bitmapCache.evictAll()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MushafPdfReaderScreen(
    surahNumber: Int = 0,
    initialPage: Int = 1,
    preferencesRepository: UserPreferencesRepository,
    quranRepository: QuranRepository? = null,
    quranAudioManager: QuranAudioManager? = null,
    onOpenAudioPlayer: () -> Unit = {},
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current.applicationContext
    val view = LocalView.current
    val tokens = LocalMiqatTokens.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val pdfEngine = remember { MushafPdfEngine() }
    var totalPages by remember { mutableIntStateOf(MushafPdfCatalog.TOTAL_PAGES) }
    var isPdfReady by remember { mutableStateOf(false) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    // activeSurahNumber == 0 -> Full 569-page Mushaf; 1..114 -> strictly that Surah's PDF pages
    var activeSurahNumber by remember(surahNumber) {
        mutableIntStateOf(if (surahNumber in 1..114) surahNumber else 0)
    }

    val activeRange = remember(activeSurahNumber, totalPages) {
        if (activeSurahNumber in 1..114) {
            val r = MushafPdfCatalog.pageRangeForSurah(activeSurahNumber)
            r.first.coerceIn(1, totalPages)..r.last.coerceIn(1, totalPages)
        } else {
            1..totalPages
        }
    }
    val activePageCount = remember(activeRange) {
        (activeRange.last - activeRange.first + 1).coerceAtLeast(1)
    }

    val startItemIndex = remember(surahNumber, initialPage, activeRange) {
        if (activeSurahNumber in 1..114) {
            val targetGlobal = initialPage.coerceIn(activeRange.first, activeRange.last)
            (targetGlobal - activeRange.first).coerceIn(0, activePageCount - 1)
        } else {
            (initialPage - 1).coerceIn(0, totalPages - 1)
        }
    }

    val pagerState = rememberPagerState(
        initialPage = startItemIndex,
        pageCount = { activePageCount }
    )
    val lazyListState = rememberLazyListState(
        initialFirstVisibleItemIndex = startItemIndex
    )
    val currentPageScrollState = rememberScrollState()

    var readingMode by remember { mutableStateOf(MushafReadingMode.PAGE_FLIP) }
    var showPureAyahsMushaf by remember { mutableStateOf(false) }
    var pendingSyncIndex by remember { mutableStateOf<Int?>(null) }
    val pureAyahsListState = rememberLazyListState()
    val surahAyahsCache = remember { mutableStateMapOf<Int, List<AyahEntity>>() }

    var showHud by remember { mutableStateOf(false) }
    var isFullScreen by remember { mutableStateOf(true) }
    var paperMode by remember { mutableStateOf(PdfPaperMode.CRISP_WHITE) }
    var enhanceVerseClarity by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var isAutoScrolling by remember { mutableStateOf(false) }
    var autoScrollSpeed by remember { mutableFloatStateOf(1.6f) }
    var showSurahIndexSheet by remember { mutableStateOf(false) }
    var showQuickPageJumpSheet by remember { mutableStateOf(false) }
    var showReaderActionsSheet by remember { mutableStateOf(false) }

    val verticalCenteredIndex by remember(activePageCount) {
        derivedStateOf {
            val info = lazyListState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) {
                lazyListState.firstVisibleItemIndex.coerceIn(0, activePageCount - 1)
            } else {
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
                visible.minByOrNull { item ->
                    val itemCenter = item.offset + item.size / 2
                    abs(itemCenter - viewportCenter)
                }?.index?.coerceIn(0, activePageCount - 1)
                    ?: lazyListState.firstVisibleItemIndex.coerceIn(0, activePageCount - 1)
            }
        }
    }

    val currentItemIndex by remember(readingMode, activePageCount) {
        derivedStateOf {
            when (readingMode) {
                MushafReadingMode.PAGE_FLIP -> pagerState.currentPage
                MushafReadingMode.VERTICAL_FEED -> verticalCenteredIndex
            }.coerceIn(0, activePageCount - 1)
        }
    }

    val relativePage by remember(activePageCount) {
        derivedStateOf {
            (currentItemIndex + 1).coerceIn(1, activePageCount)
        }
    }
    val absolutePage by remember(activeRange, relativePage) {
        derivedStateOf {
            (activeRange.first + relativePage - 1).coerceIn(1, totalPages)
        }
    }

    var sliderDragPage by remember { mutableFloatStateOf(1f) }
    var isDraggingSlider by remember { mutableStateOf(false) }

    val displayedSurah = remember(activeSurahNumber, absolutePage) {
        if (activeSurahNumber in 1..114) {
            QuranSeedData.allSurahs[activeSurahNumber - 1]
        } else {
            MushafPdfCatalog.surahForPage(absolutePage)
        }
    }
    val currentJuz = remember(absolutePage) { MushafPdfCatalog.juzForPage(absolutePage) }

    LaunchedEffect(pagerState.currentPage) {
        currentPageScrollState.scrollTo(0)
    }

    LaunchedEffect(relativePage, isDraggingSlider) {
        if (!isDraggingSlider) {
            sliderDragPage = relativePage.toFloat()
        }
    }

    LaunchedEffect(absolutePage) {
        delay(350L)
        preferencesRepository.saveLastPdfMushafPage(absolutePage)
    }

    LaunchedEffect(Unit) {
        preferencesRepository.preferencesFlow
            .map { it.mushafReadingMode }
            .distinctUntilChanged()
            .collect { savedMode ->
                if (readingMode != savedMode) {
                    pendingSyncIndex = currentItemIndex.coerceIn(0, activePageCount - 1)
                    readingMode = savedMode
                }
            }
    }

    LaunchedEffect(readingMode, pendingSyncIndex, isPdfReady) {
        if (!isPdfReady) return@LaunchedEffect
        val target = pendingSyncIndex ?: return@LaunchedEffect
        val clamped = target.coerceIn(0, activePageCount - 1)
        if (readingMode == MushafReadingMode.VERTICAL_FEED) {
            lazyListState.scrollToItem(clamped)
        } else {
            pagerState.scrollToPage(clamped)
        }
        pendingSyncIndex = null
    }

    LaunchedEffect(Unit) {
        runCatching {
            preferencesRepository.resetMushafZoomV1IfNeeded()
            val savedPrefs = preferencesRepository.getCurrentPreferences()
            readingMode = savedPrefs.mushafReadingMode
            zoomScale = savedPrefs.mushafPageZoom.coerceIn(1f, 2.6f)
            if (readingMode == MushafReadingMode.VERTICAL_FEED) {
                lazyListState.scrollToItem(startItemIndex)
            }
            totalPages = pdfEngine.warmup(context)
            isPdfReady = true
        }.onFailure { err ->
            pdfError = err.localizedMessage ?: "تعذّر فتح ملف المصحف PDF"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pdfEngine.close()
        }
    }

    DisposableEffect(isFullScreen, showHud) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (isFullScreen && !showHud) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LaunchedEffect(absolutePage, activeSurahNumber, showPureAyahsMushaf, quranRepository) {
        val repo = quranRepository ?: return@LaunchedEffect
        val pagesToPrefetch = ((absolutePage - 1)..(absolutePage + 2))
            .map { it.coerceIn(1, totalPages) }
            .distinct()
        val surahsToLoad = buildSet {
            if (activeSurahNumber in 1..114) add(activeSurahNumber)
            add(displayedSurah.number)
            for (p in pagesToPrefetch) {
                addAll(MushafPdfCatalog.surahsOnPdfPage(p))
            }
            if (showPureAyahsMushaf) {
                val center = displayedSurah.number
                for (delta in -2..6) {
                    val candidate = center + delta
                    if (candidate in 1..114) add(candidate)
                }
            }
        }
        val missing = surahsToLoad.filter { !surahAyahsCache.containsKey(it) }
        if (missing.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) {
                missing.associateWith { sNum ->
                    runCatching { repo.getAyahsOfflineFirst(sNum) }.getOrDefault(emptyList())
                }
            }
            surahAyahsCache.putAll(loaded)
        }
        if (showPureAyahsMushaf) {
            val rest = (1..114).filter { !surahAyahsCache.containsKey(it) }
            if (rest.isNotEmpty()) {
                val batch = withContext(Dispatchers.IO) {
                    rest.associateWith { sNum ->
                        runCatching { repo.getAyahsOfflineFirst(sNum) }.getOrDefault(emptyList())
                    }
                }
                surahAyahsCache.putAll(batch)
            }
        }
    }

    fun ayahGroupsForPdfPage(pdfPage: Int): List<Pair<Int, List<AyahEntity>>> {
        val surahNums = if (activeSurahNumber in 1..114) {
            listOf(activeSurahNumber)
        } else {
            MushafPdfCatalog.surahsOnPdfPage(pdfPage)
        }
        return surahNums.mapNotNull { sNum ->
            val allAyahs = surahAyahsCache[sNum] ?: return@mapNotNull null
            val filtered = MushafPdfCatalog.filterAyahsForPdfPage(sNum, allAyahs, pdfPage)
            if (filtered.isEmpty()) null else sNum to filtered
        }
    }

    // Smooth auto-scroll adapted for Page Flip, Vertical Feed, and Long Ayahs Mushaf
    LaunchedEffect(
        isAutoScrolling,
        autoScrollSpeed,
        readingMode,
        showPureAyahsMushaf,
        pagerState.currentPage,
        activePageCount
    ) {
        if (!isAutoScrolling) return@LaunchedEffect
        if (showPureAyahsMushaf) {
            var lastNanos = 0L
            var pendingPx = 0f
            while (isAutoScrolling) {
                if (!pureAyahsListState.canScrollForward) {
                    isAutoScrolling = false
                    break
                }
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        val pxPerSec = 54f * autoScrollSpeed
                        pendingPx += pxPerSec * deltaSec
                        val wholePx = pendingPx.toInt()
                        if (wholePx >= 1) {
                            pureAyahsListState.dispatchRawDelta(wholePx.toFloat())
                            pendingPx -= wholePx
                        }
                    }
                    lastNanos = frameNanos
                }
            }
        } else if (readingMode == MushafReadingMode.VERTICAL_FEED) {
            var lastNanos = 0L
            var pendingPx = 0f
            while (isAutoScrolling) {
                if (!lazyListState.canScrollForward) {
                    isAutoScrolling = false
                    break
                }
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        val pxPerSec = 58f * autoScrollSpeed
                        pendingPx += pxPerSec * deltaSec
                        val wholePx = pendingPx.toInt()
                        if (wholePx >= 1) {
                            lazyListState.dispatchRawDelta(wholePx.toFloat())
                            pendingPx -= wholePx
                        }
                    }
                    lastNanos = frameNanos
                }
            }
        } else {
            var lastNanos = 0L
            var holdTimeSec = 0f
            val dwellSeconds = (7.5f / autoScrollSpeed).coerceIn(1.8f, 12f)
            while (isAutoScrolling) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val deltaSec = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                        if (currentPageScrollState.canScrollForward) {
                            val pxPerSec = 42f * autoScrollSpeed
                            val deltaPx = (pxPerSec * deltaSec).roundToInt().coerceAtLeast(1)
                            currentPageScrollState.dispatchRawDelta(deltaPx.toFloat())
                            holdTimeSec = 0f
                        } else {
                            holdTimeSec += deltaSec
                        }
                    }
                    lastNanos = frameNanos
                }
                if (!currentPageScrollState.canScrollForward && holdTimeSec >= dwellSeconds) {
                    if (pagerState.currentPage < activePageCount - 1) {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        holdTimeSec = 0f
                        lastNanos = 0L
                    } else {
                        isAutoScrolling = false
                    }
                }
            }
        }
    }

    fun scrollToRelativeIndex(targetIdx: Int, animate: Boolean = false) {
        val clamped = targetIdx.coerceIn(0, activePageCount - 1)
        showPureAyahsMushaf = false
        scope.launch {
            if (readingMode == MushafReadingMode.VERTICAL_FEED) {
                if (animate) lazyListState.animateScrollToItem(clamped) else lazyListState.scrollToItem(clamped)
            } else {
                if (animate) pagerState.animateScrollToPage(clamped) else pagerState.scrollToPage(clamped)
            }
        }
    }

    fun switchReadingMode(targetMode: MushafReadingMode) {
        val wasPureAyahs = showPureAyahsMushaf
        showPureAyahsMushaf = false
        if (readingMode == targetMode && !wasPureAyahs) return
        val preservedIdx = currentItemIndex.coerceIn(0, activePageCount - 1)
        isAutoScrolling = false
        pendingSyncIndex = preservedIdx
        readingMode = targetMode
        scope.launch {
            preferencesRepository.setMushafReadingMode(targetMode)
        }
        onShowMessage(
            if (targetMode == MushafReadingMode.VERTICAL_FEED) {
                "وضع التمرير المتصل (تصفح عمودي مع الآيات)"
            } else {
                "وضع تقليب الصفحات (مع الآيات أسفل الصفحة)"
            }
        )
    }

    fun jumpToSurah(targetSurahNumber: Int) {
        val clamped = targetSurahNumber.coerceIn(1, 114)
        isAutoScrolling = false
        activeSurahNumber = clamped
        pendingSyncIndex = 0
        scope.launch {
            pagerState.scrollToPage(0)
            lazyListState.scrollToItem(0)
            pureAyahsListState.scrollToItem(0)
        }
    }

    fun toggleFullMushafMode() {
        val currentGlobal = absolutePage
        isAutoScrolling = false
        if (activeSurahNumber in 1..114) {
            activeSurahNumber = 0
            val targetIdx = (currentGlobal - 1).coerceIn(0, totalPages - 1)
            pendingSyncIndex = targetIdx
            scope.launch {
                if (readingMode == MushafReadingMode.VERTICAL_FEED) {
                    lazyListState.scrollToItem(targetIdx)
                } else {
                    pagerState.scrollToPage(targetIdx)
                }
            }
            onShowMessage("تم عرض المصحف كاملاً (٥٦٩ صفحة)")
        } else {
            val sNum = MushafPdfCatalog.surahForPage(currentGlobal).number
            val range = MushafPdfCatalog.pageRangeForSurah(sNum)
            activeSurahNumber = sNum
            val targetIdx = (currentGlobal - range.first).coerceIn(0, range.last - range.first)
            pendingSyncIndex = targetIdx
            scope.launch {
                if (readingMode == MushafReadingMode.VERTICAL_FEED) {
                    lazyListState.scrollToItem(targetIdx)
                } else {
                    pagerState.scrollToPage(targetIdx)
                }
            }
            onShowMessage("تم تحديد سورة ${QuranSeedData.allSurahs[sNum - 1].nameArabic}")
        }
    }

    val pageColorFilter = remember(paperMode, enhanceVerseClarity) {
        when (paperMode) {
            PdfPaperMode.CRISP_WHITE -> if (enhanceVerseClarity) {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            1.54f, 0f, 0f, 0f, -78f,
                            0f, 1.54f, 0f, 0f, -78f,
                            0f, 0f, 1.54f, 0f, -78f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            } else {
                null
            }
            PdfPaperMode.WARM_PARCHMENT -> if (enhanceVerseClarity) {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            1.36f, 0f, 0f, 0f, -56f,
                            0f, 1.30f, 0f, 0f, -56f,
                            0f, 0f, 1.12f, 0f, -50f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            } else {
                ColorFilter.colorMatrix(
                    ColorMatrix().apply {
                        setToScale(0.98f, 0.93f, 0.82f, 1f)
                    }
                )
            }
            PdfPaperMode.NIGHT_COMFORT -> if (enhanceVerseClarity) {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            -1.08f, 0f, 0f, 0f, 256f,
                            0f, -1.04f, 0f, 0f, 254f,
                            0f, 0f, -1.08f, 0f, 240f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            } else {
                ColorFilter.colorMatrix(
                    ColorMatrix(
                        floatArrayOf(
                            -0.86f, 0f, 0f, 0f, 232f,
                            0f, -0.84f, 0f, 0f, 234f,
                            0f, 0f, -0.86f, 0f, 224f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
            }
        }
    }

    val backdropColor = when (paperMode) {
        PdfPaperMode.CRISP_WHITE -> Color(0xFFF3F4F1)
        PdfPaperMode.WARM_PARCHMENT -> Color(0xFFEBDCB9)
        PdfPaperMode.NIGHT_COMFORT -> Color(0xFF07100D)
    }

    val hudContainerColor = Color(0xFF10241E).copy(alpha = 0.94f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backdropColor)
    ) {
        // Full-Screen Mushaf Viewport (يملأ الشاشة طولاً وعرضاً بالكامل)
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val viewportWidthPx = with(density) { maxWidth.toPx() }
            val targetWidthPx = (viewportWidthPx * zoomScale * if (enhanceVerseClarity) 2.0f else 1.75f)
                .roundToInt()
                .coerceIn(1800, 2400)

            LaunchedEffect(absolutePage, isPdfReady, targetWidthPx, activeRange, readingMode) {
                if (isPdfReady) {
                    pdfEngine.prefetchNeighbors(context, absolutePage, activeRange, targetWidthPx)
                    if (readingMode == MushafReadingMode.VERTICAL_FEED && absolutePage + 2 <= activeRange.last) {
                        pdfEngine.prefetchNeighbors(context, absolutePage + 1, activeRange, targetWidthPx)
                    }
                }
            }

            when {
                pdfError != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = pdfError ?: "تعذّر تحميل المصحف المصوّر",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (paperMode == PdfPaperMode.NIGHT_COMFORT) Color.White else Color(0xFF1C2420)
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.accentGold,
                            onClick = onBack
                        ) {
                            Text(
                                text = "العودة",
                                color = Color(0xFF1B1404),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                !isPdfReady -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = tokens.accentGold)
                        Text(
                            text = if (activeSurahNumber in 1..114) {
                                "جاري فتح ${displayedSurah.nameArabic} من المصحف…"
                            } else {
                                "جاري فتح المصحف الشريف (٥٦٩ صفحة)…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (paperMode == PdfPaperMode.NIGHT_COMFORT) Color.White else Color(0xFF1E2924)
                        )
                    }
                }

                else -> {
                    val toggleZoomOnDoubleTap: () -> Unit = {
                        val nextZoom = nextMushafZoomStep(zoomScale)
                        zoomScale = nextZoom
                        scope.launch {
                            preferencesRepository.setMushafPageZoom(nextZoom)
                        }
                    }
                    AnimatedContent(
                        targetState = if (showPureAyahsMushaf) -1 else readingMode.ordinal,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "mushaf_reading_mode_transition",
                        modifier = Modifier.fillMaxSize()
                    ) { viewKey ->
                        when (viewKey) {
                            -1 -> {
                                val pureSurahs = remember(activeSurahNumber, displayedSurah.number) {
                                    if (activeSurahNumber in 1..114) {
                                        listOf(QuranSeedData.allSurahs[activeSurahNumber - 1])
                                    } else {
                                        val startIdx = (displayedSurah.number - 1).coerceIn(0, 113)
                                        QuranSeedData.allSurahs.drop(startIdx) + QuranSeedData.allSurahs.take(startIdx)
                                    }
                                }
                                LongAyahsMushafFeed(
                                    surahs = pureSurahs,
                                    surahAyahsCache = surahAyahsCache,
                                    listState = pureAyahsListState,
                                    zoomScale = zoomScale,
                                    paperMode = paperMode,
                                    showHud = showHud,
                                    onTapBackground = { showHud = !showHud }
                                )
                            }

                            MushafReadingMode.PAGE_FLIP.ordinal -> {
                                HorizontalPager(
                                    state = pagerState,
                                    userScrollEnabled = true,
                                    key = { idx -> "${activeSurahNumber}_${activeRange.first + idx}" },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("mushaf_horizontal_pager")
                                        .pointerInput(Unit) {
                                            detectTapGestures(
                                                onTap = { showHud = !showHud },
                                                onDoubleTap = { toggleZoomOnDoubleTap() }
                                            )
                                        }
                                ) { pageIndex ->
                                    val pdfPageNumber = activeRange.first + pageIndex
                                    val isCurrentPage = pageIndex == pagerState.currentPage
                                    val fallbackScrollState = rememberScrollState()
                                    val pageAyahGroups = remember(
                                        pdfPageNumber,
                                        activeSurahNumber,
                                        surahAyahsCache.size
                                    ) {
                                        ayahGroupsForPdfPage(pdfPageNumber)
                                    }
                                    SingleMushafPageSlot(
                                        pageNumber = pdfPageNumber,
                                        targetWidthPx = targetWidthPx,
                                        zoomScale = zoomScale,
                                        showHud = showHud,
                                        verticalScrollState = if (isCurrentPage) currentPageScrollState else fallbackScrollState,
                                        pdfEngine = pdfEngine,
                                        colorFilter = pageColorFilter,
                                        paperMode = paperMode,
                                        pageAyahGroups = pageAyahGroups,
                                        onToggleHud = { showHud = !showHud }
                                    )
                                }
                            }

                            else -> {
                                LazyColumn(
                                    state = lazyListState,
                                    contentPadding = PaddingValues(
                                        top = if (showHud) 92.dp else 4.dp,
                                        bottom = if (showHud) 98.dp else 10.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("mushaf_vertical_feed_list")
                                        .pointerInput(Unit) {
                                            detectTapGestures(onTap = { showHud = !showHud })
                                        }
                                ) {
                                    items(
                                        count = activePageCount,
                                        key = { idx -> "feed_${activeSurahNumber}_${activeRange.first + idx}" }
                                    ) { pageIndex ->
                                        val pdfPageNumber = activeRange.first + pageIndex
                                        val pageAyahGroups = remember(
                                            pdfPageNumber,
                                            activeSurahNumber,
                                            surahAyahsCache.size
                                        ) {
                                            ayahGroupsForPdfPage(pdfPageNumber)
                                        }
                                        VerticalFeedMushafPageCard(
                                            pageNumber = pdfPageNumber,
                                            relativePageIndex = pageIndex + 1,
                                            activePageCount = activePageCount,
                                            isSurahScoped = activeSurahNumber in 1..114,
                                            targetWidthPx = targetWidthPx,
                                            zoomScale = zoomScale,
                                            pdfEngine = pdfEngine,
                                            colorFilter = pageColorFilter,
                                            paperMode = paperMode,
                                            pageAyahGroups = pageAyahGroups,
                                            onTapPage = { showHud = !showHud },
                                            onDoubleTapPage = toggleZoomOnDoubleTap
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Mini corner auto-flip pill when HUD is hidden
            androidx.compose.animation.AnimatedVisibility(
                visible = !showHud && isAutoScrolling,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = hudContainerColor,
                    border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.5f)),
                    onClick = { isAutoScrolling = false }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "إيقاف التقليب التلقائي",
                            tint = tokens.accentGold,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "إيقاف • ص ${absolutePage.toArabicIndic()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Overlay Slim Position-Only Top Line (بدون أزرار أو أيقونات — يختفي مع بقية الأشرطة)
        AnimatedVisibility(
            visible = showHud,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = hudContainerColor,
                border = BorderStroke(0.5.dp, tokens.accentGold.copy(alpha = 0.20f)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (activeSurahNumber in 1..114) {
                        "${displayedSurah.nameArabic} • صفحة ${relativePage.toArabicIndic()} من ${activePageCount.toArabicIndic()}"
                    } else {
                        "${displayedSurah.nameArabic} • صفحة ${absolutePage.toArabicIndic()} من ${totalPages.toArabicIndic()}"
                    },
                    fontFamily = AmiriFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("pdf_top_position_label")
                )
            }
        }

        // Overlay Redesigned Ergonomic Page Switcher & Auto-Advance Dock
        AnimatedVisibility(
            visible = showHud && (isPdfReady || showPureAyahsMushaf),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
                val previewRelativePage = sliderDragPage.roundToInt().coerceIn(1, activePageCount)
                val sliderGlobalPage = (activeRange.first + previewRelativePage - 1)
                    .coerceIn(activeRange.first, activeRange.last)
                val sliderSurah = remember(sliderGlobalPage) { MushafPdfCatalog.surahForPage(sliderGlobalPage) }
                val sliderJuz = remember(sliderGlobalPage) { MushafPdfCatalog.juzForPage(sliderGlobalPage) }

                Surface(
                    shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
                    color = hudContainerColor,
                    border = BorderStroke(0.6.dp, tokens.accentGold.copy(alpha = 0.30f)),
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (activeSurahNumber in 1..114) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = if (activeSurahNumber > 1) 0.12f else 0.04f),
                                    enabled = activeSurahNumber > 1,
                                    onClick = { jumpToSurah(activeSurahNumber - 1) },
                                    modifier = Modifier.testTag("pdf_prev_surah_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = null,
                                            tint = if (activeSurahNumber > 1) tokens.accentGold else Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "السورة السابقة",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (activeSurahNumber > 1) Color.White else Color.White.copy(alpha = 0.35f)
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = if (activeSurahNumber < 114) 0.12f else 0.04f),
                                    enabled = activeSurahNumber < 114,
                                    onClick = { jumpToSurah(activeSurahNumber + 1) },
                                    modifier = Modifier.testTag("pdf_next_surah_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "السورة التالية",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (activeSurahNumber < 114) Color.White else Color.White.copy(alpha = 0.35f)
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronLeft,
                                            contentDescription = null,
                                            tint = if (activeSurahNumber < 114) tokens.accentGold else Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Ultra-Slim Single-Line Page Switcher Row: [السابقة] [ص X / Y ▾] [التالية] [تلقائي]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val canPrevPage = currentItemIndex > 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (canPrevPage) tokens.accentGold.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (canPrevPage) tokens.accentGold.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.12f)
                                ),
                                enabled = canPrevPage,
                                onClick = {
                                    val prev = (currentItemIndex - 1).coerceAtLeast(0)
                                    scrollToRelativeIndex(prev, animate = true)
                                },
                                modifier = Modifier.testTag("pdf_prev_page_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = "الصفحة السابقة",
                                        tint = if (canPrevPage) tokens.accentGold else Color.White.copy(alpha = 0.32f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "السابقة",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canPrevPage) Color.White else Color.White.copy(alpha = 0.32f)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = tokens.accentGold,
                                shadowElevation = 2.dp,
                                onClick = { showQuickPageJumpSheet = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pdf_page_jump_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = when {
                                            isDraggingSlider -> "ص ${sliderGlobalPage.toArabicIndic()} • ${sliderSurah.nameArabic}"
                                            activeSurahNumber in 1..114 -> "ص ${previewRelativePage.toArabicIndic()}/${activePageCount.toArabicIndic()}"
                                            else -> "ص ${sliderGlobalPage.toArabicIndic()}/${totalPages.toArabicIndic()} • ج${sliderJuz.toArabicIndic()}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF1A1404),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.UnfoldMore,
                                        contentDescription = "انتقال سريع لصفحة أو جزء",
                                        tint = Color(0xFF1A1404),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            val canNextPage = currentItemIndex < activePageCount - 1
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (canNextPage) tokens.accentGold.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (canNextPage) tokens.accentGold.copy(alpha = 0.50f) else Color.White.copy(alpha = 0.12f)
                                ),
                                enabled = canNextPage,
                                onClick = {
                                    val next = (currentItemIndex + 1).coerceAtMost(activePageCount - 1)
                                    scrollToRelativeIndex(next, animate = true)
                                },
                                modifier = Modifier.testTag("pdf_next_page_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = "التالية",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (canNextPage) Color.White else Color.White.copy(alpha = 0.32f)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronLeft,
                                        contentDescription = "الصفحة التالية",
                                        tint = if (canNextPage) tokens.accentGold else Color.White.copy(alpha = 0.32f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isAutoScrolling) tokens.accentGold else Color.White.copy(alpha = 0.12f),
                                onClick = { isAutoScrolling = !isAutoScrolling },
                                modifier = Modifier.testTag("pdf_auto_scroll_toggle")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAutoScrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = "تفعيل أو إيقاف التقليب التلقائي",
                                        tint = if (isAutoScrolling) Color(0xFF1A1404) else tokens.accentGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isAutoScrolling) "إيقاف" else "تلقائي",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAutoScrolling) Color(0xFF1A1404) else Color.White
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.45f)),
                                onClick = { showReaderActionsSheet = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pdf_actions_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "خيارات القارئ",
                                        tint = tokens.accentGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Compact font-size slider row moved into bottom control bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "حجم الخط",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Slider(
                                value = zoomScale.coerceIn(1f, 2.6f),
                                onValueChange = { zoomScale = it },
                                onValueChangeFinished = {
                                    val clamped = zoomScale.coerceIn(1f, 2.6f)
                                    zoomScale = clamped
                                    scope.launch {
                                        preferencesRepository.setMushafPageZoom(clamped)
                                    }
                                },
                                valueRange = 1f..2.6f,
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.accentGold,
                                    activeTrackColor = tokens.accentGold,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(22.dp)
                                    .testTag("pdf_zoom_slider")
                            )
                            Text(
                                text = "${(zoomScale * 100).roundToInt().toArabicIndic()}٪",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.accentGold,
                                maxLines = 1
                            )
                        }

                        // Ultra-Slim Scrubber Slider across pages
                        if (activePageCount > 1) {
                            Slider(
                                value = sliderDragPage.coerceIn(1f, activePageCount.toFloat()),
                                onValueChange = {
                                    isDraggingSlider = true
                                    sliderDragPage = it
                                },
                                onValueChangeFinished = {
                                    isDraggingSlider = false
                                    val targetIdx = (sliderDragPage.roundToInt() - 1)
                                        .coerceIn(0, activePageCount - 1)
                                    scrollToRelativeIndex(targetIdx, animate = false)
                                },
                                valueRange = 1f..activePageCount.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = tokens.accentGold,
                                    activeTrackColor = tokens.accentGold,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.24f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .testTag("pdf_page_slider")
                            )
                        }

                        // Auto-Advance Speed Slider (shown only while auto-scroll is active)
                        AnimatedVisibility(visible = isAutoScrolling) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwipeVertical,
                                    contentDescription = null,
                                    tint = tokens.accentGold,
                                    modifier = Modifier.size(14.dp)
                                )
                                Slider(
                                    value = autoScrollSpeed,
                                    onValueChange = { autoScrollSpeed = it },
                                    valueRange = 0.7f..4.5f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = tokens.accentGold,
                                        activeTrackColor = tokens.accentGold,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(18.dp)
                                        .testTag("pdf_auto_scroll_speed_slider")
                                )
                                Text(
                                    text = "${"%.1f".format(java.util.Locale.US, autoScrollSpeed)}×",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.accentGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
        }
    }

    if (showReaderActionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReaderActionsSheet = false },
            containerColor = Color(0xFF10241E),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "خيارات القارئ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold
                    )
                    Text(
                        text = "${displayedSurah.nameArabic} • ج${currentJuz.toArabicIndic()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Reading Mode Segmented Switcher (تقليب | متصل | الآيات الطويلة)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isPageFlip = !showPureAyahsMushaf && readingMode == MushafReadingMode.PAGE_FLIP
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPageFlip) tokens.accentGold else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isPageFlip) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                        ),
                        onClick = {
                            switchReadingMode(MushafReadingMode.PAGE_FLIP)
                            showReaderActionsSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("pdf_mode_page_flip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = "وضع تقليب الصفحات",
                                tint = if (isPageFlip) Color(0xFF1A1404) else tokens.accentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "تقليب",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isPageFlip) Color(0xFF1A1404) else Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    val isVerticalFeed = !showPureAyahsMushaf && readingMode == MushafReadingMode.VERTICAL_FEED
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isVerticalFeed) tokens.accentGold else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isVerticalFeed) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                        ),
                        onClick = {
                            switchReadingMode(MushafReadingMode.VERTICAL_FEED)
                            showReaderActionsSheet = false
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .testTag("pdf_mode_vertical_feed")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwipeVertical,
                                contentDescription = "وضع التمرير المتصل",
                                tint = if (isVerticalFeed) Color(0xFF1A1404) else tokens.accentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "متصل",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isVerticalFeed) Color(0xFF1A1404) else Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    val isPureAyahs = showPureAyahsMushaf
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPureAyahs) tokens.accentGold else Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isPureAyahs) tokens.accentGold else Color.White.copy(alpha = 0.16f)
                        ),
                        onClick = {
                            isAutoScrolling = false
                            showPureAyahsMushaf = true
                            showReaderActionsSheet = false
                            scope.launch { pureAyahsListState.scrollToItem(0) }
                            onShowMessage("وضع الآيات الطويلة — قراءة متصلة بخط عريض وواضح")
                        },
                        modifier = Modifier
                            .weight(1.25f)
                            .heightIn(min = 42.dp)
                            .testTag("pdf_mode_ayahs_long")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Article,
                                contentDescription = "وضع الآيات الطويلة",
                                tint = if (isPureAyahs) Color(0xFF1A1404) else tokens.accentGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "الآيات الطويلة",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isPureAyahs) Color(0xFF1A1404) else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                ReaderActionRow(
                    icon = Icons.Rounded.Search,
                    title = "فهرس السور والبحث",
                    subtitle = "الانتقال السريع لأي سورة من ١١٤ سورة",
                    accentColor = tokens.accentGold,
                    testTag = "pdf_surah_index_button",
                    onClick = {
                        showReaderActionsSheet = false
                        showSurahIndexSheet = true
                    }
                )

                if (quranAudioManager != null) {
                    ReaderActionRow(
                        icon = Icons.Rounded.Headphones,
                        title = "الاستماع لتلاوة السورة",
                        subtitle = displayedSurah.nameArabic,
                        accentColor = tokens.accentGold,
                        testTag = "pdf_audio_play_button",
                        onClick = {
                            showReaderActionsSheet = false
                            val state = quranAudioManager.audioState.value
                            val targetSurah = displayedSurah
                            if (state.surahNumber == targetSurah.number && state.isActive) {
                                onOpenAudioPlayer()
                            } else {
                                scope.launch {
                                    val prefs = preferencesRepository.getCurrentPreferences()
                                    val ayahs = quranRepository?.getAyahsOfflineFirst(targetSurah.number).orEmpty()
                                    quranAudioManager.playSurah(
                                        surahNumber = targetSurah.number,
                                        surahNameArabic = targetSurah.nameArabic,
                                        reciter = prefs.quranReciter,
                                        ayahs = ayahs,
                                        offlineOnlyMode = prefs.offlineOnlyMode
                                    )
                                    onOpenAudioPlayer()
                                }
                            }
                        }
                    )
                }

                ReaderActionRow(
                    icon = if (activeSurahNumber in 1..114) Icons.Rounded.ViewAgenda else Icons.AutoMirrored.Rounded.MenuBook,
                    title = if (activeSurahNumber in 1..114) "عرض المصحف كاملاً" else "عرض السورة فقط",
                    subtitle = if (activeSurahNumber in 1..114) "التبديل إلى جميع صفحات المصحف" else displayedSurah.nameArabic,
                    accentColor = tokens.accentGold,
                    testTag = "pdf_scope_toggle_button",
                    onClick = {
                        showReaderActionsSheet = false
                        toggleFullMushafMode()
                    }
                )

                ReaderActionRow(
                    icon = Icons.Rounded.Bookmark,
                    title = "حفظ علامة القراءة",
                    subtitle = "صفحة ${absolutePage.toArabicIndic()} من ${totalPages.toArabicIndic()}",
                    accentColor = tokens.accentGold,
                    testTag = "pdf_bookmark_button",
                    onClick = {
                        showReaderActionsSheet = false
                        scope.launch {
                            preferencesRepository.saveLastPdfMushafPage(absolutePage)
                        }
                        onShowMessage("تم حفظ موضع القراءة: ${displayedSurah.nameArabic} • صفحة ${absolutePage.toArabicIndic()}")
                    }
                )

                ReaderActionRow(
                    icon = Icons.Rounded.Palette,
                    title = "وضع الورق والمظهر",
                    subtitle = paperMode.arabicLabel,
                    accentColor = tokens.accentGold,
                    testTag = "pdf_paper_mode_button",
                    onClick = {
                        val nextIdx = (paperMode.ordinal + 1) % PdfPaperMode.entries.size
                        paperMode = PdfPaperMode.entries[nextIdx]
                        onShowMessage("وضع القراءة: ${paperMode.arabicLabel}")
                    }
                )

                ReaderActionRow(
                    icon = Icons.Rounded.AutoFixHigh,
                    title = "توضيح الآيات وتغميق الخط",
                    subtitle = if (enhanceVerseClarity) "مفعّل" else "العرض الطبيعي للورق",
                    accentColor = tokens.accentGold,
                    testTag = "pdf_clarity_toggle",
                    onClick = {
                        enhanceVerseClarity = !enhanceVerseClarity
                        onShowMessage(
                            if (enhanceVerseClarity) "تم تفعيل وضع وضوح الآيات وتغميق الخط" else "تم تفعيل العرض الطبيعي للورق"
                        )
                    }
                )

                ReaderActionRow(
                    icon = if (zoomScale >= 2.55f) Icons.Rounded.ZoomOut else Icons.Rounded.ZoomIn,
                    title = "تكبير وتصغير الخط",
                    subtitle = "النسبة الحالية: ${(zoomScale * 100).roundToInt().toArabicIndic()}٪",
                    accentColor = tokens.accentGold,
                    testTag = "pdf_zoom_button",
                    onClick = {
                        val nextZoom = nextMushafZoomStep(zoomScale)
                        zoomScale = nextZoom
                        scope.launch {
                            preferencesRepository.setMushafPageZoom(nextZoom)
                        }
                        val pct = (nextZoom * 100).roundToInt().toArabicIndic()
                        onShowMessage("تكبير خط المصحف: $pct٪")
                    }
                )

                ReaderActionRow(
                    icon = if (isFullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                    title = if (isFullScreen) "إظهار شريط النظام" else "وضع الشاشة الكاملة",
                    subtitle = if (isFullScreen) "ملء الشاشة مفعّل" else "ملء الشاشة متوقف",
                    accentColor = tokens.accentGold,
                    testTag = "pdf_fullscreen_toggle",
                    onClick = {
                        isFullScreen = !isFullScreen
                        if (isFullScreen) showHud = false
                        showReaderActionsSheet = false
                    }
                )

                ReaderActionRow(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    title = "العودة",
                    subtitle = "الرجوع إلى قائمة السور",
                    accentColor = tokens.accentGold,
                    testTag = "pdf_back_button",
                    onClick = {
                        showReaderActionsSheet = false
                        onBack()
                    }
                )
            }
        }
    }

    if (showSurahIndexSheet) {
        var searchQuery by remember { mutableStateOf("") }
        val filteredSurahs = remember(searchQuery) {
            val trimmed = searchQuery.trim()
            val normalized = QuranRepository.normalizeArabicForSearch(trimmed)
            if (trimmed.isEmpty()) {
                QuranSeedData.allSurahs
            } else {
                QuranSeedData.allSurahs.filter { surah ->
                    surah.searchName.contains(trimmed, ignoreCase = true) ||
                        QuranRepository.normalizeArabicForSearch(surah.searchName).contains(normalized) ||
                        surah.nameArabic.contains(trimmed, ignoreCase = true) ||
                        surah.number.toString() == trimmed
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showSurahIndexSheet = false },
            containerColor = Color(0xFF10241E),
            contentColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سور المصحف المصوّر (١١٤ سورة)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tokens.accentGold.copy(alpha = 0.18f),
                        onClick = {
                            showSurahIndexSheet = false
                            activeSurahNumber = 0
                            pendingSyncIndex = 0
                            scope.launch {
                                pagerState.scrollToPage(0)
                                lazyListState.scrollToItem(0)
                            }
                        }
                    ) {
                        Text(
                            text = "المصحف كاملاً",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("ابحث باسم السورة أو رقمها…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredSurahs, key = { it.number }) { surah ->
                        val range = MushafPdfCatalog.pageRangeForSurah(surah.number)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.06f),
                            border = BorderStroke(0.8.dp, tokens.accentGold.copy(alpha = 0.22f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    showSurahIndexSheet = false
                                    jumpToSurah(surah.number)
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OctagonalSurahBadge(
                                        number = surah.number,
                                        strokeColor = tokens.accentGold,
                                        textColor = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = surah.nameArabic,
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 26.sp,
                                            lineHeight = 36.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${if (surah.revelationType == "Meccan") "مكية" else "مدنية"} • ${surah.ayahCount.toArabicIndic()} آية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.72f)
                                        )
                                    }
                                }
                                val pageBadge = if (range.first == range.last) {
                                    "ص ${range.first.toArabicIndic()}"
                                } else {
                                    "ص ${range.first.toArabicIndic()}–${range.last.toArabicIndic()}"
                                }
                                Text(
                                    text = pageBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = tokens.accentGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showQuickPageJumpSheet) {
        MushafQuickJumpSheet(
            currentRelativePage = relativePage,
            activePageCount = activePageCount,
            currentGlobalPage = absolutePage,
            totalGlobalPages = totalPages,
            isSurahScoped = activeSurahNumber in 1..114,
            surahName = displayedSurah.nameArabic,
            onDismiss = { showQuickPageJumpSheet = false },
            onJumpRelativePage = { targetRel ->
                showQuickPageJumpSheet = false
                scrollToRelativeIndex((targetRel - 1).coerceIn(0, activePageCount - 1), animate = false)
            },
            onJumpGlobalPage = { targetGlobal ->
                showQuickPageJumpSheet = false
                activeSurahNumber = 0
                val targetIdx = (targetGlobal - 1).coerceIn(0, totalPages - 1)
                pendingSyncIndex = targetIdx
                scope.launch {
                    if (readingMode == MushafReadingMode.VERTICAL_FEED) {
                        lazyListState.scrollToItem(targetIdx)
                    } else {
                        pagerState.scrollToPage(targetIdx)
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MushafQuickJumpSheet(
    currentRelativePage: Int,
    activePageCount: Int,
    currentGlobalPage: Int,
    totalGlobalPages: Int,
    isSurahScoped: Boolean,
    surahName: String,
    onDismiss: () -> Unit,
    onJumpRelativePage: (Int) -> Unit,
    onJumpGlobalPage: (Int) -> Unit
) {
    val tokens = LocalMiqatTokens.current
    var pageInput by remember(currentRelativePage, currentGlobalPage) {
        mutableStateOf(
            if (isSurahScoped) currentRelativePage.toString() else currentGlobalPage.toString()
        )
    }
    val maxPage = if (isSurahScoped) activePageCount else totalGlobalPages
    val currentJuz = remember(currentGlobalPage) { MushafPdfCatalog.juzForPage(currentGlobalPage) }

    val submitPage = {
        val parsed = pageInput.trim().toIntOrNull()
        if (parsed != null && parsed in 1..maxPage) {
            if (isSurahScoped) onJumpRelativePage(parsed) else onJumpGlobalPage(parsed)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF10241E),
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "الانتقال السريع بين الصفحات",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold
                    )
                    Text(
                        text = if (isSurahScoped) {
                            "$surahName • ${activePageCount.toArabicIndic()} صفحة"
                        } else {
                            "المصحف الشريف (${totalGlobalPages.toArabicIndic()} صفحة) • $surahName"
                        },
                        style = MaterialTheme.typography.bodySmall,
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { input ->
                        pageInput = input.filter { it.isDigit() }.take(4)
                    },
                    label = { Text("رقم الصفحة (١–${maxPage.toArabicIndic()})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(onGo = { submitPage() }),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_jump_page_input")
                )
                Button(
                    onClick = submitPage,
                    enabled = pageInput.toIntOrNull()?.let { it in 1..maxPage } == true,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = tokens.accentGold,
                        contentColor = Color(0xFF1A1404)
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("quick_jump_submit_button")
                ) {
                    Text("انتقال", fontWeight = FontWeight.Bold)
                }
            }

            // Quick relative step pills
            val currentVal = if (isSurahScoped) currentRelativePage else currentGlobalPage
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(-50, -10, -1, 1, 10, 50).forEach { delta ->
                    val target = (currentVal + delta).coerceIn(1, maxPage)
                    OutlinedButton(
                        onClick = {
                            if (isSurahScoped) onJumpRelativePage(target) else onJumpGlobalPage(target)
                        },
                        border = BorderStroke(0.9.dp, tokens.accentGold.copy(alpha = 0.45f)),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(11.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        val label = if (delta > 0) "+${delta.toArabicIndic()}" else "${delta.toArabicIndic()}"
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = tokens.accentGold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (!isSurahScoped) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "الانتقال السريع حسب الجزء (٣٠ جزءاً)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = tokens.accentGold
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(30) { idx ->
                            val juzNum = idx + 1
                            val startPage = MushafPdfCatalog.startPageForJuz(juzNum)
                            FilterChip(
                                selected = currentJuz == juzNum,
                                onClick = { onJumpGlobalPage(startPage) },
                                label = {
                                    Text(
                                        text = "ج ${juzNum.toArabicIndic()} • ص ${startPage.toArabicIndic()}",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                modifier = Modifier.testTag("quick_jump_juz_$juzNum")
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onJumpRelativePage(1) },
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("بداية السورة", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = { onJumpGlobalPage(currentGlobalPage) },
                        border = BorderStroke(1.dp, tokens.accentGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("فتح المصحف الكامل", color = tokens.accentGold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SingleMushafPageSlot(
    pageNumber: Int,
    targetWidthPx: Int,
    zoomScale: Float,
    showHud: Boolean,
    verticalScrollState: ScrollState,
    pdfEngine: MushafPdfEngine,
    colorFilter: ColorFilter?,
    paperMode: PdfPaperMode,
    pageAyahGroups: List<Pair<Int, List<AyahEntity>>>,
    onToggleHud: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val renderedBitmap by produceState<Bitmap?>(
        initialValue = null,
        pageNumber,
        targetWidthPx,
        context
    ) {
        value = runCatching {
            pdfEngine.renderPage(context, pageNumber, targetWidthPx)
        }.getOrNull()
    }

    val cropInsets = remember(pageNumber) { MushafPdfCatalog.cropInsetsForPage(pageNumber) }
    val elongationY = remember(pageNumber) { verticalElongationForPage(pageNumber) }
    val tallerAspectRatio = cropInsets.aspectRatio / elongationY

    val containerBg = when (paperMode) {
        PdfPaperMode.CRISP_WHITE -> Color.White
        PdfPaperMode.WARM_PARCHMENT -> Color(0xFFFAEDD1)
        PdfPaperMode.NIGHT_COMFORT -> Color(0xFF0D1405)
    }

    val borderStroke = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> BorderStroke(0.6.dp, LocalMiqatTokens.current.accentGold.copy(alpha = 0.22f))
        else -> BorderStroke(0.6.dp, LocalMiqatTokens.current.accentGold.copy(alpha = 0.25f))
    }

    val horizScrollState = rememberScrollState()
    LaunchedEffect(pageNumber, horizScrollState.maxValue, zoomScale) {
        if (zoomScale > 1.02f && horizScrollState.maxValue > 0) {
            horizScrollState.scrollTo(horizScrollState.maxValue / 2)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(0.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val baseWidthDp = maxWidth.coerceAtMost(840.dp)
        val scaledWidthDp = baseWidthDp * zoomScale

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScrollState),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(
                modifier = Modifier
                    .statusBarsPadding()
                    .height(if (showHud) 86.dp else 2.dp)
            )
            Box(
                modifier = if (zoomScale > 1.02f) {
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizScrollState)
                } else {
                    Modifier.fillMaxWidth()
                },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = containerBg,
                    border = borderStroke,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .width(scaledWidthDp)
                        .aspectRatio(tallerAspectRatio)
                        .testTag("mushaf_single_page_card_$pageNumber")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val pageBmp = renderedBitmap
                        if (pageBmp != null) {
                            Image(
                                bitmap = pageBmp.asImageBitmap(),
                                contentDescription = "صفحة المصحف ${pageNumber.toArabicIndic()}",
                                contentScale = ContentScale.FillBounds,
                                colorFilter = colorFilter,
                                filterQuality = FilterQuality.High,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = LocalMiqatTokens.current.accentGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "صفحة ${pageNumber.toArabicIndic()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (paperMode == PdfPaperMode.NIGHT_COMFORT) Color.White.copy(alpha = 0.7f) else Color.DarkGray
                                )
                            }
                        }
                    }
                }
            }

            if (pageAyahGroups.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                MushafPageAyahsExtension(
                    pageNumber = pageNumber,
                    ayahGroups = pageAyahGroups,
                    zoomScale = zoomScale,
                    paperMode = paperMode,
                    onToggleHud = onToggleHud,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 760.dp)
                        .padding(horizontal = 8.dp)
                )
            }

            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .height(if (showHud) 94.dp else 14.dp)
            )
        }
    }
}

@Composable
private fun VerticalFeedMushafPageCard(
    pageNumber: Int,
    relativePageIndex: Int,
    activePageCount: Int,
    isSurahScoped: Boolean,
    targetWidthPx: Int,
    zoomScale: Float,
    pdfEngine: MushafPdfEngine,
    colorFilter: ColorFilter?,
    paperMode: PdfPaperMode,
    pageAyahGroups: List<Pair<Int, List<AyahEntity>>>,
    onTapPage: () -> Unit,
    onDoubleTapPage: () -> Unit
) {
    val context = LocalContext.current.applicationContext
    val renderedBitmap by produceState<Bitmap?>(
        initialValue = null,
        pageNumber,
        targetWidthPx,
        context
    ) {
        value = runCatching {
            pdfEngine.renderPage(context, pageNumber, targetWidthPx)
        }.getOrNull()
    }

    val cropInsets = remember(pageNumber) { MushafPdfCatalog.cropInsetsForPage(pageNumber) }
    val elongationY = remember(pageNumber) { verticalElongationForPage(pageNumber) }
    val tallerAspectRatio = cropInsets.aspectRatio / elongationY
    val pageSurah = remember(pageNumber) { MushafPdfCatalog.surahForPage(pageNumber) }
    val pageJuz = remember(pageNumber) { MushafPdfCatalog.juzForPage(pageNumber) }
    val accentGold = LocalMiqatTokens.current.accentGold

    val containerBg = when (paperMode) {
        PdfPaperMode.CRISP_WHITE -> Color.White
        PdfPaperMode.WARM_PARCHMENT -> Color(0xFFFAEDD1)
        PdfPaperMode.NIGHT_COMFORT -> Color(0xFF0D1405)
    }

    val borderStroke = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> BorderStroke(1.dp, accentGold.copy(alpha = 0.28f))
        else -> BorderStroke(0.9.dp, accentGold.copy(alpha = 0.34f))
    }

    val metaTextColor = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> Color.White.copy(alpha = 0.78f)
        else -> Color(0xFF2B352F)
    }

    val horizScrollState = rememberScrollState()
    LaunchedEffect(pageNumber, horizScrollState.maxValue, zoomScale) {
        if (zoomScale > 1.02f && horizScrollState.maxValue > 0) {
            horizScrollState.scrollTo(horizScrollState.maxValue / 2)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Subtle feed-style page header divider (like a continuous reading card)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${pageSurah.nameArabic} • الجزء ${pageJuz.toArabicIndic()}",
                fontFamily = AmiriFontFamily,
                fontSize = 21.sp,
                lineHeight = 30.sp,
                fontWeight = FontWeight.Bold,
                color = metaTextColor
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = if (paperMode == PdfPaperMode.NIGHT_COMFORT) {
                    Color.White.copy(alpha = 0.09f)
                } else {
                    accentGold.copy(alpha = 0.16f)
                }
            ) {
                Text(
                    text = if (isSurahScoped) {
                        "صفحة ${relativePageIndex.toArabicIndic()} من ${activePageCount.toArabicIndic()} (${pageNumber.toArabicIndic()})"
                    } else {
                        "صفحة ${pageNumber.toArabicIndic()}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (paperMode == PdfPaperMode.NIGHT_COMFORT) accentGold else Color(0xFF5D4210),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val baseWidthDp = maxWidth.coerceAtMost(840.dp)
            val scaledWidthDp = baseWidthDp * zoomScale

            val horizontalModifier = if (zoomScale > 1.02f) {
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizScrollState)
            } else {
                Modifier.fillMaxWidth()
            }

            Box(
                modifier = horizontalModifier,
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = containerBg,
                    border = borderStroke,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .width(scaledWidthDp)
                        .aspectRatio(tallerAspectRatio)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { onTapPage() },
                                onDoubleTap = { onDoubleTapPage() }
                            )
                        }
                        .testTag("mushaf_feed_page_card_$pageNumber")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val pageBmp = renderedBitmap
                        if (pageBmp != null) {
                            Image(
                                bitmap = pageBmp.asImageBitmap(),
                                contentDescription = "صفحة المصحف ${pageNumber.toArabicIndic()}",
                                contentScale = ContentScale.FillBounds,
                                colorFilter = colorFilter,
                                filterQuality = FilterQuality.High,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                modifier = Modifier.align(Alignment.Center),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = accentGold,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(28.dp)
                                )
                                Text(
                                    text = "صفحة ${pageNumber.toArabicIndic()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (paperMode == PdfPaperMode.NIGHT_COMFORT) Color.White.copy(alpha = 0.7f) else Color.DarkGray
                                )
                            }
                        }
                    }
                }
            }
        }

        if (pageAyahGroups.isNotEmpty()) {
            MushafPageAyahsExtension(
                pageNumber = pageNumber,
                ayahGroups = pageAyahGroups,
                zoomScale = zoomScale,
                paperMode = paperMode,
                onToggleHud = onTapPage,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun MushafPageAyahsExtension(
    pageNumber: Int,
    ayahGroups: List<Pair<Int, List<AyahEntity>>>,
    zoomScale: Float,
    paperMode: PdfPaperMode,
    onToggleHud: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentGold = LocalMiqatTokens.current.accentGold
    val cardBg = when (paperMode) {
        PdfPaperMode.CRISP_WHITE -> Color(0xFFFCFDF9)
        PdfPaperMode.WARM_PARCHMENT -> Color(0xFFFBF0D9)
        PdfPaperMode.NIGHT_COMFORT -> Color(0xFF0E1B16)
    }
    val verseColor = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> Color(0xFFF7F2E4)
        else -> Color(0xFF101914)
    }
    val markerColor = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> accentGold
        else -> Color(0xFF8C6214)
    }
    val secondaryColor = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> Color.White.copy(alpha = 0.72f)
        else -> Color(0xFF47544D)
    }

    val scaleFactor = zoomScale.coerceIn(0.95f, 1.55f)
    val verseFontSize = (31f * scaleFactor).sp
    val verseLineHeight = (54f * scaleFactor).sp
    var expandedAyahKey by remember(pageNumber) { mutableStateOf<Int?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = cardBg,
            border = BorderStroke(0.9.dp, accentGold.copy(alpha = 0.36f)),
            shadowElevation = 2.dp,
            modifier = modifier.testTag("mushaf_page_ayahs_extension_$pageNumber")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleHud() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الآيات المباركة • صفحة ${pageNumber.toArabicIndic()}",
                        fontFamily = AmiriFontFamily,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = markerColor
                    )
                    Text(
                        text = "اضغط على أي آية للتفسير",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryColor
                    )
                }

                ayahGroups.forEachIndexed { groupIdx, (sNum, ayahs) ->
                    if (groupIdx > 0) {
                        HorizontalDivider(color = accentGold.copy(alpha = 0.24f))
                    }
                    val surahMeta = remember(sNum) {
                        QuranSeedData.allSurahs.getOrNull(sNum - 1)
                    }
                    if (surahMeta != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accentGold.copy(alpha = if (paperMode == PdfPaperMode.NIGHT_COMFORT) 0.14f else 0.12f),
                            border = BorderStroke(0.8.dp, accentGold.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "${surahMeta.nameArabic} • ${ayahs.first().numberInSurah.toArabicIndic()}–${ayahs.last().numberInSurah.toArabicIndic()}",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = verseColor,
                                    textAlign = TextAlign.Center
                                )
                                if (ayahs.first().numberInSurah == 1 && sNum != 1 && sNum != 9) {
                                    Text(
                                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = markerColor,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Continuous traditional Mushaf paragraph + individual clickable ayahs for crystal clarity
                    val joinedVerses = remember(ayahs, verseColor, markerColor) {
                        buildAnnotatedString {
                            ayahs.forEachIndexed { idx, ayah ->
                                withStyle(SpanStyle(color = verseColor)) {
                                    append(ayah.textUthmani)
                                }
                                withStyle(SpanStyle(color = markerColor, fontWeight = FontWeight.Bold)) {
                                    append(" ﴿${ayah.numberInSurah.toArabicIndic()}﴾ ")
                                }
                                if (idx != ayahs.lastIndex) {
                                    append(" ")
                                }
                            }
                        }
                    }
                    Text(
                        text = joinedVerses,
                        fontFamily = AmiriFontFamily,
                        fontSize = verseFontSize,
                        lineHeight = verseLineHeight,
                        textAlign = TextAlign.Justify,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleHud() }
                    )

                    HorizontalDivider(color = accentGold.copy(alpha = 0.18f))

                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ayahs.forEach { ayah ->
                            val isExpanded = expandedAyahKey == ayah.numberGlobal
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        expandedAyahKey = if (isExpanded) null else ayah.numberGlobal
                                    }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(color = verseColor)) {
                                            append(ayah.textUthmani)
                                        }
                                        withStyle(SpanStyle(color = markerColor, fontWeight = FontWeight.Bold)) {
                                            append("  ﴿${ayah.numberInSurah.toArabicIndic()}﴾")
                                        }
                                    },
                                    fontFamily = AmiriFontFamily,
                                    fontSize = verseFontSize,
                                    lineHeight = verseLineHeight,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                AnimatedVisibility(visible = isExpanded && !ayah.tafsirMuyassar.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = accentGold.copy(
                                            alpha = if (paperMode == PdfPaperMode.NIGHT_COMFORT) 0.12f else 0.10f
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "التفسير الميسّر: ${ayah.tafsirMuyassar.orEmpty()}",
                                            fontFamily = AmiriFontFamily,
                                            fontSize = 20.sp,
                                            lineHeight = 32.sp,
                                            color = secondaryColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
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

@Composable
private fun LongAyahsMushafFeed(
    surahs: List<com.example.data.local.SurahEntity>,
    surahAyahsCache: Map<Int, List<AyahEntity>>,
    listState: LazyListState,
    zoomScale: Float,
    paperMode: PdfPaperMode,
    showHud: Boolean,
    onTapBackground: () -> Unit
) {
    val accentGold = LocalMiqatTokens.current.accentGold
    val cardBg = when (paperMode) {
        PdfPaperMode.CRISP_WHITE -> Color.White
        PdfPaperMode.WARM_PARCHMENT -> Color(0xFFFAF0D6)
        PdfPaperMode.NIGHT_COMFORT -> Color(0xFF0D1914)
    }
    val verseColor = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> Color(0xFFF8F4E8)
        else -> Color(0xFF101814)
    }
    val markerColor = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> accentGold
        else -> Color(0xFF8C6214)
    }
    val secondaryColor = when (paperMode) {
        PdfPaperMode.NIGHT_COMFORT -> Color.White.copy(alpha = 0.72f)
        else -> Color(0xFF47544D)
    }

    val scaleFactor = zoomScale.coerceIn(0.95f, 1.55f)
    val verseFontSize = (34f * scaleFactor).sp
    val verseLineHeight = (58f * scaleFactor).sp
    var expandedAyahKey by remember { mutableStateOf<Int?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                top = if (showHud) 96.dp else 10.dp,
                bottom = if (showHud) 104.dp else 24.dp,
                start = 10.dp,
                end = 10.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("mushaf_long_ayahs_feed")
                .pointerInput(Unit) {
                    detectTapGestures(onTap = { onTapBackground() })
                }
        ) {
            items(
                items = surahs,
                key = { surah -> "long_surah_${surah.number}" }
            ) { surah ->
                val ayahs = surahAyahsCache[surah.number].orEmpty()
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, accentGold.copy(alpha = 0.42f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 780.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accentGold.copy(
                                alpha = if (paperMode == PdfPaperMode.NIGHT_COMFORT) 0.16f else 0.14f
                            ),
                            border = BorderStroke(1.dp, accentGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTapBackground() }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val revelationArabic = if (surah.revelationType == "Meccan") "مكية" else "مدنية"
                                Text(
                                    text = "${surah.nameArabic} • ${surah.ayahCount.toArabicIndic()} آية • $revelationArabic",
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = verseColor,
                                    textAlign = TextAlign.Center
                                )
                                if (surah.number != 1 && surah.number != 9) {
                                    Text(
                                        text = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 27.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = markerColor,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }

                        if (ayahs.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(
                                    color = accentGold,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        } else {
                            ayahs.forEach { ayah ->
                                val isExpanded = expandedAyahKey == ayah.numberGlobal
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            expandedAyahKey = if (isExpanded) null else ayah.numberGlobal
                                        }
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(SpanStyle(color = verseColor)) {
                                                append(ayah.textUthmani)
                                            }
                                            withStyle(SpanStyle(color = markerColor, fontWeight = FontWeight.Bold)) {
                                                append("  ﴿${ayah.numberInSurah.toArabicIndic()}﴾")
                                            }
                                        },
                                        fontFamily = AmiriFontFamily,
                                        fontSize = verseFontSize,
                                        lineHeight = verseLineHeight,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    AnimatedVisibility(visible = isExpanded && !ayah.tafsirMuyassar.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = accentGold.copy(
                                                alpha = if (paperMode == PdfPaperMode.NIGHT_COMFORT) 0.12f else 0.10f
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "التفسير الميسّر: ${ayah.tafsirMuyassar.orEmpty()}",
                                                fontFamily = AmiriFontFamily,
                                                fontSize = 21.sp,
                                                lineHeight = 33.sp,
                                                color = secondaryColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                if (ayah != ayahs.last()) {
                                    HorizontalDivider(color = accentGold.copy(alpha = 0.14f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.12f)),
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = null,
                tint = accentColor.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
