package com.example.domain

enum class AlgCategory(val label: String) {
    PLL("PLL"),
    OLL("OLL"),
    F2L("F2L"),
}

enum class F2lSlot(
    val shortLabel: String,
    val displayName: String,
    val gripHint: String,
) {
    FRONT_RIGHT("FR", "Front-Right", "Standard right-hand R/U triggers"),
    FRONT_LEFT("FL", "Front-Left", "Left-hand L/U triggers (mirror of FR)"),
    BACK_RIGHT("BR", "Back-Right", "Rotationless back-right R'/U triggers"),
    BACK_LEFT("BL", "Back-Left", "Rotationless back-left L/U triggers"),
}

enum class AlgStatus(val label: String) {
    NEW("New"),
    LEARNING("Learning"),
    MASTERED("Mastered");

    companion object {
        fun fromName(name: String): AlgStatus =
            entries.firstOrNull { it.name == name } ?: NEW
    }
}

data class CubeAlgorithm(
    val id: String,
    val name: String,
    val category: AlgCategory,
    val subset: String,
    val notation: String,
    val fingertrickTip: String,
    val recognitionCue: String,
    val topYellowMask: List<Boolean>,
    val sideColors: List<Int>,
    val arrows: List<Pair<Int, Int>> = emptyList(),
) {
    fun notationForSlot(slot: F2lSlot): String =
        if (category == AlgCategory.F2L) {
            CubeSimulator.transformNotationForF2lSlot(notation, slot)
        } else {
            notation
        }

    fun visualSignature(): String = buildString {
        append(category.name)
        append('|')
        append(topYellowMask.joinToString("") { if (it) "1" else "0" })
        append('|')
        append(sideColors.joinToString(","))
    }
}

internal object AlgVisualComputer {
    fun computeOll(notation: String): Pair<List<Boolean>, List<Int>> {
        val state = CubeSimulator.simulate(3, CubeSimulator.invertNotation(notation))
        val u = state.faces.getValue(CubeFace.U)
        val b = state.faces.getValue(CubeFace.B)
        val r = state.faces.getValue(CubeFace.R)
        val f = state.faces.getValue(CubeFace.F)
        val l = state.faces.getValue(CubeFace.L)

        val topMask = buildList(9) {
            for (row in 0..2) {
                for (col in 0..2) {
                    add(u[row][col] == CubeFace.U)
                }
            }
        }
        val sideRing = listOf(
            b[0][2], b[0][1], b[0][0],
            r[0][2], r[0][1], r[0][0],
            f[0][0], f[0][1], f[0][2],
            l[0][0], l[0][1], l[0][2],
        ).map { if (it == CubeFace.U) 0 else 5 }

        return topMask to sideRing
    }

    fun computePllSideColors(notation: String): List<Int> {
        val state = CubeSimulator.simulate(3, CubeSimulator.invertNotation(notation))
        val b = state.faces.getValue(CubeFace.B)
        val r = state.faces.getValue(CubeFace.R)
        val f = state.faces.getValue(CubeFace.F)
        val l = state.faces.getValue(CubeFace.L)

        fun faceToCode(face: CubeFace): Int = when (face) {
            CubeFace.U -> 0
            CubeFace.F -> 1 // Green
            CubeFace.R -> 2 // Red
            CubeFace.B -> 3 // Blue
            CubeFace.L -> 4 // Orange
            CubeFace.D -> 5
        }

        return listOf(
            b[0][2], b[0][1], b[0][0],
            r[0][2], r[0][1], r[0][0],
            f[0][0], f[0][1], f[0][2],
            l[0][0], l[0][1], l[0][2],
        ).map(::faceToCode)
    }
}

object AlgorithmCatalog {
    val all: List<CubeAlgorithm> by lazy {
        PllCases.all + OllCases.all + F2lCases.all
    }
}
