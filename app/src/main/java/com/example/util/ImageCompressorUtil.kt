package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object ImageCompressorUtil {
    private const val DATA_URI_PREFIX = "data:image/jpeg;base64,"
    private const val MAX_FIRESTORE_IMAGE_CHARS = 300_000

    suspend fun compressUriToBase64DataUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        initialQuality: Int = 68
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.applicationContext.contentResolver
            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            } ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

            val srcWidth = boundsOptions.outWidth
            val srcHeight = boundsOptions.outHeight
            if (srcWidth <= 0 || srcHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Unsupported image format."))
            }

            var sampleSize = 1
            val largestSide = max(srcWidth, srcHeight)
            while (largestSide / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@withContext Result.failure(IllegalArgumentException("Failed to decode image."))

            val scaled = scaleBitmapDown(decoded, maxDimension)
            if (scaled !== decoded) decoded.recycle()

            var quality = initialQuality
            var encodedBytes: ByteArray
            do {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                encodedBytes = baos.toByteArray()
                quality -= 12
            } while (encodedBytes.size > 210_000 && quality >= 24)

            scaled.recycle()
            val base64 = Base64.encodeToString(encodedBytes, Base64.NO_WRAP)
            val dataUri = "$DATA_URI_PREFIX$base64"
            if (dataUri.length > MAX_FIRESTORE_IMAGE_CHARS) {
                return@withContext Result.failure(IllegalArgumentException("Image is too large even after compression. Choose a smaller screenshot."))
            }
            Result.success(dataUri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val maxSide = max(width, height)
        if (maxSide <= maxDimension) return bitmap
        val ratio = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    fun decodeBase64ImageBitmap(data: String): ImageBitmap? {
        if (data.isBlank()) return null
        return try {
            val rawBase64 = when {
                data.startsWith("data:image") -> data.substringAfter("base64,", "")
                else -> data
            }
            if (rawBase64.isBlank()) return null
            val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        } catch (_: Exception) {
            null
        }
    }
}
