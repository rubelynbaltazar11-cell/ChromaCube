package com.example.ui.lab

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AlgProgressEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.AlgCategory
import com.example.domain.AlgStatus
import com.example.domain.AlgorithmCatalog
import com.example.domain.CubeAlgorithm
import com.example.domain.PuzzleType
import com.example.domain.ScrambleGenerator
import com.example.ui.components.RgbText
import com.example.ui.components.TimeFormatter
import com.example.ui.components.rgbBorder
import com.example.ui.theme.CubeBlue
import com.example.ui.theme.CubeFrame
import com.example.ui.theme.CubeGreen
import com.example.ui.theme.CubeOrange
import com.example.ui.theme.CubeRed
import com.example.ui.theme.CubeYellow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.RgbScope
import kotlinx.coroutines.delay
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class LabTab(val label: String) {
    ALGORITHMS("Algs"),
    BATTLE("1v1 Battle"),
    METRONOME("TPS Trainer"),
}

@Composable
fun LabScreen(
    settings: TimerSettings,
    algProgress: Map<String, AlgProgressEntity>,
    rgbPhase: Float,
    onSetAlgStatus: (String, AlgStatus) -> Unit,
    onRecordAlgPractice: (String, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(LabTab.ALGORITHMS) }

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
            Spacer(Modifier.height(10.dp))
            RgbText(
                text = "Cuber Lab",
                preset = settings.rgbPreset,
                phase = rgbPhase,
                enabled = settings.rgbScope != RgbScope.TIMER_ONLY,
                style = MaterialTheme.typography.headlineMedium,
            )
            Spacer(Modifier.height(8.dp))

            TabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                LabTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.testTag("lab_tab_${tab.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            when (selectedTab) {
                LabTab.ALGORITHMS -> AlgorithmsHub(
                    settings = settings,
                    algProgress = algProgress,
                    rgbPhase = rgbPhase,
                    onSetAlgStatus = onSetAlgStatus,
                    onRecordAlgPractice = onRecordAlgPractice,
                    modifier = Modifier.weight(1f),
                )
                LabTab.BATTLE -> CubeBattleArena(
                    settings = settings,
                    rgbPhase = rgbPhase,
                    modifier = Modifier.weight(1f),
                )
                LabTab.METRONOME -> TpsMetronomePanel(
                    settings = settings,
                    rgbPhase = rgbPhase,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AlgorithmsHub(
    settings: TimerSettings,
    algProgress: Map<String, AlgProgressEntity>,
    rgbPhase: Float,
    onSetAlgStatus: (String, AlgStatus) -> Unit,
    onRecordAlgPractice: (String, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var category by remember { mutableStateOf(AlgCategory.PLL) }
    var quizMode by remember { mutableStateOf(false) }

    val filteredAlgs = remember(category) {
        AlgorithmCatalog.all.filter { it.category == category }
    }
    val masteredCount = filteredAlgs.count { alg ->
        algProgress[alg.id]?.status == AlgStatus.MASTERED.name
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AlgCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                    )
                }
            }

            Button(
                onClick = { quizMode = true },
                modifier = Modifier.testTag("start_alg_quiz_button"),
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quiz")
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${category.label} Mastery: $masteredCount / ${filteredAlgs.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${((masteredCount.toFloat() / filteredAlgs.size.coerceAtLeast(1)) * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { masteredCount.toFloat() / filteredAlgs.size.coerceAtLeast(1).toFloat() },
            color = NeonCyan,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
        )

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            items(filteredAlgs, key = { it.id }) { alg ->
                val progress = algProgress[alg.id]
                val status = progress?.status?.let { AlgStatus.fromName(it) } ?: AlgStatus.NEW
                AlgorithmCard(
                    alg = alg,
                    status = status,
                    practiceCount = progress?.practiceCount?.toInt() ?: 0,
                    onCycleStatus = {
                        val next = when (status) {
                            AlgStatus.NEW -> AlgStatus.LEARNING
                            AlgStatus.LEARNING -> AlgStatus.MASTERED
                            AlgStatus.MASTERED -> AlgStatus.NEW
                        }
                        onSetAlgStatus(alg.id, next)
                    },
                    onPracticeTap = { onRecordAlgPractice(alg.id, 0L) },
                )
            }
        }
    }

    if (quizMode && filteredAlgs.size >= 4) {
        BackHandler { quizMode = false }
        AlgQuizDialog(
            pool = filteredAlgs,
            settings = settings,
            rgbPhase = rgbPhase,
            onCorrect = { algId -> onRecordAlgPractice(algId, 0L) },
            onDismiss = { quizMode = false },
        )
    }
}

@Composable
private fun AlgorithmCard(
    alg: CubeAlgorithm,
    status: AlgStatus,
    practiceCount: Int,
    onCycleStatus: () -> Unit,
    onPracticeTap: () -> Unit,
) {
    val statusColor = when (status) {
        AlgStatus.NEW -> MaterialTheme.colorScheme.onSurfaceVariant
        AlgStatus.LEARNING -> NeonAmber
        AlgStatus.MASTERED -> NeonLime
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LastLayerCanvas(
                alg = alg,
                modifier = Modifier
                    .size(74.dp)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        RoundedCornerShape(12.dp),
                    )
                    .padding(6.dp),
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = alg.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onCycleStatus),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (status == AlgStatus.MASTERED) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.School
                                },
                                contentDescription = "Toggle algorithm status",
                                tint = statusColor,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                Text(
                    text = alg.notation,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = NeonCyan,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = alg.fingertrickTip,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${alg.subset} • Practiced $practiceCount×",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = onPracticeTap,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("+1 Rep")
                    }
                }
            }
        }
    }
}

@Composable
private fun LastLayerCanvas(
    alg: CubeAlgorithm,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val pad = size.minDimension * 0.14f
        val gridSize = size.minDimension - pad * 2f
        val cellGap = 2.dp.toPx()
        val cell = (gridSize - cellGap * 2f) / 3f
        val stripThick = (pad * 0.62f).coerceAtLeast(3.dp.toPx())

        fun sideColorFor(code: Int): Color = when (code) {
            0 -> CubeYellow
            1 -> CubeGreen
            2 -> CubeRed
            3 -> CubeBlue
            4 -> CubeOrange
            else -> Color(0xFF39425D)
        }

        // Background frame
        drawRoundRect(
            color = CubeFrame,
            topLeft = Offset(pad - 2f, pad - 2f),
            size = Size(gridSize + 4f, gridSize + 4f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )

        // 3x3 Top face
        for (r in 0 until 3) {
            for (c in 0 until 3) {
                val idx = r * 3 + c
                val oriented = alg.topYellowMask.getOrElse(idx) { false }
                val x = pad + c * (cell + cellGap)
                val y = pad + r * (cell + cellGap)
                drawRoundRect(
                    color = if (oriented) CubeYellow else Color(0xFF39425D),
                    topLeft = Offset(x, y),
                    size = Size(cell, cell),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                )
            }
        }

        // 12 Side perimeter strips: 0..2 Back(Top), 3..5 Right, 6..8 Front(Bottom), 9..11 Left
        for (i in 0 until 3) {
            val colX = pad + i * (cell + cellGap)
            // Back (top edge)
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(i) { 5 }),
                topLeft = Offset(colX, pad - stripThick - 2f),
                size = Size(cell, stripThick),
            )
            // Front (bottom edge)
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(6 + i) { 5 }),
                topLeft = Offset(colX, pad + gridSize + 2f),
                size = Size(cell, stripThick),
            )
            val rowY = pad + i * (cell + cellGap)
            // Right
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(3 + i) { 5 }),
                topLeft = Offset(pad + gridSize + 2f, rowY),
                size = Size(stripThick, cell),
            )
            // Left
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(9 + i) { 5 }),
                topLeft = Offset(pad - stripThick - 2f, rowY),
                size = Size(stripThick, cell),
            )
        }

        // PLL Permutation Arrows
        fun centerOf(idx: Int): Offset {
            val r = idx / 3
            val c = idx % 3
            return Offset(
                pad + c * (cell + cellGap) + cell / 2f,
                pad + r * (cell + cellGap) + cell / 2f,
            )
        }

        alg.arrows.forEach { (fromIdx, toIdx) ->
            val p1 = centerOf(fromIdx)
            val p2 = centerOf(toIdx)
            drawLine(
                color = Color(0xFF101422),
                start = p1,
                end = p2,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val angle = atan2((p2.y - p1.y).toDouble(), (p2.x - p1.x).toDouble())
            val headLen = 5.dp.toPx()
            val a1 = angle + Math.toRadians(150.0)
            val a2 = angle - Math.toRadians(150.0)
            drawLine(
                color = Color(0xFF101422),
                start = p2,
                end = Offset(
                    p2.x + (headLen * cos(a1)).toFloat(),
                    p2.y + (headLen * sin(a1)).toFloat(),
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF101422),
                start = p2,
                end = Offset(
                    p2.x + (headLen * cos(a2)).toFloat(),
                    p2.y + (headLen * sin(a2)).toFloat(),
                ),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun AlgQuizDialog(
    pool: List<CubeAlgorithm>,
    settings: TimerSettings,
    rgbPhase: Float,
    onCorrect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var streak by remember { mutableIntStateOf(0) }
    var target by remember { mutableStateOf(pool.random()) }
    var options by remember(target) {
        mutableStateOf((pool.filter { it.id != target.id }.shuffled().take(3) + target).shuffled())
    }
    var feedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RgbText(
                    text = "Recognition Quiz",
                    preset = settings.rgbPreset,
                    phase = rgbPhase,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Streak: $streak",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonLime,
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LastLayerCanvas(
                    alg = target,
                    modifier = Modifier
                        .size(124.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant,
                            RoundedCornerShape(16.dp),
                        )
                        .padding(10.dp),
                )
                feedback?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (it.startsWith("Correct")) NeonLime else NeonAmber,
                        textAlign = TextAlign.Center,
                    )
                }
                options.forEach { opt ->
                    OutlinedButton(
                        onClick = {
                            if (opt.id == target.id) {
                                streak++
                                onCorrect(target.id)
                                feedback = "Correct! ${target.notation}"
                                target = pool.random()
                            } else {
                                streak = 0
                                feedback = "Not quite — that was ${target.name}"
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(opt.name)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}

@Composable
private fun CubeBattleArena(
    settings: TimerSettings,
    rgbPhase: Float,
    modifier: Modifier = Modifier,
) {
    var scramble by remember { mutableStateOf(ScrambleGenerator.generate(PuzzleType.CUBE_3X3)) }
    var flipTopPlayer by remember { mutableStateOf(true) }

    var p1Holding by remember { mutableStateOf(false) }
    var p2Holding by remember { mutableStateOf(false) }
    var battleRunning by remember { mutableStateOf(false) }
    var battleStartNanos by remember { mutableLongStateOf(0L) }

    var p1TimeMs by remember { mutableLongStateOf(0L) }
    var p2TimeMs by remember { mutableLongStateOf(0L) }
    var p1Done by remember { mutableStateOf(false) }
    var p2Done by remember { mutableStateOf(false) }

    var p1Score by remember { mutableIntStateOf(0) }
    var p2Score by remember { mutableIntStateOf(0) }
    var roundResult by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(battleRunning) {
        if (battleRunning) {
            while (battleRunning) {
                val now = ((SystemClock.elapsedRealtimeNanos() - battleStartNanos) / 1_000_000L)
                    .coerceAtLeast(0L)
                if (!p1Done) p1TimeMs = now
                if (!p2Done) p2TimeMs = now
                delay(16L)
            }
        }
    }

    fun tryStartBattle() {
        if (!battleRunning && p1Holding && p2Holding) {
            p1TimeMs = 0L
            p2TimeMs = 0L
            p1Done = false
            p2Done = false
            roundResult = null
            battleStartNanos = SystemClock.elapsedRealtimeNanos()
            battleRunning = true
        }
    }

    fun finishPlayer(player: Int) {
        if (!battleRunning) return
        val elapsed = ((SystemClock.elapsedRealtimeNanos() - battleStartNanos) / 1_000_000L)
            .coerceAtLeast(1L)
        if (player == 1 && !p1Done) {
            p1TimeMs = elapsed
            p1Done = true
        } else if (player == 2 && !p2Done) {
            p2TimeMs = elapsed
            p2Done = true
        }
        if (p1Done && p2Done) {
            battleRunning = false
            when {
                p1TimeMs < p2TimeMs -> {
                    p1Score++
                    roundResult = "Player 1 Wins Round!"
                }
                p2TimeMs < p1TimeMs -> {
                    p2Score++
                    roundResult = "Player 2 Wins Round!"
                }
                else -> roundResult = "Exact Tie!"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Player 1 Pad (Top)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = when {
                p1Holding && !battleRunning -> NeonLime.copy(alpha = 0.18f)
                p1Done -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (p1Holding || (!battleRunning && roundResult?.contains("1") == true)) {
                        Modifier.rgbBorder(settings.rgbPreset, rgbPhase, RoundedCornerShape(22.dp), 2.dp)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                    }
                )
                .pointerInput(battleRunning, p1Done) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        if (battleRunning) {
                            finishPlayer(1)
                        } else {
                            p1Holding = true
                            tryStartBattle()
                            waitForUpOrCancellation()
                            p1Holding = false
                        }
                    }
                }
                .testTag("battle_pad_p1"),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .rotate(if (flipTopPlayer) 180f else 0f),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYER 1 • SCORE $p1Score",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan,
                    )
                    Spacer(Modifier.height(4.dp))
                    RgbText(
                        text = TimeFormatter.formatRaw(p1TimeMs, settings.threeDecimals),
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 44.sp,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            battleRunning && !p1Done -> "Tap to stop!"
                            p1Done -> "Finished"
                            p1Holding -> "Ready — waiting for P2"
                            else -> "Both players hold to race"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Center Scramble & Controls Divider
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                roundResult?.let {
                    RgbText(
                        text = it,
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(2.dp))
                }
                Text(
                    text = scramble,
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.RotateRight,
                            contentDescription = "Flip top player pad",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Flip P1", style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.width(4.dp))
                        Switch(
                            checked = flipTopPlayer,
                            onCheckedChange = { flipTopPlayer = it },
                        )
                    }
                    Row {
                        TextButton(onClick = {
                            p1Score = 0
                            p2Score = 0
                            roundResult = null
                        }) {
                            Text("Reset Score")
                        }
                        IconButton(onClick = {
                            if (!battleRunning) {
                                scramble = ScrambleGenerator.generate(PuzzleType.CUBE_3X3)
                            }
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "New battle scramble")
                        }
                    }
                }
            }
        }

        // Player 2 Pad (Bottom)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = when {
                p2Holding && !battleRunning -> NeonLime.copy(alpha = 0.18f)
                p2Done -> MaterialTheme.colorScheme.surfaceVariant
                else -> MaterialTheme.colorScheme.surface
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (p2Holding || (!battleRunning && roundResult?.contains("2") == true)) {
                        Modifier.rgbBorder(settings.rgbPreset, rgbPhase, RoundedCornerShape(22.dp), 2.dp)
                    } else {
                        Modifier.border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
                    }
                )
                .pointerInput(battleRunning, p2Done) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        if (battleRunning) {
                            finishPlayer(2)
                        } else {
                            p2Holding = true
                            tryStartBattle()
                            waitForUpOrCancellation()
                            p2Holding = false
                        }
                    }
                }
                .testTag("battle_pad_p2"),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYER 2 • SCORE $p2Score",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonMagenta,
                    )
                    Spacer(Modifier.height(4.dp))
                    RgbText(
                        text = TimeFormatter.formatRaw(p2TimeMs, settings.threeDecimals),
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 44.sp,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            battleRunning && !p2Done -> "Tap to stop!"
                            p2Done -> "Finished"
                            p2Holding -> "Ready — waiting for P1"
                            else -> "Both players hold to race"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TpsMetronomePanel(
    settings: TimerSettings,
    rgbPhase: Float,
    modifier: Modifier = Modifier,
) {
    var bpm by remember { mutableFloatStateOf(180f) }
    var running by remember { mutableStateOf(false) }
    var beatTick by remember { mutableStateOf(false) }

    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        } catch (_: Throwable) {
            null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            running = false
            try {
                toneGen?.release()
            } catch (_: Throwable) {
            }
        }
    }

    LaunchedEffect(running, bpm) {
        if (running) {
            while (running) {
                beatTick = !beatTick
                try {
                    toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 45)
                } catch (_: Throwable) {
                }
                val intervalMs = (60_000f / bpm.coerceIn(60f, 360f)).toLong()
                delay(intervalMs)
            }
        }
    }

    val pulseScale by animateFloatAsState(
        targetValue = if (running && beatTick) 1.12f else 1f,
        animationSpec = tween(90),
        label = "metronome_pulse",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .size((170.dp * pulseScale))
                .rgbBorder(settings.rgbPreset, rgbPhase, CircleShape, width = 3.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RgbText(
                        text = "${bpm.roundToInt()}",
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 48.sp,
                        ),
                    )
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f TPS", bpm / 60f),
                        style = MaterialTheme.typography.titleMedium,
                        color = NeonCyan,
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Drill steady turns-per-second rhythm for smoother F2L lookahead.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )

        Spacer(Modifier.height(18.dp))

        Slider(
            value = bpm,
            onValueChange = { bpm = it },
            valueRange = 60f..360f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(120f to "2 TPS", 180f to "3 TPS", 240f to "4 TPS", 300f to "5 TPS").forEach { (v, label) ->
                FilterChip(
                    selected = bpm.roundToInt() == v.toInt(),
                    onClick = { bpm = v },
                    label = { Text(label) },
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        Button(
            onClick = { running = !running },
            modifier = Modifier
                .height(52.dp)
                .widthIn(min = 180.dp)
                .testTag("metronome_toggle_button"),
        ) {
            Icon(
                imageVector = if (running) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = null,
            )
            Spacer(Modifier.width(8.dp))
            Text(if (running) "Stop Metronome" else "Start Metronome")
        }
    }
}
