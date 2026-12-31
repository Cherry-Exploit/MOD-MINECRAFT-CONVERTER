package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.domain.ConversionMode
import com.example.ui.components.ConversionReportDialog
import com.example.ui.components.VoxelCyberBackground
import com.example.ui.screens.ConvertScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.MinecraftModConverterTheme
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.ConverterViewModel
import com.example.viewmodel.MainTab

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Initialize Firebase App Check with launch intent BEFORE Compose UI or ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable dark edge-to-edge system bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            MinecraftModConverterTheme {
                MinecraftModConverterApp()
            }
        }
    }
}

private data class NavItemSpec(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val navItems = listOf(
    NavItemSpec(MainTab.Home, "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_home"),
    NavItemSpec(MainTab.Convert, "Convert", Icons.Filled.SwapHoriz, Icons.Outlined.SwapHoriz, "nav_convert"),
    NavItemSpec(MainTab.Tools, "Tools", Icons.Filled.Build, Icons.Outlined.Build, "nav_tools"),
    NavItemSpec(MainTab.History, "History", Icons.Filled.History, Icons.Outlined.History, "nav_history"),
    NavItemSpec(MainTab.Settings, "Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

private data class PendingExportRequest(
    val sourcePath: String,
    val label: String
)

@Composable
private fun MinecraftModConverterApp(
    viewModel: ConverterViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val records by viewModel.historyRecords.collectAsStateWithLifecycle()
    val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()

    var pendingExport by remember { mutableStateOf<PendingExportRequest?>(null) }

    // Multi-file SAF document picker (zero broad storage permissions)
    val modPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addModFiles(uris)
        }
    }

    // Zero-permission Photo Picker for texture/image selection
    val texturePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            if (state.activeTab == MainTab.Tools) {
                viewModel.selectTextureFile(uri)
            } else {
                viewModel.addModFiles(listOf(uri))
            }
        }
    }

    // Zero-permission SAF CreateDocument for downloading converted .mcpack/.mcaddon/.zip/.png
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { destUri: Uri? ->
        val req = pendingExport
        if (destUri != null && req != null) {
            viewModel.exportFileToUri(req.sourcePath, destUri, req.label)
        }
        pendingExport = null
    }

    val launchExport: (String, String, String) -> Unit = { sourcePath, suggestedName, label ->
        pendingExport = PendingExportRequest(sourcePath, label)
        exportLauncher.launch(suggestedName)
    }

    val launchModPicker: () -> Unit = {
        modPickerLauncher.launch(arrayOf("*/*"))
    }

    val launchImagePicker: () -> Unit = {
        texturePickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    if (state.activeTab != MainTab.Home) {
        BackHandler {
            viewModel.selectTab(MainTab.Home)
        }
    }

    if (state.showReportDialog && state.activeReport != null) {
        ConversionReportDialog(
            report = state.activeReport!!,
            onDismiss = viewModel::dismissReportDialog
        )
    }

    VoxelCyberBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 720.dp

            if (isExpanded) {
                // Canonical Adaptive Layout with NavigationRail for tablets & foldables
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    NavigationRail(
                        containerColor = CarbonSurface.copy(alpha = 0.92f),
                        contentColor = NeonEmerald,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.padding(top = 12.dp))
                        navItems.forEach { item ->
                            val selected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(item.label, style = MaterialTheme.typography.labelSmall)
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = NeonEmerald,
                                    selectedTextColor = NeonEmerald,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(item.tag)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 920.dp)
                        ) {
                            FeedbackBanners(
                                errorBanner = state.errorBanner,
                                statusSnackbar = state.statusSnackbar,
                                onDismiss = viewModel::dismissBanner
                            )
                            ActiveScreenContent(
                                state = state,
                                settings = settings,
                                records = records,
                                stats = stats,
                                viewModel = viewModel,
                                onPickModFiles = launchModPicker,
                                onPickImage = launchImagePicker,
                                onExportFile = launchExport
                            )
                        }
                    }
                }
            } else {
                // Standard Compact Handheld Layout with M3 NavigationBar
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        NavigationBar(
                            containerColor = CarbonSurface.copy(alpha = 0.95f),
                            contentColor = NeonEmerald
                        ) {
                            navItems.forEach { item ->
                                val selected = state.activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            item.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = NeonEmerald,
                                        selectedTextColor = NeonEmerald,
                                        indicatorColor = EmeraldContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.tag)
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        FeedbackBanners(
                            errorBanner = state.errorBanner,
                            statusSnackbar = state.statusSnackbar,
                            onDismiss = viewModel::dismissBanner
                        )
                        ActiveScreenContent(
                            state = state,
                            settings = settings,
                            records = records,
                            stats = stats,
                            viewModel = viewModel,
                            onPickModFiles = launchModPicker,
                            onPickImage = launchImagePicker,
                            onExportFile = launchExport
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedbackBanners(
    errorBanner: String?,
    statusSnackbar: String?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(visible = !errorBanner.isNullOrBlank()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(14.dp),
            color = ErrorContainer
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    errorBanner.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = CoralError,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup pesan error", tint = CoralError, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
    AnimatedVisibility(visible = !statusSnackbar.isNullOrBlank() && errorBanner.isNullOrBlank()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable(onClick = onDismiss),
            shape = RoundedCornerShape(14.dp),
            color = EmeraldContainer
        ) {
            Row(
                modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    statusSnackbar.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonEmerald,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Tutup notifikasi", tint = NeonEmerald, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun ActiveScreenContent(
    state: com.example.viewmodel.ConverterUiState,
    settings: com.example.data.local.AppSettings,
    records: List<com.example.data.local.ConversionRecordEntity>,
    stats: com.example.data.local.DashboardStats,
    viewModel: ConverterViewModel,
    onPickModFiles: () -> Unit,
    onPickImage: () -> Unit,
    onExportFile: (String, String, String) -> Unit
) {
    when (state.activeTab) {
        MainTab.Home -> DashboardScreen(
            stats = stats,
            recentRecords = records,
            onStartMode = viewModel::navigateToConvertWithMode,
            onOpenTab = viewModel::selectTab,
            onOpenTool = viewModel::openTool,
            onOpenRecord = viewModel::openHistoryReport
        )

        MainTab.Convert -> ConvertScreen(
            state = state,
            maxUploadMb = settings.maxUploadMb,
            onPickModFiles = onPickModFiles,
            onPickImage = onPickImage,
            onRemoveFile = viewModel::removeModFile,
            onClearFiles = viewModel::clearSelectedFiles,
            onSelectMode = viewModel::setConversionMode,
            onSelectTargetVersion = viewModel::setTargetVersion,
            onCustomVersionChange = viewModel::setCustomVersion,
            onStartConversion = viewModel::startConversion,
            onViewReport = viewModel::openReportDialog,
            onExportFile = onExportFile,
            onImportToMinecraft = viewModel::importToMinecraft,
            onShareFile = viewModel::shareOutputFile
        )

        MainTab.Tools -> ToolsScreen(
            state = state,
            records = records,
            onOpenTool = viewModel::openTool,
            onBackToHub = viewModel::backFromTool,
            onPickModFiles = onPickModFiles,
            onPickTextureImage = onPickImage,
            onRunAutoRepair = { viewModel.startConversion(ConversionMode.AUTO_REPAIR) },
            onRunAiAnalysis = viewModel::runAiModAnalysis,
            onSelectFormatTarget = viewModel::setFormatTarget,
            onRunFormatConvert = { viewModel.startConversion(ConversionMode.FORMAT_CONVERT) },
            onSelectTextureSize = viewModel::setTextureTargetSize,
            onConvertTexture = viewModel::convertSelectedTexture,
            onExportFile = onExportFile,
            onImportToMinecraft = viewModel::importToMinecraft,
            onSelectEditorEntry = viewModel::selectEditorEntry,
            onEditorTextChange = viewModel::updateEditorContent,
            onEditorAiFix = viewModel::aiRepairCurrentEditorFile,
            onOpenRecordReport = viewModel::openHistoryReport
        )

        MainTab.History -> HistoryScreen(
            records = records,
            onOpenReport = viewModel::openHistoryReport,
            onExportFile = onExportFile,
            onImportToMinecraft = viewModel::importToMinecraft,
            onDeleteRecord = viewModel::deleteHistoryRecord,
            onClearAll = viewModel::clearAllHistory
        )

        MainTab.Settings -> SettingsScreen(
            settings = settings,
            onMaxUploadMbChange = viewModel::updateMaxUploadMb,
            onAiDeepConversionChange = viewModel::updateAiDeepConversion,
            onAutoRepairChange = viewModel::updateAutoRepair,
            onAutoCleanupChange = viewModel::updateAutoCleanup,
            onPixelArtFilterChange = viewModel::updatePixelArtFilter,
            onDefaultFormatChange = viewModel::updateDefaultFormat
        )
    }
}
