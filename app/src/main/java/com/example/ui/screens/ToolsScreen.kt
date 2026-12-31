package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.automirrored.filled.Launch
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ConversionRecordEntity
import com.example.domain.ConversionMode
import com.example.domain.FormatTarget
import com.example.domain.SupportedFormats
import com.example.domain.ValidationStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CoralError
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MatrixViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.AnalyzerAiState
import com.example.viewmodel.ConverterUiState
import com.example.viewmodel.ToolSubScreen
import java.io.File

@Composable
fun ToolsScreen(
    state: ConverterUiState,
    records: List<ConversionRecordEntity>,
    onOpenTool: (ToolSubScreen) -> Unit,
    onBackToHub: () -> Unit,
    onPickModFiles: () -> Unit,
    onPickTextureImage: () -> Unit,
    onRunAutoRepair: () -> Unit,
    onRunAiAnalysis: () -> Unit,
    onSelectFormatTarget: (FormatTarget) -> Unit,
    onRunFormatConvert: () -> Unit,
    onSelectTextureSize: (Int) -> Unit,
    onConvertTexture: () -> Unit,
    onExportFile: (sourcePath: String, suggestedName: String, label: String) -> Unit,
    onImportToMinecraft: (String) -> Unit,
    onSelectEditorEntry: (com.example.domain.EditableModEntry) -> Unit,
    onEditorTextChange: (String) -> Unit,
    onEditorAiFix: () -> Unit,
    onOpenRecordReport: (ConversionRecordEntity) -> Unit
) {
    if (state.activeTool != ToolSubScreen.Hub) {
        BackHandler(onBack = onBackToHub)
    }

    when (state.activeTool) {
        ToolSubScreen.Hub -> ToolsHubContent(onOpenTool)
        ToolSubScreen.Repair -> AutoRepairContent(state, onBackToHub, onPickModFiles, onRunAutoRepair)
        ToolSubScreen.Analyzer -> AiAnalyzerContent(state, onBackToHub, onPickModFiles, onRunAiAnalysis)
        ToolSubScreen.FormatConverter -> FormatConverterContent(state, onBackToHub, onPickModFiles, onSelectFormatTarget, onRunFormatConvert)
        ToolSubScreen.TextureConverter -> TextureConverterContent(state, onBackToHub, onPickTextureImage, onSelectTextureSize, onConvertTexture, onExportFile)
        ToolSubScreen.ModEditor -> ModEditorContent(state, onBackToHub, onPickModFiles, onSelectEditorEntry, onEditorTextChange, onEditorAiFix)
        ToolSubScreen.DownloadCenter -> DownloadCenterContent(records, onBackToHub, onExportFile, onImportToMinecraft, onOpenRecordReport)
    }
}

@Composable
private fun ToolTopHeader(title: String, subtitle: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("tool_back_button")
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Kembali",
                tint = ElectricCyan
            )
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ToolsHubContent(onOpenTool: (ToolSubScreen) -> Unit) {
    val tools = listOf(
        ToolTileInfo("AI Mod Repair", "Deteksi file rusak, perbaiki JSON/manifest, missing texture, dan validasi otomatis.", Icons.Filled.Build, AmberWarn, ToolSubScreen.Repair),
        ToolTileInfo("AI Mod Analyzer", "Laporan mendalam real-time menggunakan Gemini AI: struktur, item, block, entity, risiko.", Icons.Filled.AutoAwesome, ElectricCyan, ToolSubScreen.Analyzer),
        ToolTileInfo("Format Converter", "JAR → Bedrock Project, ZIP → MCPACK, Add-on → MCADDON, MCPACK → ZIP, dll.", Icons.Filled.Transform, NeonEmerald, ToolSubScreen.FormatConverter),
        ToolTileInfo("AI Texture Converter", "Cek transparansi & PNG, atlas power-of-two, ubah ukuran pixel art (16–256 px).", Icons.Filled.Image, MatrixViolet, ToolSubScreen.TextureConverter),
        ToolTileInfo("Mod Editor", "Edit JSON/manifest/script langsung dengan validasi sintaks live dan tombol AI Fix.", Icons.Filled.Code, ElectricCyan, ToolSubScreen.ModEditor),
        ToolTileInfo("Download Center", "Akses semua file .mcpack, .mcaddon, dan .zip siap unduh atau impor ke Minecraft.", Icons.Filled.Download, NeonEmerald, ToolSubScreen.DownloadCenter)
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text("AI MOD TOOLKIT", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                Text("Semua utilitas nyata untuk memperbaiki, menganalisis, mengedit, dan mengemas mod.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        items(tools) { item ->
            GlassCard(
                borderColor = item.accent.copy(alpha = 0.35f),
                onClick = { onOpenTool(item.target) },
                modifier = Modifier.testTag("tool_card_${item.target.javaClass.simpleName.lowercase()}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(item.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(item.icon, contentDescription = item.title, tint = item.accent, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                        Text(item.desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

private data class ToolTileInfo(
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val accent: Color,
    val target: ToolSubScreen
)

@Composable
private fun AutoRepairContent(
    state: ConverterUiState,
    onBack: () -> Unit,
    onPickModFiles: () -> Unit,
    onRunAutoRepair: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopHeader("AI MOD REPAIR", "Perbaiki JSON rusak, manifest, dan struktur folder.", onBack) }
        item {
            GlassCard(borderColor = AmberWarn.copy(alpha = 0.5f)) {
                Text("DIAGNOSTIK SAAT INI", style = MaterialTheme.typography.labelMedium, color = AmberWarn)
                Spacer(modifier = Modifier.height(8.dp))
                val inv = state.inspectedInventory
                if (inv == null) {
                    Text("Belum ada file mod dimuat. Pilih file untuk mulai memeriksa kerusakan.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = onPickModFiles, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("PILIH FILE MOD", color = ElectricCyan)
                    }
                } else {
                    Text("${inv.modName} (${inv.platform.label})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• JSON rusak terdeteksi: ${inv.brokenJsonFiles.size}", style = MaterialTheme.typography.bodySmall, color = if (inv.brokenJsonFiles.isEmpty()) NeonEmerald else CoralError)
                    Text("• Missing texture refs: ${inv.missingReferences.size}", style = MaterialTheme.typography.bodySmall, color = if (inv.missingReferences.isEmpty()) NeonEmerald else AmberWarn)
                    Text("• Manifest valid: ${if (inv.hasManifest || inv.hasPackMcmeta) "Ditemukan" else "Belum ada (akan dibuat otomatis)"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                    inv.brokenJsonFiles.take(6).forEach { broken ->
                        Text("  ↳ $broken", style = MaterialTheme.typography.labelSmall, color = CoralError)
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onRunAutoRepair,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("auto_repair_mod_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberWarn, contentColor = ObsidianVoid)
                    ) {
                        Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("AUTO REPAIR MOD", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun AiAnalyzerContent(
    state: ConverterUiState,
    onBack: () -> Unit,
    onPickModFiles: () -> Unit,
    onRunAiAnalysis: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopHeader("AI MOD ANALYZER", "Analisis mendalam real-time dengan Firebase AI Logic.", onBack) }
        item {
            val inv = state.inspectedInventory
            GlassCard(borderColor = BorderCyan) {
                if (inv == null) {
                    Text("Upload file mod terlebih dahulu untuk mendapatkan analisis struktur & AI report.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = onPickModFiles, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("PILIH FILE MOD", color = ElectricCyan)
                    }
                } else {
                    Text(inv.modName, style = MaterialTheme.typography.titleMedium, color = NeonEmerald)
                    Text("${inv.platform.label} • Versi ${inv.modVersion} • MC ${inv.detectedMinecraftVersion}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Items: ${inv.items.size} | Blocks: ${inv.blocks.size} | Entities: ${inv.entities.size} | Recipes: ${inv.recipes.size}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text("Textures: ${inv.textures.size} | Sounds: ${inv.sounds.size} | Scripts: ${inv.scripts.size} | Java Classes: ${inv.javaClasses.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onRunAiAnalysis,
                        enabled = state.analyzerAiState !is AnalyzerAiState.Loading && state.analyzerAiState !is AnalyzerAiState.Streaming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("run_ai_analyzer_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianVoid)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("JALANKAN ANALISIS AI", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        item {
            when (val aiState = state.analyzerAiState) {
                AnalyzerAiState.Idle -> {}
                AnalyzerAiState.Loading -> {
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ElectricCyan, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Menghubungi Gemini AI via Firebase AI Logic...", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        }
                    }
                }
                is AnalyzerAiState.Streaming -> {
                    GlassCard(borderColor = BorderCyan) {
                        Text("STREAMING AI REPORT...", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(aiState.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                is AnalyzerAiState.Done -> {
                    GlassCard(borderColor = BorderEmerald) {
                        Text("HASIL ANALISIS AI", style = MaterialTheme.typography.labelMedium, color = NeonEmerald)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(aiState.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                is AnalyzerAiState.Error -> {
                    GlassCard(borderColor = CoralError) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Error, contentDescription = null, tint = CoralError)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(aiState.message, style = MaterialTheme.typography.bodySmall, color = CoralError)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatConverterContent(
    state: ConverterUiState,
    onBack: () -> Unit,
    onPickModFiles: () -> Unit,
    onSelectFormatTarget: (FormatTarget) -> Unit,
    onRunFormatConvert: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ToolTopHeader("FORMAT CONVERTER", "Ubah struktur arsip mod sesuai schema tujuan.", onBack) }
        if (state.selectedFiles.isEmpty()) {
            item {
                GlassCard {
                    Text("Belum ada file arsip terpilih.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onPickModFiles, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("PILIH FILE MOD / ZIP / MCPACK", color = NeonEmerald)
                    }
                }
            }
        }
        items(FormatTarget.entries) { target ->
            val selected = state.selectedFormatTarget == target
            GlassCard(
                borderColor = if (selected) NeonEmerald else BorderGlass,
                backgroundColor = if (selected) EmeraldContainer.copy(alpha = 0.45f) else ObsidianVoid.copy(alpha = 0.65f),
                onClick = { onSelectFormatTarget(target) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(target.display, style = MaterialTheme.typography.titleSmall, color = if (selected) NeonEmerald else MaterialTheme.colorScheme.onBackground)
                        Text(target.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (selected) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = NeonEmerald)
                    }
                }
            }
        }
        item {
            Button(
                onClick = onRunFormatConvert,
                enabled = state.selectedFiles.any { !it.isRejected } && !state.isConverting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("run_format_convert_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
            ) {
                Text("KONVERSI KE .${state.selectedFormatTarget.extension.uppercase()}", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TextureConverterContent(
    state: ConverterUiState,
    onBack: () -> Unit,
    onPickTextureImage: () -> Unit,
    onSelectTextureSize: (Int) -> Unit,
    onConvertTexture: () -> Unit,
    onExportFile: (String, String, String) -> Unit
) {
    val sizes = listOf(16, 32, 64, 128, 256, 512)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopHeader("AI TEXTURE CONVERTER", "Validasi PNG, transparansi, atlas, & resize pixel art.", onBack) }
        item {
            GlassCard(borderColor = MatrixViolet.copy(alpha = 0.5f)) {
                OutlinedButton(
                    onClick = onPickTextureImage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_texture_button"),
                    border = BorderStroke(1.dp, ElectricCyan)
                ) {
                    Icon(Icons.Filled.Image, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PILIH GAMBAR / TEXTURE", color = ElectricCyan)
                }

                state.textureAnalysis?.let { tex ->
                    Spacer(modifier = Modifier.height(12.dp))
                    val previewPath = state.textureConvertedPath ?: tex.sourcePath
                    if (!previewPath.isNullOrBlank()) {
                        AsyncImage(
                            model = File(previewPath),
                            contentDescription = tex.fileName,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ObsidianVoid)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                    Text(tex.fileName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                    Text("Resolusi: ${tex.width}×${tex.height} • Alpha: ${if (tex.hasAlpha) "Ya (Transparan)" else "Tidak"} • PNG: ${if (tex.isPng) "Valid" else "Non-PNG"}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    Text(tex.statusNote, style = MaterialTheme.typography.bodySmall, color = if (tex.isPowerOfTwo && tex.isPng) NeonEmerald else AmberWarn)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text("UKURAN TARGET (PIXEL)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sizes.forEach { sz ->
                        val selected = state.textureTargetSize == sz
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectTextureSize(sz) },
                            label = { Text("${sz}×${sz}", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = NeonEmerald
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onConvertTexture,
                    enabled = state.textureInputFile != null && !state.isConvertingTexture,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("convert_texture_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
                ) {
                    Text(if (state.isConvertingTexture) "MEMPROSES..." else "KONVERSI KE ${state.textureTargetSize}×${state.textureTargetSize} PNG", style = MaterialTheme.typography.labelLarge)
                }
                state.textureConvertedPath?.let { outPath ->
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { onExportFile(outPath, File(outPath).name, "TEXTURE PNG") },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        border = BorderStroke(1.dp, BorderCyan)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, tint = ElectricCyan)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("SIMPAN TEXTURE PNG", color = ElectricCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun ModEditorContent(
    state: ConverterUiState,
    onBack: () -> Unit,
    onPickModFiles: () -> Unit,
    onSelectEntry: (com.example.domain.EditableModEntry) -> Unit,
    onTextChange: (String) -> Unit,
    onAiFix: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopHeader("MOD EDITOR", "Edit JSON, manifest, & script dengan AI Fix.", onBack) }
        if (state.editorEntries.isEmpty()) {
            item {
                GlassCard {
                    Text("Belum ada file teks/JSON dari mod yang dimuat. Pilih arsip mod untuk diedit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(onClick = onPickModFiles, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text("PILIH FILE MOD", color = ElectricCyan)
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.editorEntries.forEach { entry ->
                        val selected = state.selectedEditorEntry?.relativePath == entry.relativePath
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectEntry(entry) },
                            label = {
                                Text(
                                    entry.relativePath.substringAfterLast('/'),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!entry.isValidJson) CoralError else if (selected) NeonEmerald else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        )
                    }
                }
            }
            state.selectedEditorEntry?.let { entry ->
                item {
                    GlassCard(borderColor = if (entry.isValidJson) BorderEmerald else CoralError) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                entry.relativePath,
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                if (entry.isValidJson) "VALID" else "SYNTAX ERROR",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.isValidJson) NeonEmerald else CoralError,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = entry.content,
                            onValueChange = onTextChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .testTag("mod_editor_textfield"),
                            textStyle = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonEmerald,
                                unfocusedBorderColor = BorderGlass,
                                focusedTextColor = MaterialTheme.colorScheme.onBackground,
                                unfocusedTextColor = MaterialTheme.colorScheme.onBackground
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onAiFix,
                            enabled = !state.isEditorAiFixing,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("editor_ai_fix_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberWarn, contentColor = ObsidianVoid)
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (state.isEditorAiFixing) "MEMPERBAIKI..." else "PERBAIKI DENGAN AI", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadCenterContent(
    records: List<ConversionRecordEntity>,
    onBack: () -> Unit,
    onExportFile: (String, String, String) -> Unit,
    onImportToMinecraft: (String) -> Unit,
    onOpenReport: (ConversionRecordEntity) -> Unit
) {
    val available = records.filter { rec ->
        listOf(rec.mcpackPath, rec.mcaddonPath, rec.zipPath, rec.projectZipPath)
            .any { !it.isNullOrBlank() && File(it).exists() }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { ToolTopHeader("DOWNLOAD CENTER", "Semua hasil konversi yang masih tersedia di perangkat.", onBack) }
        if (available.isEmpty()) {
            item {
                GlassCard {
                    Text("Belum ada file siap diunduh. Jalankan konversi untuk membuat file .mcpack, .mcaddon, atau .zip.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            items(available, key = { it.id }) { rec ->
                val status = runCatching { ValidationStatus.valueOf(rec.validationStatus) }.getOrDefault(ValidationStatus.PARTIAL)
                GlassCard(borderColor = BorderEmerald.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.outputFileName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                            Text("MC ${rec.targetVersion} • ${SupportedFormats.formatBytes(rec.outputSizeBytes)}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        StatusPill(status)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val bestDownload = rec.mcaddonPath ?: rec.mcpackPath ?: rec.zipPath ?: rec.projectZipPath
                        if (!bestDownload.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = { onExportFile(bestDownload, File(bestDownload).name, rec.outputFormat) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Filled.Download, contentDescription = null, tint = NeonEmerald, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("UNDUH", color = NeonEmerald, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        val importable = rec.mcaddonPath ?: rec.mcpackPath
                        if (!importable.isNullOrBlank()) {
                            Button(
                                onClick = { onImportToMinecraft(importable) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald, contentColor = ObsidianVoid)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Launch, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("MINECRAFT", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Lihat Laporan Lengkap",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        modifier = Modifier.clickable { onOpenReport(rec) }.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}
