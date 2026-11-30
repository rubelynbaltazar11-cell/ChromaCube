package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.CubeFace
import com.example.domain.CubeNetState
import com.example.domain.CubeSimulator
import com.example.ui.theme.CubeBlue
import com.example.ui.theme.CubeFrame
import com.example.ui.theme.CubeGreen
import com.example.ui.theme.CubeOrange
import com.example.ui.theme.CubeRed
import com.example.ui.theme.CubeWhite
import com.example.ui.theme.CubeYellow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonCyan
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class Quad3D(
    val p0: Vec3,
    val p1: Vec3,
    val p2: Vec3,
    val p3: Vec3,
    val color: Color,
    val distSq: Float,
    val isSticker: Boolean,
)

private enum class RotAxis { X, Y, Z }

private data class ActiveTurnSpec(
    val axis: RotAxis,
    val angleRad: Float,
    val selector: (Int, Int, Int) -> Boolean,
)

private fun cubeFaceColor(face: CubeFace): Color = when (face) {
    CubeFace.U -> CubeWhite
    CubeFace.D -> CubeYellow
    CubeFace.F -> CubeGreen
    CubeFace.B -> CubeBlue
    CubeFace.L -> CubeOrange
    CubeFace.R -> CubeRed
}

private fun parseActiveTurn(token: String?): ActiveTurnSpec? {
    val clean = token?.trim().orEmpty()
    if (clean.isEmpty()) return null
    val mult = when {
        clean.endsWith("2'") || clean.endsWith("2") -> 2f
        clean.endsWith("'") -> -1f
        else -> 1f
    }
    val body = clean.trimEnd('2', '\'')
    val rad90 = (Math.PI / 2.0).toFloat()
    return when (body) {
        "R" -> ActiveTurnSpec(RotAxis.X, -rad90 * mult) { x, _, _ -> x == 1 }
        "r", "Rw" -> ActiveTurnSpec(RotAxis.X, -rad90 * mult) { x, _, _ -> x >= 0 }
        "L" -> ActiveTurnSpec(RotAxis.X, rad90 * mult) { x, _, _ -> x == -1 }
        "l", "Lw" -> ActiveTurnSpec(RotAxis.X, rad90 * mult) { x, _, _ -> x <= 0 }
        "M" -> ActiveTurnSpec(RotAxis.X, rad90 * mult) { x, _, _ -> x == 0 }
        "x" -> ActiveTurnSpec(RotAxis.X, -rad90 * mult) { _, _, _ -> true }

        "U" -> ActiveTurnSpec(RotAxis.Y, -rad90 * mult) { _, y, _ -> y == 1 }
        "u", "Uw" -> ActiveTurnSpec(RotAxis.Y, -rad90 * mult) { _, y, _ -> y >= 0 }
        "D" -> ActiveTurnSpec(RotAxis.Y, rad90 * mult) { _, y, _ -> y == -1 }
        "d", "Dw" -> ActiveTurnSpec(RotAxis.Y, rad90 * mult) { _, y, _ -> y <= 0 }
        "E" -> ActiveTurnSpec(RotAxis.Y, rad90 * mult) { _, y, _ -> y == 0 }
        "y" -> ActiveTurnSpec(RotAxis.Y, -rad90 * mult) { _, _, _ -> true }

        "F" -> ActiveTurnSpec(RotAxis.Z, -rad90 * mult) { _, _, z -> z == 1 }
        "f", "Fw" -> ActiveTurnSpec(RotAxis.Z, -rad90 * mult) { _, _, z -> z >= 0 }
        "B" -> ActiveTurnSpec(RotAxis.Z, rad90 * mult) { _, _, z -> z == -1 }
        "b", "Bw" -> ActiveTurnSpec(RotAxis.Z, rad90 * mult) { _, _, z -> z <= 0 }
        "S" -> ActiveTurnSpec(RotAxis.Z, -rad90 * mult) { _, _, z -> z == 0 }
        "z" -> ActiveTurnSpec(RotAxis.Z, -rad90 * mult) { _, _, _ -> true }
        else -> null
    }
}

private fun rotateVec(v: Vec3, axis: RotAxis, rad: Float): Vec3 {
    val c = cos(rad)
    val s = sin(rad)
    return when (axis) {
        RotAxis.X -> Vec3(v.x, v.y * c - v.z * s, v.y * s + v.z * c)
        RotAxis.Y -> Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c)
        RotAxis.Z -> Vec3(v.x * c - v.y * s, v.x * s + v.y * c, v.z)
    }
}

@Composable
fun Interactive3DCubeCanvas(
    netState: CubeNetState,
    activeMoveToken: String? = null,
    activeMoveProgress: Float = 0f,
    yawDeg: Float = -32f,
    pitchDeg: Float = 24f,
    onOrbitDrag: ((dx: Float, dy: Float) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val turnSpec = remember(activeMoveToken) { parseActiveTurn(activeMoveToken) }

    Canvas(
        modifier = modifier.then(
            if (onOrbitDrag != null) {
                Modifier.pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onOrbitDrag(dragAmount.x, dragAmount.y)
                    }
                }
            } else {
                Modifier
            }
        ),
    ) {
        val yaw = Math.toRadians(yawDeg.toDouble()).toFloat()
        val pitch = Math.toRadians(pitchDeg.toDouble()).toFloat()
        val camDist = 6.2f
        val scale = minOf(size.width, size.height) * 0.92f
        val cxScreen = size.width / 2f
        val cyScreen = size.height / 2f

        fun toCamera(v: Vec3, cx: Int, cy: Int, cz: Int): Vec3 {
            val turned = if (turnSpec != null && activeMoveProgress > 0.001f && turnSpec.selector(cx, cy, cz)) {
                rotateVec(v, turnSpec.axis, turnSpec.angleRad * activeMoveProgress)
            } else {
                v
            }
            val afterYaw = rotateVec(turned, RotAxis.Y, yaw)
            return rotateVec(afterYaw, RotAxis.X, pitch)
        }

        fun project(v: Vec3): Offset {
            val denom = (camDist - v.z).coerceAtLeast(1.2f)
            val f = scale / denom
            return Offset(cxScreen + v.x * f, cyScreen - v.y * f)
        }

        val quads = ArrayList<Quad3D>(320)
        val half = 0.47f
        val stickerHalf = 0.39f
        val eps = 0.008f

        fun addQuad(
            a: Vec3,
            b: Vec3,
            c: Vec3,
            d: Vec3,
            color: Color,
            cx: Int,
            cy: Int,
            cz: Int,
            isSticker: Boolean = true,
        ) {
            val va = toCamera(a, cx, cy, cz)
            val vb = toCamera(b, cx, cy, cz)
            val vc = toCamera(c, cx, cy, cz)
            val vd = toCamera(d, cx, cy, cz)

            // Cross product normal in camera space (only draw front-facing quads)
            val ux = vb.x - va.x
            val uy = vb.y - va.y
            val uz = vb.z - va.z
            val vx = vc.x - va.x
            val vy = vc.y - va.y
            val vz = vc.z - va.z
            val nx = uy * vz - uz * vy
            val ny = uz * vx - ux * vz
            val nz = ux * vy - uy * vx
            val midX = (va.x + vb.x + vc.x + vd.x) * 0.25f
            val midY = (va.y + vb.y + vc.y + vd.y) * 0.25f
            val midZ = (va.z + vb.z + vc.z + vd.z) * 0.25f
            // Camera sits at (0, 0, +camDist) looking toward origin
            val dz = camDist - midZ
            val dot = nx * (-midX) + ny * (-midY) + nz * dz
            if (dot > 0f) {
                val distSq = midX * midX + midY * midY + dz * dz
                quads.add(Quad3D(va, vb, vc, vd, color, distSq, isSticker))
            }
        }

        for (cx in -1..1) {
            for (cy in -1..1) {
                for (cz in -1..1) {
                    if (cx == 0 && cy == 0 && cz == 0) continue
                    val ox = cx.toFloat()
                    val oy = cy.toFloat()
                    val oz = cz.toFloat()

                    // Cubie dark plastic faces (outward CCW winding)
                    addQuad(
                        Vec3(ox + half, oy - half, oz + half),
                        Vec3(ox + half, oy - half, oz - half),
                        Vec3(ox + half, oy + half, oz - half),
                        Vec3(ox + half, oy + half, oz + half),
                        CubeFrame, cx, cy, cz, isSticker = false,
                    ) // +X
                    addQuad(
                        Vec3(ox - half, oy - half, oz - half),
                        Vec3(ox - half, oy - half, oz + half),
                        Vec3(ox - half, oy + half, oz + half),
                        Vec3(ox - half, oy + half, oz - half),
                        CubeFrame, cx, cy, cz, isSticker = false,
                    ) // -X
                    addQuad(
                        Vec3(ox - half, oy + half, oz + half),
                        Vec3(ox + half, oy + half, oz + half),
                        Vec3(ox + half, oy + half, oz - half),
                        Vec3(ox - half, oy + half, oz - half),
                        CubeFrame, cx, cy, cz, isSticker = false,
                    ) // +Y
                    addQuad(
                        Vec3(ox - half, oy - half, oz - half),
                        Vec3(ox + half, oy - half, oz - half),
                        Vec3(ox + half, oy - half, oz + half),
                        Vec3(ox - half, oy - half, oz + half),
                        CubeFrame, cx, cy, cz, isSticker = false,
                    ) // -Y
                    addQuad(
                        Vec3(ox - half, oy - half, oz + half),
                        Vec3(ox + half, oy - half, oz + half),
                        Vec3(ox + half, oy + half, oz + half),
                        Vec3(ox - half, oy + half, oz + half),
                        CubeFrame, cx, cy, cz, isSticker = false,
                    ) // +Z
                    addQuad(
                        Vec3(ox + half, oy - half, oz - half),
                        Vec3(ox - half, oy - half, oz - half),
                        Vec3(ox - half, oy + half, oz - half),
                        Vec3(ox + half, oy + half, oz - half),
                        CubeFrame, cx, cy, cz, isSticker = false,
                    ) // -Z

                    // Exterior colored stickers
                    if (cy == 1) {
                        val sColor = cubeFaceColor(netState.faces.getValue(CubeFace.U)[cz + 1][cx + 1])
                        addQuad(
                            Vec3(ox - stickerHalf, oy + half + eps, oz + stickerHalf),
                            Vec3(ox + stickerHalf, oy + half + eps, oz + stickerHalf),
                            Vec3(ox + stickerHalf, oy + half + eps, oz - stickerHalf),
                            Vec3(ox - stickerHalf, oy + half + eps, oz - stickerHalf),
                            sColor, cx, cy, cz,
                        )
                    }
                    if (cy == -1) {
                        val sColor = cubeFaceColor(netState.faces.getValue(CubeFace.D)[1 - cz][cx + 1])
                        addQuad(
                            Vec3(ox - stickerHalf, oy - half - eps, oz - stickerHalf),
                            Vec3(ox + stickerHalf, oy - half - eps, oz - stickerHalf),
                            Vec3(ox + stickerHalf, oy - half - eps, oz + stickerHalf),
                            Vec3(ox - stickerHalf, oy - half - eps, oz + stickerHalf),
                            sColor, cx, cy, cz,
                        )
                    }
                    if (cz == 1) {
                        val sColor = cubeFaceColor(netState.faces.getValue(CubeFace.F)[1 - cy][cx + 1])
                        addQuad(
                            Vec3(ox - stickerHalf, oy - stickerHalf, oz + half + eps),
                            Vec3(ox + stickerHalf, oy - stickerHalf, oz + half + eps),
                            Vec3(ox + stickerHalf, oy + stickerHalf, oz + half + eps),
                            Vec3(ox - stickerHalf, oy + stickerHalf, oz + half + eps),
                            sColor, cx, cy, cz,
                        )
                    }
                    if (cz == -1) {
                        val sColor = cubeFaceColor(netState.faces.getValue(CubeFace.B)[1 - cy][1 - cx])
                        addQuad(
                            Vec3(ox + stickerHalf, oy - stickerHalf, oz - half - eps),
                            Vec3(ox - stickerHalf, oy - stickerHalf, oz - half - eps),
                            Vec3(ox - stickerHalf, oy + stickerHalf, oz - half - eps),
                            Vec3(ox + stickerHalf, oy + stickerHalf, oz - half - eps),
                            sColor, cx, cy, cz,
                        )
                    }
                    if (cx == 1) {
                        val sColor = cubeFaceColor(netState.faces.getValue(CubeFace.R)[1 - cy][1 - cz])
                        addQuad(
                            Vec3(ox + half + eps, oy - stickerHalf, oz + stickerHalf),
                            Vec3(ox + half + eps, oy - stickerHalf, oz - stickerHalf),
                            Vec3(ox + half + eps, oy + stickerHalf, oz - stickerHalf),
                            Vec3(ox + half + eps, oy + stickerHalf, oz + stickerHalf),
                            sColor, cx, cy, cz,
                        )
                    }
                    if (cx == -1) {
                        val sColor = cubeFaceColor(netState.faces.getValue(CubeFace.L)[1 - cy][cz + 1])
                        addQuad(
                            Vec3(ox - half - eps, oy - stickerHalf, oz - stickerHalf),
                            Vec3(ox - half - eps, oy - stickerHalf, oz + stickerHalf),
                            Vec3(ox - half - eps, oy + stickerHalf, oz + stickerHalf),
                            Vec3(ox - half - eps, oy + stickerHalf, oz - stickerHalf),
                            sColor, cx, cy, cz,
                        )
                    }
                }
            }
        }

        quads.sortWith(
            compareByDescending<Quad3D> { q ->
                if (q.isSticker) q.distSq - 0.04f else q.distSq
            }.thenBy { it.isSticker }
        )

        quads.forEach { q ->
            val p0 = project(q.p0)
            val p1 = project(q.p1)
            val p2 = project(q.p2)
            val p3 = project(q.p3)
            val path = Path().apply {
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                close()
            }
            drawPath(path = path, color = q.color)
            if (q.color == CubeFrame) {
                drawPath(
                    path = path,
                    color = Color.Black.copy(alpha = 0.5f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun Cube3DPlayerCard(
    initialMoves: String,
    solutionMoves: List<String>,
    currentStepIndex: Int,
    onStepChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    initialNetState: CubeNetState? = null,
) {
    val scope = rememberCoroutineScope()
    var isPlaying by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(1f) }
    var yawDeg by remember { mutableFloatStateOf(-32f) }
    var pitchDeg by remember { mutableFloatStateOf(24f) }
    val animProgress = remember { Animatable(0f) }

    val clampedStep = currentStepIndex.coerceIn(0, solutionMoves.size)
    val activeToken = solutionMoves.getOrNull(clampedStep)
    val netAtStep = remember(initialNetState, initialMoves, solutionMoves, clampedStep) {
        val stepMovesStr = solutionMoves.take(clampedStep).joinToString(" ")
        if (initialNetState != null) {
            CubeSimulator.simulateFrom(initialNetState, stepMovesStr)
        } else {
            val applied = (CubeSimulator.expandNotation(initialMoves) + solutionMoves.take(clampedStep))
                .joinToString(" ")
            CubeSimulator.simulate(3, applied)
        }
    }

    LaunchedEffect(isPlaying, clampedStep, solutionMoves, speedMultiplier) {
        if (!isPlaying) return@LaunchedEffect
        if (clampedStep >= solutionMoves.size) {
            isPlaying = false
            return@LaunchedEffect
        }
        val durationMs = (360f / speedMultiplier).roundToInt().coerceIn(80, 900)
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        animProgress.snapTo(0f)
        onStepChange(clampedStep + 1)
        delay(60L)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)),
            ) {
                Interactive3DCubeCanvas(
                    netState = netAtStep,
                    activeMoveToken = if (animProgress.value > 0.001f) activeToken else null,
                    activeMoveProgress = animProgress.value,
                    yawDeg = yawDeg,
                    pitchDeg = pitchDeg,
                    onOrbitDrag = { dx, dy ->
                        yawDeg = (yawDeg + dx * 0.45f) % 360f
                        pitchDeg = (pitchDeg + dy * 0.35f).coerceIn(-75f, 75f)
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                ) {
                    Text(
                        text = if (clampedStep >= solutionMoves.size) {
                            "Solved"
                        } else {
                            "Next: ${activeToken ?: "-"}"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = NeonCyan,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                IconButton(
                    onClick = {
                        yawDeg = -32f
                        pitchDeg = 24f
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.RotateRight,
                        contentDescription = "Reset 3D camera angle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Text(
                    text = "${clampedStep}/${solutionMoves.size} • Drag to orbit",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp),
                )
            }

            if (solutionMoves.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Slider(
                    value = clampedStep.toFloat(),
                    onValueChange = {
                        isPlaying = false
                        scope.launch { animProgress.snapTo(0f) }
                        onStepChange(it.roundToInt())
                    },
                    valueRange = 0f..solutionMoves.size.toFloat(),
                    steps = (solutionMoves.size - 1).coerceAtLeast(0),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            isPlaying = false
                            scope.launch { animProgress.snapTo(0f) }
                            onStepChange(0)
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Default.Replay, contentDescription = "Restart playback")
                    }
                    IconButton(
                        onClick = {
                            isPlaying = false
                            scope.launch { animProgress.snapTo(0f) }
                            if (clampedStep > 0) onStepChange(clampedStep - 1)
                        },
                        enabled = clampedStep > 0,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous move")
                    }
                    IconButton(
                        onClick = {
                            if (isPlaying) {
                                isPlaying = false
                            } else {
                                if (clampedStep >= solutionMoves.size) onStepChange(0)
                                isPlaying = true
                            }
                        },
                        enabled = solutionMoves.isNotEmpty(),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("cube_3d_play_pause_button"),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause 3D playback" else "Play 3D playback",
                            tint = NeonCyan,
                        )
                    }
                    IconButton(
                        onClick = {
                            if (clampedStep < solutionMoves.size && !isPlaying) {
                                scope.launch {
                                    animProgress.snapTo(0f)
                                    animProgress.animateTo(1f, tween(220, easing = LinearEasing))
                                    animProgress.snapTo(0f)
                                    onStepChange(clampedStep + 1)
                                }
                            }
                        },
                        enabled = clampedStep < solutionMoves.size && !isPlaying,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next move")
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0.5f to "0.5x", 1f to "1x", 2f to "2x", 4f to "4x").forEach { (spd, lbl) ->
                        FilterChip(
                            selected = speedMultiplier == spd,
                            onClick = { speedMultiplier = spd },
                            label = { Text(lbl, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        }
    }
}
