package com.example.ai

import android.util.Log
import com.example.domain.ConversionMode
import com.example.domain.ModInventory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiModEngine"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class AiConversionPlan(
    val summary: String,
    val compatibleNotes: List<String>,
    val incompatibleAlternatives: List<String>,
    val translatedScriptCode: String,
    val scriptFilePath: String
)

data class AiRepairResult(
    val fixedContent: String,
    val summary: String,
    val issuesFixed: List<String>
)

class AiModEngine {
    private val conversionPlanSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise engineering summary of the mod conversion"),
            "compatibleNotes" to Schema.array(
                items = Schema.string(),
                description = "Components that translate cleanly to the target Minecraft edition"
            ),
            "incompatibleAlternatives" to Schema.array(
                items = Schema.string(),
                description = "Components without direct equivalents and realistic replacement alternatives"
            ),
            "scriptFilePath" to Schema.string(
                description = "Relative path inside the output pack for the translated script file"
            ),
            "translatedScriptCode" to Schema.string(
                description = "Valid Bedrock @minecraft/server JavaScript or Java Fabric skeleton code"
            )
        )
    )

    private val repairSchema = Schema.obj(
        properties = mapOf(
            "fixedContent" to Schema.string(description = "The repaired valid JSON, manifest, or script content"),
            "summary" to Schema.string(description = "Brief summary of what was fixed"),
            "issuesFixed" to Schema.array(
                items = Schema.string(),
                description = "Specific syntax or schema issues resolved"
            )
        )
    )

    private fun structuredConfig(schema: Schema, level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun textConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(conversionPlanSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackPlanModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(conversionPlanSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryRepairModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredConfig(repairSchema, ThinkingLevel.LOW)
        )
    }

    private val fallbackRepairModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredConfig(repairSchema, ThinkingLevel.MINIMAL)
        )
    }

    private val primaryAnalyzerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = textConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackAnalyzerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = textConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateConversionPlan(
        inventory: ModInventory,
        mode: ConversionMode,
        targetVersion: String,
        sampleSourceCode: String
    ): AiConversionPlan {
        val targetEdition = when (mode) {
            ConversionMode.JAVA_TO_BEDROCK -> "Minecraft Bedrock Edition Add-On ($targetVersion) using @minecraft/server Script API"
            ConversionMode.BEDROCK_TO_JAVA -> "Minecraft Java Edition Fabric Mod ($targetVersion) using Java 21"
            ConversionMode.AUTO_REPAIR -> "Repaired ${inventory.platform.label} targeting $targetVersion"
            ConversionMode.FORMAT_CONVERT -> "Format-converted package targeting $targetVersion"
        }

        val prompt = """
            You are a Minecraft mod conversion engineer. Analyze this real extracted mod inventory and generate a target-platform conversion plan plus a real starter/replacement script file.
            Do NOT claim unverified features work identically. Be precise about Java bytecode vs Bedrock Script API limitations.

            Mod name: ${inventory.modName}
            Mod ID: ${inventory.modId}
            Version: ${inventory.modVersion}
            Detected platform: ${inventory.platform.label}
            Detected Minecraft version: ${inventory.detectedMinecraftVersion}
            Target: $targetEdition
            Items (${inventory.items.size}): ${inventory.items.take(10).joinToString(", ")}
            Blocks (${inventory.blocks.size}): ${inventory.blocks.take(10).joinToString(", ")}
            Entities (${inventory.entities.size}): ${inventory.entities.take(10).joinToString(", ")}
            Recipes (${inventory.recipes.size}): ${inventory.recipes.take(8).joinToString(", ")}
            Scripts (${inventory.scripts.size}): ${inventory.scripts.take(8).joinToString(", ")}
            Java classes (${inventory.javaClasses.size}): ${inventory.javaClasses.take(10).joinToString(", ")}
            Dependencies: ${inventory.dependencies.take(10).joinToString(", ")}
            Broken JSONs: ${inventory.brokenJsonFiles.take(10).joinToString(", ")}

            Sample script/config content (truncated):
            ${sampleSourceCode.take(2500)}
        """.trimIndent()

        val rawJson = runWithFallback(primaryPlanModel, fallbackPlanModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty conversion plan.")
        }

        val obj = JSONObject(rawJson)
        val compatArr = obj.getJSONArray("compatibleNotes")
        val incompatArr = obj.getJSONArray("incompatibleAlternatives")
        return AiConversionPlan(
            summary = obj.getString("summary"),
            compatibleNotes = (0 until compatArr.length()).map { compatArr.getString(it) },
            incompatibleAlternatives = (0 until incompatArr.length()).map { incompatArr.getString(it) },
            scriptFilePath = obj.getString("scriptFilePath").ifBlank {
                if (mode == ConversionMode.JAVA_TO_BEDROCK) "BP/scripts/main.js"
                else "src/main/java/${inventory.modId}/ConvertedMod.java"
            },
            translatedScriptCode = obj.getString("translatedScriptCode")
        )
    }

    suspend fun repairFileContent(
        relativePath: String,
        brokenContent: String,
        platformLabel: String,
        targetVersion: String
    ): AiRepairResult {
        val prompt = """
            You are a Minecraft JSON/manifest/script repair engineer.
            Fix syntax errors, missing required schema fields, invalid versions, or broken references in the following file for $platformLabel (Minecraft $targetVersion).
            Preserve the author's original identifiers, item names, and logic wherever valid.

            File path: $relativePath
            Broken content:
            ${brokenContent.take(6000)}
        """.trimIndent()

        val rawJson = runWithFallback(primaryRepairModel, fallbackRepairModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                sb.append(chunk.text.orEmpty())
            }
            sb.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty repair response.")
        }

        val obj = JSONObject(rawJson)
        val fixedArr = obj.getJSONArray("issuesFixed")
        return AiRepairResult(
            fixedContent = obj.getString("fixedContent"),
            summary = obj.getString("summary"),
            issuesFixed = (0 until fixedArr.length()).map { fixedArr.getString(it) }
        )
    }

    suspend fun analyzeModStream(
        inventory: ModInventory,
        targetVersion: String,
        onChunk: (String) -> Unit
    ): String {
        val prompt = """
            Provide a crisp, honest technical analysis report for this Minecraft mod in Bahasa Indonesia mixed with clear technical Minecraft terms.
            Include:
            1. Ringkasan arsitektur mod asal (${inventory.platform.label})
            2. Penilaian kompatibilitas ke Minecraft $targetVersion (jangan mengklaim 100% kompatibel bila ada risiko)
            3. Risiko komponen tidak kompatibel (Java bytecode, Mixins, shader, Molang, Script API)
            4. Rekomendasi perbaikan & optimasi prioritas

            Data nyata hasil ekstraksi:
            - Nama mod: ${inventory.modName} (${inventory.modId} v${inventory.modVersion})
            - Versi MC terdeteksi: ${inventory.detectedMinecraftVersion}
            - Total file: ${inventory.totalFiles} (${inventory.totalUncompressedBytes} bytes)
            - Items: ${inventory.items.size} | Blocks: ${inventory.blocks.size} | Entities: ${inventory.entities.size}
            - Recipes: ${inventory.recipes.size} | Loot tables: ${inventory.lootTables.size}
            - Models: ${inventory.models.size} | Animations: ${inventory.animations.size}
            - Textures: ${inventory.textures.size} | Sounds: ${inventory.sounds.size}
            - Scripts: ${inventory.scripts.size} | Java classes: ${inventory.javaClasses.size}
            - JSON rusak: ${inventory.brokenJsonFiles.joinToString(", ").ifEmpty { "Tidak ada" }}
            - Missing texture references: ${inventory.missingReferences.take(8).joinToString("; ").ifEmpty { "Tidak ada" }}
            - Dependencies: ${inventory.dependencies.joinToString(", ").ifEmpty { "Tidak ada" }}
        """.trimIndent()

        return runWithFallback(primaryAnalyzerModel, fallbackAnalyzerModel) { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    onChunk(sb.toString())
                }
            }
            sb.toString()
        }
    }
}
