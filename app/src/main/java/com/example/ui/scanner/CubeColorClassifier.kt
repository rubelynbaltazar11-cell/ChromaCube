package com.example.ui.scanner

import com.example.domain.CubeFace
import java.nio.ByteBuffer
import kotlin.math.abs

object CubeColorClassifier {

    /**
     * Classifies an average sRGB triple [0..255] into one of the 6 standard Rubik's cube colors:
     * U = White, D = Yellow, F = Green, B = Blue, L = Orange, R = Red.
     */
    fun classifyRgb(r: Int, g: Int, b: Int): CubeFace {
        val rf = (r.coerceIn(0, 255)) / 255f
        val gf = (g.coerceIn(0, 255)) / 255f
        val bf = (b.coerceIn(0, 255)) / 255f

        val maxC = maxOf(rf, gf, bf)
        val minC = minOf(rf, gf, bf)
        val delta = maxC - minC
        val sat = if (maxC <= 0.001f) 0f else delta / maxC

        // Low saturation or high-brightness neutral -> White
        if (sat < 0.26f || (sat < 0.36f && minC > 0.56f)) {
            return CubeFace.U
        }

        var hue = when {
            delta <= 0.0001f -> 0f
            maxC == rf -> 60f * (((gf - bf) / delta) % 6f)
            maxC == gf -> 60f * (((bf - rf) / delta) + 2f)
            else -> 60f * (((rf - gf) / delta) + 4f)
        }
        if (hue < 0f) hue += 360f

        return when {
            hue < 16f || hue >= 330f -> CubeFace.R // Red
            hue < 43f -> CubeFace.L                // Orange
            hue < 78f -> CubeFace.D                // Yellow
            hue < 170f -> CubeFace.F               // Green
            hue < 270f -> CubeFace.B               // Blue
            else -> CubeFace.R                     // Deep crimson/magenta -> Red
        }
    }

    /**
     * Samples a centered 3x3 reticle from an RGBA_8888 ImageProxy plane buffer,
     * applying rotationDegrees (0, 90, 180, 270) so rows/cols match upright preview.
     */
    fun sampleGridFromRgba(
        buffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int,
        rotationDegrees: Int,
    ): Array<Array<CubeFace>> {
        val out = Array(3) { Array(3) { CubeFace.U } }
        if (width <= 0 || height <= 0 || pixelStride < 3) return out

        val minDim = minOf(width, height).toFloat()
        val boxFrac = 0.52f
        val boxPx = minDim * boxFrac
        val startX = (width - boxPx) / 2f
        val startY = (height - boxPx) / 2f
        val step = boxPx / 3f

        for (vr in 0..2) {
            for (vc in 0..2) {
                val u = (vc + 0.5f) / 3f
                val v = (vr + 0.5f) / 3f

                // Map upright screen (u, v) back into sensor buffer coordinates
                val (bu, bv) = when (((rotationDegrees % 360) + 360) % 360) {
                    90 -> v to (1f - u)
                    180 -> (1f - u) to (1f - v)
                    270 -> (1f - v) to u
                    else -> u to v
                }

                val cx = (startX + bu * boxPx).toInt().coerceIn(4, width - 5)
                val cy = (startY + bv * boxPx).toInt().coerceIn(4, height - 5)

                var sumR = 0
                var sumG = 0
                var sumB = 0
                var count = 0
                for (dy in -4..4 step 2) {
                    val rowBase = (cy + dy) * rowStride
                    for (dx in -4..4 step 2) {
                        val idx = rowBase + (cx + dx) * pixelStride
                        if (idx + 2 < buffer.limit()) {
                            sumR += buffer.get(idx).toInt() and 0xFF
                            sumG += buffer.get(idx + 1).toInt() and 0xFF
                            sumB += buffer.get(idx + 2).toInt() and 0xFF
                            count++
                        }
                    }
                }
                if (count > 0) {
                    out[vr][vc] = classifyRgb(sumR / count, sumG / count, sumB / count)
                }
            }
        }
        return out
    }

    fun colorDisplayName(face: CubeFace): String = when (face) {
        CubeFace.U -> "White"
        CubeFace.D -> "Yellow"
        CubeFace.F -> "Green"
        CubeFace.B -> "Blue"
        CubeFace.L -> "Orange"
        CubeFace.R -> "Red"
    }
}
