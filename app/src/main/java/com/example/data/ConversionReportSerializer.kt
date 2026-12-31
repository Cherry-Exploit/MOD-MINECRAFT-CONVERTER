package com.example.data

import com.example.domain.ConversionReport
import com.example.domain.ValidationStatus
import org.json.JSONArray
import org.json.JSONObject

object ConversionReportSerializer {
    fun toJson(report: ConversionReport): String {
        return JSONObject().apply {
            put("jobId", report.jobId)
            put("sourceModName", report.sourceModName)
            put("sourcePlatform", report.sourcePlatform)
            put("sourceVersion", report.sourceVersion)
            put("targetVersion", report.targetVersion)
            put("mode", report.mode)
            put("outputFileName", report.outputFileName)
            put("outputFormat", report.outputFormat)
            put("outputSizeBytes", report.outputSizeBytes)
            put("totalSourceFiles", report.totalSourceFiles)
            put("convertedFilesCount", report.convertedFilesCount)
            put("repairedFilesCount", report.repairedFilesCount)
            put("incompatibleCount", report.incompatibleCount)
            put("validationStatus", report.validationStatus.name)
            put("items", JSONArray(report.items))
            put("blocks", JSONArray(report.blocks))
            put("entities", JSONArray(report.entities))
            put("textures", JSONArray(report.textures))
            put("scripts", JSONArray(report.scripts))
            put("dependencies", JSONArray(report.dependencies))
            put("compatibleFeatures", JSONArray(report.compatibleFeatures))
            put("incompatibleFeatures", JSONArray(report.incompatibleFeatures))
            put("repairedIssues", JSONArray(report.repairedIssues))
            put("validationChecks", JSONArray(report.validationChecks))
            put("aiNotes", report.aiNotes)
            put("mcpackPath", report.mcpackPath ?: "")
            put("mcaddonPath", report.mcaddonPath ?: "")
            put("zipPath", report.zipPath ?: "")
            put("projectZipPath", report.projectZipPath ?: "")
        }.toString()
    }

    fun fromJson(json: String): ConversionReport? {
        return runCatching {
            val obj = JSONObject(json)
            ConversionReport(
                jobId = obj.optString("jobId"),
                sourceModName = obj.optString("sourceModName"),
                sourcePlatform = obj.optString("sourcePlatform"),
                sourceVersion = obj.optString("sourceVersion"),
                targetVersion = obj.optString("targetVersion"),
                mode = obj.optString("mode"),
                outputFileName = obj.optString("outputFileName"),
                outputFormat = obj.optString("outputFormat"),
                outputSizeBytes = obj.optLong("outputSizeBytes"),
                totalSourceFiles = obj.optInt("totalSourceFiles"),
                convertedFilesCount = obj.optInt("convertedFilesCount"),
                repairedFilesCount = obj.optInt("repairedFilesCount"),
                incompatibleCount = obj.optInt("incompatibleCount"),
                validationStatus = runCatching {
                    ValidationStatus.valueOf(obj.optString("validationStatus", "PARTIAL"))
                }.getOrDefault(ValidationStatus.PARTIAL),
                items = obj.optStringList("items"),
                blocks = obj.optStringList("blocks"),
                entities = obj.optStringList("entities"),
                textures = obj.optStringList("textures"),
                scripts = obj.optStringList("scripts"),
                dependencies = obj.optStringList("dependencies"),
                compatibleFeatures = obj.optStringList("compatibleFeatures"),
                incompatibleFeatures = obj.optStringList("incompatibleFeatures"),
                repairedIssues = obj.optStringList("repairedIssues"),
                validationChecks = obj.optStringList("validationChecks"),
                aiNotes = obj.optString("aiNotes"),
                mcpackPath = obj.optString("mcpackPath").ifBlank { null },
                mcaddonPath = obj.optString("mcaddonPath").ifBlank { null },
                zipPath = obj.optString("zipPath").ifBlank { null },
                projectZipPath = obj.optString("projectZipPath").ifBlank { null }
            )
        }.getOrNull()
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).map { arr.optString(it) }
    }
}
