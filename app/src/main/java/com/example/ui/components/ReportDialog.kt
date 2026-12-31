package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.ConversionReport
import com.example.domain.SupportedFormats
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid

@Composable
fun ConversionReportDialog(
    report: ConversionReport,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp),
            shape = RoundedCornerShape(24.dp),
            color = CarbonSurface,
            border = BorderStroke(1.dp, BorderGlass)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            Icons.Filled.Description,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                "CONVERSION REPORT",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                report.outputFileName,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                        }
                    }
                    StatusPill(report.validationStatus)
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_report_dialog_button")
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Tutup laporan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = BorderGlass)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReportKeyValueBlock(
                        title = "RINGKASAN MOD",
                        rows = listOf(
                            "Mod Asal" to report.sourceModName,
                            "Platform Asal" to report.sourcePlatform,
                            "Versi Sumber → Tujuan" to "${report.sourceVersion} → ${report.targetVersion}",
                            "Mode Konversi" to report.mode.replace('_', ' '),
                            "Format & Ukuran" to "${report.outputFormat} • ${SupportedFormats.formatBytes(report.outputSizeBytes)}",
                            "File Diproses" to "${report.totalSourceFiles} sumber / ${report.convertedFilesCount} dikonversi",
                            "File Diperbaiki" to "${report.repairedFilesCount}",
                            "Tidak Kompatibel" to "${report.incompatibleCount}"
                        )
                    )

                    ReportKeyValueBlock(
                        title = "INVENTARIS ASET NYATA",
                        rows = listOf(
                            "Items" to "${report.items.size}",
                            "Blocks" to "${report.blocks.size}",
                            "Entities" to "${report.entities.size}",
                            "Textures" to "${report.textures.size}",
                            "Scripts" to "${report.scripts.size}",
                            "Dependencies" to report.dependencies.ifEmpty { listOf("Tidak ada") }.joinToString(", ")
                        )
                    )

                    if (report.validationChecks.isNotEmpty()) {
                        ReportListSection(
                            title = "PENGUJIAN VALIDASI OTOMATIS",
                            items = report.validationChecks,
                            accent = ElectricCyan,
                            icon = Icons.Filled.CheckCircle
                        )
                    }

                    if (report.aiNotes.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GlassPanel, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                "CATATAN AI ENGINE",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonEmerald
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                report.aiNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }

                    if (report.repairedIssues.isNotEmpty()) {
                        ReportListSection(
                            title = "PERBAIKAN YANG DITERAPKAN",
                            items = report.repairedIssues,
                            accent = NeonEmerald,
                            icon = Icons.Filled.Build
                        )
                    }

                    if (report.compatibleFeatures.isNotEmpty()) {
                        ReportListSection(
                            title = "FITUR KOMPATIBEL",
                            items = report.compatibleFeatures,
                            accent = NeonEmerald,
                            icon = Icons.Filled.CheckCircle
                        )
                    }

                    if (report.incompatibleFeatures.isNotEmpty()) {
                        ReportListSection(
                            title = "FITUR TIDAK KOMPATIBEL / PERINGATAN",
                            items = report.incompatibleFeatures,
                            accent = AmberWarn,
                            icon = Icons.Filled.Warning
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_close_report_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
                ) {
                    Text("TUTUP LAPORAN", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun ReportKeyValueBlock(title: String, rows: List<Pair<String, String>>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GlassPanel, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
        rows.forEach { (k, v) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(k, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.45f))
                Text(v, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.55f))
            }
        }
    }
}

@Composable
private fun ReportListSection(
    title: String,
    items: List<String>,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GlassPanel, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = accent)
        items.forEach { item ->
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (item.startsWith("FAIL")) CoralError else accent,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    item,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
