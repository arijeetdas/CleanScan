package com.arijeet.cleanscan.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import com.arijeet.cleanscan.core.data.db.dao.DocumentDao
import com.arijeet.cleanscan.core.data.db.dao.TaskDao
import com.arijeet.cleanscan.core.data.db.entity.DocumentEntity
import com.arijeet.cleanscan.core.data.db.entity.DocumentOcrFtsEntity
import com.arijeet.cleanscan.core.data.db.entity.DocumentPageEntity
import com.arijeet.cleanscan.core.data.db.entity.TaskEntity

@Database(
    entities = [
        DocumentEntity::class,
        DocumentPageEntity::class,
        DocumentOcrFtsEntity::class,
        TaskEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class CleanScanDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun taskDao(): TaskDao
}
