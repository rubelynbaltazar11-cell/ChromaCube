package com.example.domain

enum class SolveMethod(val displayName: String, val badge: String) {
    CFOP("CFOP (Cross + F2L + OLL + PLL)", "CFOP"),
    OPTIMAL("Optimal Two-Phase", "Optimal"),
    BEGINNER("Beginner (Layer-by-Layer)", "Beginner"),
}

enum class SolveStage(val label: String) {
    SETUP("Setup Rotation"),
    CROSS("Cross"),
    F2L("F2L"),
    OLL("OLL"),
    PLL("PLL"),
    AUF("AUF"),
    OPTIMAL("Two-Phase"),
    BEGINNER_CORNERS("White Corners"),
    BEGINNER_MIDDLE("Middle Edges"),
    BEGINNER_LL_CROSS("Yellow Cross"),
    BEGINNER_LL_ORIENT("Orient LL"),
    BEGINNER_LL_PERM("Permute LL"),
}

data class SolveStep(
    val stage: SolveStage,
    val title: String,
    val moves: List<String>,
)

data class SolvePlan(
    val method: SolveMethod,
    val label: String,
    val steps: List<SolveStep>,
) {
    val allMoves: List<String> = steps.flatMap { it.moves }
    val htmMoves: Int = allMoves.count { !isRotationToken(it) }
    val rotations: Int = allMoves.count { isRotationToken(it) }
    val notation: String = allMoves.joinToString(" ")

    companion object {
        fun isRotationToken(token: String): Boolean {
            val base = token.trim().trimEnd('2', '\'')
            return base == "x" || base == "y" || base == "z"
        }
    }
}

object CubeSolver {

    private data class Macro(val name: String, val tokens: List<String>, val cubie: CubieCube)

    private val moveCubiesByName: Map<String, CubieCube> by lazy {
        (0 until 18).associate { idx ->
            CubieCube.moveName(idx) to CubieCube.BASIC_MOVES[idx]
        }
    }

    private fun composeTokens(tokens: List<String>): CubieCube {
        if (tokens.isEmpty()) return CubieCube()
        if (tokens.all { it in moveCubiesByName }) {
            var c = CubieCube()
            tokens.forEach { tok ->
                c = c.multiply(moveCubiesByName.getValue(tok))
            }
            return c
        }
        return CubieCube.fromNetState(CubeSimulator.simulate(3, tokens.joinToString(" "))).getOrThrow()
    }

    private fun makeMacro(tokens: List<String>, name: String = tokens.joinToString(" ")): Macro =
        Macro(name = name, tokens = tokens, cubie = composeTokens(tokens))

    // Cross admissible heuristics: pair (DR=4, DF=5) and pair (DL=6, DB=7)
    private val crossDistDrDf: ByteArray by lazy { buildCrossPairTable(4, 5) }
    private val crossDistDlDb: ByteArray by lazy { buildCrossPairTable(6, 7) }

    private fun encodeEdgePair(c: CubieCube, eA: Int, eB: Int): Int {
        var sA = 0
        var sB = 0
        for (pos in 0..11) {
            when (c.ep[pos]) {
                eA -> sA = pos * 2 + c.eo[pos]
                eB -> sB = pos * 2 + c.eo[pos]
            }
        }
        return sA * 24 + sB
    }

    private fun buildCrossPairTable(eA: Int, eB: Int): ByteArray {
        val table = ByteArray(24 * 24) { -1 }
        val solved = CubieCube()
        val startIdx = encodeEdgePair(solved, eA, eB)
        table[startIdx] = 0
        val cubeQueue = ArrayList<CubieCube>(576)
        cubeQueue.add(solved)
        var head = 0
        while (head < cubeQueue.size) {
            val cur = cubeQueue[head++]
            val curIdx = encodeEdgePair(cur, eA, eB)
            val nextD = (table[curIdx].toInt() + 1).toByte()
            for (m in 0 until 18) {
                val nxt = cur.multiply(CubieCube.BASIC_MOVES[m])
                val nxtIdx = encodeEdgePair(nxt, eA, eB)
                if (table[nxtIdx].toInt() == -1) {
                    table[nxtIdx] = nextD
                    cubeQueue.add(nxt)
                }
            }
        }
        return table
    }

    fun validate(state: CubeNetState): Result<CubieCube> = CubieCube.fromNetState(state)

    fun solve(state: CubeNetState, method: SolveMethod): Result<SolvePlan> {
        return when (method) {
            SolveMethod.OPTIMAL -> solveOptimal(state)
            SolveMethod.CFOP -> solveCfop(state)
            SolveMethod.BEGINNER -> solveBeginner(state)
        }
    }

    fun solveOptimal(state: CubeNetState): Result<SolvePlan> {
        val rawMoves = KociembaSolver.solve(state).getOrElse { return Result.failure(it) }
        val simplified = simplifyFaceMoves(rawMoves)
        return Result.success(
            SolvePlan(
                method = SolveMethod.OPTIMAL,
                label = "Optimal (${simplified.size} moves)",
                steps = listOf(
                    SolveStep(
                        stage = SolveStage.OPTIMAL,
                        title = "Two-Phase Optimal Solution",
                        moves = simplified,
                    )
                ),
            )
        )
    }

    fun solveCross(cubie: CubieCube): List<String> {
        if (isCrossSolved(cubie)) return emptyList()
        val d1 = crossDistDrDf
        val d2 = crossDistDlDb
        val path = IntArray(10)

        fun dfs(cur: CubieCube, depthLeft: Int, idx: Int, lastFace: Int): Boolean {
            val h = maxOf(
                d1[encodeEdgePair(cur, 4, 5)].toInt(),
                d2[encodeEdgePair(cur, 6, 7)].toInt(),
            )
            if (h > depthLeft) return false
            if (depthLeft == 0) return isCrossSolved(cur)
            for (m in 0 until 18) {
                val face = m / 3
                if (face == lastFace || (lastFace - face == 3 && face < 3)) continue
                path[idx] = m
                if (dfs(cur.multiply(CubieCube.BASIC_MOVES[m]), depthLeft - 1, idx + 1, face)) {
                    return true
                }
            }
            return false
        }

        for (depth in 1..9) {
            if (dfs(cubie, depth, 0, -1)) {
                return (0 until depth).map { CubieCube.moveName(path[it]) }
            }
        }
        return emptyList()
    }

    private fun isCrossSolved(c: CubieCube): Boolean =
        c.ep[4] == 4 && c.eo[4] == 0 &&
            c.ep[5] == 5 && c.eo[5] == 0 &&
            c.ep[6] == 6 && c.eo[6] == 0 &&
            c.ep[7] == 7 && c.eo[7] == 0

    private data class SlotSpec(
        val slot: F2lSlot,
        val cornerIdx: Int,
        val edgeIdx: Int,
        val solveMacros: List<Macro>,
        val extractMacros: List<Macro>,
    )

    private val uMacros: List<Macro> by lazy {
        listOf(
            makeMacro(listOf("U")),
            makeMacro(listOf("U'")),
            makeMacro(listOf("U2")),
        )
    }

    private val slotSpecs: List<SlotSpec> by lazy {
        listOf(
            SlotSpec(
                slot = F2lSlot.FRONT_RIGHT,
                cornerIdx = 4,
                edgeIdx = 8,
                solveMacros = listOf(
                    makeMacro(listOf("R", "U", "R'")),
                    makeMacro(listOf("R", "U'", "R'")),
                    makeMacro(listOf("R", "U2", "R'")),
                    makeMacro(listOf("F'", "U'", "F")),
                    makeMacro(listOf("F'", "U", "F")),
                    makeMacro(listOf("F'", "U2", "F")),
                    makeMacro(listOf("R", "U2", "R'", "U'", "R", "U", "R'")),
                    makeMacro(listOf("F'", "U2", "F", "U", "F'", "U'", "F")),
                ),
                extractMacros = listOf(
                    makeMacro(listOf("R", "U", "R'")),
                    makeMacro(listOf("F'", "U'", "F")),
                ),
            ),
            SlotSpec(
                slot = F2lSlot.FRONT_LEFT,
                cornerIdx = 5,
                edgeIdx = 9,
                solveMacros = listOf(
                    makeMacro(listOf("L'", "U'", "L")),
                    makeMacro(listOf("L'", "U", "L")),
                    makeMacro(listOf("L'", "U2", "L")),
                    makeMacro(listOf("F", "U", "F'")),
                    makeMacro(listOf("F", "U'", "F'")),
                    makeMacro(listOf("F", "U2", "F'")),
                    makeMacro(listOf("L'", "U2", "L", "U", "L'", "U'", "L")),
                    makeMacro(listOf("F", "U2", "F'", "U'", "F", "U", "F'")),
                ),
                extractMacros = listOf(
                    makeMacro(listOf("L'", "U'", "L")),
                    makeMacro(listOf("F", "U", "F'")),
                ),
            ),
            SlotSpec(
                slot = F2lSlot.BACK_RIGHT,
                cornerIdx = 7,
                edgeIdx = 11,
                solveMacros = listOf(
                    makeMacro(listOf("R'", "U'", "R")),
                    makeMacro(listOf("R'", "U", "R")),
                    makeMacro(listOf("R'", "U2", "R")),
                    makeMacro(listOf("B", "U", "B'")),
                    makeMacro(listOf("B", "U'", "B'")),
                    makeMacro(listOf("B", "U2", "B'")),
                    makeMacro(listOf("R'", "U2", "R", "U", "R'", "U'", "R")),
                    makeMacro(listOf("B", "U2", "B'", "U'", "B", "U", "B'")),
                ),
                extractMacros = listOf(
                    makeMacro(listOf("R'", "U'", "R")),
                    makeMacro(listOf("B", "U", "B'")),
                ),
            ),
            SlotSpec(
                slot = F2lSlot.BACK_LEFT,
                cornerIdx = 6,
                edgeIdx = 10,
                solveMacros = listOf(
                    makeMacro(listOf("L", "U", "L'")),
                    makeMacro(listOf("L", "U'", "L'")),
                    makeMacro(listOf("L", "U2", "L'")),
                    makeMacro(listOf("B'", "U'", "B")),
                    makeMacro(listOf("B'", "U", "B")),
                    makeMacro(listOf("B'", "U2", "B")),
                    makeMacro(listOf("L", "U2", "L'", "U'", "L", "U", "L'")),
                    makeMacro(listOf("B'", "U2", "B", "U", "B'", "U'", "B")),
                ),
                extractMacros = listOf(
                    makeMacro(listOf("L", "U", "L'")),
                    makeMacro(listOf("B'", "U'", "B")),
                ),
            ),
        )
    }

    private fun isSlotSolved(c: CubieCube, spec: SlotSpec): Boolean =
        c.cp[spec.cornerIdx] == spec.cornerIdx && c.co[spec.cornerIdx] == 0 &&
            c.ep[spec.edgeIdx] == spec.edgeIdx && c.eo[spec.edgeIdx] == 0

    private fun encodePairState(c: CubieCube, cornerIdx: Int, edgeIdx: Int): Int {
        var cs = 0
        for (pos in 0..7) {
            if (c.cp[pos] == cornerIdx) {
                cs = pos * 3 + c.co[pos]
                break
            }
        }
        var es = 0
        for (pos in 0..11) {
            if (c.ep[pos] == edgeIdx) {
                es = pos * 2 + c.eo[pos]
                break
            }
        }
        return cs * 24 + es
    }

    private fun solveSingleF2lSlot(
        start: CubieCube,
        target: SlotSpec,
        unsolvedSpecs: List<SlotSpec>,
    ): List<String>? {
        if (isSlotSolved(start, target)) return emptyList()

        val macros = ArrayList<Macro>()
        macros.addAll(uMacros)
        macros.addAll(target.solveMacros)
        unsolvedSpecs.forEach { other ->
            if (other.slot != target.slot) {
                macros.addAll(other.extractMacros)
            }
        }

        val targetCode = target.cornerIdx * 3 * 24 + target.edgeIdx * 2
        val visited = BooleanArray(24 * 24)
        data class Node(val cube: CubieCube, val moves: List<String>)

        val queue = ArrayDeque<Node>()
        visited[encodePairState(start, target.cornerIdx, target.edgeIdx)] = true
        queue.add(Node(start, emptyList()))

        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (macro in macros) {
                val nxt = cur.cube.multiply(macro.cubie)
                val code = encodePairState(nxt, target.cornerIdx, target.edgeIdx)
                if (code == targetCode) {
                    return simplifyFaceMoves(cur.moves + macro.tokens)
                }
                if (!visited[code]) {
                    visited[code] = true
                    queue.add(Node(nxt, cur.moves + macro.tokens))
                }
            }
        }
        return null
    }

    fun solveCfop(state: CubeNetState): Result<SolvePlan> {
        val cubie0 = CubieCube.fromNetState(state).getOrElse { return Result.failure(it) }
        if (cubie0.isSolved()) {
            return Result.success(SolvePlan(SolveMethod.CFOP, "Already Solved", emptyList()))
        }

        var working = cubie0.copy()
        val steps = mutableListOf<SolveStep>()

        // 1. Cross
        val crossMoves = simplifyFaceMoves(solveCross(working))
        if (crossMoves.isNotEmpty()) {
            working = working.multiply(composeTokens(crossMoves))
            steps.add(SolveStep(SolveStage.CROSS, "White Cross", crossMoves))
        }

        // 2. F2L (greedily choose the unsolved slot with fewest moves)
        var pairNum = 1
        while (true) {
            val remaining = slotSpecs.filter { !isSlotSolved(working, it) }
            if (remaining.isEmpty()) break

            var bestSpec: SlotSpec? = null
            var bestMoves: List<String>? = null
            for (spec in remaining) {
                val candidate = solveSingleF2lSlot(working, spec, remaining)
                if (candidate != null && (bestMoves == null || candidate.size < bestMoves.size)) {
                    bestMoves = candidate
                    bestSpec = spec
                }
            }
            if (bestSpec == null || bestMoves == null) {
                // Fallback to Kociemba for unexpected edge case
                val rest = KociembaSolver.solve(applyCubieMovesToSolvedNet(working)).getOrNull().orEmpty()
                if (rest.isNotEmpty()) {
                    steps.add(SolveStep(SolveStage.F2L, "Finish Solve", rest))
                }
                return Result.success(SolvePlan(SolveMethod.CFOP, "CFOP (${steps.sumOf { it.moves.size }} moves)", steps))
            }
            working = working.multiply(composeTokens(bestMoves))
            steps.add(
                SolveStep(
                    stage = SolveStage.F2L,
                    title = "F2L #$pairNum (${bestSpec.slot.shortLabel})",
                    moves = bestMoves,
                )
            )
            pairNum++
        }

        // 3. OLL (match against 57 OLL algorithms with pre-AUF)
        val aufOptions = listOf(emptyList(), listOf("U"), listOf("U'"), listOf("U2"))
        if (!isTopOriented(working)) {
            val ollList = AlgorithmCatalog.all.filter { it.category == AlgCategory.OLL }
            var matchedOll: Pair<CubeAlgorithm, List<String>>? = null
            outer@ for (alg in ollList) {
                val algTokens = CubeSimulator.expandNotation(alg.notation)
                val algCubie = composeTokens(algTokens)
                for (pre in aufOptions) {
                    val afterPre = if (pre.isEmpty()) working else working.multiply(composeTokens(pre))
                    val candidate = afterPre.multiply(algCubie)
                    if (isTopOriented(candidate)) {
                        matchedOll = alg to simplifyFaceMoves(pre + algTokens)
                        working = candidate
                        break@outer
                    }
                }
            }
            if (matchedOll != null) {
                steps.add(
                    SolveStep(
                        stage = SolveStage.OLL,
                        title = matchedOll.first.name,
                        moves = matchedOll.second,
                    )
                )
            }
        }

        // 4. PLL + AUF (match against 21 PLL algorithms or direct AUF for PLL skip)
        if (!working.isSolved()) {
            var matchedAufOnly: List<String>? = null
            for (auf in aufOptions) {
                val cand = if (auf.isEmpty()) working else working.multiply(composeTokens(auf))
                if (cand.isSolved()) {
                    matchedAufOnly = auf
                    working = cand
                    break
                }
            }
            if (matchedAufOnly != null) {
                if (matchedAufOnly.isNotEmpty()) {
                    steps.add(SolveStep(SolveStage.AUF, "AUF", matchedAufOnly))
                }
            } else {
                val pllList = AlgorithmCatalog.all.filter { it.category == AlgCategory.PLL }
                var matchedPll: Pair<CubeAlgorithm, List<String>>? = null
                outerPll@ for (alg in pllList) {
                    val algTokens = CubeSimulator.expandNotation(alg.notation)
                    val algCubie = composeTokens(algTokens)
                    for (pre in aufOptions) {
                        val afterPre = if (pre.isEmpty()) working else working.multiply(composeTokens(pre))
                        val afterAlg = afterPre.multiply(algCubie)
                        for (post in aufOptions) {
                            val cand = if (post.isEmpty()) afterAlg else afterAlg.multiply(composeTokens(post))
                            if (cand.isSolved()) {
                                matchedPll = alg to simplifyFaceMoves(pre + algTokens + post)
                                working = cand
                                break@outerPll
                            }
                        }
                    }
                }
                if (matchedPll != null) {
                    steps.add(
                        SolveStep(
                            stage = SolveStage.PLL,
                            title = matchedPll.first.name,
                            moves = matchedPll.second,
                        )
                    )
                }
            }
        }

        val totalMoves = steps.sumOf { it.moves.count { tok -> !SolvePlan.isRotationToken(tok) } }
        return Result.success(
            SolvePlan(
                method = SolveMethod.CFOP,
                label = "CFOP ($totalMoves HTM)",
                steps = steps,
            )
        )
    }

    /**
     * Generates color-neutral CFOP alternatives by rotating the starting cube with x/z orientations
     * and picking the shortest Cross / total solution.
     */
    fun findBestColorNeutralCfop(scramble: String): Result<SolvePlan> {
        val baseState = CubeSimulator.simulate(3, scramble)
        val starts = listOf(
            emptyList<String>() to "Yellow Cross",
            listOf("x2") to "White Cross",
            listOf("x'") to "Green Cross",
            listOf("x") to "Blue Cross",
            listOf("z") to "Red Cross",
            listOf("z'") to "Orange Cross",
        )
        var bestPlan: SolvePlan? = null
        starts.forEach { (rotTokens, crossLabel) ->
            val rotStr = rotTokens.joinToString(" ")
            val rotatedState = if (rotTokens.isEmpty()) {
                baseState
            } else {
                CubeSimulator.simulate(3, "$scramble $rotStr".trim())
            }
            val plan = solveCfop(rotatedState).getOrNull() ?: return@forEach
            val fullSteps = if (rotTokens.isEmpty()) {
                plan.steps
            } else {
                listOf(SolveStep(SolveStage.SETUP, "Inspect ($crossLabel)", rotTokens)) + plan.steps
            }
            val wrapped = SolvePlan(
                method = SolveMethod.CFOP,
                label = "$crossLabel (${plan.htmMoves} HTM)",
                steps = fullSteps,
            )
            if (bestPlan == null || wrapped.htmMoves < bestPlan!!.htmMoves) {
                bestPlan = wrapped
            }
        }
        return bestPlan?.let { Result.success(it) } ?: solveCfop(baseState)
    }

    fun solveBeginner(state: CubeNetState): Result<SolvePlan> {
        val cubie0 = CubieCube.fromNetState(state).getOrElse { return Result.failure(it) }
        if (cubie0.isSolved()) {
            return Result.success(SolvePlan(SolveMethod.BEGINNER, "Already Solved", emptyList()))
        }

        var working = cubie0.copy()
        val steps = mutableListOf<SolveStep>()

        // 1. White Cross
        val crossMoves = simplifyFaceMoves(solveCross(working))
        if (crossMoves.isNotEmpty()) {
            working = working.multiply(composeTokens(crossMoves))
            steps.add(SolveStep(SolveStage.CROSS, "1. White Cross", crossMoves))
        }

        // 2. White Corners (each corner inserted with R U R' U' / L' U' L U triggers)
        val cornerMacrosBySlot = listOf(
            4 to listOf(
                makeMacro(listOf("R", "U", "R'", "U'")),
                makeMacro(listOf("R", "U", "R'")),
                makeMacro(listOf("F'", "U'", "F")),
            ),
            5 to listOf(
                makeMacro(listOf("L'", "U'", "L", "U")),
                makeMacro(listOf("L'", "U'", "L")),
                makeMacro(listOf("F", "U", "F'")),
            ),
            7 to listOf(
                makeMacro(listOf("R'", "U'", "R", "U")),
                makeMacro(listOf("R'", "U'", "R")),
                makeMacro(listOf("B", "U", "B'")),
            ),
            6 to listOf(
                makeMacro(listOf("L", "U", "L'", "U'")),
                makeMacro(listOf("L", "U", "L'")),
                makeMacro(listOf("B'", "U'", "B")),
            ),
        )
        val remainingCorners = cornerMacrosBySlot.map { it.first }.toMutableSet()
        val cornerMovesAll = mutableListOf<String>()
        for ((cIdx, triggers) in cornerMacrosBySlot) {
            if (working.cp[cIdx] == cIdx && working.co[cIdx] == 0) {
                remainingCorners.remove(cIdx)
                continue
            }
            val macros = ArrayList<Macro>().apply {
                addAll(uMacros)
                addAll(triggers)
                cornerMacrosBySlot.forEach { (otherIdx, otherTrig) ->
                    if (otherIdx != cIdx && otherIdx in remainingCorners) add(otherTrig.first())
                }
            }
            val found = bfsCorner(working, cIdx, macros).orEmpty()
            if (found.isNotEmpty()) {
                working = working.multiply(composeTokens(found))
                cornerMovesAll.addAll(found)
            }
            remainingCorners.remove(cIdx)
        }
        val cleanCorners = simplifyFaceMoves(cornerMovesAll)
        if (cleanCorners.isNotEmpty()) {
            steps.add(SolveStep(SolveStage.BEGINNER_CORNERS, "2. White Corners", cleanCorners))
        }

        // 3. Middle Layer Edges (8=FR, 9=FL, 11=BR, 10=BL)
        val middleSpecs = listOf(
            8 to listOf(
                makeMacro(listOf("U", "R", "U'", "R'", "U'", "F'", "U", "F")),
                makeMacro(listOf("U'", "F'", "U", "F", "U", "R", "U'", "R'")),
            ),
            9 to listOf(
                makeMacro(listOf("U'", "L'", "U", "L", "U", "F", "U'", "F'")),
                makeMacro(listOf("U", "F", "U'", "F'", "U'", "L'", "U", "L")),
            ),
            11 to listOf(
                makeMacro(listOf("U'", "R'", "U", "R", "U", "B", "U'", "B'")),
                makeMacro(listOf("U", "B", "U'", "B'", "U'", "R'", "U", "R")),
            ),
            10 to listOf(
                makeMacro(listOf("U", "L", "U'", "L'", "U'", "B'", "U", "B")),
                makeMacro(listOf("U'", "B'", "U", "B", "U", "L", "U'", "L'")),
            ),
        )
        val remainingEdges = middleSpecs.map { it.first }.toMutableSet()
        val middleMovesAll = mutableListOf<String>()
        for ((eIdx, triggers) in middleSpecs) {
            if (working.ep[eIdx] == eIdx && working.eo[eIdx] == 0) {
                remainingEdges.remove(eIdx)
                continue
            }
            val macros = ArrayList<Macro>().apply {
                addAll(uMacros)
                addAll(triggers)
                middleSpecs.forEach { (otherIdx, otherTrig) ->
                    if (otherIdx != eIdx && otherIdx in remainingEdges) add(otherTrig.first())
                }
            }
            val found = bfsEdge(working, eIdx, macros).orEmpty()
            if (found.isNotEmpty()) {
                working = working.multiply(composeTokens(found))
                middleMovesAll.addAll(found)
            }
            remainingEdges.remove(eIdx)
        }
        val cleanMiddle = simplifyFaceMoves(middleMovesAll)
        if (cleanMiddle.isNotEmpty()) {
            steps.add(SolveStep(SolveStage.BEGINNER_MIDDLE, "3. Middle Layer Edges", cleanMiddle))
        }

        // 4. Yellow Cross (orient U edges 0..3 using F R U R' U' F')
        val fururf = makeMacro(listOf("F", "R", "U", "R'", "U'", "F'"))
        val llCrossMoves = bfsLastLayer(
            start = working,
            macros = uMacros + fururf,
            encode = { c ->
                (c.eo[0] shl 3) or (c.eo[1] shl 2) or (c.eo[2] shl 1) or c.eo[3]
            },
            isGoal = { c -> c.eo[0] == 0 && c.eo[1] == 0 && c.eo[2] == 0 && c.eo[3] == 0 },
        ).orEmpty()
        if (llCrossMoves.isNotEmpty()) {
            working = working.multiply(composeTokens(llCrossMoves))
            steps.add(SolveStep(SolveStage.BEGINNER_LL_CROSS, "4. Yellow Cross", simplifyFaceMoves(llCrossMoves)))
        }

        // 5. Orient Yellow Corners (Sune: R U R' U R U2 R')
        val sune = makeMacro(listOf("R", "U", "R'", "U", "R", "U2", "R'"))
        val llOrientMoves = bfsLastLayer(
            start = working,
            macros = uMacros + sune,
            encode = { c ->
                var code = 0
                for (i in 0..3) code = code * 3 + c.co[i]
                code
            },
            isGoal = { c -> c.co[0] == 0 && c.co[1] == 0 && c.co[2] == 0 && c.co[3] == 0 },
        ).orEmpty()
        if (llOrientMoves.isNotEmpty()) {
            working = working.multiply(composeTokens(llOrientMoves))
            steps.add(SolveStep(SolveStage.BEGINNER_LL_ORIENT, "5. Yellow Face (Sune)", simplifyFaceMoves(llOrientMoves)))
        }

        // 6. Permute Yellow Corners (Aa-Perm: R' F R' B2 R F' R' B2 R2 — preserves yellow orientation)
        val aPerm = makeMacro(listOf("R'", "F", "R'", "B2", "R", "F'", "R'", "B2", "R2"))
        val permCornersMoves = bfsLastLayer(
            start = working,
            macros = uMacros + aPerm,
            encode = { c ->
                var code = 0
                for (i in 0..3) code = code * 4 + c.cp[i]
                code
            },
            isGoal = { c -> c.cp[0] == 0 && c.cp[1] == 1 && c.cp[2] == 2 && c.cp[3] == 3 },
        ).orEmpty()
        if (permCornersMoves.isNotEmpty()) {
            working = working.multiply(composeTokens(permCornersMoves))
            steps.add(SolveStep(SolveStage.BEGINNER_LL_PERM, "6. Position Corners", simplifyFaceMoves(permCornersMoves)))
        }

        // 7. Permute Yellow Edges (Ua: R U' R U R U R U' R' U' R2)
        val uaPerm = makeMacro(listOf("R", "U'", "R", "U", "R", "U", "R", "U'", "R'", "U'", "R2"))
        val permEdgesMoves = bfsLastLayer(
            start = working,
            macros = uMacros + uaPerm,
            encode = { c ->
                var code = 0
                for (i in 0..3) code = code * 4 + c.ep[i]
                code * 4 + c.cp[0]
            },
            isGoal = { c -> c.isSolved() },
        ).orEmpty()
        if (permEdgesMoves.isNotEmpty()) {
            working = working.multiply(composeTokens(permEdgesMoves))
            steps.add(SolveStep(SolveStage.BEGINNER_LL_PERM, "7. Cycle Last Edges", simplifyFaceMoves(permEdgesMoves)))
        }

        val totalMoves = steps.sumOf { it.moves.size }
        return Result.success(
            SolvePlan(
                method = SolveMethod.BEGINNER,
                label = "Beginner ($totalMoves moves)",
                steps = steps,
            )
        )
    }

    private fun bfsCorner(start: CubieCube, cornerIdx: Int, macros: List<Macro>): List<String>? {
        val goal = cornerIdx * 3
        val visited = BooleanArray(24)
        data class Node(val cube: CubieCube, val moves: List<String>)
        fun enc(c: CubieCube): Int {
            for (p in 0..7) if (c.cp[p] == cornerIdx) return p * 3 + c.co[p]
            return 0
        }
        val startCode = enc(start)
        if (startCode == goal) return emptyList()
        val q = ArrayDeque<Node>()
        visited[startCode] = true
        q.add(Node(start, emptyList()))
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for (m in macros) {
                val nxt = cur.cube.multiply(m.cubie)
                val code = enc(nxt)
                if (code == goal) return cur.moves + m.tokens
                if (!visited[code]) {
                    visited[code] = true
                    q.add(Node(nxt, cur.moves + m.tokens))
                }
            }
        }
        return null
    }

    private fun bfsEdge(start: CubieCube, edgeIdx: Int, macros: List<Macro>): List<String>? {
        val goal = edgeIdx * 2
        val visited = BooleanArray(24)
        data class Node(val cube: CubieCube, val moves: List<String>)
        fun enc(c: CubieCube): Int {
            for (p in 0..11) if (c.ep[p] == edgeIdx) return p * 2 + c.eo[p]
            return 0
        }
        val startCode = enc(start)
        if (startCode == goal) return emptyList()
        val q = ArrayDeque<Node>()
        visited[startCode] = true
        q.add(Node(start, emptyList()))
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for (m in macros) {
                val nxt = cur.cube.multiply(m.cubie)
                val code = enc(nxt)
                if (code == goal) return cur.moves + m.tokens
                if (!visited[code]) {
                    visited[code] = true
                    q.add(Node(nxt, cur.moves + m.tokens))
                }
            }
        }
        return null
    }

    private fun bfsLastLayer(
        start: CubieCube,
        macros: List<Macro>,
        encode: (CubieCube) -> Int,
        isGoal: (CubieCube) -> Boolean,
    ): List<String>? {
        if (isGoal(start)) return emptyList()
        val visited = HashSet<Int>()
        data class Node(val cube: CubieCube, val moves: List<String>)
        val q = ArrayDeque<Node>()
        visited.add(encode(start))
        q.add(Node(start, emptyList()))
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            for (m in macros) {
                val nxt = cur.cube.multiply(m.cubie)
                if (isGoal(nxt)) return cur.moves + m.tokens
                val code = encode(nxt)
                if (visited.add(code)) {
                    q.add(Node(nxt, cur.moves + m.tokens))
                }
            }
        }
        return null
    }

    private fun isTopOriented(c: CubieCube): Boolean {
        for (i in 0..3) if (c.co[i] != 0 || c.eo[i] != 0) return false
        return true
    }

    private fun applyCubieMovesToSolvedNet(cubie: CubieCube): CubeNetState = cubie.toNetState()

    fun simplifyFaceMoves(tokens: List<String>): List<String> {
        val stack = mutableListOf<Pair<String, Int>>() // base -> quarter turns (1..3)
        tokens.forEach { raw ->
            val tok = raw.trim()
            if (tok.isEmpty()) return@forEach
            val power = when {
                tok.endsWith("2'") || tok.endsWith("2") -> 2
                tok.endsWith("'") -> 3
                else -> 1
            }
            val base = tok.trimEnd('2', '\'')
            val last = stack.lastOrNull()
            if (last != null && last.first == base) {
                val combined = (last.second + power) % 4
                stack.removeAt(stack.lastIndex)
                if (combined != 0) {
                    stack.add(base to combined)
                }
            } else {
                stack.add(base to power)
            }
        }
        return stack.map { (base, pow) ->
            when (pow) {
                1 -> base
                2 -> "${base}2"
                else -> "$base'"
            }
        }
    }
}
