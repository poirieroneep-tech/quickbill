package com.example.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.io.File

object LocalDataCleaner {
    private const val SUBS_URL = "https://play.google.com/store/account/subscriptions"

    /**
     * Erases all locally stored user files: custom business logo, homeowner
     * e-signatures, before/after jobsite photos, and generated PDF/CSV exports.
     */
    fun clearAllLocalUserData(context: Context) {
        val appContext = context.applicationContext
        runCatching { LogoManager.deleteLogo(appContext) }
        runCatching { SignatureManager.deleteAllSignatures(appContext) }
        runCatching { JobPhotoManager.deleteAllPhotos(appContext) }

        listOf("invoices", "exports").forEach { dirName ->
            runCatching {
                val filesDir = File(appContext.filesDir, dirName)
                if (filesDir.exists()) filesDir.deleteRecursively()
                val cacheDir = File(appContext.cacheDir, dirName)
                if (cacheDir.exists()) cacheDir.deleteRecursively()
            }
        }
    }

    /**
     * Safely opens Google Play's subscriptions management page so users can
     * review or cancel active QuickBill Pro subscriptions.
     */
    fun openPlaySubscriptions(context: Context): Result<Unit> = runCatching {
        val pkg = context.packageName
        val uri = Uri.parse("$SUBS_URL?package=$pkg")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openExternalUrl(context: Context, url: String): Result<Unit> = runCatching {
        require(url.startsWith("https://")) { "Invalid URL" }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
