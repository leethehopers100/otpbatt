package com.example.util

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import java.util.Locale

data class ApkShareInfo(
    val fileName: String,
    val fileSizeBytes: Long,
    val hasSplitApks: Boolean
)

object ApkShareHelper {

    private const val APK_PASSWORD_SHA256 =
        "a288002406050037106dbcad158f2176eafccffcfeddfb7e0f895e9ed047155d"

    fun verifyApkPassword(input: String): Boolean {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.trim().toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return hex == APK_PASSWORD_SHA256
    }

    fun defaultApkFileName(context: Context): String {
        val versionName = readVersionName(context)
        val safeVersion = versionName.replace(Regex("[^A-Za-z0-9._-]"), "_")
        return "PB-v$safeVersion.apk"
    }

    suspend fun shareAppApk(context: Context): Result<ApkShareInfo> = runCatching {
        val (uri, info) = prepareCachedApk(context)

        val candidates = listOf("application/octet-stream", "*/*")
        var launched = false
        var lastError: Throwable? = null

        for (mimeType in candidates) {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, info.fileName)
                clipData = ClipData.newUri(context.contentResolver, info.fileName, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share ${info.fileName}").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            try {
                context.startActivity(chooser)
                launched = true
                break
            } catch (e: ActivityNotFoundException) {
                lastError = e
            }
        }

        if (!launched) {
            throw ActivityNotFoundException(
                "No app available to share files. Try Save APK instead."
            ).apply {
                if (lastError != null) initCause(lastError)
            }
        }
        info
    }

    private suspend fun prepareCachedApk(context: Context): Pair<Uri, ApkShareInfo> =
        withContext(Dispatchers.IO) {
            val appInfo = context.applicationInfo
            val sourceApk = File(appInfo.sourceDir)
            require(sourceApk.exists() && sourceApk.canRead()) {
                "Unable to access the installed app APK file."
            }

            val fileName = defaultApkFileName(context)
            val exportDir = File(context.cacheDir, "shared_apk").apply {
                if (!exists()) mkdirs()
                listFiles()?.forEach { oldFile ->
                    if (oldFile.isFile && oldFile.name.endsWith(".apk")) {
                        oldFile.delete()
                    }
                }
            }

            val targetApk = File(exportDir, fileName)
            sourceApk.inputStream().use { input ->
                targetApk.outputStream().use { output ->
                    input.copyTo(output)
                }
            }

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetApk
            )

            val hasSplits = !appInfo.splitSourceDirs.isNullOrEmpty()
            uri to ApkShareInfo(fileName, targetApk.length(), hasSplits)
        }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.0f KB", kb)
        val mb = kb / 1024.0
        return String.format(Locale.US, "%.1f MB", mb)
    }

    private fun readVersionName(context: Context): String = runCatching {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        info.versionName?.takeIf { it.isNotBlank() } ?: "1.0"
    }.getOrDefault("1.0")
}
