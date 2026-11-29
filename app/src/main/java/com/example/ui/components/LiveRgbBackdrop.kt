package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RgbPreset
import com.example.wallpaper.GalleryWallpaperStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberGalleryImageBitmap(
    imagePath: String,
    maxDimensionPx: Int = 1920,
): ImageBitmap? {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, imagePath, maxDimensionPx) {
        value = if (imagePath.isBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                GalleryWallpaperStorage.loadBitmap(imagePath, maxDimensionPx)?.asImageBitmap()
            }
        }
    }
    return bitmap
}

@Composable
fun GalleryWallpaperBackdrop(
    imagePath: String,
    dimAlpha: Float,
    darkMode: Boolean,
    preset: RgbPreset,
    phase: Float,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = rememberGalleryImageBitmap(imagePath = imagePath)
    if (imageBitmap == null) {
        LiveRgbBackdrop(
            preset = preset,
            phase = phase,
            darkMode = darkMode,
            animated = false,
            modifier = modifier,
        )
        return
    }

    val scrimColor = if (darkMode) Color.Black else Color.White
    val accent = preset.primaryAccent

    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = imageBitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrimColor.copy(alpha = dimAlpha.coerceIn(0f, 0.85f))),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = if (darkMode) 0.10f else 0.06f),
                            Color.Transparent,
                            scrimColor.copy(alpha = (dimAlpha * 0.35f).coerceIn(0f, 0.35f)),
                        ),
                    ),
                ),
        )
    }
}

@Composable
fun LiveRgbBackdrop(
    preset: RgbPreset,
    phase: Float,
    darkMode: Boolean,
    animated: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val baseColors = preset.colors
    val c0 = baseColors.getOrElse(0) { Color.Cyan }
    val c1 = baseColors.getOrElse(1) { c0 }
    val c2 = baseColors.getOrElse(2 % baseColors.size) { c0 }
    val effectivePhase = if (animated) phase else 0.14f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val angle = effectivePhase * 2f * PI.toFloat()
        val glowAlpha = if (darkMode) 0.16f else 0.09f

        // Orbiting RGB spectrum aura blobs
        val p1 = Offset(
            x = w * (0.28f + 0.22f * cos(angle)),
            y = h * (0.24f + 0.16f * sin(angle)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c0.copy(alpha = glowAlpha), Color.Transparent),
                center = p1,
                radius = maxOf(w, h) * 0.65f,
            ),
            radius = maxOf(w, h) * 0.65f,
            center = p1,
        )

        val p2 = Offset(
            x = w * (0.72f + 0.22f * sin(angle + 1.4f)),
            y = h * (0.72f + 0.18f * cos(angle + 0.9f)),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c1.copy(alpha = glowAlpha), Color.Transparent),
                center = p2,
                radius = maxOf(w, h) * 0.65f,
            ),
            radius = maxOf(w, h) * 0.65f,
            center = p2,
        )

        // Subtle animated RGB horizon wave
        val wavePath = Path()
        val steps = 28
        val baseY = h * 0.56f
        val amp = minOf(w, h) * 0.055f
        for (i in 0..steps) {
            val frac = i.toFloat() / steps.toFloat()
            val x = frac * w
            val y = baseY + sin(frac * 2.5f * PI.toFloat() + angle) * amp
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        drawPath(
            path = wavePath,
            brush = Brush.horizontalGradient(baseColors.map { it.copy(alpha = if (darkMode) 0.16f else 0.10f) }),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        // Subtle floating 3D isometric wireframe cube silhouette
        val cx = w * 0.5f
        val cy = h * 0.48f
        val r = minOf(w, h) * 0.22f
        val rot = angle
        val topPts = Array(4) { i ->
            val a = rot + i * (PI.toFloat() / 2f)
            Offset(cx + cos(a) * r, cy - r * 0.45f + sin(a) * r * 0.35f)
        }
        val botPts = Array(4) { i ->
            val a = rot + i * (PI.toFloat() / 2f)
            Offset(cx + cos(a) * r, cy + r * 0.45f + sin(a) * r * 0.35f)
        }
        val wireAlpha = if (darkMode) 0.12f else 0.08f
        val wireBrush = Brush.linearGradient(
            colors = listOf(c0.copy(alpha = wireAlpha), c2.copy(alpha = wireAlpha)),
            start = Offset(cx - r, cy - r),
            end = Offset(cx + r, cy + r),
        )
        val strokeWidth = 1.4.dp.toPx()
        for (i in 0 until 4) {
            val next = (i + 1) % 4
            drawLine(wireBrush, topPts[i], topPts[next], strokeWidth = strokeWidth)
            drawLine(wireBrush, botPts[i], botPts[next], strokeWidth = strokeWidth)
            drawLine(wireBrush, topPts[i], botPts[i], strokeWidth = strokeWidth)
        }
    }
}
