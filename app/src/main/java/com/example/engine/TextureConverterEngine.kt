package com.example.engine

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.domain.TextureAnalysis
import java.io.File
import java.io.FileOutputStream

object TextureConverterEngine {
    private val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    fun analyzeTexture(file: File): TextureAnalysis {
        val header = ByteArray(8)
        val isPng = runCatching {
            file.inputStream().use { it.read(header) == 8 && header.contentEquals(pngSignature) }
        }.getOrDefault(false)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val width = bounds.outWidth
        val height = bounds.outHeight

        val hasAlpha = if (width > 0 && height > 0) {
            runCatching {
                val sample = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inSampleSize = maxOf(1, maxOf(width, height) / 128)
                }
                val bmp = BitmapFactory.decodeFile(file.absolutePath, sample)
                val alphaFlag = bmp?.hasAlpha() ?: false
                bmp?.recycle()
                alphaFlag
            }.getOrDefault(false)
        } else {
            false
        }

        val isPowerOfTwo = width > 0 && height > 0 && (width and (width - 1)) == 0 && (height and (height - 1)) == 0
        val isSquare = width > 0 && width == height

        val note = when {
            width <= 0 || height <= 0 -> "Corrupted or unsupported image stream."
            !isPng -> "Non-PNG image detected; convert to PNG for Minecraft compatibility."
            !isPowerOfTwo -> "Non-power-of-two size (${width}x${height}); resizing to 16/32/64/128/256 recommended for atlas packing."
            hasAlpha -> "Valid RGBA PNG with transparency preserved."
            else -> "Valid PNG texture ready for resource pack atlas."
        }

        return TextureAnalysis(
            fileName = file.name,
            width = width.coerceAtLeast(0),
            height = height.coerceAtLeast(0),
            hasAlpha = hasAlpha,
            isPng = isPng,
            isPowerOfTwo = isPowerOfTwo,
            isSquare = isSquare,
            sizeBytes = file.length(),
            statusNote = note,
            sourcePath = file.absolutePath
        )
    }

    fun convertAndResizeToPng(
        sourceFile: File,
        outputFile: File,
        targetSizePx: Int,
        pixelArtNearestNeighbor: Boolean
    ): TextureAnalysis {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, opts)
            ?: throw IllegalArgumentException("Tidak dapat mendekode file gambar: ${sourceFile.name}")

        val safeSize = targetSizePx.coerceIn(8, 1024)
        val scaled = Bitmap.createScaledBitmap(decoded, safeSize, safeSize, !pixelArtNearestNeighbor)
        outputFile.parentFile?.mkdirs()

        FileOutputStream(outputFile).use { fos ->
            if (!scaled.compress(Bitmap.CompressFormat.PNG, 100, fos)) {
                throw IllegalStateException("Gagal menyimpan texture PNG.")
            }
        }
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()

        return analyzeTexture(outputFile)
    }
}
