package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.local.ConversionRecordEntity
import com.example.domain.SupportedFormats
import com.example.domain.ValidationStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    records: List<ConversionRecordEntity>,
    onOpenReport: (ConversionRecordEntity) -> Unit,
    onExportFile: (sourcePath: String, suggestedName: String, label: String) -> Unit,
    onImportToMinecraft: (String) -> Unit,
    onDeleteRecord: (ConversionRecordEntity) -> Unit,
    onClearAll: () -> Unit
) {
    val emptyPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_vault_1798706327000)
    } else {
        null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("CONVERSION HISTORY", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    Text("${records.size} catatan tersimpan lokal di database", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (records.isNotEmpty()) {
                    IconButton(onClick = onClearAll, modifier = Modifier.testTag("clear_history_button")) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "Hapus semua riwayat", tint = CoralError)
                    }
                }
            }
        }

        if (records.isEmpty()) {
            item {
                GlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_empty_vault_1798706327000,
                            contentDescription = "Empty history vault",
                            placeholder = emptyPainter,
                            error = emptyPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Belum Ada Riwayat Konversi", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            "Setiap proses konversi atau perbaikan mod akan disimpan otomatis di sini beserta tombol unduh ulang.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(records, key = { it.id }) { rec ->
                val status = runCatching { ValidationStatus.valueOf(rec.validationStatus) }.getOrDefault(ValidationStatus.PARTIAL)
                val dateFmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(Date(rec.timestampMs))
                val downloadablePath = listOf(rec.mcaddonPath, rec.mcpackPath, rec.zipPath, rec.projectZipPath)
                    .firstOrNull { !it.isNullOrBlank() && File(it).exists() }

                GlassCard(borderColor = if (downloadablePath != null) BorderCyan.copy(alpha = 0.4f) else BorderGlass) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.outputFileName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Sumber: ${rec.sourceFileName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${rec.mode.replace('_', ' ')} • MC ${rec.targetVersion} • $dateFmt", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(status)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { onOpenReport(rec) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Description, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("REPORT", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        if (downloadablePath != null) {
                            Button(
                                onClick = { onExportFile(downloadablePath, File(downloadablePath).name, rec.outputFormat) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("UNDUH", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        IconButton(onClick = { onDeleteRecord(rec) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Hapus riwayat", tint = CoralError)
                        }
                    }
                    val importable = rec.mcaddonPath ?: rec.mcpackPath
                    if (!importable.isNullOrBlank() && File(importable).exists()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Import to Minecraft",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clickable { onImportToMinecraft(importable) }
                                .padding(vertical = 4.dp)
                        )
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onMaxUploadMbChange: (Int) -> Unit,
    onAiDeepConversionChange: (Boolean) -> Unit,
    onAutoRepairChange: (Boolean) -> Unit,
    onAutoCleanupChange: (Boolean) -> Unit,
    onPixelArtFilterChange: (Boolean) -> Unit,
    onDefaultFormatChange: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Konfigurasi mesin konversi, batas ukuran, keamanan, dan kualitas tekstur.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Configurable Upload Limit
        item {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Batas Ukuran Upload Maksimal", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    Text("${settings.maxUploadMb} MB", style = MaterialTheme.typography.labelMedium, color = NeonEmerald)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Slider(
                    value = settings.maxUploadMb.toFloat(),
                    onValueChange = { onMaxUploadMbChange(it.toInt()) },
                    valueRange = 50f..1000f,
                    steps = 18,
                    colors = SliderDefaults.colors(
                        thumbColor = NeonEmerald,
                        activeTrackColor = NeonEmerald,
                        inactiveTrackColor = BorderGlass
                    )
                )
                Text("Default 500 MB. File melebihi batas ini akan otomatis ditolak.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Default Format Selector
        item {
            GlassCard {
                Text("Format Output Utama", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("mcaddon", "mcpack", "zip").forEach { fmt ->
                        val selected = settings.defaultOutputFormat == fmt
                        FilterChip(
                            selected = selected,
                            onClick = { onDefaultFormatChange(fmt) },
                            label = { Text(".${fmt.uppercase()}", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = NeonEmerald
                            )
                        )
                    }
                }
            }
        }

        // Toggle Switches
        item {
            GlassCard {
                SettingsToggleRow(
                    title = "AI Script Rewrite (Firebase AI Logic)",
                    subtitle = "Gunakan Gemini untuk membuat skrip pengganti lintas edisi & laporan konversi.",
                    checked = settings.aiDeepConversionEnabled,
                    onCheckedChange = onAiDeepConversionChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Auto Repair Sebelum Packaging",
                    subtitle = "Otomatis perbaiki JSON rusak & buat manifest yang hilang sebelum validasi.",
                    checked = settings.autoRepairBeforePackage,
                    onCheckedChange = onAutoRepairChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Crisp Pixel-Art Texture Scaling",
                    subtitle = "Gunakan nearest-neighbor agar tekstur Minecraft tetap tajam tanpa blur.",
                    checked = settings.textureFilterPixelArt,
                    onCheckedChange = onPixelArtFilterChange
                )
                Spacer(modifier = Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Auto Cleanup File Sementara",
                    subtitle = "Hapus cache ekstraksi terisolasi secara otomatis setelah proses selesai.",
                    checked = settings.autoCleanupTempFiles,
                    onCheckedChange = onAutoCleanupChange
                )
            }
        }

        // Security Guarantees Info Card
        item {
            GlassCard(borderColor = BorderCyan.copy(alpha = 0.45f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("KEAMANAN SISTEM", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "• Proteksi ZIP Bomb (batas jumlah entri, ukuran total & rasio kompresi)\n" +
                        "• Proteksi Zip Slip (mencegah path traversal keluar direktori sandbox)\n" +
                        "• Tidak pernah mengeksekusi bytecode .class / native .so / .exe\n" +
                        "• Akses file zero-permission via Android Storage Access Framework & FileProvider",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianVoid,
                checkedTrackColor = NeonEmerald,
                uncheckedTrackColor = BorderGlass
            )
        )
    }
}
