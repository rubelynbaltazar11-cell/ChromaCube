package com.example.ui.lab

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import com.example.domain.F2lSlot
import com.example.domain.PuzzleType
import com.example.domain.ScrambleGenerator
import com.example.ui.components.RgbText
import com.example.ui.components.TimeFormatter
import com.example.ui.components.rgbBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.RgbScope
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private enum class LabTab(val label: String) {
    ALGORITHMS("Algorithms"),
    FINGERTRICKS("Fingertricks"),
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
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(LabTab.ALGORITHMS) }
    var showRecognitionGuide by remember { mutableStateOf(false) }
    var guideInitialCategory by remember { mutableStateOf(AlgCategory.F2L) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RgbText(
                    text = "Cuber Lab",
                    preset = settings.rgbPreset,
                    phase = rgbPhase,
                    enabled = settings.rgbScope != RgbScope.TIMER_ONLY,
                    style = MaterialTheme.typography.headlineMedium,
                )
                OutlinedButton(
                    onClick = onOpenScanner,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("lab_open_scanner_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Scan & Solve 3D")
                }
            }
            Spacer(Modifier.height(8.dp))

            ScrollableTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                LabTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        text = { Text(tab.label, fontWeight = FontWeight.SemiBold, maxLines = 1) },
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
                    onOpenRecognitionGuide = { cat ->
                        guideInitialCategory = cat
                        showRecognitionGuide = true
                    },
                    modifier = Modifier.weight(1f),
                )
                LabTab.FINGERTRICKS -> FingertricksHub(
                    settings = settings,
                    rgbPhase = rgbPhase,
                    onOpenRecognitionGuide = {
                        guideInitialCategory = AlgCategory.F2L
                        showRecognitionGuide = true
                    },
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

    if (showRecognitionGuide) {
        BackHandler { showRecognitionGuide = false }
        RecognitionGuideDialog(
            initialCategory = guideInitialCategory,
            settings = settings,
            rgbPhase = rgbPhase,
            onDismiss = { showRecognitionGuide = false },
        )
    }
}

@Composable
internal fun AlgorithmsHub(
    settings: TimerSettings,
    algProgress: Map<String, AlgProgressEntity>,
    rgbPhase: Float,
    onSetAlgStatus: (String, AlgStatus) -> Unit,
    onRecordAlgPractice: (String, Long) -> Unit,
    onOpenRecognitionGuide: (AlgCategory) -> Unit,
    modifier: Modifier = Modifier,
    initialCategory: AlgCategory = AlgCategory.OLL,
    lockedCategory: Boolean = false,
) {
    var category by remember(initialCategory) { mutableStateOf(initialCategory) }
    var selectedSubset by remember(category) { mutableStateOf("All") }
    var selectedSlot by remember { mutableStateOf(F2lSlot.FRONT_RIGHT) }
    var quizMode by remember { mutableStateOf(false) }

    val categoryCounts = remember {
        AlgCategory.entries.associateWith { cat ->
            AlgorithmCatalog.all.count { it.category == cat }
        }
    }
    val categoryAlgs = remember(category) {
        AlgorithmCatalog.all.filter { it.category == category }
    }
    val subsets = remember(categoryAlgs) {
        listOf("All") + categoryAlgs.map { it.subset }.distinct()
    }
    val filteredAlgs = remember(categoryAlgs, selectedSubset) {
        if (selectedSubset == "All") categoryAlgs else categoryAlgs.filter { it.subset == selectedSubset }
    }
    val masteredCount = categoryAlgs.count { alg ->
        algProgress[alg.id]?.status == AlgStatus.MASTERED.name
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (lockedCategory) {
                Text(
                    text = "${category.label} • ${categoryAlgs.size} Cases",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NeonCyan,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                ) {
                    AlgCategory.entries.forEach { cat ->
                        val count = categoryCounts[cat] ?: 0
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text("${cat.label} ($count)") },
                            modifier = Modifier.testTag("alg_category_${cat.name.lowercase()}"),
                        )
                    }
                }
            }

            Spacer(Modifier.width(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onOpenRecognitionGuide(category) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("open_recognition_guide_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Recognition guide", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Recognize")
                }

                Button(
                    onClick = { quizMode = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("start_alg_quiz_button"),
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Quiz")
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Subset Filter Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            subsets.forEach { subset ->
                FilterChip(
                    selected = selectedSubset == subset,
                    onClick = { selectedSubset = subset },
                    label = { Text(subset, style = MaterialTheme.typography.labelSmall) },
                )
            }
        }

        // F2L Slot Selector
        if (category == AlgCategory.F2L) {
            Spacer(Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Slot:",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                        )
                        F2lSlot.entries.forEach { slot ->
                            FilterChip(
                                selected = selectedSlot == slot,
                                onClick = { selectedSlot = slot },
                                label = { Text("${slot.shortLabel} • ${slot.displayName}") },
                                modifier = Modifier.testTag("f2l_slot_${slot.shortLabel.lowercase()}"),
                            )
                        }
                    }
                    Text(
                        text = selectedSlot.gripHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${category.label} Mastery: $masteredCount / ${categoryAlgs.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${((masteredCount.toFloat() / categoryAlgs.size.coerceAtLeast(1)) * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = NeonCyan,
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { masteredCount.toFloat() / categoryAlgs.size.coerceAtLeast(1).toFloat() },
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
                    selectedSlot = selectedSlot,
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

    if (quizMode && categoryAlgs.size >= 4) {
        BackHandler { quizMode = false }
        AlgQuizDialog(
            pool = categoryAlgs,
            category = category,
            initialSlot = selectedSlot,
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
    selectedSlot: F2lSlot,
    status: AlgStatus,
    practiceCount: Int,
    onCycleStatus: () -> Unit,
    onPracticeTap: () -> Unit,
) {
    var showAllSlots by remember(alg.id) { mutableStateOf(false) }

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
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (alg.category == AlgCategory.F2L) {
                    F2lSlotCubeCanvas(
                        alg = alg,
                        slot = selectedSlot,
                        modifier = Modifier
                            .size(84.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp),
                            )
                            .padding(6.dp),
                    )
                } else {
                    LastLayerCanvas(
                        alg = alg,
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp),
                            )
                            .padding(6.dp),
                    )
                }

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
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(6.dp))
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
                        text = if (alg.category == AlgCategory.F2L) {
                            "[${selectedSlot.shortLabel}] ${alg.notationForSlot(selectedSlot)}"
                        } else {
                            alg.notation
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = NeonCyan,
                    )

                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "How to recognize",
                            tint = NeonAmber,
                            modifier = Modifier.size(14.dp).padding(top = 2.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "Recognize: ${alg.recognitionCue}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Fingertrick: ${alg.fingertrickTip}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (alg.category == AlgCategory.F2L) {
                        TextButton(
                            onClick = { showAllSlots = !showAllSlots },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(if (showAllSlots) "Hide Slots" else "All 4 Slots")
                            Icon(
                                imageVector = if (showAllSlots) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    TextButton(
                        onClick = onPracticeTap,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text("+1 Rep")
                    }
                }
            }

            AnimatedVisibility(visible = alg.category == AlgCategory.F2L && showAllSlots) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        F2lSlot.entries.forEach { slot ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${slot.shortLabel} (${slot.displayName})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (slot == selectedSlot) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = alg.notationForSlot(slot),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                    color = if (slot == selectedSlot) NeonCyan else MaterialTheme.colorScheme.onSurface,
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
internal fun CubeBattleArena(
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
                    },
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
                            Icons.AutoMirrored.Filled.RotateRight,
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
                    },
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
internal fun TpsMetronomePanel(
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
