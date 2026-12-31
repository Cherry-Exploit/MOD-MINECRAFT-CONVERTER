package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "conversion_records")
data class ConversionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobId: String,
    val sourceFileName: String,
    val outputFileName: String,
    val outputFormat: String,
    val mode: String, // JAVA_TO_BEDROCK, BEDROCK_TO_JAVA, AUTO_REPAIR, FORMAT_CONVERT
    val sourceVersion: String,
    val targetVersion: String,
    val validationStatus: String, // PASS, PARTIAL, FAILED
    val convertedFilesCount: Int,
    val repairedFilesCount: Int,
    val incompatibleCount: Int,
    val outputSizeBytes: Long,
    val mcpackPath: String?,
    val mcaddonPath: String?,
    val zipPath: String?,
    val projectZipPath: String?,
    val reportJson: String,
    val timestampMs: Long = System.currentTimeMillis()
)
