package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CubeSolveEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.domain.StatsCalculator
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import kotlin.math.roundToInt

private enum class SolveChartTab(val label: String) {
    TREND("Trend"),
    HISTOGRAM("Distribution"),
    PHASES("Phases"),
}

@Composable
fun SolvesGraphCard(
    solvesNewestFirst: List<CubeSolveEntity>,
    settings: TimerSettings,
    rgbPhase: Float,
    onInspectSolve: (CubeSolveEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val solvesChrono = remember(solvesNewestFirst) { solvesNewestFirst.reversed() }
    val validPoints = remember(solvesChrono) {
        solvesChrono.mapIndexedNotNull { idx, solve ->
            StatsCalculator.effectiveTimeMs(
                solve.rawTimeMs,
                SolvePenalty.fromName(solve.penalty),
            )?.let { idx to it }
        }
    }
    val hasMultiPhaseSolves = remember(solvesChrono) {
        solvesChrono.any { it.splitsMs.size > 1 }
    }
    val subStats = remember(solvesNewestFirst) {
        StatsCalculator.calculate(
            solvesNewestFirst.map { it.rawTimeMs to SolvePenalty.fromName(it.penalty) }
        )
    }

    var activeTab by remember(hasMultiPhaseSolves) {
        mutableStateOf(SolveChartTab.TREND)
    }
    if (activeTab == SolveChartTab.PHASES && !hasMultiPhaseSolves) {
        activeTab = SolveChartTab.TREND
    }

    var selectedIdx by remember(solvesChrono.size) {
        mutableIntStateOf((validPoints.lastOrNull()?.first ?: 0).coerceAtLeast(0))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .testTag("solves_graph_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Solves Graph",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SolveChartTab.entries.forEach { tab ->
                        if (tab == SolveChartTab.PHASES && !hasMultiPhaseSolves) return@forEach
                        FilterChip(
                            selected = activeTab == tab,
                            onClick = { activeTab = tab },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("solves_graph_tab_${tab.name.lowercase()}"),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            when (activeTab) {
                SolveChartTab.TREND -> {
                    val inspectedSolve = solvesChrono.getOrNull(selectedIdx)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ChartLegendDot("Single", MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                            ChartLegendDot("Ao5", NeonCyan)
                            ChartLegendDot("Ao12", NeonMagenta)
                        }
                        if (inspectedSolve != null) {
                            val timeStr = TimeFormatter.formatMillis(
                                inspectedSolve.rawTimeMs,
                                settings.threeDecimals,
                                SolvePenalty.fromName(inspectedSolve.penalty),
                            )
                            TextButton(
                                onClick = { onInspectSolve(inspectedSolve) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 6.dp,
                                    vertical = 0.dp,
                                ),
                            ) {
                                Text(
                                    text = "#${selectedIdx + 1}: $timeStr",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                                    color = NeonCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val allVals = buildList {
                        validPoints.forEach { add(it.second) }
                        subStats.ao5History.filterIsInstance<StatResult.Valid>().forEach { add(it.timeMs) }
                        subStats.ao12History.filterIsInstance<StatResult.Valid>().forEach { add(it.timeMs) }
                    }
                    val minMs = (allVals.minOrNull() ?: 0L).toFloat()
                    val maxMs = (allVals.maxOrNull() ?: 1000L).toFloat().coerceAtLeast(minMs + 400f)
                    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .pointerInput(solvesChrono.size) {
                                detectTapGestures { offset ->
                                    if (solvesChrono.size > 1) {
                                        val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        selectedIdx = (frac * (solvesChrono.size - 1)).roundToInt()
                                    }
                                }
                            },
                    ) {
                        val padTop = 8.dp.toPx()
                        val padBottom = 8.dp.toPx()
                        val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                        val count = solvesChrono.size.coerceAtLeast(2)

                        for (g in 0..3) {
                            val y = padTop + chartH * (g / 3f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }

                        fun xFor(idx: Int): Float = (idx.toFloat() / (count - 1).toFloat()) * size.width
                        fun yFor(ms: Long): Float {
                            val norm = ((ms - minMs) / (maxMs - minMs)).coerceIn(0f, 1f)
                            return padTop + chartH * (1f - norm)
                        }

                        if (validPoints.size >= 2) {
                            val rawPath = Path()
                            validPoints.forEachIndexed { i, (idx, ms) ->
                                val pt = Offset(xFor(idx), yFor(ms))
                                if (i == 0) rawPath.moveTo(pt.x, pt.y) else rawPath.lineTo(pt.x, pt.y)
                            }
                            drawPath(
                                path = rawPath,
                                color = lineColor,
                                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

                        val ao5Pts = subStats.ao5History.mapIndexedNotNull { i, s ->
                            (s as? StatResult.Valid)?.let { Offset(xFor(i), yFor(it.timeMs)) }
                        }
                        if (ao5Pts.size >= 2) {
                            val p = Path()
                            ao5Pts.forEachIndexed { i, pt ->
                                if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                            }
                            drawPath(
                                path = p,
                                color = NeonCyan,
                                style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

                        val ao12Pts = subStats.ao12History.mapIndexedNotNull { i, s ->
                            (s as? StatResult.Valid)?.let { Offset(xFor(i), yFor(it.timeMs)) }
                        }
                        if (ao12Pts.size >= 2) {
                            val p = Path()
                            ao12Pts.forEachIndexed { i, pt ->
                                if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
                            }
                            drawPath(
                                path = p,
                                color = NeonMagenta,
                                style = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

                        validPoints.minByOrNull { it.second }?.let { pb ->
                            drawCircle(
                                color = NeonAmber,
                                radius = 4.dp.toPx(),
                                center = Offset(xFor(pb.first), yFor(pb.second)),
                            )
                        }

                        val sx = xFor(selectedIdx.coerceIn(0, count - 1))
                        drawLine(
                            color = NeonLime.copy(alpha = 0.65f),
                            start = Offset(sx, 0f),
                            end = Offset(sx, size.height),
                            strokeWidth = 1.2.dp.toPx(),
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Best: ${TimeFormatter.formatRaw(minMs.toLong(), settings.threeDecimals)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Tap chart to inspect solve",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Slowest: ${TimeFormatter.formatRaw(maxMs.toLong(), settings.threeDecimals)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                SolveChartTab.HISTOGRAM -> {
                    val times = validPoints.map { it.second }
                    if (times.isEmpty()) {
                        Text(
                            text = "No valid non-DNF times in current filter.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val min = times.min()
                        val max = times.max().coerceAtLeast(min + 600L)
                        val bucketCount = 6
                        val step = ((max - min) / bucketCount).coerceAtLeast(100L)
                        val buckets = (0 until bucketCount).map { i ->
                            val lo = min + i * step
                            val hi = if (i == bucketCount - 1) max + 1 else lo + step
                            lo to times.count { it in lo until hi }
                        }
                        val maxCount = buckets.maxOf { it.second }.coerceAtLeast(1)
                        val barBrush = buildRgbBrush(settings.rgbPreset, rgbPhase, 520f)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(126.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            buckets.forEach { (lo, count) ->
                                val frac = count.toFloat() / maxCount.toFloat()
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    Text(
                                        text = count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height((78.dp * frac).coerceAtLeast(6.dp))
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .background(
                                                brush = if (count > 0) barBrush else Brush.verticalGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                        MaterialTheme.colorScheme.surfaceVariant,
                                                    )
                                                ),
                                            ),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = TimeFormatter.formatRaw(lo, false),
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                SolveChartTab.PHASES -> {
                    val splitSolves = solvesChrono.filter { it.splitsMs.size > 1 }
                    val targetCount = splitSolves.groupingBy { it.splitsMs.size }
                        .eachCount()
                        .maxByOrNull { it.value }
                        ?.key ?: 0
                    val matching = splitSolves.filter { it.splitsMs.size == targetCount }
                    if (matching.isEmpty() || targetCount <= 1) {
                        Text(
                            text = "Record 2+ multiphase solves to analyze phase averages.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val labels = phaseLabelsForCount(targetCount)
                        val averages = (0 until targetCount).map { idx ->
                            matching.map { it.splitsMs[idx] }.average().toLong()
                        }
                        val totalAvg = averages.sum().coerceAtLeast(1L)
                        val phaseColors = listOf(NeonCyan, NeonLime, NeonAmber, NeonMagenta, NeonViolet)

                        Text(
                            text = "Average Phase Breakdown (${matching.size} multiphase solves)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        ) {
                            averages.forEachIndexed { idx, avgMs ->
                                val weight = (avgMs.toFloat() / totalAvg.toFloat()).coerceAtLeast(0.03f)
                                Box(
                                    modifier = Modifier
                                        .weight(weight)
                                        .height(12.dp)
                                        .background(phaseColors[idx % phaseColors.size]),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            averages.forEachIndexed { idx, avgMs ->
                                val frac = (avgMs.toFloat() / totalAvg.toFloat()).coerceIn(0f, 1f)
                                val color = phaseColors[idx % phaseColors.size]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = labels.getOrElse(idx) { "P${idx + 1}" },
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.width(48.dp),
                                    )
                                    LinearProgressIndicator(
                                        progress = { frac },
                                        color = color,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                    Text(
                                        text = "${TimeFormatter.formatRaw(avgMs, settings.threeDecimals)} (${(frac * 100).roundToInt()}%)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                                        color = color,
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
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
