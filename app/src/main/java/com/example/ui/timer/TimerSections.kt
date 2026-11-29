package com.example.ui.timer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CubeSessionEntity
import com.example.data.local.CubeSolveEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.PuzzleType
import com.example.domain.SessionStats
import com.example.domain.SolvePenalty
import com.example.domain.StatsCalculator
import com.example.ui.TimerPhase
import com.example.ui.TimerUiState
import com.example.ui.components.CubeNetPreview
import com.example.ui.components.RgbText
import com.example.ui.components.TimeFormatter
import com.example.ui.components.rgbBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RgbScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

@Composable
internal fun TimerHeaderRow(
    activeSession: CubeSessionEntity?,
    activePuzzle: PuzzleType,
    settings: TimerSettings,
    rgbPhase: Float,
    onOpenSessionPicker: () -> Unit,
    onCycleRgb: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(50))
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline,
                    RoundedCornerShape(50),
                )
                .clickable(onClick = onOpenSessionPicker)
                .testTag("session_selector_button"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "Puzzle & Session",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                RgbText(
                    text = activeSession?.name ?: "Main 3x3",
                    preset = settings.rgbPreset,
                    phase = rgbPhase,
                    enabled = settings.rgbScope == RgbScope.FULL_NEON,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = activePuzzle.shortName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = "Switch session or event",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .rgbBorder(
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        shape = RoundedCornerShape(50),
                        width = 1.2.dp,
                    )
                    .clickable(onClick = onCycleRgb)
                    .testTag("quick_rgb_cycle_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Cycle RGB theme",
                        tint = settings.rgbPreset.colors.first(),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    RgbText(
                        text = "RGB",
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("open_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "RGB & Timer Settings",
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
internal fun ScrambleDisplayCard(
    context: Context,
    rawScramble: String,
    formattedScramble: String,
    activePuzzle: PuzzleType,
    isWca3x3Valid: Boolean,
    settings: TimerSettings,
    compactMode: Boolean,
    onExpandNet: () -> Unit,
    onToggleShowNet: (Boolean) -> Unit,
    onOpenCustomScramble: () -> Unit,
    onNewScramble: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(20.dp),
            ),
    ) {
        Column(modifier = Modifier.padding(if (compactMode) 10.dp else 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formattedScramble,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = when {
                            compactMode -> 13.sp
                            activePuzzle.scrambleLength > 25 -> 13.sp
                            else -> 15.sp
                        },
                        lineHeight = if (compactMode) 19.sp else 22.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Scramble", rawScramble))
                            onShowMessage("Scramble copied")
                        }
                        .padding(4.dp)
                        .testTag("main_scramble_text"),
                )

                if (settings.showCubeNet) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CubeNetPreview(
                        puzzleType = activePuzzle,
                        scramble = rawScramble,
                        onClick = onExpandNet,
                        modifier = Modifier
                            .size(
                                width = if (compactMode) 76.dp else 96.dp,
                                height = if (compactMode) 58.dp else 72.dp,
                            )
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                RoundedCornerShape(12.dp),
                            )
                            .padding(5.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isWca3x3Valid) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NeonCyan.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = "WCA 3x3",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (settings.inspectionEnabled) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Text(
                                text = "15s",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                    if (settings.multiPhaseCount > 1) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = "${settings.multiPhaseCount}P",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onToggleShowNet(!settings.showCubeNet) },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = if (settings.showCubeNet) {
                                Icons.Default.Visibility
                            } else {
                                Icons.Default.VisibilityOff
                            },
                            contentDescription = "Toggle 2D cube net",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Scramble", rawScramble))
                            onShowMessage("Scramble copied")
                        },
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy scramble",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onOpenCustomScramble,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Custom scramble",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onNewScramble,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("refresh_scramble_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "New scramble",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TimerTouchArena(
    timerState: TimerUiState,
    settings: TimerSettings,
    rgbPhase: Float,
    timerFontSize: TextUnit,
    ghostTargetMs: Long?,
    isZen: Boolean,
    onPadPressDown: () -> Unit,
    onPadRelease: () -> Unit,
    onCancelInspection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val holdArcProgress by animateFloatAsState(
        targetValue = timerState.holdProgress,
        animationSpec = tween(40),
        label = "hold_arc",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPadPressDown()
                    waitForUpOrCancellation()
                    onPadRelease()
                }
            }
            .testTag("timer_touch_arena"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = minOf(size.width, size.height) * 0.42f
            val rgbCount = settings.rgbPreset.colors.size.coerceAtLeast(1)
            val colorIdx = ((rgbPhase * rgbCount).toInt()).coerceIn(0, rgbCount - 1)
            val activeAura = settings.rgbPreset.colors[colorIdx]

            when (timerState.phase) {
                TimerPhase.HOLDING -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(NeonAmber.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 1.15f,
                        ),
                        radius = radius * 1.15f,
                        center = Offset(cx, cy),
                    )
                    drawArc(
                        color = NeonAmber,
                        startAngle = -90f,
                        sweepAngle = 360f * holdArcProgress,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(cx - radius * 0.72f, cy - radius * 0.72f),
                        size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 1.44f),
                    )
                }
                TimerPhase.READY -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(NeonLime.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 1.25f,
                        ),
                        radius = radius * 1.25f,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = NeonLime.copy(alpha = 0.75f),
                        radius = radius * 0.72f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
                TimerPhase.INSPECTION -> {
                    val remMs = timerState.inspectionRemainingMs.coerceAtLeast(0L)
                    val frac = (remMs / 15_000f).coerceIn(0f, 1f)
                    val ringColor = when {
                        remMs <= 3_000L -> NeonRed
                        remMs <= 7_000L -> NeonAmber
                        else -> NeonCyan
                    }
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ringColor.copy(alpha = 0.20f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 1.2f,
                        ),
                        radius = radius * 1.2f,
                        center = Offset(cx, cy),
                    )
                    drawCircle(
                        color = ringColor.copy(alpha = 0.20f),
                        radius = radius * 0.72f,
                        center = Offset(cx, cy),
                        style = Stroke(width = 4.dp.toPx()),
                    )
                    drawArc(
                        color = ringColor,
                        startAngle = -90f,
                        sweepAngle = 360f * frac,
                        useCenter = false,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(cx - radius * 0.72f, cy - radius * 0.72f),
                        size = androidx.compose.ui.geometry.Size(radius * 1.44f, radius * 1.44f),
                    )
                }
                TimerPhase.RUNNING -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(activeAura.copy(alpha = 0.16f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 1.3f,
                        ),
                        radius = radius * 1.3f,
                        center = Offset(cx, cy),
                    )
                }
                else -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(activeAura.copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = radius * 1.15f,
                        ),
                        radius = radius * 1.15f,
                        center = Offset(cx, cy),
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            AnimatedVisibility(
                visible = timerState.pbBanner != null && !isZen,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .rgbBorder(settings.rgbPreset, rgbPhase, RoundedCornerShape(50), width = 1.5.dp),
                ) {
                    RgbText(
                        text = timerState.pbBanner ?: "",
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            when (timerState.phase) {
                TimerPhase.INSPECTION -> {
                    val remMs = timerState.inspectionRemainingMs
                    val displayStr = if (remMs > 0L) {
                        ceil(remMs / 1000.0).toInt().toString()
                    } else {
                        "+2"
                    }
                    val inspectColor = when {
                        remMs <= 3_000L -> NeonRed
                        remMs <= 7_000L -> NeonAmber
                        else -> null
                    }
                    RgbText(
                        text = displayStr,
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        overrideColor = inspectColor,
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = timerFontSize),
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "HOLD TO READY • RELEASE TO START",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    TextButton(onClick = onCancelInspection) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel inspection",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Cancel Inspection")
                    }
                }
                else -> {
                    val formattedTime = when (timerState.phase) {
                        TimerPhase.IDLE, TimerPhase.HOLDING, TimerPhase.READY ->
                            TimeFormatter.formatRaw(0L, settings.threeDecimals)
                        TimerPhase.RUNNING ->
                            TimeFormatter.formatRaw(timerState.displayTimeMs, settings.threeDecimals)
                        TimerPhase.STOPPED ->
                            TimeFormatter.formatMillis(
                                timerState.displayTimeMs,
                                settings.threeDecimals,
                                timerState.lastSolvePenalty,
                            )
                    }

                    val overrideDigitColor = when (timerState.phase) {
                        TimerPhase.HOLDING -> NeonAmber
                        TimerPhase.READY -> NeonLime
                        else -> null
                    }

                    RgbText(
                        text = formattedTime,
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        overrideColor = overrideDigitColor,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = timerFontSize,
                            fontFamily = JetBrainsMonoFamily,
                        ),
                        textAlign = TextAlign.Center,
                        spanPx = 760f,
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    if (timerState.phase == TimerPhase.RUNNING && settings.showGhostPace && ghostTargetMs != null && ghostTargetMs > 0L) {
                        val paceFrac = (timerState.displayTimeMs.toFloat() / ghostTargetMs.toFloat())
                            .coerceIn(0f, 1f)
                        val ahead = timerState.displayTimeMs <= ghostTargetMs
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.widthIn(max = 220.dp),
                        ) {
                            LinearProgressIndicator(
                                progress = { paceFrac },
                                color = if (ahead) NeonLime else NeonAmber,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (ahead) {
                                    "Target ${TimeFormatter.formatRaw(ghostTargetMs, false)}"
                                } else {
                                    "+${TimeFormatter.formatRaw(timerState.displayTimeMs - ghostTargetMs, false)} vs target"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ahead) NeonLime else NeonAmber,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    if (timerState.phase == TimerPhase.RUNNING && settings.multiPhaseCount > 1) {
                        val phaseNames = if (settings.multiPhaseCount == 4) {
                            listOf("Cross", "F2L", "OLL", "PLL")
                        } else {
                            listOf("Phase 1", "Phase 2")
                        }
                        val currentIdx = timerState.currentSplitsMs.size
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            phaseNames.forEachIndexed { idx, label ->
                                val recorded = timerState.currentSplitsMs.getOrNull(idx)
                                val isCurrent = idx == currentIdx
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    },
                                ) {
                                    Text(
                                        text = if (recorded != null) {
                                            "$label ${TimeFormatter.formatRaw(recorded, false)}"
                                        } else {
                                            label
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    } else {
                        val hintText = when (timerState.phase) {
                            TimerPhase.IDLE, TimerPhase.STOPPED ->
                                if (settings.inspectionEnabled) {
                                    "Tap to start 15s WCA inspection"
                                } else {
                                    "Hold anywhere to ready"
                                }
                            TimerPhase.HOLDING -> "Keep holding..."
                            TimerPhase.READY -> "Release to start!"
                            TimerPhase.RUNNING -> "Tap anywhere to stop"
                            TimerPhase.INSPECTION -> ""
                        }
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when (timerState.phase) {
                                TimerPhase.READY -> NeonLime
                                TimerPhase.HOLDING -> NeonAmber
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }

                    if (timerState.phase == TimerPhase.STOPPED && timerState.lastSolveSplitsMs.size > 1) {
                        Spacer(modifier = Modifier.height(10.dp))
                        val labels = if (timerState.lastSolveSplitsMs.size == 4) {
                            listOf("Cross", "F2L", "OLL", "PLL")
                        } else {
                            timerState.lastSolveSplitsMs.indices.map { "P${it + 1}" }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            timerState.lastSolveSplitsMs.forEachIndexed { i, split ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "${labels.getOrElse(i) { "P${i + 1}" }} ${TimeFormatter.formatRaw(split, false)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PostSolveActionsRow(
    lastSolvePenalty: SolvePenalty,
    onTogglePenalty: (SolvePenalty) -> Unit,
    onOpenNoteDialog: () -> Unit,
    onDeleteLastSolve: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilterChip(
            selected = lastSolvePenalty == SolvePenalty.PLUS_TWO,
            onClick = { onTogglePenalty(SolvePenalty.PLUS_TWO) },
            label = { Text("+2", fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("penalty_plus_two_button"),
        )
        FilterChip(
            selected = lastSolvePenalty == SolvePenalty.DNF,
            onClick = { onTogglePenalty(SolvePenalty.DNF) },
            label = { Text("DNF", fontWeight = FontWeight.Bold) },
            modifier = Modifier.testTag("penalty_dnf_button"),
        )
        IconButton(
            onClick = onOpenNoteDialog,
            modifier = Modifier.testTag("last_solve_note_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                contentDescription = "Add solve note",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(
            onClick = onDeleteLastSolve,
            modifier = Modifier.testTag("delete_last_solve_button"),
        ) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Delete last solve",
                tint = NeonRed,
            )
        }
    }
}

@Composable
internal fun HudStatsBar(
    stats: SessionStats,
    settings: TimerSettings,
    rgbPhase: Float,
) {
    val useRgbStats = settings.rgbScope != RgbScope.TIMER_ONLY
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(18.dp),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            HudStatPill(
                label = "BEST",
                value = TimeFormatter.formatStat(stats.bestSingle, settings.threeDecimals),
                useRgb = useRgbStats,
                settings = settings,
                rgbPhase = rgbPhase,
            )
            HudStatPill(
                label = "Ao5",
                value = TimeFormatter.formatStat(stats.currentAo5, settings.threeDecimals),
                useRgb = useRgbStats,
                settings = settings,
                rgbPhase = rgbPhase,
            )
            HudStatPill(
                label = "Ao12",
                value = TimeFormatter.formatStat(stats.currentAo12, settings.threeDecimals),
                useRgb = useRgbStats,
                settings = settings,
                rgbPhase = rgbPhase,
            )
            HudStatPill(
                label = "MEAN (${stats.totalCount})",
                value = TimeFormatter.formatStat(stats.sessionMean, settings.threeDecimals),
                useRgb = useRgbStats,
                settings = settings,
                rgbPhase = rgbPhase,
            )
        }
    }
}

@Composable
internal fun InlineHistoryListCard(
    solves: List<CubeSolveEntity>,
    bestSingleMs: Long?,
    settings: TimerSettings,
    onSelectSolve: (CubeSolveEntity) -> Unit,
    onDeleteSolve: (String) -> Unit,
    onOpenHistoryTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(18.dp),
            )
            .testTag("timer_history_list"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "History (${solves.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
                TextButton(
                    onClick = onOpenHistoryTab,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 8.dp,
                        vertical = 0.dp,
                    ),
                    modifier = Modifier.testTag("view_all_history_button"),
                ) {
                    Text("All Solves", style = MaterialTheme.typography.labelSmall)
                }
            }

            if (solves.isEmpty()) {
                Text(
                    text = "Complete a solve to start recording your history.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                val formatter = SimpleDateFormat("HH:mm", Locale.getDefault())
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 126.dp),
                ) {
                    itemsIndexed(solves.take(25), key = { _, item -> item.id }) { idx, solve ->
                        val penalty = SolvePenalty.fromName(solve.penalty)
                        val eff = StatsCalculator.effectiveTimeMs(solve.rawTimeMs, penalty)
                        val isPb = eff != null && bestSingleMs != null && eff == bestSingleMs
                        val solveNum = solves.size - idx
                        val timeText = TimeFormatter.formatMillis(
                            solve.rawTimeMs,
                            settings.threeDecimals,
                            penalty,
                        )
                        val timeStr = formatter.format(Date(solve.createdAtMs))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectSolve(solve) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "#$solveNum",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(34.dp),
                                )
                                Text(
                                    text = timeText,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = when (penalty) {
                                        SolvePenalty.DNF -> NeonRed
                                        SolvePenalty.PLUS_TWO -> NeonAmber
                                        else -> if (isPb) NeonLime else MaterialTheme.colorScheme.onSurface
                                    },
                                )
                                if (isPb) {
                                    Spacer(Modifier.width(5.dp))
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = "Personal Best",
                                        tint = NeonAmber,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = solve.note.ifBlank { solve.scramble },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = timeStr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                IconButton(
                                    onClick = { onDeleteSolve(solve.id) },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete solve #$solveNum",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                        if (idx < minOf(solves.size, 25) - 1) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudStatPill(
    label: String,
    value: String,
    useRgb: Boolean,
    settings: TimerSettings,
    rgbPhase: Float,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(2.dp))
        RgbText(
            text = value,
            preset = settings.rgbPreset,
            phase = rgbPhase,
            enabled = useRgb && value != "--",
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
            ),
        )
    }
}
