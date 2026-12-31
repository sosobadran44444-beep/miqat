package com.example

import android.Manifest
import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.alarm.MiqatNotificationHelper
import com.example.data.local.MushafPdfCatalog
import com.example.data.preferences.UserPreferencesState
import com.example.di.AppContainer
import com.example.ui.components.AnimatedAppBackdrop
import com.example.ui.components.AutoUpdateAvailableBanner
import com.example.ui.components.Glass3DCard
import com.example.ui.components.Glass3DPill
import com.example.ui.components.QuranAdvancedPlayerSheet
import com.example.ui.components.QuranDownloadsManagerSheet
import com.example.ui.components.QuranGlobalMiniPlayerBar
import com.example.ui.components.rememberReduceMotionEnabled
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.MushafPdfReaderScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.QuranListScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.LocalMiqatTokens
import com.example.ui.theme.MiqatTheme
import com.example.ui.viewmodel.AdhkarTab
import com.example.ui.viewmodel.DhikrViewModel
import com.example.ui.viewmodel.PrayerViewModel
import com.example.ui.viewmodel.QuranListViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch

private object AppRoutes {
    const val PRAYER_TIMES = "prayer_times"
    const val QURAN_LIST = "quran_list"
    const val ADHKAR = "adhkar"
    const val QIBLA = "qibla"
    const val SETTINGS = "settings"
    const val MUSHAF_PDF_READER = "mushaf_pdf_reader?surah={surah}&page={page}"

    fun mushafPdfSurah(surahNumber: Int): String {
        val clamped = surahNumber.coerceIn(1, 114)
        return "mushaf_pdf_reader?surah=$clamped&page=${MushafPdfCatalog.pageForSurah(clamped)}"
    }

    fun mushafPdfReader(page: Int = 1) =
        "mushaf_pdf_reader?surah=0&page=${page.coerceIn(1, 569)}"
}

private data class TopLevelDestination(
    val route: String,
    val labelResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MiqatNotificationHelper.ensureChannels(applicationContext)
        enableEdgeToEdge()
        setContent {
            val prefs by appContainer.preferencesRepository.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferencesState())
            MiqatTheme(
                palette = prefs.appThemePalette,
                accentOverride = prefs.appAccentColor,
                backgroundStyle = prefs.appBackgroundStyle
            ) {
                MiqatApp(appContainer = appContainer)
            }
        }
    }

    override fun onDestroy() {
        if (isFinishing) {
            appContainer.quranAudioManager.stop()
        }
        super.onDestroy()
    }
}

@Composable
fun MiqatApp(appContainer: AppContainer) {
    val context = LocalContext.current.applicationContext
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        MiqatNotificationHelper.ensureChannels(context)
        appContainer.preferencesRepository.resetMushafZoomV1IfNeeded()
        launch(kotlinx.coroutines.Dispatchers.IO) {
            appContainer.quranRepository.preloadAllSurahsOffline()
        }
    }

    val showMessage: (String) -> Unit = remember(snackbarHostState, scope) {
        { message ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
    }

    val prayerViewModel: PrayerViewModel = viewModel(
        factory = PrayerViewModel.provideFactory(
            appContext = context,
            prayerTimesRepository = appContainer.prayerTimesRepository,
            weatherRepository = appContainer.weatherRepository,
            preferencesRepository = appContainer.preferencesRepository,
            locationHelper = appContainer.locationHelper
        )
    )
    val quranListViewModel: QuranListViewModel = viewModel(
        factory = QuranListViewModel.provideFactory(
            quranRepository = appContainer.quranRepository,
            preferencesRepository = appContainer.preferencesRepository,
            quranAudioManager = appContainer.quranAudioManager
        )
    )
    val dhikrViewModel: DhikrViewModel = viewModel(
        factory = DhikrViewModel.provideFactory(
            appContext = context,
            dhikrRepository = appContainer.dhikrRepository,
            preferencesRepository = appContainer.preferencesRepository
        )
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = SettingsViewModel.provideFactory(
            appContext = context,
            preferencesRepository = appContainer.preferencesRepository,
            adhanAudioManager = appContainer.adhanAudioManager,
            appUpdateRepository = appContainer.appUpdateRepository,
            prayerTimesRepository = appContainer.prayerTimesRepository
        )
    )

    val preferences by prayerViewModel.preferences.collectAsStateWithLifecycle()
    val audioState by appContainer.quranAudioManager.audioState.collectAsStateWithLifecycle()
    val appUpdateState by settingsViewModel.appUpdateState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    var focusUpdatesSectionToken by remember { mutableIntStateOf(0) }
    var focusSalawatSectionToken by remember { mutableIntStateOf(0) }
    var showAdvancedPlayerSheet by remember { mutableStateOf(false) }
    var showDownloadsManagerSheet by remember { mutableStateOf(false) }

    val playUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_CANCELED) {
            showMessage("تم تأجيل التحديث، يمكنك التحديث لاحقاً من الإعدادات")
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    appContainer.appUpdateRepository.registerListener()
                    appContainer.appUpdateRepository.resumeInProgressPlayUpdateIfNeeded(playUpdateLauncher)
                }
                Lifecycle.Event.ON_STOP -> {
                    appContainer.appUpdateRepository.unregisterListener()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            appContainer.appUpdateRepository.unregisterListener()
        }
    }

    LaunchedEffect(Unit) {
        settingsViewModel.checkForUpdates(manual = false)
    }

    val gpsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            showMessage("جاري تحديد منطقتك بدقة الـ GPS…")
            prayerViewModel.refreshLocationFromGps()
        } else {
            showMessage("تم رفض إذن الموقع؛ يمكنك اختيار المنطقة يدوياً")
        }
    }

    val requestGpsPermissions: () -> Unit = {
        gpsPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val topDestinations = remember {
        listOf(
            TopLevelDestination(
                route = AppRoutes.PRAYER_TIMES,
                labelResId = R.string.nav_prayer_times,
                selectedIcon = Icons.Rounded.Home,
                unselectedIcon = Icons.Outlined.Home,
                testTag = "nav_prayer_times"
            ),
            TopLevelDestination(
                route = AppRoutes.QIBLA,
                labelResId = R.string.nav_qibla,
                selectedIcon = Icons.Rounded.Explore,
                unselectedIcon = Icons.Outlined.Explore,
                testTag = "nav_qibla"
            ),
            TopLevelDestination(
                route = AppRoutes.QURAN_LIST,
                labelResId = R.string.nav_quran,
                selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
                unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
                testTag = "nav_quran"
            ),
            TopLevelDestination(
                route = AppRoutes.ADHKAR,
                labelResId = R.string.nav_adhkar,
                selectedIcon = Icons.Rounded.NightsStay,
                unselectedIcon = Icons.Outlined.NightsStay,
                testTag = "nav_adhkar"
            ),
            TopLevelDestination(
                route = AppRoutes.SETTINGS,
                labelResId = R.string.nav_settings,
                selectedIcon = Icons.Rounded.MoreHoriz,
                unselectedIcon = Icons.Outlined.MoreHoriz,
                testTag = "nav_settings"
            )
        )
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute in topDestinations.map { it.route }
    val isFullScreenReader = currentRoute?.startsWith("mushaf_pdf_reader") == true

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val tokens = LocalMiqatTokens.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        AnimatedAppBackdrop(
            style = tokens.backgroundStyle,
            tokens = tokens,
            timeZoneId = preferences.timeZoneId,
            modifier = Modifier.fillMaxSize()
        )

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            contentWindowInsets = if (isFullScreenReader) WindowInsets(0, 0, 0, 0) else WindowInsets.statusBars,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    if (showTopLevelNav && useNavigationRail) {
                        Glass3DCard(
                            shape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                            elevation = 10.dp,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            NavigationRail(
                                containerColor = Color.Transparent,
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                topDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = stringResource(id = dest.labelResId)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(id = dest.labelResId),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        if (showTopLevelNav) {
                            AutoUpdateAvailableBanner(
                                updateState = appUpdateState,
                                lastSeenVersionCode = preferences.lastSeenVersionCode,
                                onCheckUpdatesNow = { settingsViewModel.checkForUpdates(manual = true) },
                                onStartPlayUpdate = { info ->
                                    if (!settingsViewModel.startPlayUpdate(playUpdateLauncher, info, preferImmediate = false)) {
                                        showMessage("تعذّر بدء التحديث الآن، حاول مرة أخرى لاحقاً")
                                    }
                                },
                                onCompletePlayUpdate = { settingsViewModel.completePlayUpdate() },
                                onOpenRemoteRelease = { url ->
                                    if (!settingsViewModel.openReleaseUrl(url)) {
                                        showMessage("تعذّر فتح رابط التحديث")
                                    }
                                },
                                onAcknowledgeNewVersion = { versionCode ->
                                    settingsViewModel.markChangelogSeen(versionCode)
                                },
                                onOpenUpdatesSettings = {
                                    focusUpdatesSectionToken += 1
                                    navigateTopLevel(AppRoutes.SETTINGS)
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                        val reduceMotion = rememberReduceMotionEnabled()
                        val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                        val endDirection = if (isRtl) -1 else 1
                        val topLevelRouteSet = remember(topDestinations) {
                            topDestinations.map { it.route }.toSet()
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = AppRoutes.PRAYER_TIMES,
                                enterTransition = {
                                    val fromRoute = initialState.destination.route
                                    val toRoute = targetState.destination.route
                                    when {
                                        reduceMotion -> EnterTransition.None
                                        toRoute?.startsWith("mushaf_pdf_reader") == true ->
                                            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                                scaleIn(tween(220, easing = FastOutSlowInEasing), initialScale = 0.96f)
                                        fromRoute in topLevelRouteSet && toRoute in topLevelRouteSet ->
                                            fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                                slideInVertically(tween(180, easing = FastOutSlowInEasing)) { 20 }
                                        else ->
                                            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { endDirection * (it / 5) }
                                    }
                                },
                                exitTransition = {
                                    val fromRoute = initialState.destination.route
                                    val toRoute = targetState.destination.route
                                    when {
                                        reduceMotion -> ExitTransition.None
                                        toRoute?.startsWith("mushaf_pdf_reader") == true ->
                                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                                        fromRoute in topLevelRouteSet && toRoute in topLevelRouteSet ->
                                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                                        else ->
                                            fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -endDirection * (it / 8) }
                                    }
                                },
                                popEnterTransition = {
                                    val fromRoute = initialState.destination.route
                                    val toRoute = targetState.destination.route
                                    when {
                                        reduceMotion -> EnterTransition.None
                                        fromRoute?.startsWith("mushaf_pdf_reader") == true ->
                                            fadeIn(tween(180, easing = FastOutSlowInEasing))
                                        fromRoute in topLevelRouteSet && toRoute in topLevelRouteSet ->
                                            fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                                slideInVertically(tween(180, easing = FastOutSlowInEasing)) { 20 }
                                        else ->
                                            fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -endDirection * (it / 8) }
                                    }
                                },
                                popExitTransition = {
                                    val fromRoute = initialState.destination.route
                                    val toRoute = targetState.destination.route
                                    when {
                                        reduceMotion -> ExitTransition.None
                                        fromRoute?.startsWith("mushaf_pdf_reader") == true ->
                                            fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                                                scaleOut(tween(200, easing = FastOutSlowInEasing), targetScale = 0.96f)
                                        fromRoute in topLevelRouteSet && toRoute in topLevelRouteSet ->
                                            fadeOut(tween(150, easing = FastOutSlowInEasing))
                                        else ->
                                            fadeOut(tween(180, easing = FastOutSlowInEasing)) +
                                                slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { endDirection * (it / 5) }
                                    }
                                }
                            ) {
                            composable(AppRoutes.PRAYER_TIMES) {
                                PrayerTimesScreen(
                                    viewModel = prayerViewModel,
                                    onOpenQibla = { navigateTopLevel(AppRoutes.QIBLA) },
                                    onOpenQuran = { navigateTopLevel(AppRoutes.QURAN_LIST) },
                                    onOpenAdhkar = {
                                        dhikrViewModel.onTabSelected(AdhkarTab.ADHKAR_TASBIH)
                                        navigateTopLevel(AppRoutes.ADHKAR)
                                    },
                                    onOpenProphetStories = {
                                        dhikrViewModel.onTabSelected(AdhkarTab.PROPHET_STORIES)
                                        navigateTopLevel(AppRoutes.ADHKAR)
                                    },
                                    onOpenWidgetSettings = { navigateTopLevel(AppRoutes.SETTINGS) },
                                    onShowMessage = showMessage
                                )
                            }

                            composable(AppRoutes.QURAN_LIST) {
                                QuranListScreen(
                                    viewModel = quranListViewModel,
                                    onOpenPdfSurah = { surahNumber ->
                                        navController.navigate(AppRoutes.mushafPdfSurah(surahNumber))
                                    },
                                    onOpenPdfFull = { page ->
                                        navController.navigate(AppRoutes.mushafPdfReader(page))
                                    },
                                    onOpenFullPlayer = { showAdvancedPlayerSheet = true },
                                    onOpenDownloadsManager = { showDownloadsManagerSheet = true },
                                    onShowMessage = showMessage
                                )
                            }

                            composable(AppRoutes.ADHKAR) {
                                AdhkarScreen(
                                    viewModel = dhikrViewModel,
                                    onShowMessage = showMessage,
                                    onOpenSalawatSettings = {
                                        focusSalawatSectionToken += 1
                                        navigateTopLevel(AppRoutes.SETTINGS)
                                    }
                                )
                            }

                            composable(
                                route = AppRoutes.MUSHAF_PDF_READER,
                                arguments = listOf(
                                    navArgument("surah") {
                                        type = NavType.IntType
                                        defaultValue = 0
                                    },
                                    navArgument("page") {
                                        type = NavType.IntType
                                        defaultValue = 1
                                    }
                                )
                            ) { entry ->
                                val surahNum = entry.arguments?.getInt("surah") ?: 0
                                val initialPage = entry.arguments?.getInt("page") ?: preferences.lastPdfMushafPage
                                MushafPdfReaderScreen(
                                    surahNumber = surahNum,
                                    initialPage = initialPage,
                                    preferencesRepository = appContainer.preferencesRepository,
                                    quranRepository = appContainer.quranRepository,
                                    quranAudioManager = appContainer.quranAudioManager,
                                    onOpenAudioPlayer = { showAdvancedPlayerSheet = true },
                                    onBack = { navController.popBackStack() },
                                    onShowMessage = showMessage
                                )
                            }

                            composable(AppRoutes.QIBLA) {
                                QiblaScreen(
                                    preferences = preferences,
                                    onRequestGps = requestGpsPermissions
                                )
                            }

                            composable(AppRoutes.SETTINGS) {
                                SettingsScreen(
                                    viewModel = settingsViewModel,
                                    onRequestGps = requestGpsPermissions,
                                    onShowMessage = showMessage,
                                    onStartPlayUpdate = { info ->
                                        if (!settingsViewModel.startPlayUpdate(playUpdateLauncher, info, preferImmediate = false)) {
                                            showMessage("تعذّر بدء التحديث عبر Google Play الآن")
                                        }
                                    },
                                    focusUpdatesSectionToken = focusUpdatesSectionToken,
                                    focusSalawatSectionToken = focusSalawatSectionToken
                                )
                            }
                        }
                    }
                    }
                }

                if (showTopLevelNav && !useNavigationRail) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(118.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        tokens.background.copy(alpha = 0f),
                                        tokens.background
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        androidx.compose.animation.AnimatedVisibility(visible = audioState.isActive) {
                            QuranGlobalMiniPlayerBar(
                                audioState = audioState,
                                onOpenFullPlayer = { showAdvancedPlayerSheet = true },
                                onTogglePlayPause = quranListViewModel::toggleAudioPlayPause,
                                onNextSurah = quranListViewModel::playNextSurah,
                                onPreviousSurah = quranListViewModel::playPreviousSurah,
                                onClose = quranListViewModel::stopAudio,
                                modifier = Modifier.widthIn(max = 560.dp)
                            )
                        }
                        ContemporaryFloatingNavDock(
                            destinations = topDestinations,
                            currentRoute = currentRoute,
                            onSelect = navigateTopLevel,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else if (showTopLevelNav && useNavigationRail && audioState.isActive) {
                    QuranGlobalMiniPlayerBar(
                        audioState = audioState,
                        onOpenFullPlayer = { showAdvancedPlayerSheet = true },
                        onTogglePlayPause = quranListViewModel::toggleAudioPlayPause,
                        onNextSurah = quranListViewModel::playNextSurah,
                        onPreviousSurah = quranListViewModel::playPreviousSurah,
                        onClose = quranListViewModel::stopAudio,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .widthIn(max = 560.dp)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        if (showAdvancedPlayerSheet) {
            QuranAdvancedPlayerSheet(
                audioState = audioState,
                onDismiss = { showAdvancedPlayerSheet = false },
                onTogglePlayPause = quranListViewModel::toggleAudioPlayPause,
                onSeekTo = quranListViewModel::seekAudioTo,
                onSeekRelative = quranListViewModel::seekAudioRelative,
                onNextSurah = quranListViewModel::playNextSurah,
                onPreviousSurah = quranListViewModel::playPreviousSurah,
                onCycleRepeatMode = quranListViewModel::cycleRepeatMode,
                onSelectSpeed = quranListViewModel::setPlaybackSpeed,
                onSelectSleepTimer = quranListViewModel::setSleepTimer,
                onSelectReciter = { reciter -> quranListViewModel.selectReciter(reciter) },
                onDownloadCurrentSurah = {
                    val sNum = audioState.surahNumber ?: return@QuranAdvancedPlayerSheet
                    appContainer.quranAudioManager.downloadSurahForOffline(
                        surahNumber = sNum,
                        reciter = audioState.reciter
                    ) { _, msg -> showMessage(msg) }
                },
                onCancelDownload = quranListViewModel::cancelDownloads,
                onDeleteCurrentDownload = {
                    val sNum = audioState.surahNumber ?: return@QuranAdvancedPlayerSheet
                    quranListViewModel.deleteDownloadedSurah(sNum, audioState.reciter)
                    showMessage("تم حذف ملف التلاوة المحفوظ")
                },
                onOpenDownloadsManager = {
                    showAdvancedPlayerSheet = false
                    showDownloadsManagerSheet = true
                },
                onOpenInMushaf = { surahNum ->
                    navController.navigate(AppRoutes.mushafPdfSurah(surahNum))
                },
                onStop = quranListViewModel::stopAudio
            )
        }

        if (showDownloadsManagerSheet) {
            QuranDownloadsManagerSheet(
                audioState = audioState,
                selectedReciter = preferences.quranReciter,
                onDismiss = { showDownloadsManagerSheet = false },
                onPlayDownloaded = { surahNum, reciter ->
                    quranListViewModel.playSurahByNumber(surahNum, reciter)
                    showAdvancedPlayerSheet = true
                },
                onDeleteDownloaded = { surahNum, reciter ->
                    quranListViewModel.deleteDownloadedSurah(surahNum, reciter)
                    showMessage("تم حذف السورة من التنزيلات")
                },
                onDeleteAllForReciter = { reciter ->
                    quranListViewModel.deleteAllDownloadsForReciter(reciter)
                    showMessage("تم حذف جميع تنزيلات ${reciter.arabicName}")
                },
                onBatchDownload = { surahs, reciter ->
                    quranListViewModel.enqueueBatchDownloads(surahs, reciter) { msg -> showMessage(msg) }
                },
                onCancelDownloads = quranListViewModel::cancelDownloads
            )
        }
    }
}

@Composable
private fun ContemporaryFloatingNavDock(
    destinations: List<TopLevelDestination>,
    currentRoute: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalMiqatTokens.current
    Glass3DCard(
        shape = RoundedCornerShape(30.dp),
        elevation = 16.dp,
        glassOpacityBoost = 0.12f,
        modifier = modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            destinations.forEach { dest ->
                val selected = currentRoute == dest.route
                val itemColor by animateColorAsState(
                    targetValue = if (selected) tokens.accentGold else tokens.onSurfaceVariant,
                    animationSpec = tween(220),
                    label = "nav_color_${dest.route}"
                )
                if (selected) {
                    Glass3DPill(
                        isHighlighted = true,
                        onClick = { onSelect(dest.route) },
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag(dest.testTag)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = dest.selectedIcon,
                                contentDescription = stringResource(id = dest.labelResId),
                                tint = itemColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = stringResource(id = dest.labelResId),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = itemColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onSelect(dest.route) }
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = dest.unselectedIcon,
                                contentDescription = stringResource(id = dest.labelResId),
                                tint = itemColor,
                                modifier = Modifier.size(21.dp)
                            )
                            Text(
                                text = stringResource(id = dest.labelResId),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = itemColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
