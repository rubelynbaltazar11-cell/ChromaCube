package com.example

import com.example.domain.CubeFace
import com.example.domain.CubeSimulator
import com.example.domain.PuzzleType
import com.example.domain.ScrambleGenerator
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.domain.StatsCalculator
import com.example.domain.Wca3x3ScrambleService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CubeEngineUnitTest {

    @Test
    fun `stats calculator computes WCA Ao5 with +2 and single DNF correctly`() {
        // Solves newest -> oldest: 10s, 12s+2 (=14s), DNF, 8s, 9s
        // Sorted: 8s, 9s, 10s, 14s, DNF -> drop 8s & DNF -> mean(9, 10, 14) = 11000ms
        val solves = listOf(
            10_000L to SolvePenalty.NONE,
            12_000L to SolvePenalty.PLUS_TWO,
            5_000L to SolvePenalty.DNF,
            8_000L to SolvePenalty.NONE,
            9_000L to SolvePenalty.NONE,
        )
        val stats = StatsCalculator.calculate(solves)
        assertEquals(StatResult.Valid(8_000L), stats.bestSingle)
        assertEquals(StatResult.Valid(11_000L), stats.currentAo5)
        assertNotNull(stats.stdDevMs)
    }

    @Test
    fun `stats calculator marks Ao5 as DNF when two solves are DNF`() {
        val solves = listOf(
            10_000L to SolvePenalty.NONE,
            10_000L to SolvePenalty.DNF,
            10_000L to SolvePenalty.DNF,
            9_000L to SolvePenalty.NONE,
            8_000L to SolvePenalty.NONE,
        )
        val stats = StatsCalculator.calculate(solves)
        assertEquals(StatResult.Dnf, stats.currentAo5)
    }

    @Test
    fun `cube simulator restores solved state after 6 sexy moves`() {
        val sixSexy = List(6) { "R U R' U'" }.joinToString(" ")
        val state = CubeSimulator.simulate(3, sixSexy)
        CubeFace.entries.forEach { face ->
            val grid = state.faces.getValue(face)
            for (r in 0 until 3) {
                for (c in 0 until 3) {
                    assertEquals("Mismatch on $face[$r][$c]", face, grid[r][c])
                }
            }
        }
    }

    @Test
    fun `scramble generator produces expected token counts without consecutive face repeats`() {
        PuzzleType.entries.forEach { puzzle ->
            val scramble = ScrambleGenerator.generate(puzzle)
            val tokens = scramble.split(" ").filter { it.isNotBlank() }
            assertTrue("${puzzle.name} scramble should not be empty", tokens.size >= puzzle.scrambleLength)
            for (i in 1 until tokens.size) {
                val prevFace = tokens[i - 1].trimEnd('2', '\'')
                val curFace = tokens[i].trimEnd('2', '\'')
                assertTrue("Repeated face $curFace in $scramble", prevFace != curFace)
            }
        }
    }

    @Test
    fun `WCA 3x3 scramble service generates valid 20-move axis-pruned scrambles`() {
        repeat(50) {
            val scramble = Wca3x3ScrambleService.generate3x3Scramble()
            assertEquals(20, scramble.moveCount)
            assertEquals(20, scramble.moves.size)
            assertTrue(
                "Generated scramble failed validation: ${scramble.notation}",
                Wca3x3ScrambleService.isValidWca3x3Scramble(scramble.notation),
            )
            for (i in 1 until scramble.moves.size) {
                assertTrue(scramble.moves[i].face != scramble.moves[i - 1].face)
                if (i >= 2) {
                    val sameAxisTriplet =
                        scramble.moves[i].face.axis == scramble.moves[i - 1].face.axis &&
                            scramble.moves[i].face.axis == scramble.moves[i - 2].face.axis
                    assertFalse("Invalid ABA axis triplet in ${scramble.notation}", sameAxisTriplet)
                }
            }
            assertTrue(scramble.groupedNotation.contains("•"))
        }
    }

    @Test
    fun `WCA 3x3 scramble validator rejects redundant and malformed scrambles`() {
        assertTrue(Wca3x3ScrambleService.isValidWca3x3Scramble("R U2 F' L D2 B"))
        assertFalse(Wca3x3ScrambleService.isValidWca3x3Scramble("R R' U2"))
        assertFalse(Wca3x3ScrambleService.isValidWca3x3Scramble("R L R' U2"))
        assertFalse(Wca3x3ScrambleService.isValidWca3x3Scramble("X Y Z"))
        assertFalse(Wca3x3ScrambleService.isValidWca3x3Scramble(""))
    }

    @Test
    fun `stats calculator computes Mo3 and penalty breakdown`() {
        val solves = listOf(
            9_000L to SolvePenalty.NONE,
            10_000L to SolvePenalty.PLUS_TWO, // 12s
            9_000L to SolvePenalty.NONE,
            8_000L to SolvePenalty.DNF,
        )
        val stats = StatsCalculator.calculate(solves)
        assertEquals(StatResult.Valid(10_000L), stats.currentMo3)
        assertEquals(StatResult.Valid(10_000L), stats.bestMo3)
        assertEquals(1, stats.plusTwoCount)
        assertEquals(1, stats.dnfCount)
    }

    @Test
    fun `cube simulator handles 6x6 and 7x7 wide moves cleanly`() {
        val state6 = CubeSimulator.simulate(6, "3Rw 3Rw'")
        val state7 = CubeSimulator.simulate(7, "3Uw 3Uw'")
        CubeFace.entries.forEach { face ->
            assertEquals(face, state6.faces.getValue(face)[0][0])
            assertEquals(face, state7.faces.getValue(face)[3][3])
        }
    }
}
