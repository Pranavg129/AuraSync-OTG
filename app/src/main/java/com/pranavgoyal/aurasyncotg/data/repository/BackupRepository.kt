package com.pranavgoyal.aurasyncotg.data.repository

import com.pranavgoyal.aurasyncotg.data.db.AuraSyncDatabase
import com.pranavgoyal.aurasyncotg.data.db.BackedUpFileEntity
import com.pranavgoyal.aurasyncotg.data.db.BackupLogEntity
import com.pranavgoyal.aurasyncotg.data.db.BackupSessionEntity
import com.pranavgoyal.aurasyncotg.data.model.BackupStatus
import com.pranavgoyal.aurasyncotg.data.model.LogAction
import kotlinx.coroutines.flow.Flow

class BackupRepository(private val database: AuraSyncDatabase) {

    private val fileDao = database.backedUpFileDao()
    private val sessionDao = database.backupSessionDao()
    private val logDao = database.backupLogDao()

    val sessionsFlow: Flow<List<BackupSessionEntity>> = sessionDao.observeAllSessions()
    val eligibleForDeleteFlow: Flow<List<BackedUpFileEntity>> = fileDao.observeEligibleForSafeDelete()
    val totalVerifiedCountFlow: Flow<Int> = fileDao.observeTotalVerifiedCount()
    val totalVerifiedBytesFlow: Flow<Long> = fileDao.observeTotalVerifiedBytes()

    suspend fun findVerifiedRecord(sourceKey: String, driveId: String): BackedUpFileEntity? {
        return fileDao.findBySourceAndDrive(sourceKey, driveId)
    }

    suspend fun recordVerifiedFile(entity: BackedUpFileEntity): Long {
        return fileDao.upsert(entity)
    }

    suspend fun markSourceDeleted(id: Long) {
        fileDao.markSourceDeleted(id)
    }

    suspend fun getEligibleForSafeDelete(): List<BackedUpFileEntity> {
        return fileDao.getEligibleForSafeDelete()
    }

    suspend fun createSession(driveName: String, fileSystem: String): Long {
        return sessionDao.insert(
            BackupSessionEntity(
                startedAtMs = System.currentTimeMillis(),
                finishedAtMs = null,
                driveName = driveName,
                fileSystem = fileSystem,
                status = BackupStatus.RUNNING.name,
                totalFilesScanned = 0,
                filesCopied = 0,
                filesVerified = 0,
                filesSkipped = 0,
                filesDeleted = 0,
                errorCount = 0,
                bytesTransferred = 0L,
                notes = null
            )
        )
    }

    suspend fun updateSession(session: BackupSessionEntity) {
        sessionDao.update(session)
    }

    suspend fun getSessionById(id: Long): BackupSessionEntity? = sessionDao.getById(id)

    suspend fun appendLog(
        sessionId: Long,
        fileName: String,
        action: LogAction,
        sizeBytes: Long,
        details: String
    ) {
        logDao.insert(
            BackupLogEntity(
                sessionId = sessionId,
                timestampMs = System.currentTimeMillis(),
                fileName = fileName,
                action = action.name,
                sizeBytes = sizeBytes,
                details = details
            )
        )
    }

    fun observeLogsForSession(sessionId: Long): Flow<List<BackupLogEntity>> {
        return logDao.observeLogsForSession(sessionId)
    }

    suspend fun getLogsForSession(sessionId: Long): List<BackupLogEntity> {
        return logDao.getLogsForSession(sessionId)
    }

    suspend fun clearHistory() {
        logDao.clearAll()
        sessionDao.clearAll()
    }
}
