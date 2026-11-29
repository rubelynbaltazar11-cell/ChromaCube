package com.example.data.local

import com.example.data.preferences.SettingsDataStore
import com.example.domain.AlgStatus
import com.example.domain.CsTimerCodec
import com.example.domain.PuzzleType
import com.example.domain.SolvePenalty
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class LocalCubeRepository(
    private val dao: CubeDao,
    val settingsStore: SettingsDataStore,
) {
    fun observeSessions(): Flow<List<CubeSessionEntity>> = dao.observeSessions()

    fun observeSolves(sessionId: String): Flow<List<CubeSolveEntity>> =
        dao.observeSolves(sessionId)

    fun observeAlgProgress(): Flow<List<AlgProgressEntity>> = dao.observeAlgProgress()

    suspend fun ensureDefaultSessions(): Result<String> = runCatching {
        val count = dao.getSessionCount()
        if (count == 0) {
            val now = System.currentTimeMillis()
            val defaults = listOf(
                CubeSessionEntity(
                    id = "sess_main_3x3",
                    name = "Main 3x3",
                    puzzleType = PuzzleType.CUBE_3X3.name,
                    createdAtMs = now,
                    updatedAtMs = now,
                ),
                CubeSessionEntity(
                    id = "sess_2x2",
                    name = "2x2 Sprint",
                    puzzleType = PuzzleType.CUBE_2X2.name,
                    createdAtMs = now + 1L,
                    updatedAtMs = now + 1L,
                ),
                CubeSessionEntity(
                    id = "sess_oh",
                    name = "3x3 One-Handed",
                    puzzleType = PuzzleType.CUBE_3X3_OH.name,
                    createdAtMs = now + 2L,
                    updatedAtMs = now + 2L,
                ),
            )
            dao.insertSessionsIfAbsent(defaults)
        }
        "sess_main_3x3"
    }

    suspend fun createSession(name: String, puzzleType: PuzzleType): Result<String> = runCatching {
        val id = "sess_${UUID.randomUUID().toString().take(8)}"
        val now = System.currentTimeMillis()
        dao.insertSession(
            CubeSessionEntity(
                id = id,
                name = name.trim(),
                puzzleType = puzzleType.name,
                createdAtMs = now,
                updatedAtMs = now,
            )
        )
        id
    }

    suspend fun renameSession(sessionId: String, newName: String): Result<Unit> = runCatching {
        dao.renameSession(
            sessionId = sessionId,
            newName = newName.trim(),
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    suspend fun deleteSession(sessionId: String): Result<Unit> = runCatching {
        dao.deleteSession(sessionId)
    }

    suspend fun saveCompletedSolveTime(
        solveTimeMs: Long,
        sessionId: String,
        puzzleType: PuzzleType,
        penalty: SolvePenalty,
        scramble: String,
        splitsMs: List<Long> = emptyList(),
        moveLog: String = "",
        note: String = "",
    ): Result<String> = runCatching {
        val id = "solve_${UUID.randomUUID().toString().take(12)}"
        val now = System.currentTimeMillis()
        dao.insertSolve(
            CubeSolveEntity(
                id = id,
                sessionId = sessionId,
                puzzleType = puzzleType.name,
                rawTimeMs = solveTimeMs,
                penalty = penalty.name,
                scramble = scramble,
                splitsCsv = splitsMs.joinToString(","),
                moveLog = moveLog,
                note = note.trim(),
                createdAtMs = now,
                updatedAtMs = now,
            )
        )
        id
    }

    suspend fun addSolve(
        sessionId: String,
        puzzleType: PuzzleType,
        rawTimeMs: Long,
        penalty: SolvePenalty,
        scramble: String,
        splitsMs: List<Long> = emptyList(),
        moveLog: String = "",
        note: String = "",
    ): Result<String> = saveCompletedSolveTime(
        solveTimeMs = rawTimeMs,
        sessionId = sessionId,
        puzzleType = puzzleType,
        penalty = penalty,
        scramble = scramble,
        splitsMs = splitsMs,
        moveLog = moveLog,
        note = note,
    )

    suspend fun updateSolvePenalty(solveId: String, penalty: SolvePenalty): Result<Unit> =
        runCatching {
            dao.updateSolvePenalty(
                solveId = solveId,
                penalty = penalty.name,
                updatedAtMs = System.currentTimeMillis(),
            )
        }

    suspend fun updateSolveNote(solveId: String, note: String): Result<Unit> = runCatching {
        dao.updateSolveNote(
            solveId = solveId,
            note = note.trim(),
            updatedAtMs = System.currentTimeMillis(),
        )
    }

    suspend fun deleteSolve(solveId: String): Result<Unit> = runCatching {
        dao.deleteSolve(solveId)
    }

    suspend fun clearSessionSolves(sessionId: String): Result<Unit> = runCatching {
        dao.clearSessionSolves(sessionId)
    }

    suspend fun upsertAlgProgress(
        algId: String,
        status: AlgStatus,
        practiceCount: Long,
        bestDrillMs: Long,
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        val existing = dao.getAlgProgressById(algId)
        dao.upsertAlgProgress(
            AlgProgressEntity(
                id = algId,
                status = status.name,
                practiceCount = practiceCount,
                bestDrillMs = bestDrillMs,
                createdAtMs = existing?.createdAtMs ?: now,
                updatedAtMs = now,
            )
        )
    }

    suspend fun exportCsTimerJson(onlySessionId: String? = null): Result<Pair<String, Int>> = runCatching {
        val allSessions = dao.getAllSessionsOnce()
        val targetSessions = if (onlySessionId.isNullOrBlank()) {
            allSessions
        } else {
            allSessions.filter { it.id == onlySessionId }
        }
        val allSolves = dao.getAllSolvesOnce()
        val bySession = allSolves.groupBy { it.sessionId }
        val totalExported = targetSessions.sumOf { bySession[it.id]?.size ?: 0 }
        val json = CsTimerCodec.exportSessions(targetSessions, bySession)
        json to totalExported
    }

    suspend fun importCsTimerData(
        rawText: String,
        fallbackSessionId: String?,
        mergeIntoCurrentSession: Boolean = false,
    ): Result<Pair<Int, Int>> = runCatching {
        val parsed = CsTimerCodec.importFromText(rawText).getOrThrow()
        val existingSessions = dao.getAllSessionsOnce()
        var importedSolves = 0
        var touchedSessions = 0
        var firstImportedSessionId: String? = null
        val now = System.currentTimeMillis()

        parsed.sessions.forEachIndexed { sIdx, importedSession ->
            val targetSession = when {
                mergeIntoCurrentSession && !fallbackSessionId.isNullOrBlank() ->
                    existingSessions.firstOrNull { it.id == fallbackSessionId }
                else ->
                    existingSessions.firstOrNull {
                        it.name.equals(importedSession.name, ignoreCase = true) &&
                            PuzzleType.fromName(it.puzzleType) == importedSession.puzzleType
                    }
            }

            val sessionId = if (targetSession != null) {
                targetSession.id
            } else {
                val newId = "sess_${UUID.randomUUID().toString().take(8)}"
                dao.insertSession(
                    CubeSessionEntity(
                        id = newId,
                        name = importedSession.name,
                        puzzleType = importedSession.puzzleType.name,
                        createdAtMs = now + sIdx,
                        updatedAtMs = now + sIdx,
                    )
                )
                newId
            }

            if (firstImportedSessionId == null) {
                firstImportedSessionId = sessionId
            }

            val entities = importedSession.solves.mapIndexed { idx, s ->
                CubeSolveEntity(
                    id = "solve_${UUID.randomUUID().toString().take(12)}",
                    sessionId = sessionId,
                    puzzleType = importedSession.puzzleType.name,
                    rawTimeMs = s.rawTimeMs,
                    penalty = s.penalty.name,
                    scramble = s.scramble,
                    splitsCsv = s.splitsMs.joinToString(","),
                    note = s.note,
                    createdAtMs = s.createdAtMs + idx,
                    updatedAtMs = now,
                )
            }
            if (entities.isNotEmpty()) {
                dao.insertSolves(entities)
                importedSolves += entities.size
                touchedSessions++
            }
        }

        if (firstImportedSessionId != null && !mergeIntoCurrentSession) {
            settingsStore.updateActiveSessionId(firstImportedSessionId!!)
        }
        importedSolves to touchedSessions
    }
}
