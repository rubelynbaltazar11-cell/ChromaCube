package com.example

import android.app.Application
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.CubeDatabase
import com.example.data.local.CubeSolveEntity
import com.example.data.local.LocalCubeRepository
import com.example.data.preferences.OrientationMode
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.TimerSettings
import com.example.data.preferences.WallpaperMode
import com.example.ui.FeedbackController
import com.example.ui.MainViewModel
import com.example.ui.TimerPhase
import com.example.ui.academy.AcademyScreen
import com.example.ui.bluetooth.BluetoothSheet
import com.example.ui.cases.CasesScreen
import com.example.ui.components.GalleryWallpaperBackdrop
import com.example.ui.components.LiveRgbBackdrop
import com.example.ui.components.RgbText
import com.example.ui.components.VideoWallpaperBackdrop
import com.example.ui.components.rememberRgbPhase
import com.example.ui.scanner.CameraCubeScannerSheet
import com.example.ui.settings.SettingsSheet
import com.example.ui.solves.CsTimerTransferDialog
import com.example.ui.solves.SolveReplayDialog
import com.example.ui.solves.SolvesScreen
import com.example.ui.stats.StatsScreen
import com.example.ui.theme.ChromaCubeTheme
import com.example.ui.theme.RgbScope
import com.example.ui.timer.TimerScreen
import com.example.wallpaper.ChromaRgbWallpaperService
import kotlinx.coroutines.launch

private enum class AppDestination(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    TIMER(R.string.nav_timer, Icons.Filled.Timer, Icons.Outlined.Timer),
    SOLVES(
        R.string.nav_solves,
        Icons.AutoMirrored.Filled.FormatListBulleted,
        Icons.AutoMirrored.Outlined.FormatListBulleted,
    ),
    STATS(R.string.nav_stats, Icons.Filled.BarChart, Icons.Outlined.BarChart),
    CASES(R.string.nav_cases, Icons.Filled.GridView, Icons.Outlined.GridView),
    ACADEMY(R.string.nav_academy, Icons.Filled.School, Icons.Outlined.School),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot(
                onKeepScreenOnChanged = { keepOn ->
                    if (keepOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                },
                onOrientationModeChanged = { mode ->
                    val target = when (mode) {
                        OrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                    if (requestedOrientation != target) {
                        requestedOrientation = target
                    }
                },
            )
        }
    }
}

@Composable
fun AppRoot(
    onKeepScreenOnChanged: (Boolean) -> Unit = {},
    onOrientationModeChanged: (OrientationMode) -> Unit = {},
) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val settingsStore = remember(app) { SettingsDataStore(app) }
    val preAuthSettings by settingsStore.settingsFlow.collectAsStateWithLifecycle(
        initialValue = TimerSettings()
    )

    val repository = remember(app) {
        val db = CubeDatabase.getInstance(app)
        LocalCubeRepository(
            dao = db.cubeDao(),
            settingsStore = settingsStore,
        )
    }

    val viewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = repository,
                    feedback = FeedbackController(app),
                )
            }
        },
    )

    ChromaCubeTheme(
        darkTheme = preAuthSettings.darkMode,
        rgbPreset = preAuthSettings.rgbPreset,
    ) {
        ChromaCubeApp(
            viewModel = viewModel,
            onKeepScreenOnChanged = onKeepScreenOnChanged,
            onOrientationModeChanged = onOrientationModeChanged,
        )
    }
}

@Composable
private fun ChromaCubeApp(
    viewModel: MainViewModel,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onOrientationModeChanged: (OrientationMode) -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val activePuzzle by viewModel.activePuzzleType.collectAsStateWithLifecycle()
    val solves by viewModel.solves.collectAsStateWithLifecycle()
    val pbSolve by viewModel.pbSolve.collectAsStateWithLifecycle()
    val stats by viewModel.sessionStats.collectAsStateWithLifecycle()
    val algProgress by viewModel.algProgress.collectAsStateWithLifecycle()
    val bleState by viewModel.bleState.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()

    DisposableEffect(settings.keepScreenOn) {
        onKeepScreenOnChanged(settings.keepScreenOn)
        onDispose { }
    }

    DisposableEffect(settings.orientationMode) {
        onOrientationModeChanged(settings.orientationMode)
        onDispose { }
    }

    val rgbPhase = rememberRgbPhase(settings.rgbSpeed)
    var currentDestination by rememberSaveable { mutableStateOf(AppDestination.TIMER) }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showBluetoothSheet by rememberSaveable { mutableStateOf(false) }
    var showCsTimerDialog by rememberSaveable { mutableStateOf(false) }
    var showScannerSheet by rememberSaveable { mutableStateOf(false) }
    var replaySolve by remember { mutableStateOf<CubeSolveEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(errorMessage) {
        val message = errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearErrorMessage()
    }

    if (currentDestination != AppDestination.TIMER) {
        BackHandler {
            currentDestination = AppDestination.TIMER
        }
    }

    val isZen = currentDestination == AppDestination.TIMER &&
        (timerState.phase == TimerPhase.RUNNING ||
            timerState.phase == TimerPhase.HOLDING ||
            timerState.phase == TimerPhase.READY)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val hasGalleryPhoto = settings.wallpaperMode == WallpaperMode.GALLERY &&
            settings.customWallpaperPath.isNotBlank()
        val hasGalleryVideo = settings.wallpaperMode == WallpaperMode.VIDEO &&
            settings.customVideoWallpaperPath.isNotBlank()
        val hasBackdrop = settings.wallpaperMode != WallpaperMode.SOLID
        when {
            hasGalleryVideo -> VideoWallpaperBackdrop(
                videoPath = settings.customVideoWallpaperPath,
                dimAlpha = settings.galleryWallpaperDim,
                darkMode = settings.darkMode,
                preset = settings.rgbPreset,
                phase = rgbPhase,
            )
            hasGalleryPhoto -> GalleryWallpaperBackdrop(
                imagePath = settings.customWallpaperPath,
                dimAlpha = settings.galleryWallpaperDim,
                darkMode = settings.darkMode,
                preset = settings.rgbPreset,
                phase = rgbPhase,
            )
            hasBackdrop -> LiveRgbBackdrop(
                preset = settings.rgbPreset,
                phase = rgbPhase,
                darkMode = settings.darkMode,
                animated = settings.wallpaperMode == WallpaperMode.LIVE_RGB,
            )
        }
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = if (hasBackdrop) {
                Color.Transparent
            } else {
                MaterialTheme.colorScheme.background
            },
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    AnimatedVisibility(
                        visible = !isZen,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        NavigationBar(
                            containerColor = if (hasBackdrop) {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination == dest
                                val label = stringResource(dest.titleRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = {
                                        RgbText(
                                            text = label,
                                            preset = settings.rgbPreset,
                                            phase = rgbPhase,
                                            enabled = selected && settings.rgbScope == RgbScope.FULL_NEON,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail && !isZen) {
                    NavigationRail(
                        containerColor = if (hasBackdrop) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                    ) {
                        AppDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            val label = stringResource(dest.titleRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (currentDestination) {
                        AppDestination.TIMER -> TimerScreen(
                            timerState = timerState,
                            settings = settings,
                            bleState = bleState,
                            activeSession = activeSession,
                            sessions = sessions,
                            solves = solves,
                            pbSolve = pbSolve,
                            activePuzzle = activePuzzle,
                            stats = stats,
                            rgbPhase = rgbPhase,
                            onPadPressDown = viewModel::onPadPressDown,
                            onPadRelease = viewModel::onPadRelease,
                            onPadTouchCancel = viewModel::onPadTouchCancel,
                            onCancelInspection = viewModel::cancelInspectionOrReset,
                            onNewScramble = { viewModel.generateNewScramble() },
                            onCustomScramble = viewModel::setCustomScramble,
                            onTogglePenalty = viewModel::toggleLastSolvePenalty,
                            onDeleteLastSolve = viewModel::deleteLastSolve,
                            onSaveLastNote = { note ->
                                timerState.lastSolveId?.let { id ->
                                    viewModel.updateSolveNote(id, note)
                                }
                            },
                            onCycleRgb = viewModel::cycleRgbPreset,
                            onOpenScanner = { showScannerSheet = true },
                            onOpenBluetooth = { showBluetoothSheet = true },
                            onToggleLiveWallpaper = viewModel::cycleWallpaperMode,
                            onOpenSettings = { showSettingsSheet = true },
                            onSelectSession = viewModel::selectSession,
                            onCreateSession = viewModel::createSession,
                            onToggleShowNet = viewModel::setShowCubeNet,
                            onSelectMultiPhase = viewModel::setMultiPhaseCount,
                            onUpdateSolvePenalty = viewModel::updateSolvePenalty,
                            onDeleteSolveById = viewModel::deleteSolve,
                            onOpenSolveReplay = { solve -> replaySolve = solve },
                            onOpenHistoryTab = { currentDestination = AppDestination.SOLVES },
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )
                        AppDestination.SOLVES -> SolvesScreen(
                            solves = solves,
                            stats = stats,
                            settings = settings,
                            sessionName = activeSession?.name ?: "Main 3x3",
                            rgbPhase = rgbPhase,
                            onUpdatePenalty = viewModel::updateSolvePenalty,
                            onUpdateNote = viewModel::updateSolveNote,
                            onDeleteSolve = viewModel::deleteSolve,
                            onAddManualSolve = viewModel::addManualSolve,
                            onOpenSolveReplay = { solve -> replaySolve = solve },
                            onBuildCsTimerExport = viewModel::exportCsTimerJson,
                            onImportCsTimer = viewModel::importCsTimerText,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                        )
                        AppDestination.STATS -> StatsScreen(
                            solves = solves,
                            stats = stats,
                            settings = settings,
                            sessionName = activeSession?.name ?: "Main 3x3",
                            rgbPhase = rgbPhase,
                        )
                        AppDestination.CASES -> CasesScreen(
                            settings = settings,
                            algProgress = algProgress,
                            rgbPhase = rgbPhase,
                            onSetAlgStatus = viewModel::setAlgStatus,
                            onRecordAlgPractice = viewModel::recordAlgPractice,
                            onOpenScanner = { showScannerSheet = true },
                        )
                        AppDestination.ACADEMY -> AcademyScreen(
                            settings = settings,
                            rgbPhase = rgbPhase,
                            onToggleStepCompleted = viewModel::toggleAcademyStepCompleted,
                            onOpenCasesTab = { currentDestination = AppDestination.CASES },
                            onOpenScanner = { showScannerSheet = true },
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = settings,
            sessions = sessions,
            activeSession = activeSession,
            rgbPhase = rgbPhase,
            onDismiss = { showSettingsSheet = false },
            onSelectRgbPreset = viewModel::setRgbPreset,
            onSelectRgbSpeed = viewModel::setRgbSpeed,
            onSelectRgbScope = viewModel::setRgbScope,
            onSelectHoldDelay = viewModel::setHoldDelay,
            onToggleInspection = viewModel::setInspectionEnabled,
            onToggleInspectionAlerts = viewModel::setInspectionAlerts,
            onToggleThreeDecimals = viewModel::setThreeDecimals,
            onSelectMultiPhase = viewModel::setMultiPhaseCount,
            onToggleHaptics = viewModel::setHaptics,
            onToggleSfx = viewModel::setSfxEnabled,
            onPreviewSwordStartSfx = { viewModel.playPreviewSwordDraw() },
            onPreviewPbSlashSfx = { viewModel.playPreviewPbSlash() },
            onToggleKeepScreenOn = viewModel::setKeepScreenOn,
            onToggleDarkMode = viewModel::setDarkMode,
            onToggleGhostPace = viewModel::setShowGhostPace,
            onToggleHideTimeWhileRunning = viewModel::setHideTimeWhileRunning,
            onToggleLiveWallpaper = viewModel::setLiveWallpaperEnabled,
            onSelectWallpaperMode = viewModel::setWallpaperMode,
            onPickGalleryWallpaper = viewModel::importGalleryWallpaper,
            onClearGalleryWallpaper = viewModel::clearGalleryWallpaper,
            onPickVideoWallpaper = viewModel::importVideoWallpaper,
            onClearVideoWallpaper = viewModel::clearVideoWallpaper,
            onChangeGalleryDim = viewModel::setGalleryWallpaperDim,
            onSelectOrientation = viewModel::setOrientationMode,
            onToggleBluetoothEnabled = viewModel::setBluetoothEnabled,
            onOpenBluetoothSheet = {
                showSettingsSheet = false
                showBluetoothSheet = true
            },
            onOpenCsTimerTransfer = {
                showSettingsSheet = false
                showCsTimerDialog = true
            },
            onSetSystemLiveWallpaper = {
                showSettingsSheet = false
                val component = ComponentName(context, ChromaRgbWallpaperService::class.java)
                val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
                }
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                    try {
                        context.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER))
                    } catch (_: Exception) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Live wallpaper picker unavailable here; in-app RGB live wallpaper stays active!"
                            )
                        }
                    }
                }
            },
            onRenameSession = viewModel::renameSession,
            onDeleteSession = viewModel::deleteSession,
            onClearCurrentSession = viewModel::clearCurrentSessionSolves,
        )
    }

    if (showBluetoothSheet) {
        BluetoothSheet(
            bleState = bleState,
            settings = settings,
            rgbPhase = rgbPhase,
            onDismiss = { showBluetoothSheet = false },
            onRefreshEnv = viewModel::refreshBluetoothState,
            onToggleBluetoothEnabled = viewModel::setBluetoothEnabled,
            onToggleBluetoothAutoTimer = viewModel::setBluetoothAutoTimer,
            onStartScan = viewModel::startBluetoothScan,
            onStopScan = viewModel::stopBluetoothScan,
            onConnectDevice = viewModel::connectBluetoothDevice,
            onDisconnect = viewModel::disconnectBluetooth,
            onResetTurnCounter = viewModel::resetBluetoothTurnCounter,
        )
    }

    if (showCsTimerDialog) {
        CsTimerTransferDialog(
            activeSessionName = activeSession?.name ?: "Main 3x3",
            onDismiss = { showCsTimerDialog = false },
            onBuildExportJson = viewModel::exportCsTimerJson,
            onImportRawText = viewModel::importCsTimerText,
            onShowMessage = { msg ->
                scope.launch { snackbarHostState.showSnackbar(msg) }
            },
        )
    }

    if (showScannerSheet) {
        CameraCubeScannerSheet(
            settings = settings,
            rgbPhase = rgbPhase,
            onDismiss = { showScannerSheet = false },
        )
    }

    replaySolve?.let { targetSolve ->
        SolveReplayDialog(
            solve = targetSolve,
            settings = settings,
            rgbPhase = rgbPhase,
            onDismiss = { replaySolve = null },
        )
    }
}
