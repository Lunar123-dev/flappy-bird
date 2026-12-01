package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class SkinStorageManager(private val context: Context) {

    private val birdFile: File
        get() = File(context.filesDir, "custom_bird_skin.png")

    private val obstacleFile: File
        get() = File(context.filesDir, "custom_obstacle_skin.png")

    suspend fun saveBirdFromUri(uri: Uri): ImageBitmap? = withContext(Dispatchers.IO) {
        saveScaledImage(uri = uri, targetFile = birdFile, maxDimension = 420)
    }

    suspend fun saveObstacleFromUri(uri: Uri): ImageBitmap? = withContext(Dispatchers.IO) {
        saveScaledImage(uri = uri, targetFile = obstacleFile, maxDimension = 720)
    }

    suspend fun loadBirdBitmap(): ImageBitmap? = withContext(Dispatchers.IO) {
        loadInternalBitmap(birdFile)
    }

    suspend fun loadObstacleBitmap(): ImageBitmap? = withContext(Dispatchers.IO) {
        loadInternalBitmap(obstacleFile)
    }

    suspend fun clearBirdSkin() = withContext(Dispatchers.IO) {
        if (birdFile.exists()) {
            birdFile.delete()
        }
    }

    suspend fun clearObstacleSkin() = withContext(Dispatchers.IO) {
        if (obstacleFile.exists()) {
            obstacleFile.delete()
        }
    }

    private fun loadInternalBitmap(file: File): ImageBitmap? {
        if (!file.exists()) return null
        return runCatching {
            BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
        }.getOrNull()
    }

    private fun saveScaledImage(uri: Uri, targetFile: File, maxDimension: Int): ImageBitmap? {
        val decodedBitmap = decodeScaledBitmap(uri, maxDimension) ?: return null
        return runCatching {
            val tempFile = File(context.filesDir, "${targetFile.name}.tmp")
            FileOutputStream(tempFile).use { out ->
                decodedBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (targetFile.exists()) {
                targetFile.delete()
            }
            tempFile.renameTo(targetFile)
            decodedBitmap.asImageBitmap()
        }.getOrNull()
    }

    private fun decodeScaledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val width = info.size.width
                    val height = info.size.height
                    val largest = max(width, height)
                    if (largest > maxDimension && largest > 0) {
                        val scale = maxDimension.toFloat() / largest.toFloat()
                        val targetW = (width * scale).roundToInt().coerceAtLeast(1)
                        val targetH = (height * scale).roundToInt().coerceAtLeast(1)
                        decoder.setTargetSize(targetW, targetH)
                    }
                }
            } else {
                decodeLegacyBitmap(uri, maxDimension)
            }
        }.getOrNull()
    }

    private fun decodeLegacyBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        val resolver = context.contentResolver
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origW = boundsOptions.outWidth
        val origH = boundsOptions.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > maxDimension * 2 || origH / sampleSize > maxDimension * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val raw = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val rotationDegrees = resolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f

        val rotated = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
                if (it !== raw) raw.recycle()
            }
        } else {
            raw
        }

        val largest = max(rotated.width, rotated.height)
        return if (largest > maxDimension && largest > 0) {
            val scale = maxDimension.toFloat() / largest.toFloat()
            val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                if (it !== rotated) rotated.recycle()
            }
        } else {
            rotated
        }
    }
}
