package com.example.ui.solves

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.CubeSolveEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.SolveAnalysisResult
import com.example.domain.SolveAnalyzer
import com.example.domain.SolvePenalty
import com.example.domain.SolvePlan
import com.example.ui.components.Cube3DPlayerCard
import com.example.ui.components.RgbText
import com.example.ui.components.TimeFormatter
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolveReplayDialog(
    solve: CubeSolveEntity,
    settings: TimerSettings,
    rgbPhase: Float,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val penalty = SolvePenalty.fromName(solve.penalty)

    var customMovesText by remember(solve.id) { mutableStateOf("") }
    var appliedCustomMoves by remember(solve.id) { mutableStateOf<String?>(null) }
    var showEditMoves by remember(solve.id) { mutableStateOf(false) }

    var analysis by remember(solve.id) { mutableStateOf<SolveAnalysisResult?>(null) }
    var isAnalyzing by remember(solve.id) { mutableStateOf(true) }

    // Active move sequence in 3D player (either primary/reconstruction or a selected alternative)
    var activeLabel by remember(solve.id) { mutableStateOf("Solve Replay") }
    var activeMoves by remember(solve.id) { mutableStateOf<List<String>>(emptyList()) }
    var playbackStep by remember(solve.id) { mutableIntStateOf(0) }

    LaunchedEffect(solve.id, appliedCustomMoves) {
        isAnalyzing = true
        val result = withContext(Dispatchers.Default) {
            SolveAnalyzer.analyzeSolve(solve, appliedCustomMoves)
        }
        analysis = result
        activeLabel = if (result.isLoggedOrCustomMoves) {
            "Your Solve Replay"
        } else {
            "CFOP Reconstruction"
        }
        activeMoves = result.primaryMoves
        playbackStep = 0
        isAnalyzing = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RgbText(
                                text = TimeFormatter.formatMillis(
                                    solve.rawTimeMs,
                                    settings.threeDecimals,
                                    penalty,
                                ),
                                preset = settings.rgbPreset,
                                phase = rgbPhase,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = NeonCyan.copy(alpha = 0.14f),
                            ) {
                                Text(
                                    text = activeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = solve.scramble,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close replay")
                    }
                }

                // 3D Animated Solve Player
                Cube3DPlayerCard(
                    initialMoves = solve.scramble,
                    solutionMoves = activeMoves,
                    currentStepIndex = playbackStep,
                    onStepChange = { playbackStep = it },
                )

                val res = analysis
                if (isAnalyzing || res == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Reconstructing solve & alternative solutions...")
                    }
                } else {
                    // Cubiq-style Metrics Strip: Moves, Rotations, TPS
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            ReplayMetricTile(
                                label = "MOVES",
                                value = "${res.htmCount}",
                                sub = "${res.qtmCount} QTM",
                            )
                            ReplayMetricTile(
                                label = "ROTATIONS",
                                value = "${res.rotationCount}",
                                sub = "x / y / z",
                                accent = if (res.rotationCount > 4) NeonAmber else NeonLime,
                            )
                            ReplayMetricTile(
                                label = "TPS",
                                value = String.format(Locale.US, "%.2f", res.tps),
                                sub = "turns / sec",
                                accent = NeonCyan,
                            )
                        }
                    }

                    // Edit / Enter Custom Reconstruction Moves
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (res.isLoggedOrCustomMoves) {
                                if (res.solvesScrambleCleanly) "Verified Move Log" else "Custom Moves (doesn't finish cube)"
                            } else {
                                "Phase Reconstruction"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (res.isLoggedOrCustomMoves && !res.solvesScrambleCleanly) {
                                NeonRed
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                        TextButton(
                            onClick = {
                                if (customMovesText.isBlank()) {
                                    customMovesText = res.primaryMoves.joinToString(" ")
                                }
                                showEditMoves = !showEditMoves
                            },
                            modifier = Modifier.testTag("toggle_custom_reconstruction_button"),
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (showEditMoves) "Hide Editor" else "My Moves")
                        }
                    }

                    if (showEditMoves) {
                        OutlinedTextField(
                            value = customMovesText,
                            onValueChange = { customMovesText = it },
                            label = { Text("Enter your solve moves (e.g. R U R' y' U R U' R')") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    appliedCustomMoves = customMovesText.trim().takeIf { it.isNotEmpty() }
                                    showEditMoves = false
                                },
                            ) {
                                Text("Analyze My Moves")
                            }
                            if (appliedCustomMoves != null) {
                                OutlinedButton(
                                    onClick = {
                                        appliedCustomMoves = null
                                        customMovesText = ""
                                        showEditMoves = false
                                    },
                                ) {
                                    Text("Reset to Auto")
                                }
                            }
                        }
                    }

                    // Phase-by-phase breakdown with clickable move tokens
                    var globalOffset = 0
                    res.phases.forEach { phase ->
                        val phaseStart = globalOffset
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = phase.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    val timeStr = phase.timeMs?.let { TimeFormatter.formatRaw(it, false) } ?: "--"
                                    val tpsStr = phase.tps?.let { String.format(Locale.US, "%.1f TPS", it) } ?: ""
                                    Text(
                                        text = "${phase.htmCount}m • ${phase.rotationCount} rot • $timeStr $tpsStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    phase.moves.forEachIndexed { mIdx, tok ->
                                        val absIdx = phaseStart + mIdx
                                        val isRot = SolvePlan.isRotationToken(tok)
                                        val isCurrent = absIdx == playbackStep && activeMoves == res.primaryMoves
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = when {
                                                isCurrent -> NeonCyan.copy(alpha = 0.25f)
                                                isRot -> NeonAmber.copy(alpha = 0.16f)
                                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                                            },
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    activeMoves = res.primaryMoves
                                                    activeLabel = if (res.isLoggedOrCustomMoves) {
                                                        "Your Solve Replay"
                                                    } else {
                                                        "CFOP Reconstruction"
                                                    }
                                                    playbackStep = absIdx
                                                },
                                        ) {
                                            Text(
                                                text = tok,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = when {
                                                    isCurrent -> NeonCyan
                                                    isRot -> NeonAmber
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                },
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        globalOffset += phase.moves.size
                    }

                    // Alternative Solutions (Cubiq coaching!)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Alternative Solutions",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    res.alternatives.forEach { alt ->
                        val isLoaded = activeMoves == alt.plan.allMoves && activeLabel == alt.title
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isLoaded) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    1.dp,
                                    if (isLoaded) NeonCyan else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(14.dp),
                                ),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = alt.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            if (alt.movesSavedVsPrimary > 0) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = NeonLime.copy(alpha = 0.16f),
                                                ) {
                                                    Text(
                                                        text = "-${alt.movesSavedVsPrimary} moves",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NeonLime,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = alt.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            activeLabel = alt.title
                                            activeMoves = alt.plan.allMoves
                                            playbackStep = 0
                                        },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isLoaded) "Loaded" else "Preview 3D")
                                    }
                                }
                                Text(
                                    text = alt.plan.notation,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayMetricTile(
    label: String,
    value: String,
    sub: String,
    accent: androidx.compose.ui.graphics.Color? = null,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = accent ?: MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = sub,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
