package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ConversionMode
import com.example.domain.ConversionReport
import com.example.domain.StageStatus
import com.example.domain.SupportedFormats
import com.example.domain.ValidationStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.ModDropZone
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.ErrorContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.ConverterUiState

@Composable
fun ConvertScreen(
    state: ConverterUiState,
    maxUploadMb: Int,
    onPickModFiles: () -> Unit,
    onPickImage: () -> Unit,
    onRemoveFile: (String) -> Unit,
    onClearFiles: () -> Unit,
    onSelectMode: (ConversionMode) -> Unit,
    onSelectTargetVersion: (String) -> Unit,
    onCustomVersionChange: (String) -> Unit,
    onStartConversion: (ConversionMode?) -> Unit,
    onViewReport: (ConversionReport) -> Unit,
    onExportFile: (sourcePath: String, suggestedName: String, label: String) -> Unit,
    onImportToMinecraft: (String) -> Unit,
    onShareFile: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    "CONVERT MOD STUDIO",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Pilih file mod, mode konversi, versi Minecraft tujuan, lalu pantau proses real-time.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Big Drop Zone
        item {
            ModDropZone(
                maxUploadMb = maxUploadMb,
                onPickFiles = onPickModFiles,
                onPickImage = onPickImage
            )
        }

        // Selected Files List
        if (state.selectedFiles.isNotEmpty() || state.isInspecting) {
            item {
                GlassCard(borderColor = BorderCyan.copy(alpha = 0.5f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "FILE TERPILIH (${state.selectedFiles.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        if (!state.isConverting) {
                            Text(
                                "Hapus Semua",
                                style = MaterialTheme.typography.labelSmall,
                                color = CoralError,
                                modifier = Modifier
                                    .clickable(onClick = onClearFiles)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (state.isInspecting) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = NeonEmerald
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Memindai struktur arsip & mendeteksi versi Minecraft...",
                                style = MaterialTheme.typography.bodySmall,
                                color = NeonEmerald
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.selectedFiles.forEach { mod ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (mod.isRejected) ErrorContainer.copy(alpha = 0.55f) else ObsidianVoid.copy(alpha = 0.55f))
                                    .border(
                                        1.dp,
                                        if (mod.isRejected) CoralError.copy(alpha = 0.5f) else BorderGlass,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (mod.isRejected) Icons.Filled.Error else Icons.AutoMirrored.Filled.InsertDriveFile,
                                    contentDescription = null,
                                    tint = if (mod.isRejected) CoralError else NeonEmerald,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        mod.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${mod.extension.uppercase()} • ${SupportedFormats.formatBytes(mod.sizeBytes)} • ${mod.inspectionStatus}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mod.isRejected) CoralError else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                    LinearProgressIndicator(
                                        progress = { mod.uploadProgress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 4.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = if (mod.isRejected) CoralError else NeonEmerald,
                                        trackColor = BorderGlass
                                    )
                                }
                                IconButton(
                                    onClick = { onRemoveFile(mod.id) },
                                    modifier = Modifier.testTag("remove_file_${mod.extension}")
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Hapus file ${mod.name}",
                                        tint = CoralError,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    state.inspectedInventory?.let { inv ->
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(EmeraldContainer.copy(alpha = 0.45f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    "${inv.modName} v${inv.modVersion} (${inv.platform.label})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    "MC ${inv.detectedMinecraftVersion} • ${inv.totalFiles} file • ${inv.items.size} items • ${inv.blocks.size} blocks • ${inv.textures.size} tex • ${inv.brokenJsonFiles.size} JSON rusak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }

        // Conversion Mode Selector Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "MODE KONVERSI",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonEmerald
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ModeToggleCard(
                        title = "JAVA TO\nBEDROCK",
                        subtitle = ".jar → .mcpack / .mcaddon",
                        selected = state.mode == ConversionMode.JAVA_TO_BEDROCK,
                        accent = NeonEmerald,
                        container = EmeraldContainer,
                        tag = "mode_java_to_bedrock_btn",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(ConversionMode.JAVA_TO_BEDROCK) }
                    )
                    ModeToggleCard(
                        title = "BEDROCK\nTO JAVA",
                        subtitle = ".mcpack → Fabric Project",
                        selected = state.mode == ConversionMode.BEDROCK_TO_JAVA,
                        accent = ElectricCyan,
                        container = CyanContainer,
                        tag = "mode_bedrock_to_java_btn",
                        modifier = Modifier.weight(1f),
                        onClick = { onSelectMode(ConversionMode.BEDROCK_TO_JAVA) }
                    )
                }
            }
        }

        // Minecraft Version Changer & Compatibility Checker
        item {
            GlassCard {
                Text(
                    "MINECRAFT VERSION CHANGER",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Source: ${state.inspectedInventory?.detectedMinecraftVersion ?: state.sourceVersion}  →  Target: ${if (state.targetVersion == "Custom Version") state.customVersionText.ifBlank { "Custom" } else state.targetVersion}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportedFormats.presetVersions.forEach { ver ->
                        val selected = state.targetVersion == ver
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTargetVersion(ver) },
                            label = {
                                Text(ver, style = MaterialTheme.typography.labelSmall)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = NeonEmerald,
                                containerColor = ObsidianVoid.copy(alpha = 0.6f),
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                selectedBorderColor = NeonEmerald,
                                borderColor = BorderGlass
                            ),
                            modifier = Modifier.testTag("version_chip_$ver")
                        )
                    }
                }

                AnimatedVisibility(visible = state.targetVersion == "Custom Version") {
                    OutlinedTextField(
                        value = state.customVersionText,
                        onValueChange = onCustomVersionChange,
                        label = { Text("Masukkan Versi Custom (contoh: 1.21.90)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .testTag("custom_version_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = BorderGlass,
                            focusedTextColor = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                        )
                    )
                }

                state.compatibilityResult?.let { compat ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (compat.isVerified) EmeraldContainer.copy(alpha = 0.35f)
                                else AmberContainer.copy(alpha = 0.45f)
                            )
                            .border(
                                1.dp,
                                if (compat.isVerified) BorderEmerald else AmberWarn.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (compat.isVerified) "COMPATIBILITY CHECKED" else "BELUM TERVERIFIKASI",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (compat.isVerified) NeonEmerald else AmberWarn,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(compat.status)
                        }
                        Text(
                            compat.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        compat.breakingChanges.take(3).forEach { note ->
                            Text(
                                "• $note",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Primary Start Conversion & Auto Repair Action Buttons
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onStartConversion(null) },
                    enabled = !state.isConverting && state.selectedFiles.any { !it.isRejected },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(54.dp)
                        .testTag("start_conversion_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NeonEmerald,
                        contentColor = ObsidianVoid
                    )
                ) {
                    if (state.isConverting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = ObsidianVoid
                        )
                    } else {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        if (state.isConverting) "PROSES..." else "START CONVERSION",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = { onStartConversion(ConversionMode.AUTO_REPAIR) },
                    enabled = !state.isConverting && state.selectedFiles.any { !it.isRejected },
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("auto_repair_quick_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, AmberWarn)
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, tint = AmberWarn, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        "REPAIR",
                        style = MaterialTheme.typography.labelLarge,
                        color = AmberWarn
                    )
                }
            }
        }

        // Real-Time 10-Stage Conversion Progress Tracker
        if (state.isConverting || state.progressPercent > 0) {
            item {
                GlassCard(borderColor = if (state.isConverting) BorderCyan else BorderEmerald) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.isConverting) {
                                PulsingLiveDot(ElectricCyan)
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                "REAL-TIME CONVERSION",
                                style = MaterialTheme.typography.labelMedium,
                                color = ElectricCyan
                            )
                        }
                        Text(
                            "${state.progressPercent}%${state.etaSeconds?.let { " • ~${it}d" } ?: ""}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.progressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = NeonEmerald,
                        trackColor = ObsidianVoid
                    )
                    if (state.currentProcessingFile.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Memproses: ${state.currentProcessingFile}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.stages.forEach { stage ->
                            val (dotColor, icon) = when (stage.status) {
                                StageStatus.DONE -> NeonEmerald to Icons.Filled.CheckCircle
                                StageStatus.ACTIVE -> ElectricCyan to null
                                StageStatus.WARNING -> AmberWarn to Icons.Filled.Warning
                                StageStatus.FAILED -> CoralError to Icons.Filled.Error
                                StageStatus.PENDING -> Color(0xFF435568) to null
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (icon != null) {
                                    Icon(icon, contentDescription = null, tint = dotColor, modifier = Modifier.size(16.dp))
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .padding(horizontal = 0.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "${stage.index + 1}. ${stage.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (stage.status == StageStatus.PENDING) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                if (stage.detail.isNotBlank()) {
                                    Text(
                                        stage.detail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = dotColor
                                    )
                                }
                            }
                        }
                    }

                    if (state.processLogs.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid)
                                .border(1.dp, BorderGlass, RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                "LIVE PROCESS LOG",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            state.processLogs.takeLast(8).forEach { log ->
                                Text(
                                    log,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonEmerald.copy(alpha = 0.9f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Conversion Completed Download & Import Panel
        state.activeReport?.let { report ->
            item {
                GlassCard(
                    borderColor = when (report.validationStatus) {
                        ValidationStatus.PASS -> BorderEmerald
                        ValidationStatus.PARTIAL -> AmberWarn.copy(alpha = 0.65f)
                        ValidationStatus.FAILED -> CoralError.copy(alpha = 0.7f)
                    },
                    backgroundColor = EmeraldContainer.copy(alpha = 0.25f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "CONVERSION COMPLETED",
                            style = MaterialTheme.typography.titleMedium,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(report.validationStatus)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        report.outputFileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "Format: ${report.outputFormat} • Target: MC ${report.targetVersion} • Ukuran: ${SupportedFormats.formatBytes(report.outputSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ElectricCyan
                    )
                    Text(
                        "Dikonversi: ${report.convertedFilesCount} file • Diperbaiki: ${report.repairedFilesCount} • Tidak kompatibel: ${report.incompatibleCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        report.mcpackPath?.let { path ->
                            DownloadActionRow(
                                label = "DOWNLOAD MCPACK",
                                accent = NeonEmerald,
                                onClick = { onExportFile(path, report.outputFileName.substringBeforeLast('.') + ".mcpack", "MCPACK") }
                            )
                        }
                        report.mcaddonPath?.let { path ->
                            DownloadActionRow(
                                label = "DOWNLOAD MCADDON",
                                accent = ElectricCyan,
                                onClick = { onExportFile(path, report.outputFileName.substringBeforeLast('.') + ".mcaddon", "MCADDON") }
                            )
                        }
                        report.zipPath?.let { path ->
                            DownloadActionRow(
                                label = "DOWNLOAD ZIP",
                                accent = NeonEmerald,
                                icon = Icons.Filled.FolderZip,
                                onClick = { onExportFile(path, report.outputFileName.substringBeforeLast('.') + ".zip", "ZIP") }
                            )
                        }
                        report.projectZipPath?.let { path ->
                            DownloadActionRow(
                                label = "DOWNLOAD PROJECT",
                                accent = ElectricCyan,
                                icon = Icons.Filled.FolderZip,
                                onClick = { onExportFile(path, report.outputFileName.substringBeforeLast('.') + "_project.zip", "PROJECT ZIP") }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onViewReport(report) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("view_report_button"),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderCyan)
                            ) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("REPORT", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                            }
                            val shareTarget = report.mcaddonPath ?: report.mcpackPath ?: report.zipPath
                            if (shareTarget != null) {
                                OutlinedButton(
                                    onClick = { onShareFile(shareTarget) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("share_output_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, BorderGlass)
                                ) {
                                    Icon(Icons.Filled.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("BAGIKAN", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onBackground)
                                }
                            }
                        }

                        val importTarget = report.mcaddonPath ?: report.mcpackPath
                        if (importTarget != null) {
                            Button(
                                onClick = { onImportToMinecraft(importTarget) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("import_to_minecraft_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Launch, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("IMPORT TO MINECRAFT", style = MaterialTheme.typography.labelLarge)
                            }
                            Text(
                                "Membuka file melalui mekanisme Android intent. Konfirmasi impor akhir terjadi langsung di dalam Minecraft.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ModeToggleCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = if (selected) container.copy(alpha = 0.78f) else ObsidianVoid.copy(alpha = 0.65f),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) accent else BorderGlass)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) accent else MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun DownloadActionRow(
    label: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Filled.Download,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag(label.lowercase().replace(' ', '_')),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f))
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = accent)
    }
}
