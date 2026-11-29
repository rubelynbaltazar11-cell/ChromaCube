package com.example.domain

enum class CubeFace { U, R, F, D, L, B }

data class CubeNetState(
    val size: Int,
    val faces: Map<CubeFace, Array<Array<CubeFace>>>,
)

object CubeSimulator {

    fun expandNotation(notation: String): List<String> {
        val cleaned = notation
            .replace("[", "")
            .replace("]", "")
            .replace("(", " ( ")
            .replace(")", " ) ")
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val rawTokens = cleaned.split(Regex("\\s+")).filter { it.isNotBlank() }
        val result = mutableListOf<String>()
        var i = 0
        while (i < rawTokens.size) {
            val tok = rawTokens[i]
            if (tok == "(") {
                val group = mutableListOf<String>()
                var j = i + 1
                while (j < rawTokens.size && !rawTokens[j].startsWith(")")) {
                    group.add(rawTokens[j])
                    j++
                }
                val repeatToken = rawTokens.getOrNull(j)?.removePrefix(")") ?: ""
                val count = repeatToken.toIntOrNull()?.coerceIn(1, 12) ?: 1
                repeat(count) { result.addAll(group) }
                i = j + 1
            } else if (!tok.startsWith(")")) {
                result.add(tok)
                i++
            } else {
                i++
            }
        }
        return result
    }

    fun invertNotation(notation: String): String {
        val tokens = expandNotation(notation)
        return tokens.reversed().joinToString(" ") { tok ->
            when {
                tok.endsWith("2'") -> tok.dropLast(1)
                tok.endsWith("2") -> tok
                tok.endsWith("'") -> tok.dropLast(1)
                else -> "$tok'"
            }
        }
    }

    fun transformNotationForF2lSlot(frNotation: String, slot: F2lSlot): String {
        if (slot == F2lSlot.FRONT_RIGHT) return frNotation
        val tokens = expandNotation(frNotation)
        return tokens.joinToString(" ") { tok ->
            when (slot) {
                F2lSlot.FRONT_RIGHT -> tok
                F2lSlot.FRONT_LEFT -> mirrorLeftRightToken(tok)
                F2lSlot.BACK_RIGHT -> mirrorFrontBackToken(tok)
                F2lSlot.BACK_LEFT -> rotateY2Token(tok)
            }
        }
    }

    private fun splitModifier(tok: String): Pair<String, String> {
        return when {
            tok.endsWith("2'") -> tok.dropLast(2) to "2"
            tok.endsWith("2") -> tok.dropLast(1) to "2"
            tok.endsWith("'") -> tok.dropLast(1) to "'"
            else -> tok to ""
        }
    }

    private fun flipMod(mod: String): String = when (mod) {
        "'" -> ""
        "2" -> "2"
        else -> "'"
    }

    private fun mirrorLeftRightToken(tok: String): String {
        val (base, mod) = splitModifier(tok)
        val newBase = when (base) {
            "R" -> "L"
            "L" -> "R"
            "r", "Rw" -> "l"
            "l", "Lw" -> "r"
            "M" -> "M"
            "x" -> "x"
            "y" -> "y"
            "z" -> "z"
            else -> base
        }
        val newMod = when (base) {
            "M", "x" -> mod
            else -> flipMod(mod)
        }
        return "$newBase$newMod"
    }

    private fun mirrorFrontBackToken(tok: String): String {
        val (base, mod) = splitModifier(tok)
        val newBase = when (base) {
            "F" -> "B"
            "B" -> "F"
            "f", "Fw" -> "b"
            "b", "Bw" -> "f"
            "S" -> "S"
            "z" -> "z"
            else -> base
        }
        val newMod = when (base) {
            "S", "z" -> mod
            else -> flipMod(mod)
        }
        return "$newBase$newMod"
    }

    private fun rotateY2Token(tok: String): String {
        val (base, mod) = splitModifier(tok)
        val newBase = when (base) {
            "R" -> "L"
            "L" -> "R"
            "F" -> "B"
            "B" -> "F"
            "r", "Rw" -> "l"
            "l", "Lw" -> "r"
            "f", "Fw" -> "b"
            "b", "Bw" -> "f"
            "M" -> "M"
            "S" -> "S"
            "x" -> "x"
            "z" -> "z"
            else -> base
        }
        val newMod = when (base) {
            "M", "S", "x", "z" -> flipMod(mod)
            else -> mod
        }
        return "$newBase$newMod"
    }

    fun simulate(size: Int, scramble: String): CubeNetState {
        val n = size.coerceIn(2, 7)
        val faces = CubeFace.entries.associateWith { face ->
            Array(n) { Array(n) { face } }
        }

        val tokens = expandNotation(scramble)
        for (token in tokens) {
            applyToken(faces, n, token)
        }
        return CubeNetState(size = n, faces = faces)
    }

    fun simulateFrom(initial: CubeNetState, notation: String): CubeNetState {
        val n = initial.size.coerceIn(2, 7)
        val faces = CubeFace.entries.associateWith { face ->
            val src = initial.faces.getValue(face)
            Array(n) { r -> Array(n) { c -> src[r][c] } }
        }
        val tokens = expandNotation(notation)
        for (token in tokens) {
            applyToken(faces, n, token)
        }
        return CubeNetState(size = n, faces = faces)
    }

    private fun applyToken(faces: Map<CubeFace, Array<Array<CubeFace>>>, n: Int, token: String) {
        val clean = token.trim()
        if (clean.isEmpty()) return

        val turns = when {
            clean.endsWith("2") || clean.endsWith("2'") -> 2
            clean.endsWith("'") -> 3
            else -> 1
        }
        val moveBody = clean.trimEnd('2', '\'')
        val layerPrefix = moveBody.firstOrNull()?.digitToIntOrNull()
        val bodyWithoutPrefix = if (layerPrefix != null) moveBody.drop(1) else moveBody

        when (bodyWithoutPrefix) {
            "M" -> {
                if (n >= 3) {
                    repeat(turns) { cycleLayer(faces, n, CubeFace.L, 1) }
                }
                return
            }
            "E" -> {
                if (n >= 3) {
                    repeat(turns) { cycleLayer(faces, n, CubeFace.D, 1) }
                }
                return
            }
            "S" -> {
                if (n >= 3) {
                    repeat(turns) { cycleLayer(faces, n, CubeFace.F, 1) }
                }
                return
            }
            "x" -> {
                repeat(turns) {
                    rotateFaceClockwise(faces.getValue(CubeFace.R), n)
                    repeat(3) { rotateFaceClockwise(faces.getValue(CubeFace.L), n) }
                    for (layer in 0 until n) cycleLayer(faces, n, CubeFace.R, layer)
                }
                return
            }
            "y" -> {
                repeat(turns) {
                    rotateFaceClockwise(faces.getValue(CubeFace.U), n)
                    repeat(3) { rotateFaceClockwise(faces.getValue(CubeFace.D), n) }
                    for (layer in 0 until n) cycleLayer(faces, n, CubeFace.U, layer)
                }
                return
            }
            "z" -> {
                repeat(turns) {
                    rotateFaceClockwise(faces.getValue(CubeFace.F), n)
                    repeat(3) { rotateFaceClockwise(faces.getValue(CubeFace.B), n) }
                    for (layer in 0 until n) cycleLayer(faces, n, CubeFace.F, layer)
                }
                return
            }
        }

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
