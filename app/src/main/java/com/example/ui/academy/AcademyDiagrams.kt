package com.example.ui.academy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preferences.TimerSettings
import com.example.domain.AcademyDiagramKind
import com.example.domain.AcademyStep
import com.example.domain.CubeFace
import com.example.domain.CubeNetState
import com.example.domain.CubeSimulator
import com.example.ui.components.Interactive3DCubeCanvas
import com.example.ui.components.rgbBorder
import com.example.ui.theme.CubeBlue
import com.example.ui.theme.CubeGreen
import com.example.ui.theme.CubeOrange
import com.example.ui.theme.CubeRed
import com.example.ui.theme.CubeWhite
import com.example.ui.theme.CubeYellow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonMagenta
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val StickerGray = Color(0xFF4B5563)
private val StickerPurple = Color(0xFF9B59B6)

private fun faceColor(face: CubeFace): Color = when (face) {
    CubeFace.U -> CubeWhite
    CubeFace.D -> CubeYellow
    CubeFace.F -> CubeGreen
    CubeFace.B -> CubeBlue
    CubeFace.L -> CubeOrange
    CubeFace.R -> CubeRed
}

@Composable
internal fun AcademyStepDiagram(
    step: AcademyStep,
    settings: TimerSettings,
    rgbPhase: Float,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        modifier = modifier
            .fillMaxWidth()
            .rgbBorder(settings.rgbPreset, rgbPhase, RoundedCornerShape(18.dp), 1.2.dp),
    ) {
        when (step.diagramKind) {
            AcademyDiagramKind.CUBE_3D_DEMO -> Lesson3DCubeDiagram(step)
            AcademyDiagramKind.CUBE_2D_NXN -> LessonNxN2DFaceDiagram(step)
            AcademyDiagramKind.PYRAMINX -> LessonPyraminxDiagram(step.visualVariant)
            AcademyDiagramKind.MEGAMINX -> LessonMegaminxDiagram(step.visualVariant)
            AcademyDiagramKind.SKEWB -> LessonSkewbDiagram(step.visualVariant)
            AcademyDiagramKind.SQUARE1 -> LessonSquare1Diagram(step.visualVariant)
        }
    }
}

@Composable
private fun Lesson3DCubeDiagram(step: AcademyStep) {
    val moves = remember(step.id) { CubeSimulator.expandNotation(step.demoSolve) }
    val baseNet = remember(step.id) {
        if (step.demoSetup.isBlank()) CubeSimulator.simulate(3, "")
        else CubeSimulator.simulate(3, step.demoSetup)
    }
    var stepIndex by remember(step.id) { mutableIntStateOf(0) }
    var isPlaying by remember(step.id) { mutableStateOf(false) }
    var activeMove by remember(step.id) { mutableStateOf<String?>(null) }
    var activeFrac by remember(step.id) { mutableFloatStateOf(0f) }
    var yawDeg by remember(step.id) { mutableFloatStateOf(-34f) }
    var pitchDeg by remember(step.id) { mutableFloatStateOf(25f) }

    LaunchedEffect(isPlaying, step.id) {
        if (!isPlaying) return@LaunchedEffect
        while (isPlaying && stepIndex < moves.size) {
            val mv = moves[stepIndex]
            activeMove = mv
            val steps = 14
            for (i in 1..steps) {
                if (!isPlaying) break
                activeFrac = i / steps.toFloat()
                delay(24L)
            }
            activeMove = null
            activeFrac = 0f
            stepIndex += 1
            delay(160L)
        }
        isPlaying = false
    }

    val appliedNet = remember(step.id, stepIndex) {
        val partial = moves.take(stepIndex.coerceIn(0, moves.size)).joinToString(" ")
        if (partial.isEmpty()) baseNet else CubeSimulator.simulateFrom(baseNet, partial)
    }

    Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF090C12)),
            contentAlignment = Alignment.Center,
        ) {
            Interactive3DCubeCanvas(
                netState = appliedNet,
                activeMoveToken = activeMove,
                activeMoveProgress = activeFrac,
                yawDeg = yawDeg,
                pitchDeg = pitchDeg,
                onOrbitDrag = { dx, dy ->
                    yawDeg = (yawDeg + dx * 0.45f) % 360f
                    pitchDeg = (pitchDeg + dy * 0.35f).coerceIn(-75f, 75f)
                },
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = "Interactive 3D • ${stepIndex}/${moves.size}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFamily),
                    color = NeonCyan,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
            if (activeMove != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NeonCyan.copy(alpha = 0.22f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = activeMove!!,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    isPlaying = false
                    activeMove = null
                    stepIndex = 0
                },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(Icons.Default.Replay, contentDescription = "Reset 3D demo")
            }
            IconButton(
                onClick = {
                    isPlaying = false
                    activeMove = null
                    if (stepIndex > 0) stepIndex -= 1
                },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous move")
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NeonCyan,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (stepIndex >= moves.size) stepIndex = 0
                        isPlaying = !isPlaying
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause 3D demo" else "Play 3D demo",
                        tint = Color.Black,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isPlaying) "Pause" else if (stepIndex >= moves.size) "Replay" else "Play 3D",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            IconButton(
                onClick = {
                    isPlaying = false
                    activeMove = null
                    if (stepIndex < moves.size) stepIndex += 1
                },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next move")
            }
        }
    }
}

@Composable
private fun LessonNxN2DFaceDiagram(step: AcademyStep) {
    var showSolved by remember(step.id) { mutableStateOf(false) }
    val net: CubeNetState = remember(step.id, showSolved) {
        val setup = CubeSimulator.simulate(step.nxnSize, step.demoSetup)
        if (showSolved && step.demoSolve.isNotBlank()) {
            CubeSimulator.simulateFrom(setup, step.demoSolve)
        } else {
            setup
        }
    }

    Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${step.nxnSize}x${step.nxnSize} Multi-Face Diagram (U / F / R)",
                style = MaterialTheme.typography.labelSmall,
                color = NeonCyan,
                fontWeight = FontWeight.Bold,
            )
            FilterChip(
                selected = showSolved,
                onClick = { showSolved = !showSolved },
                label = { Text(if (showSolved) "After Alg" else "Before Alg", style = MaterialTheme.typography.labelSmall) },
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniFaceGrid("Top (U)", net.faces.getValue(CubeFace.U), Modifier.size(86.dp))
            MiniFaceGrid("Front (F)", net.faces.getValue(CubeFace.F), Modifier.size(86.dp))
            MiniFaceGrid("Right (R)", net.faces.getValue(CubeFace.R), Modifier.size(86.dp))
        }
    }
}

@Composable
private fun MiniFaceGrid(
    label: String,
    grid: Array<Array<CubeFace>>,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A0D14))
                .padding(5.dp),
        ) {
            val n = grid.size.coerceAtLeast(2)
            val gap = 2.dp.toPx()
            val cell = (minOf(size.width, size.height) - gap * (n - 1)) / n
            val corner = (cell * 0.16f).coerceAtLeast(2f)
            for (r in 0 until n) {
                for (c in 0 until n) {
                    val x = c * (cell + gap)
                    val y = r * (cell + gap)
                    drawRoundRect(
                        color = faceColor(grid[r][c]),
                        topLeft = Offset(x, y),
                        size = Size(cell, cell),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LessonPyraminxDiagram(variant: String) {
    Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Pyraminx Face Diagram (Front Triangle)",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0D14)),
        ) {
            val h = size.height * 0.80f
            val baseHalf = h * 0.56f
            val cx = size.width / 2f
            val topY = size.height * 0.10f

            // Triangle row helper: 9 sub-triangles on front face (row 0 = tip, row 1 = 3, row 2 = 5)
            fun tri(p1: Offset, p2: Offset, p3: Offset, color: Color) {
                val path = Path().apply {
                    moveTo(p1.x, p1.y)
                    lineTo(p2.x, p2.y)
                    lineTo(p3.x, p3.y)
                    close()
                }
                drawPath(path, color)
                drawPath(path, Color(0xFF10131C), style = Stroke(width = 2.dp.toPx()))
            }

            fun pt(row: Int, fracX: Float): Offset {
                val y = topY + (row / 3f) * h
                val halfW = (row / 3f) * baseHalf
                return Offset(cx - halfW + fracX * (halfW * 2f), y)
            }

            val topTipColor = when (variant) {
                "tips_centers" -> NeonMagenta
                else -> CubeGreen
            }
            val centerColors = when (variant) {
                "tips_centers" -> listOf(CubeGreen, CubeGreen, CubeGreen)
                else -> listOf(CubeGreen, CubeGreen, CubeGreen)
            }
            val topEdgeColors = when (variant) {
                "two_flip" -> listOf(CubeRed, CubeBlue)
                "cycle_l3e" -> listOf(NeonCyan, NeonLime)
                else -> listOf(CubeGreen, CubeGreen)
            }
            val bottomEdgeColor = when (variant) {
                "first_layer" -> CubeYellow
                else -> CubeGreen
            }

            // Row 0 -> 1: 1 upright tip
            tri(pt(0, 0f), pt(1, 0f), pt(1, 1f), topTipColor)

            // Row 1 -> 2: up, down (center), up
            tri(pt(1, 0f), pt(2, 0f), pt(2, 0.5f), topEdgeColors[0])
            tri(pt(1, 0f), pt(1, 1f), pt(2, 0.5f), centerColors[0])
            tri(pt(1, 1f), pt(2, 0.5f), pt(2, 1f), topEdgeColors[1])

            // Row 2 -> 3: up (L tip), down (L center), up (bottom mid edge), down (R center), up (R tip)
            tri(pt(2, 0f), pt(3, 0f), pt(3, 1f / 3f), CubeGreen)
            tri(pt(2, 0f), pt(2, 0.5f), pt(3, 1f / 3f), centerColors[1])
            tri(pt(2, 0.5f), pt(3, 1f / 3f), pt(3, 2f / 3f), bottomEdgeColor)
            tri(pt(2, 0.5f), pt(2, 1f), pt(3, 2f / 3f), centerColors[2])
            tri(pt(2, 1f), pt(3, 2f / 3f), pt(3, 1f), CubeGreen)

            // Highlight arc for L3E cycle or 2-flip
            if (variant == "cycle_l3e" || variant == "two_flip") {
                drawArc(
                    color = NeonCyan,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - 56.dp.toPx(), topY + h * 0.25f),
                    size = Size(112.dp.toPx(), 42.dp.toPx()),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (variant) {
                "tips_centers" -> "Purple/Green tips align to 3 middle center diamonds"
                "first_layer" -> "Yellow bottom strip slots into place via L' U L / R U' R'"
                "cycle_l3e" -> "Sledgehammer cycles top-front & back edges around U peak"
                else -> "Hold 1 solved edge in Back; flip the 2 highlighted front edges"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LessonMegaminxDiagram(variant: String) {
    Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Megaminx Pentagon Face Diagram (11 Stickers)",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0D14)),
        ) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val outerR = minOf(size.width, size.height) * 0.42f
            val midR = outerR * 0.62f
            val centerR = outerR * 0.34f

            fun pentPoint(r: Float, i: Int, offsetDeg: Float = -90f): Offset {
                val rad = (offsetDeg + i * 72f) * (PI / 180.0)
                return Offset(cx + (r * cos(rad)).toFloat(), cy + (r * sin(rad)).toFloat())
            }

            fun poly(points: List<Offset>, color: Color) {
                val p = Path().apply {
                    moveTo(points[0].x, points[0].y)
                    for (k in 1 until points.size) lineTo(points[k].x, points[k].y)
                    close()
                }
                drawPath(p, color)
                drawPath(p, Color(0xFF0E111A), style = Stroke(width = 2.dp.toPx()))
            }

            val ringColors = listOf(CubeBlue, CubeRed, CubeGreen, StickerPurple, CubeYellow)
            val topBaseColor = if (variant == "star" || variant == "f2l") CubeWhite else StickerGray

            // Outer crown edge indicators
            for (i in 0..4) {
                val a1 = pentPoint(outerR * 1.12f, i, -126f)
                val a2 = pentPoint(outerR * 1.12f, (i + 1) % 5, -126f)
                val b1 = pentPoint(outerR * 1.03f, i, -126f)
                val b2 = pentPoint(outerR * 1.03f, (i + 1) % 5, -126f)
                val petalColor = when {
                    variant == "s2l" -> ringColors[i]
                    variant == "f2l" && i < 3 -> ringColors[i]
                    else -> ringColors[i].copy(alpha = 0.72f)
                }
                poly(listOf(b1, b2, a2, a1), petalColor)
            }

            // Inner 5-edge + 5-corner ring around pentagon center
            for (i in 0..4) {
                val edgeFill = when (variant) {
                    "star", "ll_star" -> topBaseColor
                    "f2l", "s2l", "ll_corners" -> topBaseColor
                    else -> topBaseColor
                }
                val cornerFill = when {
                    variant == "star" -> Color(0xFF283044)
                    variant == "ll_star" -> if (i % 2 == 0) topBaseColor else Color(0xFF283044)
                    else -> topBaseColor
                }
                // Corner sector
                val cA = pentPoint(outerR, i, -126f)
                val ePrev = Offset((cA.x + pentPoint(outerR, (i + 4) % 5, -126f).x) / 2f, (cA.y + pentPoint(outerR, (i + 4) % 5, -126f).y) / 2f)
                val eNext = Offset((cA.x + pentPoint(outerR, (i + 1) % 5, -126f).x) / 2f, (cA.y + pentPoint(outerR, (i + 1) % 5, -126f).y) / 2f)
                val innerC = pentPoint(centerR, i, -126f)
                val innerPrev = pentPoint(centerR, (i + 4) % 5, -126f)
                val mPrev = Offset((innerC.x + innerPrev.x) / 2f, (innerC.y + innerPrev.y) / 2f)
                val innerNext = pentPoint(centerR, (i + 1) % 5, -126f)
                val mNext = Offset((innerC.x + innerNext.x) / 2f, (innerC.y + innerNext.y) / 2f)

                poly(listOf(cA, eNext, mNext, innerC, mPrev, ePrev), cornerFill)
                // Edge wedge between two corners
                val cNext = pentPoint(outerR, (i + 1) % 5, -126f)
                val midOut1 = Offset((cA.x * 2 + cNext.x) / 3f, (cA.y * 2 + cNext.y) / 3f)
                val midOut2 = Offset((cA.x + cNext.x * 2) / 3f, (cA.y + cNext.y * 2) / 3f)
                poly(listOf(midOut1, midOut2, innerNext, innerC), edgeFill)
            }

            // Center pentagon
            poly((0..4).map { pentPoint(centerR, it, -126f) }, topBaseColor)

            // Center highlight ring
            drawCircle(
                color = NeonCyan.copy(alpha = 0.28f),
                radius = midR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx()),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (variant) {
                "star" -> "White 5-point Star aligned to the 5 colored side centers"
                "f2l" -> "5 F2L pairs filled around the White star base"
                "s2l" -> "Build 5 Second-Two-Layer blocks clockwise around the equator"
                "ll_star" -> "Gray 5-point Star formed on Top (U) using F R U R' U' F'"
                else -> "Orient & cycle the 5 Gray LL corners cleanly at Front-Right"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LessonSkewbDiagram(variant: String) {
    Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Skewb Diamond + Corner Diagram (Top & Front)",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(165.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0D14)),
        ) {
            fun drawSkewbFace(cx: Float, cy: Float, side: Float, centerCol: Color, corners: List<Color>) {
                val hs = side / 2f
                val tl = Offset(cx - hs, cy - hs)
                val tr = Offset(cx + hs, cy - hs)
                val br = Offset(cx + hs, cy + hs)
                val bl = Offset(cx - hs, cy + hs)
                val tm = Offset(cx, cy - hs)
                val rm = Offset(cx + hs, cy)
                val bm = Offset(cx, cy + hs)
                val lm = Offset(cx - hs, cy)

                fun fillPoly(pts: List<Offset>, col: Color) {
                    val path = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                        close()
                    }
                    drawPath(path, col)
                    drawPath(path, Color(0xFF10131C), style = Stroke(width = 2.dp.toPx()))
                }

                fillPoly(listOf(tm, rm, bm, lm), centerCol)
                fillPoly(listOf(tl, tm, lm), corners[0])
                fillPoly(listOf(tr, rm, tm), corners[1])
                fillPoly(listOf(br, bm, rm), corners[2])
                fillPoly(listOf(bl, lm, bm), corners[3])
            }

            val side = minOf(size.width * 0.34f, size.height * 0.72f)
            val cy = size.height / 2f
            val leftCx = size.width * 0.30f
            val rightCx = size.width * 0.70f

            when (variant) {
                "first_face" -> {
                    drawSkewbFace(leftCx, cy, side, CubeWhite, listOf(CubeWhite, CubeWhite, CubeWhite, CubeWhite))
                    drawSkewbFace(rightCx, cy, side, CubeGreen, listOf(CubeGreen, CubeGreen, CubeRed, CubeOrange))
                }
                "top_corners" -> {
                    drawSkewbFace(leftCx, cy, side, CubeBlue, listOf(CubeYellow, CubeRed, CubeOrange, CubeYellow))
                    drawSkewbFace(rightCx, cy, side, CubeYellow, listOf(CubeYellow, CubeYellow, CubeYellow, CubeYellow))
                }
                "top_center" -> {
                    drawSkewbFace(leftCx, cy, side, CubeYellow, listOf(CubeYellow, CubeYellow, CubeYellow, CubeYellow))
                    drawSkewbFace(rightCx, cy, side, CubeGreen, listOf(CubeGreen, CubeGreen, CubeGreen, CubeGreen))
                }
                else -> {
                    drawSkewbFace(leftCx, cy, side, CubeOrange, listOf(CubeBlue, CubeBlue, CubeBlue, CubeBlue))
                    drawSkewbFace(rightCx, cy, side, CubeBlue, listOf(CubeRed, CubeRed, CubeRed, CubeRed))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (variant) {
                "first_face" -> "Solve White center + 4 White corners on Bottom"
                "top_corners" -> "Pi / Peanut corners flip straight to Yellow with R' L R L'"
                "top_center" -> "Yellow center in Back -> (Sledgehammer + y2 + Sledgehammer)"
                else -> "Side centers swap cleanly across U/F/L/R with Sledgehammer"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun LessonSquare1Diagram(variant: String) {
    Column(
        modifier = Modifier.padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Square-1 Top (U) & Bottom (D) Layer Sectors",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(6.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A0D14)),
        ) {
            val r = minOf(size.width * 0.19f, size.height * 0.36f)
            val cy = size.height / 2f
            val uCx = size.width * 0.28f
            val dCx = size.width * 0.72f

            fun drawSectors(cx: Float, isKite: Boolean, topFace: Boolean) {
                val rect = Rect(cx - r, cy - r, cx + r, cy + r)
                if (isKite) {
                    // Kite / Scallop visualization: edges grouped on one half
                    val sweeps = if (topFace) listOf(30f, 30f, 30f, 30f, 60f, 60f, 60f, 60f)
                    else listOf(60f, 30f, 30f, 60f, 30f, 30f, 60f, 60f)
                    var angle = -105f
                    sweeps.forEachIndexed { idx, sw ->
                        val col = if (sw < 45f) NeonCyan.copy(alpha = 0.85f) else NeonMagenta.copy(alpha = 0.85f)
                        drawArc(col, angle, sw - 2f, true, rect.topLeft, rect.size)
                        angle += sw
                    }
                } else {
                    // Cube shape (alternating 60° corners & 30° edges)
                    val pattern = listOf(60f, 30f, 60f, 30f, 60f, 30f, 60f, 30f)
                    var angle = -105f
                    pattern.forEachIndexed { idx, sw ->
                        val isCorner = sw > 45f
                        val col = when {
                            variant == "co" && isCorner -> if (topFace && idx == 0) CubeWhite else if (topFace) CubeYellow else CubeWhite
                            variant == "eo" && !isCorner -> if (topFace && idx == 1) CubeWhite else if (topFace) CubeYellow else CubeWhite
                            variant == "ep_parity" && topFace && !isCorner && (idx == 1 || idx == 3) -> Color(0xFFFF4D6D)
                            topFace -> CubeYellow
                            else -> CubeWhite
                        }
                        drawArc(col, angle, sw - 2.5f, true, rect.topLeft, rect.size)
                        angle += sw
                    }
                }
                // Inner cap + Slice '/' axis line
                drawCircle(Color(0xFF0A0D14), radius = r * 0.24f, center = Offset(cx, cy))
                drawLine(
                    color = NeonLime,
                    start = Offset(cx, cy - r * 1.15f),
                    end = Offset(cx, cy + r * 1.15f),
                    strokeWidth = 2.dp.toPx(),
                )
            }

            drawSectors(uCx, variant == "cube_shape", topFace = true)
            drawSectors(dCx, variant == "cube_shape", topFace = false)
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = when (variant) {
                "cube_shape" -> "Cyan 30° edges + Magenta 60° corners slice along '/' into Square"
                "co" -> "Swap mismatched 60° corner kites across the green '/' slice"
                "eo" -> "Pair swapped 30° edges between U and D across the '/' line"
                "cp" -> "Permute both Top and Bottom corners cleanly into headlights"
                else -> "Two adjacent red U edges swapped = SQ-1 Parity!"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
