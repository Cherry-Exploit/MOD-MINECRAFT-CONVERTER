package com.example.domain

import android.net.Uri

enum class ConversionMode(val label: String, val shortLabel: String) {
    JAVA_TO_BEDROCK("JAVA TO BEDROCK", "Java → Bedrock"),
    BEDROCK_TO_JAVA("BEDROCK TO JAVA", "Bedrock → Java"),
    AUTO_REPAIR("AI MOD REPAIR", "Auto Repair"),
    FORMAT_CONVERT("FORMAT CONVERTER", "Format Convert")
}

enum class FormatTarget(val display: String, val extension: String, val description: String) {
    JAR_TO_BEDROCK_PROJECT("JAR → Bedrock Project", "zip", "Convert Java JAR structure to BP + RP project archive"),
    ZIP_TO_MCPACK("ZIP → MCPACK", "mcpack", "Validate & package resource/behavior pack as .mcpack"),
    ADDON_TO_MCADDON("Folder/ZIP → MCADDON", "mcaddon", "Bundle BP + RP packs into installable .mcaddon"),
    MCPACK_TO_ZIP("MCPACK → ZIP", "zip", "Unwrap & validate .mcpack into standard ZIP"),
    MCADDON_TO_ZIP("MCADDON → ZIP", "zip", "Unwrap & validate .mcaddon into standard ZIP"),
    ZIP_TO_JAVA_PROJECT("ZIP → Java Project", "zip", "Generate Fabric/Forge project skeleton from pack ZIP")
}

enum class DetectedPlatform(val label: String) {
    JAVA_FABRIC("Java Edition (Fabric)"),
    JAVA_FORGE("Java Edition (Forge)"),
    JAVA_NEOFORGE("Java Edition (NeoForge)"),
    JAVA_RESOURCE_PACK("Java Resource Pack"),
    BEDROCK_ADDON("Bedrock Add-On (BP + RP)"),
    BEDROCK_BEHAVIOR("Bedrock Behavior Pack"),
    BEDROCK_RESOURCE("Bedrock Resource Pack"),
    ASSET_ONLY("Asset / Media File"),
    UNKNOWN("Unrecognized Archive")
}

enum class ValidationStatus(val label: String) {
    PASS("PASS"),
    PARTIAL("PARTIAL"),
    FAILED("FAILED")
}

enum class StageStatus {
    PENDING, ACTIVE, DONE, WARNING, FAILED
}

data class ConversionStageState(
    val index: Int,
    val title: String,
    val status: StageStatus = StageStatus.PENDING,
    val detail: String = ""
)

data class SelectedModFile(
    val id: String,
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val extension: String,
    val inspectionStatus: String = "Pending scan",
    val isSupported: Boolean = true,
    val isRejected: Boolean = false,
    val rejectReason: String? = null,
    val uploadProgress: Float = 1f,
    val cachedPath: String? = null
)

data class ModInventory(
    val modName: String = "Unknown Mod",
    val modId: String = "custom_mod",
    val modVersion: String = "1.0.0",
    val platform: DetectedPlatform = DetectedPlatform.UNKNOWN,
    val detectedMinecraftVersion: String = "Unknown",
    val totalFiles: Int = 0,
    val totalUncompressedBytes: Long = 0,
    val items: List<String> = emptyList(),
    val blocks: List<String> = emptyList(),
    val entities: List<String> = emptyList(),
    val recipes: List<String> = emptyList(),
    val lootTables: List<String> = emptyList(),
    val models: List<String> = emptyList(),
    val animations: List<String> = emptyList(),
    val textures: List<String> = emptyList(),
    val sounds: List<String> = emptyList(),
    val scripts: List<String> = emptyList(),
    val javaClasses: List<String> = emptyList(),
    val jsonFiles: List<String> = emptyList(),
    val brokenJsonFiles: List<String> = emptyList(),
    val dependencies: List<String> = emptyList(),
    val missingReferences: List<String> = emptyList(),
    val hasManifest: Boolean = false,
    val hasPackMcmeta: Boolean = false,
    val securityWarnings: List<String> = emptyList()
)

data class VersionCompatibilityResult(
    val sourceVersion: String,
    val targetVersion: String,
    val status: ValidationStatus,
    val isVerified: Boolean,
    val targetPackFormat: Int?,
    val targetMinEngineVersion: List<Int>?,
    val summary: String,
    val breakingChanges: List<String>,
    val dependencyNotes: List<String>
)

data class ConversionReport(
    val jobId: String,
    val sourceModName: String,
    val sourcePlatform: String,
    val sourceVersion: String,
    val targetVersion: String,
    val mode: String,
    val outputFileName: String,
    val outputFormat: String,
    val outputSizeBytes: Long,
    val totalSourceFiles: Int,
    val convertedFilesCount: Int,
    val repairedFilesCount: Int,
    val incompatibleCount: Int,
    val validationStatus: ValidationStatus,
    val items: List<String>,
    val blocks: List<String>,
    val entities: List<String>,
    val textures: List<String>,
    val scripts: List<String>,
    val dependencies: List<String>,
    val compatibleFeatures: List<String>,
    val incompatibleFeatures: List<String>,
    val repairedIssues: List<String>,
    val validationChecks: List<String>,
    val aiNotes: String,
    val mcpackPath: String? = null,
    val mcaddonPath: String? = null,
    val zipPath: String? = null,
    val projectZipPath: String? = null
)

data class TextureAnalysis(
    val fileName: String,
    val width: Int,
    val height: Int,
    val hasAlpha: Boolean,
    val isPng: Boolean,
    val isPowerOfTwo: Boolean,
    val isSquare: Boolean,
    val sizeBytes: Long,
    val statusNote: String,
    val sourcePath: String? = null
)

data class EditableModEntry(
    val relativePath: String,
    val content: String,
    val isJson: Boolean,
    val isValidJson: Boolean,
    val validationError: String? = null
)

object SupportedFormats {
    val extensions = setOf(
        "jar", "zip", "mcpack", "mcaddon", "mcworld", "mcproject",
        "json", "mcmeta", "png", "tga", "ogg", "fsb", "js", "ts", "mcfunction"
    )

    val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "tga")

    val presetVersions = listOf(
        "1.20.1",
        "1.20.4",
        "1.21",
        "1.21.50",
        "1.21.60",
        "1.21.80",
        "1.26.50",
        "Custom Version"
    )

    fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format("%.2f MB", mb)
        return String.format("%.2f GB", mb / 1024.0)
    }
}
