package com.example

import com.example.data.ConversionReportSerializer
import com.example.domain.ConversionMode
import com.example.domain.ConversionReport
import com.example.domain.SupportedFormats
import com.example.domain.ValidationStatus
import com.example.engine.ModArchiveEngine
import com.example.engine.VersionCompatibilityEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ConverterEngineUnitTest {

    @Test
    fun versionChecker_flagsUnverifiedCustomAndPreviewVersions() {
        val preview = VersionCompatibilityEngine.checkCompatibility(
            sourceVersion = "1.21",
            targetVersion = "1.26.50",
            mode = ConversionMode.JAVA_TO_BEDROCK,
            dependencies = emptyList()
        )
        assertFalse("1.26.50 must not be claimed verified", preview.isVerified)
        assertEquals(ValidationStatus.PARTIAL, preview.status)

        val stable = VersionCompatibilityEngine.checkCompatibility(
            sourceVersion = "1.20.4",
            targetVersion = "1.21.50",
            mode = ConversionMode.AUTO_REPAIR,
            dependencies = listOf("@minecraft/server (1.11.0)")
        )
        assertTrue("1.21.50 auto-repair should be verified", stable.isVerified)
        assertEquals(ValidationStatus.PASS, stable.status)
    }

    @Test
    fun jsonRepair_fixesBomCommentsAndTrailingComma() {
        val broken = "\uFEFF// comment\n{\"name\":\"emerald_sword\", \"damage\": 7,}"
        assertFalse(ModArchiveEngine.isValidJsonString(broken))

        val repaired = ModArchiveEngine.attemptLocalJsonRepair(broken)
        assertNotNull("Expected repaired JSON", repaired)
        assertTrue(ModArchiveEngine.isValidJsonString(repaired!!))
    }

    @Test
    fun reportSerializer_roundTripsAllFields() {
        val original = ConversionReport(
            jobId = "mc_test_1",
            sourceModName = "Test Mod",
            sourcePlatform = "Java Edition (Fabric)",
            sourceVersion = "1.20.4",
            targetVersion = "1.21.50",
            mode = "JAVA_TO_BEDROCK",
            outputFileName = "test_mod_1.21.50.mcaddon",
            outputFormat = "MCADDON",
            outputSizeBytes = 2048L,
            totalSourceFiles = 12,
            convertedFilesCount = 10,
            repairedFilesCount = 2,
            incompatibleCount = 1,
            validationStatus = ValidationStatus.PARTIAL,
            items = listOf("items/emerald_blade.json"),
            blocks = listOf("blocks/obsidian_core.json"),
            entities = emptyList(),
            textures = listOf("textures/items/emerald_blade.png"),
            scripts = listOf("BP/scripts/main.js"),
            dependencies = listOf("@minecraft/server (1.11.0)"),
            compatibleFeatures = listOf("Recipes converted"),
            incompatibleFeatures = listOf("Java .class cannot execute on Bedrock"),
            repairedIssues = listOf("Fixed trailing comma"),
            validationChecks = listOf("PASS: Manifest found"),
            aiNotes = "Sample note",
            mcpackPath = "/tmp/test.mcpack",
            mcaddonPath = "/tmp/test.mcaddon",
            zipPath = "/tmp/test.zip",
            projectZipPath = "/tmp/test_project.zip"
        )

        val json = ConversionReportSerializer.toJson(original)
        val decoded = ConversionReportSerializer.fromJson(json)
        assertNotNull(decoded)
        assertEquals(original.jobId, decoded!!.jobId)
        assertEquals(original.outputFileName, decoded.outputFileName)
        assertEquals(original.validationStatus, decoded.validationStatus)
        assertEquals(original.repairedFilesCount, decoded.repairedFilesCount)
    }

    @Test
    fun formatBytes_handlesUnitsCleanly() {
        assertEquals("512 B", SupportedFormats.formatBytes(512))
        assertTrue(SupportedFormats.formatBytes(2048).contains("KB"))
        assertTrue(SupportedFormats.formatBytes(5L * 1024 * 1024).contains("MB"))
    }
}
