package com.example.appshare.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.appshare.data.AppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ApkSharer {

    suspend fun prepareApkUri(context: Context, appInfo: AppInfo): Uri? = withContext(Dispatchers.IO) {
        try {
            val sourceFile = File(appInfo.apkPath)
            if (!sourceFile.exists()) return@withContext null

            val apkDir = File(context.cacheDir, "apks").apply {
                if (!exists()) mkdirs()
            }

            val safeName = appInfo.appName.replace(Regex("[^a-zA-Z0-9_]"), "_")
            val targetFile = File(apkDir, "${safeName}_v${appInfo.versionName}.apk")

            if (!targetFile.exists() || targetFile.length() != sourceFile.length()) {
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
            }

            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                targetFile
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun backupApkToDownloads(context: Context, appInfo: AppInfo): Boolean = withContext(Dispatchers.IO) {
        try {
            val sourceFile = File(appInfo.apkPath)
            if (!sourceFile.exists()) return@withContext false

            val safeName = appInfo.appName.replace(Regex("[^a-zA-Z0-9_]"), "_")
            val fileName = "${safeName}_v${appInfo.versionName}.apk"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/vnd.android.package-archive")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/AppShare")
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { output ->
                        FileInputStream(sourceFile).use { input ->
                            input.copyTo(output)
                        }
                    }
                    return@withContext true
                }
                false
            } else {
                val downloadsDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AppShare").apply {
                    if (!exists()) mkdirs()
                }
                val destFile = File(downloadsDir, fileName)
                FileInputStream(sourceFile).use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                }
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun shareApk(context: Context, appInfo: AppInfo) {
        val uri = prepareApkUri(context, appInfo)
        if (uri == null) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Could not extract APK file", Toast.LENGTH_SHORT).show()
            }
            return
        }

        withContext(Dispatchers.Main) {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${appInfo.appName} APK")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Sharing ${appInfo.appName} (v${appInfo.versionName}) APK file via AppShare."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share ${appInfo.appName} APK via")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    suspend fun shareMultipleApks(context: Context, appInfos: List<AppInfo>) {
        val uris = ArrayList<Uri>()
        for (app in appInfos) {
            val uri = prepareApkUri(context, app)
            if (uri != null) {
                uris.add(uri)
            }
        }

        if (uris.isEmpty()) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Could not extract selected APK files", Toast.LENGTH_SHORT).show()
            }
            return
        }

        withContext(Dispatchers.Main) {
            val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "application/vnd.android.package-archive"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                putExtra(Intent.EXTRA_SUBJECT, "${uris.size} APK Files")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Sharing ${uris.size} APK files via AppShare."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "Share ${uris.size} APKs via")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        }
    }

    suspend fun shareViaQuickShare(context: Context, appInfo: AppInfo) {
        val uri = prepareApkUri(context, appInfo)
        if (uri == null) {
            withContext(Dispatchers.Main) {
                Toast.makeText(context, "Could not extract APK file", Toast.LENGTH_SHORT).show()
            }
            return
        }

        withContext(Dispatchers.Main) {
            val quickSharePackages = listOf(
                "com.samsung.android.app.sharelive", // Samsung Quick Share
                "com.google.android.gms"            // Android Quick Share / Nearby Share
            )

            var targetPackage: String? = null
            for (pkg in quickSharePackages) {
                if (isPackageInstalled(context, pkg)) {
                    targetPackage = pkg
                    break
                }
            }

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/vnd.android.package-archive"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "${appInfo.appName} APK")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (targetPackage != null) {
                    setPackage(targetPackage)
                }
            }

            try {
                shareIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(shareIntent)
            } catch (_: Exception) {
                val chooser = Intent.createChooser(shareIntent, "Quick Share ${appInfo.appName}")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        }
    }

    fun uninstallApp(context: Context, packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Failed to launch uninstaller", Toast.LENGTH_SHORT).show()
        }
    }

    fun openApp(context: Context, packageName: String) {
        try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            } else {
                Toast.makeText(context, "App cannot be opened directly", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Failed to open app", Toast.LENGTH_SHORT).show()
        }
    }

    fun openAppDetails(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Failed to open settings", Toast.LENGTH_SHORT).show()
        }
    }

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}
