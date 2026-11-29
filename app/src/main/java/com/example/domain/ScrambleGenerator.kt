package com.example.domain

import kotlin.random.Random

object ScrambleGenerator {

    private data class MoveDef(val base: String, val axis: Int)

    private val cube3Moves = listOf(
        MoveDef("U", 0), MoveDef("D", 0),
        MoveDef("L", 1), MoveDef("R", 1),
        MoveDef("F", 2), MoveDef("B", 2),
    )

    private val cube2Moves = listOf(
        MoveDef("U", 0), MoveDef("R", 1), MoveDef("F", 2)
    )

    private val cube4Moves = cube3Moves + listOf(
        MoveDef("Uw", 0), MoveDef("Rw", 1), MoveDef("Fw", 2)
    )

    private val cube5Moves = cube3Moves + listOf(
        MoveDef("Uw", 0), MoveDef("Dw", 0),
        MoveDef("Lw", 1), MoveDef("Rw", 1),
        MoveDef("Fw", 2), MoveDef("Bw", 2),
    )

    private val cube6Moves = cube5Moves + listOf(
        MoveDef("3Uw", 0), MoveDef("3Rw", 1), MoveDef("3Fw", 2),
    )

    private val cube7Moves = cube6Moves + listOf(
        MoveDef("3Dw", 0), MoveDef("3Lw", 1), MoveDef("3Bw", 2),
    )

    private val modifiers = listOf("", "'", "2")
    private val pyraMoves = listOf("U", "L", "R", "B")
    private val pyraMods = listOf("", "'")
    private val pyraTips = listOf("u", "l", "r", "b")
    private val skewbMoves = listOf("U", "L", "R", "B")

    fun generate(puzzleType: PuzzleType, random: Random = Random.Default): String {
        return when (puzzleType) {
            PuzzleType.CUBE_2X2 -> generateAxisScramble(cube2Moves, puzzleType.scrambleLength, random)
            PuzzleType.CUBE_3X3, PuzzleType.CUBE_3X3_OH ->
                Wca3x3ScrambleService.generate3x3Scramble(puzzleType.scrambleLength, random).notation
            PuzzleType.CUBE_3X3_BLD -> {
                val main = Wca3x3ScrambleService.generate3x3Scramble(puzzleType.scrambleLength, random).notation
                val wideOrient = listOf("", "Rw", "Rw'", "Rw2", "Fw", "Fw'").random(random)
                val upOrient = listOf("", "Uw", "Uw'", "Uw2").random(random)
                listOf(main, wideOrient, upOrient).filter { it.isNotBlank() }.joinToString(" ")
            }
            PuzzleType.CUBE_4X4 -> generateAxisScramble(cube4Moves, puzzleType.scrambleLength, random)
            PuzzleType.CUBE_5X5 -> generateAxisScramble(cube5Moves, puzzleType.scrambleLength, random)
            PuzzleType.CUBE_6X6 -> generateAxisScramble(cube6Moves, puzzleType.scrambleLength, random)
            PuzzleType.CUBE_7X7 -> generateAxisScramble(cube7Moves, puzzleType.scrambleLength, random)
            PuzzleType.MEGAMINX -> generateMegaminxScramble(random)
            PuzzleType.PYRAMINX -> generatePyraminxScramble(random)
            PuzzleType.SKEWB -> generateNoRepeatScramble(skewbMoves, listOf("", "'"), puzzleType.scrambleLength, random)
            PuzzleType.SQUARE_1 -> generateSquare1Scramble(puzzleType.scrambleLength, random)
            PuzzleType.CLOCK -> generateClockScramble(random)
        }
    }

    private fun generateAxisScramble(
        pool: List<MoveDef>,
        length: Int,
        random: Random,
    ): String {
        val result = ArrayList<String>(length)
        var lastMove: MoveDef? = null
        var secondLastMove: MoveDef? = null

        while (result.size < length) {
            val candidate = pool.random(random)
            if (candidate.base == lastMove?.base) continue
            if (lastMove != null && secondLastMove != null &&
                candidate.axis == lastMove.axis && candidate.axis == secondLastMove.axis
            ) {
                continue
            }
            val mod = modifiers.random(random)
            result.add("${candidate.base}$mod")
            secondLastMove = lastMove
            lastMove = candidate
        }
        return result.joinToString(" ")
    }

    private fun generateMegaminxScramble(random: Random): String {
        val lines = ArrayList<String>(7)
        repeat(7) {
            val row = ArrayList<String>(11)
            repeat(10) { step ->
                val face = if (step % 2 == 0) "R" else "D"
                val dir = if (random.nextBoolean()) "++" else "--"
                row.add("$face$dir")
            }
            row.add(if (random.nextBoolean()) "U" else "U'")
            lines.add(row.joinToString(" "))
        }
        return lines.joinToString("  ")
    }

    private fun generateSquare1Scramble(length: Int, random: Random): String {
        val parts = ArrayList<String>(length)
        repeat(length) {
            var top: Int
            var bottom: Int
            do {
                top = random.nextInt(-5, 7)
                bottom = random.nextInt(-5, 7)
            } while (top == 0 && bottom == 0)
            parts.add("($top,$bottom)")
        }
        return parts.joinToString(" / ") + " /"
    }

    private fun generateClockScramble(random: Random): String {
        val frontMoves = listOf("UR", "DR", "DL", "UL", "U", "R", "D", "L", "ALL")
        val backMoves = listOf("U", "R", "D", "L", "ALL")
        val tokens = ArrayList<String>(16)

        fun dialAmount(): String {
            val v = random.nextInt(-5, 7)
            return if (v >= 0) "$v+" else "${-v}-"
        }

        frontMoves.forEach { m -> tokens.add("$m${dialAmount()}") }
        tokens.add("y2")
        backMoves.forEach { m -> tokens.add("$m${dialAmount()}") }
        val pins = listOf("UR", "DR", "DL", "UL").filter { random.nextBoolean() }
        if (pins.isNotEmpty()) {
            tokens.addAll(pins)
        }
        return tokens.joinToString(" ")
    }

    private fun generatePyraminxScramble(random: Random): String {
        val body = generateNoRepeatScramble(pyraMoves, pyraMods, 10, random)
        val tipMoves = pyraTips.mapNotNull { tip ->
            when (random.nextInt(3)) {
                0 -> tip
                1 -> "$tip'"
                else -> null
            }
        }
        return if (tipMoves.isEmpty()) body else "$body ${tipMoves.joinToString(" ")}"
    }

    private fun generateNoRepeatScramble(
        faces: List<String>,
        mods: List<String>,
        length: Int,
        random: Random,
    ): String {
        val result = ArrayList<String>(length)
        var lastFace: String? = null
        while (result.size < length) {
            val face = faces.random(random)
            if (face == lastFace) continue
            result.add("$face${mods.random(random)}")
            lastFace = face
        }
        return result.joinToString(" ")
    }
}
