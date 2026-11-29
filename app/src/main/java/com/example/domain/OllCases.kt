package com.example.domain

internal object OllCases {
    private fun oll(
        number: Int,
        label: String,
        subset: String,
        notation: String,
        fingertrickTip: String,
        recognitionCue: String,
    ): CubeAlgorithm {
        val (topMask, sideRing) = AlgVisualComputer.computeOll(notation)
        return CubeAlgorithm(
            id = "oll_$number",
            name = "OLL $number ($label)",
            category = AlgCategory.OLL,
            subset = subset,
            notation = notation,
            fingertrickTip = fingertrickTip,
            recognitionCue = recognitionCue,
            topYellowMask = topMask,
            sideColors = sideRing,
        )
    }

    val all: List<CubeAlgorithm> = listOf(
        // ==================== Dot Cases (8) ====================
        oll(
            1, "Runway", "Dot",
            "R U2 R2 F R F' U2 R' F R F'",
            "Pinch the first F with right index and finish with a crisp sledgehammer.",
            "Dot (no top edges oriented) with 2 yellow headlights on Left AND 2 yellow headlights on Right.",
        ),
        oll(
            2, "Zamboni", "Dot",
            "F R U R' U' F' f R U R' U' f'",
            "Execute F-sexy-F' directly into wide f-sexy-f' with zero cube rotation.",
            "Dot with yellow headlights on Left, and two yellow corner stickers pointing Front and Back on the Right.",
        ),
        oll(
            3, "Anti-Mouse", "Dot",
            "f R U R' U' f' U' F R U R' U' F'",
            "Chain wide f-sexy-f' into U' then F-sexy-F' smoothly.",
            "Dot with one yellow corner on top (Back-Right) and 3-color cycle of side yellow corners (Front-Left points Front).",
        ),
        oll(
            4, "Mouse", "Dot",
            "f R U R' U' f' U F R U R' U' F'",
            "Mirror flow of OLL 3 with a U push before F-sexy-F'.",
            "Dot with one yellow corner on top (Front-Right) and side corners spiraling clockwise.",
        ),
        oll(
            17, "Slash", "Dot",
            "R U R' U R' F R F' U2 R' F R F'",
            "Start with R U R' U into double sledgehammer separated by U2.",
            "Dot with TWO diagonal yellow corners on top (Front-Left & Back-Right) and side yellow corners at Front-Right and Back-Left.",
        ),
        oll(
            18, "Crown", "Dot",
            "r U R' U R U2 r2 U' R U' R' U2 r",
            "Wide Sune straight into wide r2 back-Antisune.",
            "Dot with 2 adjacent corners oriented in Back (Back-Left & Back-Right) and yellow headlights facing Front.",
        ),
        oll(
            19, "Bunny", "Dot",
            "r' U2 R U R' U r2 U2 R' U' R U' r'",
            "Start with wide r' U2 setup, then flow through R/U triggers.",
            "Dot with 2 adjacent corners oriented in Back and yellow corners facing Left and Right (no headlights on Front).",
        ),
        oll(
            20, "X-Checkers", "Dot",
            "r U R' U' M2 U R U' R' U' M'",
            "Double-flick M2 with left ring+pinky and finish with an M' push.",
            "Dot with ALL FOUR corners oriented on top (X/checkerboard corners) and 4 unoriented edges.",
        ),

        // ==================== OCLL / Cross Cases (7) ====================
        oll(
            21, "H / Double Sune", "OCLL",
            "R U2 R' U' R U R' U' R U' R'",
            "Pure 2-gen R-U flow; use right index-middle U2 double flick.",
            "Yellow Cross on top with yellow headlights on BOTH Front and Back (hold headlights Front/Back).",
        ),
        oll(
            22, "Pi / Bruno", "OCLL",
            "R U2 R2 U' R2 U' R2 U2 R",
            "Keep wrist anchored; chain U2 double flicks cleanly.",
            "Yellow Cross on top with headlights on Left and outward-facing yellow corners on Front-Right and Back-Right.",
        ),
        oll(
            23, "Headlights", "OCLL",
            "R2 D R' U2 R D' R' U2 R'",
            "Push D with left ring finger and pull D' with left ring.",
            "Yellow Cross + Back row solved (6 yellow stickers) with yellow headlights facing Front.",
        ),
        oll(
            24, "Chameleon", "OCLL",
            "r U R' U' r' F R F'",
            "Wide r sexy move followed immediately by sledgehammer.",
            "Yellow Cross + 2 adjacent corners on Right (6 yellow stickers); remaining two corners face Front and Back on the Left.",
        ),
        oll(
            25, "Bowtie", "OCLL",
            "F' r U R' U' r' F R",
            "Start with left-index push or right-thumb F'.",
            "Yellow Cross + 2 diagonal corners oriented (Front-Right & Back-Left); remaining corners point Left and Front.",
        ),
        oll(
            26, "Antisune", "OCLL",
            "R U2 R' U' R U' R'",
            "Fastest OCLL inverse; double-flick U2 right after R.",
            "Yellow Cross + 1 oriented corner (Back-Right); the Front-Right corner has yellow facing Right.",
        ),
        oll(
            27, "Sune", "OCLL",
            "R U R' U R U2 R'",
            "Essential trigger; end with a snappy U2 double flick.",
            "Yellow Cross + 1 oriented corner (Front-Left); the Front-Right corner has yellow facing Front.",
        ),

        // ==================== Square Cases (2) ====================
        oll(
            5, "Right Back Square", "Square",
            "r' U2 R U R' U r",
            "Wide r' opening directly into back-slot Antisune.",
            "2x2 yellow square in Front-Right with a 1x2 yellow bar on the Left side.",
        ),
        oll(
            6, "Right Front Square", "Square",
            "r U2 R' U' R U' r'",
            "Wide r opening directly into standard Antisune.",
            "2x2 yellow square in Back-Right with a 1x2 yellow bar on the Left side.",
        ),

        // ==================== Small Lightning Bolts (4) ====================
        oll(
            7, "Wide Sune", "Small Lightning",
            "r U R' U R U2 r'",
            "Exact same fingertricks as Sune with wide r and r'.",
            "Small lightning bolt (Front-Left oriented) + 1x2 yellow bar on Front-Right & Right.",
        ),
        oll(
            8, "Left Wide Sune", "Small Lightning",
            "r' U' R U' R' U2 r",
            "Start with wide r' and push U' with left index.",
            "Mirrored small lightning bolt (Back-Left oriented) + yellow headlights/bar in Front.",
        ),
        oll(
            11, "Downstairs", "Small Lightning",
            "r U R' U R' F R F' R U2 r'",
            "Flow r U R' U straight into sledgehammer and R U2 r'.",
            "Small lightning bolt pointing Front-Right with no bars on Front—yellow stickers sit on Back-Left and Front-Left.",
        ),
        oll(
            12, "Upstairs", "Small Lightning",
            "M' R' U' R U' R' U2 R U' R r'",
            "Push M' with left ring while gripping R' for a fast transition.",
            "Mirrored small lightning bolt pointing Back-Right without a Front bar.",
        ),

        // ==================== Big Lightning Bolts (2) ====================
        oll(
            39, "Big Lightning Left", "Big Lightning",
            "L F' L' U' L U F U' L'",
            "Or RUD from back: R U R' F' U' F U R U2 R'.",
            "Zig-zag big lightning bolt across top with a yellow bar on Front-Right and Back-Left.",
        ),
        oll(
            40, "Big Lightning Right", "Big Lightning",
            "R' F R U R' U' F' U R",
            "Start with R' F R trigger, then U' F' U R cleanly.",
            "Mirrored zig-zag big lightning bolt with a yellow sticker in Front-Left and Back-Right.",
        ),

        // ==================== Fish Cases (4) ====================
        oll(
            9, "Kite", "Fish",
            "R U R' U' R' F R2 U R' U' F'",
            "Sexy move into R' F R2 trigger—zero regrips.",
            "Fish shape pointing Front-Left with a yellow bar on the Back-Right side.",
        ),
        oll(
            10, "Anti-Kite", "Fish",
            "R U R' U R' F R F' R U2 R'",
            "R U R' U followed by sledgehammer and R U2 R'.",
            "Fish shape pointing Back-Left with yellow stickers on Front and Right faces.",
        ),
        oll(
            35, "Fish Salad", "Fish",
            "R U2 R2 F R F' R U2 R'",
            "Pinch F with right index after R2 and finish with R U2 R'.",
            "Fish shape pointing Front-Left with 2 yellow corners facing away (Back-Right and Front-Right).",
        ),
        oll(
            37, "Mounted Fish", "Fish",
            "F R' F' R U R U' R'",
            "Hedgeslammer straight into inverse sexy move.",
            "Fish shape pointing Back-Right with a matching yellow bar on Front-Left.",
        ),

        // ==================== Knight Move Cases (4) ====================
        oll(
            13, "Gun / Knight 1", "Knight",
            "F U R U' R2 F' R U R U' R'",
            "Pull F' with right thumb/left index after R2.",
            "Knight L-shape with a full 1x3 yellow bar on Front.",
        ),
        oll(
            14, "Anti-Gun / Knight 2", "Knight",
            "R' F R U R' F' R F U' F'",
            "Right-hand F triggers into final F U' F' finish.",
            "Mirrored Knight L-shape with a full 1x3 yellow bar on Front.",
        ),
        oll(
            15, "Squeegee", "Knight",
            "r' U' r R' U' R U r' U r",
            "Wide r' opening keeps right thumb anchored on Front.",
            "Knight shape with NO 1x3 bar—only a single yellow corner on Front-Right and Back-Left.",
        ),
        oll(
            16, "Anti-Squeegee", "Knight",
            "r U r' R U R' U' r U' r'",
            "Wide r + sexy move + wide r'—one of the fastest Knights.",
            "Mirrored Knight shape with no 1x3 bar; yellow headlights on Back-Left and Front.",
        ),

        // ==================== Awkward Shapes (4) ====================
        oll(
            29, "Awkward 1", "Awkward",
            "R U R' U' R U' R' F' U' F R U R'",
            "Combine sexy move + R U' R' + F' U' F + R U R'.",
            "Awkward Y-like cluster pointing Front-Left with yellow headlights on the Back.",
        ),
        oll(
            30, "Awkward 2", "Awkward",
            "F R' F R2 U' R' U' R U R' F2",
            "Start with F R' F and end with a clean F2 double flick.",
            "Mirrored Awkward cluster with yellow headlights on the Left.",
        ),
        oll(
            41, "Awkward 3 (Sune + F)", "Awkward",
            "R U R' U R U2 R' F R U R' U' F'",
            "Literally Sune followed immediately by F-sexy-F'.",
            "Awkward shape with a 2-sticker diagonal + yellow headlights on Back.",
        ),
        oll(
            42, "Awkward 4 (Antisune + F)", "Awkward",
            "R' U' R U' R' U2 R F R U R' U' F'",
            "Back-Sune directly into F-sexy-F'.",
            "Mirrored Awkward shape with yellow headlights on Front.",
        ),

        // ==================== T-Shapes (2) ====================
        oll(
            33, "T-Key", "T-Shape",
            "R U R' U' R' F R F'",
            "Sexy move + sledgehammer; completely regripless.",
            "T-shape pointing Right with TWO yellow bars on Front and Back (no headlights on Left).",
        ),
        oll(
            45, "T-Suit", "T-Shape",
            "F R U R' U' F'",
            "Fundamental 6-move OLL trigger.",
            "T-shape pointing Right with yellow HEADLIGHTS on the Left side.",
        ),

        // ==================== P-Shapes (4) ====================
        oll(
            31, "Couch", "P-Shape",
            "R' U' F U R U' R' F' R",
            "Keep right thumb on F; pull F' smoothly before final R.",
            "P-shape facing Right with a vertical 1x3 bar on Left and NO 1x3 yellow side bar.",
        ),
        oll(
            32, "Anti-Couch", "P-Shape",
            "S R U R' U' R' F R f'",
            "Push S with right index then execute sexy + sledgehammer.",
            "Mirrored P-shape facing Left with no 1x3 yellow side bar on Right.",
        ),
        oll(
            43, "Anti-P", "P-Shape",
            "R' U' F' U F R",
            "Compact 6-move RUFR algorithm; push F' with left index.",
            "P-shape with a full 1x3 yellow side bar on the Right face.",
        ),
        oll(
            44, "P-Shape", "P-Shape",
            "f R U R' U' f'",
            "Wide F sexy move; fast and regripless.",
            "P-shape with a full 1x3 yellow side bar on the Left face.",
        ),

        // ==================== C-Shapes (2) ====================
        oll(
            34, "City / C-T", "C-Shape",
            "R U R2 U' R' F R U R U' F'",
            "Flow through R U R2 U' R' F without rotating.",
            "C-shape (5 top stickers) with NO headlights—yellow edges split Front and Back.",
        ),
        oll(
            46, "Seein' Headlights", "C-Shape",
            "R' U' R' F R F' U R",
            "R' U' into sledgehammer + U R.",
            "C-shape with yellow HEADLIGHTS on the Left side.",
        ),

        // ==================== W-Shapes (2) ====================
        oll(
            36, "Wario", "W-Shape",
            "L' U' L U' L' U L U L F' L' F",
            "Lefty variation; or R' U' R U' R' U R U R y R' F' R.",
            "W-shape stair-stepping from Back-Left to Front-Right with a yellow corner on Front-Left.",
        ),
        oll(
            38, "Mario", "W-Shape",
            "R U R' U R U' R' U' R' F R F'",
            "Sune start interrupted into sledgehammer.",
            "W-shape stair-stepping from Back-Right to Front-Left with a yellow corner on Front-Right.",
        ),

        // ==================== Small L-Shapes (6) ====================
        oll(
            47, "Anti-Breakneck", "L-Shape",
            "R' U' R' F R F' R' F R F' U R",
            "Double sledgehammer wrapped in R' U' ... U R.",
            "Small L in Back-Right with yellow headlights on Left AND a yellow bar on Back.",
        ),
        oll(
            48, "Breakneck", "L-Shape",
            "F R U R' U' R U R' U' F'",
            "F + double sexy move + F'.",
            "Small L in Back-Left with yellow headlights on Front AND Back on the Right.",
        ),
        oll(
            49, "Right Back Squeaky", "L-Shape",
            "r U' r2 U r2 U r2 U' r",
            "All wide r and U flicks; super rhythmic.",
            "Small L in Back-Right with a 1x2 yellow bar in Front and Left headlights.",
        ),
        oll(
            50, "Right Front Squeaky", "L-Shape",
            "r' U r2 U' r2 U' r2 U r'",
            "Mirror of OLL 49 starting with wide r'.",
            "Small L in Front-Right with yellow headlights on Left and 1x2 bar on Back.",
        ),
        oll(
            53, "Frying Pan", "L-Shape",
            "r' U' R U' R' U R U' R' U2 r",
            "Double wide-r Antisune flow.",
            "Small L in Back-Right with 3 yellow stickers on Front (full 1x3 bar on Front).",
        ),
        oll(
            54, "Anti-Frying Pan", "L-Shape",
            "r U R' U R U' R' U R U2 r'",
            "Wide r double-Sune; keep right thumb steady.",
            "Small L in Front-Right with a full 1x3 yellow bar on Back.",
        ),

        // ==================== Line / I-Shapes (4) ====================
        oll(
            51, "Bottlecap", "Line",
            "f R U R' U' R U R' U' f'",
            "Wide f + double sexy move + f'.",
            "Horizontal yellow Line on top with yellow headlights on Left and split corners on Right.",
        ),
        oll(
            52, "Rice Cooker", "Line",
            "R' F' U' F U' R U R' U R",
            "Push F' with left index, then flow through R U R' U R.",
            "Vertical yellow Line on top with a full 1x3 yellow bar on the Left.",
        ),
        oll(
            55, "Highway", "Line",
            "R' F R U R U' R2 F' R2 U' R' U R U R'",
            "Or y R U2 R2 U' R U' R' U2 F R F'.",
            "Vertical yellow Line on top with headlights on BOTH Left and Right.",
        ),
        oll(
            56, "Streetlights", "Line",
            "r U r' U R U' R' U R U' R' r U' r'",
            "Wide r U r' wrapping a double sexy move.",
            "Horizontal yellow Line on top with split yellow bars on Front and Back (no headlights).",
        ),

        // ==================== All Corners Oriented / EOLL (2) ====================
        oll(
            28, "Stealth", "All Corners",
            "r U R' U' M U R U' R'",
            "Execute r U R' U' then push M up before R U' R'.",
            "All 4 corners oriented + 2 adjacent edges oriented (forming an arrow pointing Front-Left).",
        ),
        oll(
            57, "H-EOLL", "All Corners",
            "R U R' U' M' U R U' r'",
            "Sexy move + M' push + U R U' r'.",
            "All 4 corners oriented + 2 opposite edges oriented (H-line across top).",
        ),
    )
}
