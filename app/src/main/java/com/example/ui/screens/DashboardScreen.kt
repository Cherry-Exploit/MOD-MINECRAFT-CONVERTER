package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ConversionRecordEntity
import com.example.data.local.DashboardStats
import com.example.domain.ConversionMode
import com.example.domain.SupportedFormats
import com.example.domain.ValidationStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.PulsingLiveDot
import com.example.ui.components.StatTile
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderCyan
import com.example.ui.theme.BorderEmerald
import com.example.ui.theme.BorderGlass
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.MatrixViolet
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.MainTab
import com.example.viewmodel.ToolSubScreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    stats: DashboardStats,
    recentRecords: List<ConversionRecordEntity>,
    onStartMode: (ConversionMode) -> Unit,
    onOpenTab: (MainTab) -> Unit,
    onOpenTool: (ToolSubScreen) -> Unit,
    onOpenRecord: (ConversionRecordEntity) -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_banner_1798706326693)
    } else {
        null
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, BorderEmerald.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_banner_1798706326693,
                    contentDescription = "Minecraft Mod Converter Ultimate Hero Banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    ObsidianVoid.copy(alpha = 0.92f),
                                    ObsidianVoid.copy(alpha = 0.72f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(EmeraldContainer.copy(alpha = 0.85f))
                            .border(1.dp, NeonEmerald.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        PulsingLiveDot(NeonEmerald)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "GEMINI AI ENGINE ACTIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "MINECRAFT MOD\nCONVERTER ULTIMATE",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        lineHeight = 28.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "THE ULTIMATE AI-POWERED MINECRAFT MOD CONVERSION PLATFORM.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        lineHeight = 14.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "ONE MOD. TWO EDITIONS. UNLIMITED POSSIBILITIES.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Real Live Room-Backed Statistics Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "STATISTIK NYATA",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "Mod Diproses",
                        value = "${stats.totalProcessed}",
                        icon = Icons.Filled.Inventory2,
                        accent = ElectricCyan,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Konversi Berhasil",
                        value = "${stats.totalSucceeded}",
                        icon = Icons.Filled.CheckCircle,
                        accent = NeonEmerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = "File Diperbaiki",
                        value = "${stats.totalRepaired}",
                        icon = Icons.Filled.Build,
                        accent = AmberWarn,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Siap Diunduh",
                        value = "${stats.totalReadyToDownload}",
                        icon = Icons.Filled.Download,
                        accent = MatrixViolet,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Two Big Primary Conversion Mode Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "PILIH MODE KONVERSI UTAMA",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonEmerald
                )
                ModeLaunchCard(
                    title = "JAVA TO BEDROCK",
                    subtitle = "Konversi .jar Fabric/Forge/NeoForge → Add-On Bedrock (.mcpack / .mcaddon)",
                    accent = NeonEmerald,
                    container = EmeraldContainer,
                    border = BorderEmerald,
                    badge = "BP + RP + SCRIPT API",
                    tag = "home_java_to_bedrock_card",
                    onClick = { onStartMode(ConversionMode.JAVA_TO_BEDROCK) }
                )
                ModeLaunchCard(
                    title = "BEDROCK TO JAVA",
                    subtitle = "Konversi .mcpack / .mcaddon Bedrock → Proyek Mod Java Edition (Fabric)",
                    accent = ElectricCyan,
                    container = CyanContainer,
                    border = BorderCyan,
                    badge = "ASSETS + DATA + JAVA",
                    tag = "home_bedrock_to_java_card",
                    onClick = { onStartMode(ConversionMode.BEDROCK_TO_JAVA) }
                )
            }
        }

        // Full Dashboard Quick Actions Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "SEMUA MODUL DASHBOARD",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val tiles = listOf(
                    DashboardModule("Convert Mod", Icons.Filled.SwapHoriz, NeonEmerald) { onOpenTab(MainTab.Convert) },
                    DashboardModule("AI Mod Repair", Icons.Filled.Build, AmberWarn) { onOpenTool(ToolSubScreen.Repair) },
                    DashboardModule("AI Mod Analyzer", Icons.Filled.AutoAwesome, ElectricCyan) { onOpenTool(ToolSubScreen.Analyzer) },
                    DashboardModule("Version Changer", Icons.Filled.Tune, NeonEmerald) { onOpenTab(MainTab.Convert) },
                    DashboardModule("Format Converter", Icons.Filled.Transform, ElectricCyan) { onOpenTool(ToolSubScreen.FormatConverter) },
                    DashboardModule("Mod Editor", Icons.Filled.Code, MatrixViolet) { onOpenTool(ToolSubScreen.ModEditor) },
                    DashboardModule("Conversion History", Icons.Filled.History, AmberWarn) { onOpenTab(MainTab.History) },
                    DashboardModule("Download Center", Icons.Filled.Download, NeonEmerald) { onOpenTool(ToolSubScreen.DownloadCenter) },
                    DashboardModule("Settings", Icons.Filled.Settings, ElectricCyan) { onOpenTab(MainTab.Settings) }
                )
                tiles.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            QuickModuleTile(item, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Recent Real Conversions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "AKTIVITAS TERBARU",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                if (recentRecords.isNotEmpty()) {
                    Text(
                        "Lihat Semua",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonEmerald,
                        modifier = Modifier
                            .clickable { onOpenTab(MainTab.History) }
                            .padding(vertical = 4.dp)
                    )
                }
            }
        }

        if (recentRecords.isEmpty()) {
            item {
                GlassCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.Layers,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Belum ada konversi dijalankan",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                "Statistik di atas dihitung dari database lokal nyata. Pilih file mod untuk memulai.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(recentRecords.take(3), key = { it.id }) { rec ->
                val status = runCatching { ValidationStatus.valueOf(rec.validationStatus) }.getOrDefault(ValidationStatus.PARTIAL)
                val dateFmt = SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(rec.timestampMs))
                GlassCard(onClick = { onOpenRecord(rec) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                rec.outputFileName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${rec.mode.replace('_', ' ')} • MC ${rec.targetVersion} • ${SupportedFormats.formatBytes(rec.outputSizeBytes)} • $dateFmt",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(status)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun ModeLaunchCard(
    title: String,
    subtitle: String,
    accent: Color,
    container: Color,
    border: Color,
    badge: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(20.dp),
        color = container.copy(alpha = 0.65f),
        border = BorderStroke(1.2.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = title,
                    tint = ObsidianVoid,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

private data class DashboardModule(
    val title: String,
    val icon: ImageVector,
    val accent: Color,
    val onClick: () -> Unit
)

@Composable
private fun QuickModuleTile(item: DashboardModule, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = item.onClick),
        shape = RoundedCornerShape(16.dp),
        color = GlassPanel.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, BorderGlass)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(item.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    item.icon,
                    contentDescription = item.title,
                    tint = item.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                item.title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
