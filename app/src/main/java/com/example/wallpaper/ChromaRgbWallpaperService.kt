package com.example.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.compose.ui.graphics.toArgb
import com.example.data.preferences.SettingsDataStore
import com.example.data.preferences.WallpaperMode
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.RgbPreset
import com.example.ui.theme.RgbSpeed
import com.example.ui.theme.StudioBg
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class ChromaRgbWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = ChromaRgbEngine()

    inner class ChromaRgbEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        private var prefsJob: Job? = null

        private var visible = false
        private var widthPx = 0
        private var heightPx = 0

        @Volatile
        private var activePreset: RgbPreset = RgbPreset.SPECTRUM

        @Volatile
        private var activeSpeed: RgbSpeed = RgbSpeed.NORMAL

        @Volatile
        private var wallpaperMode: WallpaperMode = WallpaperMode.LIVE_RGB

        @Volatile
        private var darkMode: Boolean = true

        @Volatile
        private var galleryDim: Float = 0.45f

        @Volatile
        private var loadedGalleryPath: String = ""

        @Volatile
        private var galleryBitmap: Bitmap? = null

        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B0E18")
            style = Paint.Style.FILL
        }

        private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val cropMatrix = Matrix()

        private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 6f
        }

        private val cubePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 5f
        }

        private val drawRunnable = object : Runnable {
            override fun run() {
                drawFrame()
                if (visible && wallpaperMode == WallpaperMode.LIVE_RGB) {
                    handler.postDelayed(this, 33L)
                }
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            val store = SettingsDataStore(applicationContext)
            prefsJob = serviceScope.launch {
                store.settingsFlow.collectLatest { settings ->
                    activePreset = settings.rgbPreset
                    activeSpeed = settings.rgbSpeed
                    wallpaperMode = settings.wallpaperMode
                    darkMode = settings.darkMode
                    galleryDim = settings.galleryWallpaperDim

                    val nextPath = settings.customWallpaperPath
                    if (nextPath != loadedGalleryPath) {
                        val oldBitmap = galleryBitmap
                        galleryBitmap = null
                        loadedGalleryPath = nextPath
                        oldBitmap?.recycle()
                        if (nextPath.isNotBlank()) {
                            galleryBitmap = withContext(Dispatchers.IO) {
                                GalleryWallpaperStorage.loadBitmap(nextPath)
                            }
                        }
                    }

                    handler.removeCallbacks(drawRunnable)
                    drawFrame()
                    if (visible && wallpaperMode == WallpaperMode.LIVE_RGB) {
                        handler.postDelayed(drawRunnable, 33L)
                    }
                }
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder?,
            format: Int,
            width: Int,
            height: Int,
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            widthPx = width
            heightPx = height
            drawFrame()
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(drawRunnable)
            if (visible) {
                drawFrame()
                if (wallpaperMode == WallpaperMode.LIVE_RGB) {
                    handler.postDelayed(drawRunnable, 33L)
                }
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder?) {
            super.onSurfaceDestroyed(holder)
            visible = false
            handler.removeCallbacks(drawRunnable)
        }

        override fun onDestroy() {
            super.onDestroy()
            visible = false
            handler.removeCallbacks(drawRunnable)
            prefsJob?.cancel()
            serviceScope.cancel()
            galleryBitmap?.recycle()
            galleryBitmap = null
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            if (widthPx <= 0 || heightPx <= 0) return
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    render(canvas, widthPx.toFloat(), heightPx.toFloat())
                }
            } catch (_: Throwable) {
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas)
                    } catch (_: Throwable) {
                    }
                }
            }
        }

        private fun render(canvas: Canvas, w: Float, h: Float) {
            bgPaint.color = if (darkMode) ObsidianBg.toArgb() else StudioBg.toArgb()
            canvas.drawRect(0f, 0f, w, h, bgPaint)

            if (wallpaperMode == WallpaperMode.SOLID) {
                return
            }

            val customBmp = galleryBitmap
            if (wallpaperMode == WallpaperMode.GALLERY && customBmp != null && !customBmp.isRecycled) {
                val bw = customBmp.width.toFloat().coerceAtLeast(1f)
                val bh = customBmp.height.toFloat().coerceAtLeast(1f)
                val scale = max(w / bw, h / bh)
                val dx = (w - bw * scale) * 0.5f
                val dy = (h - bh * scale) * 0.5f
                cropMatrix.reset()
                cropMatrix.setScale(scale, scale)
                cropMatrix.postTranslate(dx, dy)
                canvas.drawBitmap(customBmp, cropMatrix, bitmapPaint)

                val scrimBase = if (darkMode) Color.BLACK else Color.WHITE
                val alphaInt = (galleryDim.coerceIn(0f, 0.85f) * 255f).toInt()
                scrimPaint.color = withAlpha(scrimBase, alphaInt)
                canvas.drawRect(0f, 0f, w, h, scrimPaint)
                return
            }

            val durationMs = activeSpeed.durationMs.toFloat().coerceAtLeast(1000f)
            val liveAnimated = wallpaperMode == WallpaperMode.LIVE_RGB
            val phase = if (liveAnimated) {
                (SystemClock.elapsedRealtime() % durationMs.toLong()) / durationMs
            } else {
                0.14f
            }
            val angle = phase * 2f * PI.toFloat()

            val palette = activePreset.colors.map { it.toArgb() }.toIntArray()
            val c0 = palette.getOrElse(0) { Color.CYAN }
            val c1 = palette.getOrElse(1 % palette.size) { Color.MAGENTA }

            val radius = maxOf(w, h) * 0.58f
            val x1 = w * (0.28f + 0.20f * cos(angle))
            val y1 = h * (0.28f + 0.14f * sin(angle))
            glowPaint.shader = RadialGradient(
                x1,
                y1,
                radius,
                intArrayOf(withAlpha(c0, 72), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x1, y1, radius, glowPaint)

            val x2 = w * (0.72f + 0.20f * sin(angle + 1.3f))
            val y2 = h * (0.72f + 0.14f * cos(angle + 0.8f))
            glowPaint.shader = RadialGradient(
                x2,
                y2,
                radius,
                intArrayOf(withAlpha(c1, 72), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(x2, y2, radius, glowPaint)

            // RGB wave ribbon
            val wavePath = Path()
            val steps = 32
            val waveY = h * 0.72f
            val waveAmp = min(w, h) * 0.05f
            for (i in 0..steps) {
                val t = i.toFloat() / steps.toFloat()
                val px = t * w
                val py = waveY + sin(t * 2.5f * PI.toFloat() + angle) * waveAmp
                if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
            }
            wavePaint.shader = LinearGradient(
                phase * w,
                waveY,
                phase * w + w,
                waveY,
                palette,
                null,
                Shader.TileMode.REPEAT,
            )
            wavePaint.alpha = 135
            canvas.drawPath(wavePath, wavePaint)

            // Rotating 3D wireframe cube in center
            val cx = w * 0.5f
            val cy = h * 0.45f
            val cubeR = min(w, h) * 0.22f
            val topX = FloatArray(4)
            val topY = FloatArray(4)
            val botX = FloatArray(4)
            val botY = FloatArray(4)
            for (i in 0 until 4) {
                val a = angle + i * (PI.toFloat() / 2f)
                val rx = cos(a) * cubeR
                val ry = sin(a) * cubeR * 0.36f
                topX[i] = cx + rx
                topY[i] = cy - cubeR * 0.48f + ry
                botX[i] = cx + rx
                botY[i] = cy + cubeR * 0.48f + ry
            }

            cubePaint.shader = LinearGradient(
                cx - cubeR,
                cy - cubeR,
                cx + cubeR,
                cy + cubeR,
                palette,
                null,
                Shader.TileMode.CLAMP,
            )
            cubePaint.alpha = 205
            for (i in 0 until 4) {
                val next = (i + 1) % 4
                canvas.drawLine(topX[i], topY[i], topX[next], topY[next], cubePaint)
                canvas.drawLine(botX[i], botY[i], botX[next], botY[next], cubePaint)
                canvas.drawLine(topX[i], topY[i], botX[i], botY[i], cubePaint)
            }
        }

        private fun withAlpha(color: Int, alpha: Int): Int =
            Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }
}
