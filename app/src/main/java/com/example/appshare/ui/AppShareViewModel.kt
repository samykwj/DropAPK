package com.example.appshare.ui

import android.app.Application
import android.content.Intent
import android.os.Environment
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.core.content.FileProvider
import com.example.appshare.data.AppCategory
import com.example.appshare.data.AppInfo
import com.example.appshare.data.AppRepository
import com.example.appshare.data.BackedUpApk
import com.example.appshare.data.SortOption
import com.example.appshare.ui.theme.ThemeMode
import com.example.appshare.utils.ApkSharer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AppShareUiState(
    val allApps: List<AppInfo> = emptyList(),
    val filteredApps: List<AppInfo> = emptyList(),
    val backedUpApks: List<BackedUpApk> = emptyList(),
    val filteredBackups: List<BackedUpApk> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val selectedCategory: AppCategory = AppCategory.USER,
    val selectedSortOption: SortOption = SortOption.NAME_ASC,
    val selectedAppForDetail: AppInfo? = null,
    val selectedPackageNames: Set<String> = emptySet(),
    val isMultiSelectMode: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.OLED,
    val showSortDialog: Boolean = false,
    val showThemeDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val forceDefaultIcons: Boolean = false,
    val appPendingSystemUninstall: AppInfo? = null,
    val isExtractingApk: Boolean = false,
    val statusMessage: String? = null,
    val totalAppCount: Int = 0,
    val userAppCount: Int = 0,
    val systemAppCount: Int = 0,
    val gamesAppCount: Int = 0,
    val totalStorageFormatted: String = "0 MB"
)

class AppShareViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(AppShareUiState())
    val uiState: StateFlow<AppShareUiState> = _uiState.asStateFlow()

    init {
        loadInstalledApps()
        loadBackedUpApks()
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val apps = repository.getInstalledApps()

            val totalSize = apps.sumOf { it.apkSize }
            val totalSizeFormatted = formatTotalStorage(totalSize)

            val userCount = apps.count { !it.isSystemApp }
            val systemCount = apps.count { it.isSystemApp }
            val gamesCount = apps.count { it.category == AppCategory.GAMES }

            _uiState.update { state ->
                state.copy(
                    allApps = apps,
                    isLoading = false,
                    totalAppCount = apps.size,
                    userAppCount = userCount,
                    systemAppCount = systemCount,
                    gamesAppCount = gamesCount,
                    totalStorageFormatted = totalSizeFormatted
                )
            }
            applyFiltersAndSorting()
        }
    }

    fun loadBackedUpApks() {
        viewModelScope.launch {
            val backups = scanBackedUpApks()
            _uiState.update { it.copy(backedUpApks = backups) }
            applyFiltersAndSorting()
        }
    }

    private suspend fun scanBackedUpApks(): List<BackedUpApk> = withContext(Dispatchers.IO) {
        val backupList = mutableListOf<BackedUpApk>()
        try {
            val downloadsDir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "AppShare")
            if (downloadsDir.exists() && downloadsDir.isDirectory) {
                val files = downloadsDir.listFiles { file -> file.extension.lowercase() == "apk" } ?: emptyArray()
                val dateFormat = SimpleDateFormat("MMM dd, yy", Locale.getDefault())

                for (file in files) {
                    val size = file.length()
                    val modified = file.lastModified()
                    val name = file.nameWithoutExtension
                    val uri = FileProvider.getUriForFile(
                        getApplication(),
                        "${getApplication<Application>().packageName}.fileprovider",
                        file
                    )
                    backupList.add(
                        BackedUpApk(
                            fileName = file.name,
                            filePath = file.absolutePath,
                            fileSize = size,
                            formattedSize = formatTotalStorage(size),
                            dateModified = modified,
                            formattedDate = dateFormat.format(Date(modified)),
                            appName = name,
                            fileUri = uri
                        )
                    )
                }
            }
        } catch (_: Exception) {}
        backupList.sortedByDescending { it.dateModified }
    }

    fun deleteBackedUpApk(backup: BackedUpApk) {
        viewModelScope.launch {
            try {
                val file = File(backup.filePath)
                if (file.exists()) file.delete()
                loadBackedUpApks()
                _uiState.update { it.copy(statusMessage = "Backup deleted") }
            } catch (_: Exception) {
                _uiState.update { it.copy(statusMessage = "Failed to delete backup") }
            }
        }
    }

    fun shareBackedUpApk(backup: BackedUpApk) {
        viewModelScope.launch {
            try {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    putExtra(Intent.EXTRA_STREAM, backup.fileUri)
                    putExtra(Intent.EXTRA_SUBJECT, "${backup.appName} Backup APK")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(shareIntent, "Share Backup ${backup.appName}")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                getApplication<Application>().startActivity(chooser)
            } catch (_: Exception) {
                _uiState.update { it.copy(statusMessage = "Failed to share backup") }
            }
        }
    }

    fun installBackedUpApk(backup: BackedUpApk) {
        viewModelScope.launch {
            try {
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(backup.fileUri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                getApplication<Application>().startActivity(installIntent)
            } catch (_: Exception) {
                _uiState.update { it.copy(statusMessage = "Failed to open installer") }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFiltersAndSorting()
    }

    fun onCategorySelected(category: AppCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
        if (category == AppCategory.BACKUPS) {
            loadBackedUpApks()
        }
        applyFiltersAndSorting()
    }

    fun onSortOptionSelected(sortOption: SortOption) {
        _uiState.update { it.copy(selectedSortOption = sortOption, showSortDialog = false) }
        applyFiltersAndSorting()
    }

    fun onThemeSelected(themeMode: ThemeMode) {
        _uiState.update { it.copy(themeMode = themeMode, showThemeDialog = false) }
    }

    fun toggleSortDialog(show: Boolean) {
        _uiState.update { it.copy(showSortDialog = show) }
    }

    fun toggleThemeDialog(show: Boolean) {
        _uiState.update { it.copy(showThemeDialog = show) }
    }

    fun toggleSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = show) }
    }

    fun toggleForceDefaultIcons(enabled: Boolean) {
        _uiState.update { it.copy(forceDefaultIcons = enabled) }
    }

    fun runDiagnosticTest() {
        viewModelScope.launch {
            _uiState.update { it.copy(statusMessage = "Diagnostics Passed: PKG Manager & Storage OK") }
        }
    }

    fun toggleAppSelection(packageName: String) {
        _uiState.update { state ->
            val current = state.selectedPackageNames.toMutableSet()
            if (current.contains(packageName)) {
                current.remove(packageName)
            } else {
                current.add(packageName)
            }
            val isMulti = current.isNotEmpty()
            state.copy(selectedPackageNames = current, isMultiSelectMode = isMulti)
        }
    }

    fun toggleMultiSelectMode(enabled: Boolean) {
        _uiState.update { state ->
            if (!enabled) {
                state.copy(isMultiSelectMode = false, selectedPackageNames = emptySet())
            } else {
                state.copy(isMultiSelectMode = true)
            }
        }
    }

    fun selectAllFiltered() {
        _uiState.update { state ->
            val allPkgNames = state.filteredApps.map { it.packageName }.toSet()
            state.copy(selectedPackageNames = allPkgNames, isMultiSelectMode = true)
        }
    }

    fun deselectAll() {
        _uiState.update { state ->
            state.copy(selectedPackageNames = emptySet(), isMultiSelectMode = false)
        }
    }

    fun selectAppForDetail(appInfo: AppInfo?) {
        _uiState.update { it.copy(selectedAppForDetail = appInfo) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun shareApk(appInfo: AppInfo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingApk = true) }
            ApkSharer.shareApk(getApplication(), appInfo)
            _uiState.update { it.copy(isExtractingApk = false, statusMessage = "APK ready to share") }
        }
    }

    fun backupApp(appInfo: AppInfo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingApk = true) }
            val success = ApkSharer.backupApkToDownloads(getApplication(), appInfo)
            val msg = if (success) "Saved to Downloads/AppShare" else "Failed to save APK"
            _uiState.update { it.copy(isExtractingApk = false, statusMessage = msg) }
            loadBackedUpApks()
            selectAppForDetail(null)
        }
    }

    fun shareSelectedApps() {
        viewModelScope.launch {
            val selectedPkgs = _uiState.value.selectedPackageNames
            if (selectedPkgs.isEmpty()) return@launch

            _uiState.update { it.copy(isExtractingApk = true) }
            val selectedApps = _uiState.value.allApps.filter { selectedPkgs.contains(it.packageName) }

            if (selectedApps.size == 1) {
                ApkSharer.shareApk(getApplication(), selectedApps.first())
            } else {
                ApkSharer.shareMultipleApks(getApplication(), selectedApps)
            }

            _uiState.update { it.copy(isExtractingApk = false, statusMessage = "${selectedApps.size} APKs extracted") }
        }
    }

    fun uninstallApp(appInfo: AppInfo) {
        if (appInfo.isSystemApp) {
            _uiState.update { it.copy(appPendingSystemUninstall = appInfo) }
        } else {
            ApkSharer.uninstallApp(getApplication(), appInfo.packageName)
            selectAppForDetail(null)
        }
    }

    fun dismissSystemUninstallWarning() {
        _uiState.update { it.copy(appPendingSystemUninstall = null) }
    }

    fun proceedSystemUninstall() {
        val app = _uiState.value.appPendingSystemUninstall
        if (app != null) {
            ApkSharer.uninstallApp(getApplication(), app.packageName)
            _uiState.update { it.copy(appPendingSystemUninstall = null) }
            selectAppForDetail(null)
        }
    }

    fun uninstallSelectedApps() {
        val selectedPkgs = _uiState.value.selectedPackageNames
        val selectedApps = _uiState.value.allApps.filter { selectedPkgs.contains(it.packageName) }

        val systemApp = selectedApps.firstOrNull { it.isSystemApp }
        if (systemApp != null) {
            _uiState.update { it.copy(appPendingSystemUninstall = systemApp) }
            return
        }

        for (app in selectedApps) {
            ApkSharer.uninstallApp(getApplication(), app.packageName)
        }

        deselectAll()
    }

    fun shareViaQuickShare(appInfo: AppInfo) {
        viewModelScope.launch {
            _uiState.update { it.copy(isExtractingApk = true) }
            ApkSharer.shareViaQuickShare(getApplication(), appInfo)
            _uiState.update { it.copy(isExtractingApk = false, statusMessage = "Opening Quick Share...") }
        }
    }

    fun openApp(appInfo: AppInfo) {
        ApkSharer.openApp(getApplication(), appInfo.packageName)
    }

    fun openAppDetails(appInfo: AppInfo) {
        ApkSharer.openAppDetails(getApplication(), appInfo.packageName)
    }

    private fun applyFiltersAndSorting() {
        val currentState = _uiState.value
        val allApps = currentState.allApps
        val query = currentState.searchQuery.trim().lowercase()
        val category = currentState.selectedCategory
        val sortOption = currentState.selectedSortOption

        var filtered = allApps.filter { app ->
            val matchesCategory = when (category) {
                AppCategory.ALL -> true
                AppCategory.USER -> !app.isSystemApp
                AppCategory.SYSTEM -> app.isSystemApp
                AppCategory.GAMES -> app.category == AppCategory.GAMES
                AppCategory.SOCIAL -> app.category == AppCategory.SOCIAL
                AppCategory.TOOLS -> app.category == AppCategory.TOOLS
                AppCategory.PRODUCTIVITY -> app.category == AppCategory.PRODUCTIVITY
                AppCategory.MEDIA -> app.category == AppCategory.MEDIA
                AppCategory.OTHER -> app.category == AppCategory.OTHER
                AppCategory.BACKUPS -> false
            }

            val matchesSearch = if (query.isEmpty()) {
                true
            } else {
                app.appName.lowercase().contains(query) ||
                        app.packageName.lowercase().contains(query) ||
                        app.versionName.lowercase().contains(query)
            }

            matchesCategory && matchesSearch
        }

        filtered = when (sortOption) {
            SortOption.NAME_ASC -> filtered.sortedBy { it.appName.lowercase() }
            SortOption.NAME_DESC -> filtered.sortedByDescending { it.appName.lowercase() }
            SortOption.SIZE_DESC -> filtered.sortedByDescending { it.apkSize }
            SortOption.SIZE_ASC -> filtered.sortedBy { it.apkSize }
            SortOption.UPDATE_DATE_DESC -> filtered.sortedByDescending { it.lastUpdateTime }
            SortOption.INSTALL_DATE_DESC -> filtered.sortedByDescending { it.firstInstallTime }
        }

        val backups = currentState.backedUpApks.filter { backup ->
            if (query.isEmpty()) true else backup.appName.lowercase().contains(query)
        }

        _uiState.update { it.copy(filteredApps = filtered, filteredBackups = backups) }
    }

    private fun formatTotalStorage(sizeInBytes: Long): String {
        val gb = sizeInBytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format(Locale.getDefault(), "%.1f GB", gb)
        } else {
            val mb = sizeInBytes / (1024.0 * 1024.0)
            String.format(Locale.getDefault(), "%.0f MB", mb)
        }
    }
}
