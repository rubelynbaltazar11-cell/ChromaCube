package com.example.domain

import kotlin.math.min

/**
 * Pure-Kotlin 3x3x3 Cubie representation + Kociemba Two-Phase Optimal Solver.
 * Move ordering: 0=U, 1=R, 2=F, 3=D, 4=L, 5=B; power 0=CW, 1=2, 2=CCW.
 */
data class CubieCube(
    val cp: IntArray = IntArray(8) { it },
    val co: IntArray = IntArray(8) { 0 },
    val ep: IntArray = IntArray(12) { it },
    val eo: IntArray = IntArray(12) { 0 },
) {
    fun copy(): CubieCube = CubieCube(cp.copyOf(), co.copyOf(), ep.copyOf(), eo.copyOf())

    fun isSolved(): Boolean {
        for (i in 0..7) if (cp[i] != i || co[i] != 0) return false
        for (i in 0..11) if (ep[i] != i || eo[i] != 0) return false
        return true
    }

    fun multiply(move: CubieCube): CubieCube {
        val ncp = IntArray(8)
        val nco = IntArray(8)
        for (c in 0..7) {
            ncp[c] = cp[move.cp[c]]
            nco[c] = (co[move.cp[c]] + move.co[c]) % 3
        }
        val nep = IntArray(12)
        val neo = IntArray(12)
        for (e in 0..11) {
            nep[e] = ep[move.ep[e]]
            neo[e] = (eo[move.ep[e]] + move.eo[e]) and 1
        }
        return CubieCube(ncp, nco, nep, neo)
    }

    fun toNetState(): CubeNetState {
        val faces = CubeFace.entries.associateWith { face ->
            Array(3) { Array(3) { face } }
        }
        for (i in 0..7) {
            val piece = cp[i]
            val ori = co[i]
            for (k in 0..2) {
                val (face, rc) = CORNER_FACELETS[i][(k + ori) % 3]
                faces.getValue(face)[rc.first][rc.second] = CORNER_COLORS[piece][k]
            }
        }
        for (i in 0..11) {
            val piece = ep[i]
            val ori = eo[i]
            for (k in 0..1) {
                val (face, rc) = EDGE_FACELETS[i][(k + ori) and 1]
                faces.getValue(face)[rc.first][rc.second] = EDGE_COLORS[piece][k]
            }
        }
        return CubeNetState(size = 3, faces = faces)
    }

    fun getTwist(): Int {
        var ret = 0
        for (i in 0..6) ret = 3 * ret + co[i]
        return ret
    }

    fun setTwist(twist: Int) {
        var t = twist
        var parity = 0
        for (i in 6 downTo 0) {
            co[i] = t % 3
            parity += co[i]
            t /= 3
        }
        co[7] = (3 - parity % 3) % 3
    }

    fun getFlip(): Int {
        var ret = 0
        for (i in 0..10) ret = 2 * ret + eo[i]
        return ret
    }

    fun setFlip(flip: Int) {
        var f = flip
        var parity = 0
        for (i in 10 downTo 0) {
            eo[i] = f and 1
            parity += eo[i]
            f = f ushr 1
        }
        eo[11] = parity and 1
    }

    fun getSliceCombo(): Int {
        var a = 0
        var x = 0
        for (j in 11 downTo 0) {
            if (ep[j] in 8..11) {
                a += Cnk(11 - j, x + 1)
                x++
            }
        }
        return a
    }

    fun setSliceCombo(idx: Int) {
        var sliceEdge = 8
        var otherEdge = 0
        var a = idx
        var x = 4
        ep.fill(-1)
        for (j in 0..11) {
            val c = Cnk(11 - j, x)
            if (a - c >= 0) {
                ep[j] = sliceEdge++
                a -= c
                x--
            } else {
                ep[j] = otherEdge++
            }
        }
    }

    fun getCpCoord(): Int {
        var ret = 0
        for (j in 7 downTo 1) {
            var s = 0
            for (i in j - 1 downTo 0) if (cp[i] > cp[j]) s++
            ret = (ret + s) * j
        }
        return ret
    }

    fun setCpCoord(idx: Int) {
        var a = idx
        val lehmer = IntArray(8)
        for (j in 1..7) {
            lehmer[j] = a % (j + 1)
            a /= (j + 1)
        }
        val used = BooleanArray(8)
        for (j in 7 downTo 0) {
            var k = lehmer[j]
            for (i in 7 downTo 0) {
                if (!used[i]) {
                    if (k == 0) {
                        cp[j] = i
                        used[i] = true
                        break
                    }
                    k--
                }
            }
        }
    }

    fun getUdEpCoord(): Int {
        var ret = 0
        for (j in 7 downTo 1) {
            var s = 0
            for (i in j - 1 downTo 0) if (ep[i] > ep[j]) s++
            ret = (ret + s) * j
        }
        return ret
    }

    fun setUdEpCoord(idx: Int) {
        var a = idx
        val lehmer = IntArray(8)
        for (j in 1..7) {
            lehmer[j] = a % (j + 1)
            a /= (j + 1)
        }
        val used = BooleanArray(8)
        for (j in 7 downTo 0) {
            var k = lehmer[j]
            for (i in 7 downTo 0) {
                if (!used[i]) {
                    if (k == 0) {
                        ep[j] = i
                        used[i] = true
                        break
                    }
                    k--
                }
            }
        }
    }

    fun getSlicePermCoord(): Int {
        var ret = 0
        for (j in 3 downTo 1) {
            var s = 0
            for (i in j - 1 downTo 0) if (ep[8 + i] > ep[8 + j]) s++
            ret = (ret + s) * j
        }
        return ret
    }

    fun setSlicePermCoord(idx: Int) {
        var a = idx
        val lehmer = IntArray(4)
        for (j in 1..3) {
            lehmer[j] = a % (j + 1)
            a /= (j + 1)
        }
        val used = BooleanArray(4)
        for (j in 3 downTo 0) {
            var k = lehmer[j]
            for (i in 3 downTo 0) {
                if (!used[i]) {
                    if (k == 0) {
                        ep[8 + j] = 8 + i
                        used[i] = true
                        break
                    }
                    k--
                }
            }
        }
    }

    companion object {
        private val CNK = Array(13) { IntArray(5) }.apply {
            for (n in 0..12) {
                this[n][0] = 1
                for (k in 1..min(n, 4)) {
                    this[n][k] = this[n - 1][k - 1] + this[n - 1][k]
                }
            }
        }

        fun Cnk(n: Int, k: Int): Int {
            if (n < k || k < 0 || n > 12 || k > 4) return 0
            return CNK[n][k]
        }

        private val FACE_NAMES = arrayOf("U", "R", "F", "D", "L", "B")
        private val POW_SUFFIX = arrayOf("", "2", "'")

        // Corner facelet coordinates in CubeNetState (CW order starting with U/D)
        private val CORNER_FACELETS = arrayOf(
            arrayOf(CubeFace.U to (2 to 2), CubeFace.R to (0 to 0), CubeFace.F to (0 to 2)), // 0 URF
            arrayOf(CubeFace.U to (2 to 0), CubeFace.F to (0 to 0), CubeFace.L to (0 to 2)), // 1 UFL
            arrayOf(CubeFace.U to (0 to 0), CubeFace.L to (0 to 0), CubeFace.B to (0 to 2)), // 2 ULB
            arrayOf(CubeFace.U to (0 to 2), CubeFace.B to (0 to 0), CubeFace.R to (0 to 2)), // 3 UBR
            arrayOf(CubeFace.D to (0 to 2), CubeFace.F to (2 to 2), CubeFace.R to (2 to 0)), // 4 DFR
            arrayOf(CubeFace.D to (0 to 0), CubeFace.L to (2 to 2), CubeFace.F to (2 to 0)), // 5 DLF
            arrayOf(CubeFace.D to (2 to 0), CubeFace.B to (2 to 2), CubeFace.L to (2 to 0)), // 6 DBL
            arrayOf(CubeFace.D to (2 to 2), CubeFace.R to (2 to 2), CubeFace.B to (2 to 0)), // 7 DRB
        )

        private val CORNER_COLORS = arrayOf(
            arrayOf(CubeFace.U, CubeFace.R, CubeFace.F),
            arrayOf(CubeFace.U, CubeFace.F, CubeFace.L),
            arrayOf(CubeFace.U, CubeFace.L, CubeFace.B),
            arrayOf(CubeFace.U, CubeFace.B, CubeFace.R),
            arrayOf(CubeFace.D, CubeFace.F, CubeFace.R),
            arrayOf(CubeFace.D, CubeFace.L, CubeFace.F),
            arrayOf(CubeFace.D, CubeFace.B, CubeFace.L),
            arrayOf(CubeFace.D, CubeFace.R, CubeFace.B),
        )

        // Edge facelet coordinates in CubeNetState
        private val EDGE_FACELETS = arrayOf(
            arrayOf(CubeFace.U to (1 to 2), CubeFace.R to (0 to 1)), // 0 UR
            arrayOf(CubeFace.U to (2 to 1), CubeFace.F to (0 to 1)), // 1 UF
            arrayOf(CubeFace.U to (1 to 0), CubeFace.L to (0 to 1)), // 2 UL
            arrayOf(CubeFace.U to (0 to 1), CubeFace.B to (0 to 1)), // 3 UB
            arrayOf(CubeFace.D to (1 to 2), CubeFace.R to (2 to 1)), // 4 DR
            arrayOf(CubeFace.D to (0 to 1), CubeFace.F to (2 to 1)), // 5 DF
            arrayOf(CubeFace.D to (1 to 0), CubeFace.L to (2 to 1)), // 6 DL
            arrayOf(CubeFace.D to (2 to 1), CubeFace.B to (2 to 1)), // 7 DB
            arrayOf(CubeFace.F to (1 to 2), CubeFace.R to (1 to 0)), // 8 FR
            arrayOf(CubeFace.F to (1 to 0), CubeFace.L to (1 to 2)), // 9 FL
            arrayOf(CubeFace.B to (1 to 2), CubeFace.L to (1 to 0)), // 10 BL
            arrayOf(CubeFace.B to (1 to 0), CubeFace.R to (1 to 2)), // 11 BR
        )

        private val EDGE_COLORS = arrayOf(
            arrayOf(CubeFace.U, CubeFace.R),
            arrayOf(CubeFace.U, CubeFace.F),
            arrayOf(CubeFace.U, CubeFace.L),
            arrayOf(CubeFace.U, CubeFace.B),
            arrayOf(CubeFace.D, CubeFace.R),
            arrayOf(CubeFace.D, CubeFace.F),
            arrayOf(CubeFace.D, CubeFace.L),
            arrayOf(CubeFace.D, CubeFace.B),
            arrayOf(CubeFace.F, CubeFace.R),
            arrayOf(CubeFace.F, CubeFace.L),
            arrayOf(CubeFace.B, CubeFace.L),
            arrayOf(CubeFace.B, CubeFace.R),
        )

        fun fromNetState(state: CubeNetState): Result<CubieCube> {
            val counts = CubeFace.entries.associateWith { 0 }.toMutableMap()
            CubeFace.entries.forEach { face ->
                val grid = state.faces.getValue(face)
                for (r in 0..2) {
                    for (c in 0..2) {
                        val sticker = grid[r][c]
                        counts[sticker] = (counts[sticker] ?: 0) + 1
                    }
                }
            }
            val badCount = counts.entries.firstOrNull { it.value != 9 }
            if (badCount != null) {
                return Result.failure(
                    IllegalArgumentException("Color ${badCount.key.name} appears ${badCount.value} times (expected 9).")
                )
            }

            // Map scanned/rotated center colors onto canonical WCA faces (U,R,F,D,L,B)
            val centerRemap = CubeFace.entries.associate { face ->
                state.faces.getValue(face)[1][1] to face
            }
            if (centerRemap.size != 6) {
                return Result.failure(IllegalArgumentException("All 6 center stickers must be distinct colors."))
            }

            fun stickerAt(face: CubeFace, rc: Pair<Int, Int>): CubeFace {
                val raw = state.faces.getValue(face)[rc.first][rc.second]
                return centerRemap[raw] ?: raw
            }

            val cp = IntArray(8)
            val co = IntArray(8)
            val seenCorners = BooleanArray(8)

            for (i in 0..7) {
                val f0 = stickerAt(CORNER_FACELETS[i][0].first, CORNER_FACELETS[i][0].second)
                val f1 = stickerAt(CORNER_FACELETS[i][1].first, CORNER_FACELETS[i][1].second)
                val f2 = stickerAt(CORNER_FACELETS[i][2].first, CORNER_FACELETS[i][2].second)

                val ori = when {
                    f0 == CubeFace.U || f0 == CubeFace.D -> 0
                    f1 == CubeFace.U || f1 == CubeFace.D -> 1
                    f2 == CubeFace.U || f2 == CubeFace.D -> 2
                    else -> return Result.failure(IllegalArgumentException("Invalid corner colors at slot $i."))
                }
                val col0 = when (ori) {
                    0 -> f0
                    1 -> f1
                    else -> f2
                }
                val col1 = when (ori) {
                    0 -> f1
                    1 -> f2
                    else -> f0
                }
                val col2 = when (ori) {
                    0 -> f2
                    1 -> f0
                    else -> f1
                }

                var matched = -1
                for (j in 0..7) {
                    if (CORNER_COLORS[j][0] == col0 && CORNER_COLORS[j][1] == col1 && CORNER_COLORS[j][2] == col2) {
                        matched = j
                        break
                    }
                }
                if (matched == -1 || seenCorners[matched]) {
                    return Result.failure(IllegalArgumentException("Duplicate or twisted corner detected ($col0/$col1/$col2)."))
                }
                seenCorners[matched] = true
                cp[i] = matched
                co[i] = ori
            }

            val ep = IntArray(12)
            val eo = IntArray(12)
            val seenEdges = BooleanArray(12)

            for (i in 0..11) {
                val f0 = stickerAt(EDGE_FACELETS[i][0].first, EDGE_FACELETS[i][0].second)
                val f1 = stickerAt(EDGE_FACELETS[i][1].first, EDGE_FACELETS[i][1].second)
                var matched = -1
                var ori = 0
                for (j in 0..11) {
                    if (EDGE_COLORS[j][0] == f0 && EDGE_COLORS[j][1] == f1) {
                        matched = j
                        ori = 0
                        break
                    }
                    if (EDGE_COLORS[j][0] == f1 && EDGE_COLORS[j][1] == f0) {
                        matched = j
                        ori = 1
                        break
                    }
                }
                if (matched == -1 || seenEdges[matched]) {
                    return Result.failure(IllegalArgumentException("Duplicate or invalid edge detected ($f0/$f1)."))
                }
                seenEdges[matched] = true
                ep[i] = matched
                eo[i] = ori
            }

            if (co.sum() % 3 != 0) {
                return Result.failure(IllegalArgumentException("Corner twist parity error — check a corner sticker."))
            }
            if (eo.sum() % 2 != 0) {
                return Result.failure(IllegalArgumentException("Edge flip parity error — check an edge sticker."))
            }
            if (permParity(cp) != permParity(ep)) {
                return Result.failure(IllegalArgumentException("Permutation parity error — two corners or edges are swapped."))
            }

            return Result.success(CubieCube(cp, co, ep, eo))
        }

        private fun permParity(perm: IntArray): Int {
            var inv = 0
            for (i in perm.indices) {
                for (j in i + 1 until perm.size) {
                    if (perm[i] > perm[j]) inv++
                }
            }
            return inv and 1
        }

        // Derive the 18 basic face moves directly from CubeSimulator so conventions match 100%
        val BASIC_MOVES: Array<CubieCube> by lazy {
            val base6 = Array(6) { f ->
                fromNetState(CubeSimulator.simulate(3, FACE_NAMES[f])).getOrThrow()
            }
            Array(18) { m ->
                val f = m / 3
                val p = m % 3
                var c = base6[f].copy()
                repeat(p) { c = c.multiply(base6[f]) }
                c
            }
        }

        fun moveName(moveIdx: Int): String = FACE_NAMES[moveIdx / 3] + POW_SUFFIX[moveIdx % 3]
    }
}

object KociembaSolver {
    private const val N_TWIST = 2187
    private const val N_FLIP = 2048
    private const val N_SLICE = 495
    private const val N_CP = 40320
    private const val N_UDEP = 40320
    private const val N_SLICE_PERM = 24

    // Phase 2 uses 10 moves out of 18: U, U2, U', R2, F2, D, D2, D', L2, B2
    private val PHASE2_MOVES = intArrayOf(0, 1, 2, 4, 7, 9, 10, 11, 13, 16)

    private class Tables {
        val twistMove = Array(N_TWIST) { IntArray(18) }
        val flipMove = Array(N_FLIP) { IntArray(18) }
        val sliceMove = Array(N_SLICE) { IntArray(18) }

        val cpMove = Array(N_CP) { IntArray(10) }
        val udEpMove = Array(N_UDEP) { IntArray(10) }
        val slicePermMove = Array(N_SLICE_PERM) { IntArray(10) }

        val sliceTwistPrun = ByteArray(N_SLICE * N_TWIST) { -1 }
        val sliceFlipPrun = ByteArray(N_SLICE * N_FLIP) { -1 }
        val cpSlicePrun = ByteArray(N_CP * N_SLICE_PERM) { -1 }
        val udEpSlicePrun = ByteArray(N_UDEP * N_SLICE_PERM) { -1 }

        init {
            val moves = CubieCube.BASIC_MOVES
            val c = CubieCube()
            for (i in 0 until N_TWIST) {
                c.setTwist(i)
                for (m in 0 until 18) twistMove[i][m] = c.multiply(moves[m]).getTwist()
            }
            for (i in 0 until N_FLIP) {
                c.setFlip(i)
                for (m in 0 until 18) flipMove[i][m] = c.multiply(moves[m]).getFlip()
            }
            for (i in 0 until N_SLICE) {
                c.setSliceCombo(i)
                for (m in 0 until 18) sliceMove[i][m] = c.multiply(moves[m]).getSliceCombo()
            }
            for (i in 0 until N_CP) {
                c.setCpCoord(i)
                for (mi in 0 until 10) cpMove[i][mi] = c.multiply(moves[PHASE2_MOVES[mi]]).getCpCoord()
            }
            for (i in 0 until N_UDEP) {
                c.setUdEpCoord(i)
                for (mi in 0 until 10) udEpMove[i][mi] = c.multiply(moves[PHASE2_MOVES[mi]]).getUdEpCoord()
            }
            for (i in 0 until N_SLICE_PERM) {
                c.setSlicePermCoord(i)
                for (mi in 0 until 10) slicePermMove[i][mi] = c.multiply(moves[PHASE2_MOVES[mi]]).getSlicePermCoord()
            }

            bfsPrunePhase1(sliceTwistPrun, N_TWIST, sliceMove, twistMove)
            bfsPrunePhase1(sliceFlipPrun, N_FLIP, sliceMove, flipMove)
            bfsPrunePhase2(cpSlicePrun, N_CP, cpMove, slicePermMove)
            bfsPrunePhase2(udEpSlicePrun, N_UDEP, udEpMove, slicePermMove)
        }

        private fun bfsPrunePhase1(
            table: ByteArray,
            stride: Int,
            sliceTbl: Array<IntArray>,
            otherTbl: Array<IntArray>,
        ) {
            val solvedSlice = CubieCube().getSliceCombo()
            val startIdx = solvedSlice * stride + 0
            table[startIdx] = 0
            val queue = IntArray(table.size)
            var head = 0
            var tail = 0
            queue[tail++] = startIdx
            while (head < tail) {
                val cur = queue[head++]
                val s = cur / stride
                val o = cur % stride
                val nextDist = (table[cur].toInt() + 1).toByte()
                for (m in 0 until 18) {
                    val ns = sliceTbl[s][m]
                    val no = otherTbl[o][m]
                    val nIdx = ns * stride + no
                    if (table[nIdx].toInt() == -1) {
                        table[nIdx] = nextDist
                        queue[tail++] = nIdx
                    }
                }
            }
        }

        private fun bfsPrunePhase2(
            table: ByteArray,
            nMain: Int,
            mainTbl: Array<IntArray>,
            slicePermTbl: Array<IntArray>,
        ) {
            table[0] = 0
            val queue = IntArray(table.size)
            var head = 0
            var tail = 0
            queue[tail++] = 0
            while (head < tail) {
                val cur = queue[head++]
                val main = cur / N_SLICE_PERM
                val sp = cur % N_SLICE_PERM
                val nextDist = (table[cur].toInt() + 1).toByte()
                for (mi in 0 until 10) {
                    val nm = mainTbl[main][mi]
                    val nsp = slicePermTbl[sp][mi]
                    val nIdx = nm * N_SLICE_PERM + nsp
                    if (table[nIdx].toInt() == -1) {
                        table[nIdx] = nextDist
                        queue[tail++] = nIdx
                    }
                }
            }
        }
    }

    private val tables: Tables by lazy { Tables() }

    fun solve(state: CubeNetState, maxTotalLength: Int = 22): Result<List<String>> {
        val cubie = CubieCube.fromNetState(state).getOrElse { return Result.failure(it) }
        if (cubie.isSolved()) return Result.success(emptyList())

        val tbl = tables
        val twist0 = cubie.getTwist()
        val flip0 = cubie.getFlip()
        val slice0 = cubie.getSliceCombo()
        val cp0 = cubie.getCpCoord()

        val p1Moves = IntArray(24)
        val p2Moves = IntArray(24)
        var bestSolution: List<String>? = null
        val initialBudget = maxOf(maxTotalLength, 26)
        var bestLen = initialBudget + 1
        val startNs = System.nanoTime()
        var timedOut = false
        var nodeCount = 0

        fun checkTimeout(): Boolean {
            if (timedOut) return true
            nodeCount++
            if ((nodeCount and 255) == 0) {
                val elapsed = System.nanoTime() - startNs
                if ((bestSolution != null && elapsed > 200_000_000L) || elapsed > 1_200_000_000L) {
                    timedOut = true
                }
            }
            return timedOut
        }

        fun searchPhase2(cp: Int, udEp: Int, sp: Int, depthLeft: Int, idx: Int, lastFace: Int): Boolean {
            if (cp == 0 && udEp == 0 && sp == 0) return true
            if (depthLeft == 0 || checkTimeout()) return false
            val h1 = tbl.cpSlicePrun[cp * N_SLICE_PERM + sp].toInt()
            val h2 = tbl.udEpSlicePrun[udEp * N_SLICE_PERM + sp].toInt()
            if (maxOf(h1, h2) > depthLeft) return false

            for (mi in 0 until 10) {
                val m = PHASE2_MOVES[mi]
                val face = m / 3
                if (face == lastFace || (lastFace - face == 3 && face < 3)) continue
                p2Moves[idx] = m
                if (
                    searchPhase2(
                        cp = tbl.cpMove[cp][mi],
                        udEp = tbl.udEpMove[udEp][mi],
                        sp = tbl.slicePermMove[sp][mi],
                        depthLeft = depthLeft - 1,
                        idx = idx + 1,
                        lastFace = face,
                    )
                ) {
                    return true
                }
                if (timedOut) return false
            }
            return false
        }

        fun tryPhase2(p1Len: Int): Boolean {
            var c = cubie
            for (i in 0 until p1Len) c = c.multiply(CubieCube.BASIC_MOVES[p1Moves[i]])
            val cp = c.getCpCoord()
            val udEp = c.getUdEpCoord()
            val sp = c.getSlicePermCoord()
            val maxP2 = (bestLen - 1 - p1Len).coerceAtMost(18)
            val minP2 = maxOf(
                tbl.cpSlicePrun[cp * N_SLICE_PERM + sp].toInt(),
                tbl.udEpSlicePrun[udEp * N_SLICE_PERM + sp].toInt(),
            )
            if (maxP2 < minP2) return false
            val lastFace = if (p1Len > 0) p1Moves[p1Len - 1] / 3 else -1
            for (d2 in minP2..maxP2) {
                if (timedOut) return false
                if (searchPhase2(cp, udEp, sp, d2, 0, lastFace)) {
                    val full = ArrayList<String>(p1Len + d2)
                    for (i in 0 until p1Len) full.add(CubieCube.moveName(p1Moves[i]))
                    for (i in 0 until d2) full.add(CubieCube.moveName(p2Moves[i]))
                    bestSolution = full
                    bestLen = full.size
                    return true
                }
            }
            return false
        }

        fun searchPhase1(twist: Int, flip: Int, slice: Int, depthLeft: Int, idx: Int, lastFace: Int): Boolean {
            if (checkTimeout()) return true
            val h1 = tbl.sliceTwistPrun[slice * N_TWIST + twist].toInt()
            val h2 = tbl.sliceFlipPrun[slice * N_FLIP + flip].toInt()
            val h = maxOf(h1, h2)
            if (h > depthLeft) return false
            if (depthLeft == 0) {
                return tryPhase2(idx) && bestLen <= maxTotalLength
            }
            for (m in 0 until 18) {
                val face = m / 3
                if (face == lastFace || (lastFace - face == 3 && face < 3)) continue
                p1Moves[idx] = m
                if (
                    searchPhase1(
                        twist = tbl.twistMove[twist][m],
                        flip = tbl.flipMove[flip][m],
                        slice = tbl.sliceMove[slice][m],
                        depthLeft = depthLeft - 1,
                        idx = idx + 1,
                        lastFace = face,
                    )
                ) {
                    if (timedOut || (bestSolution != null && bestLen <= maxTotalLength)) return true
                }
            }
            return false
        }

        val minD1 = maxOf(
            tbl.sliceTwistPrun[slice0 * N_TWIST + twist0].toInt(),
            tbl.sliceFlipPrun[slice0 * N_FLIP + flip0].toInt(),
        )
        for (d1 in minD1..14) {
            if (d1 >= bestLen || timedOut) break
            searchPhase1(twist0, flip0, slice0, d1, 0, -1)
            if (bestSolution != null && bestLen <= maxTotalLength) break
        }

        return bestSolution?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException("Could not find Kociemba solution within time budget."))
    }
}
