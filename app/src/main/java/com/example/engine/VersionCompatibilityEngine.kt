package com.example.engine

import com.example.domain.ConversionMode
import com.example.domain.ValidationStatus
import com.example.domain.VersionCompatibilityResult

object VersionCompatibilityEngine {

    private data class VersionSpec(
        val javaPackFormat: Int?,
        val bedrockMinEngine: List<Int>?,
        val verified: Boolean,
        val notes: List<String>
    )

    private val knownSpecs = mapOf(
        "1.20.1" to VersionSpec(
            javaPackFormat = 15,
            bedrockMinEngine = listOf(1, 20, 10),
            verified = true,
            notes = listOf(
                "Uses legacy Java NBT tags on items instead of 1.20.5+ data components.",
                "Recipes use classic crafting schema without component overrides."
            )
        ),
        "1.20.4" to VersionSpec(
            javaPackFormat = 22,
            bedrockMinEngine = listOf(1, 20, 60),
            verified = true,
            notes = listOf(
                "Java pack_format 22 / data pack format 26.",
                "Bedrock entity/item format_version 1.20.60 recommended."
            )
        ),
        "1.21" to VersionSpec(
            javaPackFormat = 34,
            bedrockMinEngine = listOf(1, 21, 0),
            verified = true,
            notes = listOf(
                "Java 1.21 uses Data Components API and renamed 'recipes'/'loot_tables' singular folders ('recipe'/'loot_table').",
                "Bedrock 1.21 supports @minecraft/server 1.11.0+."
            )
        ),
        "1.21.50" to VersionSpec(
            javaPackFormat = 46,
            bedrockMinEngine = listOf(1, 21, 50),
            verified = true,
            notes = listOf(
                "Bedrock 1.21.50 requires updated item/block component schema (format_version 1.21.50).",
                "Check experimental toggles for custom script UI features."
            )
        ),
        "1.21.60" to VersionSpec(
            javaPackFormat = 46,
            bedrockMinEngine = listOf(1, 21, 60),
            verified = true,
            notes = listOf(
                "Bedrock 1.21.60 updates block geometry and camera presets.",
                "Verify @minecraft/server module version matches target engine."
            )
        ),
        "1.21.80" to VersionSpec(
            javaPackFormat = 55,
            bedrockMinEngine = listOf(1, 21, 80),
            verified = true,
            notes = listOf(
                "Bedrock 1.21.80 uses modern component definitions and stricter JSON schema validation.",
                "Legacy molang queries may trigger deprecation warnings."
            )
        ),
        "1.26.50" to VersionSpec(
            javaPackFormat = null,
            bedrockMinEngine = listOf(1, 26, 50),
            verified = false,
            notes = listOf(
                "Version 1.26.50 is NOT yet verified in the official stable matrix — compatibility requires live testing in Minecraft.",
                "Output manifest uses requested min_engine_version [1, 26, 50] with format_version 2."
            )
        )
    )

    fun checkCompatibility(
        sourceVersion: String,
        targetVersion: String,
        mode: ConversionMode,
        dependencies: List<String>
    ): VersionCompatibilityResult {
        val cleanTarget = targetVersion.trim().ifEmpty { "1.21" }
        val cleanSource = sourceVersion.trim().ifEmpty { "Unknown" }
        val targetSpec = knownSpecs[cleanTarget]
        val parsedTarget = parseSemver(cleanTarget)
        val parsedSource = parseSemver(cleanSource)

        val breakingChanges = mutableListOf<String>()
        val dependencyNotes = mutableListOf<String>()

        if (targetSpec != null) {
            breakingChanges.addAll(targetSpec.notes)
        } else {
            breakingChanges.add(
                "Custom version '$cleanTarget' is unverified. Schema mapping falls back to the nearest major release and must be tested in-game."
            )
        }

        if (mode == ConversionMode.JAVA_TO_BEDROCK) {
            breakingChanges.add("Java bytecode (.class) cannot execute in Bedrock; only data/assets and AI-translated Script API stubs carry over.")
            breakingChanges.add("Java custom shaders & Mixins have no direct Bedrock equivalent.")
        } else if (mode == ConversionMode.BEDROCK_TO_JAVA) {
            breakingChanges.add("Bedrock @minecraft/server scripts must be re-authored as Java Fabric/Forge event handlers.")
            breakingChanges.add("Bedrock Molang animations convert as reference blueprints; GeckoLib or custom renderers are required for full parity.")
        }

        if (parsedSource != null && parsedTarget != null && parsedSource.first == 1 && parsedTarget.first == 1) {
            if (parsedSource.second < 21 && parsedTarget.second >= 21) {
                breakingChanges.add("Major transition 1.${parsedSource.second} → 1.${parsedTarget.second}: plural data directories and legacy NBT/item syntax changed.")
            }
            if (parsedTarget.second >= 26) {
                breakingChanges.add("Future/custom branch detected (1.${parsedTarget.second}.x). Compatibility cannot be claimed as verified.")
            }
        }

        if (dependencies.isEmpty()) {
            dependencyNotes.add("No external mod dependencies declared in source archive.")
        } else {
            dependencies.forEach { dep ->
                val lower = dep.lowercase()
                when {
                    lower.contains("fabric") -> dependencyNotes.add("$dep → Not needed on Bedrock; maps to Fabric Loader on Java.")
                    lower.contains("forge") || lower.contains("neoforge") -> dependencyNotes.add("$dep → Platform loader dependency; must be replaced by target API.")
                    lower.contains("@minecraft/server") -> dependencyNotes.add("$dep → Bedrock Script API module; pin version compatible with $cleanTarget.")
                    lower.contains("geckolib") -> dependencyNotes.add("$dep → Custom animation engine; Bedrock native animation JSON may partially replace it.")
                    else -> dependencyNotes.add("$dep → Manual verification required on target platform.")
                }
            }
        }

        val isVerified = targetSpec?.verified == true && parsedSource != null
        val status = when {
            targetSpec == null || !targetSpec.verified -> ValidationStatus.PARTIAL
            mode == ConversionMode.JAVA_TO_BEDROCK || mode == ConversionMode.BEDROCK_TO_JAVA -> ValidationStatus.PARTIAL
            else -> ValidationStatus.PASS
        }

        val summary = when {
            targetSpec == null ->
                "Custom target '$cleanTarget' is unverified. Proceed with caution and validate output inside Minecraft."
            !targetSpec.verified ->
                "Target '$cleanTarget' is preview/unverified. Manifest will target it, but in-game verification is required."
            mode == ConversionMode.AUTO_REPAIR || mode == ConversionMode.FORMAT_CONVERT ->
                "Schema mapping verified for $cleanTarget (pack_format=${targetSpec.javaPackFormat ?: "N/A"}, engine=${targetSpec.bedrockMinEngine?.joinToString(".")})."
            else ->
                "Cross-edition target $cleanTarget checked. Structural assets are supported; scripts/mixins require AI translation or manual review."
        }

        return VersionCompatibilityResult(
            sourceVersion = cleanSource,
            targetVersion = cleanTarget,
            status = status,
            isVerified = isVerified,
            targetPackFormat = targetSpec?.javaPackFormat ?: guessJavaPackFormat(parsedTarget),
            targetMinEngineVersion = targetSpec?.bedrockMinEngine ?: parsedTarget?.let { listOf(it.first, it.second, it.third) } ?: listOf(1, 21, 0),
            summary = summary,
            breakingChanges = breakingChanges,
            dependencyNotes = dependencyNotes
        )
    }

    private fun parseSemver(version: String): Triple<Int, Int, Int>? {
        val match = Regex("""(\d+)\.(\d+)(?:\.(\d+))?""").find(version) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        return Triple(major, minor, patch)
    }

    private fun guessJavaPackFormat(semver: Triple<Int, Int, Int>?): Int {
        if (semver == null) return 34
        return when {
            semver.second >= 21 && semver.third >= 80 -> 55
            semver.second >= 21 && semver.third >= 50 -> 46
            semver.second >= 21 -> 34
            semver.second == 20 && semver.third >= 4 -> 22
            semver.second == 20 -> 15
            else -> 15
        }
    }
}
