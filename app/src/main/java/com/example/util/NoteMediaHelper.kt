package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class NoteSketchStrokeData(
    val points: List<Offset>,
    val color: Color,
    val strokeWidthPx: Float
)

object NoteMediaHelper {
    private const val MEDIA_DIR_NAME = "note_media"

    private fun getMediaDir(context: Context): File {
        return File(context.filesDir, MEDIA_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    suspend fun copyImageToNoteMedia(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val mediaDir = getMediaDir(context)
                val destFile = File(mediaDir, "note_img_${System.currentTimeMillis()}.jpg")

                val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOptions)
                }

                if (boundsOptions.outWidth > 0 && boundsOptions.outHeight > 0) {
                    val maxSide = 1600
                    var sampleSize = 1
                    while (boundsOptions.outWidth / sampleSize > maxSide ||
                        boundsOptions.outHeight / sampleSize > maxSide
                    ) {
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

    suspend fun saveSketchBitmap(
        context: Context,
        strokes: List<NoteSketchStrokeData>,
        canvasWidthPx: Int,
        canvasHeightPx: Int,
        backgroundColor: Color
    ): String? = withContext(Dispatchers.IO) {
        if (strokes.isEmpty() || canvasWidthPx <= 0 || canvasHeightPx <= 0) return@withContext null
        val targetW = canvasWidthPx.coerceIn(400, 1440)
        val scale = targetW.toFloat() / canvasWidthPx.toFloat()
        val targetH = (canvasHeightPx * scale).toInt().coerceIn(300, 1920)

        var bitmap: Bitmap? = null
        try {
            bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(backgroundColor.toArgb())

            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = Path()

            for (stroke in strokes) {
                if (stroke.points.isEmpty()) continue
                paint.color = stroke.color.toArgb()
                paint.strokeWidth = (stroke.strokeWidthPx * scale).coerceAtLeast(2f)

                if (stroke.points.size == 1) {
                    val p = stroke.points[0]
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(p.x * scale, p.y * scale, paint.strokeWidth * 0.5f, paint)
                    paint.style = Paint.Style.STROKE
                } else {
                    path.reset()
                    val first = stroke.points[0]
                    path.moveTo(first.x * scale, first.y * scale)
                    for (i in 1 until stroke.points.size) {
                        val prev = stroke.points[i - 1]
                        val curr = stroke.points[i]
                        val midX = ((prev.x + curr.x) * 0.5f) * scale
                        val midY = ((prev.y + curr.y) * 0.5f) * scale
                        path.quadTo(prev.x * scale, prev.y * scale, midX, midY)
                    }
                    val last = stroke.points.last()
                    path.lineTo(last.x * scale, last.y * scale)
                    canvas.drawPath(path, paint)
                }
            }

            val mediaDir = getMediaDir(context)
            val destFile = File(mediaDir, "note_sketch_${System.currentTimeMillis()}.png")
            FileOutputStream(destFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            destFile.absolutePath
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            bitmap?.recycle()
        }
    }

    fun createAudioClipFile(context: Context): File {
        val mediaDir = getMediaDir(context)
        return File(mediaDir, "note_audio_${System.currentTimeMillis()}.m4a")
    }

    fun formatDuration(durationMs: Long): String {
        val totalSec = (durationMs / 1000L).coerceAtLeast(0L)
        val mins = totalSec / 60L
        val secs = totalSec % 60L
        val mStr = if (mins < 10L) "0$mins" else mins.toString()
        val sStr = if (secs < 10L) "0$secs" else secs.toString()
        return "$mStr:$sStr"
    }

    fun deleteMediaFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
        }
    }

    sealed class GallerySaveResult {
        data class Saved(val displayName: String) : GallerySaveResult()
        data class NeedsDocumentPicker(val suggestedName: String, val mimeType: String) : GallerySaveResult()
        data class Error(val message: String) : GallerySaveResult()
    }

    fun resolveImageMimeAndExt(path: String): Pair<String, String> {
        val lower = path.lowercase()
        return when {
            lower.endsWith(".png") -> "image/png" to "png"
            lower.endsWith(".webp") -> "image/webp" to "webp"
            else -> "image/jpeg" to "jpg"
        }
    }

    suspend fun saveImageToGallery(context: Context, sourcePath: String): GallerySaveResult =
        withContext(Dispatchers.IO) {
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || !sourceFile.canRead()) {
                return@withContext GallerySaveResult.Error("Photo file not found")
            }
            val (mimeType, ext) = resolveImageMimeAndExt(sourcePath)
            val isSketch = sourceFile.name.contains("note_sketch_")
            val prefix = if (isSketch) "BikashSketch" else "BikashNote"
            val displayName = "${prefix}_${System.currentTimeMillis()}.$ext"

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                return@withContext GallerySaveResult.NeedsDocumentPicker(displayName, mimeType)
            }

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Bikash Hisab")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            var insertedUri: Uri? = null
            try {
                insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@withContext GallerySaveResult.Error("Unable to create gallery entry")
                resolver.openOutputStream(insertedUri)?.use { out ->
                    FileInputStream(sourceFile).use { input ->
                        input.copyTo(out)
                    }
                    out.flush()
                } ?: run {
                    resolver.delete(insertedUri, null, null)
                    return@withContext GallerySaveResult.Error("Unable to write photo")
                }
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(insertedUri, doneValues, null, null)
                GallerySaveResult.Saved(displayName)
            } catch (e: CancellationException) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
                throw e
            } catch (e: Exception) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
                GallerySaveResult.Error(e.message ?: "Failed to save photo")
            }
        }
}
