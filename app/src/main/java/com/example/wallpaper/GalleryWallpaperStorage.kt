package com.example.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object GalleryWallpaperStorage {

    private const val FILE_PREFIX = "gallery_wallpaper_"
    private const val FILE_SUFFIX = ".jpg"
    private const val VIDEO_PREFIX = "gallery_video_"
    private const val VIDEO_SUFFIX = ".mp4"
    private const val MAX_DIMENSION_PX = 1920

    suspend fun importFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeNormalizedBitmap(context, uri, MAX_DIMENSION_PX)
                ?: error("Unable to read the selected image from gallery")
            try {
                deleteSavedWallpapersInternal(context)
                val outFile = File(context.filesDir, "$FILE_PREFIX${System.currentTimeMillis()}$FILE_SUFFIX")
                FileOutputStream(outFile).use { stream ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)) {
                        error("Failed to save wallpaper image")
                    }
                    stream.flush()
                }
                outFile.absolutePath
            } finally {
                bitmap.recycle()
            }
        }
    }

    suspend fun importVideoFromUri(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val input = resolver.openInputStream(uri)
                ?: error("Unable to read the selected video from gallery")
            deleteSavedVideosInternal(context)
            val outFile = File(context.filesDir, "$VIDEO_PREFIX${System.currentTimeMillis()}$VIDEO_SUFFIX")
            input.use { src ->
                FileOutputStream(outFile).use { dst ->
                    val copied = src.copyTo(dst)
                    if (copied <= 0L) error("Selected video is empty")
                    dst.flush()
                }
            }
            outFile.absolutePath
        }
    }

    suspend fun deleteSavedWallpapers(context: Context) = withContext(Dispatchers.IO) {
        deleteSavedWallpapersInternal(context)
    }

    suspend fun deleteSavedVideos(context: Context) = withContext(Dispatchers.IO) {
        deleteSavedVideosInternal(context)
    }

    fun loadBitmap(path: String, maxDimensionPx: Int = MAX_DIMENSION_PX): Bitmap? {
        if (path.isBlank()) return null
        val file = File(path)
        if (!file.exists() || !file.isFile) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)
        } catch (_: Throwable) {
            null
        }
    }

    private fun deleteSavedWallpapersInternal(context: Context) {
        context.filesDir.listFiles { _, name ->
            name.startsWith(FILE_PREFIX) && name.endsWith(FILE_SUFFIX)
        }?.forEach { file ->
            runCatching { file.delete() }
        }
    }

    private fun deleteSavedVideosInternal(context: Context) {
        context.filesDir.listFiles { _, name ->
            name.startsWith(VIDEO_PREFIX) && name.endsWith(VIDEO_SUFFIX)
        }?.forEach { file ->
            runCatching { file.delete() }
        }
    }

    private fun decodeNormalizedBitmap(
        context: Context,
        uri: Uri,
        maxDimensionPx: Int,
    ): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > maxDimensionPx && longest > 0) {
                    val scale = maxDimensionPx.toFloat() / longest.toFloat()
                    val targetW = (info.size.width * scale).roundToInt().coerceAtLeast(1)
                    val targetH = (info.size.height * scale).roundToInt().coerceAtLeast(1)
                    decoder.setTargetSize(targetW, targetH)
                }
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimensionPx)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val orientation = resolver.openInputStream(uri)?.use { stream ->
            runCatching {
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        return applyExifAndScale(raw, orientation, maxDimensionPx)
    }

    private fun applyExifAndScale(
        bitmap: Bitmap,
        orientation: Int,
        maxDimensionPx: Int,
    ): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
        }

        val longest = max(bitmap.width, bitmap.height)
        if (longest > maxDimensionPx && longest > 0) {
            val scale = maxDimensionPx.toFloat() / longest.toFloat()
            matrix.postScale(scale, scale)
        }

        if (matrix.isIdentity) return bitmap
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed != bitmap) {
            bitmap.recycle()
        }
        return transformed
    }

    internal fun computeInSampleSize(width: Int, height: Int, maxDimensionPx: Int): Int {
        var sampleSize = 1
        var longest = max(width, height)
        while (longest / 2 >= maxDimensionPx) {
            sampleSize *= 2
            longest /= 2
        }
        return sampleSize.coerceAtLeast(1)
    }
}
