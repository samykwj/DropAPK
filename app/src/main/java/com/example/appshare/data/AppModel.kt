package com.example.appshare.data

enum class AppCategory(val id: String, val label: String) {
    USER("user", "User Apps"),
    SYSTEM("system", "System Apps"),
    GAMES("games", "Games"),
    SOCIAL("social", "Social & Messaging"),
    TOOLS("tools", "Tools & Utilities"),
    PRODUCTIVITY("productivity", "Productivity"),
    MEDIA("media", "Media & Audio"),
    OTHER("other", "Other Apps"),
    BACKUPS("backups", "Backups"),
    ALL("all", "All Apps")
}

enum class SortOption(val label: String) {
    NAME_ASC("Name (A - Z)"),
    NAME_DESC("Name (Z - A)"),
    SIZE_DESC("Size (Largest first)"),
    SIZE_ASC("Size (Smallest first)"),
    UPDATE_DATE_DESC("Recently Updated"),
    INSTALL_DATE_DESC("Recently Installed")
}

data class AppInfo(
    val appName: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val apkPath: String,
    val apkSize: Long,
    val formattedSize: String,
    val firstInstallTime: Long,
    val formattedInstallTime: String,
    val lastUpdateTime: Long,
    val formattedLastUpdateTime: String,
    val isSystemApp: Boolean,
    val category: AppCategory,
    val categoryDisplayName: String,
    val targetSdkVersion: Int,
    val minSdkVersion: Int
)
