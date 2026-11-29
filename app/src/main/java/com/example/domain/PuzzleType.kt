package com.example.domain

enum class PuzzleType(
    val displayName: String,
    val shortName: String,
    val gridSize: Int,
    val scrambleLength: Int,
    val supportsNet: Boolean = true,
) {
    CUBE_3X3("3x3x3 Cube", "3x3", 3, 20),
    CUBE_2X2("2x2x2 Cube", "2x2", 2, 9),
    CUBE_4X4("4x4x4 Cube", "4x4", 4, 40),
    CUBE_5X5("5x5x5 Cube", "5x5", 5, 60),
    CUBE_6X6("6x6x6 Cube", "6x6", 6, 80),
    CUBE_7X7("7x7x7 Cube", "7x7", 7, 100),
    CUBE_3X3_OH("3x3 One-Handed", "3x3 OH", 3, 20),
    CUBE_3X3_BLD("3x3 Blindfolded", "3x3 BLD", 3, 20),
    MEGAMINX("Megaminx", "Mega", 3, 70, supportsNet = false),
    PYRAMINX("Pyraminx", "Pyra", 3, 10, supportsNet = false),
    SKEWB("Skewb", "Skewb", 2, 9, supportsNet = false),
    SQUARE_1("Square-1", "Sq-1", 2, 12, supportsNet = false),
    CLOCK("Clock", "Clock", 3, 14, supportsNet = false);

    companion object {
        fun fromName(name: String): PuzzleType =
            entries.firstOrNull { it.name == name } ?: CUBE_3X3
    }
}
