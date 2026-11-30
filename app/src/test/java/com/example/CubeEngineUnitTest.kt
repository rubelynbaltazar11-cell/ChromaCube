package com.example

import com.example.data.preferences.WallpaperMode
import com.example.domain.AlgCategory
import com.example.domain.AlgorithmCatalog
import com.example.domain.CubeFace
import com.example.domain.CubeNetState
import com.example.domain.CubeSimulator
import com.example.domain.F2lSlot
import com.example.domain.FingertrickCatalog
import com.example.domain.PuzzleType
import com.example.domain.ScrambleGenerator
import com.example.domain.SolvePenalty
import com.example.domain.StatResult
import com.example.domain.StatsCalculator
import com.example.domain.Wca3x3ScrambleService
import com.example.ui.SoundWaveformSynthesizer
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
            assertFalse(scramble.groupedNotation.contains("•"))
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

    private fun assertF2lSolved(state: CubeNetState, label: String) {
        val d = state.faces.getValue(CubeFace.D)
        for (r in 0..2) {
            for (c in 0..2) {
                assertEquals("$label broke D[$r][$c]", CubeFace.D, d[r][c])
            }
        }
        listOf(CubeFace.F, CubeFace.R, CubeFace.B, CubeFace.L).forEach { face ->
            val grid = state.faces.getValue(face)
            for (r in 1..2) {
                for (c in 0..2) {
                    assertEquals("$label broke $face[$r][$c]", face, grid[r][c])
                }
            }
        }
    }

    @Test
    fun `all 57 OLL algorithms orient U layer without disturbing F2L and have distinct diagrams`() {
        val olls = AlgorithmCatalog.all.filter { it.category == AlgCategory.OLL }
        assertEquals(57, olls.size)

        val signatures = mutableSetOf<String>()
        olls.forEach { alg ->
            assertTrue("${alg.id} missing recognitionCue", alg.recognitionCue.isNotBlank())
            assertTrue("${alg.id} missing fingertrickTip", alg.fingertrickTip.isNotBlank())
            val setup = CubeSimulator.simulate(3, CubeSimulator.invertNotation(alg.notation))
            assertF2lSolved(setup, alg.id)
            assertTrue("${alg.id} did not un-orient any U stickers", alg.topYellowMask.count { it } < 9)
            assertTrue("${alg.id} duplicate visualSignature", signatures.add(alg.visualSignature()))
        }
    }

    @Test
    fun `all 21 PLL algorithms preserve U orientation and F2L and have distinct diagrams`() {
        val plls = AlgorithmCatalog.all.filter { it.category == AlgCategory.PLL }
        assertEquals(21, plls.size)

        val signatures = mutableSetOf<String>()
        plls.forEach { alg ->
            assertTrue("${alg.id} missing recognitionCue", alg.recognitionCue.isNotBlank())
            assertTrue("${alg.id} missing fingertrickTip", alg.fingertrickTip.isNotBlank())
            val setup = CubeSimulator.simulate(3, CubeSimulator.invertNotation(alg.notation))
            assertF2lSolved(setup, alg.id)
            val u = setup.faces.getValue(CubeFace.U)
            for (r in 0..2) {
                for (c in 0..2) {
                    assertEquals("${alg.id} disturbed U[$r][$c]", CubeFace.U, u[r][c])
                }
            }
            assertTrue("${alg.id} duplicate visualSignature", signatures.add(alg.visualSignature()))
        }
    }

    @Test
    fun `all 41 F2L cases across all 4 slots preserve cross and other 3 slots`() {
        val f2ls = AlgorithmCatalog.all.filter { it.category == AlgCategory.F2L }
        assertEquals(41, f2ls.size)

        f2ls.forEach { alg ->
            assertTrue("${alg.id} missing recognitionCue", alg.recognitionCue.isNotBlank())
            assertTrue("${alg.id} missing fingertrickTip", alg.fingertrickTip.isNotBlank())
            F2lSlot.entries.forEach { slot ->
                val slotAlg = alg.notationForSlot(slot)
                val setup = CubeSimulator.simulate(3, CubeSimulator.invertNotation(slotAlg))
                val d = setup.faces.getValue(CubeFace.D)
                val f = setup.faces.getValue(CubeFace.F)
                val r = setup.faces.getValue(CubeFace.R)
                val b = setup.faces.getValue(CubeFace.B)
                val l = setup.faces.getValue(CubeFace.L)

                // White cross preserved
                assertEquals("${alg.id} $slot D[0][1]", CubeFace.D, d[0][1])
                assertEquals("${alg.id} $slot D[1][0]", CubeFace.D, d[1][0])
                assertEquals("${alg.id} $slot D[1][2]", CubeFace.D, d[1][2])
                assertEquals("${alg.id} $slot D[2][1]", CubeFace.D, d[2][1])
                assertEquals("${alg.id} $slot D[1][1]", CubeFace.D, d[1][1])
                assertEquals("${alg.id} $slot F[2][1]", CubeFace.F, f[2][1])
                assertEquals("${alg.id} $slot R[2][1]", CubeFace.R, r[2][1])
                assertEquals("${alg.id} $slot B[2][1]", CubeFace.B, b[2][1])
                assertEquals("${alg.id} $slot L[2][1]", CubeFace.L, l[2][1])

                // Non-target slots must remain solved
                if (slot != F2lSlot.FRONT_RIGHT) {
                    assertEquals("${alg.id} $slot FR corner D", CubeFace.D, d[0][2])
                    assertEquals("${alg.id} $slot FR corner F", CubeFace.F, f[2][2])
                    assertEquals("${alg.id} $slot FR corner R", CubeFace.R, r[2][0])
                    assertEquals("${alg.id} $slot FR edge F", CubeFace.F, f[1][2])
                    assertEquals("${alg.id} $slot FR edge R", CubeFace.R, r[1][0])
                }
                if (slot != F2lSlot.FRONT_LEFT) {
                    assertEquals("${alg.id} $slot FL corner D", CubeFace.D, d[0][0])
                    assertEquals("${alg.id} $slot FL corner F", CubeFace.F, f[2][0])
                    assertEquals("${alg.id} $slot FL corner L", CubeFace.L, l[2][2])
                    assertEquals("${alg.id} $slot FL edge F", CubeFace.F, f[1][0])
                    assertEquals("${alg.id} $slot FL edge L", CubeFace.L, l[1][2])
                }
                if (slot != F2lSlot.BACK_RIGHT) {
                    assertEquals("${alg.id} $slot BR corner D", CubeFace.D, d[2][2])
                    assertEquals("${alg.id} $slot BR corner R", CubeFace.R, r[2][2])
                    assertEquals("${alg.id} $slot BR corner B", CubeFace.B, b[2][0])
                    assertEquals("${alg.id} $slot BR edge R", CubeFace.R, r[1][2])
                    assertEquals("${alg.id} $slot BR edge B", CubeFace.B, b[1][0])
                }
                if (slot != F2lSlot.BACK_LEFT) {
                    assertEquals("${alg.id} $slot BL corner D", CubeFace.D, d[2][0])
                    assertEquals("${alg.id} $slot BL corner B", CubeFace.B, b[2][2])
                    assertEquals("${alg.id} $slot BL corner L", CubeFace.L, l[2][0])
                    assertEquals("${alg.id} $slot BL edge B", CubeFace.B, b[1][2])
                    assertEquals("${alg.id} $slot BL edge L", CubeFace.L, l[1][0])
                }

                // Target slot must actually be unsolved in setup
                val targetSolved = when (slot) {
                    F2lSlot.FRONT_RIGHT -> d[0][2] == CubeFace.D && f[2][2] == CubeFace.F && f[1][2] == CubeFace.F && r[1][0] == CubeFace.R
                    F2lSlot.FRONT_LEFT -> d[0][0] == CubeFace.D && f[2][0] == CubeFace.F && f[1][0] == CubeFace.F && l[1][2] == CubeFace.L
                    F2lSlot.BACK_RIGHT -> d[2][2] == CubeFace.D && r[2][2] == CubeFace.R && r[1][2] == CubeFace.R && b[1][0] == CubeFace.B
                    F2lSlot.BACK_LEFT -> d[2][0] == CubeFace.D && b[2][2] == CubeFace.B && b[1][2] == CubeFace.B && l[1][0] == CubeFace.L
                }
                assertFalse("${alg.id} $slot had target slot already solved!", targetSolved)
            }
        }
    }

    @Test
    fun `fingertrick catalog has lessons and recognition guides for all categories`() {
        assertTrue(FingertrickCatalog.lessons.size >= 6)
        assertEquals(
            setOf(AlgCategory.F2L, AlgCategory.OLL, AlgCategory.PLL),
            FingertrickCatalog.recognitionGuide.map { it.category }.toSet(),
        )
    }

    @Test
    fun `sound waveform synthesizer builds valid sword draw and PB slash PCM buffers`() {
        val draw = SoundWaveformSynthesizer.createSwordDrawSamples()
        val slash = SoundWaveformSynthesizer.createPbSlashSamples()

        assertTrue("Sword draw buffer too short", draw.size > 10_000)
        assertTrue("PB slash buffer should be short and punchy", slash.size in 8_000..15_000)
        assertTrue("Sword draw has audible energy", draw.maxOf { kotlin.math.abs(it.toInt()) } > 10_000)
        assertTrue("PB slash has audible energy", slash.maxOf { kotlin.math.abs(it.toInt()) } > 10_000)
        assertEquals(
            setOf(
                WallpaperMode.LIVE_RGB,
                WallpaperMode.STATIC_GLOW,
                WallpaperMode.GALLERY,
                WallpaperMode.VIDEO,
                WallpaperMode.SOLID,
            ),
            WallpaperMode.entries.toSet(),
        )
        assertEquals(
            2,
            com.example.wallpaper.GalleryWallpaperStorage.computeInSampleSize(4000, 3000, 1920),
        )
    }

    @Test
    fun `csTimer codec round-trips sessions, penalties, multiphase splits, and scrTypes`() {
        val sessions = listOf(
            com.example.data.local.CubeSessionEntity(
                id = "s1",
                name = "3x3 Main",
                puzzleType = PuzzleType.CUBE_3X3.name,
            ),
            com.example.data.local.CubeSessionEntity(
                id = "s2",
                name = "2x2 Speed",
                puzzleType = PuzzleType.CUBE_2X2.name,
            ),
        )
        val solvesBySession = mapOf(
            "s1" to listOf(
                com.example.data.local.CubeSolveEntity(
                    id = "solve1",
                    sessionId = "s1",
                    puzzleType = PuzzleType.CUBE_3X3.name,
                    rawTimeMs = 10_500L,
                    penalty = SolvePenalty.NONE.name,
                    scramble = "R U R' U'",
                    splitsCsv = "1500,5200,1800,2000",
                    note = "Smooth cross",
                    createdAtMs = 1_700_000_000_000L,
                ),
                com.example.data.local.CubeSolveEntity(
                    id = "solve2",
                    sessionId = "s1",
                    puzzleType = PuzzleType.CUBE_3X3.name,
                    rawTimeMs = 12_340L,
                    penalty = SolvePenalty.PLUS_TWO.name,
                    scramble = "F R U R' U' F'",
                    splitsCsv = "",
                    note = "AUF",
                    createdAtMs = 1_700_000_060_000L,
                ),
            ),
            "s2" to listOf(
                com.example.data.local.CubeSolveEntity(
                    id = "solve3",
                    sessionId = "s2",
                    puzzleType = PuzzleType.CUBE_2X2.name,
                    rawTimeMs = 3_120L,
                    penalty = SolvePenalty.DNF.name,
                    scramble = "R U2 R' U'",
                    splitsCsv = "",
                    note = "",
                    createdAtMs = 1_700_000_120_000L,
                ),
            ),
        )

        val exportedJson = com.example.domain.CsTimerCodec.exportSessions(sessions, solvesBySession)
        val imported = com.example.domain.CsTimerCodec.importFromText(exportedJson).getOrThrow()

        assertEquals(2, imported.sessions.size)
        val s1 = imported.sessions[0]
        assertEquals("3x3 Main", s1.name)
        assertEquals(PuzzleType.CUBE_3X3, s1.puzzleType)
        assertEquals(2, s1.solves.size)
        assertEquals(10_500L, s1.solves[0].rawTimeMs)
        assertEquals(SolvePenalty.NONE, s1.solves[0].penalty)
        assertEquals(listOf(1500L, 5200L, 1800L, 2000L), s1.solves[0].splitsMs)
        assertEquals("Smooth cross", s1.solves[0].note)
        assertEquals(12_340L, s1.solves[1].rawTimeMs)
        assertEquals(SolvePenalty.PLUS_TWO, s1.solves[1].penalty)

        val s2 = imported.sessions[1]
        assertEquals("2x2 Speed", s2.name)
        assertEquals(PuzzleType.CUBE_2X2, s2.puzzleType)
        assertEquals(SolvePenalty.DNF, s2.solves[0].penalty)
    }

    @Test
    fun `csTimer codec imports single-session JSON arrays and CSV exports`() {
        val jsonArray = """[[[0,9420],"R U R' U'","",1700000000],[[2000,11110],"U2 R2","plus 2",1700000010],[[-1,8000],"F2 D'","",1700000020]]"""
        val arrayResult = com.example.domain.CsTimerCodec.importFromText(
            rawText = jsonArray,
            defaultSessionName = "Quick Array",
            defaultPuzzle = PuzzleType.CUBE_3X3_OH,
        ).getOrThrow()
        assertEquals(1, arrayResult.sessions.size)
        assertEquals("Quick Array", arrayResult.sessions[0].name)
        assertEquals(PuzzleType.CUBE_3X3_OH, arrayResult.sessions[0].puzzleType)
        assertEquals(3, arrayResult.totalSolves)
        assertEquals(SolvePenalty.PLUS_TWO, arrayResult.sessions[0].solves[1].penalty)
        assertEquals(SolvePenalty.DNF, arrayResult.sessions[0].solves[2].penalty)

        val csv = """
            No.;Time;Comment;Scramble;Date;P.1
            1;9.85;nice;R U2 R';2025-01-01
            2;12.34+;lockup;F R U;2025-01-01
            3;DNF(10.20);;L2 D';2025-01-01
        """.trimIndent()
        val csvResult = com.example.domain.CsTimerCodec.importFromText(csv).getOrThrow()
        assertEquals(3, csvResult.totalSolves)
        assertEquals(9_850L, csvResult.sessions[0].solves[0].rawTimeMs)
        assertEquals(SolvePenalty.NONE, csvResult.sessions[0].solves[0].penalty)
        assertEquals(10_340L, csvResult.sessions[0].solves[1].rawTimeMs)
        assertEquals(SolvePenalty.PLUS_TWO, csvResult.sessions[0].solves[1].penalty)
        assertEquals(SolvePenalty.DNF, csvResult.sessions[0].solves[2].penalty)
        assertEquals(10_200L, csvResult.sessions[0].solves[2].rawTimeMs)
    }

    @Test
    fun `phase label helpers support 2, 3, and 4 phase splits`() {
        assertEquals(listOf("F2L", "LL"), com.example.ui.components.phaseLabelsForCount(2))
        assertEquals(listOf("Cross", "F2L", "LL"), com.example.ui.components.phaseLabelsForCount(3))
        assertEquals(listOf("Cross", "F2L", "OLL", "PLL"), com.example.ui.components.phaseLabelsForCount(4))
        assertEquals(listOf("Cross", "F2L", "LL"), com.example.ui.components.shortPhaseLabelsForCount(3))
    }

    @Test
    fun `cube solvers solve 30 random scrambles across optimal, CFOP, color-neutral, and beginner`() {
        repeat(30) { idx ->
            val scramble = Wca3x3ScrambleService.generate3x3Scramble().notation
            val scrambledNet = CubeSimulator.simulate(3, scramble)

            val optimal = com.example.domain.CubeSolver.solveOptimal(scrambledNet).getOrThrow()
            assertTrue(
                "Optimal failed on #$idx: $scramble",
                com.example.domain.SolveAnalyzer.isNetSolved(
                    CubeSimulator.simulateFrom(scrambledNet, optimal.notation)
                ),
            )
            assertTrue("Optimal move count unreasonable: ${optimal.htmMoves}", optimal.htmMoves <= 26)

            val cfop = com.example.domain.CubeSolver.solveCfop(scrambledNet).getOrThrow()
            assertTrue(
                "CFOP failed on #$idx: $scramble -> ${cfop.notation}",
                com.example.domain.SolveAnalyzer.isNetSolved(
                    CubeSimulator.simulateFrom(scrambledNet, cfop.notation)
                ),
            )

            val beginner = com.example.domain.CubeSolver.solveBeginner(scrambledNet).getOrThrow()
            assertTrue(
                "Beginner failed on #$idx: $scramble -> ${beginner.notation}",
                com.example.domain.SolveAnalyzer.isNetSolved(
                    CubeSimulator.simulateFrom(scrambledNet, beginner.notation)
                ),
            )

            val cn = com.example.domain.CubeSolver.findBestColorNeutralCfop(scramble).getOrThrow()
            assertTrue(
                "CN-CFOP failed on #$idx: $scramble -> ${cn.notation}",
                com.example.domain.SolveAnalyzer.isNetSolved(
                    CubeSimulator.simulateFrom(scrambledNet, cn.notation)
                ),
            )
        }
    }

    @Test
    fun `solve analyzer computes moves, rotations, TPS, alternatives, and ghost split deltas`() {
        val scramble = "R U2 F' L D2 B' U R2 F L2 B' D2 R' U2 L F2"
        val pbSolve = com.example.data.local.CubeSolveEntity(
            id = "pb_1",
            sessionId = "s1",
            puzzleType = PuzzleType.CUBE_3X3.name,
            rawTimeMs = 10_000L,
            penalty = SolvePenalty.NONE.name,
            scramble = scramble,
            splitsCsv = "1500,5000,1500,2000", // Cum: 1500, 6500, 8000, 10000
            moveLog = "",
            note = "",
            createdAtMs = 1_700_000_000_000L,
        )

        val analysis = com.example.domain.SolveAnalyzer.analyzeSolve(pbSolve)
        assertTrue(analysis.htmCount > 0)
        assertTrue(analysis.qtmCount >= analysis.htmCount)
        assertTrue(analysis.tps > 0.0)
        assertTrue(analysis.alternatives.size >= 2)
        assertTrue(analysis.solvesScrambleCleanly)

        val smartPbSolve = pbSolve.copy(
            moveLog = "R@500,U@1200,F@1500,R'@3000,U@5500,R@8500",
        )
        val smartAnalysis = com.example.domain.SolveAnalyzer.analyzeSolve(smartPbSolve)
        assertTrue(smartAnalysis.isLoggedOrCustomMoves)

        val customAnalysis = com.example.domain.SolveAnalyzer.analyzeSolve(
            solve = pbSolve,
            customMovesText = "x y R U R' U'",
        )
        assertEquals(4, customAnalysis.htmCount)
        assertEquals(2, customAnalysis.rotationCount)
        assertEquals(0.4, customAnalysis.tps, 0.01)

        val labels = listOf("Cross", "F2L", "OLL", "PLL")
        // User completes Cross in 1080ms vs PB 1500ms -> -0.42s ahead
        val aheadGhost = com.example.domain.SolveAnalyzer.computeGhostRace(
            pbSolve = smartPbSolve,
            elapsedMs = 1_200L,
            currentSplitsMs = listOf(1_080L),
            phaseLabels = labels,
            liveBleMoveCount = 3,
        )!!
        assertTrue(aheadGhost.isAhead)
        assertEquals(-420L, aheadGhost.deltaMs)
        assertEquals("-0.42s ahead", aheadGhost.deltaText)

        // User completes Cross in 1810ms vs PB 1500ms -> +0.31s behind
        val behindGhost = com.example.domain.SolveAnalyzer.computeGhostRace(
            pbSolve = smartPbSolve,
            elapsedMs = 2_000L,
            currentSplitsMs = listOf(1_810L),
            phaseLabels = labels,
            liveBleMoveCount = 4,
        )!!
        assertFalse(behindGhost.isAhead)
        assertEquals(310L, behindGhost.deltaMs)
        assertEquals("+0.31s behind", behindGhost.deltaText)
    }

    @Test
    fun `cube color classifier accurately identifies all 6 standard cube colors`() {
        assertEquals(CubeFace.U, com.example.ui.scanner.CubeColorClassifier.classifyRgb(242, 244, 240))
        assertEquals(CubeFace.D, com.example.ui.scanner.CubeColorClassifier.classifyRgb(240, 220, 30))
        assertEquals(CubeFace.F, com.example.ui.scanner.CubeColorClassifier.classifyRgb(25, 195, 70))
        assertEquals(CubeFace.B, com.example.ui.scanner.CubeColorClassifier.classifyRgb(28, 90, 235))
        assertEquals(CubeFace.L, com.example.ui.scanner.CubeColorClassifier.classifyRgb(245, 120, 25))
        assertEquals(CubeFace.R, com.example.ui.scanner.CubeColorClassifier.classifyRgb(220, 30, 38))
    }

    @Test
    fun `cube academy catalog covers all major puzzles and 3x3 methods including CFOP, Roux, ZB, ZZ and Petrus`() {
        val titles = com.example.domain.AcademyCatalog.courses.map { it.shortTitle }
        listOf(
            "2x2",
            "3x3 Beginner",
            "CFOP",
            "Roux",
            "ZB Method",
            "ZZ & Petrus",
            "4x4",
            "5x5",
            "Pyraminx",
            "Megaminx",
            "Skewb",
            "Square-1",
        ).forEach { expected ->
            assertTrue("Missing Academy course: $expected", expected in titles)
        }
        com.example.domain.AcademyCatalog.courses.forEach { course ->
            assertTrue("${course.id} must have steps", course.steps.isNotEmpty())
        }
    }

    @Test
    fun `cubie cube toNetState matches CubeSimulator after random moves`() {
        val moves = "R U2 F' L D2 B' U R'"
        val simNet = CubeSimulator.simulate(3, moves)
        val cubie = com.example.domain.CubieCube.fromNetState(simNet).getOrThrow()
        val reconstructed = cubie.toNetState()
        CubeFace.entries.forEach { face ->
            val expected = simNet.faces.getValue(face)
            val actual = reconstructed.faces.getValue(face)
            for (r in 0..2) {
                for (c in 0..2) {
                    assertEquals("Mismatch $face[$r][$c]", expected[r][c], actual[r][c])
                }
            }
        }
    }
}


