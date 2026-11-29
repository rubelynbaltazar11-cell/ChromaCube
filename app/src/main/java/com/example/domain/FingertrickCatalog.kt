package com.example.domain

enum class HandPreference(val label: String, val subtitle: String) {
    RIGHT_HAND("Right-Hand", "Standard OH/2H right-dominant triggers"),
    LEFT_HAND("Left-Hand Mirror", "Mirrored left-dominant grip & triggers"),
    ONE_HANDED("One-Handed (OH)", "Left-hand table-supported / pinky R & U flicks"),
}

data class FingertrickMoveStep(
    val move: String,
    val rightHandFinger: String,
    val leftHandFinger: String,
    val oneHandedFinger: String,
) {
    fun fingerFor(pref: HandPreference): String = when (pref) {
        HandPreference.RIGHT_HAND -> rightHandFinger
        HandPreference.LEFT_HAND -> leftHandFinger
        HandPreference.ONE_HANDED -> oneHandedFinger
    }
}

data class FingertrickLesson(
    val id: String,
    val title: String,
    val level: String,
    val summary: String,
    val gripSetup: String,
    val drillNotation: String,
    val drillSteps: List<FingertrickMoveStep>,
    val proTip: String,
)

data class RecognitionStep(
    val heading: String,
    val rule: String,
    val example: String,
)

data class RecognitionGuideSection(
    val category: AlgCategory,
    val title: String,
    val overview: String,
    val steps: List<RecognitionStep>,
)

object FingertrickCatalog {
    val lessons: List<FingertrickLesson> = listOf(
        FingertrickLesson(
            id = "ft_home_grip",
            title = "Home Grip & Neutral Thumb Position",
            level = "Foundation",
            summary = "Anchor both hands so every trigger starts with zero regrips.",
            gripSetup = "Thumbs rest on the F face (UFL / DFR edges depending on trigger), middle & ring fingers support Back, index fingers hover over UBL and UBR.",
            drillNotation = "R U R' U'",
            drillSteps = listOf(
                FingertrickMoveStep("R", "Right wrist up", "Right wrist up (support)", "Right/Left pinky pull up"),
                FingertrickMoveStep("U", "Right index flick", "Left index push (UFL)", "Left index pull UBR -> UBL"),
                FingertrickMoveStep("R'", "Right wrist down", "Right wrist down", "Left ring/pinky push down"),
                FingertrickMoveStep("U'", "Left index flick", "Right index push", "Left index push UBL -> UBR"),
            ),
            proTip = "Never move your thumb off the front unless preparing for an F or R2 move — regrips cost ~0.18s each.",
        ),
        FingertrickLesson(
            id = "ft_u2_d2_double",
            title = "U2 & D2 Double-Flicks",
            level = "Essential Speed",
            summary = "Turn 180° layers in one fluid index-middle snap instead of two separate pushes.",
            gripSetup = "Keep index + middle fingers poised back-to-back on UBR/UBL (or DBR/DBL for D2).",
            drillNotation = "R U2 R' U2",
            drillSteps = listOf(
                FingertrickMoveStep("R", "Right wrist forward/up", "Left support steady", "Table-rest pinky R"),
                FingertrickMoveStep("U2", "Right index + middle double-flick", "Left index + middle double-flick", "Index double-pull or wrist U2"),
                FingertrickMoveStep("R'", "Right wrist down", "Left support steady", "Pinky/ring R'"),
                FingertrickMoveStep("U2", "Left or Right index + middle snap", "Right index + middle snap", "Left index double-flick"),
            ),
            proTip = "Practice until both clicks sound like a single tight 'ta-da' rhythm rather than two separate turns.",
        ),
        FingertrickLesson(
            id = "ft_sledge_hedge",
            title = "Sledgehammer & Hedgeslammer",
            level = "Core F2L / OLL",
            summary = "Flip edges and pair F2L pieces without rotating the cube.",
            gripSetup = "Start with right thumb on DFR or F; use left index for F' pull or right thumb push.",
            drillNotation = "R' F R F'",
            drillSteps = listOf(
                FingertrickMoveStep("R'", "Right wrist down (start slightly up)", "Left steady anchor", "Pinky push R'"),
                FingertrickMoveStep("F", "Right index pull down OR right thumb up", "Left thumb push up", "Index pull URF -> DRF"),
                FingertrickMoveStep("R", "Right wrist up", "Left steady anchor", "Pinky pull R"),
                FingertrickMoveStep("F'", "Right thumb push up OR left index flick", "Left index pull down", "Thumb push F'"),
            ),
            proTip = "Using your right thumb on F' eliminates the regrip on F and makes OLL/F2L edge control effortless.",
        ),
        FingertrickLesson(
            id = "ft_m_slice",
            title = "M-Slice & M2 Ring-Finger Flicks",
            level = "Intermediate PLL / OLL",
            summary = "Master H-Perm, Z-Perm, U-Perm, and Dot OLLs using ring + middle alternating pulls.",
            gripSetup = "Hold L and R layers firmly with thumbs on F and index/middle on U/B; leave ring fingers free on DB.",
            drillNotation = "M2 U M2 U2 M2 U M2",
            drillSteps = listOf(
                FingertrickMoveStep("M2", "Left ring + middle double-flick on DB", "Right ring + middle double-flick", "Table-push M2"),
                FingertrickMoveStep("U", "Right index pull UBR -> UBL", "Left index push", "Left index flick"),
                FingertrickMoveStep("M2", "Left ring + middle double-flick on DB", "Right ring + middle double-flick", "Table-push M2"),
                FingertrickMoveStep("U2", "Right index + middle double-flick", "Left index + middle double-flick", "Double U flick"),
            ),
            proTip = "M' pushes up from DB with your ring finger; M pushes down from UB with your index or ring finger.",
        ),
        FingertrickLesson(
            id = "ft_4slot_f2l",
            title = "4-Slot F2L Grip Switching (FR / FL / BR / BL)",
            level = "Advanced Lookahead",
            summary = "Insert into all 4 slots rotationlessly using back-slot R'/L triggers.",
            gripSetup = "Keep white cross on bottom. Use right wrist for FR & BR, left wrist for FL & BL.",
            drillNotation = "R' U' R U' L U L'",
            drillSteps = listOf(
                FingertrickMoveStep("R' U' R", "Back-Right (BR) slot insert: wrist down, left index U', wrist up", "Mirrored back-left L U L'", "Pinky R' + index U'"),
                FingertrickMoveStep("U'", "Left index flick sets FL/BL pair", "Right index flick", "Index flick"),
                FingertrickMoveStep("L U L'", "Back-Left (BL) slot insert with left wrist", "Mirrored back-right R' U' R", "Thumb/ring L insert"),
            ),
            proTip = "Filling Back-Left and Back-Right first frees your line of sight so the front two slots stay 100% visible.",
        ),
        FingertrickLesson(
            id = "ft_wide_push_u",
            title = "Pinch F' & Index-Push U/U'",
            level = "Pro Efficiency",
            summary = "Unlock regripless wide-r OLLs and Front-slot F2L with left-index pinch and push U moves.",
            gripSetup = "Keep right thumb anchored on front-right; push U' from UFL with left index nail or pinch F' with left index.",
            drillNotation = "r U R' U' r' F R F'",
            drillSteps = listOf(
                FingertrickMoveStep("r", "Right wrist turns R + M together", "Left hand anchors L", "Two-layer pinky pull"),
                FingertrickMoveStep("U", "Right index flick (or push from UFL)", "Left index flick", "Left index flick"),
                FingertrickMoveStep("R' U'", "Right wrist R', left index flick U'", "Mirrored L U", "Pinky R' + index push"),
                FingertrickMoveStep("r' F R F'", "Wide r' down, right index F, R up, right thumb F'", "Mirrored l F' L' F", "Table-assisted F'"),
            ),
            proTip = "Practice pushing U' with your right index (from UFL) and pushing U with your left index (from UFR) so neither hand has to let go.",
        ),
    )

    val recognitionGuide: List<RecognitionGuideSection> = listOf(
        RecognitionGuideSection(
            category = AlgCategory.F2L,
            title = "How to Recognize Any F2L Case (In 0.3s)",
            overview = "Ignore the rest of the cube! Read just 3 signals for the corner-edge pair targeting your chosen slot (FR, FL, BR, or BL):",
            steps = listOf(
                RecognitionStep(
                    "1. Check Where White Faces on the Corner",
                    "White Up = pair rotates 180° (F2L 17–24). White Front or Right/Left side = fast 2-gen/sledge setup (F2L 1–16). Corner in slot = check twist direction.",
                    "Example: White facing Right on UFR + edge at UL with matching Front color = F2L 1 (U R U' R').",
                ),
                RecognitionStep(
                    "2. Compare the Two Top Sticker Colors",
                    "Look ONLY at the top (U) stickers of your corner and edge. Same top color means you can pair them by hiding the corner and doing U/U2. Opposite top colors mean one hides while the other sets up adjacent.",
                    "Example: Both top stickers Red while White faces Front -> separated same-top (F2L 7: U' R U2 R' U2 R U' R').",
                ),
                RecognitionStep(
                    "3. Spot Connected vs. Separated & Target Slot",
                    "Check if the corner & edge are touching in U, separated in U, or stuck in the slot. Then apply the slot transform: FR (R/U), FL (L/U mirror), BR (R'/U back-slot), or BL (L'/U back-slot).",
                    "Example: F2L 1 in FR is U R U' R', in FL is U' L' U L, in BR is U' R' U R, and in BL is U L U' L'.",
                ),
            ),
        ),
        RecognitionGuideSection(
            category = AlgCategory.OLL,
            title = "How to Recognize All 57 OLL Cases Fast",
            overview = "Never count all 21 stickers. Scan the Yellow shape on top first, then read 1–2 yellow side bars/headlights:",
            steps = listOf(
                RecognitionStep(
                    "1. Identify the Top Edge Orientation (EO) Family",
                    "All 4 Yellow edges = Cross/OCLL (7 cases: Sune, Antisune, H, Pi, U, T, L). 2 opposite edges = Line/T/P/W/Awkward. 2 adjacent edges = L-Shape/Fish/Knight/Square/Lightning. 0 edges = Dot (OLL 1–4, 17–20).",
                    "Example: Cross on top + 2 headlights on back + 1 facing left/right? Immediately narrow to T, U, or Pi.",
                ),
                RecognitionStep(
                    "2. Anchor the Shape & Check Headlights / Bars",
                    "Hold the top shape in its canonical orientation (e.g., T-bar vertical on left, L-shape in top-left, Square in front-left) and look at the Front & Right side strips for Yellow 'headlights' (2 matching corners) or 2x1 bars.",
                    "Example: T-shape on top + headlights on Back/Front = OLL 45 (F R U R' U' F'); no headlights (side stickers out) = OLL 33.",
                ),
                RecognitionStep(
                    "3. Confirm Corner Twist Direction (OCLLs)",
                    "For 3-corner cases (Sune vs Antisune) or 2-corner cases (T vs U vs L), look at a single Front-Left or Front-Right corner sticker: Yellow on Front vs Yellow on Side uniquely picks the case.",
                    "Example: Fish-top (1 solved corner at UFL) with Yellow facing Front at UFR = Sune (R U R' U R U2 R').",
                ),
            ),
        ),
        RecognitionGuideSection(
            category = AlgCategory.PLL,
            title = "How to Recognize All 21 PLL Cases (2-Sided)",
            overview = "Use 2-sided recognition: inspect ONLY the Front and Right U-layer strips without doing U moves or cube rotations:",
            steps = listOf(
                RecognitionStep(
                    "1. Scan for Headlights & Solved 1x3 Bars",
                    "Headlights = two corners on the same face share a color. 1x3 solid bar = solved side (Ua, Ub, Ja, Jb, F, Ra, Rb, T). 4x headlights = Edge-only EPLLs (Ua, Ub, H, Z).",
                    "Example: Solid bar on Left + headlights elsewhere -> T, Ja, Jb, Ra, Rb, or F depending on the 2x1 block position.",
                ),
                RecognitionStep(
                    "2. Check 2x1 Blocks & Opposite Colors",
                    "Count 2x1 blocks (one corner + middle edge matching): Ja/Jb have a 2x1 block next to the 1x3 bar; T-Perm has two 2x1 blocks on opposite sides; Y-Perm has two 2x1 blocks meeting at a corner with no headlights.",
                    "Example: Two 2x1 blocks adjacent at UFR with NO headlights anywhere = Y-Perm.",
                ),
                RecognitionStep(
                    "3. Distinguish Mirrors (Ua/Ub, Ga-Gd, Ra/Rb, Na/Nb)",
                    "Once you know the family (e.g., G-Perm = 1 set of headlights + one 2x1 block), check whether the 2x1 block sits adjacent to the headlights or opposite them, and whether it touches the Front or Right side.",
                    "Example: G-Perm with headlights on Left: 2x1 block on Front = Ga, 2x1 block on Back = Gc.",
                ),
            ),
        ),
    )
}
