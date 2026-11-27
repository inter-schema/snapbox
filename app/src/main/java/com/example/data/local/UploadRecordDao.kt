package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UploadRecordDao {
    @Query("SELECT * FROM upload_records ORDER BY createdAtMillis DESC, id DESC")
    fun observeAll(): Flow<List<UploadRecordEntity>>

    @Query("SELECT * FROM upload_records ORDER BY createdAtMillis DESC, id DESC")
    suspend fun getAllRecords(): List<UploadRecordEntity>

    @Query("SELECT * FROM upload_records WHERE id = :id")
    suspend fun getById(id: Long): UploadRecordEntity?

    @Query("SELECT * FROM upload_records WHERE statusName = 'PENDING' ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getNextPendingRecords(): List<UploadRecordEntity>

    @Query("SELECT * FROM upload_records WHERE statusName IN ('PENDING', 'FAILED', 'WAITING_WIFI') ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getPendingRecords(): List<UploadRecordEntity>

    @Query("UPDATE upload_records SET statusName = 'PENDING', errorMessage = NULL WHERE statusName IN ('FAILED', 'WAITING_WIFI', 'UPLOADING')")
    suspend fun resetRetryableToPending()

    @Query("SELECT COUNT(*) FROM upload_records")
    suspend fun getTotalCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: UploadRecordEntity): Long

    @Update
    suspend fun update(record: UploadRecordEntity)

    @Delete
    suspend fun delete(record: UploadRecordEntity)

    @Query("DELETE FROM upload_records")
    suspend fun clearAll()
}
