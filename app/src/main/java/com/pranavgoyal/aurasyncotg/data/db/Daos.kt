package com.pranavgoyal.aurasyncotg.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BackedUpFileDao {
    @Query("SELECT * FROM backed_up_files WHERE sourceKey = :sourceKey AND driveId = :driveId LIMIT 1")
    suspend fun findBySourceAndDrive(sourceKey: String, driveId: String): BackedUpFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BackedUpFileEntity): Long

    @Query("UPDATE backed_up_files SET sourceDeleted = 1 WHERE id = :id")
    suspend fun markSourceDeleted(id: Long)

    @Query(
        """
        SELECT * FROM backed_up_files
        WHERE verified = 1
          AND sourceDeleted = 0
          AND sourceSha256 = destinationSha256
          AND sourceSize = destinationSize
        ORDER BY backedUpAtMs DESC
        """
    )
    fun observeEligibleForSafeDelete(): Flow<List<BackedUpFileEntity>>

    @Query(
        """
        SELECT * FROM backed_up_files
        WHERE verified = 1
          AND sourceDeleted = 0
          AND sourceSha256 = destinationSha256
          AND sourceSize = destinationSize
        ORDER BY backedUpAtMs DESC
        """
    )
    suspend fun getEligibleForSafeDelete(): List<BackedUpFileEntity>

    @Query("SELECT COUNT(*) FROM backed_up_files WHERE verified = 1")
    fun observeTotalVerifiedCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(destinationSize), 0) FROM backed_up_files WHERE verified = 1")
    fun observeTotalVerifiedBytes(): Flow<Long>

    @Query("DELETE FROM backed_up_files WHERE sourceDeleted = 1")
    suspend fun pruneDeletedRecords()
}

@Dao
interface BackupSessionDao {
    @Insert
    suspend fun insert(session: BackupSessionEntity): Long

    @Update
    suspend fun update(session: BackupSessionEntity)

    @Query("SELECT * FROM backup_sessions ORDER BY startedAtMs DESC")
    fun observeAllSessions(): Flow<List<BackupSessionEntity>>

    @Query("SELECT * FROM backup_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): BackupSessionEntity?

    @Query("DELETE FROM backup_sessions")
    suspend fun clearAll()
}

@Dao
interface BackupLogDao {
    @Insert
    suspend fun insert(log: BackupLogEntity)

    @Query("SELECT * FROM backup_logs WHERE sessionId = :sessionId ORDER BY timestampMs DESC LIMIT 500")
    fun observeLogsForSession(sessionId: Long): Flow<List<BackupLogEntity>>

    @Query("SELECT * FROM backup_logs WHERE sessionId = :sessionId ORDER BY timestampMs DESC LIMIT 500")
    suspend fun getLogsForSession(sessionId: Long): List<BackupLogEntity>

    @Query("DELETE FROM backup_logs")
    suspend fun clearAll()
}
