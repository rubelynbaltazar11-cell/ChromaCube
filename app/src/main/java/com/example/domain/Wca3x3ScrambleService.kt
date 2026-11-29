package com.example.domain

import kotlin.random.Random

enum class CubeAxis { UD, LR, FB }

enum class WcaMoveFace(val symbol: String, val axis: CubeAxis) {
    U("U", CubeAxis.UD),
    D("D", CubeAxis.UD),
    L("L", CubeAxis.LR),
    R("R", CubeAxis.LR),
    F("F", CubeAxis.FB),
    B("B", CubeAxis.FB);

    companion object {
        fun fromSymbol(symbol: String): WcaMoveFace? =
            entries.firstOrNull { it.symbol == symbol }
    }
}

enum class MoveModifier(val suffix: String) {
    CW(""),
    CCW("'"),
    DOUBLE("2");

    companion object {
        fun fromSuffix(suffix: String): MoveModifier? =
            entries.firstOrNull { it.suffix == suffix }
    }
}

data class WcaMove(
    val face: WcaMoveFace,
    val modifier: MoveModifier,
) {
    val notation: String get() = "${face.symbol}${modifier.suffix}"
}

data class WcaScramble(
    val moves: List<WcaMove>,
    val notation: String,
    val groupedNotation: String,
    val moveCount: Int,
)

/**
 * Dedicated WCA-compliant 3x3x3 scramble service.
 * Generates 20-move non-redundant scrambles pruning consecutive identical faces
 * and commutative opposite-face axis triplets (e.g., R L R').
 */
object Wca3x3ScrambleService {

    const val DEFAULT_WCA_3X3_LENGTH = 20

    fun generate3x3Scramble(
        length: Int = DEFAULT_WCA_3X3_LENGTH,
        random: Random = Random.Default,
    ): WcaScramble {
        val targetLength = length.coerceIn(18, 25)
        val moves = ArrayList<WcaMove>(targetLength)
        var lastFace: WcaMoveFace? = null
        var secondLastFace: WcaMoveFace? = null

        val allFaces = WcaMoveFace.entries
        val allModifiers = MoveModifier.entries

        while (moves.size < targetLength) {
            val candidate = allFaces[random.nextInt(allFaces.size)]
            if (candidate == lastFace) continue
            if (lastFace != null && secondLastFace != null &&
                candidate.axis == lastFace.axis &&
                candidate.axis == secondLastFace.axis
            ) {
                continue
            }
            val mod = allModifiers[random.nextInt(allModifiers.size)]
            moves.add(WcaMove(candidate, mod))
            secondLastFace = lastFace
            lastFace = candidate
        }

        val notation = moves.joinToString(" ") { it.notation }
        val grouped = moves.chunked(5).joinToString("  •  ") { chunk ->
            chunk.joinToString(" ") { it.notation }
        }
        return WcaScramble(
            moves = moves,
            notation = notation,
            groupedNotation = grouped,
            moveCount = moves.size,
        )
    }

    fun formatGrouped(notation: String): String {
        val tokens = notation.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.size <= 6) return tokens.joinToString(" ")
        return tokens.chunked(5).joinToString("  •  ") { it.joinToString(" ") }
    }

    fun isValidWca3x3Scramble(notation: String): Boolean {
        val tokens = notation.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return false

        var lastFace: WcaMoveFace? = null
        var secondLastFace: WcaMoveFace? = null

        for (token in tokens) {
            val faceSymbol = token.take(1)
            val suffix = token.drop(1)
            val face = WcaMoveFace.fromSymbol(faceSymbol) ?: return false
            MoveModifier.fromSuffix(suffix) ?: return false

            if (face == lastFace) return false
            if (lastFace != null && secondLastFace != null &&
                face.axis == lastFace.axis &&
                face.axis == secondLastFace.axis
            ) {
                return false
            }
            secondLastFace = lastFace
            lastFace = face
        }
        return true
    }
}
