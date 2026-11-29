package com.example.ui.lab

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.TimerSettings
import com.example.domain.AlgCategory
import com.example.domain.FingertrickCatalog
import com.example.domain.FingertrickLesson
import com.example.domain.HandPreference
import com.example.ui.components.RgbText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import kotlinx.coroutines.delay

@Composable
fun FingertricksHub(
    settings: TimerSettings,
    rgbPhase: Float,
    onOpenRecognitionGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var handPref by remember { mutableStateOf(HandPreference.RIGHT_HAND) }
    var expandedId by remember { mutableStateOf<String?>(FingertrickCatalog.lessons.firstOrNull()?.id) }
    val drillReps = remember { mutableStateMapOf<String, Int>() }

    Column(modifier = modifier.fillMaxSize()) {
        // Handedness / Grip Style Options
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HandPreference.entries.forEach { pref ->
                FilterChip(
                    selected = handPref == pref,
                    onClick = { handPref = pref },
                    label = { Text(pref.label) },
                    modifier = Modifier.testTag("fingertrick_hand_${pref.name.lowercase()}"),
                )
            }
        }

        Text(
            text = handPref.subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(8.dp))

        // Recognition Guide Quick-Launch Banner
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = NeonCyan.copy(alpha = 0.12f),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, NeonCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenRecognitionGuide)
                .testTag("open_recognition_guide_banner"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = "How to recognize cases",
                        tint = NeonCyan,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "How to Recognize Any Case (F2L • OLL • PLL)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Tap for 2-sided PLL, EO+corner OLL & 3-signal F2L breakdown",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = "Guide →",
                    style = MaterialTheme.typography.labelLarge,
                    color = NeonCyan,
                    fontWeight = FontWeight.Bold,
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            items(FingertrickCatalog.lessons, key = { it.id }) { lesson ->
                val isExpanded = expandedId == lesson.id
                val reps = drillReps[lesson.id] ?: 0
                FingertrickLessonCard(
                    lesson = lesson,
                    handPref = handPref,
                    expanded = isExpanded,
                    reps = reps,
                    settings = settings,
                    rgbPhase = rgbPhase,
                    onToggleExpand = {
                        expandedId = if (isExpanded) null else lesson.id
                    },
                    onAddRep = { drillReps[lesson.id] = reps + 1 },
                )
            }
        }
    }
}

@Composable
private fun FingertrickLessonCard(
    lesson: FingertrickLesson,
    handPref: HandPreference,
    expanded: Boolean,
    reps: Int,
    settings: TimerSettings,
    rgbPhase: Float,
    onToggleExpand: () -> Unit,
    onAddRep: () -> Unit,
) {
    var activeStepIndex by remember(lesson.id) { mutableIntStateOf(0) }
    var playingDrill by remember(lesson.id) { mutableStateOf(false) }

    LaunchedEffect(playingDrill, expanded) {
        if (playingDrill && expanded) {
            while (playingDrill) {
                delay(750L)
                activeStepIndex = (activeStepIndex + 1) % lesson.drillSteps.size
                if (activeStepIndex == 0) {
                    onAddRep()
                }
            }
        } else {
            playingDrill = false
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (expanded) NeonCyan.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(18.dp),
            ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NeonMagenta.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = lesson.level,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonMagenta,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        Text(
                            text = "Drilled $reps×",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonLime,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = lesson.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Collapse lesson" else "Expand lesson",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.PanTool,
                                    contentDescription = null,
                                    tint = NeonAmber,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "Grip Setup",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonAmber,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = lesson.gripSetup,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Interactive Trigger Drill",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            RgbText(
                                text = lesson.drillNotation,
                                preset = settings.rgbPreset,
                                phase = rgbPhase,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                ),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = {
                                    playingDrill = false
                                    activeStepIndex = (activeStepIndex + 1) % lesson.drillSteps.size
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Step")
                            }
                            Button(
                                onClick = { playingDrill = !playingDrill },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    if (playingDrill) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (playingDrill) "Stop" else "Auto")
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        lesson.drillSteps.forEachIndexed { idx, step ->
                            val isActive = idx == activeStepIndex
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isActive) {
                                            NeonCyan.copy(alpha = 0.16f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        },
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isActive) NeonCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        playingDrill = false
                                        activeStepIndex = idx
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isActive) NeonCyan else MaterialTheme.colorScheme.surface,
                                ) {
                                    Text(
                                        text = step.move,
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                                        color = if (isActive) MaterialTheme.colorScheme.background else NeonCyan,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = step.fingerFor(handPref),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Tip: ${lesson.proTip}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonLime,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onAddRep) {
                            Text("+1 Drill")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecognitionGuideDialog(
    initialCategory: AlgCategory,
    settings: TimerSettings,
    rgbPhase: Float,
    onDismiss: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(initialCategory) }
    val section = remember(selectedCategory) {
        FingertrickCatalog.recognitionGuide.first { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            RgbText(
                text = "Case Recognition Guide",
                preset = settings.rgbPreset,
                phase = rgbPhase,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AlgCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                        )
                    }
                }

                Text(
                    text = section.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = section.overview,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                section.steps.forEach { step ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = step.heading,
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = step.rule,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = step.example,
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonLime,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got It")
            }
        },
    )
}
