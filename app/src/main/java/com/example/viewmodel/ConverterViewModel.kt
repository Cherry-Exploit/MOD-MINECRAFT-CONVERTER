package com.example.viewmodel

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiModEngine
import com.example.data.ConversionReportSerializer
import com.example.data.local.AppSettings
import com.example.data.local.ConversionDatabase
import com.example.data.local.ConversionRecordEntity
import com.example.data.local.DashboardStats
import com.example.data.local.HistoryRepository
import com.example.data.local.SettingsRepository
import com.example.domain.ConversionMode
import com.example.domain.ConversionReport
import com.example.domain.ConversionStageState
import com.example.domain.EditableModEntry
import com.example.domain.FormatTarget
import com.example.domain.ModInventory
import com.example.domain.SelectedModFile
import com.example.domain.SupportedFormats
import com.example.domain.TextureAnalysis
import com.example.domain.VersionCompatibilityResult
import com.example.engine.FileExportHelper
import com.example.engine.ModArchiveEngine
import com.example.engine.ModConversionPipeline
import com.example.engine.TextureConverterEngine
import com.example.engine.VersionCompatibilityEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

private const val TAG = "ConverterViewModel"

sealed interface MainTab {
    data object Home : MainTab
    data object Convert : MainTab
    data object Tools : MainTab
    data object History : MainTab
    data object Settings : MainTab
}

sealed interface ToolSubScreen {
    data object Hub : ToolSubScreen
    data object Repair : ToolSubScreen
    data object Analyzer : ToolSubScreen
    data object FormatConverter : ToolSubScreen
    data object TextureConverter : ToolSubScreen
    data object ModEditor : ToolSubScreen
    data object DownloadCenter : ToolSubScreen
}

sealed interface AnalyzerAiState {
    data object Idle : AnalyzerAiState
    data object Loading : AnalyzerAiState
    data class Streaming(val text: String) : AnalyzerAiState
    data class Done(val text: String) : AnalyzerAiState
    data class Error(val message: String) : AnalyzerAiState
}

data class ConverterUiState(
    val activeTab: MainTab = MainTab.Home,
    val activeTool: ToolSubScreen = ToolSubScreen.Hub,
    val selectedFiles: List<SelectedModFile> = emptyList(),
    val mode: ConversionMode = ConversionMode.JAVA_TO_BEDROCK,
    val sourceVersion: String = "Auto-Detect",
    val targetVersion: String = "1.21.50",
    val customVersionText: String = "",
    val selectedFormatTarget: FormatTarget = FormatTarget.ADDON_TO_MCADDON,
    val inspectedInventory: ModInventory? = null,
    val isInspecting: Boolean = false,
    val compatibilityResult: VersionCompatibilityResult? = null,
    val isConverting: Boolean = false,
    val stages: List<ConversionStageState> = emptyList(),
    val progressPercent: Int = 0,
    val currentProcessingFile: String = "",
    val etaSeconds: Int? = null,
    val processLogs: List<String> = emptyList(),
    val activeReport: ConversionReport? = null,
    val showReportDialog: Boolean = false,
    val errorBanner: String? = null,
    val statusSnackbar: String? = null,
    // AI Analyzer state
    val analyzerAiState: AnalyzerAiState = AnalyzerAiState.Idle,
    // Texture Converter state
    val textureInputFile: SelectedModFile? = null,
    val textureAnalysis: TextureAnalysis? = null,
    val textureTargetSize: Int = 64,
    val textureConvertedPath: String? = null,
    val isConvertingTexture: Boolean = false,
    // Mod Editor state
    val editorEntries: List<EditableModEntry> = emptyList(),
    val selectedEditorEntry: EditableModEntry? = null,
    val isEditorAiFixing: Boolean = false
)

class ConverterViewModel(application: Application) : AndroidViewModel(application) {
    private val db = ConversionDatabase.getInstance(application)
    private val historyRepo = HistoryRepository(db.conversionDao())
    private val settingsRepo = SettingsRepository(application)
    private val aiModEngine = AiModEngine()
    private val pipeline = ModConversionPipeline(application, aiModEngine)

    val settings: StateFlow<AppSettings> = settingsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val historyRecords: StateFlow<List<ConversionRecordEntity>> = historyRepo.allRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<DashboardStats> = historyRepo.stats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    private val _uiState = MutableStateFlow(ConverterUiState(stages = pipeline.initialStages()))
    val uiState: StateFlow<ConverterUiState> = _uiState.asStateFlow()

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun openTool(tool: ToolSubScreen) {
        _uiState.update { it.copy(activeTab = MainTab.Tools, activeTool = tool) }
    }

    fun backFromTool() {
        _uiState.update { it.copy(activeTool = ToolSubScreen.Hub) }
    }

    fun navigateToConvertWithMode(mode: ConversionMode) {
        _uiState.update { it.copy(activeTab = MainTab.Convert, mode = mode) }
        refreshCompatibility()
    }

    fun dismissBanner() {
        _uiState.update { it.copy(errorBanner = null, statusSnackbar = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(statusSnackbar = msg) }
    }

    fun setConversionMode(mode: ConversionMode) {
        _uiState.update { it.copy(mode = mode) }
        refreshCompatibility()
    }

    fun setSourceVersion(version: String) {
        _uiState.update { it.copy(sourceVersion = version) }
        refreshCompatibility()
    }

    fun setTargetVersion(version: String) {
        _uiState.update { it.copy(targetVersion = version) }
        refreshCompatibility()
    }

    fun setCustomVersion(custom: String) {
        _uiState.update {
            it.copy(
                customVersionText = custom,
                targetVersion = if (custom.isNotBlank()) custom.trim() else it.targetVersion
            )
        }
        refreshCompatibility()
    }

    fun setFormatTarget(target: FormatTarget) {
        _uiState.update { it.copy(selectedFormatTarget = target) }
    }

    fun addModFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val maxBytes = settings.value.maxUploadMb.toLong() * 1024L * 1024L
        val context = getApplication<Application>()

        viewModelScope.launch {
            val newEntries = withContext(Dispatchers.IO) {
                uris.map { uri ->
                    val info = ModArchiveEngine.queryUriMetadata(context, uri)
                    val extSupported = info.extension in SupportedFormats.extensions || info.extension in SupportedFormats.imageExtensions
                    val tooLarge = info.sizeBytes > maxBytes
                    SelectedModFile(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        name = info.name,
                        sizeBytes = info.sizeBytes,
                        extension = info.extension.ifEmpty { "bin" },
                        inspectionStatus = when {
                            tooLarge -> "Ditolak (> ${settings.value.maxUploadMb} MB)"
                            !extSupported -> "Format tidak didukung"
                            else -> "Siap dipindai"
                        },
                        isSupported = extSupported,
                        isRejected = tooLarge || !extSupported,
                        rejectReason = when {
                            tooLarge -> "Ukuran file melebihi batas maksimal ${settings.value.maxUploadMb} MB."
                            !extSupported -> "Format .${info.extension} tidak didukung."
                            else -> null
                        }
                    )
                }
            }

            _uiState.update { state ->
                val combined = (state.selectedFiles + newEntries).distinctBy { it.uri.toString() }
                state.copy(selectedFiles = combined, activeReport = null)
            }

            val accepted = newEntries.filter { !it.isRejected }
            if (accepted.isNotEmpty()) {
                inspectPrimaryModFile(accepted.first())
            }
            val rejectedCount = newEntries.count { it.isRejected }
            if (rejectedCount > 0) {
                _uiState.update {
                    it.copy(errorBanner = "$rejectedCount file ditolak karena melebihi batas ${settings.value.maxUploadMb} MB atau format tidak didukung.")
                }
            }
        }
    }

    fun removeModFile(id: String) {
        _uiState.update { state ->
            val updated = state.selectedFiles.filterNot { it.id == id }
            state.copy(
                selectedFiles = updated,
                inspectedInventory = if (updated.isEmpty()) null else state.inspectedInventory,
                compatibilityResult = if (updated.isEmpty()) null else state.compatibilityResult
            )
        }
    }

    fun clearSelectedFiles() {
        _uiState.update {
            it.copy(
                selectedFiles = emptyList(),
                inspectedInventory = null,
                compatibilityResult = null,
                editorEntries = emptyList(),
                selectedEditorEntry = null
            )
        }
    }

    private fun inspectPrimaryModFile(modFile: SelectedModFile) {
        val context = getApplication<Application>()
        val maxBytes = settings.value.maxUploadMb.toLong() * 1024L * 1024L

        viewModelScope.launch {
            _uiState.update { it.copy(isInspecting = true, errorBanner = null) }
            try {
                val (inventory, editorList) = withContext(Dispatchers.IO) {
                    val tempRoot = File(context.cacheDir, "inspect_${System.currentTimeMillis()}").apply { mkdirs() }
                    try {
                        val safeFile = File(tempRoot, modFile.name.replace(Regex("[^a-zA-Z0-9._\\-]"), "_"))
                        ModArchiveEngine.copyUriToStaging(context, modFile.uri, safeFile, maxBytes) {}
                        val extractDir = File(tempRoot, "extracted").apply { mkdirs() }
                        if (modFile.extension in setOf("jar", "zip", "mcpack", "mcaddon", "mcworld", "mcproject")) {
                            ModArchiveEngine.safeExtractArchive(safeFile, extractDir, maxBytes * 2)
                        } else {
                            safeFile.copyTo(File(extractDir, safeFile.name), overwrite = true)
                        }
                        val inv = ModArchiveEngine.analyzeWorkspace(extractDir, modFile.name)

                        // Load real editable JSON/script entries for Mod Editor
                        val editable = extractDir.walkTopDown()
                            .filter { f ->
                                f.isFile && f.length() < 80_000 &&
                                    f.extension.lowercase() in setOf("json", "mcmeta", "js", "ts", "mcfunction", "toml")
                            }
                            .take(25)
                            .map { f ->
                                val rel = f.relativeTo(extractDir).path.replace('\\', '/')
                                val txt = runCatching { f.readText(Charsets.UTF_8) }.getOrDefault("")
                                val isJson = f.extension.lowercase() in setOf("json", "mcmeta")
                                val validJson = if (isJson) ModArchiveEngine.isValidJsonString(txt) else true
                                EditableModEntry(
                                    relativePath = rel,
                                    content = txt,
                                    isJson = isJson,
                                    isValidJson = validJson,
                                    validationError = if (isJson && !validJson) "Sintaks JSON tidak valid" else null
                                )
                            }
                            .toList()

                        Pair(inv, editable)
                    } finally {
                        runCatching { tempRoot.deleteRecursively() }
                    }
                }

                _uiState.update { state ->
                    val updatedFiles = state.selectedFiles.map { f ->
                        if (f.id == modFile.id) f.copy(inspectionStatus = "Teranalisis: ${inventory.platform.label}")
                        else f
                    }
                    state.copy(
                        selectedFiles = updatedFiles,
                        inspectedInventory = inventory,
                        isInspecting = false,
                        editorEntries = editorList,
                        selectedEditorEntry = editorList.firstOrNull(),
                        analyzerAiState = AnalyzerAiState.Idle
                    )
                }
                refreshCompatibility()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Inspection failed", e)
                _uiState.update { state ->
                    val updatedFiles = state.selectedFiles.map { f ->
                        if (f.id == modFile.id) f.copy(inspectionStatus = "Gagal memindai")
                        else f
                    }
                    state.copy(
                        selectedFiles = updatedFiles,
                        isInspecting = false,
                        errorBanner = "Gagal memeriksa file: ${e.localizedMessage ?: e.javaClass.simpleName}"
                    )
                }
            }
        }
    }

    fun refreshCompatibility() {
        val state = _uiState.value
        val srcVer = if (state.sourceVersion == "Auto-Detect") {
            state.inspectedInventory?.detectedMinecraftVersion ?: "Unknown"
        } else {
            state.sourceVersion
        }
        val targetVer = if (state.targetVersion == "Custom Version") {
            state.customVersionText.ifBlank { "1.21.50" }
        } else {
            state.targetVersion
        }
        val compat = VersionCompatibilityEngine.checkCompatibility(
            sourceVersion = srcVer,
            targetVersion = targetVer,
            mode = state.mode,
            dependencies = state.inspectedInventory?.dependencies.orEmpty()
        )
        _uiState.update { it.copy(compatibilityResult = compat) }
    }

    fun startConversion(overrideMode: ConversionMode? = null) {
        val state = _uiState.value
        val validFiles = state.selectedFiles.filter { !it.isRejected }
        if (validFiles.isEmpty()) {
            _uiState.update { it.copy(errorBanner = "Pilih minimal satu file mod Minecraft yang valid terlebih dahulu.") }
            return
        }
        if (state.isConverting) return

        val effectiveMode = overrideMode ?: state.mode
        val effectiveTarget = if (state.targetVersion == "Custom Version") {
            state.customVersionText.trim().ifBlank { "1.21.50" }
        } else {
            state.targetVersion
        }

        _uiState.update {
            it.copy(
                activeTab = MainTab.Convert,
                mode = effectiveMode,
                isConverting = true,
                stages = pipeline.initialStages(),
                progressPercent = 0,
                currentProcessingFile = validFiles.first().name,
                etaSeconds = null,
                processLogs = listOf("[START] Mode=${effectiveMode.label} | Target=MC $effectiveTarget | Files=${validFiles.size}"),
                activeReport = null,
                errorBanner = null
            )
        }

        viewModelScope.launch {
            try {
                val report = pipeline.runPipeline(
                    selectedFiles = validFiles,
                    mode = effectiveMode,
                    targetVersion = effectiveTarget,
                    sourceVersionOverride = state.sourceVersion,
                    formatTarget = if (effectiveMode == ConversionMode.FORMAT_CONVERT) state.selectedFormatTarget else null,
                    settings = settings.value
                ) { update ->
                    _uiState.update { curr ->
                        val nextLogs = if (!update.logLine.isNullOrBlank()) {
                            (curr.processLogs + update.logLine).takeLast(80)
                        } else {
                            curr.processLogs
                        }
                        curr.copy(
                            stages = update.stages,
                            progressPercent = update.overallPercent,
                            currentProcessingFile = update.currentFile,
                            etaSeconds = update.etaSeconds,
                            processLogs = nextLogs
                        )
                    }
                }

                // Persist real record in Room database
                val entity = ConversionRecordEntity(
                    jobId = report.jobId,
                    sourceFileName = validFiles.first().name,
                    outputFileName = report.outputFileName,
                    outputFormat = report.outputFormat,
                    mode = report.mode,
                    sourceVersion = report.sourceVersion,
                    targetVersion = report.targetVersion,
                    validationStatus = report.validationStatus.name,
                    convertedFilesCount = report.convertedFilesCount,
                    repairedFilesCount = report.repairedFilesCount,
                    incompatibleCount = report.incompatibleCount,
                    outputSizeBytes = report.outputSizeBytes,
                    mcpackPath = report.mcpackPath,
                    mcaddonPath = report.mcaddonPath,
                    zipPath = report.zipPath,
                    projectZipPath = report.projectZipPath,
                    reportJson = ConversionReportSerializer.toJson(report)
                )
                historyRepo.saveRecord(entity)

                _uiState.update {
                    it.copy(
                        isConverting = false,
                        progressPercent = 100,
                        activeReport = report,
                        statusSnackbar = "Selesai! ${report.outputFileName} siap diunduh (${report.validationStatus.label})."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Pipeline failed", e)
                _uiState.update { curr ->
                    curr.copy(
                        isConverting = false,
                        errorBanner = "Konversi gagal: ${e.localizedMessage ?: e.javaClass.simpleName}",
                        processLogs = curr.processLogs + "[ERROR] ${e.localizedMessage ?: e.javaClass.simpleName}"
                    )
                }
            }
        }
    }

    fun openReportDialog(report: ConversionReport) {
        _uiState.update { it.copy(activeReport = report, showReportDialog = true) }
    }

    fun dismissReportDialog() {
        _uiState.update { it.copy(showReportDialog = false) }
    }

    fun openHistoryReport(record: ConversionRecordEntity) {
        val parsed = ConversionReportSerializer.fromJson(record.reportJson)
        if (parsed != null) {
            _uiState.update { it.copy(activeReport = parsed, showReportDialog = true) }
        } else {
            _uiState.update { it.copy(errorBanner = "Detail laporan tidak tersedia untuk entri ini.") }
        }
    }

    fun deleteHistoryRecord(record: ConversionRecordEntity) {
        viewModelScope.launch {
            historyRepo.deleteRecord(record)
            _uiState.update { it.copy(statusSnackbar = "Riwayat '${record.outputFileName}' dihapus.") }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepo.clearAll(File(getApplication<Application>().filesDir, "outputs"))
            _uiState.update { it.copy(statusSnackbar = "Semua riwayat dan file hasil sementara telah dibersihkan.") }
        }
    }

    // AI Mod Analyzer (real Firebase AI Logic streaming)
    fun runAiModAnalysis() {
        val inv = _uiState.value.inspectedInventory
        if (inv == null) {
            _uiState.update { it.copy(errorBanner = "Upload file mod terlebih dahulu sebelum menjalankan AI Mod Analyzer.") }
            return
        }
        val target = _uiState.value.targetVersion
        _uiState.update { it.copy(analyzerAiState = AnalyzerAiState.Loading) }

        viewModelScope.launch {
            try {
                val result = aiModEngine.analyzeModStream(inv, target) { streamed ->
                    _uiState.update { it.copy(analyzerAiState = AnalyzerAiState.Streaming(streamed)) }
                }
                if (result.isNotBlank()) {
                    _uiState.update { it.copy(analyzerAiState = AnalyzerAiState.Done(result)) }
                } else {
                    _uiState.update { it.copy(analyzerAiState = AnalyzerAiState.Error("AI mengembalikan respons kosong.")) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI analysis failed", e)
                _uiState.update {
                    it.copy(
                        analyzerAiState = AnalyzerAiState.Error(
                            e.localizedMessage ?: "Gagal menghubungi Firebase AI Logic."
                        )
                    )
                }
            }
        }
    }

    // Texture Converter
    fun selectTextureFile(uri: Uri) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            try {
                val (selected, analysis) = withContext(Dispatchers.IO) {
                    val info = ModArchiveEngine.queryUriMetadata(context, uri)
                    val outDir = File(context.filesDir, "textures").apply { mkdirs() }
                    val localCopy = File(outDir, "src_${info.name.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")}")
                    ModArchiveEngine.copyUriToStaging(context, uri, localCopy, 50L * 1024 * 1024) {}
                    val texAnalysis = TextureConverterEngine.analyzeTexture(localCopy)
                    val modFile = SelectedModFile(
                        id = UUID.randomUUID().toString(),
                        uri = uri,
                        name = info.name,
                        sizeBytes = localCopy.length(),
                        extension = info.extension,
                        cachedPath = localCopy.absolutePath
                    )
                    Pair(modFile, texAnalysis)
                }
                _uiState.update {
                    it.copy(
                        textureInputFile = selected,
                        textureAnalysis = analysis,
                        textureConvertedPath = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorBanner = "Gagal membaca texture: ${e.localizedMessage}") }
            }
        }
    }

    fun setTextureTargetSize(px: Int) {
        _uiState.update { it.copy(textureTargetSize = px) }
    }

    fun convertSelectedTexture() {
        val srcPath = _uiState.value.textureInputFile?.cachedPath
        if (srcPath.isNullOrBlank()) {
            _uiState.update { it.copy(errorBanner = "Pilih file texture terlebih dahulu.") }
            return
        }
        val size = _uiState.value.textureTargetSize
        val pixelArt = settings.value.textureFilterPixelArt

        _uiState.update { it.copy(isConvertingTexture = true) }
        viewModelScope.launch {
            try {
                val (outPath, newAnalysis) = withContext(Dispatchers.IO) {
                    val src = File(srcPath)
                    val outDir = File(getApplication<Application>().filesDir, "textures").apply { mkdirs() }
                    val outFile = File(outDir, "${src.nameWithoutExtension}_${size}x${size}.png")
                    val analyzed = TextureConverterEngine.convertAndResizeToPng(src, outFile, size, pixelArt)
                    Pair(outFile.absolutePath, analyzed)
                }
                _uiState.update {
                    it.copy(
                        isConvertingTexture = false,
                        textureAnalysis = newAnalysis,
                        textureConvertedPath = outPath,
                        statusSnackbar = "Texture berhasil dikonversi ke ${size}×${size} PNG (transparansi terjaga)."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isConvertingTexture = false,
                        errorBanner = "Gagal mengonversi texture: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    // Mod Editor
    fun selectEditorEntry(entry: EditableModEntry) {
        _uiState.update { it.copy(selectedEditorEntry = entry) }
    }

    fun updateEditorContent(newContent: String) {
        _uiState.update { state ->
            val current = state.selectedEditorEntry ?: return@update state
            val valid = if (current.isJson) ModArchiveEngine.isValidJsonString(newContent) else true
            val updated = current.copy(
                content = newContent,
                isValidJson = valid,
                validationError = if (current.isJson && !valid) "Sintaks JSON tidak valid" else null
            )
            state.copy(
                selectedEditorEntry = updated,
                editorEntries = state.editorEntries.map { if (it.relativePath == updated.relativePath) updated else it }
            )
        }
    }

    fun aiRepairCurrentEditorFile() {
        val current = _uiState.value.selectedEditorEntry ?: return
        if (_uiState.value.isEditorAiFixing) return
        _uiState.update { it.copy(isEditorAiFixing = true) }

        viewModelScope.launch {
            try {
                val res = aiModEngine.repairFileContent(
                    relativePath = current.relativePath,
                    brokenContent = current.content,
                    platformLabel = _uiState.value.inspectedInventory?.platform?.label ?: "Minecraft Mod",
                    targetVersion = _uiState.value.targetVersion
                )
                updateEditorContent(res.fixedContent)
                _uiState.update {
                    it.copy(
                        isEditorAiFixing = false,
                        statusSnackbar = "AI Fix selesai: ${res.summary}"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isEditorAiFixing = false,
                        errorBanner = "AI Repair gagal: ${e.localizedMessage}"
                    )
                }
            }
        }
    }

    // Export / Import helpers
    fun exportFileToUri(sourcePath: String, destUri: Uri, label: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                FileExportHelper.copyOutputToDestinationUri(getApplication(), sourcePath, destUri)
            }
            result.onSuccess { bytes ->
                _uiState.update { it.copy(statusSnackbar = "$label tersimpan (${SupportedFormats.formatBytes(bytes)}).") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorBanner = "Gagal menyimpan $label: ${err.localizedMessage}") }
            }
        }
    }

    fun importToMinecraft(filePath: String) {
        FileExportHelper.launchImportToMinecraft(getApplication(), filePath)
            .onSuccess { note -> _uiState.update { it.copy(statusSnackbar = note) } }
            .onFailure { err -> _uiState.update { it.copy(errorBanner = "Tidak dapat membuka Minecraft: ${err.localizedMessage}") } }
    }

    fun shareOutputFile(filePath: String) {
        FileExportHelper.shareFile(getApplication(), filePath)
            .onFailure { err -> _uiState.update { it.copy(errorBanner = "Gagal berbagi file: ${err.localizedMessage}") } }
    }

    // Settings mutators
    fun updateMaxUploadMb(mb: Int) = viewModelScope.launch { settingsRepo.setMaxUploadMb(mb) }
    fun updateAiDeepConversion(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAiDeepConversion(enabled) }
    fun updateAutoRepair(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoRepair(enabled) }
    fun updateAutoCleanup(enabled: Boolean) = viewModelScope.launch { settingsRepo.setAutoCleanup(enabled) }
    fun updatePixelArtFilter(enabled: Boolean) = viewModelScope.launch { settingsRepo.setPixelArtFilter(enabled) }
    fun updateDefaultFormat(format: String) = viewModelScope.launch { settingsRepo.setDefaultOutputFormat(format) }
}
