package com.example.domain

import kotlin.math.ceil
import kotlin.math.sqrt

enum class SolvePenalty(val label: String) {
    NONE("OK"),
    PLUS_TWO("+2"),
    DNF("DNF");

    companion object {
        fun fromName(name: String): SolvePenalty =
            entries.firstOrNull { it.name == name } ?: NONE
    }
}

sealed interface StatResult {
    data class Valid(val timeMs: Long) : StatResult
    data object Dnf : StatResult
    data object Unavailable : StatResult
}

data class SessionStats(
    val totalCount: Int,
    val validCount: Int,
    val plusTwoCount: Int,
    val dnfCount: Int,
    val bestSingle: StatResult,
    val currentMo3: StatResult,
    val bestMo3: StatResult,
    val currentAo5: StatResult,
    val bestAo5: StatResult,
    val currentAo12: StatResult,
    val bestAo12: StatResult,
    val currentAo50: StatResult,
    val bestAo50: StatResult,
    val currentAo100: StatResult,
    val sessionMean: StatResult,
    val stdDevMs: Long?,
    val ao5History: List<StatResult>,
    val ao12History: List<StatResult>,
)

object StatsCalculator {

    fun effectiveTimeMs(rawTimeMs: Long, penalty: SolvePenalty): Long? = when (penalty) {
        SolvePenalty.NONE -> rawTimeMs
        SolvePenalty.PLUS_TWO -> rawTimeMs + 2000L
        SolvePenalty.DNF -> null
    }

    fun computeMeanOfThree(effectiveTimesNewestFirst: List<Long?>): StatResult {
        if (effectiveTimesNewestFirst.size < 3) return StatResult.Unavailable
        val slice = effectiveTimesNewestFirst.take(3)
        if (slice.any { it == null }) return StatResult.Dnf
        val valid = slice.filterNotNull()
        return StatResult.Valid(valid.sum() / valid.size)
    }

    fun computeTrimmedAverage(effectiveTimesNewestFirst: List<Long?>, window: Int): StatResult {
        if (effectiveTimesNewestFirst.size < window) return StatResult.Unavailable
        val slice = effectiveTimesNewestFirst.take(window)
        val trimCount = if (window <= 12) 1 else ceil(window * 0.05).toInt()
        val dnfCount = slice.count { it == null }
        if (dnfCount > trimCount) return StatResult.Dnf

        val sorted = slice.map { it ?: Long.MAX_VALUE }.sorted()
        val trimmed = sorted.subList(trimCount, sorted.size - trimCount)
        if (trimmed.any { it == Long.MAX_VALUE }) return StatResult.Dnf
        val avg = trimmed.sum() / trimmed.size
        return StatResult.Valid(avg)
    }

    fun calculate(solvesNewestFirst: List<Pair<Long, SolvePenalty>>): SessionStats {
        if (solvesNewestFirst.isEmpty()) {
            return SessionStats(
                totalCount = 0,
                validCount = 0,
                plusTwoCount = 0,
                dnfCount = 0,
                bestSingle = StatResult.Unavailable,
                currentMo3 = StatResult.Unavailable,
                bestMo3 = StatResult.Unavailable,
                currentAo5 = StatResult.Unavailable,
                bestAo5 = StatResult.Unavailable,
                currentAo12 = StatResult.Unavailable,
                bestAo12 = StatResult.Unavailable,
                currentAo50 = StatResult.Unavailable,
                bestAo50 = StatResult.Unavailable,
                currentAo100 = StatResult.Unavailable,
                sessionMean = StatResult.Unavailable,
                stdDevMs = null,
                ao5History = emptyList(),
                ao12History = emptyList(),
            )
        }

        val plusTwoCount = solvesNewestFirst.count { it.second == SolvePenalty.PLUS_TWO }
        val dnfCount = solvesNewestFirst.count { it.second == SolvePenalty.DNF }
        val effectiveNewest = solvesNewestFirst.map { (raw, pen) -> effectiveTimeMs(raw, pen) }
        val validTimes = effectiveNewest.filterNotNull()

        val bestSingle = if (validTimes.isEmpty()) {
            StatResult.Dnf
        } else {
            StatResult.Valid(validTimes.min())
        }

        val sessionMean = if (validTimes.isEmpty()) {
            StatResult.Dnf
        } else {
            StatResult.Valid(validTimes.sum() / validTimes.size)
        }

        val stdDevMs = if (validTimes.size >= 2) {
            val meanDouble = validTimes.average()
            val variance = validTimes.sumOf { (it - meanDouble) * (it - meanDouble) } / validTimes.size
            sqrt(variance).toLong()
        } else {
            null
        }

        val currentMo3 = computeMeanOfThree(effectiveNewest)
        val currentAo5 = computeTrimmedAverage(effectiveNewest, 5)
        val currentAo12 = computeTrimmedAverage(effectiveNewest, 12)
        val currentAo50 = computeTrimmedAverage(effectiveNewest, 50)
        val currentAo100 = computeTrimmedAverage(effectiveNewest, 100)

        val ao5Chrono = ArrayList<StatResult>(effectiveNewest.size)
        val ao12Chrono = ArrayList<StatResult>(effectiveNewest.size)
        var bestMo3: StatResult = StatResult.Unavailable
        var bestAo5: StatResult = StatResult.Unavailable
        var bestAo12: StatResult = StatResult.Unavailable
        var bestAo50: StatResult = StatResult.Unavailable

        for (idx in effectiveNewest.indices.reversed()) {
            val subFromNewest = effectiveNewest.subList(idx, effectiveNewest.size)
            bestMo3 = minStat(bestMo3, computeMeanOfThree(subFromNewest))

            val a5 = computeTrimmedAverage(subFromNewest, 5)
            ao5Chrono.add(a5)
            bestAo5 = minStat(bestAo5, a5)

            val a12 = computeTrimmedAverage(subFromNewest, 12)
            ao12Chrono.add(a12)
            bestAo12 = minStat(bestAo12, a12)

            val a50 = computeTrimmedAverage(subFromNewest, 50)
            bestAo50 = minStat(bestAo50, a50)
        }

        return SessionStats(
            totalCount = solvesNewestFirst.size,
            validCount = validTimes.size,
            plusTwoCount = plusTwoCount,
            dnfCount = dnfCount,
            bestSingle = bestSingle,
            currentMo3 = currentMo3,
            bestMo3 = bestMo3,
            currentAo5 = currentAo5,
            bestAo5 = bestAo5,
            currentAo12 = currentAo12,
            bestAo12 = bestAo12,
            currentAo50 = currentAo50,
            bestAo50 = bestAo50,
            currentAo100 = currentAo100,
            sessionMean = sessionMean,
            stdDevMs = stdDevMs,
            ao5History = ao5Chrono,
            ao12History = ao12Chrono,
        )
    }

    private fun minStat(currentBest: StatResult, candidate: StatResult): StatResult {
        return when {
            candidate is StatResult.Valid && currentBest is StatResult.Valid ->
                if (candidate.timeMs < currentBest.timeMs) candidate else currentBest
            candidate is StatResult.Valid -> candidate
            currentBest is StatResult.Unavailable && candidate is StatResult.Dnf -> candidate
            else -> currentBest
        }
    }
}
