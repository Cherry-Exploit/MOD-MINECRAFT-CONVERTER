package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.DetectedPlatform
import com.example.domain.ModInventory
import com.example.domain.SupportedFormats
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

object ModArchiveEngine {
    private const val MAX_ZIP_ENTRIES = 15_000
    private const val MAX_COMPRESSION_RATIO = 120.0
    private const val BUFFER_SIZE = 16 * 1024

    data class StagedFileInfo(
        val name: String,
        val sizeBytes: Long,
        val extension: String
    )

    fun queryUriMetadata(context: Context, uri: Uri): StagedFileInfo {
        var displayName = "mod_file"
        var sizeBytes = -1L

        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        val extension = displayName.substringAfterLast('.', "").lowercase()
        return StagedFileInfo(
            name = displayName,
            sizeBytes = if (sizeBytes < 0) 0L else sizeBytes,
            extension = extension
        )
    }

    fun copyUriToStaging(
        context: Context,
        uri: Uri,
        destFile: File,
        maxBytes: Long,
        onProgress: (Float) -> Unit
    ): Long {
        destFile.parentFile?.mkdirs()
        var totalWritten = 0L
        val info = queryUriMetadata(context, uri)
        val expected = info.sizeBytes.coerceAtLeast(1L)

        context.contentResolver.openInputStream(uri)?.use { rawIn ->
            BufferedInputStream(rawIn, BUFFER_SIZE).use { input ->
                FileOutputStream(destFile).use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        totalWritten += read
                        if (totalWritten > maxBytes) {
                            destFile.delete()
                            throw IllegalArgumentException(
                                "File melebihi batas upload (${SupportedFormats.formatBytes(maxBytes)})."
                            )
                        }
                        output.write(buffer, 0, read)
                        onProgress((totalWritten.toFloat() / expected.toFloat()).coerceIn(0f, 0.99f))
                    }
                }
            }
        } ?: throw IllegalStateException("Tidak dapat membuka file dari penyimpanan Android.")

        onProgress(1f)
        return totalWritten
    }

    /**
     * Safely extracts ZIP/JAR/MCPACK/MCADDON/MCWORLD/MCPROJECT archives with:
     * - Zip Slip (path traversal) defense
     * - ZIP bomb defense (entry count, total bytes, compression ratio)
     * - Zero execution of untrusted Java bytecode
     */
    fun safeExtractArchive(
        archiveFile: File,
        targetDir: File,
        maxTotalBytes: Long,
        onFileProgress: ((entryName: String, count: Int) -> Unit)? = null
    ): List<String> {
        targetDir.mkdirs()
        val canonicalTarget = targetDir.canonicalPath + File.separator
        val extractedPaths = mutableListOf<String>()
        var totalUncompressed = 0L
        var entryCount = 0

        ZipInputStream(BufferedInputStream(archiveFile.inputStream(), BUFFER_SIZE)).use { zis ->
            var entry: ZipEntry? = zis.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ZIP_ENTRIES) {
                    throw SecurityException("ZIP bomb guard: archive exceeds $MAX_ZIP_ENTRIES entries.")
                }

                val safeName = entry.name.replace('\\', '/').trimStart('/')
                if (safeName.isEmpty()) {
                    entry = zis.nextEntry
                    continue
                }

                val outFile = File(targetDir, safeName)
                if (!outFile.canonicalPath.startsWith(canonicalTarget) && outFile.canonicalPath != targetDir.canonicalPath) {
                    throw SecurityException("Zip Slip blocked for unsafe entry: ${entry.name}")
                }

                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    var entryBytes = 0L
                    FileOutputStream(outFile).use { fos ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        var read: Int
                        while (zis.read(buffer).also { read = it } != -1) {
                            entryBytes += read
                            totalUncompressed += read
                            if (totalUncompressed > maxTotalBytes) {
                                throw SecurityException(
                                    "ZIP bomb guard: extracted content exceeds limit (${SupportedFormats.formatBytes(maxTotalBytes)})."
                                )
                            }
                            if (entry.compressedSize > 1024 && entryBytes.toDouble() / entry.compressedSize.toDouble() > MAX_COMPRESSION_RATIO) {
                                throw SecurityException("ZIP bomb guard: suspicious compression ratio on $safeName.")
                            }
                            fos.write(buffer, 0, read)
                        }
                    }
                    extractedPaths.add(safeName)
                    onFileProgress?.invoke(safeName, extractedPaths.size)
                }

                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
        return extractedPaths
    }

    fun analyzeWorkspace(rootDir: File, fallbackName: String): ModInventory {
        val allFiles = rootDir.walkTopDown().filter { it.isFile }.toList()
        val relPaths = allFiles.map { it.relativeTo(rootDir).path.replace('\\', '/') }
        val totalBytes = allFiles.sumOf { it.length() }

        val items = mutableListOf<String>()
        val blocks = mutableListOf<String>()
        val entities = mutableListOf<String>()
        val recipes = mutableListOf<String>()
        val lootTables = mutableListOf<String>()
        val models = mutableListOf<String>()
        val animations = mutableListOf<String>()
        val textures = mutableListOf<String>()
        val sounds = mutableListOf<String>()
        val scripts = mutableListOf<String>()
        val javaClasses = mutableListOf<String>()
        val jsonFiles = mutableListOf<String>()
        val brokenJsonFiles = mutableListOf<String>()
        val dependencies = mutableListOf<String>()
        val securityWarnings = mutableListOf<String>()

        var hasManifest = false
        var hasPackMcmeta = false
        var hasFabric = false
        var hasForge = false
        var hasNeoForge = false
        var hasBedrockBp = false
        var hasBedrockRp = false

        var modName = fallbackName.substringBeforeLast('.')
        var modId = modName.lowercase().replace(Regex("[^a-z0-9_]"), "_").trim('_').ifEmpty { "custom_mod" }
        var modVersion = "1.0.0"
        var detectedMcVersion = "Unknown"

        for (file in allFiles) {
            val rel = file.relativeTo(rootDir).path.replace('\\', '/')
            val lower = rel.lowercase()
            val ext = file.extension.lowercase()

            when {
                lower.endsWith("manifest.json") -> {
                    hasManifest = true
                    runCatching {
                        val json = JSONObject(file.readText(Charsets.UTF_8))
                        val header = json.optJSONObject("header")
                        if (header != null) {
                            modName = header.optString("name", modName).ifBlank { modName }
                            header.optJSONArray("version")?.let { arr ->
                                modVersion = (0 until arr.length()).joinToString(".") { arr.optString(it) }
                            }
                            header.optJSONArray("min_engine_version")?.let { arr ->
                                detectedMcVersion = (0 until arr.length()).joinToString(".") { arr.optString(it) }
                            }
                        }
                        val modules = json.optJSONArray("modules")
                        if (modules != null) {
                            for (i in 0 until modules.length()) {
                                val type = modules.optJSONObject(i)?.optString("type").orEmpty()
                                if (type == "data" || type == "script") hasBedrockBp = true
                                if (type == "resources") hasBedrockRp = true
                            }
                        }
                        val deps = json.optJSONArray("dependencies")
                        if (deps != null) {
                            for (i in 0 until deps.length()) {
                                val depObj = deps.optJSONObject(i) ?: continue
                                val depName = depObj.optString("module_name").ifBlank { depObj.optString("uuid") }
                                val depVer = depObj.optString("version")
                                if (depName.isNotBlank()) {
                                    dependencies.add(if (depVer.isNotBlank()) "$depName ($depVer)" else depName)
                                }
                            }
                        }
                    }.onFailure {
                        brokenJsonFiles.add(rel)
                    }
                }
                lower.endsWith("fabric.mod.json") -> {
                    hasFabric = true
                    runCatching {
                        val json = JSONObject(file.readText(Charsets.UTF_8))
                        modName = json.optString("name", modName).ifBlank { modName }
                        modId = json.optString("id", modId).ifBlank { modId }
                        modVersion = json.optString("version", modVersion).ifBlank { modVersion }
                        json.optJSONObject("depends")?.let { depObj ->
                            val keys = depObj.keys()
                            while (keys.hasNext()) {
                                val key = keys.next()
                                val ver = depObj.optString(key)
                                dependencies.add("$key ($ver)")
                                if (key == "minecraft" && ver.isNotBlank()) {
                                    detectedMcVersion = ver.replace(Regex("[^0-9.]"), "").ifBlank { ver }
                                }
                            }
                        }
                    }.onFailure {
                        brokenJsonFiles.add(rel)
                    }
                }
                lower.endsWith("meta-inf/neoforge.mods.toml") -> {
                    hasNeoForge = true
                    parseTomlMetadata(file.readText(Charsets.UTF_8), dependencies) { id, name, ver, mcVer ->
                        if (id != null) modId = id
                        if (name != null) modName = name
                        if (ver != null) modVersion = ver
                        if (mcVer != null) detectedMcVersion = mcVer
                    }
                }
                lower.endsWith("meta-inf/mods.toml") -> {
                    hasForge = true
                    parseTomlMetadata(file.readText(Charsets.UTF_8), dependencies) { id, name, ver, mcVer ->
                        if (id != null) modId = id
                        if (name != null) modName = name
                        if (ver != null) modVersion = ver
                        if (mcVer != null) detectedMcVersion = mcVer
                    }
                }
                lower.endsWith("pack.mcmeta") -> {
                    hasPackMcmeta = true
                    runCatching {
                        val json = JSONObject(file.readText(Charsets.UTF_8))
                        val pack = json.optJSONObject("pack")
                        val fmt = pack?.optInt("pack_format", -1) ?: -1
                        if (detectedMcVersion == "Unknown" && fmt > 0) {
                            detectedMcVersion = when (fmt) {
                                15 -> "1.20.1"
                                22 -> "1.20.4"
                                34 -> "1.21"
                                46 -> "1.21.50"
                                55 -> "1.21.80"
                                else -> "pack_format $fmt"
                            }
                        }
                    }.onFailure {
                        brokenJsonFiles.add(rel)
                    }
                }
            }

            if (ext == "json" || ext == "mcmeta") {
                jsonFiles.add(rel)
                if (file.length() < 2_000_000) {
                    val text = runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                    if (text != null && !isValidJsonString(text)) {
                        if (!brokenJsonFiles.contains(rel)) brokenJsonFiles.add(rel)
                    }
                }
            }

            when {
                ext == "class" -> javaClasses.add(rel)
                ext == "js" || ext == "ts" || ext == "mcfunction" -> scripts.add(rel)
                ext == "ogg" || ext == "fsb" || ext == "wav" -> sounds.add(rel)
                ext in SupportedFormats.imageExtensions -> textures.add(rel)
                ext == "so" || ext == "dll" || ext == "exe" ->
                    securityWarnings.add("Blocked native binary skipped from execution: $rel")
            }

            if (lower.contains("/items/") || lower.contains("/models/item/")) items.add(rel)
            if (lower.contains("/blocks/") || lower.contains("/blockstates/") || lower.contains("/models/block/")) blocks.add(rel)
            if (lower.contains("/entities/") || lower.contains("/entity/")) entities.add(rel)
            if (lower.contains("/recipes/") || lower.contains("/recipe/")) recipes.add(rel)
            if (lower.contains("/loot_tables/") || lower.contains("/loot_table/")) lootTables.add(rel)
            if (lower.contains("/models/")) models.add(rel)
            if (lower.contains("/animations/") || lower.contains("/animation_controllers/")) animations.add(rel)
        }

        val platform = when {
            hasFabric -> DetectedPlatform.JAVA_FABRIC
            hasNeoForge -> DetectedPlatform.JAVA_NEOFORGE
            hasForge -> DetectedPlatform.JAVA_FORGE
            hasBedrockBp && hasBedrockRp -> DetectedPlatform.BEDROCK_ADDON
            hasBedrockBp -> DetectedPlatform.BEDROCK_BEHAVIOR
            hasBedrockRp -> DetectedPlatform.BEDROCK_RESOURCE
            hasPackMcmeta -> DetectedPlatform.JAVA_RESOURCE_PACK
            textures.isNotEmpty() || sounds.isNotEmpty() -> DetectedPlatform.ASSET_ONLY
            else -> DetectedPlatform.UNKNOWN
        }

        // Real reference check for missing textures referenced in JSON models/blocks/items
        val textureNames = textures.map { it.substringAfterLast('/').substringBeforeLast('.').lowercase() }.toSet()
        val missingRefs = mutableListOf<String>()
        for (rel in jsonFiles.take(150)) {
            if (rel.contains("models/") || rel.contains("item_texture") || rel.contains("terrain_texture")) {
                val f = File(rootDir, rel)
                if (f.exists() && f.length() < 200_000) {
                    val content = runCatching { f.readText(Charsets.UTF_8) }.getOrNull().orEmpty()
                    val texMatches = Regex("""textures/[a-zA-Z0-9_/\-]+""").findAll(content)
                    for (m in texMatches) {
                        val refName = m.value.substringAfterLast('/').lowercase()
                        if (refName.isNotBlank() && refName !in textureNames && !refName.contains("vanilla") && missingRefs.size < 25) {
                            val warning = "$rel → missing texture '${m.value}'"
                            if (warning !in missingRefs) missingRefs.add(warning)
                        }
                    }
                }
            }
        }

        return ModInventory(
            modName = modName,
            modId = modId,
            modVersion = modVersion,
            platform = platform,
            detectedMinecraftVersion = detectedMcVersion,
            totalFiles = relPaths.size,
            totalUncompressedBytes = totalBytes,
            items = items.distinct().take(200),
            blocks = blocks.distinct().take(200),
            entities = entities.distinct().take(200),
            recipes = recipes.distinct().take(200),
            lootTables = lootTables.distinct().take(200),
            models = models.distinct().take(200),
            animations = animations.distinct().take(200),
            textures = textures.distinct().take(300),
            sounds = sounds.distinct().take(200),
            scripts = scripts.distinct().take(200),
            javaClasses = javaClasses.distinct().take(300),
            jsonFiles = jsonFiles.distinct().take(400),
            brokenJsonFiles = brokenJsonFiles.distinct(),
            dependencies = dependencies.distinct(),
            missingReferences = missingRefs,
            hasManifest = hasManifest,
            hasPackMcmeta = hasPackMcmeta,
            securityWarnings = securityWarnings
        )
    }

    private fun parseTomlMetadata(
        text: String,
        dependencies: MutableList<String>,
        onFound: (id: String?, name: String?, ver: String?, mcVer: String?) -> Unit
    ) {
        val modId = Regex("""modId\s*=\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
        val displayName = Regex("""displayName\s*=\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
        val version = Regex("""version\s*=\s*"([^"]+)"""").find(text)?.groupValues?.get(1)
        val mcMatch = Regex("""modId\s*=\s*"minecraft"[\s\S]{0,160}?versionRange\s*=\s*"([^"]+)"""").find(text)
        val mcVer = mcMatch?.groupValues?.get(1)?.let { Regex("""\d+\.\d+(?:\.\d+)?""").find(it)?.value }

        Regex("""\[\[dependencies\.[^\]]+\]\][\s\S]{0,200}?modId\s*=\s*"([^"]+)"""").findAll(text).forEach {
            val dep = it.groupValues[1]
            if (dep.isNotBlank()) dependencies.add(dep)
        }
        onFound(modId, displayName, version, mcVer)
    }

    fun isValidJsonString(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        return try {
            if (trimmed.startsWith("{")) {
                JSONObject(trimmed)
                true
            } else if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun attemptLocalJsonRepair(raw: String): String? {
        // Basic structural JSON repairs: strip BOM, trailing commas, single-line // comments
        var fixed = raw.removePrefix("\uFEFF")
        fixed = fixed.replace(Regex("""(?m)^\s*//.*$"""), "")
        fixed = fixed.replace(Regex(""",\s*([}\]])"""), "$1")
        fixed = fixed.trim()
        return if (isValidJsonString(fixed)) {
            if (fixed.startsWith("{")) JSONObject(fixed).toString(2) else JSONArray(fixed).toString(2)
        } else {
            null
        }
    }
}
