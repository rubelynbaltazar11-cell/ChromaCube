package com.example.domain

enum class CubeFace { U, R, F, D, L, B }

data class CubeNetState(
    val size: Int,
    val faces: Map<CubeFace, Array<Array<CubeFace>>>,
)

object CubeSimulator {

    fun simulate(size: Int, scramble: String): CubeNetState {
        val n = size.coerceIn(2, 7)
        val faces = CubeFace.entries.associateWith { face ->
            Array(n) { Array(n) { face } }
        }

        val tokens = scramble.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        for (token in tokens) {
            applyToken(faces, n, token)
        }
        return CubeNetState(size = n, faces = faces)
    }

    private fun applyToken(faces: Map<CubeFace, Array<Array<CubeFace>>>, n: Int, token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) return

        val turns = when {
            clean.endsWith("2") -> 2
            clean.endsWith("'") -> 3
            else -> 1
        }
        val moveBody = clean.trimEnd('2', '\'')
        val layerPrefix = moveBody.firstOrNull()?.digitToIntOrNull()
        val bodyWithoutPrefix = if (layerPrefix != null) moveBody.drop(1) else moveBody
        val isWide = bodyWithoutPrefix.endsWith("w") || bodyWithoutPrefix.firstOrNull()?.isLowerCase() == true
        val baseChar = bodyWithoutPrefix.firstOrNull()?.uppercaseChar() ?: return
        val face = when (baseChar) {
            'U' -> CubeFace.U
            'D' -> CubeFace.D
            'L' -> CubeFace.L
            'R' -> CubeFace.R
            'F' -> CubeFace.F
            'B' -> CubeFace.B
            else -> return
        }

        val layers = when {
            layerPrefix != null -> layerPrefix.coerceIn(1, n / 2 + 1)
            isWide && n >= 3 -> 2
            else -> 1
        }
        repeat(turns) {
            rotateFaceClockwise(faces.getValue(face), n)
            for (layer in 0 until layers) {
                cycleLayer(faces, n, face, layer)
            }
        }
    }

    private fun rotateFaceClockwise(grid: Array<Array<CubeFace>>, n: Int) {
        val copy = Array(n) { r -> Array(n) { c -> grid[r][c] } }
        for (r in 0 until n) {
            for (c in 0 until n) {
                grid[c][n - 1 - r] = copy[r][c]
            }
        }
    }

    private fun cycleLayer(
        faces: Map<CubeFace, Array<Array<CubeFace>>>,
        n: Int,
        face: CubeFace,
        layer: Int,
    ) {
        val u = faces.getValue(CubeFace.U)
        val d = faces.getValue(CubeFace.D)
        val f = faces.getValue(CubeFace.F)
        val b = faces.getValue(CubeFace.B)
        val l = faces.getValue(CubeFace.L)
        val r = faces.getValue(CubeFace.R)

        val temp = Array(n) { CubeFace.U }

        when (face) {
            CubeFace.U -> {
                for (i in 0 until n) temp[i] = f[layer][i]
                for (i in 0 until n) f[layer][i] = r[layer][i]
                for (i in 0 until n) r[layer][i] = b[layer][i]
                for (i in 0 until n) b[layer][i] = l[layer][i]
                for (i in 0 until n) l[layer][i] = temp[i]
            }
            CubeFace.D -> {
                val row = n - 1 - layer
                for (i in 0 until n) temp[i] = f[row][i]
                for (i in 0 until n) f[row][i] = l[row][i]
                for (i in 0 until n) l[row][i] = b[row][i]
                for (i in 0 until n) b[row][i] = r[row][i]
                for (i in 0 until n) r[row][i] = temp[i]
            }
            CubeFace.R -> {
                val colR = n - 1 - layer
                for (i in 0 until n) temp[i] = u[i][colR]
                for (i in 0 until n) u[i][colR] = f[i][colR]
                for (i in 0 until n) f[i][colR] = d[i][colR]
                for (i in 0 until n) d[i][colR] = b[n - 1 - i][layer]
                for (i in 0 until n) b[n - 1 - i][layer] = temp[i]
            }
            CubeFace.L -> {
                val colB = n - 1 - layer
                for (i in 0 until n) temp[i] = u[i][layer]
                for (i in 0 until n) u[i][layer] = b[n - 1 - i][colB]
                for (i in 0 until n) b[n - 1 - i][colB] = d[i][layer]
                for (i in 0 until n) d[i][layer] = f[i][layer]
                for (i in 0 until n) f[i][layer] = temp[i]
            }
            CubeFace.F -> {
                val rowU = n - 1 - layer
                val colL = n - 1 - layer
                for (i in 0 until n) temp[i] = u[rowU][i]
                for (i in 0 until n) u[rowU][i] = l[n - 1 - i][colL]
                for (i in 0 until n) l[n - 1 - i][colL] = d[layer][n - 1 - i]
                for (i in 0 until n) d[layer][n - 1 - i] = r[i][layer]
                for (i in 0 until n) r[i][layer] = temp[i]
            }
            CubeFace.B -> {
                val rowD = n - 1 - layer
                val colR = n - 1 - layer
                for (i in 0 until n) temp[i] = u[layer][i]
                for (i in 0 until n) u[layer][i] = r[i][colR]
                for (i in 0 until n) r[i][colR] = d[rowD][n - 1 - i]
                for (i in 0 until n) d[rowD][n - 1 - i] = l[n - 1 - i][layer]
                for (i in 0 until n) l[n - 1 - i][layer] = temp[i]
            }
        }
    }
}
