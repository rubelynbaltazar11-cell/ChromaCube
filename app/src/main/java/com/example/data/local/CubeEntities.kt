package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "sessions")
data class CubeSessionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val puzzleType: String = "CUBE_3X3",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "solves",
    foreignKeys = [
        ForeignKey(
            entity = CubeSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["sessionId", "createdAtMs"]),
    ],
)
data class CubeSolveEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val puzzleType: String = "CUBE_3X3",
    val rawTimeMs: Long = 0L,
    val penalty: String = "NONE",
    val scramble: String = "",
    val splitsCsv: String = "",
    val moveLog: String = "",
    val note: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
) {
    val splitsMs: List<Long>
        get() = if (splitsCsv.isBlank()) {
            emptyList()
        } else {
            splitsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }
        }

    val moveLogEntries: List<Pair<String, Long>>
        get() = if (moveLog.isBlank()) {
            emptyList()
        } else {
            moveLog.split(",").mapNotNull { raw ->
                val clean = raw.trim()
                if (clean.isEmpty()) return@mapNotNull null
                val atIdx = clean.lastIndexOf('@')
                if (atIdx > 0) {
                    val move = clean.substring(0, atIdx).trim()
                    val ts = clean.substring(atIdx + 1).trim().toLongOrNull() ?: 0L
                    if (move.isNotEmpty()) move to ts else null
                } else {
                    clean to 0L
                }
            }
        }
}

@Entity(tableName = "alg_progress")
data class AlgProgressEntity(
    @PrimaryKey val id: String,
    val status: String = "NEW",
    val practiceCount: Long = 0L,
    val bestDrillMs: Long = 0L,
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
)
