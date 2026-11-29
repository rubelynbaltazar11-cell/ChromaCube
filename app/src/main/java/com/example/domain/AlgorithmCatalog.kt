package com.example.domain

enum class AlgCategory(val label: String) {
    PLL("PLL"),
    OLL("OLL"),
    F2L("F2L"),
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

/**
 * Top-down 3x3 last-layer visual spec:
 * - topMask: 9 booleans for U stickers (row-major 0..8). True = oriented Yellow.
 * - sideRing: 12 booleans or side-color indices (0=Yellow/Oriented, 1=Green, 2=Red, 3=Blue, 4=Orange)
 *   around the perimeter clockwise starting from Back-Left (0..2 Back, 3..5 Right, 6..8 Front, 9..11 Left).
 * - arrows: pairs of 0..8 sticker indices showing cyclic permutation arrows for PLL.
 */
data class CubeAlgorithm(
    val id: String,
    val name: String,
    val category: AlgCategory,
    val subset: String,
    val notation: String,
    val fingertrickTip: String,
    val topYellowMask: List<Boolean>,
    val sideColors: List<Int>,
    val arrows: List<Pair<Int, Int>> = emptyList(),
)

object AlgorithmCatalog {

    val all: List<CubeAlgorithm> = listOf(
        // ==================== PLL (21 WCA Cases) ====================
        CubeAlgorithm(
            id = "pll_t", name = "T-Perm", category = AlgCategory.PLL, subset = "Adjacent Swap",
            notation = "R U R' U' R' F R2 U' R' U' R U R' F'",
            fingertrickTip = "Smooth right-hand trigger flow; pinch F' with right thumb or left index.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 1, 3, 4, 4, 2, 1, 3, 1, 2, 2, 4),
            arrows = listOf(2 to 8, 8 to 2, 3 to 5, 5 to 3)
        ),
        CubeAlgorithm(
            id = "pll_jb", name = "Jb-Perm", category = AlgCategory.PLL, subset = "Adjacent Swap",
            notation = "R U R' F' R U R' U' R' F R2 U' R' U'",
            fingertrickTip = "Fastest PLL when executed regripless with left-index F'.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 1, 2, 4, 4, 1, 2, 3, 4, 4, 4),
            arrows = listOf(2 to 8, 8 to 2, 5 to 7, 7 to 5)
        ),
        CubeAlgorithm(
            id = "pll_ja", name = "Ja-Perm", category = AlgCategory.PLL, subset = "Adjacent Swap",
            notation = "x R2 F R F' R U2 r' U r U2 x'",
            fingertrickTip = "Keep the bar on the left; rotate smoothly into x.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 3, 2, 1, 4, 1, 2, 3, 4, 4, 4),
            arrows = listOf(0 to 6, 6 to 0, 1 to 3, 3 to 1)
        ),
        CubeAlgorithm(
            id = "pll_y", name = "Y-Perm", category = AlgCategory.PLL, subset = "Diagonal Swap",
            notation = "F R U' R' U' R U R' F' R U R' U' R' F R F'",
            fingertrickTip = "Combination of two short OLL triggers; keep F' crisp.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 1, 1, 4, 4, 2, 1, 3, 3, 2, 2, 4),
            arrows = listOf(0 to 8, 8 to 0, 1 to 3, 3 to 1)
        ),
        CubeAlgorithm(
            id = "pll_ua", name = "Ua-Perm", category = AlgCategory.PLL, subset = "Edges Only",
            notation = "M2 U M U2 M' U M2",
            fingertrickTip = "MU-gen with left ring-pinky double flick for M2.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 3, 2, 1, 2, 1, 4, 1, 4, 2, 4),
            arrows = listOf(3 to 7, 7 to 5, 5 to 3)
        ),
        CubeAlgorithm(
            id = "pll_ub", name = "Ub-Perm", category = AlgCategory.PLL, subset = "Edges Only",
            notation = "M2 U' M U2 M' U' M2",
            fingertrickTip = "Mirror U' flicks with left index while pushing M slices.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 3, 2, 4, 2, 1, 2, 1, 4, 1, 4),
            arrows = listOf(5 to 7, 7 to 3, 3 to 5)
        ),
        CubeAlgorithm(
            id = "pll_h", name = "H-Perm", category = AlgCategory.PLL, subset = "Edges Only",
            notation = "M2 U M2 U2 M2 U M2",
            fingertrickTip = "Use right index/middle U2 double flick between M2 slices.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 1, 3, 2, 4, 2, 1, 3, 1, 4, 2, 4),
            arrows = listOf(1 to 7, 7 to 1, 3 to 5, 5 to 3)
        ),
        CubeAlgorithm(
            id = "pll_z", name = "Z-Perm", category = AlgCategory.PLL, subset = "Edges Only",
            notation = "M' U M2 U M2 U M' U2 M2",
            fingertrickTip = "Front-Right and Back-Left edges swap; keep right thumb anchored.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 4, 3, 2, 1, 2, 1, 2, 1, 4, 3, 4),
            arrows = listOf(1 to 3, 3 to 1, 5 to 7, 7 to 5)
        ),
        CubeAlgorithm(
            id = "pll_aa", name = "Aa-Perm", category = AlgCategory.PLL, subset = "Corners Only",
            notation = "x R' U R' D2 R U' R' D2 R2 x'",
            fingertrickTip = "Double-flick D2 with left ring+pinky.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 4, 1, 2, 3, 4, 1, 1, 2, 4, 4),
            arrows = listOf(0 to 2, 2 to 8, 8 to 0)
        ),
        CubeAlgorithm(
            id = "pll_ab", name = "Ab-Perm", category = AlgCategory.PLL, subset = "Corners Only",
            notation = "x R2 D2 R U R' D2 R U' R x'",
            fingertrickTip = "Inverse of Aa-Perm; preload D2 on the left ring finger.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 2, 4, 2, 1, 2, 1, 1, 3, 4, 4),
            arrows = listOf(0 to 8, 8 to 2, 2 to 0)
        ),
        CubeAlgorithm(
            id = "pll_e", name = "E-Perm", category = AlgCategory.PLL, subset = "Corners Only",
            notation = "x' R U' R' D R U R' D' R U R' D R U' R' D' x",
            fingertrickTip = "Alternate D and D' pushes with left ring finger.",
            topYellowMask = List(9) { true },
            sideColors = listOf(4, 3, 2, 1, 2, 3, 4, 1, 2, 3, 4, 1),
            arrows = listOf(0 to 6, 6 to 0, 2 to 8, 8 to 2)
        ),
        CubeAlgorithm(
            id = "pll_f", name = "F-Perm", category = AlgCategory.PLL, subset = "Adjacent Swap",
            notation = "R' U' F' R U R' U' R' F R2 U' R' U' R U R' U R",
            fingertrickTip = "Setup R' U' F' straight into a T-Perm.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 1, 2, 4, 2, 3, 1, 3, 4, 4, 4, 4),
            arrows = listOf(2 to 8, 8 to 2, 1 to 7, 7 to 1)
        ),
        CubeAlgorithm(
            id = "pll_ra", name = "Ra-Perm", category = AlgCategory.PLL, subset = "Adjacent Swap",
            notation = "R U' R' U' R U R D R' U' R D' R' U2 R' U'",
            fingertrickTip = "Smooth RUD flow; push D with left ring finger.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 2, 3, 4, 1, 2, 1, 3, 4, 4, 4, 2),
            arrows = listOf(0 to 2, 2 to 0, 5 to 7, 7 to 5)
        ),
        CubeAlgorithm(
            id = "pll_rb", name = "Rb-Perm", category = AlgCategory.PLL, subset = "Adjacent Swap",
            notation = "R' U2 R U2 R' F R U R' U' R' F' R2 U'",
            fingertrickTip = "Keep headlights on back; fast RFU execution.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 4, 3, 2, 2, 2, 1, 2, 4, 3, 1, 4),
            arrows = listOf(2 to 8, 8 to 2, 1 to 5, 5 to 1)
        ),
        CubeAlgorithm(
            id = "pll_v", name = "V-Perm", category = AlgCategory.PLL, subset = "Diagonal Swap",
            notation = "R' U R' U' y R' F' R2 U' R' U R' F R F",
            fingertrickTip = "Or use RUD V-Perm: R' U R' U' R D' R' D R' U D' R2 U' R2 D R2.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 1, 2, 1, 4, 1, 2, 3, 4, 4, 2),
            arrows = listOf(0 to 8, 8 to 0, 1 to 5, 5 to 1)
        ),
        CubeAlgorithm(
            id = "pll_ga", name = "Ga-Perm", category = AlgCategory.PLL, subset = "G-Perms",
            notation = "R2 U R' U R' U' R U' R2 D U' R' U R D'",
            fingertrickTip = "Hold headlights on left, 1x2 bar in front-right.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 1, 2, 4, 3, 2, 1, 4, 4, 2, 2, 2),
            arrows = listOf(0 to 2, 2 to 8, 8 to 0, 1 to 5, 5 to 7, 7 to 1)
        ),
        CubeAlgorithm(
            id = "pll_gb", name = "Gb-Perm", category = AlgCategory.PLL, subset = "G-Perms",
            notation = "R' U' R U D' R2 U R' U R U' R U' R2 D",
            fingertrickTip = "Inverse of Ga; execute U D' simultaneously.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 4, 2, 4, 1, 2, 1, 3, 4, 2, 2, 2),
            arrows = listOf(0 to 8, 8 to 2, 2 to 0, 1 to 7, 7 to 5, 5 to 1)
        ),
        CubeAlgorithm(
            id = "pll_gc", name = "Gc-Perm", category = AlgCategory.PLL, subset = "G-Perms",
            notation = "R2 U' R U' R U R' U R2 D' U R U' R' D",
            fingertrickTip = "Hold headlights on left, 1x2 bar in back-right.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 4, 2, 4, 3, 2, 1, 1, 4, 2, 2, 2),
            arrows = listOf(0 to 2, 2 to 8, 8 to 0, 1 to 7, 7 to 3, 3 to 1)
        ),
        CubeAlgorithm(
            id = "pll_gd", name = "Gd-Perm", category = AlgCategory.PLL, subset = "G-Perms",
            notation = "R U R' U' D R2 U' R U' R' U R' U R2 D'",
            fingertrickTip = "Push U' D simultaneously with left index & ring.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 2, 2, 4, 4, 2, 1, 3, 4, 2, 2, 2),
            arrows = listOf(0 to 8, 8 to 2, 2 to 0, 1 to 3, 3 to 7, 7 to 1)
        ),
        CubeAlgorithm(
            id = "pll_na", name = "Na-Perm", category = AlgCategory.PLL, subset = "Diagonal Swap",
            notation = "R U R' U R U R' F' R U R' U' R' F R2 U' R' U2 R U' R'",
            fingertrickTip = "Setup R U R' U into Jb-Perm and undo.",
            topYellowMask = List(9) { true },
            sideColors = listOf(3, 3, 1, 4, 4, 2, 1, 1, 3, 2, 2, 4),
            arrows = listOf(2 to 6, 6 to 2, 3 to 5, 5 to 3)
        ),
        CubeAlgorithm(
            id = "pll_nb", name = "Nb-Perm", category = AlgCategory.PLL, subset = "Diagonal Swap",
            notation = "R' U R U' R' F' U' F R U R' F R' F' R U' R",
            fingertrickTip = "Recognize by opposite 2x1 bars on every side.",
            topYellowMask = List(9) { true },
            sideColors = listOf(1, 3, 3, 2, 4, 4, 3, 1, 1, 4, 2, 2),
            arrows = listOf(0 to 8, 8 to 0, 3 to 5, 5 to 3)
        ),

        // ==================== OLL (Essential 2-Look & Key Cases) ====================
        CubeAlgorithm(
            id = "oll_27", name = "OLL 27 (Sune)", category = AlgCategory.OLL, subset = "OCLL",
            notation = "R U R' U R U2 R'",
            fingertrickTip = "Essential trigger; end with U2 double flick.",
            topYellowMask = listOf(false, true, false, true, true, true, true, true, false),
            sideColors = listOf(0, 1, 0, 0, 1, 1, 1, 1, 0, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "oll_26", name = "OLL 26 (Antisune)", category = AlgCategory.OLL, subset = "OCLL",
            notation = "R U2 R' U' R U' R'",
            fingertrickTip = "Inverse of Sune; start with R U2.",
            topYellowMask = listOf(false, true, true, true, true, true, false, true, false),
            sideColors = listOf(1, 1, 1, 0, 1, 1, 0, 1, 0, 0, 1, 1),
        ),
        CubeAlgorithm(
            id = "oll_21", name = "OLL 21 (H)", category = AlgCategory.OLL, subset = "OCLL",
            notation = "F (R U R' U')3 F'",
            fingertrickTip = "Double headlights front & back; triple sexy move.",
            topYellowMask = listOf(false, true, false, true, true, true, false, true, false),
            sideColors = listOf(0, 1, 0, 1, 1, 1, 0, 1, 0, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "oll_22", name = "OLL 22 (Pi)", category = AlgCategory.OLL, subset = "OCLL",
            notation = "R U2 R2 U' R2 U' R2 U2 R",
            fingertrickTip = "Keep headlights on left, outward corners on right.",
            topYellowMask = listOf(false, true, false, true, true, true, false, true, false),
            sideColors = listOf(1, 1, 0, 1, 1, 1, 0, 1, 1, 0, 1, 0),
        ),
        CubeAlgorithm(
            id = "oll_23", name = "OLL 23 (Headlights)", category = AlgCategory.OLL, subset = "OCLL",
            notation = "R2 D R' U2 R D' R' U2 R'",
            fingertrickTip = "Headlights facing front; D with left ring.",
            topYellowMask = listOf(true, true, true, true, true, true, false, true, false),
            sideColors = listOf(1, 1, 1, 1, 1, 1, 0, 1, 0, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "oll_24", name = "OLL 24 (Chameleon)", category = AlgCategory.OLL, subset = "OCLL",
            notation = "r U R' U' r' F R F'",
            fingertrickTip = "Wide r sexy move followed by sledgehammer.",
            topYellowMask = listOf(false, true, true, true, true, true, false, true, true),
            sideColors = listOf(0, 1, 1, 1, 1, 1, 1, 1, 0, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "oll_25", name = "OLL 25 (Bowtie)", category = AlgCategory.OLL, subset = "OCLL",
            notation = "F' r U R' U' r' F R",
            fingertrickTip = "Start with left index push or right thumb F'.",
            topYellowMask = listOf(true, true, false, true, true, true, false, true, true),
            sideColors = listOf(1, 1, 0, 1, 1, 1, 0, 1, 1, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "oll_45", name = "OLL 45 (T-Shape)", category = AlgCategory.OLL, subset = "T-Shapes",
            notation = "F R U R' U' F'",
            fingertrickTip = "The fundamental 6-move OLL.",
            topYellowMask = listOf(false, false, true, true, true, true, false, false, true),
            sideColors = listOf(1, 0, 1, 1, 1, 1, 1, 0, 1, 0, 1, 0),
        ),
        CubeAlgorithm(
            id = "oll_33", name = "OLL 33 (Key)", category = AlgCategory.OLL, subset = "T-Shapes",
            notation = "R U R' U' R' F R F'",
            fingertrickTip = "Sexy move + sledgehammer; zero regrips.",
            topYellowMask = listOf(false, false, true, true, true, true, false, false, true),
            sideColors = listOf(0, 0, 1, 1, 1, 1, 0, 0, 1, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "oll_44", name = "OLL 44 (P-Shape)", category = AlgCategory.OLL, subset = "P-Shapes",
            notation = "f R U R' U' f'",
            fingertrickTip = "Wide F sexy move; super fast.",
            topYellowMask = listOf(true, true, false, true, true, false, true, false, false),
            sideColors = listOf(1, 1, 1, 1, 0, 1, 1, 0, 0, 1, 1, 1),
        ),

        // ==================== F2L (Essential Inserts & Cases) ====================
        CubeAlgorithm(
            id = "f2l_1", name = "F2L 1 (Basic Insert)", category = AlgCategory.F2L, subset = "Basic",
            notation = "U R U' R'",
            fingertrickTip = "Standard right-slot insertion; practice lefty U' L' U L too.",
            topYellowMask = listOf(false, false, false, false, true, false, false, false, true),
            sideColors = listOf(1, 1, 1, 2, 1, 1, 1, 1, 2, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "f2l_4", name = "F2L 4 (Corner White Up)", category = AlgCategory.F2L, subset = "White Up",
            notation = "R U2 R' U' R U R'",
            fingertrickTip = "Pair corner with edge using U2, then standard insert.",
            topYellowMask = listOf(false, false, false, false, true, true, false, false, false),
            sideColors = listOf(1, 1, 1, 1, 1, 2, 1, 1, 1, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "f2l_38", name = "F2L 38 (Slotted Misoriented)", category = AlgCategory.F2L, subset = "In-Slot",
            notation = "R U' R' U' R U R' U2 R U' R'",
            fingertrickTip = "Or sledgehammer setup into back-slot.",
            topYellowMask = listOf(false, false, false, false, true, false, false, false, false),
            sideColors = listOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1),
        ),
        CubeAlgorithm(
            id = "f2l_41", name = "F2L 41 (Flipped Both)", category = AlgCategory.F2L, subset = "In-Slot",
            notation = "R U' R' r U' r' U2 r U r'",
            fingertrickTip = "Wide r triggers keep rotationless efficiency.",
            topYellowMask = listOf(false, false, false, false, true, false, false, false, false),
            sideColors = listOf(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1),
        ),
    )
}
