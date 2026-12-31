package com.example.engine

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object FileExportHelper {
    fun copyOutputToDestinationUri(context: Context, sourcePath: String, destinationUri: Uri): Result<Long> {
        return runCatching {
            val sourceFile = File(sourcePath)
            require(sourceFile.exists()) { "File hasil tidak ditemukan atau sudah dihapus." }
            var copied = 0L
            context.contentResolver.openOutputStream(destinationUri)?.use { out ->
                sourceFile.inputStream().use { input ->
                    copied = input.copyTo(out)
                }
            } ?: throw IllegalStateException("Tidak dapat menulis ke lokasi tujuan.")
            copied
        }
    }

    /**
     * Hands off a real .mcpack/.mcaddon file to Minecraft or Android chooser via FileProvider.
     * Never claims import has completed until Minecraft itself confirms it.
     */
    fun launchImportToMinecraft(context: Context, filePath: String): Result<String> {
        return runCatching {
            val file = File(filePath)
            require(file.exists()) { "File output tidak tersedia." }

            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)
            val ext = file.extension.lowercase()
            val mimeType = when (ext) {
                "mcpack", "mcaddon", "mcworld" -> "application/octet-stream"
                "zip" -> "application/zip"
                else -> "*/*"
            }

            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            // Try Minecraft Bedrock package first if installed, otherwise system chooser
            val minecraftIntent = Intent(viewIntent).apply { setPackage("com.mojang.minecraftpe") }
            val pm = context.packageManager
            if (minecraftIntent.resolveActivity(pm) != null) {
                context.startActivity(minecraftIntent)
                "File dikirim ke Minecraft Bedrock. Konfirmasi status impor langsung di dalam game Minecraft."
            } else {
                val chooser = Intent.createChooser(viewIntent, "Buka ${file.name} dengan Minecraft").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(chooser)
                "Dialog buka file ditampilkan. Pilih Minecraft untuk mengonfirmasi impor (belum terkonfirmasi otomatis)."
            }
        }
    }

    fun shareFile(context: Context, filePath: String): Result<Unit> {
        return runCatching {
            val file = File(filePath)
            require(file.exists()) { "File output tidak tersedia." }
            val authority = "${context.packageName}.fileprovider"
            val contentUri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/octet-stream"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Bagikan ${file.name}").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
