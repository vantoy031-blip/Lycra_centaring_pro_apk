package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.AppStrings
import com.example.domain.LocalAppStrings
import com.example.domain.stringsFor
import com.example.performance.AdaptivePerformanceMonitor
import com.example.performance.EffectivePerformanceTier
import com.example.performance.LocalPerformanceTier
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.ProductionViewModel
import com.example.ui.components.IndustrialTabBar
import com.example.ui.components.LycraIntroOverlay
import com.example.ui.components.ProductionImagePreviewDialog
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.ConeToBagScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InspectionScreen
import com.example.ui.screens.JoyScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProductionHistoryScreen
import com.example.ui.screens.ProductionReportsScreen
import com.example.ui.screens.ReportImagePreviewDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.IndAmber
import com.example.ui.theme.IndIvory
import com.example.ui.theme.IndIvoryBright
import com.example.ui.theme.IndNavy
import com.example.ui.theme.IndNavyDeep
import com.example.ui.theme.IndNavyLight
import com.example.ui.theme.IndSilverGrey
import com.example.ui.theme.LycraCenteringTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val productionViewModel: ProductionViewModel by viewModels()
    private lateinit var performanceMonitor: AdaptivePerformanceMonitor

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        performanceMonitor = AdaptivePerformanceMonitor(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            val effectiveTier by performanceMonitor.effectiveTier.collectAsStateWithLifecycle()
            val displayRefreshHz by performanceMonitor.displayRefreshHz.collectAsStateWithLifecycle()
            val observedFps by performanceMonitor.observedFps.collectAsStateWithLifecycle()

            LaunchedEffect(effectiveTier) {
                performanceMonitor.applyPreferredRefreshRate(this@MainActivity, effectiveTier)
            }

            LycraCenteringTheme {
                LycraCenteringApp(
                    viewModel = viewModel,
                    productionViewModel = productionViewModel,
                    performanceMonitor = performanceMonitor,
                    effectiveTier = effectiveTier,
                    displayRefreshHz = displayRefreshHz,
                    observedFps = observedFps
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::performanceMonitor.isInitialized) {
            performanceMonitor.start()
        }
    }

    override fun onPause() {
        if (::performanceMonitor.isInitialized) {
            performanceMonitor.stop()
        }
        super.onPause()
    }
}

private data class TopNavItem(
    val screen: AppScreen,
    val labelSelector: (AppStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomNavItems = listOf(
    TopNavItem(AppScreen.Home, { it.navHome }, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(AppScreen.ConeToBag, { it.navConeToBag }, Icons.Filled.Calculate, Icons.Outlined.Calculate, "nav_cone_to_bag"),
    TopNavItem(AppScreen.Joy, { it.v3.navJoyShort }, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_joy"),
    TopNavItem(AppScreen.ProductionReports(), { it.navReportsShort }, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    TopNavItem(AppScreen.ProductionHistory, { it.navHistoryShort }, Icons.Filled.History, Icons.Outlined.History, "nav_history")
)

private val railNavItems = listOf(
    TopNavItem(AppScreen.Home, { it.navHome }, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(AppScreen.ConeToBag, { it.navConeToBag }, Icons.Filled.Calculate, Icons.Outlined.Calculate, "nav_cone_to_bag"),
    TopNavItem(AppScreen.Library(), { it.navLibrary }, Icons.Filled.Palette, Icons.Outlined.Palette, "nav_library"),
    TopNavItem(AppScreen.Joy, { it.v3.navJoyShort }, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_joy"),
    TopNavItem(AppScreen.ProductionReports(), { it.navReportsShort }, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    TopNavItem(AppScreen.ProductionHistory, { it.navHistoryShort }, Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    TopNavItem(AppScreen.Settings, { it.navSettings }, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
    TopNavItem(AppScreen.About, { it.navAbout }, Icons.Filled.Info, Icons.Outlined.Info, "nav_about")
)

@Composable
private fun LycraCenteringApp(
    viewModel: MainViewModel,
    productionViewModel: ProductionViewModel,
    performanceMonitor: AdaptivePerformanceMonitor,
    effectiveTier: EffectivePerformanceTier,
    displayRefreshHz: Float,
    observedFps: Int
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val introVisible by viewModel.introVisible.collectAsStateWithLifecycle()
    val machineInput by viewModel.machineInput.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearch.collectAsStateWithLifecycle()
    val reportSearch by viewModel.reportSearch.collectAsStateWithLifecycle()
    val lastUndo by viewModel.lastUndo.collectAsStateWithLifecycle()
    val reportPreview by viewModel.reportPreview.collectAsStateWithLifecycle()

    // Version 02 Production State
    val counts by productionViewModel.counts.collectAsStateWithLifecycle()
    val lots by productionViewModel.lots.collectAsStateWithLifecycle()
    val colors by productionViewModel.colors.collectAsStateWithLifecycle()
    val combinations by productionViewModel.combinations.collectAsStateWithLifecycle()
    val profiles by productionViewModel.profiles.collectAsStateWithLifecycle()
    val productionEntries by productionViewModel.entries.collectAsStateWithLifecycle()
    val nextUndoOp by productionViewModel.nextUndoOp.collectAsStateWithLifecycle()
    val nextRedoOp by productionViewModel.nextRedoOp.collectAsStateWithLifecycle()
    val selectedProfileId by productionViewModel.selectedProfileId.collectAsStateWithLifecycle()
    val coneInput by productionViewModel.coneInput.collectAsStateWithLifecycle()
    val entryNotes by productionViewModel.entryNotes.collectAsStateWithLifecycle()
    val prodPreview by productionViewModel.previewState.collectAsStateWithLifecycle()
    val verificationResult by productionViewModel.verificationResult.collectAsStateWithLifecycle()
    val joyMessages by productionViewModel.joyMessages.collectAsStateWithLifecycle()
    val isJoyThinking by productionViewModel.isJoyThinking.collectAsStateWithLifecycle()

    val appStrings = remember(settings.language) { stringsFor(settings.language) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(settings.performanceMode) {
        performanceMonitor.setMode(settings.performanceMode)
    }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { message -> snackbarHostState.showSnackbar(message) }
    }
    LaunchedEffect(Unit) {
        productionViewModel.messages.collect { message -> snackbarHostState.showSnackbar(message) }
    }

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalPerformanceTier provides effectiveTier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (currentScreen !is AppScreen.Home && currentScreen !is AppScreen.Inspect && !introVisible) {
                BackHandler { viewModel.navigateTo(AppScreen.Home) }
            }

            // Dedicated full-screen landscape-auto Centering Inspection workspace (v1 preserved untouched)
            if (currentScreen is AppScreen.Inspect) {
                val inspectScreen = currentScreen as AppScreen.Inspect
                val activeData = remember(allSessions, inspectScreen.sessionId) {
                    allSessions.firstOrNull { it.session.id == inspectScreen.sessionId }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    InspectionScreen(
                        data = activeData,
                        settings = settings,
                        lastUndo = lastUndo,
                        onBack = { viewModel.navigateTo(AppScreen.Home) },
                        onMarkSpindle = { num -> viewModel.markSpindle(inspectScreen.sessionId, num) },
                        onClearSpindle = { num -> viewModel.clearSpindle(inspectScreen.sessionId, num) },
                        onUndo = viewModel::undoLastAction,
                        onToggleComplete = { completed -> viewModel.toggleSessionComplete(inspectScreen.sessionId, completed) },
                        onOpenReport = { viewModel.navigateTo(AppScreen.Reports(initialSessionId = inspectScreen.sessionId)) },
                        onToggleSound = viewModel::setSoundEnabled,
                        onChangeDensity = viewModel::setKeyDensity
                    )
                }
                ReportImagePreviewDialog(
                    state = reportPreview,
                    onDismiss = viewModel::dismissReportPreview,
                    onSave = viewModel::savePreviewBitmap,
                    onShare = viewModel::sharePreviewBitmap
                )
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(IndIvory)
                ) {
                    val useNavigationRail = maxWidth >= 600.dp

                    val screenContent: @Composable (Modifier) -> Unit = { contentModifier ->
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = {
                                when (effectiveTier) {
                                    EffectivePerformanceTier.POWER_SAVING ->
                                        EnterTransition.None togetherWith ExitTransition.None
                                    EffectivePerformanceTier.BALANCED ->
                                        fadeIn(tween(110)) togetherWith fadeOut(tween(90))
                                    EffectivePerformanceTier.HIGH ->
                                        fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                                }
                            },
                            modifier = contentModifier,
                            label = "screen_switch"
                        ) { screen ->
                            when (screen) {
                                is AppScreen.Home -> HomeScreen(
                                    machineInput = machineInput,
                                    sessions = allSessions,
                                    productionEntries = productionEntries,
                                    productionProfiles = profiles,
                                    onMachineInputChange = viewModel::updateMachineInput,
                                    onStartInspection = viewModel::startNewInspection,
                                    onResumeSession = viewModel::reopenInspection,
                                    onNavigate = viewModel::navigateTo
                                )

                                is AppScreen.ConeToBag -> ConeToBagScreen(
                                    profiles = profiles,
                                    entries = productionEntries,
                                    selectedProfileId = selectedProfileId,
                                    coneInput = coneInput,
                                    entryNotes = entryNotes,
                                    nextUndoOp = nextUndoOp,
                                    nextRedoOp = nextRedoOp,
                                    onSelectProfile = productionViewModel::selectProfile,
                                    onConeInputChange = productionViewModel::updateConeInput,
                                    onNotesChange = productionViewModel::updateEntryNotes,
                                    onSaveEntry = productionViewModel::saveProductionEntry,
                                    onUndo = productionViewModel::undo,
                                    onRedo = productionViewModel::redo,
                                    onOpenLibrary = { tab -> viewModel.navigateTo(AppScreen.Library(tab)) },
                                    onOpenHistory = { viewModel.navigateTo(AppScreen.ProductionHistory) }
                                )

                                is AppScreen.Library -> LibraryScreen(
                                    initialTab = screen.initialTab,
                                    profiles = profiles,
                                    counts = counts,
                                    lots = lots,
                                    colors = colors,
                                    combinations = combinations,
                                    onSaveProfile = { c, l, cols, id -> productionViewModel.saveProfile(c, l, cols, id) },
                                    onDeleteProfile = productionViewModel::deleteProfile,
                                    getProfileRefs = productionViewModel::getProfileReferenceCount,
                                    onSaveCount = productionViewModel::saveCount,
                                    onDeleteCount = productionViewModel::deleteCount,
                                    getCountRefs = productionViewModel::getCountReferenceCount,
                                    onSaveLot = productionViewModel::saveLot,
                                    onDeleteLot = productionViewModel::deleteLot,
                                    getLotRefs = productionViewModel::getLotReferenceCount,
                                    onSaveColor = productionViewModel::saveColor,
                                    onDeleteColor = productionViewModel::deleteColor,
                                    onSaveCombination = productionViewModel::saveCombination,
                                    onDeleteCombination = productionViewModel::deleteCombination
                                )

                                is AppScreen.History -> Column(modifier = Modifier.fillMaxSize()) {
                                    DualModeTopSwitcher(
                                        firstLabel = appStrings.navCenteringHistory,
                                        secondLabel = appStrings.navProdHistory,
                                        firstSelected = true,
                                        onSelectFirst = { viewModel.navigateTo(AppScreen.History) },
                                        onSelectSecond = { viewModel.navigateTo(AppScreen.ProductionHistory) }
                                    )
                                    HistoryScreen(
                                        sessions = allSessions,
                                        searchQuery = historySearch,
                                        onSearchChange = viewModel::updateHistorySearch,
                                        onReopenSession = viewModel::reopenInspection,
                                        onStartNewForMachine = viewModel::startNewInspection,
                                        onViewReport = { id -> viewModel.navigateTo(AppScreen.Reports(initialSessionId = id)) },
                                        onGenerateImage = viewModel::generateReportImage,
                                        onDeleteSession = viewModel::deleteSession,
                                        onDeleteAllSessions = {
                                            viewModel.deleteAllCenteringSessions { deletedCount ->
                                                productionViewModel.recordCenteringDeletionAudit(deletedCount)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                is AppScreen.ProductionHistory -> Column(modifier = Modifier.fillMaxSize()) {
                                    DualModeTopSwitcher(
                                        firstLabel = appStrings.navCenteringHistory,
                                        secondLabel = appStrings.navProdHistory,
                                        firstSelected = false,
                                        onSelectFirst = { viewModel.navigateTo(AppScreen.History) },
                                        onSelectSecond = { viewModel.navigateTo(AppScreen.ProductionHistory) }
                                    )
                                    ProductionHistoryScreen(
                                        entries = productionEntries,
                                        nextUndoOp = nextUndoOp,
                                        nextRedoOp = nextRedoOp,
                                        onEditEntry = productionViewModel::updateEntry,
                                        onDeleteEntry = productionViewModel::deleteEntry,
                                        onDeleteAll = { productionViewModel.deleteAllProductionEntries(settings.language) },
                                        onDeleteFiltered = { ids, desc ->
                                            productionViewModel.deleteFilteredProductionEntries(ids, desc, settings.language)
                                        },
                                        onOpenBackupSettings = { viewModel.navigateTo(AppScreen.Settings) },
                                        onUndo = productionViewModel::undo,
                                        onRedo = productionViewModel::redo,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                is AppScreen.Reports -> Column(modifier = Modifier.fillMaxSize()) {
                                    DualModeTopSwitcher(
                                        firstLabel = appStrings.navCenteringReports,
                                        secondLabel = appStrings.navProdReports,
                                        firstSelected = true,
                                        onSelectFirst = { viewModel.navigateTo(AppScreen.Reports()) },
                                        onSelectSecond = { viewModel.navigateTo(AppScreen.ProductionReports()) }
                                    )
                                    ReportsScreen(
                                        sessions = allSessions,
                                        initialSessionId = screen.initialSessionId,
                                        searchQuery = reportSearch,
                                        onSearchChange = viewModel::updateReportSearch,
                                        onReopenSession = viewModel::reopenInspection,
                                        onToggleComplete = viewModel::toggleSessionComplete,
                                        onUpdateNotes = viewModel::updateSessionNotes,
                                        onGenerateReportImage = viewModel::generateReportImage,
                                        onDeleteSession = viewModel::deleteSession,
                                        initialTab = screen.initialTab,
                                        initialAnalysisType = screen.initialAnalysisType,
                                        initialMachineFilter = screen.initialMachineFilter,
                                        initialSideFilter = screen.initialSideFilter,
                                        initialStartDate = screen.initialStartDate,
                                        initialEndDate = screen.initialEndDate,
                                        onExportAnalysisImage = viewModel::generateAnalysisReportImage,
                                        onExportAnalysisPdf = viewModel::shareAnalysisPdf,
                                        onExportAnalysisExcel = viewModel::shareAnalysisExcel,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                is AppScreen.ProductionReports -> Column(modifier = Modifier.fillMaxSize()) {
                                    DualModeTopSwitcher(
                                        firstLabel = appStrings.navCenteringReports,
                                        secondLabel = appStrings.navProdReports,
                                        firstSelected = false,
                                        onSelectFirst = { viewModel.navigateTo(AppScreen.Reports()) },
                                        onSelectSecond = { viewModel.navigateTo(AppScreen.ProductionReports()) }
                                    )
                                    ProductionReportsScreen(
                                        entries = productionEntries,
                                        verificationResult = verificationResult,
                                        initialCount = screen.initialCount,
                                        initialLot = screen.initialLot,
                                        initialColorKey = screen.initialColorKey,
                                        initialStartDate = screen.initialStartDate,
                                        initialEndDate = screen.initialEndDate,
                                        initialTab = screen.initialTab,
                                        onVerifyNow = { productionViewModel.runIntegrityCheck(settings.language) },
                                        onRepairCalculations = { productionViewModel.repairCalculations(settings.language) },
                                        onExportExcel = productionViewModel::exportExcelToUri,
                                        onShareExcel = productionViewModel::shareExcel,
                                        onExportPdf = productionViewModel::exportPdfToUri,
                                        onSharePdf = productionViewModel::sharePdf,
                                        onGenerateImage = productionViewModel::generateProductionReportImage,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                is AppScreen.Joy -> JoyScreen(
                                    messages = joyMessages,
                                    isThinking = isJoyThinking,
                                    onSendQuestion = { q ->
                                        productionViewModel.sendJoyQuestion(q, settings.language, allSessions)
                                    },
                                    onClearConversation = productionViewModel::clearJoyConversation,
                                    onOpenReport = { filter ->
                                        if (filter.domain == com.example.domain.JoyAssistantEngine.Domain.CENTERING ||
                                            filter.domain == com.example.domain.JoyAssistantEngine.Domain.COMBINED
                                        ) {
                                            viewModel.navigateTo(
                                                AppScreen.Reports(
                                                    initialTab = 1,
                                                    initialAnalysisType = filter.centeringReportType
                                                        ?: com.example.domain.CenteringAnalysisEngine.CenteringReportType.MACHINE_COMPARISON,
                                                    initialMachineFilter = filter.machineFilter,
                                                    initialSideFilter = filter.sideFilter,
                                                    initialStartDate = filter.startDate,
                                                    initialEndDate = filter.endDate
                                                )
                                            )
                                        } else {
                                            viewModel.navigateTo(
                                                AppScreen.ProductionReports(
                                                    initialCount = filter.count,
                                                    initialLot = filter.lot,
                                                    initialColorKey = filter.colorIdentityKey,
                                                    initialStartDate = filter.startDate,
                                                    initialEndDate = filter.endDate,
                                                    initialTab = 0
                                                )
                                            )
                                        }
                                    }
                                )

                                is AppScreen.Settings -> SettingsScreen(
                                    settings = settings,
                                    sessionCount = allSessions.size,
                                    productionEntryCount = productionEntries.size,
                                    profileCount = profiles.size,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onToggleIntro = viewModel::setIntroEnabled,
                                    onReplayIntro = viewModel::replayIntro,
                                    onToggleSound = viewModel::setSoundEnabled,
                                    onToggleVibration = viewModel::setVibrationEnabled,
                                    onToggleConfirmClear = viewModel::setConfirmBeforeClear,
                                    onToggleAutoLandscape = viewModel::setAutoLandscape,
                                    onChangeDensity = viewModel::setKeyDensity,
                                    onTestSound = { viewModel.feedbackEngine.testSound() },
                                    onTestVibration = { viewModel.feedbackEngine.testVibration() },
                                    onBuildBackupJson = productionViewModel::buildBackupJson,
                                    onImportBackupJson = productionViewModel::importBackupJson,
                                    onMessage = viewModel::emitMessage,
                                    displayRefreshHz = displayRefreshHz,
                                    effectiveTier = effectiveTier,
                                    observedFps = observedFps,
                                    onChangePerformanceMode = viewModel::setPerformanceMode
                                )

                                is AppScreen.About -> AboutScreen()
                                is AppScreen.Inspect -> Unit
                            }
                        }
                    }

                    if (useNavigationRail) {
                        Scaffold(
                            containerColor = IndIvory,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                IndustrialNavRail(
                                    items = railNavItems,
                                    currentScreen = currentScreen,
                                    strings = appStrings,
                                    onSelect = viewModel::navigateTo
                                )
                                screenContent(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                )
                            }
                        }
                    } else {
                        Scaffold(
                            containerColor = IndIvory,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                IndustrialBottomBar(
                                    items = bottomNavItems,
                                    currentScreen = currentScreen,
                                    strings = appStrings,
                                    onSelect = viewModel::navigateTo
                                )
                            }
                        ) { innerPadding ->
                            screenContent(
                                Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            )
                        }
                    }

                    ReportImagePreviewDialog(
                        state = reportPreview,
                        onDismiss = viewModel::dismissReportPreview,
                        onSave = viewModel::savePreviewBitmap,
                        onShare = viewModel::sharePreviewBitmap
                    )
                    ProductionImagePreviewDialog(
                        state = prodPreview,
                        onDismiss = productionViewModel::dismissPreview,
                        onSave = productionViewModel::savePreviewImage,
                        onShare = productionViewModel::sharePreviewImage
                    )
                }
            }

            // Offline cinematic 4-scene Lycra textile wheel opening animation
            if (introVisible) {
                BackHandler { viewModel.dismissIntro() }
                LycraIntroOverlay(
                    soundEnabled = settings.soundEnabled,
                    onPlayChime = { viewModel.feedbackEngine.playIntroChime() },
                    onFinished = viewModel::dismissIntro
                )
            }
        }
    }
}

@Composable
private fun IndustrialBottomBar(
    items: List<TopNavItem>,
    currentScreen: AppScreen,
    strings: AppStrings,
    onSelect: (AppScreen) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(IndNavy)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        // Crisp amber top mechanical trim line
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(IndAmber)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, item ->
                val isSelected = isRouteMatch(currentScreen, item.screen)
                val label = item.labelSelector(strings)
                if (idx > 0) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(IndNavyDeep.copy(alpha = 0.7f))
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .heightIn(min = 48.dp)
                        .background(if (isSelected) IndNavyLight else IndNavy)
                        .clickable(role = Role.Tab) { onSelect(item.screen) }
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(IndAmber)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = label,
                            tint = if (isSelected) IndAmber else IndSilverGrey,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isSelected) IndIvoryBright else IndSilverGrey,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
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
private fun IndustrialNavRail(
    items: List<TopNavItem>,
    currentScreen: AppScreen,
    strings: AppStrings,
    onSelect: (AppScreen) -> Unit
) {
    Row(modifier = Modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(86.dp)
                .fillMaxHeight()
                .background(IndNavy)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            items.forEach { item ->
                val isSelected = isRouteMatch(currentScreen, item.screen)
                val label = item.labelSelector(strings)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .background(if (isSelected) IndNavyLight else IndNavy)
                        .clickable(role = Role.Tab) { onSelect(item.screen) }
                        .testTag(item.testTag),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .width(3.dp)
                                .height(42.dp)
                                .background(IndAmber)
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                            contentDescription = label,
                            tint = if (isSelected) IndAmber else IndSilverGrey,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isSelected) IndIvoryBright else IndSilverGrey,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .width(2.dp)
                .fillMaxHeight()
                .background(IndAmber)
        )
    }
}

@Composable
private fun DualModeTopSwitcher(
    firstLabel: String,
    secondLabel: String,
    firstSelected: Boolean,
    onSelectFirst: () -> Unit,
    onSelectSecond: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(IndIvory)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        IndustrialTabBar(
            labels = listOf(firstLabel, secondLabel),
            selectedIndex = if (firstSelected) 0 else 1,
            onSelect = { idx -> if (idx == 0) onSelectFirst() else onSelectSecond() }
        )
    }
}

private fun isRouteMatch(current: AppScreen, target: AppScreen): Boolean = when (target) {
    is AppScreen.Home -> current is AppScreen.Home
    is AppScreen.ConeToBag -> current is AppScreen.ConeToBag
    is AppScreen.Library -> current is AppScreen.Library
    is AppScreen.Joy -> current is AppScreen.Joy
    is AppScreen.ProductionHistory, is AppScreen.History ->
        current is AppScreen.ProductionHistory || current is AppScreen.History
    is AppScreen.ProductionReports, is AppScreen.Reports ->
        current is AppScreen.ProductionReports || current is AppScreen.Reports
    is AppScreen.Settings -> current is AppScreen.Settings
    is AppScreen.About -> current is AppScreen.About
    is AppScreen.Inspect -> current is AppScreen.Inspect
}
