package com.example.engine

import android.content.Context
import android.util.Log
import com.example.ai.AiModEngine
import com.example.data.local.AppSettings
import com.example.domain.ConversionMode
import com.example.domain.ConversionReport
import com.example.domain.ConversionStageState
import com.example.domain.FormatTarget
import com.example.domain.ModInventory
import com.example.domain.SelectedModFile
import com.example.domain.StageStatus
import com.example.domain.SupportedFormats
import com.example.domain.ValidationStatus
import com.example.domain.VersionCompatibilityResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private const val TAG = "ModConversionPipeline"

data class PipelineProgressUpdate(
    val stages: List<ConversionStageState>,
    val overallPercent: Int,
    val currentFile: String,
    val logLine: String?,
    val etaSeconds: Int?
)

class ModConversionPipeline(
    private val context: Context,
    private val aiModEngine: AiModEngine
) {
    private val stageTitles = listOf(
        "Uploading Files",
        "Extracting Mod",
        "Analyzing Structure",
        "Detecting Version",
        "Checking Compatibility",
        "Converting Assets",
        "Converting Scripts",
        "Repairing Errors",
        "Validating Output",
        "Packaging Output"
    )

    fun initialStages(): List<ConversionStageState> =
        stageTitles.mapIndexed { idx, title -> ConversionStageState(idx, title) }

    suspend fun runPipeline(
        selectedFiles: List<SelectedModFile>,
        mode: ConversionMode,
        targetVersion: String,
        sourceVersionOverride: String?,
        formatTarget: FormatTarget?,
        settings: AppSettings,
        onProgress: (PipelineProgressUpdate) -> Unit
    ): ConversionReport = withContext(Dispatchers.IO) {
        val jobId = "mc_${System.currentTimeMillis()}"
        val startMs = System.currentTimeMillis()
        val stagingRoot = File(context.cacheDir, "jobs/$jobId").apply { mkdirs() }
        val inputDir = File(stagingRoot, "input").apply { mkdirs() }
        val workDir = File(stagingRoot, "work").apply { mkdirs() }
        val outputBuildDir = File(stagingRoot, "build").apply { mkdirs() }
        val outputDir = File(context.filesDir, "outputs/$jobId").apply { mkdirs() }

        val stages = initialStages().toMutableList()
        val maxBytes = settings.maxUploadMb.toLong() * 1024L * 1024L

        fun emit(stageIdx: Int, status: StageStatus, percent: Int, file: String, log: String?, detail: String = "") {
            stages[stageIdx] = stages[stageIdx].copy(status = status, detail = detail)
            val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000.0).coerceAtLeast(0.5)
            val eta = if (percent in 5..98) ((elapsedSec / (percent / 100.0)) - elapsedSec).toInt().coerceAtLeast(1) else null
            onProgress(PipelineProgressUpdate(stages.toList(), percent.coerceIn(0, 100), file, log, eta))
        }

        val repairedIssues = mutableListOf<String>()
        val compatibleFeatures = mutableListOf<String>()
        val incompatibleFeatures = mutableListOf<String>()
        val validationChecks = mutableListOf<String>()
        var convertedCount = 0
        var aiNotes = ""

        try {
            // 1. Uploading / Staging Files
            emit(0, StageStatus.ACTIVE, 5, "", "Memulai staging ${selectedFiles.size} file ke ruang kerja terisolasi...")
            val stagedFiles = mutableListOf<File>()
            selectedFiles.forEachIndexed { idx, modFile ->
                val safeName = modFile.name.replace(Regex("[^a-zA-Z0-9._\\-]"), "_")
                val dest = File(inputDir, safeName)
                val pct = 5 + ((idx.toFloat() / selectedFiles.size.coerceAtLeast(1)) * 10).toInt()
                ModArchiveEngine.copyUriToStaging(context, modFile.uri, dest, maxBytes) { filePct ->
                    emit(0, StageStatus.ACTIVE, (pct + filePct * 2).toInt(), modFile.name, null, "${(filePct * 100).toInt()}%")
                }
                stagedFiles.add(dest)
                emit(0, StageStatus.ACTIVE, pct + 2, modFile.name, "Staged: ${modFile.name} (${SupportedFormats.formatBytes(dest.length())})")
            }
            emit(0, StageStatus.DONE, 15, "", "Semua file berhasil divalidasi dan disiapkan.", "${stagedFiles.size} file")

            // 2. Extracting Mod
            emit(1, StageStatus.ACTIVE, 18, "", "Mengekstrak arsip dengan proteksi ZIP Bomb & Zip Slip...")
            var extractedTotal = 0
            stagedFiles.forEach { file ->
                val ext = file.extension.lowercase()
                if (ext in setOf("jar", "zip", "mcpack", "mcaddon", "mcworld", "mcproject")) {
                    val subDir = File(workDir, file.nameWithoutExtension)
                    val entries = ModArchiveEngine.safeExtractArchive(file, subDir, maxTotalBytes = maxBytes * 2) { name, count ->
                        if (count % 25 == 0) {
                            emit(1, StageStatus.ACTIVE, 20, name, null, "$count entries")
                        }
                    }
                    extractedTotal += entries.size
                    emit(1, StageStatus.ACTIVE, 24, file.name, "Extracted ${entries.size} entries from ${file.name}")
                } else {
                    val copyDest = File(workDir, file.name)
                    file.copyTo(copyDest, overwrite = true)
                    extractedTotal++
                    emit(1, StageStatus.ACTIVE, 24, file.name, "Copied raw asset: ${file.name}")
                }
            }
            emit(1, StageStatus.DONE, 27, "", "Ekstraksi aman selesai (tidak ada bytecode yang dieksekusi).", "$extractedTotal file")

            // 3. Analyzing Structure
            emit(2, StageStatus.ACTIVE, 30, "", "Memindai struktur folder, manifest, item, block, entity, resep, texture, & script...")
            val inventory: ModInventory = ModArchiveEngine.analyzeWorkspace(
                rootDir = workDir,
                fallbackName = selectedFiles.firstOrNull()?.name ?: "converted_mod"
            )
            emit(
                2,
                StageStatus.DONE,
                38,
                inventory.modName,
                "Terdeteksi: ${inventory.platform.label} | ${inventory.items.size} items, ${inventory.blocks.size} blocks, ${inventory.entities.size} entities, ${inventory.textures.size} textures, ${inventory.scripts.size} scripts, ${inventory.javaClasses.size} java classes.",
                "${inventory.totalFiles} file"
            )
            inventory.securityWarnings.forEach { incompatibleFeatures.add(it) }

            // 4. Detecting Version
            val detectedVer = if (!sourceVersionOverride.isNullOrBlank() && sourceVersionOverride != "Auto-Detect") {
                sourceVersionOverride
            } else {
                inventory.detectedMinecraftVersion
            }
            emit(
                3,
                StageStatus.DONE,
                45,
                inventory.modName,
                "Versi sumber: $detectedVer → Target: $targetVersion",
                detectedVer
            )

            // 5. Checking Compatibility
            emit(4, StageStatus.ACTIVE, 48, "", "Memeriksa kompatibilitas versi & dependency...")
            val compat: VersionCompatibilityResult = VersionCompatibilityEngine.checkCompatibility(
                sourceVersion = detectedVer,
                targetVersion = targetVersion,
                mode = mode,
                dependencies = inventory.dependencies
            )
            emit(
                4,
                if (compat.isVerified) StageStatus.DONE else StageStatus.WARNING,
                53,
                targetVersion,
                "Compatibility: ${compat.status.label} — ${compat.summary}",
                compat.status.label
            )
            compat.breakingChanges.forEach { incompatibleFeatures.add(it) }

            // 6. Converting Assets
            emit(5, StageStatus.ACTIVE, 56, "", "Mengonversi assets, struktur paket, texture, resep, dan metadata...")
            val safeModId = inventory.modId.lowercase().replace(Regex("[^a-z0-9_]"), "_").ifEmpty { "converted_mod" }
            val bpRoot = File(outputBuildDir, "BP")
            val rpRoot = File(outputBuildDir, "RP")
            val javaRoot = File(outputBuildDir, "java_project")

            when (mode) {
                ConversionMode.JAVA_TO_BEDROCK -> {
                    convertedCount += convertJavaToBedrockAssets(workDir, bpRoot, rpRoot, inventory, compat, settings, compatibleFeatures, incompatibleFeatures) { file ->
                        emit(5, StageStatus.ACTIVE, 62, file, null)
                    }
                }
                ConversionMode.BEDROCK_TO_JAVA -> {
                    convertedCount += convertBedrockToJavaAssets(workDir, javaRoot, inventory, compat, compatibleFeatures, incompatibleFeatures) { file ->
                        emit(5, StageStatus.ACTIVE, 62, file, null)
                    }
                }
                ConversionMode.AUTO_REPAIR, ConversionMode.FORMAT_CONVERT -> {
                    // Copy full workspace structure cleanly for in-place repair or repackaging
                    workDir.walkTopDown().filter { it.isFile }.forEach { src ->
                        val rel = src.relativeTo(workDir).path
                        val dest = File(outputBuildDir, rel)
                        dest.parentFile?.mkdirs()
                        src.copyTo(dest, overwrite = true)
                        convertedCount++
                    }
                    compatibleFeatures.add("Preserved $convertedCount project files for ${formatTarget?.display ?: "repair"}.")
                }
            }
            emit(5, StageStatus.DONE, 67, "", "Konversi aset selesai ($convertedCount file diproses).", "$convertedCount file")

            // 7. Converting Scripts via Firebase AI Logic (Gemini)
            emit(6, StageStatus.ACTIVE, 70, "", if (settings.aiDeepConversionEnabled) "Menjalankan AI Mod Conversion Engine (Gemini)..." else "AI rewrite dinonaktifkan di Settings; melewati AI script generation.")
            if (settings.aiDeepConversionEnabled && (mode == ConversionMode.JAVA_TO_BEDROCK || mode == ConversionMode.BEDROCK_TO_JAVA)) {
                val sampleCode = collectSampleScriptOrConfig(workDir, inventory)
                runCatching {
                    val plan = aiModEngine.generateConversionPlan(inventory, mode, targetVersion, sampleCode)
                    aiNotes = plan.summary
                    compatibleFeatures.addAll(plan.compatibleNotes)
                    incompatibleFeatures.addAll(plan.incompatibleAlternatives)

                    val scriptOutFile = File(outputBuildDir, plan.scriptFilePath.trimStart('/'))
                    scriptOutFile.parentFile?.mkdirs()
                    scriptOutFile.writeText(plan.translatedScriptCode, Charsets.UTF_8)
                    convertedCount++
                    emit(6, StageStatus.DONE, 78, scriptOutFile.name, "AI generated target script: ${plan.scriptFilePath}", "AI Done")
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    Log.e(TAG, "AI conversion failed", err)
                    aiNotes = "AI Conversion skipped/failed: ${err.localizedMessage ?: err.javaClass.simpleName}"
                    incompatibleFeatures.add(aiNotes)
                    emit(6, StageStatus.WARNING, 78, "", aiNotes, "AI Error")
                }
            } else {
                aiNotes = "Konversi struktural lokal dijalankan tanpa penulisan ulang skrip AI."
                emit(6, StageStatus.DONE, 78, "", aiNotes, "Skipped")
            }

            // 8. Repairing Errors
            emit(7, StageStatus.ACTIVE, 80, "", "Memvalidasi dan memperbaiki JSON, manifest, serta struktur folder...")
            val jsonTargets = outputBuildDir.walkTopDown().filter { it.isFile && (it.extension.equals("json", true) || it.extension.equals("mcmeta", true)) }.toList()
            for (jsonFile in jsonTargets) {
                val rel = jsonFile.relativeTo(outputBuildDir).path.replace('\\', '/')
                val raw = runCatching { jsonFile.readText(Charsets.UTF_8) }.getOrNull() ?: continue
                if (!ModArchiveEngine.isValidJsonString(raw)) {
                    val localFix = ModArchiveEngine.attemptLocalJsonRepair(raw)
                    if (localFix != null) {
                        jsonFile.writeText(localFix, Charsets.UTF_8)
                        repairedIssues.add("Local syntax fix applied: $rel")
                        emit(7, StageStatus.ACTIVE, 83, rel, "Repaired JSON syntax: $rel")
                    } else if (settings.autoRepairBeforePackage) {
                        runCatching {
                            val aiFix = aiModEngine.repairFileContent(rel, raw, inventory.platform.label, targetVersion)
                            if (ModArchiveEngine.isValidJsonString(aiFix.fixedContent)) {
                                jsonFile.writeText(aiFix.fixedContent, Charsets.UTF_8)
                                repairedIssues.add("AI repaired $rel: ${aiFix.summary}")
                                emit(7, StageStatus.ACTIVE, 84, rel, "AI repaired JSON: $rel")
                            } else {
                                incompatibleFeatures.add("Could not produce valid JSON after repair: $rel")
                            }
                        }.onFailure { err ->
                            if (err is CancellationException) throw err
                            incompatibleFeatures.add("Repair failed for $rel: ${err.localizedMessage}")
                        }
                    } else {
                        incompatibleFeatures.add("Broken JSON remains: $rel")
                    }
                }
            }
            // Ensure required manifests exist
            if (mode == ConversionMode.JAVA_TO_BEDROCK) {
                if (!File(bpRoot, "manifest.json").exists()) {
                    writeBedrockManifest(bpRoot, "${inventory.modName} BP", safeModId, "data", compat.targetMinEngineVersion ?: listOf(1, 21, 0), includeScript = File(bpRoot, "scripts/main.js").exists())
                    repairedIssues.add("Generated valid Bedrock Behavior Pack manifest.json with fresh UUIDs.")
                }
                if (!File(rpRoot, "manifest.json").exists()) {
                    writeBedrockManifest(rpRoot, "${inventory.modName} RP", safeModId, "resources", compat.targetMinEngineVersion ?: listOf(1, 21, 0), includeScript = false)
                    repairedIssues.add("Generated valid Bedrock Resource Pack manifest.json with fresh UUIDs.")
                }
            } else if (mode == ConversionMode.BEDROCK_TO_JAVA) {
                if (!File(javaRoot, "src/main/resources/pack.mcmeta").exists()) {
                    writeJavaPackMcmeta(javaRoot, inventory.modName, compat.targetPackFormat ?: 34)
                    repairedIssues.add("Generated valid Java pack.mcmeta (pack_format=${compat.targetPackFormat ?: 34}).")
                }
            }
            emit(7, StageStatus.DONE, 86, "", "Repair selesai (${repairedIssues.size} perbaikan diterapkan).", "${repairedIssues.size} fix")

            // 9. Validating Output
            emit(8, StageStatus.ACTIVE, 88, "", "Menjalankan validasi otomatis struktur, manifest, JSON, & referensi...")
            val outJsons = outputBuildDir.walkTopDown().filter { it.isFile && (it.extension.equals("json", true) || it.extension.equals("mcmeta", true)) }.toList()
            val invalidOutJsons = outJsons.filter { file ->
                val txt = runCatching { file.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
                !ModArchiveEngine.isValidJsonString(txt)
            }
            val manifestFound = outputBuildDir.walkTopDown().any { it.isFile && (it.name == "manifest.json" || it.name == "pack.mcmeta" || it.name == "fabric.mod.json") }
            val totalOutFiles = outputBuildDir.walkTopDown().filter { it.isFile }.count()

            validationChecks.add(if (manifestFound) "PASS: Metadata manifest/pack.mcmeta ditemukan." else "WARN: Manifest tidak ditemukan.")
            validationChecks.add(if (invalidOutJsons.isEmpty()) "PASS: Semua ${outJsons.size} file JSON valid." else "FAIL: ${invalidOutJsons.size} file JSON masih rusak.")
            validationChecks.add(if (totalOutFiles > 0) "PASS: Total $totalOutFiles file siap dikemas." else "FAIL: Tidak ada file output yang dihasilkan.")
            if (inventory.missingReferences.isNotEmpty()) {
                validationChecks.add("WARN: ${inventory.missingReferences.size} referensi texture hilang terdeteksi pada sumber.")
                incompatibleFeatures.addAll(inventory.missingReferences.take(8))
            }
            if (!compat.isVerified) {
                validationChecks.add("WARN: Target versi '$targetVersion' belum terverifikasi secara resmi.")
            }

            val finalStatus = when {
                totalOutFiles == 0 || invalidOutJsons.size > outJsons.size / 2 -> ValidationStatus.FAILED
                invalidOutJsons.isNotEmpty() || !manifestFound || !compat.isVerified || incompatibleFeatures.isNotEmpty() -> ValidationStatus.PARTIAL
                else -> ValidationStatus.PASS
            }
            emit(
                8,
                when (finalStatus) {
                    ValidationStatus.PASS -> StageStatus.DONE
                    ValidationStatus.PARTIAL -> StageStatus.WARNING
                    ValidationStatus.FAILED -> StageStatus.FAILED
                },
                92,
                "",
                "Status validasi otomatis: ${finalStatus.label}",
                finalStatus.label
            )

            // 10. Packaging Real Downloadable Archives (.mcpack, .mcaddon, .zip, project.zip)
            emit(9, StageStatus.ACTIVE, 95, "", "Mengemas arsip hasil (.mcpack / .mcaddon / .zip / project)...")
            val baseName = "${safeModId}_${targetVersion.replace(Regex("[^a-zA-Z0-9._]"), "_")}"
            val mcpackFile = File(outputDir, "$baseName.mcpack")
            val mcaddonFile = File(outputDir, "$baseName.mcaddon")
            val zipFile = File(outputDir, "$baseName.zip")
            val projectZipFile = File(outputDir, "${baseName}_project.zip")

            var mcpackPath: String? = null
            var mcaddonPath: String? = null
            var zipPath: String? = null
            var projectZipPath: String? = null

            // Write conversion report inside project archive
            val reportSummaryTxt = buildString {
                appendLine("MINECRAFT MOD CONVERTER ULTIMATE — REPORT")
                appendLine("Mod: ${inventory.modName} (${inventory.modId} v${inventory.modVersion})")
                appendLine("Platform Asal: ${inventory.platform.label}")
                appendLine("Versi: $detectedVer -> $targetVersion")
                appendLine("Validation: ${finalStatus.label}")
                appendLine("Converted Files: $convertedCount | Repaired: ${repairedIssues.size} | Warnings/Incompatible: ${incompatibleFeatures.size}")
                appendLine()
                appendLine("AI Notes: $aiNotes")
            }
            File(outputBuildDir, "CONVERSION_REPORT.txt").writeText(reportSummaryTxt, Charsets.UTF_8)

            if (mode == ConversionMode.JAVA_TO_BEDROCK && bpRoot.exists()) {
                zipDirectory(rpRoot.takeIf { it.exists() } ?: bpRoot, mcpackFile)
                mcpackPath = mcpackFile.absolutePath

                // Bundle BP + RP into .mcaddon (nested packs or folders recognized by Bedrock)
                zipDirectory(outputBuildDir, mcaddonFile)
                mcaddonPath = mcaddonFile.absolutePath

                zipDirectory(outputBuildDir, zipFile)
                zipPath = zipFile.absolutePath

                zipDirectory(outputBuildDir, projectZipFile)
                projectZipPath = projectZipFile.absolutePath
            } else {
                val targetExt = formatTarget?.extension?.lowercase()
                zipDirectory(outputBuildDir, zipFile)
                zipPath = zipFile.absolutePath

                zipDirectory(outputBuildDir, projectZipFile)
                projectZipPath = projectZipFile.absolutePath

                if (targetExt == "mcpack" || inventory.platform.label.contains("Bedrock", true)) {
                    zipDirectory(outputBuildDir, mcpackFile)
                    mcpackPath = mcpackFile.absolutePath
                }
                if (targetExt == "mcaddon" || inventory.platform.label.contains("Add-On", true)) {
                    zipDirectory(outputBuildDir, mcaddonFile)
                    mcaddonPath = mcaddonFile.absolutePath
                }
            }

            val primaryOutFile = when {
                mode == ConversionMode.JAVA_TO_BEDROCK && mcaddonPath != null -> File(mcaddonPath)
                formatTarget?.extension == "mcpack" && mcpackPath != null -> File(mcpackPath)
                formatTarget?.extension == "mcaddon" && mcaddonPath != null -> File(mcaddonPath)
                else -> zipFile
            }

            emit(9, StageStatus.DONE, 100, primaryOutFile.name, "CONVERSION COMPLETED: ${primaryOutFile.name} (${SupportedFormats.formatBytes(primaryOutFile.length())})", "Done")

            ConversionReport(
                jobId = jobId,
                sourceModName = inventory.modName,
                sourcePlatform = inventory.platform.label,
                sourceVersion = detectedVer,
                targetVersion = targetVersion,
                mode = mode.name,
                outputFileName = primaryOutFile.name,
                outputFormat = primaryOutFile.extension.uppercase(),
                outputSizeBytes = primaryOutFile.length(),
                totalSourceFiles = inventory.totalFiles,
                convertedFilesCount = convertedCount,
                repairedFilesCount = repairedIssues.size,
                incompatibleCount = incompatibleFeatures.size,
                validationStatus = finalStatus,
                items = inventory.items,
                blocks = inventory.blocks,
                entities = inventory.entities,
                textures = inventory.textures,
                scripts = inventory.scripts,
                dependencies = inventory.dependencies,
                compatibleFeatures = compatibleFeatures.distinct(),
                incompatibleFeatures = incompatibleFeatures.distinct(),
                repairedIssues = repairedIssues.distinct(),
                validationChecks = validationChecks,
                aiNotes = aiNotes,
                mcpackPath = mcpackPath,
                mcaddonPath = mcaddonPath,
                zipPath = zipPath,
                projectZipPath = projectZipPath
            )
        } finally {
            if (settings.autoCleanupTempFiles) {
                runCatching { stagingRoot.deleteRecursively() }
            }
        }
    }

    private fun convertJavaToBedrockAssets(
        workDir: File,
        bpRoot: File,
        rpRoot: File,
        inventory: ModInventory,
        compat: VersionCompatibilityResult,
        settings: AppSettings,
        compatible: MutableList<String>,
        incompatible: MutableList<String>,
        onFile: (String) -> Unit
    ): Int {
        var count = 0
        val safeId = inventory.modId.lowercase().replace(Regex("[^a-z0-9_]"), "_").ifEmpty { "custom_mod" }
        val minEng = compat.targetMinEngineVersion ?: listOf(1, 21, 0)
        bpRoot.mkdirs()
        rpRoot.mkdirs()

        val allFiles = workDir.walkTopDown().filter { it.isFile }.toList()
        for (file in allFiles) {
            val rel = file.relativeTo(workDir).path.replace('\\', '/')
            val lower = rel.lowercase()
            val ext = file.extension.lowercase()
            onFile(file.name)

            when {
                ext in SupportedFormats.imageExtensions -> {
                    val destRel = if (lower.contains("textures/")) {
                        rel.substring(lower.indexOf("textures/"))
                    } else {
                        "textures/items/${file.nameWithoutExtension}.png"
                    }
                    val destFile = File(rpRoot, destRel.substringBeforeLast('.') + ".png")
                    if (ext != "png") {
                        runCatching {
                            TextureConverterEngine.convertAndResizeToPng(file, destFile, 16, settings.textureFilterPixelArt)
                            count++
                        }.onFailure { incompatible.add("Texture conversion failed: $rel") }
                    } else {
                        destFile.parentFile?.mkdirs()
                        file.copyTo(destFile, overwrite = true)
                        count++
                    }
                }
                ext in setOf("ogg", "wav") -> {
                    val destFile = File(rpRoot, "sounds/$safeId/${file.name}")
                    destFile.parentFile?.mkdirs()
                    file.copyTo(destFile, overwrite = true)
                    count++
                }
                (lower.contains("/recipes/") || lower.contains("/recipe/")) && ext == "json" -> {
                    val converted = convertJavaRecipeToBedrock(file, safeId, compat.targetVersion)
                    if (converted != null) {
                        val out = File(bpRoot, "recipes/${file.name}")
                        out.parentFile?.mkdirs()
                        out.writeText(converted, Charsets.UTF_8)
                        count++
                    } else {
                        val out = File(bpRoot, "recipes/raw_${file.name}")
                        out.parentFile?.mkdirs()
                        file.copyTo(out, overwrite = true)
                        incompatible.add("Recipe requires manual review: $rel")
                    }
                }
                (lower.contains("/loot_tables/") || lower.contains("/loot_table/")) && ext == "json" -> {
                    val out = File(bpRoot, "loot_tables/${file.name}")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
                ext == "json" && lower.contains("/lang/") -> {
                    val out = File(rpRoot, "texts/${file.name}")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
                ext == "class" -> {
                    // Explicitly NOT executed or blindly renamed!
                }
                ext == "json" -> {
                    val out = File(bpRoot, "converted_data/${file.name}")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
            }
        }

        if (inventory.javaClasses.isNotEmpty()) {
            incompatible.add("${inventory.javaClasses.size} compiled Java .class files cannot run on Bedrock; AI generated Script API replacement stub.")
        }
        compatible.add("Converted $count assets/JSON definitions into Bedrock BP/RP layout.")
        writeBedrockManifest(bpRoot, "${inventory.modName} BP", safeId, "data", minEng, includeScript = true)
        writeBedrockManifest(rpRoot, "${inventory.modName} RP", safeId, "resources", minEng, includeScript = false)
        return count + 2
    }

    private fun convertBedrockToJavaAssets(
        workDir: File,
        javaRoot: File,
        inventory: ModInventory,
        compat: VersionCompatibilityResult,
        compatible: MutableList<String>,
        incompatible: MutableList<String>,
        onFile: (String) -> Unit
    ): Int {
        var count = 0
        val safeId = inventory.modId.lowercase().replace(Regex("[^a-z0-9_]"), "_").ifEmpty { "custom_mod" }
        val resRoot = File(javaRoot, "src/main/resources")
        val assetsRoot = File(resRoot, "assets/$safeId")
        val dataRoot = File(resRoot, "data/$safeId")

        workDir.walkTopDown().filter { it.isFile }.forEach { file ->
            val rel = file.relativeTo(workDir).path.replace('\\', '/')
            val lower = rel.lowercase()
            val ext = file.extension.lowercase()
            onFile(file.name)

            when {
                ext in SupportedFormats.imageExtensions -> {
                    val out = File(assetsRoot, "textures/item/${file.nameWithoutExtension}.png")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
                lower.contains("recipes/") && ext == "json" -> {
                    val folderName = if (compat.targetVersion.startsWith("1.21")) "recipe" else "recipes"
                    val out = File(dataRoot, "$folderName/${file.name}")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
                lower.contains("loot_tables/") && ext == "json" -> {
                    val folderName = if (compat.targetVersion.startsWith("1.21")) "loot_table" else "loot_tables"
                    val out = File(dataRoot, "$folderName/${file.name}")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
                ext == "lang" -> {
                    val out = File(assetsRoot, "lang/${file.name}")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
                ext == "js" || ext == "ts" -> {
                    val out = File(javaRoot, "reference_bedrock_scripts/${file.name}")
                    out.parentFile?.mkdirs()
                    file.copyTo(out, overwrite = true)
                    count++
                }
            }
        }

        if (inventory.scripts.isNotEmpty()) {
            incompatible.add("${inventory.scripts.size} Bedrock Script API file(s) preserved under reference_bedrock_scripts/ (cannot execute inside JVM).")
        }
        writeJavaPackMcmeta(javaRoot, inventory.modName, compat.targetPackFormat ?: 34)
        val fabricMod = JSONObject()
            .put("schemaVersion", 1)
            .put("id", safeId)
            .put("version", inventory.modVersion)
            .put("name", inventory.modName)
            .put("description", "Converted from Minecraft Bedrock Add-On using MC Mod Converter")
            .put("depends", JSONObject().put("minecraft", "~${compat.targetVersion}"))
        val fabricFile = File(resRoot, "fabric.mod.json")
        fabricFile.parentFile?.mkdirs()
        fabricFile.writeText(fabricMod.toString(2), Charsets.UTF_8)
        compatible.add("Generated Fabric mod skeleton (fabric.mod.json + pack.mcmeta) for Minecraft ${compat.targetVersion}.")
        return count + 2
    }

    private fun convertJavaRecipeToBedrock(file: File, namespace: String, targetVersion: String): String? {
        return runCatching {
            val raw = JSONObject(file.readText(Charsets.UTF_8))
            val type = raw.optString("type")
            if (type.contains("crafting_shaped")) {
                val pattern = raw.optJSONArray("pattern") ?: return null
                val resultObj = raw.optJSONObject("result") ?: return null
                val resultItem = resultObj.optString("id").ifBlank { resultObj.optString("item") }
                if (resultItem.isBlank()) return null

                val bedrock = JSONObject()
                    .put("format_version", if (targetVersion.startsWith("1.21")) "1.21.0" else "1.20.10")
                    .put(
                        "minecraft:recipe_shaped",
                        JSONObject()
                            .put("description", JSONObject().put("identifier", "$namespace:${file.nameWithoutExtension}"))
                            .put("tags", JSONArray().put("crafting_table"))
                            .put("pattern", pattern)
                            .put("key", raw.optJSONObject("key") ?: JSONObject())
                            .put(
                                "result",
                                JSONObject()
                                    .put("item", resultItem)
                                    .put("count", resultObj.optInt("count", 1))
                            )
                    )
                bedrock.toString(2)
            } else {
                null
            }
        }.getOrNull()
    }

    private fun writeBedrockManifest(
        packDir: File,
        name: String,
        modId: String,
        moduleType: String,
        minEngine: List<Int>,
        includeScript: Boolean
    ) {
        packDir.mkdirs()
        val modules = JSONArray().put(
            JSONObject()
                .put("type", moduleType)
                .put("uuid", UUID.randomUUID().toString())
                .put("version", JSONArray().put(1).put(0).put(0))
        )
        if (includeScript) {
            modules.put(
                JSONObject()
                    .put("type", "script")
                    .put("language", "javascript")
                    .put("uuid", UUID.randomUUID().toString())
                    .put("entry", "scripts/main.js")
                    .put("version", JSONArray().put(1).put(0).put(0))
            )
        }
        val manifest = JSONObject()
            .put("format_version", 2)
            .put(
                "header",
                JSONObject()
                    .put("name", name)
                    .put("description", "Converted by MC Mod Converter ($modId)")
                    .put("uuid", UUID.randomUUID().toString())
                    .put("version", JSONArray().put(1).put(0).put(0))
                    .put("min_engine_version", JSONArray().apply { minEngine.forEach { put(it) } })
            )
            .put("modules", modules)

        if (includeScript) {
            manifest.put(
                "dependencies",
                JSONArray().put(
                    JSONObject()
                        .put("module_name", "@minecraft/server")
                        .put("version", "1.11.0")
                )
            )
        }
        File(packDir, "manifest.json").writeText(manifest.toString(2), Charsets.UTF_8)
    }

    private fun writeJavaPackMcmeta(javaRoot: File, modName: String, packFormat: Int) {
        val file = File(javaRoot, "src/main/resources/pack.mcmeta")
        file.parentFile?.mkdirs()
        val json = JSONObject().put(
            "pack",
            JSONObject()
                .put("pack_format", packFormat)
                .put("description", "$modName — converted by MC Mod Converter")
        )
        file.writeText(json.toString(2), Charsets.UTF_8)
    }

    private fun collectSampleScriptOrConfig(workDir: File, inventory: ModInventory): String {
        val candidates = (inventory.scripts + inventory.jsonFiles.filter {
            it.endsWith("manifest.json") || it.endsWith("fabric.mod.json") || it.contains("recipe") || it.contains("item")
        }).take(3)
        val sb = StringBuilder()
        candidates.forEach { rel ->
            val f = File(workDir, rel)
            if (f.exists() && f.length() < 40_000) {
                sb.appendLine("// FILE: $rel")
                sb.appendLine(f.readText(Charsets.UTF_8).take(800))
            }
        }
        return sb.toString()
    }

    private fun zipDirectory(sourceDir: File, outZip: File) {
        outZip.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outZip))).use { zos ->
            val files = sourceDir.walkTopDown().filter { it.isFile }.toList()
            files.forEach { file ->
                val rel = file.relativeTo(sourceDir).path.replace('\\', '/')
                zos.putNextEntry(ZipEntry(rel))
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }
    }
}
