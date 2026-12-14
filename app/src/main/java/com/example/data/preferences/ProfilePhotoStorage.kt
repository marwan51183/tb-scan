package com.example.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ProfilePhotoStorage {

    private const val AVATAR_PREFIX = "user_profile_avatar_"
    private const val MAX_AVATAR_PX = 512

    suspend fun savePickedAvatar(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                resolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sampleSize = calculateInSampleSize(
                    width = bounds.outWidth,
                    height = bounds.outHeight,
                    reqSize = MAX_AVATAR_PX
                )
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = resolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext null

                val scaled = scaleDownIfNeeded(decoded, MAX_AVATAR_PX)
                deleteExistingAvatars(context.filesDir)

                val targetFile = File(
                    context.filesDir,
                    "${AVATAR_PREFIX}${System.currentTimeMillis()}.jpg"
                )
                FileOutputStream(targetFile).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                if (scaled !== decoded) {
                    decoded.recycle()
                }
                scaled.recycle()
                targetFile.absolutePath
            }.getOrNull()
        }

    suspend fun clearSavedAvatars(context: Context) = withContext(Dispatchers.IO) {
        runCatching { deleteExistingAvatars(context.filesDir) }
    }

    private fun deleteExistingAvatars(dir: File) {
        dir.listFiles()?.forEach { file ->
            if (file.name.startsWith(AVATAR_PREFIX)) {
                file.delete()
            }
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (width > reqSize || height > reqSize) {
            var halfW = width / 2
            var halfH = height / 2
            while (halfW / inSampleSize >= reqSize && halfH / inSampleSize >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
