package com.kukakang.siagarujuk.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import java.io.File

/** Mengecilkan foto untuk mode hemat data. */
object PhotoCompressor {

    const val MAX_SIDE_PX = 1280
    private const val JPEG_QUALITY = 70

    /** Menulis versi kecil dari [source] ke [target]. @return false bila foto tidak bisa dibaca. */
    fun compress(source: File, target: File): Boolean {
        val bitmap = decodeUpright(source, MAX_SIDE_PX) ?: return false
        return try {
            target.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Membaca foto dengan sisi terpanjang ≤ [maxSide]. Rotasi EXIF diterapkan ke piksel karena
     * penanda itu hilang saat foto ditulis ulang.
     */
    fun decodeUpright(source: File, maxSide: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        if (longest <= 0) return null

        var sample = 1
        while (longest / (sample * 2) >= maxSide) sample *= 2
        val decoded = BitmapFactory.decodeFile(
            source.path,
            BitmapFactory.Options().apply { inSampleSize = sample },
        ) ?: return null

        val scale = (maxSide.toFloat() / maxOf(decoded.width, decoded.height)).coerceAtMost(1f)
        val degrees = rotationDegrees(source)
        if (scale == 1f && degrees == 0f) return decoded
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(degrees)
        }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            .also { if (it !== decoded) decoded.recycle() }
    }

    private fun rotationDegrees(source: File): Float = when (
        runCatching {
            ExifInterface(source.path)
                .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    ) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
}
