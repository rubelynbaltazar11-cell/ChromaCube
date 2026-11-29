package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CubeDao {

    @Query("SELECT * FROM sessions ORDER BY createdAtMs ASC")
    fun observeSessions(): Flow<List<CubeSessionEntity>>

    @Query("SELECT COUNT(*) FROM sessions")
    suspend fun getSessionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: CubeSessionEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSessionsIfAbsent(sessions: List<CubeSessionEntity>)

    @Query("UPDATE sessions SET name = :newName, updatedAtMs = :updatedAtMs WHERE id = :sessionId")
    suspend fun renameSession(sessionId: String, newName: String, updatedAtMs: Long)

    @Query("DELETE FROM sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM solves WHERE sessionId = :sessionId ORDER BY createdAtMs DESC")
    fun observeSolves(sessionId: String): Flow<List<CubeSolveEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSolve(solve: CubeSolveEntity)

    @Query("UPDATE solves SET penalty = :penalty, updatedAtMs = :updatedAtMs WHERE id = :solveId")
    suspend fun updateSolvePenalty(solveId: String, penalty: String, updatedAtMs: Long)

    @Query("UPDATE solves SET note = :note, updatedAtMs = :updatedAtMs WHERE id = :solveId")
    suspend fun updateSolveNote(solveId: String, note: String, updatedAtMs: Long)

    @Query("DELETE FROM solves WHERE id = :solveId")
    suspend fun deleteSolve(solveId: String)

    @Query("DELETE FROM solves WHERE sessionId = :sessionId")
    suspend fun clearSessionSolves(sessionId: String)

    @Query("SELECT * FROM sessions ORDER BY createdAtMs ASC")
    suspend fun getAllSessionsOnce(): List<CubeSessionEntity>

    @Query("SELECT * FROM solves ORDER BY createdAtMs ASC")
    suspend fun getAllSolvesOnce(): List<CubeSolveEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSolves(solves: List<CubeSolveEntity>)

    @Query("SELECT * FROM alg_progress")
    fun observeAlgProgress(): Flow<List<AlgProgressEntity>>

    @Query("SELECT * FROM alg_progress WHERE id = :algId LIMIT 1")
    suspend fun getAlgProgressById(algId: String): AlgProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlgProgress(progress: AlgProgressEntity)
}
