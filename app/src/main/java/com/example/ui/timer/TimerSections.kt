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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.VideoLibrary
import com.example.bluetooth.BleConnectionState
import com.example.bluetooth.BleCubeUiState
import com.example.data.local.CubeSessionEntity
import com.example.data.local.CubeSolveEntity
import com.example.data.preferences.TimerSettings
import com.example.data.preferences.WallpaperMode
import com.example.domain.PuzzleType
import com.example.domain.SessionStats
import com.example.domain.SolveAnalyzer
import com.example.domain.SolvePenalty
import com.example.domain.StatsCalculator
import com.example.ui.TimerPhase
import com.example.ui.TimerUiState
import com.example.ui.components.CubeNetPreview
import com.example.ui.components.RgbText
import com.example.ui.components.TimeFormatter
import com.example.ui.components.phaseLabelsForCount
import com.example.ui.components.rgbBorder
import com.example.ui.components.shortPhaseLabelsForCount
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
    bleState: BleCubeUiState,
    rgbPhase: Float,
    onOpenSessionPicker: () -> Unit,
    onCycleRgb: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenBluetooth: () -> Unit,
    onToggleLiveWallpaper: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val ovalShape = RoundedCornerShape(50)
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = ovalShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.42f),
            modifier = Modifier
                .clip(ovalShape)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                    shape = ovalShape,
                )
                .testTag("top_features_oval"),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    modifier = Modifier
                        .clip(ovalShape)
                        .clickable(onClick = onOpenSessionPicker)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("session_selector_button"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = "Puzzle & Session",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    RgbText(
                        text = activePuzzle.shortName,
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        enabled = settings.rgbScope == RgbScope.FULL_NEON,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                    )
                    activeSession?.name?.takeIf { it.isNotBlank() && it != activePuzzle.displayName }?.let { sName ->
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "• $sName",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 88.dp),
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Switch session or event",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 16.dp)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                )

                IconButton(
                    onClick = onCycleRgb,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("quick_rgb_cycle_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = "Cycle RGB theme",
                        tint = settings.rgbPreset.colors.first(),
                        modifier = Modifier.size(17.dp),
                    )
                }

                IconButton(
                    onClick = onOpenScanner,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("quick_scanner_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.CameraAlt,
                        contentDescription = "Camera Color Scanner & 3D Solver",
                        tint = NeonCyan,
                        modifier = Modifier.size(17.dp),
                    )
                }

                IconButton(
                    onClick = onOpenBluetooth,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("quick_bluetooth_button"),
                ) {
                    val isConnected = bleState.connectionState == BleConnectionState.CONNECTED
                    Icon(
                        imageVector = if (isConnected) Icons.Default.BluetoothConnected else Icons.Default.Bluetooth,
                        contentDescription = "Bluetooth smart cube (${bleState.connectionState.label})",
                        tint = when {
                            isConnected -> NeonLime
                            settings.bluetoothEnabled -> NeonCyan
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(17.dp),
                    )
                }

                IconButton(
                    onClick = onToggleLiveWallpaper,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("quick_wallpaper_mode_button"),
                ) {
                    Icon(
                        imageVector = when (settings.wallpaperMode) {
                            WallpaperMode.LIVE_RGB -> Icons.Default.AutoAwesome
                            WallpaperMode.GALLERY -> Icons.Default.PhotoLibrary
                            WallpaperMode.VIDEO -> Icons.Default.VideoLibrary
                            WallpaperMode.STATIC_GLOW, WallpaperMode.SOLID -> Icons.Default.Wallpaper
                        },
                        contentDescription = "Cycle wallpaper mode (${settings.wallpaperMode.displayName})",
                        tint = when (settings.wallpaperMode) {
                            WallpaperMode.LIVE_RGB, WallpaperMode.GALLERY, WallpaperMode.VIDEO -> NeonCyan
                            WallpaperMode.STATIC_GLOW, WallpaperMode.SOLID -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(17.dp),
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(34.dp)
                        .testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "RGB & Timer Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(17.dp),
                    )
                }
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
    centeredLandscape: Boolean = false,
    onExpandNet: () -> Unit,
    onToggleShowNet: (Boolean) -> Unit,
    onSelectMultiPhase: (Int) -> Unit,
    onOpenCustomScramble: () -> Unit,
    onNewScramble: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var showPhaseMenu by remember { mutableStateOf(false) }
    val textShadow = remember(settings.darkMode) {
        Shadow(
            color = if (settings.darkMode) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = if (compactMode || centeredLandscape) 6.dp else 4.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (centeredLandscape) Arrangement.Center else Arrangement.Start,
        ) {
            Text(
                text = formattedScramble,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = when {
                        centeredLandscape -> 14.sp
                        compactMode -> 13.5.sp
                        activePuzzle.scrambleLength > 25 -> 13.5.sp
                        else -> 15.5.sp
                    },
                    lineHeight = if (compactMode || centeredLandscape) 19.sp else 22.sp,
                    shadow = textShadow,
                ),
                textAlign = TextAlign.Center,
                maxLines = if (centeredLandscape) 2 else if (compactMode) 3 else 4,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Scramble", rawScramble))
                        onShowMessage("Scramble copied")
                    }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
                    .testTag("main_scramble_text"),
            )

            if (settings.showCubeNet && !centeredLandscape) {
                Spacer(modifier = Modifier.width(8.dp))
                CubeNetPreview(
                    puzzleType = activePuzzle,
                    scramble = rawScramble,
                    onClick = onExpandNet,
                    modifier = Modifier
                        .size(
                            width = if (compactMode) 68.dp else 82.dp,
                            height = if (compactMode) 50.dp else 60.dp,
                        )
                        .padding(2.dp),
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
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (settings.multiPhaseCount > 1) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showPhaseMenu = true }
                                .testTag("quick_multiphase_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = "Multiphase split mode",
                                    tint = if (settings.multiPhaseCount > 1) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = if (settings.multiPhaseCount > 1) "${settings.multiPhaseCount}P" else "1P",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (settings.multiPhaseCount > 1) {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showPhaseMenu,
                            onDismissRequest = { showPhaseMenu = false },
                        ) {
                            listOf(
                                1 to "Off (Single Timer)",
                                2 to "2-Phase (F2L / LL)",
                                3 to "3-Phase (Cross / F2L / LL)",
                                4 to "4-Phase (Cross / F2L / OLL / PLL)",
                            ).forEach { (count, title) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = title,
                                            fontWeight = if (settings.multiPhaseCount == count) FontWeight.Bold else FontWeight.Normal,
                                            color = if (settings.multiPhaseCount == count) NeonCyan else MaterialTheme.colorScheme.onSurface,
                                        )
                                    },
                                    onClick = {
                                        onSelectMultiPhase(count)
                                        showPhaseMenu = false
                                    },
                                )
                            }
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
                            .size(34.dp)
                            .testTag("refresh_scramble_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "New scramble",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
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
    pbSolve: CubeSolveEntity?,
    ghostTargetMs: Long?,
    isZen: Boolean,
    onPadPressDown: () -> Unit,
    onPadRelease: () -> Unit,
    onPadTouchCancel: () -> Unit,
    onCancelInspection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val holdArcProgress by animateFloatAsState(
        targetValue = timerState.holdProgress,
        animationSpec = tween(40),
        label = "hold_arc",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 130.dp)
            .background(Color.Transparent)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPadPressDown()
                    val up = waitForUpOrCancellation()
                    if (up != null) {
                        onPadRelease()
                    } else {
                        onPadTouchCancel()
                    }
                }
            }
            .testTag("timer_touch_arena"),
        contentAlignment = Alignment.Center,
    ) {
        val arenaWidthDp = maxWidth
        val arenaHeightDp = maxHeight
        val isShortArena = arenaHeightDp < 195.dp

        // Transparent arena with atmospheric radial glow when holding/ready/solving and zero borders
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val auraRadius = maxOf(w, h) * 0.58f
            val rgbCount = settings.rgbPreset.colors.size.coerceAtLeast(1)
            val colorIdx = ((rgbPhase * rgbCount).toInt()).coerceIn(0, rgbCount - 1)
            val activeAura = settings.rgbPreset.colors[colorIdx]

            when (timerState.phase) {
                TimerPhase.HOLDING -> {
                    val intensity = 0.22f + holdArcProgress * 0.26f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonRed.copy(alpha = intensity),
                                NeonRed.copy(alpha = intensity * 0.45f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = auraRadius * (0.75f + holdArcProgress * 0.35f),
                        ),
                        radius = auraRadius * (0.75f + holdArcProgress * 0.35f),
                        center = Offset(cx, cy),
                    )
                }
                TimerPhase.READY -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonLime.copy(alpha = 0.42f),
                                NeonLime.copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                            center = Offset(cx, cy),
                            radius = auraRadius * 1.05f,
                        ),
                        radius = auraRadius * 1.05f,
                        center = Offset(cx, cy),
                    )
                }
                TimerPhase.INSPECTION -> {
                    val remMs = timerState.inspectionRemainingMs.coerceAtLeast(0L)
                    val glowColor = when {
                        remMs <= 3_000L -> NeonRed
                        remMs <= 7_000L -> NeonAmber
                        else -> NeonCyan
                    }
                    // Borderless inspection: soft radial glow only, no perimeter border
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = auraRadius * 0.85f,
                        ),
                        radius = auraRadius * 0.85f,
                        center = Offset(cx, cy),
                    )
                }
                TimerPhase.RUNNING -> {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(activeAura.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = auraRadius,
                        ),
                        radius = auraRadius,
                        center = Offset(cx, cy),
                    )
                }
                else -> Unit
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = if (isShortArena) 8.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(if (isShortArena) 4.dp else 8.dp, Alignment.CenterVertically),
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
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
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
                    val inspectFontSp = minOf(
                        timerFontSize.value,
                        arenaHeightDp.value * 0.36f,
                    ).coerceIn(38f, 80f).sp

                    RgbText(
                        text = displayStr,
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        overrideColor = inspectColor,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = inspectFontSp,
                            fontFamily = JetBrainsMonoFamily,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "HOLD TO READY • RELEASE TO START",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                            if (settings.hideTimeWhileRunning) {
                                "SOLVING"
                            } else {
                                TimeFormatter.formatRaw(timerState.displayTimeMs, settings.threeDecimals)
                            }
                        TimerPhase.STOPPED ->
                            TimeFormatter.formatMillis(
                                timerState.displayTimeMs,
                                settings.threeDecimals,
                                timerState.lastSolvePenalty,
                            )
                    }

                    val charScale = when {
                        formattedTime.length >= 8 -> 0.72f
                        formattedTime.length >= 6 -> 0.84f
                        else -> 1.0f
                    }
                    val adaptiveFontSize = (minOf(
                        timerFontSize.value,
                        arenaWidthDp.value * 0.21f,
                        arenaHeightDp.value * 0.42f,
                    ) * charScale).coerceIn(34f, 84f).sp

                    val overrideDigitColor = when (timerState.phase) {
                        TimerPhase.HOLDING -> NeonRed
                        TimerPhase.READY -> NeonLime
                        else -> null
                    }

                    RgbText(
                        text = formattedTime,
                        preset = settings.rgbPreset,
                        phase = rgbPhase,
                        overrideColor = overrideDigitColor,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = adaptiveFontSize,
                            fontFamily = JetBrainsMonoFamily,
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        spanPx = 760f,
                    )

                    if (timerState.phase == TimerPhase.RUNNING && settings.showGhostPace && !settings.hideTimeWhileRunning) {
                        val ghostRace = SolveAnalyzer.computeGhostRace(
                            pbSolve = pbSolve,
                            elapsedMs = timerState.displayTimeMs,
                            currentSplitsMs = timerState.currentSplitsMs,
                            phaseLabels = shortPhaseLabelsForCount(settings.multiPhaseCount),
                            liveBleMoveCount = timerState.liveBleMoveCount,
                        )
                        if (ghostRace != null) {
                            val barColor = if (ghostRace.isAhead) NeonLime else NeonRed
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .testTag("ghost_race_panel"),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "GHOST PB ${TimeFormatter.formatRaw(ghostRace.pbEffectiveMs, settings.threeDecimals)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = barColor.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = ghostRace.deltaText,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = barColor,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp),
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.14f),
                                        cornerRadius = CornerRadius(h / 2f, h / 2f),
                                        size = Size(w, h),
                                    )
                                    drawRoundRect(
                                        color = barColor,
                                        cornerRadius = CornerRadius(h / 2f, h / 2f),
                                        size = Size((w * ghostRace.pbFraction).coerceIn(0f, w), h),
                                    )
                                    // Draw PB split checkpoint tick markers
                                    ghostRace.checkpoints.forEachIndexed { idx, cp ->
                                        if (idx < ghostRace.checkpoints.lastIndex && ghostRace.pbEffectiveMs > 0L) {
                                            val x = (cp.pbCumulativeMs.toFloat() / ghostRace.pbEffectiveMs.toFloat())
                                                .coerceIn(0.02f, 0.98f) * w
                                            drawLine(
                                                color = NeonCyan,
                                                start = Offset(x, 0f),
                                                end = Offset(x, h),
                                                strokeWidth = 2.dp.toPx(),
                                            )
                                        }
                                    }
                                }
                                if (ghostRace.pbMoveCount != null && timerState.liveBleMoveCount > 0) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = "Smart Cube: ${timerState.liveBleMoveCount} moves vs PB ${ghostRace.pbMoveCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan,
                                        maxLines = 1,
                                    )
                                }
                            }
                        } else if (ghostTargetMs != null && ghostTargetMs > 0L) {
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
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = if (ahead) {
                                        "Target ${TimeFormatter.formatRaw(ghostTargetMs, false)}"
                                    } else {
                                        "+${TimeFormatter.formatRaw(timerState.displayTimeMs - ghostTargetMs, false)} vs target"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ahead) NeonLime else NeonAmber,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (timerState.phase == TimerPhase.RUNNING && settings.multiPhaseCount > 1) {
                        val phaseNames = phaseLabelsForCount(settings.multiPhaseCount)
                        val currentIdx = timerState.currentSplitsMs.size
                        val currentPhaseMs = (timerState.displayTimeMs - timerState.currentSplitsMs.sum()).coerceAtLeast(0L)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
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
                                        text = when {
                                            recorded != null -> "$label ${TimeFormatter.formatRaw(recorded, false)}"
                                            isCurrent -> "$label ${TimeFormatter.formatRaw(currentPhaseMs, false)}"
                                            else -> label
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (currentIdx < phaseNames.size - 1) {
                                "Tap anywhere for next split (${currentIdx + 1}/${phaseNames.size})"
                            } else {
                                "Tap anywhere to finish solve"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonCyan,
                            maxLines = 1,
                        )
                    } else {
                        val hintText = when (timerState.phase) {
                            TimerPhase.IDLE, TimerPhase.STOPPED ->
                                when {
                                    settings.inspectionEnabled && timerState.isPressingForInspection ->
                                        "Release to start 15s inspection"
                                    settings.inspectionEnabled ->
                                        "Tap anywhere for 15s WCA inspection"
                                    else ->
                                        "Hold anywhere to ready"
                                }
                            TimerPhase.HOLDING -> "Wait for green..."
                            TimerPhase.READY -> "Release to start!"
                            TimerPhase.RUNNING -> "Tap anywhere to stop"
                            TimerPhase.INSPECTION -> ""
                        }
                        Text(
                            text = hintText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when (timerState.phase) {
                                TimerPhase.READY -> NeonLime
                                TimerPhase.HOLDING -> NeonRed
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (timerState.phase == TimerPhase.STOPPED && timerState.lastSolveSplitsMs.size > 1) {
                        val labels = shortPhaseLabelsForCount(timerState.lastSolveSplitsMs.size)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            timerState.lastSolveSplitsMs.forEachIndexed { i, split ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                ) {
                                    Text(
                                        text = "${labels.getOrElse(i) { "P${i + 1}" }} ${TimeFormatter.formatRaw(split, false)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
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
    onReplayLastSolve: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
        if (onReplayLastSolve != null) {
            FilterChip(
                selected = false,
                onClick = onReplayLastSolve,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = NeonCyan,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("Replay", fontWeight = FontWeight.SemiBold) },
                modifier = Modifier.testTag("replay_last_solve_button"),
            )
        }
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
    compact: Boolean = false,
) {
    val useRgbStats = settings.rgbScope != RgbScope.TIMER_ONLY
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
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

@Composable
internal fun LandscapeRightStatsColumn(
    solves: List<CubeSolveEntity>,
    bestSingleMs: Long?,
    stats: SessionStats,
    settings: TimerSettings,
    rgbPhase: Float,
    onSelectSolve: (CubeSolveEntity) -> Unit,
    onOpenHistoryTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val useRgbStats = settings.rgbScope != RgbScope.TIMER_ONLY
    Column(
        modifier = modifier
            .background(Color.Transparent)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        // Key averages (no background)
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

        // Recent solves (no background)
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.testTag("timer_history_list"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = "Recent solves",
                    tint = NeonCyan,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "RECENT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "All (${solves.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = NeonCyan,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenHistoryTab)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("view_all_history_button"),
                )
            }
            if (solves.isEmpty()) {
                Text(
                    text = "No solves yet",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(solves.take(10), key = { _, item -> item.id }) { idx, solve ->
                        val penalty = SolvePenalty.fromName(solve.penalty)
                        val eff = StatsCalculator.effectiveTimeMs(solve.rawTimeMs, penalty)
                        val isPb = eff != null && bestSingleMs != null && eff == bestSingleMs
                        val timeText = TimeFormatter.formatMillis(
                            solve.rawTimeMs,
                            settings.threeDecimals,
                            penalty,
                        )
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSelectSolve(solve) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("recent_solve_chip_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (isPb) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = "Personal Best",
                                    tint = NeonAmber,
                                    modifier = Modifier.size(11.dp),
                                )
                            }
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                ),
                                color = when (penalty) {
                                    SolvePenalty.DNF -> NeonRed
                                    SolvePenalty.PLUS_TWO -> NeonAmber
                                    else -> if (isPb) NeonLime else MaterialTheme.colorScheme.onSurface
                                },
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CompactRecentSolvesBar(
    solves: List<CubeSolveEntity>,
    bestSingleMs: Long?,
    settings: TimerSettings,
    onSelectSolve: (CubeSolveEntity) -> Unit,
    onOpenHistoryTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .testTag("timer_history_list"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Icons.Default.History,
            contentDescription = "Recent solves",
            tint = NeonCyan,
            modifier = Modifier.size(14.dp),
        )

        if (solves.isEmpty()) {
            Text(
                text = "No solves yet",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                itemsIndexed(solves.take(15), key = { _, item -> item.id }) { idx, solve ->
                    val penalty = SolvePenalty.fromName(solve.penalty)
                    val eff = StatsCalculator.effectiveTimeMs(solve.rawTimeMs, penalty)
                    val isPb = eff != null && bestSingleMs != null && eff == bestSingleMs
                    val solveNum = solves.size - idx
                    val timeText = TimeFormatter.formatMillis(
                        solve.rawTimeMs,
                        settings.threeDecimals,
                        penalty,
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onSelectSolve(solve) }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("recent_solve_chip_$idx"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        if (isPb) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Personal Best",
                                tint = NeonAmber,
                                modifier = Modifier.size(11.dp),
                            )
                        } else {
                            Text(
                                text = "#$solveNum",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            ),
                            color = when (penalty) {
                                SolvePenalty.DNF -> NeonRed
                                SolvePenalty.PLUS_TWO -> NeonAmber
                                else -> if (isPb) NeonLime else MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Text(
            text = "All (${solves.size})",
            style = MaterialTheme.typography.labelSmall,
            color = NeonCyan,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onOpenHistoryTab)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("view_all_history_button"),
        )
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
        Spacer(modifier = Modifier.height(1.dp))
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
