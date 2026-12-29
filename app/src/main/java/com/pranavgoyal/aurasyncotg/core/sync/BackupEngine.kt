package com.pranavgoyal.aurasyncotg.core.sync

import android.content.Context
import android.util.Log
import com.pranavgoyal.aurasyncotg.core.storage.DestinationFileHandle
import com.pranavgoyal.aurasyncotg.core.storage.LocalSourceScanner
import com.pranavgoyal.aurasyncotg.core.storage.StorageBackend
import com.pranavgoyal.aurasyncotg.data.db.BackedUpFileEntity
import com.pranavgoyal.aurasyncotg.data.model.BackupSettings
import com.pranavgoyal.aurasyncotg.data.model.BackupStatus
import com.pranavgoyal.aurasyncotg.data.model.DuplicatePolicy
import com.pranavgoyal.aurasyncotg.data.model.LogAction
import com.pranavgoyal.aurasyncotg.data.model.TransferProgress
import com.pranavgoyal.aurasyncotg.data.repository.BackupRepository
import java.io.IOException

/**
 * Orchestrates smart incremental backup with dual SHA-256 + CRC32 checksum verification,
 * collision-safe duplicate handling, graceful USB unplug recovery, and partial target cleanup.
 */
class BackupEngine(
    private val context: Context,
    private val repository: BackupRepository,
    private val scanner: LocalSourceScanner = LocalSourceScanner(context)
) {
    private val tag = "AuraSyncBackupEngine"

    suspend fun runBackup(
        backend: StorageBackend,
        settings: BackupSettings,
        isCancelled: () -> Boolean,
        onProgress: (TransferProgress) -> Unit
    ): BackupStatus {
        val sessionId = repository.createSession(
            driveName = backend.displayName,
            fileSystem = backend.fileSystemType.displayName
        )

        var activeTargetHandle: DestinationFileHandle? = null
        var copiedCount = 0
        var verifiedCount = 0
        var skippedCount = 0
        var deletedCount = 0
        var errorCount = 0
        var bytesTransferred = 0L
        var totalFiles = 0
        var totalBytes = 0L
        var status = BackupStatus.COMPLETED
        var statusNote: String? = null

        val transferStartMs = System.currentTimeMillis()
        var lastEmitMs = 0L

        fun emit(
            phase: String,
            currentFile: String,
            processed: Int,
            force: Boolean = false
        ) {
            val now = System.currentTimeMillis()
            if (!force && now - lastEmitMs < 150L) return
            lastEmitMs = now
            val elapsedSec = ((now - transferStartMs) / 1000.0).coerceAtLeast(0.25)
            val speed = (bytesTransferred / elapsedSec).toLong()
            val remainingBytes = (totalBytes - bytesTransferred).coerceAtLeast(0L)
            val eta = if (speed > 1024L && remainingBytes > 0L) remainingBytes / speed else -1L
            onProgress(
                TransferProgress(
                    isRunning = true,
                    phaseLabel = phase,
                    currentFileName = currentFile,
                    processedFiles = processed,
                    totalFiles = totalFiles,
                    copiedFiles = copiedCount,
                    skippedFiles = skippedCount,
                    verifiedFiles = verifiedCount,
                    errorFiles = errorCount,
                    bytesTransferred = bytesTransferred,
                    totalBytes = totalBytes,
                    speedBytesPerSec = speed,
                    etaSeconds = eta,
                    sessionId = sessionId
                )
            )
        }

        try {
            emit("Scanning folders...", "", 0, force = true)
            val sources = scanner.scanAllSources(settings)
            totalFiles = sources.size
            totalBytes = sources.sumOf { it.sizeBytes }

            if (sources.isEmpty()) {
                status = BackupStatus.COMPLETED
                statusNote = "No files found in selected folders."
                repository.appendLog(
                    sessionId = sessionId,
                    fileName = "Scanner",
                    action = LogAction.WARNING,
                    sizeBytes = 0L,
                    details = statusNote
                )
            } else {
                emit("Preparing backup...", "", 0, force = true)

                for ((index, item) in sources.withIndex()) {
                    if (isCancelled()) {
                        status = BackupStatus.CANCELLED
                        statusNote = "Backup cancelled by user."
                        break
                    }

                    // 1. Smart incremental skip check via Room database + destination existence
                    val existingRecord = repository.findVerifiedRecord(item.id, backend.driveId)
                    if (existingRecord != null &&
                        existingRecord.verified &&
                        existingRecord.sourceSize == item.sizeBytes &&
                        existingRecord.sourceLastModified == item.lastModifiedMs
                    ) {
                        val destFolder = existingRecord.destinationPath.substringBeforeLast('/', "")
                        val destExists = backend.findFile(destFolder, existingRecord.destinationName)
                        if (destExists != null && destExists.sizeBytes == existingRecord.destinationSize) {
                            skippedCount++
                            bytesTransferred += item.sizeBytes
                            repository.appendLog(
                                sessionId = sessionId,
                                fileName = item.displayName,
                                action = LogAction.SKIPPED,
                                sizeBytes = item.sizeBytes,
                                details = "Already verified (SHA-256: ${existingRecord.destinationSha256.take(10)}...)"
                            )
                            emit("Skipping verified files...", item.displayName, index + 1)
                            continue
                        }
                    }

                    // 2. Check destination free space before copying
                    val freeSpace = backend.refreshFreeSpace()
                    if (freeSpace > 0L && item.sizeBytes + (2L * 1024L * 1024L) > freeSpace) {
                        errorCount++
                        status = BackupStatus.PARTIAL
                        statusNote = "Insufficient space on ${backend.displayName}."
                        repository.appendLog(
                            sessionId = sessionId,
                            fileName = item.displayName,
                            action = LogAction.ERROR,
                            sizeBytes = item.sizeBytes,
                            details = "Not enough free space remaining on destination drive."
                        )
                        continue
                    }

                    // 3. Resolve destination name according to duplicate policy
                    val existingOnDrive = backend.findFile(item.relativeFolder, item.displayName)
                    val targetName = if (existingOnDrive != null) {
                        when (settings.duplicatePolicy) {
                            DuplicatePolicy.SKIP -> {
                                skippedCount++
                                bytesTransferred += item.sizeBytes
                                repository.appendLog(
                                    sessionId = sessionId,
                                    fileName = item.displayName,
                                    action = LogAction.SKIPPED,
                                    sizeBytes = item.sizeBytes,
                                    details = "File with same name already exists on drive (Skip policy)."
                                )
                                emit("Skipping duplicate...", item.displayName, index + 1)
                                continue
                            }
                            DuplicatePolicy.RENAME -> {
                                val unique = backend.buildUniqueFileName(item.relativeFolder, item.displayName)
                                repository.appendLog(
                                    sessionId = sessionId,
                                    fileName = item.displayName,
                                    action = LogAction.RENAMED,
                                    sizeBytes = item.sizeBytes,
                                    details = "Conflict detected; saving as $unique"
                                )
                                unique
                            }
                        }
                    } else {
                        item.displayName
                    }

                    // 4. Create destination file & copy with single-pass dual checksum
                    emit("Copying to ${backend.displayName}...", item.displayName, index, force = true)
                    val created = backend.createFile(
                        relativeFolder = item.relativeFolder,
                        fileName = targetName,
                        mimeType = item.mimeType,
                        expectedSize = item.sizeBytes
                    )
                    if (created == null) {
                        errorCount++
                        status = BackupStatus.PARTIAL
                        repository.appendLog(
                            sessionId = sessionId,
                            fileName = item.displayName,
                            action = LogAction.ERROR,
                            sizeBytes = item.sizeBytes,
                            details = "Could not create destination file on drive."
                        )
                        continue
                    }
                    activeTargetHandle = created

                    val srcChecksum: DualChecksum = try {
                        val inStream = scanner.openInputStream(item)
                            ?: throw IOException("Unable to open source file: ${item.displayName}")
                        val outStream = backend.openOutputStream(created)
                            ?: throw IOException("Unable to open destination stream on drive.")
                        inStream.use { src ->
                            outStream.use { dst ->
                                ChecksumUtils.copyWithDualChecksum(
                                    input = src,
                                    output = dst,
                                    onBytesCopied = { delta ->
                                        bytesTransferred += delta
                                        emit("Copying...", item.displayName, index)
                                    },
                                    isCancelled = isCancelled
                                )
                            }
                        }
                    } catch (cancel: TransferCancelledException) {
                        // Clean up partial file before aborting
                        runCatching { backend.deleteFile(created) }
                        activeTargetHandle = null
                        throw cancel
                    } catch (io: IOException) {
                        // Likely sudden USB unplug or write error — delete corrupt partial file
                        runCatching { backend.deleteFile(created) }
                        activeTargetHandle = null
                        throw io
                    }

                    copiedCount++

                    // 5. Read-back verification (SHA-256 + CRC32 + exact byte size)
                    emit("Verifying checksum...", item.displayName, index, force = true)
                    val destChecksum: DualChecksum = try {
                        val verifyStream = backend.openInputStream(created)
                            ?: throw IOException("Failed to re-open destination file for verification.")
                        verifyStream.use { dstRead ->
                            ChecksumUtils.computeDualChecksum(
                                input = dstRead,
                                isCancelled = isCancelled
                            )
                        }
                    } catch (io: IOException) {
                        runCatching { backend.deleteFile(created) }
                        activeTargetHandle = null
                        throw io
                    }

                    val isVerified = destChecksum.totalBytes == srcChecksum.totalBytes &&
                        destChecksum.sha256 == srcChecksum.sha256 &&
                        destChecksum.crc32 == srcChecksum.crc32

                    if (!isVerified) {
                        errorCount++
                        status = BackupStatus.PARTIAL
                        runCatching { backend.deleteFile(created) }
                        activeTargetHandle = null
                        repository.appendLog(
                            sessionId = sessionId,
                            fileName = item.displayName,
                            action = LogAction.ERROR,
                            sizeBytes = item.sizeBytes,
                            details = "Checksum mismatch! Corrupt copy removed from drive."
                        )
                        continue
                    }

                    activeTargetHandle = null
                    verifiedCount++

                    val recordId = repository.recordVerifiedFile(
                        BackedUpFileEntity(
                            sourceKey = item.id,
                            fileName = item.displayName,
                            relativeFolder = item.relativeFolder,
                            relativePath = item.relativePath,
                            sourcePath = item.localPath,
                            sourceUri = item.contentUri,
                            sourceSize = srcChecksum.totalBytes,
                            sourceLastModified = item.lastModifiedMs,
                            sourceSha256 = srcChecksum.sha256,
                            sourceCrc32 = srcChecksum.crc32,
                            driveId = backend.driveId,
                            destinationName = created.name,
                            destinationPath = created.relativePath,
                            destinationUri = created.uriString,
                            destinationSize = destChecksum.totalBytes,
                            destinationSha256 = destChecksum.sha256,
                            destinationCrc32 = destChecksum.crc32,
                            verified = true,
                            sourceDeleted = false,
                            backedUpAtMs = System.currentTimeMillis()
                        )
                    )

                    repository.appendLog(
                        sessionId = sessionId,
                        fileName = item.displayName,
                        action = LogAction.COPIED_VERIFIED,
                        sizeBytes = destChecksum.totalBytes,
                        details = "SHA-256 & CRC32 matched (${destChecksum.crc32})"
                    )

                    // 6. Optional auto-delete from phone ONLY after 100% verification
                    if (settings.autoDeleteAfterVerify) {
                        val deleted = scanner.deleteSourceFile(item)
                        if (deleted) {
                            repository.markSourceDeleted(recordId)
                            deletedCount++
                            repository.appendLog(
                                sessionId = sessionId,
                                fileName = item.displayName,
                                action = LogAction.DELETED_SOURCE,
                                sizeBytes = item.sizeBytes,
                                details = "Safely removed from phone after full verification."
                            )
                        }
                    }

                    emit("Verified ${verifiedCount} file(s)", item.displayName, index + 1, force = true)
                }

                if (status == BackupStatus.COMPLETED && errorCount > 0) {
                    status = BackupStatus.PARTIAL
                }
            }
        } catch (cancel: TransferCancelledException) {
            Log.i(tag, "Backup cancelled cleanly: ${cancel.message}")
            status = BackupStatus.CANCELLED
            statusNote = "Backup cancelled. Partial target file removed."
            activeTargetHandle?.let { runCatching { backend.deleteFile(it) } }
            repository.appendLog(
                sessionId = sessionId,
                fileName = "Transfer",
                action = LogAction.WARNING,
                sizeBytes = 0L,
                details = statusNote
            )
        } catch (io: IOException) {
            Log.e(tag, "USB I/O interruption: ${io.message}", io)
            status = BackupStatus.INTERRUPTED
            statusNote = "Drive disconnected or I/O error mid-transfer. Partial copy discarded."
            activeTargetHandle?.let { runCatching { backend.deleteFile(it) } }
            repository.appendLog(
                sessionId = sessionId,
                fileName = activeTargetHandle?.name ?: "USB Drive",
                action = LogAction.ERROR,
                sizeBytes = 0L,
                details = "$statusNote (${io.localizedMessage ?: "IOException"})"
            )
        } catch (t: Throwable) {
            Log.e(tag, "Unexpected backup error: ${t.message}", t)
            status = BackupStatus.FAILED
            statusNote = t.localizedMessage ?: "Unexpected error during backup."
            activeTargetHandle?.let { runCatching { backend.deleteFile(it) } }
            repository.appendLog(
                sessionId = sessionId,
                fileName = "Engine",
                action = LogAction.ERROR,
                sizeBytes = 0L,
                details = statusNote
            )
        }

        // Persist final session summary
        val existing = repository.getSessionById(sessionId)
        if (existing != null) {
            repository.updateSession(
                existing.copy(
                    finishedAtMs = System.currentTimeMillis(),
                    status = status.name,
                    totalFilesScanned = totalFiles,
                    filesCopied = copiedCount,
                    filesVerified = verifiedCount,
                    filesSkipped = skippedCount,
                    filesDeleted = deletedCount,
                    errorCount = errorCount,
                    bytesTransferred = bytesTransferred,
                    notes = statusNote
                )
            )
        }

        val finishedMessage = when (status) {
            BackupStatus.COMPLETED -> "Verified $verifiedCount new, skipped $skippedCount. Safe to eject drive."
            BackupStatus.PARTIAL -> "Verified $verifiedCount, $errorCount warning(s). Check History & Logs."
            BackupStatus.INTERRUPTED -> "Drive disconnected! Partial file cleaned safely."
            BackupStatus.CANCELLED -> "Backup cancelled safely."
            BackupStatus.FAILED -> statusNote ?: "Backup failed."
            BackupStatus.RUNNING -> "Finished."
        }

        onProgress(
            TransferProgress(
                isRunning = false,
                phaseLabel = status.displayName,
                currentFileName = "",
                processedFiles = verifiedCount + skippedCount,
                totalFiles = totalFiles,
                copiedFiles = copiedCount,
                skippedFiles = skippedCount,
                verifiedFiles = verifiedCount,
                errorFiles = errorCount,
                bytesTransferred = bytesTransferred,
                totalBytes = totalBytes.coerceAtLeast(bytesTransferred),
                speedBytesPerSec = 0L,
                etaSeconds = 0L,
                sessionId = sessionId,
                lastFinishedStatus = status,
                lastMessage = finishedMessage,
                showSafeEjectReminder = status == BackupStatus.COMPLETED || status == BackupStatus.PARTIAL
            )
        )

        return status
    }
}
