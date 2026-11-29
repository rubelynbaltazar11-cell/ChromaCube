package com.example.ui.lab

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.domain.CubeAlgorithm
import com.example.domain.CubeFace
import com.example.domain.CubeSimulator
import com.example.domain.F2lSlot
import com.example.ui.theme.CubeBlue
import com.example.ui.theme.CubeFrame
import com.example.ui.theme.CubeGreen
import com.example.ui.theme.CubeOrange
import com.example.ui.theme.CubeRed
import com.example.ui.theme.CubeWhite
import com.example.ui.theme.CubeYellow
import com.example.ui.theme.NeonCyan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

internal fun cubeFaceColor(face: CubeFace): Color = when (face) {
    CubeFace.U -> CubeYellow
    CubeFace.D -> CubeWhite
    CubeFace.F -> CubeGreen
    CubeFace.R -> CubeRed
    CubeFace.B -> CubeBlue
    CubeFace.L -> CubeOrange
}

@Composable
fun LastLayerCanvas(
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

        drawRoundRect(
            color = CubeFrame,
            topLeft = Offset(pad - 2f, pad - 2f),
            size = Size(gridSize + 4f, gridSize + 4f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
        )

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
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(i) { 5 }),
                topLeft = Offset(colX, pad - stripThick - 2f),
                size = Size(cell, stripThick),
            )
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(6 + i) { 5 }),
                topLeft = Offset(colX, pad + gridSize + 2f),
                size = Size(cell, stripThick),
            )
            val rowY = pad + i * (cell + cellGap)
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(3 + i) { 5 }),
                topLeft = Offset(pad + gridSize + 2f, rowY),
                size = Size(stripThick, cell),
            )
            drawRect(
                color = sideColorFor(alg.sideColors.getOrElse(9 + i) { 5 }),
                topLeft = Offset(pad - stripThick - 2f, rowY),
                size = Size(stripThick, cell),
            )
        }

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
fun F2lSlotCubeCanvas(
    alg: CubeAlgorithm,
    slot: F2lSlot,
    modifier: Modifier = Modifier,
) {
    val state = remember(alg.id, slot) {
        CubeSimulator.simulate(3, CubeSimulator.invertNotation(alg.notationForSlot(slot)))
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.49f
        val rad = minOf(w, h) * 0.44f
        val dx = rad * 0.866f
        val dy = rad * 0.46f
        val dz = rad * 0.96f

        val topPt = Offset(cx, cy - dy * 2f)
        val leftPt = Offset(cx - dx, cy - dy)
        val centerPt = Offset(cx, cy)
        val rightPt = Offset(cx + dx, cy - dy)
        val botLeftPt = Offset(cx - dx, cy - dy + dz)
        val botCenterPt = Offset(cx, cy + dz)
        val botRightPt = Offset(cx + dx, cy - dy + dz)

        fun drawQuad(p0: Offset, p1: Offset, p2: Offset, p3: Offset, fill: Color, stroke: Color = CubeFrame) {
            val path = Path().apply {
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                close()
            }
            drawPath(path, color = fill)
            drawPath(path, color = stroke, style = Stroke(width = 1.4.dp.toPx()))
        }

        // Draw dark cube backing first
        drawQuad(topPt, rightPt, centerPt, leftPt, CubeFrame)
        drawQuad(leftPt, centerPt, botCenterPt, botLeftPt, CubeFrame)
        drawQuad(centerPt, rightPt, botRightPt, botCenterPt, CubeFrame)

        val u = state.faces.getValue(CubeFace.U)
        val (leftFace, rightFace) = when (slot) {
            F2lSlot.FRONT_RIGHT -> CubeFace.F to CubeFace.R
            F2lSlot.FRONT_LEFT -> CubeFace.L to CubeFace.F
            F2lSlot.BACK_RIGHT -> CubeFace.R to CubeFace.B
            F2lSlot.BACK_LEFT -> CubeFace.B to CubeFace.L
        }
        val leftGrid = state.faces.getValue(leftFace)
        val rightGrid = state.faces.getValue(rightFace)

        fun uSticker(r: Int, c: Int): CubeFace = when (slot) {
            F2lSlot.FRONT_RIGHT -> u[r][c]
            F2lSlot.FRONT_LEFT -> u[c][2 - r]
            F2lSlot.BACK_RIGHT -> u[2 - c][r]
            F2lSlot.BACK_LEFT -> u[2 - r][2 - c]
        }

        fun bilinear(
            a: Offset,
            b: Offset,
            c: Offset,
            d: Offset,
            uFrac: Float,
            vFrac: Float,
        ): Offset {
            val topEdge = Offset(a.x + (b.x - a.x) * uFrac, a.y + (b.y - a.y) * uFrac)
            val botEdge = Offset(d.x + (c.x - d.x) * uFrac, d.y + (c.y - d.y) * uFrac)
            return Offset(
                topEdge.x + (botEdge.x - topEdge.x) * vFrac,
                topEdge.y + (botEdge.y - topEdge.y) * vFrac,
            )
        }

        val inset = 0.08f

        // U-layer diamond (Top -> Right -> Center -> Left)
        for (r in 0..2) {
            for (c in 0..2) {
                val u0 = (c + inset) / 3f
                val u1 = (c + 1 - inset) / 3f
                val v0 = (r + inset) / 3f
                val v1 = (r + 1 - inset) / 3f
                val p0 = bilinear(topPt, rightPt, centerPt, leftPt, u0, v0)
                val p1 = bilinear(topPt, rightPt, centerPt, leftPt, u1, v0)
                val p2 = bilinear(topPt, rightPt, centerPt, leftPt, u1, v1)
                val p3 = bilinear(topPt, rightPt, centerPt, leftPt, u0, v1)
                val sticker = uSticker(r, c)
                // Keep U center + U-layer pair pieces vivid; dim neutral non-pair U stickers slightly
                val isPairPiece = sticker == CubeFace.D || sticker == leftFace || sticker == rightFace || (r == 1 && c == 1)
                val color = if (isPairPiece) cubeFaceColor(sticker) else cubeFaceColor(sticker).copy(alpha = 0.76f)
                drawQuad(p0, p1, p2, p3, color)
            }
        }

        // Left-visible face (Left -> Center -> BotCenter -> BotLeft)
        for (r in 0..2) {
            for (c in 0..2) {
                val u0 = (c + inset) / 3f
                val u1 = (c + 1 - inset) / 3f
                val v0 = (r + inset) / 3f
                val v1 = (r + 1 - inset) / 3f
                val p0 = bilinear(leftPt, centerPt, botCenterPt, botLeftPt, u0, v0)
                val p1 = bilinear(leftPt, centerPt, botCenterPt, botLeftPt, u1, v0)
                val p2 = bilinear(leftPt, centerPt, botCenterPt, botLeftPt, u1, v1)
                val p3 = bilinear(leftPt, centerPt, botCenterPt, botLeftPt, u0, v1)
                val isTargetSlotCell = (c == 2 && r >= 1)
                drawQuad(
                    p0, p1, p2, p3,
                    cubeFaceColor(leftGrid[r][c]),
                    stroke = if (isTargetSlotCell) NeonCyan else CubeFrame,
                )
            }
        }

        // Right-visible face (Center -> Right -> BotRight -> BotCenter)
        for (r in 0..2) {
            for (c in 0..2) {
                val u0 = (c + inset) / 3f
                val u1 = (c + 1 - inset) / 3f
                val v0 = (r + inset) / 3f
                val v1 = (r + 1 - inset) / 3f
                val p0 = bilinear(centerPt, rightPt, botRightPt, botCenterPt, u0, v0)
                val p1 = bilinear(centerPt, rightPt, botRightPt, botCenterPt, u1, v0)
                val p2 = bilinear(centerPt, rightPt, botRightPt, botCenterPt, u1, v1)
                val p3 = bilinear(centerPt, rightPt, botRightPt, botCenterPt, u0, v1)
                val isTargetSlotCell = (c == 0 && r >= 1)
                drawQuad(
                    p0, p1, p2, p3,
                    cubeFaceColor(rightGrid[r][c]),
                    stroke = if (isTargetSlotCell) NeonCyan else CubeFrame,
                )
            }
        }
    }
}
