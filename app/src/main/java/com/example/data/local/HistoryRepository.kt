package com.example.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

data class DashboardStats(
    val totalProcessed: Int = 0,
    val totalSucceeded: Int = 0,
    val totalRepaired: Int = 0,
    val totalReadyToDownload: Int = 0
)

class HistoryRepository(private val dao: ConversionDao) {
    val allRecords: Flow<List<ConversionRecordEntity>> = dao.observeAll()

    val stats: Flow<DashboardStats> = allRecords.map { records ->
        val succeeded = records.count { it.validationStatus == "PASS" || it.validationStatus == "PARTIAL" }
        val repaired = records.sumOf { it.repairedFilesCount }
        val ready = records.count { record ->
            listOf(record.mcpackPath, record.mcaddonPath, record.zipPath, record.projectZipPath)
                .any { path -> !path.isNullOrBlank() && File(path).exists() }
        }
        DashboardStats(
            totalProcessed = records.size,
            totalSucceeded = succeeded,
            totalRepaired = repaired,
            totalReadyToDownload = ready
        )
    }

    suspend fun saveRecord(record: ConversionRecordEntity): Long = dao.insert(record)

    suspend fun deleteRecord(record: ConversionRecordEntity) {
        listOf(record.mcpackPath, record.mcaddonPath, record.zipPath, record.projectZipPath)
            .forEach { path ->
                if (!path.isNullOrBlank()) {
                    runCatching { File(path).delete() }
                }
            }
        dao.deleteById(record.id)
    }

    suspend fun clearAll(outputRootDir: File) {
        dao.clearAll()
        runCatching { outputRootDir.deleteRecursively() }
    }
}
