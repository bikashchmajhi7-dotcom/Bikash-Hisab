package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReceiptImageHelper {
    suspend fun copyImageToAppStorage(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val receiptsDir = File(context.filesDir, "receipts").apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")

            val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }

            if (boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
                val maxSide = 1600
                var sampleSize = 1
                while (boundsOptions.outWidth / sampleSize > maxSide || boundsOptions.outHeight / sampleSize > maxSide) {
                    sampleSize *= 2
                }
                val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val decoded = context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOptions)
                }
                if (decoded != null) {
                    try {
                        FileOutputStream(destFile).use { out ->
                            decoded.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        }
                    } finally {
                        decoded.recycle()
                    }
                    return@withContext destFile.absolutePath
                }
            }

            // Fallback raw copy if image decoder couldn't parse bounds
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            destFile.absolutePath
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    fun deleteReceiptFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path).canonicalFile
            if (file.exists() && file.isFile && file.parentFile?.name == "receipts") {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }
}
