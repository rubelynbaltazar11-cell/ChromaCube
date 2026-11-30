package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.RgbPreset
import com.example.ui.theme.RgbScope
import com.example.ui.theme.RgbSpeed
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "chromacube_settings")

enum class OrientationMode(val displayName: String) {
    AUTO("Auto"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape");

    companion object {
        fun fromName(name: String): OrientationMode =
            entries.firstOrNull { it.name == name } ?: AUTO
    }
}

enum class WallpaperMode(val displayName: String, val subtitle: String) {
    LIVE_RGB("Live RGB", "Animated spectrum waves & rotating 3D cube"),
    STATIC_GLOW("Static Glow", "Fixed ambient RGB glow (no motion)"),
    GALLERY("Gallery", "Custom photo from your device gallery"),
    VIDEO("Video", "Looping video wallpaper from your device gallery"),
    SOLID("Solid Clean", "Flat minimal background, wallpaper off");

    companion object {
        fun fromName(name: String): WallpaperMode =
            entries.firstOrNull { it.name == name } ?: LIVE_RGB
    }
}

data class TimerSettings(
    val rgbPreset: RgbPreset = RgbPreset.SPECTRUM,
    val rgbSpeed: RgbSpeed = RgbSpeed.NORMAL,
    val rgbScope: RgbScope = RgbScope.TIMER_AND_STATS,
    val holdDelayMs: Long = 300L,
    val inspectionEnabled: Boolean = true,
    val inspectionAlertsEnabled: Boolean = true,
    val threeDecimals: Boolean = false,
    val multiPhaseCount: Int = 1,
    val hapticsEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val darkMode: Boolean = true,
    val activeSessionId: String = "sess_main_3x3",
    val showCubeNet: Boolean = true,
    val showGhostPace: Boolean = true,
    val liveWallpaperEnabled: Boolean = true,
    val wallpaperMode: WallpaperMode = WallpaperMode.LIVE_RGB,
    val customWallpaperPath: String = "",
    val customVideoWallpaperPath: String = "",
    val galleryWallpaperDim: Float = 0.45f,
    val orientationMode: OrientationMode = OrientationMode.AUTO,
    val hideTimeWhileRunning: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val bluetoothAutoTimer: Boolean = true,
    val completedAcademySteps: Set<String> = emptySet(),
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val RGB_PRESET = stringPreferencesKey("rgb_preset")
        val RGB_SPEED = stringPreferencesKey("rgb_speed")
        val RGB_SCOPE = stringPreferencesKey("rgb_scope")
        val HOLD_DELAY_MS = longPreferencesKey("hold_delay_ms")
        val INSPECTION_ENABLED = booleanPreferencesKey("inspection_enabled")
        val INSPECTION_ALERTS = booleanPreferencesKey("inspection_alerts")
        val THREE_DECIMALS = booleanPreferencesKey("three_decimals")
        val MULTI_PHASE_COUNT = intPreferencesKey("multi_phase_count")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val ACTIVE_SESSION_DOC_ID = stringPreferencesKey("active_session_doc_id")
        val SHOW_CUBE_NET = booleanPreferencesKey("show_cube_net")
        val SHOW_GHOST_PACE = booleanPreferencesKey("show_ghost_pace")
        val LIVE_WALLPAPER_ENABLED = booleanPreferencesKey("live_wallpaper_enabled")
        val WALLPAPER_MODE = stringPreferencesKey("wallpaper_mode")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_VIDEO_WALLPAPER_PATH = stringPreferencesKey("custom_video_wallpaper_path")
        val GALLERY_WALLPAPER_DIM = floatPreferencesKey("gallery_wallpaper_dim")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val HIDE_TIME_WHILE_RUNNING = booleanPreferencesKey("hide_time_while_running")
        val BLUETOOTH_ENABLED = booleanPreferencesKey("bluetooth_enabled")
        val BLUETOOTH_AUTO_TIMER = booleanPreferencesKey("bluetooth_auto_timer")
        val COMPLETED_ACADEMY_STEPS = stringSetPreferencesKey("completed_academy_steps")
    }

    val settingsFlow: Flow<TimerSettings> = context.dataStore.data.map { prefs ->
        val legacyLive = prefs[Keys.LIVE_WALLPAPER_ENABLED] ?: true
        val customPath = prefs[Keys.CUSTOM_WALLPAPER_PATH] ?: ""
        val customVideoPath = prefs[Keys.CUSTOM_VIDEO_WALLPAPER_PATH] ?: ""
        val rawWallpaperMode = prefs[Keys.WALLPAPER_MODE]?.let {
            WallpaperMode.fromName(it)
        } ?: if (legacyLive) WallpaperMode.LIVE_RGB else WallpaperMode.SOLID
        val resolvedWallpaperMode = when {
            rawWallpaperMode == WallpaperMode.GALLERY && customPath.isBlank() -> WallpaperMode.LIVE_RGB
            rawWallpaperMode == WallpaperMode.VIDEO && customVideoPath.isBlank() -> WallpaperMode.LIVE_RGB
            else -> rawWallpaperMode
        }

        TimerSettings(
            rgbPreset = prefs[Keys.RGB_PRESET]?.let { name ->
                RgbPreset.entries.firstOrNull { it.name == name }
            } ?: RgbPreset.SPECTRUM,
            rgbSpeed = prefs[Keys.RGB_SPEED]?.let { name ->
                RgbSpeed.entries.firstOrNull { it.name == name }
            } ?: RgbSpeed.NORMAL,
            rgbScope = prefs[Keys.RGB_SCOPE]?.let { name ->
                RgbScope.entries.firstOrNull { it.name == name }
            } ?: RgbScope.TIMER_AND_STATS,
            holdDelayMs = prefs[Keys.HOLD_DELAY_MS] ?: 300L,
            inspectionEnabled = prefs[Keys.INSPECTION_ENABLED] ?: true,
            inspectionAlertsEnabled = prefs[Keys.INSPECTION_ALERTS] ?: true,
            threeDecimals = prefs[Keys.THREE_DECIMALS] ?: false,
            multiPhaseCount = prefs[Keys.MULTI_PHASE_COUNT] ?: 1,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            activeSessionId = prefs[Keys.ACTIVE_SESSION_DOC_ID] ?: "sess_main_3x3",
            showCubeNet = prefs[Keys.SHOW_CUBE_NET] ?: true,
            showGhostPace = prefs[Keys.SHOW_GHOST_PACE] ?: true,
            liveWallpaperEnabled = resolvedWallpaperMode == WallpaperMode.LIVE_RGB,
            wallpaperMode = resolvedWallpaperMode,
            customWallpaperPath = customPath,
            customVideoWallpaperPath = customVideoPath,
            galleryWallpaperDim = (prefs[Keys.GALLERY_WALLPAPER_DIM] ?: 0.45f).coerceIn(0f, 0.85f),
            orientationMode = prefs[Keys.ORIENTATION_MODE]?.let {
                OrientationMode.fromName(it)
            } ?: OrientationMode.AUTO,
            hideTimeWhileRunning = prefs[Keys.HIDE_TIME_WHILE_RUNNING] ?: false,
            bluetoothEnabled = prefs[Keys.BLUETOOTH_ENABLED] ?: false,
            bluetoothAutoTimer = prefs[Keys.BLUETOOTH_AUTO_TIMER] ?: true,
            completedAcademySteps = prefs[Keys.COMPLETED_ACADEMY_STEPS] ?: emptySet(),
        )
    }

    suspend fun updateRgbPreset(preset: RgbPreset) {
        context.dataStore.edit { it[Keys.RGB_PRESET] = preset.name }
    }

    suspend fun updateRgbSpeed(speed: RgbSpeed) {
        context.dataStore.edit { it[Keys.RGB_SPEED] = speed.name }
    }

    suspend fun updateRgbScope(scope: RgbScope) {
        context.dataStore.edit { it[Keys.RGB_SCOPE] = scope.name }
    }

    suspend fun updateHoldDelay(delayMs: Long) {
        context.dataStore.edit { it[Keys.HOLD_DELAY_MS] = delayMs }
    }

    suspend fun updateInspectionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INSPECTION_ENABLED] = enabled }
    }

    suspend fun updateInspectionAlerts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.INSPECTION_ALERTS] = enabled }
    }

    suspend fun updateThreeDecimals(enabled: Boolean) {
        context.dataStore.edit { it[Keys.THREE_DECIMALS] = enabled }
    }

    suspend fun updateMultiPhaseCount(count: Int) {
        context.dataStore.edit { it[Keys.MULTI_PHASE_COUNT] = count }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateSfxEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SFX_ENABLED] = enabled }
    }

    suspend fun updateKeepScreenOn(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun updateActiveSessionId(sessionId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_SESSION_DOC_ID] = sessionId }
    }

    suspend fun updateShowCubeNet(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_CUBE_NET] = show }
    }

    suspend fun updateShowGhostPace(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_GHOST_PACE] = show }
    }

    suspend fun updateLiveWallpaperEnabled(enabled: Boolean) {
        val nextMode = if (enabled) WallpaperMode.LIVE_RGB else WallpaperMode.STATIC_GLOW
        context.dataStore.edit {
            it[Keys.LIVE_WALLPAPER_ENABLED] = enabled
            it[Keys.WALLPAPER_MODE] = nextMode.name
        }
    }

    suspend fun updateWallpaperMode(mode: WallpaperMode) {
        context.dataStore.edit {
            it[Keys.WALLPAPER_MODE] = mode.name
            it[Keys.LIVE_WALLPAPER_ENABLED] = (mode == WallpaperMode.LIVE_RGB)
        }
    }

    suspend fun updateCustomWallpaper(path: String, activate: Boolean = true) {
        context.dataStore.edit {
            it[Keys.CUSTOM_WALLPAPER_PATH] = path
            if (activate && path.isNotBlank()) {
                it[Keys.WALLPAPER_MODE] = WallpaperMode.GALLERY.name
                it[Keys.LIVE_WALLPAPER_ENABLED] = false
            }
        }
    }

    suspend fun clearCustomWallpaper() {
        context.dataStore.edit {
            it.remove(Keys.CUSTOM_WALLPAPER_PATH)
            val current = it[Keys.WALLPAPER_MODE]
            if (current == WallpaperMode.GALLERY.name) {
                it[Keys.WALLPAPER_MODE] = WallpaperMode.LIVE_RGB.name
                it[Keys.LIVE_WALLPAPER_ENABLED] = true
            }
        }
    }

    suspend fun updateCustomVideoWallpaper(path: String, activate: Boolean = true) {
        context.dataStore.edit {
            it[Keys.CUSTOM_VIDEO_WALLPAPER_PATH] = path
            if (activate && path.isNotBlank()) {
                it[Keys.WALLPAPER_MODE] = WallpaperMode.VIDEO.name
                it[Keys.LIVE_WALLPAPER_ENABLED] = false
            }
        }
    }

    suspend fun clearCustomVideoWallpaper() {
        context.dataStore.edit {
            it.remove(Keys.CUSTOM_VIDEO_WALLPAPER_PATH)
            val current = it[Keys.WALLPAPER_MODE]
            if (current == WallpaperMode.VIDEO.name) {
                it[Keys.WALLPAPER_MODE] = WallpaperMode.LIVE_RGB.name
                it[Keys.LIVE_WALLPAPER_ENABLED] = true
            }
        }
    }

    suspend fun updateGalleryWallpaperDim(dim: Float) {
        context.dataStore.edit { it[Keys.GALLERY_WALLPAPER_DIM] = dim.coerceIn(0f, 0.85f) }
    }

    suspend fun updateOrientationMode(mode: OrientationMode) {
        context.dataStore.edit { it[Keys.ORIENTATION_MODE] = mode.name }
    }

    suspend fun updateHideTimeWhileRunning(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HIDE_TIME_WHILE_RUNNING] = enabled }
    }

    suspend fun updateBluetoothEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BLUETOOTH_ENABLED] = enabled }
    }

    suspend fun updateBluetoothAutoTimer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BLUETOOTH_AUTO_TIMER] = enabled }
    }

    suspend fun toggleAcademyStepCompleted(stepId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.COMPLETED_ACADEMY_STEPS]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(stepId)) {
                current.remove(stepId)
            }
            prefs[Keys.COMPLETED_ACADEMY_STEPS] = current
        }
    }
}
