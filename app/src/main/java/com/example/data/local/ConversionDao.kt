package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversionDao {
    @Query("SELECT * FROM conversion_records ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<ConversionRecordEntity>>

    @Query("SELECT * FROM conversion_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ConversionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: ConversionRecordEntity): Long

    @Query("DELETE FROM conversion_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM conversion_records")
    suspend fun clearAll()
}
