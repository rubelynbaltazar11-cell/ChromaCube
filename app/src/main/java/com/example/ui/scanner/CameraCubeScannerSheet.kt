package com.example.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.preferences.TimerSettings
import com.example.domain.CubeFace
import com.example.domain.CubeNetState
import com.example.domain.CubeSimulator
import com.example.domain.CubeSolver
import com.example.domain.PuzzleType
import com.example.domain.ScrambleGenerator
import com.example.domain.SolveMethod
import com.example.domain.SolvePlan
import com.example.ui.components.Cube3DPlayerCard
import com.example.ui.components.Interactive3DCubeCanvas
import com.example.ui.components.RgbText
import com.example.ui.components.rgbBorder
import com.example.ui.theme.CubeBlue
import com.example.ui.theme.CubeGreen
import com.example.ui.theme.CubeOrange
import com.example.ui.theme.CubeRed
import com.example.ui.theme.CubeWhite
import com.example.ui.theme.CubeYellow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonLime
import com.example.ui.theme.NeonRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

private val SCAN_FACE_ORDER = listOf(
    CubeFace.F,
    CubeFace.R,
    CubeFace.B,
    CubeFace.L,
    CubeFace.U,
    CubeFace.D,
)

private fun scannerFaceColor(face: CubeFace): Color = when (face) {
    CubeFace.U -> CubeWhite
    CubeFace.D -> CubeYellow
    CubeFace.F -> CubeGreen
    CubeFace.B -> CubeBlue
    CubeFace.L -> CubeOrange
    CubeFace.R -> CubeRed
}

@Composable
fun CameraCubeScannerSheet(
    settings: TimerSettings,
    rgbPhase: Float,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
    }

    var activeFaceIndex by remember { mutableIntStateOf(0) }
    val activeFace = SCAN_FACE_ORDER[activeFaceIndex]
    var torchEnabled by remember { mutableStateOf(false) }
    var showLive3dPreview by remember { mutableStateOf(false) }
    var previewYaw by remember { mutableStateOf(-32f) }
    var previewPitch by remember { mutableStateOf(24f) }

    val scannedFaces = remember {
        mutableStateMapOf<CubeFace, Array<Array<CubeFace>>>().apply {
            CubeFace.entries.forEach { face ->
                put(face, Array(3) { Array(3) { face } })
            }
        }
    }
    val confirmedFaces = remember {
        mutableStateMapOf<CubeFace, Boolean>().apply {
            CubeFace.entries.forEach { put(it, false) }
        }
    }
    var liveSampledFace by remember {
        mutableStateOf(Array(3) { Array(3) { CubeFace.F } })
    }

    var selectedMethod by remember { mutableStateOf(SolveMethod.CFOP) }
    var isSolving by remember { mutableStateOf(false) }
    var solveError by remember { mutableStateOf<String?>(null) }
    var solvePlan by remember { mutableStateOf<SolvePlan?>(null) }
    var scannedSnapshotForPlay by remember { mutableStateOf<CubeNetState?>(null) }
    var playbackStep by remember { mutableIntStateOf(0) }

    fun currentNetState(): CubeNetState = CubeNetState(
        size = 3,
        faces = CubeFace.entries.associateWith { f ->
            val grid = scannedFaces.getValue(f)
            Array(3) { r -> Array(3) { c -> grid[r][c] } }
        },
    )

    val colorCounts = remember(scannedFaces.toMap(), confirmedFaces.toMap(), activeFaceIndex, solvePlan) {
        val counts = CubeFace.entries.associateWith { 0 }.toMutableMap()
        CubeFace.entries.forEach { face ->
            val g = scannedFaces.getValue(face)
            for (r in 0..2) for (c in 0..2) counts[g[r][c]] = (counts[g[r][c]] ?: 0) + 1
        }
        counts
    }

    val validationResult = remember(colorCounts) {
        CubeSolver.validate(currentNetState())
    }

    fun triggerSolve(method: SolveMethod = selectedMethod) {
        selectedMethod = method
        val state = currentNetState()
        isSolving = true
        solveError = null
        scope.launch {
            val res = withContext(Dispatchers.Default) {
                CubeSolver.solve(state, method)
            }
            isSolving = false
            res.onSuccess { plan ->
                scannedSnapshotForPlay = state
                solvePlan = plan
                playbackStep = 0
            }.onFailure { err ->
                solveError = err.localizedMessage ?: "Invalid cube sticker state"
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        RgbText(
                            text = "Camera Cube Scanner",
                            preset = settings.rgbPreset,
                            phase = rgbPhase,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Scan 6 faces -> CFOP / Optimal / Beginner 3D solver",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close scanner")
                    }
                }

                // Guided 6-face selector tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SCAN_FACE_ORDER.forEachIndexed { idx, face ->
                        val isDone = confirmedFaces[face] == true
                        FilterChip(
                            selected = idx == activeFaceIndex,
                            onClick = { activeFaceIndex = idx },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(scannerFaceColor(face))
                                        .border(1.dp, Color.Black.copy(alpha = 0.45f), CircleShape),
                                )
                            },
                            trailingIcon = if (isDone) {
                                {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Captured",
                                        tint = NeonLime,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            } else null,
                            label = {
                                Text("${face.name} (${CubeColorClassifier.colorDisplayName(face)})")
                            },
                            modifier = Modifier.testTag("scanner_face_tab_${face.name.lowercase()}"),
                        )
                    }
                }

                // If solution is ready, show 3D animated solution playback; else show CameraX + manual sticker editor
                val activePlan = solvePlan
                val playState = scannedSnapshotForPlay
                if (activePlan != null && playState != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SolveMethod.entries.forEach { m ->
                            FilterChip(
                                selected = selectedMethod == m,
                                onClick = { triggerSolve(m) },
                                label = { Text(m.badge) },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(
                            onClick = { solvePlan = null },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text("Edit Scan")
                        }
                    }

                    Cube3DPlayerCard(
                        initialMoves = "",
                        initialNetState = playState,
                        solutionMoves = activePlan.allMoves,
                        currentStepIndex = playbackStep,
                        onStepChange = { playbackStep = it },
                    )

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = activePlan.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NeonCyan,
                                )
                                Text(
                                    text = "${activePlan.htmMoves} HTM • ${activePlan.rotations} rot",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            var runningOffset = 0
                            activePlan.steps.forEach { step ->
                                val stepStart = runningOffset
                                val stepEnd = runningOffset + step.moves.size
                                val isCurrent = playbackStep in stepStart until stepEnd
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { playbackStep = stepStart },
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = step.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "${step.moves.size} moves",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan,
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = step.moves.joinToString(" "),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                runningOffset = stepEnd
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // CameraX Preview + 3x3 reticle
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .aspectRatio(0.88f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.Black)
                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (hasCameraPermission) {
                                CameraXColorPreview(
                                    torchEnabled = torchEnabled,
                                    onColorsSampled = { grid -> liveSampledFace = grid },
                                    modifier = Modifier.fillMaxSize(),
                                )
                                // 3x3 Live Reticle Overlay
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val minDim = minOf(size.width, size.height)
                                    val boxSize = minDim * 0.58f
                                    val left = (size.width - boxSize) / 2f
                                    val top = (size.height - boxSize) / 2f
                                    val cell = boxSize / 3f
                                    for (r in 0..2) {
                                        for (c in 0..2) {
                                            val x = left + c * cell
                                            val y = top + r * cell
                                            drawRoundRect(
                                                color = scannerFaceColor(liveSampledFace[r][c]),
                                                topLeft = Offset(x + 4f, y + 4f),
                                                size = androidx.compose.ui.geometry.Size(cell - 8f, cell - 8f),
                                                cornerRadius = CornerRadius(10f, 10f),
                                                style = Stroke(width = 3.dp.toPx()),
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { torchEnabled = !torchEnabled },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(44.dp),
                                ) {
                                    Icon(
                                        imageVector = if (torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                        contentDescription = "Toggle flash",
                                        tint = Color.White,
                                    )
                                }
                                Text(
                                    text = "Hold ${CubeColorClassifier.colorDisplayName(activeFace)} center in grid",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .background(Color.Black.copy(alpha = 0.55f))
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp, horizontal = 6.dp),
                                )
                            } else {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CameraAlt,
                                        contentDescription = null,
                                        tint = NeonCyan,
                                        modifier = Modifier.size(34.dp),
                                    )
                                    Text(
                                        text = "Camera access scans your cube faces live",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                    )
                                    Button(
                                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                        modifier = Modifier.testTag("grant_camera_permission_button"),
                                    ) {
                                        Text("Enable Camera")
                                    }
                                }
                            }
                        }

                        // Editable 3x3 Sticker Grid OR Live 3D Cube Preview
                        Column(
                            modifier = Modifier.weight(0.9f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (showLive3dPreview) "3D Cube (Drag)" else "${activeFace.name} Stickers",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                FilterChip(
                                    selected = showLive3dPreview,
                                    onClick = { showLive3dPreview = !showLive3dPreview },
                                    label = { Text(if (showLive3dPreview) "2D Edit" else "3D View") },
                                )
                            }

                            if (showLive3dPreview) {
                                Box(
                                    modifier = Modifier
                                        .size(144.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0A0E16))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
                                ) {
                                    Interactive3DCubeCanvas(
                                        netState = currentNetState(),
                                        yawDeg = previewYaw,
                                        pitchDeg = previewPitch,
                                        onOrbitDrag = { dx, dy ->
                                            previewYaw = (previewYaw + dx * 0.45f) % 360f
                                            previewPitch = (previewPitch + dy * 0.35f).coerceIn(-75f, 75f)
                                        },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            } else {
                                val activeGrid = scannedFaces.getValue(activeFace)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    for (r in 0..2) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            for (c in 0..2) {
                                                val sticker = activeGrid[r][c]
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(scannerFaceColor(sticker))
                                                        .border(
                                                            1.5.dp,
                                                            Color.Black.copy(alpha = 0.55f),
                                                            RoundedCornerShape(8.dp),
                                                        )
                                                        .clickable {
                                                            val next = CubeFace.entries[(sticker.ordinal + 1) % CubeFace.entries.size]
                                                            val copy = Array(3) { rr -> Array(3) { cc -> activeGrid[rr][cc] } }
                                                            copy[r][c] = next
                                                            scannedFaces[activeFace] = copy
                                                            confirmedFaces[activeFace] = true
                                                        },
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = when (activeFace) {
                                    CubeFace.F -> "Green front, White on top"
                                    CubeFace.R -> "Rotate y: Red front, White top"
                                    CubeFace.B -> "Rotate y: Blue front, White top"
                                    CubeFace.L -> "Rotate y: Orange front, White top"
                                    CubeFace.U -> "From Green front: tilt top down (x')"
                                    CubeFace.D -> "From Green front: tilt bottom up (x)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                textAlign = TextAlign.Center,
                            )

                            Button(
                                onClick = {
                                    val copy = Array(3) { r -> Array(3) { c -> liveSampledFace[r][c] } }
                                    copy[1][1] = activeFace
                                    scannedFaces[activeFace] = copy
                                    confirmedFaces[activeFace] = true
                                    val nextIdx = SCAN_FACE_ORDER.indexOfFirst { confirmedFaces[it] != true }
                                    if (nextIdx >= 0) activeFaceIndex = nextIdx
                                },
                                enabled = hasCameraPermission,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("capture_cube_face_button"),
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Capture ${activeFace.name}")
                            }

                            OutlinedButton(
                                onClick = {
                                    val scramble = ScrambleGenerator.generate(PuzzleType.CUBE_3X3)
                                    val net = CubeSimulator.simulate(3, scramble)
                                    CubeFace.entries.forEach { f ->
                                        scannedFaces[f] = net.faces.getValue(f)
                                        confirmedFaces[f] = true
                                    }
                                    solveError = null
                                    showLive3dPreview = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scanner_fill_scramble_button"),
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Sample Cube")
                            }
                        }
                    }

                    // Color balance chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CubeFace.entries.forEach { f ->
                            val cnt = colorCounts[f] ?: 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (cnt == 9) NeonLime.copy(alpha = 0.14f) else NeonAmber.copy(alpha = 0.16f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(scannerFaceColor(f)),
                                    )
                                    Text(
                                        text = "$cnt/9",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (cnt == 9) NeonLime else NeonAmber,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }

                    // Validation & Solver launch bar
                    val validErr = validationResult.exceptionOrNull()?.localizedMessage ?: solveError
                    if (validErr != null) {
                        Text(
                            text = validErr,
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonRed,
                        )
                    } else {
                        Text(
                            text = "Cube state valid — ready to solve!",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonLime,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SolveMethod.entries.forEach { method ->
                            FilterChip(
                                selected = selectedMethod == method,
                                onClick = { selectedMethod = method },
                                label = { Text(method.badge) },
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = { triggerSolve(selectedMethod) },
                            enabled = validationResult.isSuccess && !isSolving,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("solve_scanned_cube_button"),
                        ) {
                            if (isSolving) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Solve 3D")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraXColorPreview(
    torchEnabled: Boolean,
    onColorsSampled: (Array<Array<CubeFace>>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<androidx.camera.core.Camera?>(null) }

    LaunchedEffect(torchEnabled, boundCamera) {
        runCatching { boundCamera?.cameraControl?.enableTorch(torchEnabled) }
    }

    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener(
                {
                    val provider = runCatching { cameraProviderFuture.get() }.getOrNull() ?: return@addListener
                    val preview = Preview.Builder().build().apply {
                        surfaceProvider = previewView.surfaceProvider
                    }
                    @Suppress("DEPRECATION")
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                        .setTargetResolution(Size(640, 480))
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val plane = imageProxy.planes.firstOrNull()
                            if (plane != null) {
                                val sampled = CubeColorClassifier.sampleGridFromRgba(
                                    buffer = plane.buffer,
                                    width = imageProxy.width,
                                    height = imageProxy.height,
                                    rowStride = plane.rowStride,
                                    pixelStride = plane.pixelStride,
                                    rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                                )
                                ContextCompat.getMainExecutor(ctx).execute {
                                    onColorsSampled(sampled)
                                }
                            }
                        } finally {
                            imageProxy.close()
                        }
                    }

                    runCatching {
                        provider.unbindAll()
                        boundCamera = provider.bindToLifecycle(
                            lifecycleOwner,
                            CameraSelector.DEFAULT_BACK_CAMERA,
                            preview,
                            imageAnalysis,
                        )
                    }
                },
                ContextCompat.getMainExecutor(ctx),
            )
            previewView
        },
        modifier = modifier,
    )
}
