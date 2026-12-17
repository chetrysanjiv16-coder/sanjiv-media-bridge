package com.sanjiv.mediabridge.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.sanjiv.mediabridge.data.model.UploadBatch
import com.sanjiv.mediabridge.data.model.UploadItemEntity

@Database(
    entities = [UploadBatch::class, UploadItemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun uploadDao(): UploadDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "media_bridge.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
