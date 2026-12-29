package com.pranavgoyal.aurasyncotg.core.sync

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.pranavgoyal.aurasyncotg.core.storage.StorageBackend
import com.pranavgoyal.aurasyncotg.data.db.BackedUpFileEntity
import com.pranavgoyal.aurasyncotg.data.model.SafeDeleteSummary
import com.pranavgoyal.aurasyncotg.data.repository.BackupRepository
import java.io.File

data class SafeDeleteResult(
    val deletedCount: Int,
    val freedBytes: Long,
    val skippedUnverified: Int,
    val failedCount: Int
)

/**
 * Enforces the strict safety lock for "Free Up Phone Storage".
 * Never deletes a source file unless:
 *  1. Its Room record has verified == true AND sourceSha256 == destinationSha256.
 *  2. Its destination file STILL EXISTS on the currently connected OTG drive.
 *  3. The destination file size matches the recorded verified size.
 */
class SafeDeleteManager(
    private val context: Context,
    private val repository: BackupRepository
) {
    fun buildSummary(eligible: List<BackedUpFileEntity>): SafeDeleteSummary {
        val breakdown = LinkedHashMap<String, Pair<Int, Long>>()
        var totalBytes = 0L

        for (item in eligible) {
            // Only count files whose source still exists on disk
            if (!doesSourceExist(item)) continue
            val topFolder = item.relativeFolder.substringBefore('/').ifEmpty { "Other" }
            val current = breakdown[topFolder] ?: (0 to 0L)
            breakdown[topFolder] = (current.first + 1) to (current.second + item.sourceSize)
            totalBytes += item.sourceSize
        }

        val count = breakdown.values.sumOf { it.first }
        return SafeDeleteSummary(
            totalFiles = count,
            totalBytes = totalBytes,
            folderBreakdown = breakdown
        )
    }

    suspend fun deleteVerifiedSources(backend: StorageBackend): SafeDeleteResult {
        val candidates = repository.getEligibleForSafeDelete()
            .filter { it.driveId == backend.driveId }

        var deletedCount = 0
        var freedBytes = 0L
        var skippedUnverified = 0
        var failedCount = 0

        for (record in candidates) {
            // Strict safety lock #1: SHA-256 & size integrity check in metadata
            val metadataValid = record.verified &&
                record.sourceSha256.isNotBlank() &&
                record.sourceSha256 == record.destinationSha256 &&
                record.sourceSize == record.destinationSize

            if (!metadataValid) {
                skippedUnverified++
                continue
            }

            // Strict safety lock #2: Verify destination still exists on drive with exact size
            val folder = record.destinationPath.substringBeforeLast('/', "")
            val destHandle = backend.findFile(folder, record.destinationName)
            if (destHandle == null || destHandle.sizeBytes != record.destinationSize) {
                skippedUnverified++
                continue
            }

            // Strict safety lock #3: Only delete if source exists locally
            if (!doesSourceExist(record)) {
                repository.markSourceDeleted(record.id)
                continue
            }

            val deleted = deleteSource(record)
            if (deleted) {
                repository.markSourceDeleted(record.id)
                deletedCount++
                freedBytes += record.sourceSize
            } else {
                failedCount++
            }
        }

        return SafeDeleteResult(
            deletedCount = deletedCount,
            freedBytes = freedBytes,
            skippedUnverified = skippedUnverified,
            failedCount = failedCount
        )
    }

    private fun doesSourceExist(record: BackedUpFileEntity): Boolean {
        return when {
            record.sourcePath != null -> File(record.sourcePath).exists()
            record.sourceUri != null -> runCatching {
                DocumentFile.fromSingleUri(context, Uri.parse(record.sourceUri))?.exists() == true
            }.getOrDefault(false)
            else -> false
        }
    }

    private fun deleteSource(record: BackedUpFileEntity): Boolean {
        return when {
            record.sourcePath != null -> runCatching {
                val f = File(record.sourcePath)
                f.exists() && f.delete()
            }.getOrDefault(false)
            record.sourceUri != null -> runCatching {
                DocumentFile.fromSingleUri(context, Uri.parse(record.sourceUri))?.delete() == true
            }.getOrDefault(false)
            else -> false
        }
    }
}
