package com.example.appshare.data

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppRepository(private val context: Context) {

    private val packageManager: PackageManager = context.packageManager
    private val dateFormat = SimpleDateFormat("MMM dd, yy", Locale.getDefault())

    suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val packages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getInstalledPackages(PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstalledPackages(0)
        }

        val appList = mutableListOf<AppInfo>()

        for (pkg in packages) {
            val appInfo = pkg.applicationInfo ?: continue

            val appName = try {
                appInfo.loadLabel(packageManager).toString()
            } catch (e: Exception) {
                pkg.packageName
            }

            val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

            val apkFile = File(appInfo.publicSourceDir ?: appInfo.sourceDir)
            val apkSize = if (apkFile.exists()) apkFile.length() else 0L
            val formattedSize = formatFileSize(apkSize)

            val firstInstallTime = pkg.firstInstallTime
            val lastUpdateTime = pkg.lastUpdateTime

            val formattedInstallTime = dateFormat.format(Date(firstInstallTime))
            val formattedLastUpdateTime = dateFormat.format(Date(lastUpdateTime))

            val category = determineCategory(appInfo, pkg.packageName, isSystemApp)
            val categoryDisplayName = category.label

            val versionName = pkg.versionName ?: "1.0"
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkg.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkg.versionCode.toLong()
            }

            val targetSdk = appInfo.targetSdkVersion
            val minSdk = appInfo.minSdkVersion

            appList.add(
                AppInfo(
                    appName = appName,
                    packageName = pkg.packageName,
                    versionName = versionName,
                    versionCode = versionCode,
                    apkPath = appInfo.sourceDir,
                    apkSize = apkSize,
                    formattedSize = formattedSize,
                    firstInstallTime = firstInstallTime,
                    formattedInstallTime = formattedInstallTime,
                    lastUpdateTime = lastUpdateTime,
                    formattedLastUpdateTime = formattedLastUpdateTime,
                    isSystemApp = isSystemApp,
                    category = category,
                    categoryDisplayName = categoryDisplayName,
                    targetSdkVersion = targetSdk,
                    minSdkVersion = minSdk
                )
            )
        }

        appList
    }

    private fun determineCategory(
        appInfo: ApplicationInfo,
        packageName: String,
        isSystemApp: Boolean
    ): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_GAME -> return AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_VIDEO,
                ApplicationInfo.CATEGORY_IMAGE -> return AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL -> return AppCategory.SOCIAL
                ApplicationInfo.CATEGORY_MAPS,
                ApplicationInfo.CATEGORY_NEWS,
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return AppCategory.PRODUCTIVITY
            }
        }

        val pkgLower = packageName.lowercase()
        return when {
            pkgLower.contains("game") || pkgLower.contains("play") || pkgLower.contains("puzzle") ||
                    pkgLower.contains("arcade") || pkgLower.contains("racing") -> AppCategory.GAMES

            pkgLower.contains("whatsapp") || pkgLower.contains("instagram") || pkgLower.contains("facebook") ||
                    pkgLower.contains("twitter") || pkgLower.contains("telegram") || pkgLower.contains("social") ||
                    pkgLower.contains("messenger") || pkgLower.contains("chat") || pkgLower.contains("tiktok") -> AppCategory.SOCIAL

            pkgLower.contains("youtube") || pkgLower.contains("music") || pkgLower.contains("video") ||
                    pkgLower.contains("media") || pkgLower.contains("camera") || pkgLower.contains("gallery") ||
                    pkgLower.contains("player") || pkgLower.contains("audio") || pkgLower.contains("spotify") -> AppCategory.MEDIA

            pkgLower.contains("tool") || pkgLower.contains("util") || pkgLower.contains("clean") ||
                    pkgLower.contains("file") || pkgLower.contains("manager") || pkgLower.contains("calculator") ||
                    pkgLower.contains("clock") || pkgLower.contains("setting") -> AppCategory.TOOLS

            pkgLower.contains("office") || pkgLower.contains("doc") || pkgLower.contains("note") ||
                    pkgLower.contains("pdf") || pkgLower.contains("mail") || pkgLower.contains("calendar") ||
                    pkgLower.contains("work") || pkgLower.contains("keep") -> AppCategory.PRODUCTIVITY

            isSystemApp -> AppCategory.SYSTEM
            else -> AppCategory.USER
        }
    }

    private fun formatFileSize(size: Long): String {
        if (size <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (Math.log10(size.toDouble()) / Math.log10(1024.0)).toInt()
        val clampedGroup = digitGroups.coerceIn(0, units.size - 1)
        val value = size / Math.pow(1024.0, clampedGroup.toDouble())
        return String.format(Locale.getDefault(), "%.1f %s", value, units[clampedGroup])
    }
}
