package com.example.vit_dating.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.example.vit_dating.core.common.AppResult
import com.example.vit_dating.core.common.UiError
import java.io.ByteArrayOutputStream
import kotlin.math.max

/**
 * Downscales user-selected images, normalizes orientation, and re-encodes to JPEG
 * so GPS/camera EXIF metadata is stripped before upload.
 */
class PhotoProcessor(private val context: Context) {
    fun processForUpload(uriString: String): AppResult<ByteArray> = runCatching {
        val uri = Uri.parse(uriString)
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        if (mime.isNotEmpty() && mime !in ALLOWED_MIME_TYPES) {
            return AppResult.Failure(UiError.Validation("Choose a JPEG, PNG, or WebP photo."))
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        } ?: return AppResult.Failure(UiError.Validation("Could not read selected photo."))

        val longest = max(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) {
            return AppResult.Failure(UiError.Validation("Invalid image file."))
        }

        var sampleSize = 1
        while (longest / (sampleSize * 2) >= MAX_DIMENSION_PX) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return AppResult.Failure(UiError.Validation("Could not decode photo."))

        val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val rotated = rotateIfNeeded(decoded, orientation)
        val scaled = scaleDownIfNeeded(rotated)

        val output = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
        val bytes = output.toByteArray()

        if (scaled !== rotated) scaled.recycle()
        if (rotated !== decoded) rotated.recycle()
        decoded.recycle()

        if (bytes.size > MAX_UPLOAD_BYTES) {
            return AppResult.Failure(UiError.Validation("Photo exceeds the 5 MB limit."))
        }
        AppResult.Success(bytes)
    }.getOrElse {
        AppResult.Failure(UiError.Validation("Unable to process selected photo."))
    }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= MAX_DIMENSION_PX) return bitmap
        val ratio = MAX_DIMENSION_PX.toFloat() / longest.toFloat()
        val width = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val height = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, width, height, true)
    }

    companion object {
        private const val MAX_DIMENSION_PX = 1280
        private const val JPEG_QUALITY = 82
        private const val MAX_UPLOAD_BYTES = 5 * 1024 * 1024
        private val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/png", "image/webp")
    }
}
