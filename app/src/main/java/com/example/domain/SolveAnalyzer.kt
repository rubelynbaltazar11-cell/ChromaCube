package com.example.domain

import com.example.data.local.CubeSolveEntity
import kotlin.math.abs

data class PhaseMetrics(
    val title: String,
    val moves: List<String>,
    val htmCount: Int,
    val rotationCount: Int,
    val timeMs: Long?,
    val tps: Double?,
)

data class AlternativeSolution(
    val title: String,
    val subtitle: String,
    val plan: SolvePlan,
    val movesSavedVsPrimary: Int,
)

data class SolveAnalysisResult(
    val primaryMoves: List<String>,
    val isLoggedOrCustomMoves: Boolean,
    val solvesScrambleCleanly: Boolean,
    val htmCount: Int,
    val qtmCount: Int,
    val rotationCount: Int,
    val tps: Double,
    val phases: List<PhaseMetrics>,
    val alternatives: List<AlternativeSolution>,
)

data class GhostPhaseCheckpoint(
    val label: String,
    val pbCumulativeMs: Long,
    val pbSplitMs: Long,
    val userSplitMs: Long?,
    val deltaMs: Long?,
)

data class GhostRaceState(
    val pbEffectiveMs: Long,
    val pbFraction: Float,
    val isAhead: Boolean,
    val deltaMs: Long,
    val deltaText: String,
    val checkpoints: List<GhostPhaseCheckpoint>,
    val pbMoveCount: Int?,
)

object SolveAnalyzer {

    fun countQtm(moves: List<String>): Int = moves.sumOf { tok ->
        if (SolvePlan.isRotationToken(tok)) 0
        else if (tok.trim().endsWith("2") || tok.trim().endsWith("2'")) 2
        else 1
    }

    fun analyzeSolve(
        solve: CubeSolveEntity,
        customMovesText: String? = null,
    ): SolveAnalysisResult {
        val scrambledState = CubeSimulator.simulate(3, solve.scramble)
        val loggedTokens = solve.moveLogEntries
            .map { it.first }
            .filter { !it.startsWith("TURN") }
        val customTokens = customMovesText
            ?.let { CubeSimulator.expandNotation(it) }
            ?.takeIf { it.isNotEmpty() }

        val cfopPlan = CubeSolver.solveCfop(scrambledState).getOrNull()
        val chosenTokens = customTokens ?: loggedTokens.takeIf { it.isNotEmpty() } ?: cfopPlan?.allMoves.orEmpty()
        val isCustomOrLogged = customTokens != null || loggedTokens.isNotEmpty()

        val htm = chosenTokens.count { !SolvePlan.isRotationToken(it) }
        val rotations = chosenTokens.count { SolvePlan.isRotationToken(it) }
        val qtm = countQtm(chosenTokens)

        val effectiveMs = StatsCalculator.effectiveTimeMs(
            solve.rawTimeMs,
            SolvePenalty.fromName(solve.penalty),
        ) ?: solve.rawTimeMs.coerceAtLeast(1L)
        val seconds = (effectiveMs / 1000.0).coerceAtLeast(0.01)
        val tps = htm / seconds

        val finalNet = CubeSimulator.simulate(
            3,
            (CubeSimulator.expandNotation(solve.scramble) + chosenTokens).joinToString(" "),
        )
        val solvesCleanly = isNetSolved(finalNet)

        val splits = solve.splitsMs
        val phases = if (!isCustomOrLogged && cfopPlan != null) {
            val totalPlanMoves = cfopPlan.allMoves.size.coerceAtLeast(1)
            cfopPlan.steps.mapIndexed { idx, step ->
                val stepHtm = step.moves.count { !SolvePlan.isRotationToken(it) }
                val stepRot = step.moves.count { SolvePlan.isRotationToken(it) }
                val phaseTime = when {
                    splits.size == cfopPlan.steps.size -> splits[idx]
                    effectiveMs > 0L -> (effectiveMs * step.moves.size) / totalPlanMoves
                    else -> null
                }
                val phaseTps = if (phaseTime != null && phaseTime > 0L) {
                    stepHtm / (phaseTime / 1000.0)
                } else {
                    null
                }
                PhaseMetrics(
                    title = step.title,
                    moves = step.moves,
                    htmCount = stepHtm,
                    rotationCount = stepRot,
                    timeMs = phaseTime,
                    tps = phaseTps,
                )
            }
        } else {
            listOf(
                PhaseMetrics(
                    title = if (customTokens != null) "Custom Reconstruction" else "Smart Cube Log",
                    moves = chosenTokens,
                    htmCount = htm,
                    rotationCount = rotations,
                    timeMs = effectiveMs,
                    tps = tps,
                )
            )
        }

        val alternatives = buildAlternatives(
            scramble = solve.scramble,
            scrambledState = scrambledState,
            primaryHtm = htm,
            cfopPlan = cfopPlan,
        )

        return SolveAnalysisResult(
            primaryMoves = chosenTokens,
            isLoggedOrCustomMoves = isCustomOrLogged,
            solvesScrambleCleanly = solvesCleanly,
            htmCount = htm,
            qtmCount = qtm,
            rotationCount = rotations,
            tps = tps,
            phases = phases,
            alternatives = alternatives,
        )
    }

    private fun buildAlternatives(
        scramble: String,
        scrambledState: CubeNetState,
        primaryHtm: Int,
        cfopPlan: SolvePlan?,
    ): List<AlternativeSolution> {
        val list = mutableListOf<AlternativeSolution>()

        CubeSolver.solveOptimal(scrambledState).getOrNull()?.let { optimal ->
            list.add(
                AlternativeSolution(
                    title = "Optimal Rotationless",
                    subtitle = "${optimal.htmMoves} HTM • 0 rotations",
                    plan = optimal,
                    movesSavedVsPrimary = primaryHtm - optimal.htmMoves,
                )
            )
        }

        CubeSolver.findBestColorNeutralCfop(scramble).getOrNull()?.let { cnCfop ->
            if (cnCfop.notation != cfopPlan?.notation) {
                list.add(
                    AlternativeSolution(
                        title = "Best Color-Neutral Cross",
                        subtitle = "${cnCfop.label} • ${cnCfop.rotations} rot",
                        plan = cnCfop,
                        movesSavedVsPrimary = primaryHtm - cnCfop.htmMoves,
                    )
                )
            }
        }

        if (cfopPlan != null) {
            list.add(
                AlternativeSolution(
                    title = "Standard CFOP",
                    subtitle = "${cfopPlan.htmMoves} HTM • ${cfopPlan.rotations} rot",
                    plan = cfopPlan,
                    movesSavedVsPrimary = primaryHtm - cfopPlan.htmMoves,
                )
            )
        }

        CubeSolver.solveBeginner(scrambledState).getOrNull()?.let { beginner ->
            list.add(
                AlternativeSolution(
                    title = "Beginner Layer-by-Layer",
                    subtitle = "${beginner.htmMoves} HTM • Step-by-step friendly",
                    plan = beginner,
                    movesSavedVsPrimary = primaryHtm - beginner.htmMoves,
                )
            )
        }

        return list
    }

    fun isNetSolved(net: CubeNetState): Boolean {
        CubeFace.entries.forEach { face ->
            val grid = net.faces.getValue(face)
            val center = grid[1][1]
            for (r in 0 until net.size) {
                for (c in 0 until net.size) {
                    if (grid[r][c] != center) return false
                }
            }
        }
        return true
    }

    fun computeGhostRace(
        pbSolve: CubeSolveEntity?,
        elapsedMs: Long,
        currentSplitsMs: List<Long>,
        phaseLabels: List<String>,
        liveBleMoveCount: Int,
    ): GhostRaceState? {
        pbSolve ?: return null
        val pbEff = StatsCalculator.effectiveTimeMs(
            pbSolve.rawTimeMs,
            SolvePenalty.fromName(pbSolve.penalty),
        ) ?: return null
        if (pbEff <= 0L) return null

        val pbSplits = pbSolve.splitsMs
        val pbMoves = pbSolve.moveLogEntries
        val checkpoints = mutableListOf<GhostPhaseCheckpoint>()

        if (pbSplits.size > 1) {
            var pbCum = 0L
            var userCum = 0L
            pbSplits.forEachIndexed { idx, pbSplit ->
                pbCum += pbSplit
                val userSplit = currentSplitsMs.getOrNull(idx)
                val delta = if (userSplit != null) {
                    userCum += userSplit
                    userCum - pbCum
                } else {
                    null
                }
                checkpoints.add(
                    GhostPhaseCheckpoint(
                        label = phaseLabels.getOrElse(idx) { "P${idx + 1}" },
                        pbCumulativeMs = pbCum,
                        pbSplitMs = pbSplit,
                        userSplitMs = userSplit,
                        deltaMs = delta,
                    )
                )
            }
        }

        // Compute live split delta: if matching multiphase checkpoints exist, compare current phase cumulative vs PB checkpoint
        val lastCompletedCheckpoint = checkpoints.lastOrNull { it.deltaMs != null }
        val activeCheckpoint = checkpoints.getOrNull(currentSplitsMs.size)
        val liveDeltaMs = when {
            activeCheckpoint != null && elapsedMs > activeCheckpoint.pbCumulativeMs ->
                elapsedMs - activeCheckpoint.pbCumulativeMs
            lastCompletedCheckpoint?.deltaMs != null ->
                lastCompletedCheckpoint.deltaMs
            else -> elapsedMs - pbEff
        }

        val isAhead = liveDeltaMs <= 0L
        val absSec = abs(liveDeltaMs) / 1000.0
        val deltaText = when {
            lastCompletedCheckpoint != null || (activeCheckpoint != null && elapsedMs > activeCheckpoint.pbCumulativeMs) -> {
                val sign = if (isAhead) "-" else "+"
                val status = if (isAhead) "ahead" else "behind"
                String.format(java.util.Locale.US, "%s%.2fs %s", sign, absSec, status)
            }
            elapsedMs <= pbEff -> {
                String.format(java.util.Locale.US, "-%.2fs to PB", (pbEff - elapsedMs) / 1000.0)
            }
            else -> {
                String.format(java.util.Locale.US, "+%.2fs behind PB", (elapsedMs - pbEff) / 1000.0)
            }
        }

        val pbMoveTimestamps = pbMoves.map { it.second }.filter { it > 0L }
        val pbPaceMovesAtNow = if (pbMoveTimestamps.isNotEmpty()) {
            pbMoveTimestamps.count { it <= elapsedMs }
        } else if (pbMoves.isNotEmpty()) {
            ((elapsedMs.toDouble() / pbEff.toDouble()) * pbMoves.size).toInt()
        } else {
            null
        }

        return GhostRaceState(
            pbEffectiveMs = pbEff,
            pbFraction = (elapsedMs.toFloat() / pbEff.toFloat()).coerceIn(0f, 1f),
            isAhead = isAhead,
            deltaMs = liveDeltaMs,
            deltaText = deltaText,
            checkpoints = checkpoints,
            pbMoveCount = if (liveBleMoveCount > 0 || pbPaceMovesAtNow != null) pbPaceMovesAtNow else null,
        )
    }
}
