package com.example.ui.stats

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CubeSolveEntity
import com.example.data.preferences.TimerSettings
import com.example.domain.SessionStats
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.domain.StatsCalculator
import com.example.ui.components.RgbText
import com.example.ui.components.TimeFormatter
import com.example.ui.components.buildRgbBrush
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.RgbScope
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    solves: List<CubeSolveEntity>,
    stats: SessionStats,
    settings: TimerSettings,
    sessionName: String,
    rgbPhase: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val useRgb = settings.rgbScope != RgbScope.TIMER_ONLY

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        if (solves.isEmpty()) {
            Box(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.BarChart,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(48.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.empty_stats_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.empty_stats_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            return
        }

        val chronoValidPoints = remember(solves) {
            solves.reversed().mapIndexedNotNull { index, s ->
                val eff = StatsCalculator.effectiveTimeMs(
                    s.rawTimeMs,
                    SolvePenalty.fromName(s.penalty),
                )
                eff?.let { index to it }
            }
        }

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(top = 10.dp, bottom = 28.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        RgbText(
                            text = "Analytics",
                            preset = settings.rgbPreset,
                            phase = rgbPhase,
                            enabled = useRgb,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = "$sessionName • ${stats.validCount}/${stats.totalCount} clean solves",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Button(
                        onClick = {
                            val summary = buildShareSummary(sessionName, solves, stats, settings.threeDecimals)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Session Stats"))
                        },
                        modifier = Modifier.testTag("share_stats_button"),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export")
                    }
                }
            }

            // Summary Stat Cards Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatCard(
                            title = "Best Single",
                            primary = TimeFormatter.formatStat(stats.bestSingle, settings.threeDecimals),
                            subtitle = "Personal Record",
                            useRgb = true,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            title = "Session Mean",
                            primary = TimeFormatter.formatStat(stats.sessionMean, settings.threeDecimals),
                            subtitle = "${stats.validCount}/${stats.totalCount} valid",
                            useRgb = useRgb,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatCard(
                            title = "Current Ao5",
                            primary = TimeFormatter.formatStat(stats.currentAo5, settings.threeDecimals),
                            subtitle = "Best: ${TimeFormatter.formatStat(stats.bestAo5, settings.threeDecimals)}",
                            useRgb = useRgb,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            title = "Current Ao12",
                            primary = TimeFormatter.formatStat(stats.currentAo12, settings.threeDecimals),
                            subtitle = "Best: ${TimeFormatter.formatStat(stats.bestAo12, settings.threeDecimals)}",
                            useRgb = useRgb,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatCard(
                            title = "Current Ao50",
                            primary = TimeFormatter.formatStat(stats.currentAo50, settings.threeDecimals),
                            subtitle = "Best: ${TimeFormatter.formatStat(stats.bestAo50, settings.threeDecimals)}",
                            useRgb = useRgb,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            title = "Consistency (σ)",
                            primary = stats.stdDevMs?.let { "±${TimeFormatter.formatRaw(it, settings.threeDecimals)}" } ?: "--",
                            subtitle = "Ao100: ${TimeFormatter.formatStat(stats.currentAo100, settings.threeDecimals)}",
                            useRgb = useRgb,
                            settings = settings,
                            rgbPhase = rgbPhase,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Sub-X Milestone Badges
            item {
                MilestonesCard(stats = stats)
            }

            // Progression Trend Line Chart
            if (chronoValidPoints.size >= 2) {
                item {
                    ProgressionChartCard(
                        solvesChrono = solves.reversed(),
                        stats = stats,
                        settings = settings,
                        rgbPhase = rgbPhase,
                    )
                }
            }

            // Time Distribution Histogram
            if (chronoValidPoints.size >= 3) {
                item {
                    DistributionHistogramCard(
                        validTimesMs = chronoValidPoints.map { it.second },
                        settings = settings,
                        rgbPhase = rgbPhase,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCard(
    title: String,
    primary: String,
    subtitle: String,
    useRgb: Boolean,
    settings: TimerSettings,
    rgbPhase: Float,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outline,
            RoundedCornerShape(18.dp),
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            RgbText(
                text = primary,
                preset = settings.rgbPreset,
                phase = rgbPhase,
                enabled = useRgb && primary != "--",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFamily,
                ),
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ProgressionChartCard(
    solvesChrono: List<CubeSolveEntity>,
    stats: SessionStats,
    settings: TimerSettings,
    rgbPhase: Float,
) {
    val validPoints = remember(solvesChrono) {
        solvesChrono.mapIndexedNotNull { i, s ->
            StatsCalculator.effectiveTimeMs(s.rawTimeMs, SolvePenalty.fromName(s.penalty))?.let { i to it }
        }
    }
    var selectedIdx by remember(solvesChrono.size) {
        mutableIntStateOf(validPoints.lastOrNull()?.first ?: 0)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Solve Progression",
                    style = MaterialTheme.typography.titleMedium,
                )
                val inspectedSolve = solvesChrono.getOrNull(selectedIdx)
                if (inspectedSolve != null) {
                    val str = TimeFormatter.formatMillis(
                        inspectedSolve.rawTimeMs,
                        settings.threeDecimals,
                        SolvePenalty.fromName(inspectedSolve.penalty),
                    )
                    Text(
                        text = "#${selectedIdx + 1}: $str",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                        color = NeonCyan,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendChip("Single", MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f))
                LegendChip("Ao5", NeonCyan)
                LegendChip("Ao12", NeonMagenta)
            }

            Spacer(Modifier.height(12.dp))

            val allVals = buildList {
                validPoints.forEach { add(it.second) }
                stats.ao5History.filterIsInstance<StatResult.Valid>().forEach { add(it.timeMs) }
                stats.ao12History.filterIsInstance<StatResult.Valid>().forEach { add(it.timeMs) }
            }
            val minMs = (allVals.minOrNull() ?: 0L).toFloat()
            val maxMs = (allVals.maxOrNull() ?: 1000L).toFloat().coerceAtLeast(minMs + 500f)
            val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
            val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .pointerInput(solvesChrono.size) {
                        detectTapGestures { offset ->
                            if (solvesChrono.size > 1) {
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                selectedIdx = (frac * (solvesChrono.size - 1)).roundToInt()
                            }
                        }
                    },
            ) {
                val padTop = 10.dp.toPx()
                val padBottom = 10.dp.toPx()
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val count = solvesChrono.size.coerceAtLeast(2)

                // Horizontal gridlines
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

                // Raw solve path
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

                // Ao5 path
                val ao5Pts = stats.ao5History.mapIndexedNotNull { i, s ->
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
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                // Ao12 path
                val ao12Pts = stats.ao12History.mapIndexedNotNull { i, s ->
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
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                // Highlight PB point
                val bestPoint = validPoints.minByOrNull { it.second }
                if (bestPoint != null) {
                    drawCircle(
                        color = NeonAmber,
                        radius = 4.5.dp.toPx(),
                        center = Offset(xFor(bestPoint.first), yFor(bestPoint.second)),
                    )
                }

                // Scrub line
                val sx = xFor(selectedIdx.coerceIn(0, count - 1))
                drawLine(
                    color = NeonLime.copy(alpha = 0.65f),
                    start = Offset(sx, 0f),
                    end = Offset(sx, size.height),
                    strokeWidth = 1.2.dp.toPx(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Fastest: ${TimeFormatter.formatRaw(minMs.toLong(), settings.threeDecimals)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Peak: ${TimeFormatter.formatRaw(maxMs.toLong(), settings.threeDecimals)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LegendChip(label: String, color: Color) {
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

@Composable
private fun DistributionHistogramCard(
    validTimesMs: List<Long>,
    settings: TimerSettings,
    rgbPhase: Float,
) {
    val buckets = remember(validTimesMs) {
        val min = validTimesMs.min()
        val max = validTimesMs.max().coerceAtLeast(min + 600L)
        val bucketCount = 6
        val step = ((max - min) / bucketCount).coerceAtLeast(100L)
        (0 until bucketCount).map { i ->
            val lo = min + i * step
            val hi = if (i == bucketCount - 1) max + 1 else lo + step
            val count = validTimesMs.count { it in lo until hi }
            Triple(lo, hi, count)
        }
    }
    val maxCount = buckets.maxOf { it.third }.coerceAtLeast(1)
    val barBrush = buildRgbBrush(settings.rgbPreset, rgbPhase, 520f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Time Distribution",
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                buckets.forEach { (lo, _, count) ->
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
                                .height((86.dp * frac).coerceAtLeast(6.dp))
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                .background(
                                    brush = if (count > 0) barBrush else Brush.verticalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.surfaceVariant,
                                        )
                                    )
                                ),
                        )
                        Spacer(Modifier.height(5.dp))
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
}

@Composable
private fun MilestonesCard(stats: SessionStats) {
    val bestSingleMs = (stats.bestSingle as? StatResult.Valid)?.timeMs
    val bestAo5Ms = (stats.bestAo5 as? StatResult.Valid)?.timeMs
    val thresholds = listOf(
        30_000L to "Sub-30",
        20_000L to "Sub-20",
        15_000L to "Sub-15",
        12_000L to "Sub-12",
        10_000L to "Sub-10",
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Speed Milestones",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = "Ao5 & Single",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                thresholds.forEach { (limitMs, label) ->
                    val ao5Hit = bestAo5Ms != null && bestAo5Ms < limitMs
                    val singleHit = bestSingleMs != null && bestSingleMs < limitMs
                    val tint = when {
                        ao5Hit -> NeonLime
                        singleHit -> NeonCyan
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = tint.copy(alpha = if (ao5Hit || singleHit) 0.16f else 0.06f),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, tint.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tint,
                            )
                            Text(
                                text = when {
                                    ao5Hit -> "Ao5"
                                    singleHit -> "1×"
                                    else -> "--"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = tint,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun buildShareSummary(
    sessionName: String,
    solves: List<CubeSolveEntity>,
    stats: SessionStats,
    threeDecimals: Boolean,
): String = buildString {
    appendLine("ChromaCube Session: $sessionName")
    appendLine("Solves: ${stats.validCount}/${stats.totalCount}")
    appendLine("Best Single: ${TimeFormatter.formatStat(stats.bestSingle, threeDecimals)}")
    appendLine("Current Ao5: ${TimeFormatter.formatStat(stats.currentAo5, threeDecimals)} (Best: ${TimeFormatter.formatStat(stats.bestAo5, threeDecimals)})")
    appendLine("Current Ao12: ${TimeFormatter.formatStat(stats.currentAo12, threeDecimals)} (Best: ${TimeFormatter.formatStat(stats.bestAo12, threeDecimals)})")
    appendLine("Session Mean: ${TimeFormatter.formatStat(stats.sessionMean, threeDecimals)}")
    stats.stdDevMs?.let {
        appendLine("Consistency (σ): ±${TimeFormatter.formatRaw(it, threeDecimals)}")
    }
    appendLine()
    appendLine("Recent Solves:")
    solves.take(12).forEachIndexed { idx, s ->
        val t = TimeFormatter.formatMillis(s.rawTimeMs, threeDecimals, SolvePenalty.fromName(s.penalty))
        appendLine("${idx + 1}. $t   ${s.scramble}")
    }
}
