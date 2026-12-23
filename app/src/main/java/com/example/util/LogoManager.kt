package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object LogoManager {
    private const val LOGO_FILE_NAME = "business_logo.png"
    private const val MAX_DIM_PX = 256

    private fun logoFile(context: Context): File =
        File(context.applicationContext.filesDir, LOGO_FILE_NAME)

    fun hasLogo(context: Context): Boolean = logoFile(context).exists()

    fun loadLogoBitmap(context: Context): Bitmap? {
        val file = logoFile(context)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    fun saveLogoFromUri(context: Context, uri: Uri): Result<Bitmap> = runCatching {
        val appContext = context.applicationContext
        val raw = appContext.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: error("Unable to open selected image.")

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

        FileOutputStream(logoFile(appContext)).use { out ->
            scaled.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        if (scaled !== raw) raw.recycle()
        scaled
    }

    fun deleteLogo(context: Context) {
        val file = logoFile(context)
        if (file.exists()) file.delete()
    }
}
