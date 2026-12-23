package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

enum class PhotoStage(val folder: String, val label: String) {
    BEFORE("before", "Before"),
    AFTER("after", "After")
}

data class JobPhotoEntry(
    val file: File,
    val stage: PhotoStage
)

object JobPhotoManager {
    private const val ROOT_DIR = "job_photos"
    private const val MAX_DIM_PX = 1024
    private const val MAX_PHOTOS_PER_STAGE = 6

    private fun safeId(docId: String): String =
        docId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "draft" }

    private fun stageDir(context: Context, docId: String, stage: PhotoStage): File =
        File(context.applicationContext.filesDir, "$ROOT_DIR/${safeId(docId)}/${stage.folder}").apply {
            mkdirs()
        }

    fun listPhotos(context: Context, docId: String, stage: PhotoStage): List<JobPhotoEntry> {
        if (docId.isBlank()) return emptyList()
        val dir = stageDir(context, docId, stage)
        return dir.listFiles()
            ?.filter { it.isFile && (it.name.endsWith(".jpg", true) || it.name.endsWith(".jpeg", true)) }
            ?.sortedByDescending { it.lastModified() }
            ?.map { JobPhotoEntry(file = it, stage = stage) }
            .orEmpty()
    }

    fun savePhotosFromUris(
        context: Context,
        docId: String,
        stage: PhotoStage,
        uris: List<Uri>
    ): Result<Int> = runCatching {
        require(docId.isNotBlank()) { "Save the document before attaching photos." }
        val appContext = context.applicationContext
        val dir = stageDir(appContext, docId, stage)
        val existingCount = listPhotos(appContext, docId, stage).size
        val remaining = (MAX_PHOTOS_PER_STAGE - existingCount).coerceAtLeast(0)
        if (remaining == 0) error("Limit reached ($MAX_PHOTOS_PER_STAGE ${stage.label.lowercase()} photos per job).")

        var saved = 0
        val baseTime = System.currentTimeMillis()
        for ((idx, uri) in uris.take(remaining).withIndex()) {
            val raw = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: continue
            val longest = max(raw.width, raw.height).coerceAtLeast(1)
            val scaled = if (longest > MAX_DIM_PX) {
                val scale = MAX_DIM_PX.toFloat() / longest.toFloat()
                Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                raw
            }
            val dest = File(dir, "${stage.folder}_${baseTime}_$idx.jpg")
            FileOutputStream(dest).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
            }
            if (scaled !== raw) raw.recycle()
            scaled.recycle()
            saved++
        }
        saved
    }

    fun decodeThumbnail(file: File, maxDim: Int = 360): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val longest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (longest / sampleSize > maxDim * 2) {
            sampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()

    fun deletePhoto(file: File): Boolean = runCatching { file.delete() }.getOrDefault(false)

    fun deleteAllPhotos(context: Context) {
        runCatching {
            val root = File(context.applicationContext.filesDir, ROOT_DIR)
            if (root.exists()) root.deleteRecursively()
        }
    }

    fun sharePhoto(context: Context, file: File, label: String): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, label)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Job Photo"))
    }
}
