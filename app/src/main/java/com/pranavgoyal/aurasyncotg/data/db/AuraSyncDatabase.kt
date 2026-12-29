package com.pranavgoyal.aurasyncotg.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BackedUpFileEntity::class,
        BackupSessionEntity::class,
        BackupLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AuraSyncDatabase : RoomDatabase() {
    abstract fun backedUpFileDao(): BackedUpFileDao
    abstract fun backupSessionDao(): BackupSessionDao
    abstract fun backupLogDao(): BackupLogDao

    companion object {
        @Volatile
        private var INSTANCE: AuraSyncDatabase? = null

        fun getInstance(context: Context): AuraSyncDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AuraSyncDatabase::class.java,
                    "aurasync_otg.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
