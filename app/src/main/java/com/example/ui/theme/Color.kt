package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Obsidian Cyber-Studio Dark Palette
val ObsidianBg = Color(0xFF090B12)
val ObsidianSurface = Color(0xFF101422)
val ObsidianSurfaceVariant = Color(0xFF171D30)
val ObsidianCard = Color(0xFF1A2238)
val ObsidianBorder = Color(0xFF283352)
val ObsidianOnBg = Color(0xFFF3F6FF)
val ObsidianOnSurfaceMuted = Color(0xFF9AA7C7)

// Crisp Light Studio Palette
val StudioBg = Color(0xFFF5F7FC)
val StudioSurface = Color(0xFFFFFFFF)
val StudioSurfaceVariant = Color(0xFFEAF0FB)
val StudioBorder = Color(0xFFD0DAEE)
val StudioOnBg = Color(0xFF0E1322)
val StudioOnSurfaceMuted = Color(0xFF53607E)

// Semantic Accents
val NeonCyan = Color(0xFF00F0FF)
val NeonMagenta = Color(0xFFFF2EE6)
val NeonLime = Color(0xFF4BFF7A)
val NeonAmber = Color(0xFFFFC13B)
val NeonRed = Color(0xFFFF4D6D)
val NeonViolet = Color(0xFF9B6BFF)

// Standard WCA Sticker Colors
val CubeWhite = Color(0xFFF7F9FC)
val CubeYellow = Color(0xFFFFD500)
val CubeGreen = Color(0xFF00C853)
val CubeBlue = Color(0xFF1565FF)
val CubeRed = Color(0xFFFF1744)
val CubeOrange = Color(0xFFFF6D00)
val CubeFrame = Color(0xFF0B0E17)

enum class RgbPreset(
    val displayName: String,
    val colors: List<Color>,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val lightPrimary: Color,
    val lightSecondary: Color,
) {
    SPECTRUM(
        displayName = "Spectrum Wave",
        colors = listOf(
            Color(0xFFFF3B7F),
            Color(0xFFFFB830),
            Color(0xFF4BFF7A),
            Color(0xFF00F0FF),
            Color(0xFF8C52FF),
            Color(0xFFFF3B7F),
        ),
        primaryAccent = Color(0xFF00F0FF),
        secondaryAccent = Color(0xFFFF3B7F),
        lightPrimary = Color(0xFF006D7E),
        lightSecondary = Color(0xFFC2185B),
    ),
    NEON_PULSE(
        displayName = "Neon Pulse",
        colors = listOf(
            Color(0xFF00F0FF),
            Color(0xFF7B5CFF),
            Color(0xFFFF2EE6),
            Color(0xFF00F0FF),
        ),
        primaryAccent = Color(0xFF00F0FF),
        secondaryAccent = Color(0xFFFF2EE6),
        lightPrimary = Color(0xFF006D7E),
        lightSecondary = Color(0xFFB0008E),
    ),
    CUBEPULSE_FIRE(
        displayName = "Solar Ember",
        colors = listOf(
            Color(0xFFFFD500),
            Color(0xFFFF6D00),
            Color(0xFFFF1F6D),
            Color(0xFFFFD500),
        ),
        primaryAccent = Color(0xFFFF8A00),
        secondaryAccent = Color(0xFFFF1F6D),
        lightPrimary = Color(0xFFC75B00),
        lightSecondary = Color(0xFFC2185B),
    ),
    AURORA(
        displayName = "Aurora Drift",
        colors = listOf(
            Color(0xFF39FF88),
            Color(0xFF00E5FF),
            Color(0xFF6366F1),
            Color(0xFF39FF88),
        ),
        primaryAccent = Color(0xFF39FF88),
        secondaryAccent = Color(0xFF6366F1),
        lightPrimary = Color(0xFF007A3D),
        lightSecondary = Color(0xFF4338CA),
    ),
    OCEAN_PRISM(
        displayName = "Prism Ice",
        colors = listOf(
            Color(0xFF38BDF8),
            Color(0xFF818CF8),
            Color(0xFFC084FC),
            Color(0xFF2DD4BF),
            Color(0xFF38BDF8),
        ),
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFFC084FC),
        lightPrimary = Color(0xFF0369A1),
        lightSecondary = Color(0xFF7E22CE),
    ),
    CYBER_VAPOR(
        displayName = "Cyber Vapor",
        colors = listOf(
            Color(0xFFFF4ECD),
            Color(0xFFA855F7),
            Color(0xFF22D3EE),
            Color(0xFFFF4ECD),
        ),
        primaryAccent = Color(0xFFFF4ECD),
        secondaryAccent = Color(0xFF22D3EE),
        lightPrimary = Color(0xFFA21CAF),
        lightSecondary = Color(0xFF0E7490),
    ),
    TOXIC_MATRIX(
        displayName = "Matrix Volt",
        colors = listOf(
            Color(0xFFA3FF12),
            Color(0xFF00F59B),
            Color(0xFF00D2FF),
            Color(0xFFA3FF12),
        ),
        primaryAccent = Color(0xFFA3FF12),
        secondaryAccent = Color(0xFF00F59B),
        lightPrimary = Color(0xFF3F6212),
        lightSecondary = Color(0xFF047857),
    ),
    MONO_PRO(
        displayName = "Comp Mono",
        colors = listOf(
            Color(0xFFF3F6FF),
            Color(0xFFC7D2EE),
            Color(0xFFF3F6FF),
        ),
        primaryAccent = Color(0xFFE2E8F0),
        secondaryAccent = Color(0xFF94A3B8),
        lightPrimary = Color(0xFF1E293B),
        lightSecondary = Color(0xFF475569),
    );
}

enum class RgbSpeed(val displayName: String, val durationMs: Int) {
    SLOW("Chill", 5200),
    NORMAL("Flow", 2800),
    HYPER("Hyper", 1300),
}

enum class RgbScope(val displayName: String) {
    TIMER_ONLY("Timer Digits"),
    TIMER_AND_STATS("Timer + Stats"),
    FULL_NEON("Full RGB UI"),
}
