package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.domain.CubeFace
import com.example.domain.CubeNetState
import com.example.domain.CubeSimulator
import com.example.domain.PuzzleType
import com.example.ui.theme.CubeBlue
import com.example.ui.theme.CubeFrame
import com.example.ui.theme.CubeGreen
import com.example.ui.theme.CubeOrange
import com.example.ui.theme.CubeRed
import com.example.ui.theme.CubeWhite
import com.example.ui.theme.CubeYellow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.RgbPreset
import kotlin.math.roundToInt

private fun faceColor(face: CubeFace): Color = when (face) {
    CubeFace.U -> CubeWhite
    CubeFace.D -> CubeYellow
    CubeFace.F -> CubeGreen
    CubeFace.B -> CubeBlue
    CubeFace.L -> CubeOrange
    CubeFace.R -> CubeRed
}

@Composable
fun CubeNetPreview(
    puzzleType: PuzzleType,
    scramble: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val netState = remember(puzzleType, scramble) {
        if (puzzleType.supportsNet) {
            CubeSimulator.simulate(puzzleType.gridSize, scramble)
        } else {
            null
        }
    }

    val clickableModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Box(
        modifier = clickableModifier
            .semantics { contentDescription = "Scramble preview for ${puzzleType.displayName}" },
        contentAlignment = Alignment.Center,
    ) {
        if (netState != null) {
            CubeNetCanvas(netState = netState, modifier = Modifier.fillMaxSize())
        } else {
            NonCubePuzzleBadge(puzzleType = puzzleType, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CubeNetCanvas(
    netState: CubeNetState,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val padding = 2.dp.toPx()
        val gapBetweenFaces = 3.dp.toPx()
        val availW = size.width - padding * 2 - gapBetweenFaces * 3
        val availH = size.height - padding * 2 - gapBetweenFaces * 2
        val faceSize = minOf(availW / 4f, availH / 3f)

        val totalW = faceSize * 4f + gapBetweenFaces * 3
        val totalH = faceSize * 3f + gapBetweenFaces * 2
        val originX = (size.width - totalW) / 2f
        val originY = (size.height - totalH) / 2f

        val positions = mapOf(
            CubeFace.U to Pair(1, 0),
            CubeFace.L to Pair(0, 1),
            CubeFace.F to Pair(1, 1),
            CubeFace.R to Pair(2, 1),
            CubeFace.B to Pair(3, 1),
            CubeFace.D to Pair(1, 2),
        )

        val n = netState.size
        val stickerGap = (faceSize * 0.055f).coerceAtLeast(1f)
        val cellSize = (faceSize - stickerGap * (n + 1)) / n
        val radius = (cellSize * 0.16f).coerceAtLeast(1.5f)

        positions.forEach { (face, gridPos) ->
            val fx = originX + gridPos.first * (faceSize + gapBetweenFaces)
            val fy = originY + gridPos.second * (faceSize + gapBetweenFaces)

            drawRoundRect(
                color = CubeFrame,
                topLeft = Offset(fx, fy),
                size = Size(faceSize, faceSize),
                cornerRadius = CornerRadius(radius * 1.4f, radius * 1.4f),
            )

            val stickers = netState.faces.getValue(face)
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val sx = fx + stickerGap + c * (cellSize + stickerGap)
                    val sy = fy + stickerGap + r * (cellSize + stickerGap)
                    drawRoundRect(
                        color = faceColor(stickers[r][c]),
                        topLeft = Offset(sx, sy),
                        size = Size(cellSize, cellSize),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            }
        }
    }
}

@Composable
private fun NonCubePuzzleBadge(
    puzzleType: PuzzleType,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = minOf(w, h) * 0.72f
        val cx = w / 2f
        val cy = h / 2f
        when (puzzleType) {
            PuzzleType.PYRAMINX -> {
                val path = Path().apply {
                    moveTo(cx, cy - s * 0.48f)
                    lineTo(cx + s * 0.46f, cy + s * 0.36f)
                    lineTo(cx - s * 0.46f, cy + s * 0.36f)
                    close()
                }
                drawPath(path, color = CubeGreen.copy(alpha = 0.25f))
                drawPath(path, color = NeonCyan, style = Stroke(width = 2.5.dp.toPx()))
            }
            PuzzleType.MEGAMINX -> {
                val r = s * 0.48f
                val path = Path().apply {
                    for (i in 0 until 5) {
                        val angle = Math.toRadians(-90.0 + i * 72.0)
                        val px = cx + (r * kotlin.math.cos(angle)).toFloat()
                        val py = cy + (r * kotlin.math.sin(angle)).toFloat()
                        if (i == 0) moveTo(px, py) else lineTo(px, py)
                    }
                    close()
                }
                drawPath(path, color = CubeOrange.copy(alpha = 0.22f))
                drawPath(path, color = CubeYellow, style = Stroke(width = 2.3.dp.toPx()))
            }
            PuzzleType.CLOCK -> {
                val r = s * 0.44f
                drawCircle(color = CubeBlue.copy(alpha = 0.22f), radius = r, center = Offset(cx, cy))
                drawCircle(color = NeonCyan, radius = r, center = Offset(cx, cy), style = Stroke(width = 2.2.dp.toPx()))
                drawLine(color = CubeWhite, start = Offset(cx, cy), end = Offset(cx, cy - r * 0.6f), strokeWidth = 2.dp.toPx())
                drawLine(color = CubeYellow, start = Offset(cx, cy), end = Offset(cx + r * 0.45f, cy), strokeWidth = 2.dp.toPx())
            }
            PuzzleType.SQUARE_1 -> {
                val half = s * 0.42f
                drawRoundRect(
                    color = CubeRed.copy(alpha = 0.22f),
                    topLeft = Offset(cx - half, cy - half),
                    size = Size(half * 2f, half * 2f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                )
                drawRoundRect(
                    color = NeonMagenta,
                    topLeft = Offset(cx - half, cy - half),
                    size = Size(half * 2f, half * 2f),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 2.2.dp.toPx()),
                )
                drawLine(
                    color = CubeWhite,
                    start = Offset(cx - half * 0.4f, cy - half),
                    end = Offset(cx + half * 0.4f, cy + half),
                    strokeWidth = 2.dp.toPx(),
                )
            }
            else -> {
                val path = Path().apply {
                    moveTo(cx, cy - s * 0.46f)
                    lineTo(cx + s * 0.46f, cy)
                    lineTo(cx, cy + s * 0.46f)
                    lineTo(cx - s * 0.46f, cy)
                    close()
                }
                drawPath(path, color = NeonMagenta.copy(alpha = 0.22f))
                drawPath(path, color = NeonMagenta, style = Stroke(width = 2.5.dp.toPx()))
            }
        }
    }
}

@Composable
fun ExpandedCubeNetDialog(
    puzzleType: PuzzleType,
    scramble: String,
    rgbPreset: RgbPreset,
    rgbPhase: Float,
    onDismiss: () -> Unit,
) {
    val tokens = remember(scramble) {
        scramble.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    }
    var stepCount by remember(scramble) { mutableIntStateOf(tokens.size) }
    val steppedScramble = remember(tokens, stepCount) {
        tokens.take(stepCount).joinToString(" ")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RgbText(
                    text = "${puzzleType.displayName} Scramble",
                    preset = rgbPreset,
                    phase = rgbPhase,
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = scramble,
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(14.dp))
                CubeNetPreview(
                    puzzleType = puzzleType,
                    scramble = steppedScramble,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1.35f)
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            RoundedCornerShape(16.dp),
                        )
                        .padding(12.dp),
                )

                if (puzzleType.supportsNet && tokens.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Step Move $stepCount / ${tokens.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonCyan,
                        )
                        Text(
                            text = tokens.getOrNull(stepCount - 1) ?: "Solved",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Slider(
                        value = stepCount.toFloat(),
                        onValueChange = { stepCount = it.roundToInt() },
                        valueRange = 0f..tokens.size.toFloat(),
                        steps = (tokens.size - 1).coerceAtLeast(0),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "White Top • Green Front",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium,
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}
