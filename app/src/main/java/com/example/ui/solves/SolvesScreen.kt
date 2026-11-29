package com.example.ui.solves

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CubeSolveEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.PuzzleType
import com.example.domain.SessionStats
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.domain.StatsCalculator
import com.example.ui.components.CubeNetPreview
import com.example.ui.components.RgbText
import com.example.ui.components.SolvesGraphCard
import com.example.ui.components.TimeFormatter
import com.example.ui.components.phaseLabelsForCount
import com.example.ui.components.rgbBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RgbScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SolveFilter(val label: String) {
    ALL("All"),
    PB("Best"),
    PLUS_TWO("+2"),
    DNF("DNF"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolvesScreen(
    solves: List<CubeSolveEntity>,
    stats: SessionStats,
    settings: TimerSettings,
    sessionName: String,
    rgbPhase: Float,
    onUpdatePenalty: (String, SolvePenalty) -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onDeleteSolve: (String) -> Unit,
    onAddManualSolve: (Long, SolvePenalty, String) -> Unit,
    onOpenSolveReplay: (CubeSolveEntity) -> Unit,
    onBuildCsTimerExport: suspend (Boolean) -> Result<Pair<String, Int>>,
    onImportCsTimer: suspend (String, Boolean) -> Result<Pair<Int, Int>>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SolveFilter.ALL) }
    var sortFastest by remember { mutableStateOf(false) }
    var gridView by remember { mutableStateOf(true) }
    var showGraph by remember { mutableStateOf(true) }
    var showCsTimerDialog by remember { mutableStateOf(false) }
    var selectedSolve by remember { mutableStateOf<CubeSolveEntity?>(null) }
    var showManualDialog by remember { mutableStateOf(false) }

    val bestSingleMs = (stats.bestSingle as? StatResult.Valid)?.timeMs

    val displayedSolves = remember(solves, searchQuery, filter, sortFastest, bestSingleMs) {
        solves
            .filter { solve ->
                val pen = SolvePenalty.fromName(solve.penalty)
                val matchesFilter = when (filter) {
                    SolveFilter.ALL -> true
                    SolveFilter.PLUS_TWO -> pen == SolvePenalty.PLUS_TWO
                    SolveFilter.DNF -> pen == SolvePenalty.DNF
                    SolveFilter.PB -> {
                        val eff = StatsCalculator.effectiveTimeMs(solve.rawTimeMs, pen)
                        eff != null && bestSingleMs != null && eff == bestSingleMs
                    }
                }
                val q = searchQuery.trim().lowercase()
                val matchesQuery = q.isEmpty() ||
                    solve.scramble.lowercase().contains(q) ||
                    solve.note.lowercase().contains(q)
                matchesFilter && matchesQuery
            }
            .let { list ->
                if (sortFastest) {
                    list.sortedBy {
                        StatsCalculator.effectiveTimeMs(
                            it.rawTimeMs,
                            SolvePenalty.fromName(it.penalty),
                        ) ?: Long.MAX_VALUE
                    }
                } else {
                    list
                }
            }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    RgbText(
                        text = "Solve Log",
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        enabled = settings.rgbScope != RgbScope.TIMER_ONLY,
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "$sessionName • ${solves.size} solves",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (showGraph) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showGraph = !showGraph }
                            .testTag("toggle_solves_graph_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ShowChart,
                            contentDescription = "Toggle solves graph",
                            tint = if (showGraph) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier
                                .padding(10.dp)
                                .size(18.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showCsTimerDialog = true }
                            .testTag("open_cstimer_transfer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ImportExport,
                            contentDescription = "csTimer export & import",
                            tint = NeonCyan,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(18.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { gridView = !gridView }
                            .testTag("toggle_solves_layout_button"),
                    ) {
                        Icon(
                            imageVector = if (gridView) {
                                Icons.AutoMirrored.Filled.FormatListBulleted
                            } else {
                                Icons.Default.GridView
                            },
                            contentDescription = if (gridView) "Switch to list view" else "Switch to grid view",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(18.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { sortFastest = !sortFastest }
                            .testTag("sort_solves_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Sort solves",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (sortFastest) "Fastest" else "Latest",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search scrambles or notes...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SolveFilter.entries.forEach { f ->
                    FilterChip(
                        selected = filter == f,
                        onClick = { filter = f },
                        label = { Text(f.label) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (showGraph && displayedSolves.size >= 2) {
                SolvesGraphCard(
                    solvesNewestFirst = if (sortFastest) solves else displayedSolves,
                    settings = settings,
                    rgbPhase = rgbPhase,
                    onInspectSolve = { selectedSolve = it },
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (displayedSolves.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.empty_solves_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_solves_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else if (gridView) {
                val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 104.dp),
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                ) {
                    gridItemsIndexed(displayedSolves, key = { _, item -> item.id }) { idx, solve ->
                        val pen = SolvePenalty.fromName(solve.penalty)
                        val eff = StatsCalculator.effectiveTimeMs(solve.rawTimeMs, pen)
                        val isPb = eff != null && bestSingleMs != null && eff == bestSingleMs
                        val displayStr = TimeFormatter.formatMillis(
                            solve.rawTimeMs,
                            settings.threeDecimals,
                            pen,
                        )
                        val solveNumber = solves.size - solves.indexOf(solve)
                        val displayDate = Date(solve.createdAtMs)

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (isPb) {
                                        Modifier.rgbBorder(
                                            settings.rgbPreset,
                                            rgbPhase,
                                            RoundedCornerShape(14.dp),
                                            width = 1.4.dp,
                                        )
                                    } else {
                                        Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(14.dp),
                                        )
                                    }
                                )
                                .clickable { selectedSolve = solve }
                                .testTag("solve_grid_item_$idx"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "#$solveNumber",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (isPb) {
                                        Icon(
                                            imageVector = Icons.Default.EmojiEvents,
                                            contentDescription = "Personal Best",
                                            tint = NeonAmber,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    } else {
                                        Text(
                                            text = dateFormat.format(displayDate),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                RgbText(
                                    text = displayStr,
                                    preset = settings.rgbPreset,
                                    phase = rgbPhase,
                                    enabled = isPb || settings.rgbScope == RgbScope.FULL_NEON,
                                    overrideColor = when (pen) {
                                        SolvePenalty.DNF -> NeonRed
                                        SolvePenalty.PLUS_TWO -> NeonAmber
                                        else -> null
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    maxLines = 1,
                                )
                                if (solve.note.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = solve.note,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val dateFormat = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 84.dp),
                ) {
                    itemsIndexed(displayedSolves, key = { _, item -> item.id }) { idx, solve ->
                        val pen = SolvePenalty.fromName(solve.penalty)
                        val eff = StatsCalculator.effectiveTimeMs(solve.rawTimeMs, pen)
                        val isPb = eff != null && bestSingleMs != null && eff == bestSingleMs
                        val displayStr = TimeFormatter.formatMillis(
                            solve.rawTimeMs,
                            settings.threeDecimals,
                            pen,
                        )
                        val solveNumber = solves.size - solves.indexOf(solve)
                        val displayDate = Date(solve.createdAtMs)

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .then(
                                    if (isPb) {
                                        Modifier.rgbBorder(
                                            settings.rgbPreset,
                                            rgbPhase,
                                            RoundedCornerShape(16.dp),
                                            width = 1.4.dp,
                                        )
                                    } else {
                                        Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(16.dp),
                                        )
                                    }
                                )
                                .clickable { selectedSolve = solve }
                                .testTag("solve_item_$idx"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#$solveNumber",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(38.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RgbText(
                                            text = displayStr,
                                            preset = settings.rgbPreset,
                                            phase = rgbPhase,
                                            enabled = isPb || settings.rgbScope == RgbScope.FULL_NEON,
                                            overrideColor = if (pen == SolvePenalty.DNF) NeonRed else null,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                            ),
                                        )
                                        if (isPb) {
                                            Spacer(Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = "Personal Best",
                                                tint = NeonAmber,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        if (solve.note.isNotBlank()) {
                                            Spacer(Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer,
                                            ) {
                                                Text(
                                                    text = solve.note,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = solve.scramble,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = dateFormat.format(displayDate),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showManualDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 16.dp)
                .testTag("add_manual_solve_fab"),
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add manual solve time")
        }
    }

    selectedSolve?.let { solve ->
        BackHandler { selectedSolve = null }
        val latestSolve = solves.firstOrNull { it.id == solve.id } ?: solve
        val pen = SolvePenalty.fromName(latestSolve.penalty)
        val puzzle = PuzzleType.fromName(latestSolve.puzzleType)
        var noteText by remember(latestSolve.id) { mutableStateOf(latestSolve.note) }
        val splits = latestSolve.splitsMs

        ModalBottomSheet(onDismissRequest = { selectedSolve = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RgbText(
                        text = TimeFormatter.formatMillis(
                            latestSolve.rawTimeMs,
                            settings.threeDecimals,
                            pen,
                        ),
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        overrideColor = if (pen == SolvePenalty.DNF) NeonRed else null,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                        ),
                    )
                    Row {
                        IconButton(onClick = {
                            val shareBody = buildString {
                                append("ChromaCube ${puzzle.shortName} Solve: ")
                                append(TimeFormatter.formatMillis(latestSolve.rawTimeMs, settings.threeDecimals, pen))
                                append("\nScramble: ${latestSolve.scramble}")
                                if (latestSolve.note.isNotBlank()) append("\nNote: ${latestSolve.note}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareBody)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Solve"))
                        }) {
                            Icon(Icons.Default.Share, contentDescription = "Share solve")
                        }
                        IconButton(onClick = {
                            onDeleteSolve(latestSolve.id)
                            selectedSolve = null
                        }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete solve", tint = NeonRed)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SolvePenalty.entries.forEach { option ->
                        FilterChip(
                            selected = pen == option,
                            onClick = { onUpdatePenalty(latestSolve.id, option) },
                            label = { Text(option.label, fontWeight = FontWeight.Bold) },
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = latestSolve.scramble,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        CubeNetPreview(
                            puzzleType = puzzle,
                            scramble = latestSolve.scramble,
                            modifier = Modifier
                                .width(104.dp)
                                .aspectRatio(1.33f),
                        )
                    }
                }

                Button(
                    onClick = {
                        selectedSolve = null
                        onOpenSolveReplay(latestSolve)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_replay_solve_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Replay Solve in 3D & Alternatives")
                }

                if (splits.size > 1) {
                    val total = splits.sum().coerceAtLeast(1L)
                    val labels = phaseLabelsForCount(splits.size)
                    Text(
                        text = "Phase Split Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    splits.forEachIndexed { i, ms ->
                        val frac = (ms.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = labels.getOrElse(i) { "Phase ${i + 1}" },
                                    style = MaterialTheme.typography.labelMedium,
                                )
                                Text(
                                    text = "${TimeFormatter.formatRaw(ms, settings.threeDecimals)} (${(frac * 100).toInt()}%)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            LinearProgressIndicator(
                                progress = { frac },
                                color = NeonCyan,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note / Tag") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        onUpdateNote(latestSolve.id, noteText)
                        selectedSolve = null
                    }) {
                        Text("Save")
                    }
                }
            }
        }
    }

    if (showManualDialog) {
        var secondsInput by remember { mutableStateOf("") }
        var penalty by remember { mutableStateOf(SolvePenalty.NONE) }
        var note by remember { mutableStateOf("") }
        var errorMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showManualDialog = false },
            title = { Text("Log Manual Time") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = secondsInput,
                        onValueChange = {
                            secondsInput = it
                            errorMsg = null
                        },
                        label = { Text("Time (e.g. 11.42 or 1:04.20)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = errorMsg != null,
                        supportingText = errorMsg?.let { msg -> { Text(msg) } },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SolvePenalty.entries.forEach { p ->
                            FilterChip(
                                selected = penalty == p,
                                onClick = { penalty = p },
                                label = { Text(p.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Optional Note (e.g. Stackmat)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val parsedMs = parseTimeInputToMs(secondsInput)
                    if (parsedMs == null && penalty != SolvePenalty.DNF) {
                        errorMsg = "Enter seconds like 9.84 or 1:12.50"
                    } else {
                        onAddManualSolve(parsedMs ?: 0L, penalty, note)
                        showManualDialog = false
                    }
                }) {
                    Text("Log Solve")
                }
            },
            dismissButton = {
                TextButton(onClick = { showManualDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showCsTimerDialog) {
        CsTimerTransferDialog(
            activeSessionName = sessionName,
            onDismiss = { showCsTimerDialog = false },
            onBuildExportJson = onBuildCsTimerExport,
            onImportRawText = onImportCsTimer,
            onShowMessage = onShowMessage,
        )
    }
}

private fun parseTimeInputToMs(raw: String): Long? {
    val clean = raw.trim()
    if (clean.isEmpty()) return null
    return try {
        if (clean.contains(":")) {
            val parts = clean.split(":")
            if (parts.size != 2) return null
            val mins = parts[0].toLong()
            val secs = parts[1].toDouble()
            ((mins * 60.0 + secs) * 1000.0).toLong().takeIf { it >= 0L }
        } else {
            val secs = clean.toDouble()
            (secs * 1000.0).toLong().takeIf { it > 0L }
        }
    } catch (_: Throwable) {
        null
    }
}
