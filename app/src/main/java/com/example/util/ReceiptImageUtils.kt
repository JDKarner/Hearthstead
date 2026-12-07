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

object ReceiptImageUtils {
    private const val MAX_DIMENSION_PX = 720
    private const val MAX_BASE64_CHARS = 155_000

    /**
     * Reads a picked Photo Picker [uri], downscales it so the longest edge is at most 720px,
     * and compresses it as JPEG until the Base64 string fits safely under ~120 KB for JSON sync.
     */
    suspend fun encodeReceiptThumbnail(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
            if (scaled !== decoded) {
                decoded.recycle()
            }

            try {
                var quality = 80
                var encoded = ""
                while (quality >= 25) {
                    val out = ByteArrayOutputStream()
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    val candidate = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                    encoded = candidate
                    if (candidate.length <= MAX_BASE64_CHARS) {
                        return@runCatching candidate
                    }
                    quality -= 12
                }
                if (encoded.length <= MAX_BASE64_CHARS) encoded else null
            } finally {
                scaled.recycle()
            }
        }.getOrNull()
    }

    fun decodeReceiptBitmap(base64: String): ImageBitmap? {
        if (base64.isBlank()) return null
        return runCatching {
            val clean = base64.substringAfter("base64,", base64).trim()
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
