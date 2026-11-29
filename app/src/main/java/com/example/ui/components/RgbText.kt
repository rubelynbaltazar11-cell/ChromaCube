package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.ui.theme.RgbPreset
import com.example.ui.theme.RgbSpeed
import java.util.Locale
import androidx.compose.ui.geometry.Offset

@Composable
fun rememberRgbPhase(speed: RgbSpeed): Float {
    val transition = rememberInfiniteTransition(label = "rgb_phase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = speed.durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rgb_offset",
    )
    return phase
}

fun buildRgbBrush(
    preset: RgbPreset,
    phase: Float,
    spanPx: Float = 650f,
): Brush {
    val shift = phase * spanPx
    return Brush.linearGradient(
        colors = preset.colors,
        start = Offset(shift, 0f),
        end = Offset(shift + spanPx, spanPx * 0.28f),
        tileMode = TileMode.Repeated,
    )
}

@Composable
fun RgbText(
    text: String,
    preset: RgbPreset,
    phase: Float,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    overrideColor: Color? = null,
    style: TextStyle = LocalTextStyle.current,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    spanPx: Float = 620f,
) {
    val resolvedStyle = when {
        overrideColor != null -> style.copy(color = overrideColor)
        enabled -> style.copy(brush = buildRgbBrush(preset, phase, spanPx))
        else -> style.copy(color = MaterialTheme.colorScheme.onBackground)
    }
    Text(
        text = text,
        modifier = modifier,
        style = resolvedStyle,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = overflow,
    )
}

fun Modifier.rgbBorder(
    preset: RgbPreset,
    phase: Float,
    shape: Shape,
    width: Dp = 1.5.dp,
    alpha: Float = 0.85f,
): Modifier {
    val colors = preset.colors.map { it.copy(alpha = alpha) }
    val shift = phase * 540f
    val brush = Brush.linearGradient(
        colors = colors,
        start = Offset(shift, 0f),
        end = Offset(shift + 540f, 320f),
        tileMode = TileMode.Repeated,
    )
    return this.border(width = width, brush = brush, shape = shape)
}

object TimeFormatter {
    fun formatMillis(
        timeMs: Long,
        threeDecimals: Boolean = false,
        penalty: SolvePenalty = SolvePenalty.NONE,
    ): String {
        if (penalty == SolvePenalty.DNF) return "DNF"
        val adjusted = if (penalty == SolvePenalty.PLUS_TWO) timeMs + 2000L else timeMs
        val formatted = formatRaw(adjusted.coerceAtLeast(0L), threeDecimals)
        return if (penalty == SolvePenalty.PLUS_TWO) "$formatted+" else formatted
    }

    fun formatRaw(timeMs: Long, threeDecimals: Boolean = false): String {
        val safe = timeMs.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val millis = (safe % 1000L).toInt()
        val fracStr = if (threeDecimals) {
            String.format(Locale.US, "%03d", millis)
        } else {
            String.format(Locale.US, "%02d", millis / 10)
        }
        return if (minutes > 0L) {
            String.format(Locale.US, "%d:%02d.%s", minutes, seconds, fracStr)
        } else {
            String.format(Locale.US, "%d.%s", seconds, fracStr)
        }
    }

    fun formatStat(stat: StatResult, threeDecimals: Boolean = false): String = when (stat) {
        is StatResult.Valid -> formatRaw(stat.timeMs, threeDecimals)
        StatResult.Dnf -> "DNF"
        StatResult.Unavailable -> "--"
    }
}
