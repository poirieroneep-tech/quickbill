package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SignatureRecord(
    val bitmap: Bitmap,
    val signerName: String,
    val signedDate: String
)

object SignatureManager {
    private const val DIR_NAME = "signatures"

    private fun safeId(docId: String): String =
        docId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "draft" }

    private fun sigDir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    private fun pngFile(context: Context, docId: String): File =
        File(sigDir(context), "sig_${safeId(docId)}.png")

    private fun metaFile(context: Context, docId: String): File =
        File(sigDir(context), "sig_${safeId(docId)}.meta")

    fun hasSignature(context: Context, docId: String): Boolean =
        docId.isNotBlank() && pngFile(context, docId).exists()

    fun saveSignature(
        context: Context,
        docId: String,
        signerName: String,
        bitmap: Bitmap
    ): Result<SignatureRecord> = runCatching {
        require(docId.isNotBlank()) { "Document must be saved before signing." }
        val cleanName = signerName.trim().take(100)
        val dateStr = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
        FileOutputStream(pngFile(context, docId)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        metaFile(context, docId).writeText("$cleanName\n$dateStr")
        SignatureRecord(bitmap = bitmap, signerName = cleanName, signedDate = dateStr)
    }

    fun loadSignature(context: Context, docId: String): SignatureRecord? {
        if (docId.isBlank()) return null
        val png = pngFile(context, docId)
        if (!png.exists()) return null
        val bitmap = runCatching { BitmapFactory.decodeFile(png.absolutePath) }.getOrNull() ?: return null
        val lines = runCatching { metaFile(context, docId).readLines() }.getOrDefault(emptyList())
        val name = lines.getOrNull(0).orEmpty()
        val date = lines.getOrNull(1).orEmpty().ifBlank {
            SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(png.lastModified()))
        }
        return SignatureRecord(bitmap = bitmap, signerName = name, signedDate = date)
    }

    fun deleteSignature(context: Context, docId: String) {
        if (docId.isBlank()) return
        runCatching { pngFile(context, docId).delete() }
        runCatching { metaFile(context, docId).delete() }
    }

    fun deleteAllSignatures(context: Context) {
        runCatching {
            val dir = File(context.applicationContext.filesDir, DIR_NAME)
            if (dir.exists()) dir.deleteRecursively()
        }
    }
}
