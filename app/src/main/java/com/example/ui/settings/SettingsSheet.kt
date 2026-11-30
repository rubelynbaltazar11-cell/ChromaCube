package com.example.ui.settings

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ImportExport
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.CubeSessionEntity
import com.example.data.preferences.OrientationMode
import com.example.data.preferences.TimerSettings
import com.example.data.preferences.WallpaperMode
import com.example.domain.PuzzleType
import com.example.ui.components.RgbText
import com.example.ui.components.rememberGalleryImageBitmap
import com.example.ui.components.rgbBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NeonRed
import com.example.ui.theme.RgbPreset
import com.example.ui.theme.RgbScope
import com.example.ui.theme.RgbSpeed

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    settings: TimerSettings,
    sessions: List<CubeSessionEntity>,
    activeSession: CubeSessionEntity?,
    rgbPhase: Float,
    onDismiss: () -> Unit,
    onSelectRgbPreset: (RgbPreset) -> Unit,
    onSelectRgbSpeed: (RgbSpeed) -> Unit,
    onSelectRgbScope: (RgbScope) -> Unit,
    onSelectHoldDelay: (Long) -> Unit,
    onToggleInspection: (Boolean) -> Unit,
    onToggleInspectionAlerts: (Boolean) -> Unit,
    onToggleThreeDecimals: (Boolean) -> Unit,
    onSelectMultiPhase: (Int) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onPreviewSwordStartSfx: () -> Unit,
    onPreviewPbSlashSfx: () -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onToggleGhostPace: (Boolean) -> Unit,
    onToggleHideTimeWhileRunning: (Boolean) -> Unit,
    onToggleLiveWallpaper: (Boolean) -> Unit,
    onSelectWallpaperMode: (WallpaperMode) -> Unit,
    onPickGalleryWallpaper: (Uri) -> Unit,
    onClearGalleryWallpaper: () -> Unit,
    onPickVideoWallpaper: (Uri) -> Unit,
    onClearVideoWallpaper: () -> Unit,
    onChangeGalleryDim: (Float) -> Unit,
    onSelectOrientation: (OrientationMode) -> Unit,
    onToggleBluetoothEnabled: (Boolean) -> Unit,
    onOpenBluetoothSheet: () -> Unit,
    onOpenCsTimerTransfer: () -> Unit,
    onSetSystemLiveWallpaper: () -> Unit,
    onRenameSession: (CubeSessionEntity, String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearCurrentSession: () -> Unit,
) {
    BackHandler(onBack = onDismiss)

    var showClearConfirm by remember { mutableStateOf(false) }
    var renamingSession by remember { mutableStateOf<CubeSessionEntity?>(null) }
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPickGalleryWallpaper(uri)
        }
    }
    val launchGalleryPicker = {
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onPickVideoWallpaper(uri)
        }
    }
    val launchVideoPicker = {
        videoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
        )
    }
    val galleryPreviewBitmap = rememberGalleryImageBitmap(
        imagePath = settings.customWallpaperPath,
        maxDimensionPx = 256,
    )

    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                RgbText(
                    text = stringResource(R.string.settings_title),
                    preset = settings.rgbPreset,
                    phase = rgbPhase,
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            // Live RGB Preview Banner
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .rgbBorder(settings.rgbPreset, rgbPhase, RoundedCornerShape(18.dp), 1.5.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        RgbText(
                            text = "08.42",
                            preset = settings.rgbPreset,
                            phase = rgbPhase,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 44.sp,
                            ),
                        )
                        Text(
                            text = "${settings.rgbPreset.displayName} • ${settings.rgbSpeed.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // RGB Theme Selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        SectionHeader("Timer RGB Theme")
                    }
                    TextButton(
                        onClick = {
                            val entries = RgbPreset.entries
                            val next = entries[(entries.indexOf(settings.rgbPreset) + 1) % entries.size]
                            onSelectRgbPreset(next)
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("cycle_rgb_theme_button"),
                    ) {
                        Text("Next Palette")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RgbPreset.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { preset ->
                                val selected = settings.rgbPreset == preset
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = if (selected) 0.92f else 0.45f,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .then(
                                            if (selected) {
                                                Modifier.rgbBorder(
                                                    preset,
                                                    rgbPhase,
                                                    RoundedCornerShape(14.dp),
                                                    1.8.dp,
                                                )
                                            } else {
                                                Modifier.border(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline,
                                                    RoundedCornerShape(14.dp),
                                                )
                                            }
                                        )
                                        .clickable { onSelectRgbPreset(preset) }
                                        .testTag("rgb_preset_${preset.name.lowercase()}"),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            RgbText(
                                                text = preset.displayName,
                                                preset = preset,
                                                phase = rgbPhase,
                                                enabled = selected,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (selected) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = "Active theme",
                                                    tint = preset.primaryAccent,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(Brush.horizontalGradient(preset.colors)),
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // RGB Speed & Scope
            item {
                SectionHeader("RGB Animation Speed")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RgbSpeed.entries.forEach { speed ->
                        FilterChip(
                            selected = settings.rgbSpeed == speed,
                            onClick = { onSelectRgbSpeed(speed) },
                            label = { Text(speed.displayName) },
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                SectionHeader("Apply RGB Gradient To")
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RgbScope.entries.forEach { scope ->
                        FilterChip(
                            selected = settings.rgbScope == scope,
                            onClick = { onSelectRgbScope(scope) },
                            label = { Text(scope.displayName) },
                        )
                    }
                }
            }

            item { HorizontalDivider() }

            // Timer & WCA Settings
            item {
                SectionHeader("Timer & WCA Rules")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Hold-to-Ready Delay",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0L to "Instant", 300L to "0.30s", 550L to "0.55s").forEach { (ms, label) ->
                        FilterChip(
                            selected = settings.holdDelayMs == ms,
                            onClick = { onSelectHoldDelay(ms) },
                            label = { Text(label) },
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Multi-Phase Splits",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        1 to "Off",
                        2 to "2-Phase",
                        3 to "3-Phase",
                        4 to "4-Phase CFOP",
                    ).forEach { (cnt, label) ->
                        FilterChip(
                            selected = settings.multiPhaseCount == cnt,
                            onClick = { onSelectMultiPhase(cnt) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("settings_multiphase_$cnt"),
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    title = "WCA 15s Inspection",
                    subtitle = "15s countdown before solve (+2 / DNF enforced)",
                    checked = settings.inspectionEnabled,
                    onCheckedChange = onToggleInspection,
                )
                ToggleRow(
                    title = "8s / 12s Inspection Alerts",
                    subtitle = "Spoken voice alert at 8s ('Eight seconds') & 12s + haptics",
                    checked = settings.inspectionAlertsEnabled,
                    onCheckedChange = onToggleInspectionAlerts,
                )
                ToggleRow(
                    title = "3 Decimal Precision (0.000)",
                    subtitle = "Show thousandths of a second",
                    checked = settings.threeDecimals,
                    onCheckedChange = onToggleThreeDecimals,
                )
                ToggleRow(
                    title = "Haptic Feedback",
                    subtitle = "Tactile pulse on ready, split, and stop",
                    checked = settings.hapticsEnabled,
                    onCheckedChange = onToggleHaptics,
                )
                ToggleRow(
                    title = "Blade Sound Effects (SFX)",
                    subtitle = "Sword draw on timer start & sharp slash on beating a PB",
                    checked = settings.sfxEnabled,
                    onCheckedChange = onToggleSfx,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onPreviewSwordStartSfx,
                        modifier = Modifier.weight(1f).testTag("preview_sword_draw_sfx"),
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test Draw")
                    }
                    OutlinedButton(
                        onClick = onPreviewPbSlashSfx,
                        modifier = Modifier.weight(1f).testTag("preview_pb_slash_sfx"),
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Test Slash")
                    }
                }
                ToggleRow(
                    title = "Keep Screen On",
                    subtitle = "Prevent screen dim while timing",
                    checked = settings.keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                )
                ToggleRow(
                    title = "Hide Time While Solving",
                    subtitle = "Hide running digits while solving so you stay focused (everything else hides automatically)",
                    checked = settings.hideTimeWhileRunning,
                    onCheckedChange = onToggleHideTimeWhileRunning,
                )
                ToggleRow(
                    title = "Ghost Replay Race (Beat PB)",
                    subtitle = "Race your Personal Best with live split delta & phase checkpoints",
                    checked = settings.showGhostPace,
                    onCheckedChange = onToggleGhostPace,
                )
                ToggleRow(
                    title = "Obsidian Dark Mode",
                    subtitle = "High-contrast backdrop for RGB glow",
                    checked = settings.darkMode,
                    onCheckedChange = onToggleDarkMode,
                )
            }

            item { HorizontalDivider() }

            // Live Wallpaper & Landscape Orientation
            item {
                SectionHeader("Wallpaper & Display")
                Spacer(Modifier.height(6.dp))
                ToggleRow(
                    title = "Live Animated Wallpaper",
                    subtitle = "Toggle animated RGB waves & rotating 3D cube vs static/clean",
                    checked = settings.liveWallpaperEnabled,
                    onCheckedChange = onToggleLiveWallpaper,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Background Style",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    WallpaperMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.wallpaperMode == mode,
                            onClick = {
                                when {
                                    mode == WallpaperMode.GALLERY && settings.customWallpaperPath.isBlank() ->
                                        launchGalleryPicker()
                                    mode == WallpaperMode.VIDEO && settings.customVideoWallpaperPath.isBlank() ->
                                        launchVideoPicker()
                                    else -> onSelectWallpaperMode(mode)
                                }
                            },
                            label = { Text(mode.displayName) },
                            modifier = Modifier.testTag("wallpaper_mode_${mode.name.lowercase()}"),
                        )
                    }
                }
                Text(
                    text = settings.wallpaperMode.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))

                // Gallery Photo Wallpaper Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .size(52.dp)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(10.dp),
                                    ),
                            ) {
                                if (galleryPreviewBitmap != null) {
                                    Image(
                                        bitmap = galleryPreviewBitmap,
                                        contentDescription = "Selected gallery wallpaper preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PhotoLibrary,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (settings.customWallpaperPath.isNotBlank()) {
                                        "Custom Gallery Wallpaper"
                                    } else {
                                        "Use a Photo from Gallery"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (settings.customWallpaperPath.isNotBlank()) {
                                        if (settings.wallpaperMode == WallpaperMode.GALLERY) {
                                            "Active as app & live service backdrop"
                                        } else {
                                            "Saved — tap Gallery chip or pick a new image"
                                        }
                                    } else {
                                        "Pick any image cleanly with Android Photo Picker"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (settings.customWallpaperPath.isNotBlank()) {
                                IconButton(
                                    onClick = onClearGalleryWallpaper,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("clear_gallery_wallpaper_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove custom gallery wallpaper",
                                        tint = NeonRed,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = launchGalleryPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_gallery_wallpaper_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (settings.customWallpaperPath.isNotBlank()) {
                                    "Change Gallery Photo"
                                } else {
                                    "Choose from Gallery"
                                }
                            )
                        }

                        val showsCustomMediaDim =
                            (settings.wallpaperMode == WallpaperMode.GALLERY && settings.customWallpaperPath.isNotBlank()) ||
                                (settings.wallpaperMode == WallpaperMode.VIDEO && settings.customVideoWallpaperPath.isNotBlank())
                        if (showsCustomMediaDim) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Backdrop Dimming",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${(settings.galleryWallpaperDim * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Slider(
                                    value = settings.galleryWallpaperDim,
                                    onValueChange = onChangeGalleryDim,
                                    valueRange = 0f..0.85f,
                                    modifier = Modifier.testTag("gallery_dim_slider"),
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Gallery Video Wallpaper Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(14.dp),
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .size(52.dp)
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(10.dp),
                                    ),
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VideoLibrary,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (settings.customVideoWallpaperPath.isNotBlank()) {
                                        "Custom Video Wallpaper"
                                    } else {
                                        "Use a Video as Wallpaper"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (settings.customVideoWallpaperPath.isNotBlank()) {
                                        if (settings.wallpaperMode == WallpaperMode.VIDEO) {
                                            "Playing muted loop behind transparent timer"
                                        } else {
                                            "Saved — tap Video chip or pick a new clip"
                                        }
                                    } else {
                                        "Pick any gallery video (loops muted behind timer)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (settings.customVideoWallpaperPath.isNotBlank()) {
                                IconButton(
                                    onClick = onClearVideoWallpaper,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("clear_video_wallpaper_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove custom video wallpaper",
                                        tint = NeonRed,
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = launchVideoPicker,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_video_wallpaper_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoLibrary,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (settings.customVideoWallpaperPath.isNotBlank()) {
                                    "Change Video Wallpaper"
                                } else {
                                    "Choose Video from Gallery"
                                }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSetSystemLiveWallpaper,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("set_device_live_wallpaper_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Wallpaper,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Set Device RGB Live Wallpaper")
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.ScreenRotation,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Screen Orientation",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OrientationMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.orientationMode == mode,
                            onClick = { onSelectOrientation(mode) },
                            label = { Text(mode.displayName) },
                            modifier = Modifier.testTag("orientation_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            item { HorizontalDivider() }

            // Bluetooth Smart Cube & Timer
            item {
                SectionHeader("Bluetooth Smart Cube")
                Spacer(Modifier.height(4.dp))
                ToggleRow(
                    title = "Enable Bluetooth Cube Mode",
                    subtitle = "Connect BLE smart cubes & timers via Nearby Devices",
                    checked = settings.bluetoothEnabled,
                    onCheckedChange = onToggleBluetoothEnabled,
                )
                OutlinedButton(
                    onClick = onOpenBluetoothSheet,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_bluetooth_button"),
                ) {
                    Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan & Pair Bluetooth Cube")
                }
            }

            item { HorizontalDivider() }

            // Session Management & csTimer Backup
            item {
                SectionHeader("Manage Sessions & csTimer")
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onOpenCsTimerTransfer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_cstimer_button"),
                ) {
                    Icon(Icons.Default.ImportExport, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("csTimer Export / Import")
                }
                Spacer(Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    sessions.forEach { session ->
                        val pType = PuzzleType.fromName(session.puzzleType)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.name,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        text = pType.displayName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { renamingSession = session }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Rename session")
                                }
                                if (sessions.size > 1) {
                                    IconButton(onClick = { onDeleteSession(session.id) }) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Delete session",
                                            tint = NeonRed,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showClearConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonRed.copy(alpha = 0.16f),
                        contentColor = NeonRed,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Clear Solves in ${activeSession?.name ?: "Session"}")
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Solves?") },
            text = {
                Text("This removes all solves in ${activeSession?.name ?: "this session"}. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearCurrentSession()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonRed),
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            },
        )
    }

    renamingSession?.let { session ->
        var text by remember(session.id) { mutableStateOf(session.name) }
        AlertDialog(
            onDismissRequest = { renamingSession = null },
            title = { Text("Rename Session") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameSession(session, text)
                    renamingSession = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingSession = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
