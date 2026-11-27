package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UploadRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SnapBoxDatabase : RoomDatabase() {
    abstract fun uploadRecordDao(): UploadRecordDao

    companion object {
        @Volatile
        private var INSTANCE: SnapBoxDatabase? = null

        fun getInstance(context: Context): SnapBoxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SnapBoxDatabase::class.java,
                    "snapbox_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
