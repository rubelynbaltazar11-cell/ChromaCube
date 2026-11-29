package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

@Composable
fun ChromaCubeTheme(
    darkTheme: Boolean = true,
    rgbPreset: RgbPreset = RgbPreset.SPECTRUM,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        val primary = rgbPreset.primaryAccent
        val secondary = rgbPreset.secondaryAccent
        val onPrimary = if (primary.luminance() > 0.4f) Color(0xFF061018) else Color.White
        val onSecondary = if (secondary.luminance() > 0.4f) Color(0xFF090B12) else Color.White
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = lerp(ObsidianSurfaceVariant, primary, 0.24f),
            onPrimaryContainer = lerp(primary, Color.White, 0.65f),
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = lerp(ObsidianSurfaceVariant, secondary, 0.24f),
            onSecondaryContainer = lerp(secondary, Color.White, 0.65f),
            tertiary = NeonLime,
            onTertiary = Color(0xFF03210E),
            tertiaryContainer = Color(0xFF0D331B),
            onTertiaryContainer = Color(0xFFB5FFCC),
            background = ObsidianBg,
            onBackground = ObsidianOnBg,
            surface = ObsidianSurface,
            onSurface = ObsidianOnBg,
            surfaceVariant = ObsidianSurfaceVariant,
            onSurfaceVariant = ObsidianOnSurfaceMuted,
            outline = ObsidianBorder,
            error = NeonRed,
            onError = Color.White,
        )
    } else {
        val primary = rgbPreset.lightPrimary
        val secondary = rgbPreset.lightSecondary
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = lerp(Color.White, primary, 0.16f),
            onPrimaryContainer = lerp(primary, Color.Black, 0.45f),
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(Color.White, secondary, 0.16f),
            onSecondaryContainer = lerp(secondary, Color.Black, 0.45f),
            tertiary = Color(0xFF007A3D),
            onTertiary = Color.White,
            background = StudioBg,
            onBackground = StudioOnBg,
            surface = StudioSurface,
            onSurface = StudioOnBg,
            surfaceVariant = StudioSurfaceVariant,
            onSurfaceVariant = StudioOnSurfaceMuted,
            outline = StudioBorder,
            error = Color(0xFFD32F2F),
            onError = Color.White,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ChromaTypography,
        content = content,
    )
}
