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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InspectionScreen
import com.example.ui.screens.ReportImagePreviewDialog
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ClassicBlue
import com.example.ui.theme.ClassicBlueTint
import com.example.ui.theme.ClassicCanvas
import com.example.ui.theme.ClassicInk
import com.example.ui.theme.ClassicMuted
import com.example.ui.theme.ClassicSurface
import com.example.ui.theme.LycraCenteringTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            LycraCenteringTheme {
                LycraCenteringApp(viewModel = viewModel)
            }
        }
    }
}

private data class TopNavItem(
    val screen: AppScreen,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topNavItems = listOf(
    TopNavItem(AppScreen.Home, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    TopNavItem(AppScreen.History, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    TopNavItem(AppScreen.Reports(), R.string.nav_reports, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_reports"),
    TopNavItem(AppScreen.Settings, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
    TopNavItem(AppScreen.About, R.string.nav_about, Icons.Filled.Info, Icons.Outlined.Info, "nav_about")
)

@Composable
private fun LycraCenteringApp(viewModel: MainViewModel) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val machineInput by viewModel.machineInput.collectAsStateWithLifecycle()
    val historySearch by viewModel.historySearch.collectAsStateWithLifecycle()
    val reportSearch by viewModel.reportSearch.collectAsStateWithLifecycle()
    val lastUndo by viewModel.lastUndo.collectAsStateWithLifecycle()
    val reportPreview by viewModel.reportPreview.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (currentScreen !is AppScreen.Home && currentScreen !is AppScreen.Inspect) {
        BackHandler {
            viewModel.navigateTo(AppScreen.Home)
        }
    }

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
                onToggleComplete = { completed ->
                    viewModel.toggleSessionComplete(inspectScreen.sessionId, completed)
                },
                onOpenReport = {
                    viewModel.navigateTo(AppScreen.Reports(initialSessionId = inspectScreen.sessionId))
                },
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
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ClassicCanvas)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        val screenContent: @Composable (Modifier) -> Unit = { contentModifier ->
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = contentModifier,
                label = "screen_switch"
            ) { screen ->
                when (screen) {
                    is AppScreen.Home -> HomeScreen(
                        machineInput = machineInput,
                        sessions = allSessions,
                        onMachineInputChange = viewModel::updateMachineInput,
                        onStartInspection = viewModel::startNewInspection,
                        onResumeSession = viewModel::reopenInspection,
                        onNavigate = viewModel::navigateTo
                    )

                    is AppScreen.History -> HistoryScreen(
                        sessions = allSessions,
                        searchQuery = historySearch,
                        onSearchChange = viewModel::updateHistorySearch,
                        onReopenSession = viewModel::reopenInspection,
                        onStartNewForMachine = viewModel::startNewInspection,
                        onViewReport = { id ->
                            viewModel.navigateTo(AppScreen.Reports(initialSessionId = id))
                        },
                        onGenerateImage = viewModel::generateReportImage,
                        onDeleteSession = viewModel::deleteSession
                    )

                    is AppScreen.Reports -> ReportsScreen(
                        sessions = allSessions,
                        initialSessionId = screen.initialSessionId,
                        searchQuery = reportSearch,
                        onSearchChange = viewModel::updateReportSearch,
                        onReopenSession = viewModel::reopenInspection,
                        onToggleComplete = viewModel::toggleSessionComplete,
                        onUpdateNotes = viewModel::updateSessionNotes,
                        onGenerateReportImage = viewModel::generateReportImage,
                        onDeleteSession = viewModel::deleteSession
                    )

                    is AppScreen.Settings -> SettingsScreen(
                        settings = settings,
                        sessionCount = allSessions.size,
                        onToggleSound = viewModel::setSoundEnabled,
                        onToggleVibration = viewModel::setVibrationEnabled,
                        onToggleConfirmClear = viewModel::setConfirmBeforeClear,
                        onToggleAutoLandscape = viewModel::setAutoLandscape,
                        onChangeDensity = viewModel::setKeyDensity,
                        onTestSound = { viewModel.feedbackEngine.testSound() },
                        onTestVibration = { viewModel.feedbackEngine.testVibration() },
                        onBuildBackupJson = viewModel::buildBackupJson,
                        onImportBackupJson = viewModel::importBackupJson,
                        onMessage = viewModel::emitMessage
                    )

                    is AppScreen.About -> AboutScreen()

                    is AppScreen.Inspect -> Unit
                }
            }
        }

        if (useNavigationRail) {
            Scaffold(
                containerColor = ClassicCanvas,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavigationRail(
                        containerColor = ClassicSurface,
                        contentColor = ClassicInk
                    ) {
                        topNavItems.forEach { item ->
                            val isSelected = isRouteMatch(currentScreen, item.screen)
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { viewModel.navigateTo(item.screen) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ClassicBlue,
                                    selectedTextColor = ClassicBlue,
                                    indicatorColor = ClassicBlueTint,
                                    unselectedIconColor = ClassicMuted,
                                    unselectedTextColor = ClassicMuted
                                )
                            )
                        }
                    }
                    screenContent(Modifier.weight(1f).fillMaxSize())
                }
            }
        } else {
            Scaffold(
                containerColor = ClassicCanvas,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = ClassicSurface,
                        contentColor = ClassicInk,
                        tonalElevation = 2.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        topNavItems.forEach { item ->
                            val isSelected = isRouteMatch(currentScreen, item.screen)
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { viewModel.navigateTo(item.screen) },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag(item.testTag),
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ClassicBlue,
                                    selectedTextColor = ClassicBlue,
                                    indicatorColor = ClassicBlueTint,
                                    unselectedIconColor = ClassicMuted,
                                    unselectedTextColor = ClassicMuted
                                )
                            )
                        }
                    }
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
    }
}

private fun isRouteMatch(current: AppScreen, target: AppScreen): Boolean = when (target) {
    is AppScreen.Home -> current is AppScreen.Home
    is AppScreen.History -> current is AppScreen.History
    is AppScreen.Reports -> current is AppScreen.Reports
    is AppScreen.Settings -> current is AppScreen.Settings
    is AppScreen.About -> current is AppScreen.About
    is AppScreen.Inspect -> current is AppScreen.Inspect
}
