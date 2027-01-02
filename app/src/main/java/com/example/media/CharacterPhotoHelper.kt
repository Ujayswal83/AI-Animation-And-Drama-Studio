package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.example.core.ModelConfig
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.util.UUID

data class CharacterPhotoRef(
    val id: String = UUID.randomUUID().toString(),
    val uriString: String,
    val name: String = "",
    val role: String = ""
)

data class EncodedPhotoPayload(
    val ref: CharacterPhotoRef,
    val jpegBytes: ByteArray,
    val mimeType: String = "image/jpeg"
)

object CharacterPhotoHelper {
    private val HEX_COLOR_REGEX = Regex("^#[0-9A-Fa-f]{6}$")

    fun normalizeHexColor(raw: String?, fallback: String): String {
        val cleaned = raw?.trim().orEmpty()
        return if (HEX_COLOR_REGEX.matches(cleaned)) cleaned.uppercase() else fallback
    }

    fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        if (width <= 0 || height <= 0 || maxDim <= 0) return 1
        val largest = maxOf(width, height)
        var sample = 1
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    private fun openUriStream(context: Context, uriString: String): InputStream? {
        return runCatching {
            if (uriString.startsWith("content://") || uriString.startsWith("file://")) {
                context.contentResolver.openInputStream(Uri.parse(uriString))
            } else {
                File(uriString).takeIf { it.exists() }?.inputStream()
            }
        }.getOrNull()
    }

    private fun readExifRotationDegrees(context: Context, uriString: String): Int {
        return runCatching {
            openUriStream(context, uriString)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        }.getOrDefault(0)
    }

    private fun scaleAndRotate(bitmap: Bitmap, maxDim: Int, rotationDegrees: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        val scale = if (largest > maxDim && largest > 0) maxDim.toFloat() / largest.toFloat() else 1f
        if (scale >= 0.999f && rotationDegrees == 0) return bitmap
        val matrix = Matrix().apply {
            if (scale < 0.999f) postScale(scale, scale)
            if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        }
        val transformed = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (transformed !== bitmap) bitmap.recycle()
        return transformed
    }

    fun loadSafeBitmap(
        context: Context,
        uriString: String,
        maxDim: Int = 256
    ): Bitmap? {
        if (uriString.isBlank()) return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            openUriStream(context, uriString)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
            }
            val decoded = openUriStream(context, uriString)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null
            val rotation = readExifRotationDegrees(context, uriString)
            scaleAndRotate(decoded, maxDim, rotation)
        }.getOrNull()
    }

    fun encodePhotosForAi(
        context: Context,
        refs: List<CharacterPhotoRef>,
        maxDim: Int = ModelConfig.MAX_CHARACTER_PHOTO_DIM,
        jpegQuality: Int = 78,
        maxTotalBytes: Int = 6 * 1024 * 1024
    ): List<EncodedPhotoPayload> {
        val limited = refs.take(ModelConfig.MAX_CHARACTER_PHOTOS)
        val out = mutableListOf<EncodedPhotoPayload>()
        var totalBytes = 0
        for (ref in limited) {
            val bmp = loadSafeBitmap(context, ref.uriString, maxDim = maxDim) ?: continue
            try {
                val baos = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(50, 92), baos)
                val bytes = baos.toByteArray()
                if (bytes.isEmpty()) continue
                if (totalBytes + bytes.size > maxTotalBytes) {
                    throw IllegalArgumentException(
                        "চরিত্রের ছবিগুলোর মোট আকার বেশি বড় হয়ে গেছে। অনুগ্রহ করে কম ছবি নির্বাচন করুন।"
                    )
                }
                totalBytes += bytes.size
                out.add(EncodedPhotoPayload(ref = ref, jpegBytes = bytes, mimeType = "image/jpeg"))
            } finally {
                bmp.recycle()
            }
        }
        return out
    }
}
