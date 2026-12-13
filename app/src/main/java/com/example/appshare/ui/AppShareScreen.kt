package com.example.appshare.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.appshare.data.AppCategory
import com.example.appshare.data.AppInfo
import com.example.appshare.ui.components.AppCardItem
import com.example.appshare.ui.components.AppDetailBottomSheet
import com.example.appshare.ui.components.BackedUpCardItem
import com.example.appshare.ui.components.FilterChipBar
import com.example.appshare.ui.components.MultiSelectBar
import com.example.appshare.ui.components.OneUIHeader
import com.example.appshare.ui.components.SearchBarOneUI
import com.example.appshare.ui.components.SettingsBottomSheet
import com.example.appshare.ui.components.SortBottomSheet
import com.example.appshare.ui.components.ThemeBottomSheet
import com.example.appshare.ui.theme.AppShareTheme
import com.example.appshare.utils.fadingEdges
import com.example.appshare.utils.performOneUIFeedback

@Composable
fun AppShareScreen(
    viewModel: AppShareViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val apkPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val installIntent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(installIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "Opening APK installer...", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isHeaderCollapsed by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 60
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    AppShareTheme(themeMode = uiState.themeMode) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Header (Collapses when scrolling for Full Screen list experience!)
                    AnimatedVisibility(
                        visible = !isHeaderCollapsed,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        OneUIHeader(
                            totalAppsCount = uiState.totalAppCount,
                            userAppsCount = uiState.userAppCount,
                            systemAppsCount = uiState.systemAppCount,
                            totalStorageFormatted = uiState.totalStorageFormatted,
                            onRefresh = {
                                haptic.performOneUIFeedback()
                                viewModel.loadInstalledApps()
                                viewModel.loadBackedUpApks()
                            },
                            onOpenTheme = {
                                haptic.performOneUIFeedback()
                                viewModel.toggleThemeDialog(true)
                            },
                            onOpenSettings = {
                                haptic.performOneUIFeedback()
                                viewModel.toggleSettingsDialog(true)
                            }
                        )
                    }

                    // Search Bar with Sort Pill Button
                    SearchBarOneUI(
                        query = uiState.searchQuery,
                        onQueryChange = viewModel::onSearchQueryChanged,
                        selectedSortOption = uiState.selectedSortOption,
                        onOpenSortDialog = { viewModel.toggleSortDialog(true) }
                    )

                    // Filter Pill Tabs (User, System, Games, Backups, etc.)
                    FilterChipBar(
                        selectedCategory = uiState.selectedCategory,
                        onCategorySelected = viewModel::onCategorySelected,
                        totalCount = uiState.totalAppCount,
                        userCount = uiState.userAppCount,
                        systemCount = uiState.systemAppCount,
                        gamesCount = uiState.gamesAppCount,
                        backupsCount = uiState.backedUpApks.size
                    )

                    // Subheader showing app list count
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (uiState.selectedCategory == AppCategory.BACKUPS) {
                                "Backups (${uiState.filteredBackups.size})"
                            } else if (uiState.isMultiSelectMode) {
                                "${uiState.selectedPackageNames.size} Selected"
                            } else {
                                "Apps (${uiState.filteredApps.size})"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Text(
                            text = uiState.selectedSortOption.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }

                    // App List Body with silky-smooth Crossfade transitions
                    Crossfade(
                        targetState = Triple(
                            uiState.isLoading,
                            if (uiState.selectedCategory == AppCategory.BACKUPS) uiState.filteredBackups.isEmpty() else uiState.filteredApps.isEmpty(),
                            uiState.selectedCategory == AppCategory.BACKUPS
                        ),
                        modifier = Modifier
                            .fillMaxSize()
                            .weight(1f),
                        label = "AppListCrossfade"
                    ) { (isLoading, isEmpty, isBackupsTab) ->
                        when {
                            isLoading && !isBackupsTab -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = "Scanning installed applications...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            isEmpty -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Android,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                            modifier = Modifier.size(64.dp)
                                        )
                                        Spacer(modifier = Modifier.height(16.dp))
                                        Text(
                                            text = if (isBackupsTab) "No backup APKs found" else "No applications found",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = if (isBackupsTab) "Backed up APKs will appear from Downloads/AppShare" else "Try adjusting your search query or filter category",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            else -> {
                                com.example.appshare.utils.FadingLazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (isBackupsTab) {
                                        items(
                                            items = uiState.filteredBackups,
                                            key = { it.filePath },
                                            contentType = { "BackupCard" }
                                        ) { backup ->
                                            BackedUpCardItem(
                                                backup = backup,
                                                onInstall = { viewModel.installBackedUpApk(backup) },
                                                onShare = { viewModel.shareBackedUpApk(backup) },
                                                onDelete = { viewModel.deleteBackedUpApk(backup) }
                                            )
                                        }
                                    } else {
                                        items(
                                            items = uiState.filteredApps,
                                            key = { it.packageName },
                                            contentType = { "AppCard" }
                                        ) { appInfo ->
                                            val isSelected = uiState.selectedPackageNames.contains(appInfo.packageName)

                                            AppCardItem(
                                                appInfo = appInfo,
                                                isSelected = isSelected,
                                                isMultiSelectMode = uiState.isMultiSelectMode,
                                                onClick = {
                                                    if (uiState.isMultiSelectMode) {
                                                        viewModel.toggleAppSelection(appInfo.packageName)
                                                    } else {
                                                        viewModel.selectAppForDetail(appInfo)
                                                    }
                                                },
                                                onLongClick = {
                                                    viewModel.toggleAppSelection(appInfo.packageName)
                                                },
                                                onQuickShare = { viewModel.shareViaQuickShare(appInfo) },
                                                onDelete = { viewModel.uninstallApp(appInfo) }
                                            )
                                        }
                                    }

                                    item {
                                        Spacer(modifier = Modifier.height(88.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Plus (+) FAB to install a specific external APK file (Neutral light grey with black plus)
                FloatingActionButton(
                    onClick = {
                        haptic.performOneUIFeedback()
                        apkPickerLauncher.launch("*/*")
                    },
                    containerColor = Color(0xFFE8E8EC),
                    contentColor = Color.Black,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = if (uiState.isMultiSelectMode) 88.dp else 24.dp, end = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Install Custom APK",
                        tint = Color.Black,
                        modifier = Modifier.size(26.dp)
                    )
                }

                // Multi-Select Floating Action Bar
                MultiSelectBar(
                    selectedCount = uiState.selectedPackageNames.size,
                    onShareSelected = viewModel::shareSelectedApps,
                    onDeleteSelected = viewModel::uninstallSelectedApps,
                    onClose = viewModel::deselectAll,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )

                // APK Extraction Loading Overlay
                if (uiState.isExtractingApk) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.scrim
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 8.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Text(
                                        text = "Extracting APK files...",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Preparing secure file transfer",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // System App Uninstall Warning Dialog
        if (uiState.appPendingSystemUninstall != null) {
            val sysApp = uiState.appPendingSystemUninstall!!
            AlertDialog(
                onDismissRequest = viewModel::dismissSystemUninstallWarning,
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Warning",
                            tint = Color(0xFFFF3B30),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("System App Warning")
                    }
                },
                text = {
                    Text(
                        text = "You are about to uninstall or remove '${sysApp.appName}' (${sysApp.packageName}).\n\nRemoving pre-installed system applications can cause system instability, bootloops, or broken features. Proceed with caution.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            haptic.performOneUIFeedback()
                            viewModel.proceedSystemUninstall()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFF3B30),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Proceed")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            haptic.performOneUIFeedback()
                            viewModel.dismissSystemUninstallWarning()
                        }
                    ) {
                        Text("Cancel")
                    }
                },
                shape = RoundedCornerShape(24.dp),
                containerColor = MaterialTheme.colorScheme.surface
            )
        }

        // App Detail BottomSheet Modal
        uiState.selectedAppForDetail?.let { selectedApp ->
            AppDetailBottomSheet(
                appInfo = selectedApp,
                onDismiss = { viewModel.selectAppForDetail(null) },
                onShareApk = {
                    viewModel.selectAppForDetail(null)
                    viewModel.shareApk(selectedApp)
                },
                onQuickShare = {
                    viewModel.selectAppForDetail(null)
                    viewModel.shareViaQuickShare(selectedApp)
                },
                onBackupApk = {
                    viewModel.selectAppForDetail(null)
                    viewModel.backupApp(selectedApp)
                },
                onUninstall = { viewModel.uninstallApp(selectedApp) },
                onOpenApp = { viewModel.openApp(selectedApp) },
                onOpenSettings = { viewModel.openAppDetails(selectedApp) }
            )
        }

        // Sort BottomSheet Modal
        if (uiState.showSortDialog) {
            SortBottomSheet(
                selectedSortOption = uiState.selectedSortOption,
                onSortSelected = viewModel::onSortOptionSelected,
                onDismiss = { viewModel.toggleSortDialog(false) }
            )
        }

        // Theme Selection BottomSheet Modal
        if (uiState.showThemeDialog) {
            ThemeBottomSheet(
                selectedThemeMode = uiState.themeMode,
                onThemeSelected = viewModel::onThemeSelected,
                onDismiss = { viewModel.toggleThemeDialog(false) }
            )
        }

        // Settings / Dev Options Modal
        if (uiState.showSettingsDialog) {
            SettingsBottomSheet(
                forceDefaultIcons = uiState.forceDefaultIcons,
                onToggleForceDefaultIcons = viewModel::toggleForceDefaultIcons,
                onRunDiagnostic = {
                    viewModel.toggleSettingsDialog(false)
                    viewModel.runDiagnosticTest()
                },
                onTestSystemWarning = {
                    viewModel.toggleSettingsDialog(false)
                    viewModel.uninstallApp(
                        AppInfo(
                            appName = "Test System App",
                            packageName = "com.android.settings",
                            versionName = "15",
                            versionCode = 1,
                            apkPath = "",
                            apkSize = 1000L,
                            formattedSize = "1.0 MB",
                            firstInstallTime = 0L,
                            formattedInstallTime = "Today",
                            lastUpdateTime = 0L,
                            formattedLastUpdateTime = "Today",
                            isSystemApp = true,
                            category = AppCategory.SYSTEM,
                            categoryDisplayName = "System Apps",
                            targetSdkVersion = 35,
                            minSdkVersion = 24
                        )
                    )
                },
                onDismiss = { viewModel.toggleSettingsDialog(false) }
            )
        }
    }
}
