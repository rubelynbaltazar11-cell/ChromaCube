package com.example.ui.components

fun phaseLabelsForCount(count: Int): List<String> = when (count) {
    2 -> listOf("F2L", "LL")
    3 -> listOf("Cross", "F2L", "LL")
    4 -> listOf("Cross", "F2L", "OLL", "PLL")
    else -> (1..count.coerceAtLeast(1)).map { "Phase $it" }
}

fun shortPhaseLabelsForCount(count: Int): List<String> = when (count) {
    2 -> listOf("F2L", "LL")
    3 -> listOf("Cross", "F2L", "LL")
    4 -> listOf("Cross", "F2L", "OLL", "PLL")
    else -> (1..count.coerceAtLeast(1)).map { "P$it" }
}
