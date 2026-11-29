package com.example.ui.lab

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.preferences.TimerSettings
import com.example.domain.AlgCategory
import com.example.domain.CubeAlgorithm
import com.example.domain.F2lSlot
import com.example.ui.components.RgbText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed

private data class QuizQuestion(
    val target: CubeAlgorithm,
    val slot: F2lSlot,
    val options: List<CubeAlgorithm>,
)

private fun buildQuizQuestion(
    pool: List<CubeAlgorithm>,
    selectedF2lSlot: F2lSlot?,
    previousId: String?,
): QuizQuestion {
    val candidates = pool.filter { it.id != previousId }.ifEmpty { pool }
    val target = candidates.random()
    val slot = if (target.category == AlgCategory.F2L) {
        selectedF2lSlot ?: F2lSlot.entries.random()
    } else {
        F2lSlot.FRONT_RIGHT
    }

    val targetSig = target.visualSignature()
    val distractors = pool
        .asSequence()
        .filter { it.id != target.id }
        .filter { it.category == AlgCategory.F2L || it.visualSignature() != targetSig }
        .shuffled()
        .distinctBy { if (it.category == AlgCategory.F2L) it.id else it.visualSignature() }
        .take(3)
        .toList()

    val fallbackDistractors = if (distractors.size < 3) {
        (distractors + pool.filter { it.id != target.id && it !in distractors }.shuffled())
            .take(3)
    } else {
        distractors
    }

    val options = (fallbackDistractors + target).shuffled()
    return QuizQuestion(target = target, slot = slot, options = options)
}

@Composable
fun AlgQuizDialog(
    pool: List<CubeAlgorithm>,
    category: AlgCategory,
    initialSlot: F2lSlot,
    settings: TimerSettings,
    rgbPhase: Float,
    onCorrect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var slotFilter by remember(category, initialSlot) {
        mutableStateOf<F2lSlot?>(if (category == AlgCategory.F2L) initialSlot else null)
    }
    var question by remember(pool) {
        mutableStateOf(buildQuizQuestion(pool, slotFilter, previousId = null))
    }
    var chosenId by remember(question) { mutableStateOf<String?>(null) }
    var streak by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var attemptCount by remember { mutableIntStateOf(0) }

    fun advanceQuestion(nextSlotFilter: F2lSlot? = slotFilter) {
        question = buildQuizQuestion(pool, nextSlotFilter, previousId = question.target.id)
        chosenId = null
    }

    val accuracyPct = if (attemptCount == 0) 100 else ((correctCount * 100f) / attemptCount).toInt()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RgbText(
                    text = "${category.label} Quiz",
                    preset = settings.rgbPreset,
                    phase = rgbPhase,
                    style = MaterialTheme.typography.titleLarge,
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Streak: $streak",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonLime,
                    )
                    Text(
                        text = "$correctCount/$attemptCount ($accuracyPct%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (category == AlgCategory.F2L) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = slotFilter == null,
                            onClick = {
                                slotFilter = null
                                advanceQuestion(null)
                            },
                            label = { Text("All Slots") },
                        )
                        F2lSlot.entries.forEach { slot ->
                            FilterChip(
                                selected = slotFilter == slot,
                                onClick = {
                                    slotFilter = slot
                                    advanceQuestion(slot)
                                },
                                label = { Text(slot.shortLabel) },
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = NeonCyan.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = "Target Slot: ${question.slot.displayName} (${question.slot.shortLabel})",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }

                    F2lSlotCubeCanvas(
                        alg = question.target,
                        slot = question.slot,
                        modifier = Modifier
                            .size(144.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(16.dp),
                            )
                            .padding(10.dp),
                    )
                } else {
                    LastLayerCanvas(
                        alg = question.target,
                        modifier = Modifier
                            .size(136.dp)
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(16.dp),
                            )
                            .padding(10.dp),
                    )
                }

                if (chosenId != null) {
                    val isRight = chosenId == question.target.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = (if (isRight) NeonLime else NeonAmber).copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (isRight) {
                                    "Correct! ${question.target.name}"
                                } else {
                                    "Answer: ${question.target.name}"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isRight) NeonLime else NeonAmber,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = question.target.notationForSlot(question.slot),
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                color = NeonCyan,
                            )
                            Text(
                                text = "Recognize: ${question.target.recognitionCue}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                question.options.forEach { opt ->
                    val isSelected = chosenId == opt.id
                    val isCorrectOption = opt.id == question.target.id
                    val borderColor = when {
                        chosenId == null -> MaterialTheme.colorScheme.outline
                        isCorrectOption -> NeonLime
                        isSelected -> NeonRed
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    }
                    OutlinedButton(
                        onClick = {
                            if (chosenId == null) {
                                chosenId = opt.id
                                attemptCount++
                                if (opt.id == question.target.id) {
                                    streak++
                                    correctCount++
                                    onCorrect(question.target.id)
                                } else {
                                    streak = 0
                                }
                            }
                        },
                        border = BorderStroke(if (chosenId != null && (isCorrectOption || isSelected)) 2.dp else 1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_option_${opt.id}"),
                    ) {
                        Text(
                            text = opt.name,
                            textAlign = TextAlign.Center,
                            color = when {
                                chosenId != null && isCorrectOption -> NeonLime
                                chosenId != null && isSelected -> NeonRed
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }

                if (chosenId != null) {
                    Button(
                        onClick = { advanceQuestion() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quiz_next_button"),
                    ) {
                        Text("Next Case")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        },
    )
}
