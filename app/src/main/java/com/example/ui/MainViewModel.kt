package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bluetooth.BleCubeManager
import com.example.bluetooth.BleCubeUiState
import com.example.data.local.AlgProgressEntity
import com.example.data.local.CubeSessionEntity
import com.example.data.local.CubeSolveEntity
import com.example.data.local.LocalCubeRepository
import com.example.data.preferences.OrientationMode
import com.example.data.preferences.TimerSettings
import com.example.data.preferences.WallpaperMode
import com.example.domain.AlgStatus
import com.example.domain.PuzzleType
import com.example.domain.ScrambleGenerator
import com.example.domain.SessionStats
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.domain.StatsCalculator
import com.example.domain.Wca3x3ScrambleService
import com.example.ui.theme.RgbPreset
import com.example.ui.theme.RgbScope
import com.example.ui.theme.RgbSpeed
import com.example.wallpaper.GalleryWallpaperStorage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FeedbackController(val app: Application) {
    private val toneGenerator: ToneGenerator? = try {
        ToneGenerator(AudioManager.STREAM_MUSIC, 65)
    } catch (_: Throwable) {
        null
    }
    private val sfxEngine = SoundEffectsEngine().apply { preload() }
    @Volatile
    private var ttsReady = false
    private val tts: TextToSpeech? = try {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(app.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                try {
                    engine?.language = Locale.US
                    engine?.setSpeechRate(1.12f)
                    ttsReady = true
                } catch (_: Throwable) {
                    ttsReady = false
                }
            }
        }
        engine
    } catch (_: Throwable) {
        null
    }

    fun vibrateTick(durationMs: Long, enabled: Boolean) {
        if (!enabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                app.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                app.getSystemService(Vibrator::class.java)
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(
                        VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                    )
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun playAlertTone(toneType: Int) {
        try {
            toneGenerator?.startTone(toneType, 140)
        } catch (_: Throwable) {
        }
    }

    fun speakInspectionAlert(spokenText: String, fallbackToneType: Int) {
        val spoke = try {
            if (ttsReady && tts != null) {
                val res = tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "inspect_${spokenText.hashCode()}")
                res == TextToSpeech.SUCCESS
            } else {
                false
            }
        } catch (_: Throwable) {
            false
        }
        if (!spoke) {
            playAlertTone(fallbackToneType)
        }
    }

    fun playTimerStartSwordDraw(enabled: Boolean) {
        if (!enabled) return
        sfxEngine.playSwordDraw()
    }

    fun playPbSlash(enabled: Boolean) {
        if (!enabled) return
        sfxEngine.playPbSlash()
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
        }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        sfxEngine.release()
    }
}

enum class TimerPhase {
    IDLE,
    HOLDING,
    READY,
    INSPECTION,
    RUNNING,
    STOPPED,
}

data class TimerUiState(
    val phase: TimerPhase = TimerPhase.IDLE,
    val displayTimeMs: Long = 0L,
    val holdProgress: Float = 0f,
    val isPressingForInspection: Boolean = false,
    val inspectionRemainingMs: Long = 15_000L,
    val pendingInspectionPenalty: SolvePenalty = SolvePenalty.NONE,
    val currentScramble: String = "",
    val lastSolveId: String? = null,
    val lastSolvePenalty: SolvePenalty = SolvePenalty.NONE,
    val currentSplitsMs: List<Long> = emptyList(),
    val lastSolveSplitsMs: List<Long> = emptyList(),
    val liveBleMoveCount: Int = 0,
    val pbBanner: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: LocalCubeRepository,
    private val feedback: FeedbackController,
) : ViewModel() {

    private companion object {
        const val TAG = "ChromaMainVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val settings: StateFlow<TimerSettings> = repository.settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = TimerSettings(),
    )

    val sessions: StateFlow<List<CubeSessionEntity>> = repository.observeSessions()
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local sessions", error)
            _errorMessage.value = error.localizedMessage ?: "Failed to load sessions"
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val activeSession: StateFlow<CubeSessionEntity?> = combine(sessions, settings) { list, prefs ->
        list.firstOrNull { it.id == prefs.activeSessionId } ?: list.firstOrNull()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    val activePuzzleType: StateFlow<PuzzleType> = activeSession.map { session ->
        session?.let { PuzzleType.fromName(it.puzzleType) } ?: PuzzleType.CUBE_3X3
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = PuzzleType.CUBE_3X3,
    )

    val solves: StateFlow<List<CubeSolveEntity>> = activeSession
        .flatMapLatest { session ->
            val id = session?.id
            if (id.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeSolves(id)
            }
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing solves", error)
            _errorMessage.value = error.localizedMessage ?: "Failed to load solves"
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList(),
        )

    val sessionStats: StateFlow<SessionStats> = solves
        .map { list ->
            StatsCalculator.calculate(
                list.map { it.rawTimeMs to SolvePenalty.fromName(it.penalty) }
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = StatsCalculator.calculate(emptyList()),
        )

    val pbSolve: StateFlow<CubeSolveEntity?> = solves
        .map { list ->
            list.mapNotNull { solve ->
                val eff = StatsCalculator.effectiveTimeMs(
                    solve.rawTimeMs,
                    SolvePenalty.fromName(solve.penalty),
                )
                if (eff != null) eff to solve else null
            }.minByOrNull { it.first }?.second
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    val algProgress: StateFlow<Map<String, AlgProgressEntity>> = repository.observeAlgProgress()
        .map { list -> list.associateBy { it.id } }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing alg progress", error)
            emit(emptyMap())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyMap(),
        )

    private val bleManager = BleCubeManager(
        context = feedback.app.applicationContext,
        onSmartCubeActivity = { decodedMove -> onBluetoothCubeActivity(decodedMove) },
    )
    val bleState: StateFlow<BleCubeUiState> = bleManager.state

    private val _timerState = MutableStateFlow(
        TimerUiState(
            currentScramble = Wca3x3ScrambleService.generate3x3Scramble().notation
        )
    )
    val timerState: StateFlow<TimerUiState> = _timerState.asStateFlow()

    private var timerLoopJob: Job? = null
    private var holdJob: Job? = null
    private var inspectionJob: Job? = null
    private var pbDismissJob: Job? = null

    private var startNanos: Long = 0L
    private var lastSplitNanos: Long = 0L
    private var inspectionStartNanos: Long = 0L
    private var isInspectingForSolve: Boolean = false
    private var alerted8s = false
    private var alerted12s = false
    private val liveMoveLog = mutableListOf<String>()

    init {
        viewModelScope.launch {
            repository.ensureDefaultSessions()
                .onSuccess { defaultId ->
                    if (sessions.value.none { it.id == settings.value.activeSessionId }) {
                        repository.settingsStore.updateActiveSessionId(defaultId)
                    }
                }
                .onFailure { e ->
                    _errorMessage.value = e.localizedMessage ?: "Failed to initialize sessions"
                }
        }
        viewModelScope.launch {
            var previousPuzzle: PuzzleType? = null
            activePuzzleType.collect { puzzle ->
                if (previousPuzzle != puzzle) {
                    previousPuzzle = puzzle
                    generateNewScramble(puzzle)
                }
            }
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }

    fun generateNewScramble(puzzle: PuzzleType = activePuzzleType.value) {
        val next = ScrambleGenerator.generate(puzzle)
        _timerState.update { it.copy(currentScramble = next) }
    }

    fun setCustomScramble(scramble: String) {
        val cleaned = scramble.trim().replace(Regex("\\s+"), " ")
        if (cleaned.isNotEmpty()) {
            _timerState.update { it.copy(currentScramble = cleaned) }
        }
    }

    fun onPadPressDown() {
        val state = _timerState.value
        val prefs = settings.value

        when (state.phase) {
            TimerPhase.RUNNING -> {
                val nowNanos = SystemClock.elapsedRealtimeNanos()
                val splitMs = ((nowNanos - lastSplitNanos) / 1_000_000L).coerceAtLeast(1L)
                val nextSplits = state.currentSplitsMs + splitMs
                val targetPhases = prefs.multiPhaseCount.coerceIn(1, 4)

                if (nextSplits.size < targetPhases) {
                    lastSplitNanos = nowNanos
                    _timerState.update { it.copy(currentSplitsMs = nextSplits) }
                    feedback.vibrateTick(22L, prefs.hapticsEnabled)
                } else {
                    stopRunningSolve(nowNanos, nextSplits)
                }
            }
            TimerPhase.IDLE, TimerPhase.STOPPED -> {
                if (prefs.inspectionEnabled) {
                    // Cubic Timer style: tapping/releasing starts inspection immediately without red->green hold
                    isInspectingForSolve = false
                    _timerState.update {
                        it.copy(
                            isPressingForInspection = true,
                            holdProgress = 0f,
                            pbBanner = null,
                        )
                    }
                } else {
                    isInspectingForSolve = false
                    beginHoldToReady(prefs)
                }
            }
            TimerPhase.INSPECTION -> {
                // Cubic Timer style: holding during inspection turns RED -> GREEN, then release starts solve
                isInspectingForSolve = true
                beginHoldToReady(prefs)
            }
            TimerPhase.HOLDING, TimerPhase.READY -> Unit
        }
    }

    private fun beginHoldToReady(prefs: TimerSettings) {
        val delayMs = prefs.holdDelayMs
        if (delayMs <= 0L) {
            _timerState.update {
                it.copy(
                    phase = TimerPhase.READY,
                    holdProgress = 1f,
                    isPressingForInspection = false,
                    pbBanner = null,
                )
            }
            feedback.vibrateTick(28L, prefs.hapticsEnabled)
        } else {
            _timerState.update {
                it.copy(
                    phase = TimerPhase.HOLDING,
                    holdProgress = 0f,
                    isPressingForInspection = false,
                    pbBanner = null,
                )
            }
            holdJob?.cancel()
            holdJob = viewModelScope.launch {
                val begin = SystemClock.elapsedRealtime()
                while (true) {
                    val elapsed = SystemClock.elapsedRealtime() - begin
                    val frac = (elapsed.toFloat() / delayMs.toFloat()).coerceIn(0f, 1f)
                    if (frac >= 1f) {
                        _timerState.update {
                            it.copy(phase = TimerPhase.READY, holdProgress = 1f)
                        }
                        feedback.vibrateTick(30L, prefs.hapticsEnabled)
                        break
                    }
                    _timerState.update { it.copy(holdProgress = frac) }
                    delay(16L)
                }
            }
        }
    }

    fun onPadRelease() {
        val state = _timerState.value
        val prefs = settings.value

        if (state.isPressingForInspection && (state.phase == TimerPhase.IDLE || state.phase == TimerPhase.STOPPED)) {
            _timerState.update { it.copy(isPressingForInspection = false) }
            if (prefs.inspectionEnabled) {
                startInspection()
            }
            return
        }

        when (state.phase) {
            TimerPhase.HOLDING -> {
                holdJob?.cancel()
                val returnPhase = if (isInspectingForSolve) TimerPhase.INSPECTION else TimerPhase.IDLE
                _timerState.update { it.copy(phase = returnPhase, holdProgress = 0f) }
            }
            TimerPhase.READY -> {
                startRunningSolve()
            }
            else -> Unit
        }
    }

    fun onPadTouchCancel() {
        val state = _timerState.value
        if (state.isPressingForInspection) {
            _timerState.update { it.copy(isPressingForInspection = false) }
        }
        when (state.phase) {
            TimerPhase.HOLDING, TimerPhase.READY -> {
                holdJob?.cancel()
                val returnPhase = if (isInspectingForSolve) TimerPhase.INSPECTION else TimerPhase.IDLE
                _timerState.update { it.copy(phase = returnPhase, holdProgress = 0f) }
            }
            else -> Unit
        }
    }

    fun cancelInspectionOrReset() {
        holdJob?.cancel()
        inspectionJob?.cancel()
        timerLoopJob?.cancel()
        isInspectingForSolve = false
        liveMoveLog.clear()
        _timerState.update {
            it.copy(
                phase = TimerPhase.IDLE,
                holdProgress = 0f,
                isPressingForInspection = false,
                inspectionRemainingMs = 15_000L,
                pendingInspectionPenalty = SolvePenalty.NONE,
                currentSplitsMs = emptyList(),
                liveBleMoveCount = 0,
            )
        }
    }

    private fun startInspection() {
        inspectionJob?.cancel()
        isInspectingForSolve = true
        alerted8s = false
        alerted12s = false
        inspectionStartNanos = SystemClock.elapsedRealtimeNanos()
        _timerState.update {
            it.copy(
                phase = TimerPhase.INSPECTION,
                holdProgress = 0f,
                inspectionRemainingMs = 15_000L,
                pendingInspectionPenalty = SolvePenalty.NONE,
            )
        }
        inspectionJob = viewModelScope.launch {
            while (true) {
                val elapsedMs = (SystemClock.elapsedRealtimeNanos() - inspectionStartNanos) / 1_000_000L
                val remaining = 15_000L - elapsedMs
                val prefs = settings.value

                if (!alerted8s && elapsedMs >= 8_000L) {
                    alerted8s = true
                    if (prefs.inspectionAlertsEnabled) {
                        feedback.speakInspectionAlert("Eight seconds", ToneGenerator.TONE_PROP_BEEP)
                        feedback.vibrateTick(40L, prefs.hapticsEnabled)
                    }
                }
                if (!alerted12s && elapsedMs >= 12_000L) {
                    alerted12s = true
                    if (prefs.inspectionAlertsEnabled) {
                        feedback.speakInspectionAlert("Twelve seconds", ToneGenerator.TONE_PROP_BEEP2)
                        feedback.vibrateTick(70L, prefs.hapticsEnabled)
                    }
                }

                if (elapsedMs >= 17_000L) {
                    isInspectingForSolve = false
                    recordDnfFromInspection()
                    break
                } else {
                    val penalty = if (elapsedMs >= 15_000L) SolvePenalty.PLUS_TWO else SolvePenalty.NONE
                    _timerState.update {
                        it.copy(
                            inspectionRemainingMs = remaining,
                            pendingInspectionPenalty = penalty,
                        )
                    }
                }
                delay(40L)
            }
        }
    }

    private fun recordDnfFromInspection() {
        val session = activeSession.value
        val targetSessionId = session?.id ?: settings.value.activeSessionId.ifBlank { "sess_main_3x3" }
        val puzzle = session?.let { PuzzleType.fromName(it.puzzleType) } ?: activePuzzleType.value
        val scramble = _timerState.value.currentScramble
        viewModelScope.launch {
            repository.saveCompletedSolveTime(
                solveTimeMs = 0L,
                sessionId = targetSessionId,
                puzzleType = puzzle,
                penalty = SolvePenalty.DNF,
                scramble = scramble,
            ).onSuccess { id ->
                _timerState.update {
                    it.copy(
                        phase = TimerPhase.STOPPED,
                        displayTimeMs = 0L,
                        lastSolveId = id,
                        lastSolvePenalty = SolvePenalty.DNF,
                        lastSolveSplitsMs = emptyList(),
                        pendingInspectionPenalty = SolvePenalty.NONE,
                    )
                }
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to save inspection DNF"
            }
            generateNewScramble(puzzle)
        }
    }

    private fun startRunningSolve() {
        inspectionJob?.cancel()
        holdJob?.cancel()
        isInspectingForSolve = false
        liveMoveLog.clear()
        val now = SystemClock.elapsedRealtimeNanos()
        startNanos = now
        lastSplitNanos = now
        feedback.playTimerStartSwordDraw(settings.value.sfxEnabled)
        _timerState.update {
            it.copy(
                phase = TimerPhase.RUNNING,
                displayTimeMs = 0L,
                holdProgress = 0f,
                isPressingForInspection = false,
                currentSplitsMs = emptyList(),
                liveBleMoveCount = 0,
            )
        }
        timerLoopJob?.cancel()
        timerLoopJob = viewModelScope.launch {
            while (true) {
                val elapsedMs = ((SystemClock.elapsedRealtimeNanos() - startNanos) / 1_000_000L)
                    .coerceAtLeast(0L)
                _timerState.update { it.copy(displayTimeMs = elapsedMs) }
                delay(16L)
            }
        }
    }

    private fun stopRunningSolve(stopNanos: Long, splits: List<Long>) {
        timerLoopJob?.cancel()
        val elapsedMs = ((stopNanos - startNanos) / 1_000_000L).coerceAtLeast(1L)
        val penalty = _timerState.value.pendingInspectionPenalty
        val session = activeSession.value
        val puzzle = activePuzzleType.value
        val scramble = _timerState.value.currentScramble
        val savedSplits = if (splits.size > 1) splits else emptyList()
        val recordedMoveLog = liveMoveLog.joinToString(",")
        liveMoveLog.clear()

        feedback.vibrateTick(35L, settings.value.hapticsEnabled)

        val prevStats = sessionStats.value
        val existingSolves = solves.value

        _timerState.update {
            it.copy(
                phase = TimerPhase.STOPPED,
                displayTimeMs = elapsedMs,
                lastSolvePenalty = penalty,
                lastSolveSplitsMs = savedSplits,
                currentSplitsMs = emptyList(),
                liveBleMoveCount = 0,
                pendingInspectionPenalty = SolvePenalty.NONE,
            )
        }

        val targetSessionId = session?.id ?: settings.value.activeSessionId.ifBlank { "sess_main_3x3" }
        viewModelScope.launch {
            repository.saveCompletedSolveTime(
                solveTimeMs = elapsedMs,
                sessionId = targetSessionId,
                puzzleType = puzzle,
                penalty = penalty,
                scramble = scramble,
                splitsMs = savedSplits,
                moveLog = recordedMoveLog,
            ).onSuccess { id ->
                _timerState.update { it.copy(lastSolveId = id) }

                val newPairs = listOf(elapsedMs to penalty) +
                    existingSolves.map { it.rawTimeMs to SolvePenalty.fromName(it.penalty) }
                val newStats = StatsCalculator.calculate(newPairs)

                val effectiveNew = StatsCalculator.effectiveTimeMs(elapsedMs, penalty)
                val prevBestSingle = (prevStats.bestSingle as? StatResult.Valid)?.timeMs
                val newBestAo5 = (newStats.bestAo5 as? StatResult.Valid)?.timeMs
                val prevBestAo5 = (prevStats.bestAo5 as? StatResult.Valid)?.timeMs
                val newBestAo12 = (newStats.bestAo12 as? StatResult.Valid)?.timeMs
                val prevBestAo12 = (prevStats.bestAo12 as? StatResult.Valid)?.timeMs

                val beatSingle = effectiveNew != null && prevBestSingle != null && effectiveNew < prevBestSingle
                val beatAo5 = newBestAo5 != null && prevBestAo5 != null && newBestAo5 < prevBestAo5
                val beatAo12 = newBestAo12 != null && prevBestAo12 != null && newBestAo12 < prevBestAo12

                val banner = when {
                    effectiveNew != null && (prevBestSingle == null || effectiveNew < prevBestSingle) ->
                        "NEW PB SINGLE!"
                    newBestAo5 != null && (prevBestAo5 == null || newBestAo5 < prevBestAo5) ->
                        "NEW PB Ao5!"
                    newBestAo12 != null && (prevBestAo12 == null || newBestAo12 < prevBestAo12) ->
                        "NEW PB Ao12!"
                    else -> null
                }
                if (banner != null) showPbBanner(banner)
                if (beatSingle || beatAo5 || beatAo12) {
                    feedback.playPbSlash(settings.value.sfxEnabled)
                }
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to save solve"
            }
            generateNewScramble(puzzle)
        }
    }

    private fun showPbBanner(text: String) {
        pbDismissJob?.cancel()
        _timerState.update { it.copy(pbBanner = text) }
        pbDismissJob = viewModelScope.launch {
            delay(4000L)
            _timerState.update { it.copy(pbBanner = null) }
        }
    }

    fun toggleLastSolvePenalty(target: SolvePenalty) {
        val id = _timerState.value.lastSolveId ?: return
        val current = _timerState.value.lastSolvePenalty
        val next = if (current == target) SolvePenalty.NONE else target
        _timerState.update { it.copy(lastSolvePenalty = next) }
        viewModelScope.launch {
            repository.updateSolvePenalty(id, next).onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to update penalty"
            }
        }
    }

    fun deleteLastSolve() {
        val id = _timerState.value.lastSolveId ?: return
        viewModelScope.launch {
            repository.deleteSolve(id).onSuccess {
                _timerState.update {
                    it.copy(
                        phase = TimerPhase.IDLE,
                        displayTimeMs = 0L,
                        lastSolveId = null,
                        lastSolvePenalty = SolvePenalty.NONE,
                        lastSolveSplitsMs = emptyList(),
                        pbBanner = null,
                    )
                }
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to delete solve"
            }
        }
    }

    fun updateSolvePenalty(solveId: String, penalty: SolvePenalty) {
        viewModelScope.launch {
            repository.updateSolvePenalty(solveId, penalty).onSuccess {
                if (_timerState.value.lastSolveId == solveId) {
                    _timerState.update { it.copy(lastSolvePenalty = penalty) }
                }
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to update penalty"
            }
        }
    }

    fun updateSolveNote(solveId: String, note: String) {
        viewModelScope.launch {
            repository.updateSolveNote(solveId, note.trim()).onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to save note"
            }
        }
    }

    fun deleteSolve(solveId: String) {
        viewModelScope.launch {
            repository.deleteSolve(solveId).onSuccess {
                if (_timerState.value.lastSolveId == solveId) {
                    _timerState.update {
                        it.copy(
                            phase = TimerPhase.IDLE,
                            displayTimeMs = 0L,
                            lastSolveId = null,
                            lastSolvePenalty = SolvePenalty.NONE,
                            lastSolveSplitsMs = emptyList(),
                        )
                    }
                }
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to delete solve"
            }
        }
    }

    fun addManualSolve(timeMs: Long, penalty: SolvePenalty, note: String = "") {
        val session = activeSession.value ?: return
        val puzzle = PuzzleType.fromName(session.puzzleType)
        val scramble = _timerState.value.currentScramble
        viewModelScope.launch {
            repository.addSolve(
                sessionId = session.id,
                puzzleType = puzzle,
                rawTimeMs = timeMs,
                penalty = penalty,
                scramble = scramble,
                note = note,
            ).onSuccess { id ->
                _timerState.update {
                    it.copy(
                        phase = TimerPhase.STOPPED,
                        displayTimeMs = timeMs,
                        lastSolveId = id,
                        lastSolvePenalty = penalty,
                        lastSolveSplitsMs = emptyList(),
                    )
                }
                generateNewScramble(puzzle)
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to log manual solve"
            }
        }
    }

    fun selectSession(sessionId: String) {
        viewModelScope.launch {
            repository.settingsStore.updateActiveSessionId(sessionId)
            _timerState.update {
                it.copy(
                    phase = TimerPhase.IDLE,
                    displayTimeMs = 0L,
                    lastSolveId = null,
                    lastSolvePenalty = SolvePenalty.NONE,
                    lastSolveSplitsMs = emptyList(),
                    pbBanner = null,
                )
            }
        }
    }

    fun createSession(name: String, puzzleType: PuzzleType) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createSession(name, puzzleType)
                .onSuccess { newId -> repository.settingsStore.updateActiveSessionId(newId) }
                .onFailure { e ->
                    _errorMessage.value = e.localizedMessage ?: "Failed to create session"
                }
        }
    }

    fun renameSession(session: CubeSessionEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repository.renameSession(session.id, newName).onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to rename session"
            }
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteSession(sessionId).onSuccess {
                val nextId = sessions.value.firstOrNull { it.id != sessionId }?.id
                if (nextId != null) {
                    repository.settingsStore.updateActiveSessionId(nextId)
                }
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to delete session"
            }
        }
    }

    fun clearCurrentSessionSolves() {
        val session = activeSession.value ?: return
        viewModelScope.launch {
            repository.clearSessionSolves(session.id).onSuccess {
                _timerState.update {
                    it.copy(
                        phase = TimerPhase.IDLE,
                        displayTimeMs = 0L,
                        lastSolveId = null,
                        lastSolvePenalty = SolvePenalty.NONE,
                        lastSolveSplitsMs = emptyList(),
                        pbBanner = null,
                    )
                }
            }.onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to clear solves"
            }
        }
    }

    fun cycleRgbPreset() {
        val presets = RgbPreset.entries
        val next = presets[(presets.indexOf(settings.value.rgbPreset) + 1) % presets.size]
        setRgbPreset(next)
    }

    fun setRgbPreset(preset: RgbPreset) {
        viewModelScope.launch { repository.settingsStore.updateRgbPreset(preset) }
    }

    fun setRgbSpeed(speed: RgbSpeed) {
        viewModelScope.launch { repository.settingsStore.updateRgbSpeed(speed) }
    }

    fun setRgbScope(scope: RgbScope) {
        viewModelScope.launch { repository.settingsStore.updateRgbScope(scope) }
    }

    fun setHoldDelay(delayMs: Long) {
        viewModelScope.launch { repository.settingsStore.updateHoldDelay(delayMs) }
    }

    fun setInspectionEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateInspectionEnabled(enabled) }
    }

    fun setInspectionAlerts(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateInspectionAlerts(enabled) }
    }

    fun setThreeDecimals(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateThreeDecimals(enabled) }
    }

    fun setMultiPhaseCount(count: Int) {
        viewModelScope.launch { repository.settingsStore.updateMultiPhaseCount(count) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateHaptics(enabled) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateSfxEnabled(enabled) }
    }

    fun playPreviewSwordDraw() {
        feedback.playTimerStartSwordDraw(enabled = true)
    }

    fun playPreviewPbSlash() {
        feedback.playPbSlash(enabled = true)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateKeepScreenOn(enabled) }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateDarkMode(enabled) }
    }

    fun setShowCubeNet(show: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateShowCubeNet(show) }
    }

    fun setShowGhostPace(show: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateShowGhostPace(show) }
    }

    fun setLiveWallpaperEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateLiveWallpaperEnabled(enabled) }
    }

    fun setWallpaperMode(mode: WallpaperMode) {
        viewModelScope.launch { repository.settingsStore.updateWallpaperMode(mode) }
    }

    fun cycleWallpaperMode() {
        val current = settings.value
        val modes = buildList {
            add(WallpaperMode.LIVE_RGB)
            add(WallpaperMode.STATIC_GLOW)
            if (current.customWallpaperPath.isNotBlank()) add(WallpaperMode.GALLERY)
            if (current.customVideoWallpaperPath.isNotBlank()) add(WallpaperMode.VIDEO)
            add(WallpaperMode.SOLID)
        }
        val idx = modes.indexOf(current.wallpaperMode).let { if (it < 0) 0 else it }
        val next = modes[(idx + 1) % modes.size]
        setWallpaperMode(next)
    }

    fun importGalleryWallpaper(uri: Uri) {
        viewModelScope.launch {
            GalleryWallpaperStorage.importFromUri(feedback.app.applicationContext, uri)
                .onSuccess { path ->
                    repository.settingsStore.updateCustomWallpaper(path, activate = true)
                }
                .onFailure { e ->
                    _errorMessage.value = e.localizedMessage ?: "Failed to load wallpaper from gallery"
                }
        }
    }

    fun clearGalleryWallpaper() {
        viewModelScope.launch {
            GalleryWallpaperStorage.deleteSavedWallpapers(feedback.app.applicationContext)
            repository.settingsStore.clearCustomWallpaper()
        }
    }

    fun importVideoWallpaper(uri: Uri) {
        viewModelScope.launch {
            GalleryWallpaperStorage.importVideoFromUri(feedback.app.applicationContext, uri)
                .onSuccess { path ->
                    repository.settingsStore.updateCustomVideoWallpaper(path, activate = true)
                }
                .onFailure { e ->
                    _errorMessage.value = e.localizedMessage ?: "Failed to load video wallpaper from gallery"
                }
        }
    }

    fun clearVideoWallpaper() {
        viewModelScope.launch {
            GalleryWallpaperStorage.deleteSavedVideos(feedback.app.applicationContext)
            repository.settingsStore.clearCustomVideoWallpaper()
        }
    }

    fun setGalleryWallpaperDim(dim: Float) {
        viewModelScope.launch { repository.settingsStore.updateGalleryWallpaperDim(dim) }
    }

    fun setOrientationMode(mode: OrientationMode) {
        viewModelScope.launch { repository.settingsStore.updateOrientationMode(mode) }
    }

    fun setHideTimeWhileRunning(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateHideTimeWhileRunning(enabled) }
    }

    fun setBluetoothEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateBluetoothEnabled(enabled) }
    }

    fun setBluetoothAutoTimer(enabled: Boolean) {
        viewModelScope.launch { repository.settingsStore.updateBluetoothAutoTimer(enabled) }
    }

    fun toggleAcademyStepCompleted(stepId: String) {
        viewModelScope.launch { repository.settingsStore.toggleAcademyStepCompleted(stepId) }
    }

    fun refreshBluetoothState() {
        bleManager.refreshEnvironmentState()
    }

    fun startBluetoothScan() {
        bleManager.startScan()
    }

    fun stopBluetoothScan() {
        bleManager.stopScan()
    }

    fun connectBluetoothDevice(address: String) {
        bleManager.connectToDevice(address)
    }

    fun disconnectBluetooth() {
        bleManager.disconnect()
    }

    fun resetBluetoothTurnCounter() {
        bleManager.resetTurnCounter()
    }

    private fun onBluetoothCubeActivity(decodedMove: String?) {
        val prefs = settings.value
        if (!prefs.bluetoothEnabled) return
        val phase = _timerState.value.phase
        if (prefs.bluetoothAutoTimer && (phase == TimerPhase.IDLE || phase == TimerPhase.STOPPED || phase == TimerPhase.INSPECTION)) {
            startRunningSolve()
            val moveToken = decodedMove?.takeIf { it.isNotBlank() } ?: "TURN"
            liveMoveLog.add("$moveToken@0")
            _timerState.update { it.copy(liveBleMoveCount = liveMoveLog.size) }
        } else if (phase == TimerPhase.RUNNING) {
            val elapsedMs = ((SystemClock.elapsedRealtimeNanos() - startNanos) / 1_000_000L).coerceAtLeast(0L)
            val moveToken = decodedMove?.takeIf { it.isNotBlank() } ?: "TURN"
            liveMoveLog.add("$moveToken@$elapsedMs")
            _timerState.update { it.copy(liveBleMoveCount = liveMoveLog.size) }
        }
    }

    suspend fun exportCsTimerJson(onlyCurrentSession: Boolean): Result<Pair<String, Int>> {
        val sessionId = if (onlyCurrentSession) activeSession.value?.id else null
        return repository.exportCsTimerJson(onlySessionId = sessionId)
    }

    suspend fun importCsTimerText(rawText: String, mergeIntoCurrentSession: Boolean): Result<Pair<Int, Int>> {
        return repository.importCsTimerData(
            rawText = rawText,
            fallbackSessionId = activeSession.value?.id,
            mergeIntoCurrentSession = mergeIntoCurrentSession,
        )
    }

    fun setAlgStatus(algId: String, status: AlgStatus) {
        val current = algProgress.value[algId]
        viewModelScope.launch {
            repository.upsertAlgProgress(
                algId = algId,
                status = status,
                practiceCount = current?.practiceCount ?: 0L,
                bestDrillMs = current?.bestDrillMs ?: 0L,
            ).onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to save algorithm progress"
            }
        }
    }

    fun recordAlgPractice(algId: String, drillMs: Long) {
        val current = algProgress.value[algId]
        val prevStatus = current?.status?.let { AlgStatus.fromName(it) } ?: AlgStatus.LEARNING
        val nextStatus = if (prevStatus == AlgStatus.NEW) AlgStatus.LEARNING else prevStatus
        val prevBest = current?.bestDrillMs ?: 0L
        val nextBest = if (prevBest == 0L || (drillMs > 0L && drillMs < prevBest)) drillMs else prevBest
        viewModelScope.launch {
            repository.upsertAlgProgress(
                algId = algId,
                status = nextStatus,
                practiceCount = (current?.practiceCount ?: 0L) + 1L,
                bestDrillMs = nextBest,
            ).onFailure { e ->
                _errorMessage.value = e.localizedMessage ?: "Failed to save practice count"
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        bleManager.release()
        feedback.release()
    }
}
