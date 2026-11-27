package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.UploadStatus

@Entity(tableName = "upload_records")
data class UploadRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val localPath: String,
    val fileName: String,
    val subjectLabel: String,
    val dropboxPath: String,
    val fileSizeBytes: Long,
    val statusName: String = UploadStatus.PENDING.name,
    val errorMessage: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val status: UploadStatus
        get() = runCatching { UploadStatus.valueOf(statusName) }.getOrDefault(UploadStatus.PENDING)
}
