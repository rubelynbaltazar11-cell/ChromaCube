package com.example.ui.timer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.BleCubeUiState
import com.example.data.local.CubeSessionEntity
import com.example.data.local.CubeSolveEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.PuzzleType
import com.example.domain.SessionStats
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.domain.Wca3x3ScrambleService
import com.example.ui.TimerPhase
import com.example.ui.TimerUiState
import com.example.ui.components.ExpandedCubeNetDialog
import com.example.ui.components.RgbText
import com.example.ui.components.TimeFormatter
import com.example.ui.components.rgbBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    timerState: TimerUiState,
    settings: TimerSettings,
    bleState: BleCubeUiState,
    activeSession: CubeSessionEntity?,
    sessions: List<CubeSessionEntity>,
    solves: List<CubeSolveEntity>,
    pbSolve: CubeSolveEntity?,
    activePuzzle: PuzzleType,
    stats: SessionStats,
    rgbPhase: Float,
    onPadPressDown: () -> Unit,
    onPadRelease: () -> Unit,
    onPadTouchCancel: () -> Unit,
    onCancelInspection: () -> Unit,
    onNewScramble: () -> Unit,
    onCustomScramble: (String) -> Unit,
    onTogglePenalty: (SolvePenalty) -> Unit,
    onDeleteLastSolve: () -> Unit,
    onSaveLastNote: (String) -> Unit,
    onCycleRgb: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onToggleLiveWallpaper: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectSession: (String) -> Unit,
    onCreateSession: (String, PuzzleType) -> Unit,
    onToggleShowNet: (Boolean) -> Unit,
    onSelectMultiPhase: (Int) -> Unit,
    onUpdateSolvePenalty: (String, SolvePenalty) -> Unit,
    onDeleteSolveById: (String) -> Unit,
    onOpenSolveReplay: (CubeSolveEntity) -> Unit,
    onOpenHistoryTab: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isZen = timerState.phase == TimerPhase.RUNNING ||
        timerState.phase == TimerPhase.HOLDING ||
        timerState.phase == TimerPhase.READY

    var showSessionSheet by remember { mutableStateOf(false) }
    var showCreateSessionDialog by remember { mutableStateOf(false) }
    var showCustomScrambleDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showExpandedNet by remember { mutableStateOf(false) }
    var selectedHistorySolve by remember { mutableStateOf<CubeSolveEntity?>(null) }

    val bestSingleMs = (stats.bestSingle as? StatResult.Valid)?.timeMs

    val formattedScramble = remember(timerState.currentScramble, activePuzzle) {
        if (activePuzzle == PuzzleType.CUBE_3X3 || activePuzzle == PuzzleType.CUBE_3X3_OH) {
            Wca3x3ScrambleService.formatGrouped(timerState.currentScramble)
        } else {
            timerState.currentScramble
        }
    }

    val isWca3x3Valid = remember(timerState.currentScramble, activePuzzle) {
        (activePuzzle == PuzzleType.CUBE_3X3 || activePuzzle == PuzzleType.CUBE_3X3_OH) &&
            Wca3x3ScrambleService.isValidWca3x3Scramble(timerState.currentScramble)
    }

    val ghostTargetMs = remember(stats) {
        (stats.currentAo5 as? StatResult.Valid)?.timeMs
            ?: (stats.bestSingle as? StatResult.Valid)?.timeMs
    }

    val lastSolveEntity = remember(timerState.lastSolveId, solves) {
        timerState.lastSolveId?.let { id -> solves.firstOrNull { it.id == id } }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isLandscape = maxWidth > maxHeight
        val compactHeight = maxHeight < 680.dp
        val ultraCompactHeight = maxHeight < 430.dp
        val timerFontSize = when {
            isLandscape && maxHeight < 540.dp -> 56.sp
            isLandscape -> 68.sp
            maxWidth < 360.dp -> 54.sp
            compactHeight -> 64.sp
            maxWidth < 460.dp -> 70.sp
            else -> 82.sp
        }

        if (isLandscape) {
            Column(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxSize()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = !isZen,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TimerHeaderRow(
                            activeSession = activeSession,
                            activePuzzle = activePuzzle,
                            settings = settings,
                            bleState = bleState,
                            rgbPhase = rgbPhase,
                            onOpenSessionPicker = { showSessionSheet = true },
                            onCycleRgb = onCycleRgb,
                            onOpenScanner = onOpenScanner,
                            onOpenBluetooth = onOpenBluetooth,
                            onToggleLiveWallpaper = onToggleLiveWallpaper,
                            onOpenSettings = onOpenSettings,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        // Centered scramble in the middle in landscape
                        ScrambleDisplayCard(
                            context = context,
                            rawScramble = timerState.currentScramble,
                            formattedScramble = formattedScramble,
                            activePuzzle = activePuzzle,
                            isWca3x3Valid = isWca3x3Valid,
                            settings = settings,
                            compactMode = true,
                            centeredLandscape = true,
                            onExpandNet = { showExpandedNet = true },
                            onToggleShowNet = onToggleShowNet,
                            onSelectMultiPhase = onSelectMultiPhase,
                            onOpenCustomScramble = { showCustomScrambleDialog = true },
                            onNewScramble = onNewScramble,
                            onShowMessage = onShowMessage,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TimerTouchArena(
                    timerState = timerState,
                    settings = settings,
                    rgbPhase = rgbPhase,
                    timerFontSize = timerFontSize,
                    pbSolve = pbSolve,
                    ghostTargetMs = ghostTargetMs,
                    isZen = isZen,
                    onPadPressDown = onPadPressDown,
                    onPadRelease = onPadRelease,
                    onPadTouchCancel = onPadTouchCancel,
                    onCancelInspection = onCancelInspection,
                    modifier = Modifier.weight(1f),
                )

                AnimatedVisibility(
                    visible = !isZen,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (timerState.lastSolveId != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            PostSolveActionsRow(
                                lastSolvePenalty = timerState.lastSolvePenalty,
                                onTogglePenalty = onTogglePenalty,
                                onOpenNoteDialog = { showNoteDialog = true },
                                onDeleteLastSolve = onDeleteLastSolve,
                                onReplayLastSolve = lastSolveEntity?.let { s -> { onOpenSolveReplay(s) } },
                            )
                        }
                        if (!ultraCompactHeight) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1.1f)) {
                                    HudStatsBar(
                                        stats = stats,
                                        settings = settings,
                                        rgbPhase = rgbPhase,
                                        compact = true,
                                    )
                                }
                                androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                                    CompactRecentSolvesBar(
                                        solves = solves,
                                        bestSingleMs = bestSingleMs,
                                        settings = settings,
                                        onSelectSolve = { selectedHistorySolve = it },
                                        onOpenHistoryTab = onOpenHistoryTab,
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AnimatedVisibility(
                    visible = !isZen,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TimerHeaderRow(
                            activeSession = activeSession,
                            activePuzzle = activePuzzle,
                            settings = settings,
                            bleState = bleState,
                            rgbPhase = rgbPhase,
                            onOpenSessionPicker = { showSessionSheet = true },
                            onCycleRgb = onCycleRgb,
                            onOpenScanner = onOpenScanner,
                            onOpenBluetooth = onOpenBluetooth,
                            onToggleLiveWallpaper = onToggleLiveWallpaper,
                            onOpenSettings = onOpenSettings,
                        )
                        Spacer(modifier = Modifier.height(if (compactHeight) 6.dp else 10.dp))
                        ScrambleDisplayCard(
                            context = context,
                            rawScramble = timerState.currentScramble,
                            formattedScramble = formattedScramble,
                            activePuzzle = activePuzzle,
                            isWca3x3Valid = isWca3x3Valid,
                            settings = settings,
                            compactMode = compactHeight,
                            onExpandNet = { showExpandedNet = true },
                            onToggleShowNet = onToggleShowNet,
                            onSelectMultiPhase = onSelectMultiPhase,
                            onOpenCustomScramble = { showCustomScrambleDialog = true },
                            onNewScramble = onNewScramble,
                            onShowMessage = onShowMessage,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(if (compactHeight) 6.dp else 10.dp))

                TimerTouchArena(
                    timerState = timerState,
                    settings = settings,
                    rgbPhase = rgbPhase,
                    timerFontSize = timerFontSize,
                    pbSolve = pbSolve,
                    ghostTargetMs = ghostTargetMs,
                    isZen = isZen,
                    onPadPressDown = onPadPressDown,
                    onPadRelease = onPadRelease,
                    onPadTouchCancel = onPadTouchCancel,
                    onCancelInspection = onCancelInspection,
                    modifier = Modifier.weight(1f),
                )

                AnimatedVisibility(
                    visible = !isZen,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (timerState.lastSolveId != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            PostSolveActionsRow(
                                lastSolvePenalty = timerState.lastSolvePenalty,
                                onTogglePenalty = onTogglePenalty,
                                onOpenNoteDialog = { showNoteDialog = true },
                                onDeleteLastSolve = onDeleteLastSolve,
                                onReplayLastSolve = lastSolveEntity?.let { s -> { onOpenSolveReplay(s) } },
                            )
                        }
                        Spacer(modifier = Modifier.height(if (compactHeight) 4.dp else 6.dp))
                        HudStatsBar(
                            stats = stats,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            compact = compactHeight,
                        )
                        if (!ultraCompactHeight) {
                            Spacer(modifier = Modifier.height(if (compactHeight) 5.dp else 6.dp))
                            CompactRecentSolvesBar(
                                solves = solves,
                                bestSingleMs = bestSingleMs,
                                settings = settings,
                                onSelectSolve = { selectedHistorySolve = it },
                                onOpenHistoryTab = onOpenHistoryTab,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                }
            }
        }
    }

    if (showExpandedNet) {
        ExpandedCubeNetDialog(
            puzzleType = activePuzzle,
            scramble = timerState.currentScramble,
            rgbPreset = settings.rgbPreset,
            rgbPhase = rgbPhase,
            onDismiss = { showExpandedNet = false },
        )
    }

    if (showSessionSheet) {
        ModalBottomSheet(onDismissRequest = { showSessionSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RgbText(
                        text = "Cube Sessions",
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Button(onClick = { showCreateSessionDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New Session")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Quick Switch Puzzle",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PuzzleType.entries, key = { it.name }) { puzzle ->
                        val isCurrentPuzzle = activePuzzle == puzzle
                        FilterChip(
                            selected = isCurrentPuzzle,
                            onClick = {
                                val existing = sessions.firstOrNull {
                                    PuzzleType.fromName(it.puzzleType) == puzzle
                                }
                                if (existing != null) {
                                    onSelectSession(existing.id)
                                } else {
                                    onCreateSession(puzzle.displayName, puzzle)
                                }
                                showSessionSheet = false
                            },
                            label = { Text(puzzle.shortName) },
                            modifier = Modifier.testTag("quick_puzzle_${puzzle.name.lowercase()}"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp),
                ) {
                    items(sessions, key = { it.id }) { session ->
                        val isSelected = session.id == activeSession?.id
                        val pType = PuzzleType.fromName(session.puzzleType)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (isSelected) {
                                        Modifier.rgbBorder(
                                            settings.rgbPreset,
                                            rgbPhase,
                                            RoundedCornerShape(14.dp),
                                        )
                                    } else {
                                        Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(14.dp),
                                        )
                                    }
                                )
                                .clickable {
                                    onSelectSession(session.id)
                                    showSessionSheet = false
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = if (isSelected) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = session.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = pType.displayName,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSessionDialog) {
        var sessionName by remember { mutableStateOf("") }
        var selectedPuzzle by remember { mutableStateOf(PuzzleType.CUBE_3X3) }
        AlertDialog(
            onDismissRequest = { showCreateSessionDialog = false },
            title = { Text("Create Session") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = sessionName,
                        onValueChange = { sessionName = it },
                        label = { Text("Session Name") },
                        placeholder = { Text("e.g. Evening 3x3 PB Hunt") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "Puzzle Event",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PuzzleType.entries.take(4).forEach { pt ->
                            FilterChip(
                                selected = selectedPuzzle == pt,
                                onClick = { selectedPuzzle = pt },
                                label = { Text(pt.shortName) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PuzzleType.entries.drop(4).forEach { pt ->
                            FilterChip(
                                selected = selectedPuzzle == pt,
                                onClick = { selectedPuzzle = pt },
                                label = { Text(pt.shortName) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateSession(
                            sessionName.ifBlank { "${selectedPuzzle.shortName} Session" },
                            selectedPuzzle,
                        )
                        showCreateSessionDialog = false
                        showSessionSheet = false
                    },
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateSessionDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showCustomScrambleDialog) {
        var scrambleInput by remember { mutableStateOf(timerState.currentScramble) }
        AlertDialog(
            onDismissRequest = { showCustomScrambleDialog = false },
            title = { Text("Custom Scramble") },
            text = {
                OutlinedTextField(
                    value = scrambleInput,
                    onValueChange = { scrambleInput = it },
                    label = { Text("Enter WCA moves") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCustomScramble(scrambleInput)
                    showCustomScrambleDialog = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomScrambleDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showNoteDialog) {
        var noteInput by remember { mutableStateOf("") }
        val quickTags = listOf("PLL Skip!", "OLL Skip!", "PB Pace", "Lockup", "Great Lookahead")
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Add Solve Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it },
                        label = { Text("Note") },
                        placeholder = { Text("e.g. Sub-10 fullstep!") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        quickTags.take(3).forEach { tag ->
                            FilterChip(
                                selected = noteInput == tag,
                                onClick = { noteInput = tag },
                                label = { Text(tag, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveLastNote(noteInput)
                    showNoteDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    selectedHistorySolve?.let { solve ->
        val penalty = SolvePenalty.fromName(solve.penalty)
        AlertDialog(
            onDismissRequest = { selectedHistorySolve = null },
            title = {
                RgbText(
                    text = TimeFormatter.formatMillis(solve.rawTimeMs, settings.threeDecimals, penalty),
                    preset = settings.rgbPreset,
                    phase = rgbPhase,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = JetBrainsMonoFamily),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = solve.scramble,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFamily),
                    )
                    if (solve.note.isNotBlank()) {
                        Text(
                            text = "Note: ${solve.note}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = penalty == SolvePenalty.NONE,
                            onClick = {
                                onUpdateSolvePenalty(solve.id, SolvePenalty.NONE)
                                selectedHistorySolve = null
                            },
                            label = { Text("OK") },
                        )
                        FilterChip(
                            selected = penalty == SolvePenalty.PLUS_TWO,
                            onClick = {
                                onUpdateSolvePenalty(solve.id, SolvePenalty.PLUS_TWO)
                                selectedHistorySolve = null
                            },
                            label = { Text("+2") },
                        )
                        FilterChip(
                            selected = penalty == SolvePenalty.DNF,
                            onClick = {
                                onUpdateSolvePenalty(solve.id, SolvePenalty.DNF)
                                selectedHistorySolve = null
                            },
                            label = { Text("DNF") },
                        )
                    }
                    Button(
                        onClick = {
                            selectedHistorySolve = null
                            onOpenSolveReplay(solve)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_replay_solve_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("3D Replay & Alternative Solutions")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedHistorySolve = null }) {
                    Text("Close")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onDeleteSolveById(solve.id)
                        selectedHistorySolve = null
                    },
                ) {
                    Text("Delete", color = NeonRed)
                }
            },
        )
    }
}
