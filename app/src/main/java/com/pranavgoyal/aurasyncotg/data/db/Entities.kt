package com.pranavgoyal.aurasyncotg.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "backed_up_files",
    indices = [
        Index(value = ["sourceKey", "driveId"], unique = true),
        Index(value = ["verified", "sourceDeleted"])
    ]
)
data class BackedUpFileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceKey: String,
    val fileName: String,
    val relativeFolder: String,
    val relativePath: String,
    val sourcePath: String?,
    val sourceUri: String?,
    val sourceSize: Long,
    val sourceLastModified: Long,
    val sourceSha256: String,
    val sourceCrc32: String,
    val driveId: String,
    val destinationName: String,
    val destinationPath: String,
    val destinationUri: String?,
    val destinationSize: Long,
    val destinationSha256: String,
    val destinationCrc32: String,
    val verified: Boolean,
    val sourceDeleted: Boolean = false,
    val backedUpAtMs: Long
)

@Entity(tableName = "backup_sessions")
data class BackupSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMs: Long,
    val finishedAtMs: Long?,
    val driveName: String,
    val fileSystem: String,
    val status: String,
    val totalFilesScanned: Int,
    val filesCopied: Int,
    val filesVerified: Int,
    val filesSkipped: Int,
    val filesDeleted: Int,
    val errorCount: Int,
    val bytesTransferred: Long,
    val notes: String?
)

@Entity(
    tableName = "backup_logs",
    foreignKeys = [
        ForeignKey(
            entity = BackupSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class BackupLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val timestampMs: Long,
    val fileName: String,
    val action: String,
    val sizeBytes: Long,
    val details: String
)
