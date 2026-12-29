package com.pranavgoyal.aurasyncotg.core.storage

import com.pranavgoyal.aurasyncotg.data.model.FileSystemType
import com.pranavgoyal.aurasyncotg.data.model.StorageAccessMode
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream

data class DestinationFileHandle(
    val name: String,
    val relativePath: String,
    val sizeBytes: Long,
    val uriString: String? = null
)

/**
 * Unified abstraction over Android SAF (exFAT/FAT32/OS-mounted NTFS),
 * libaums direct USB Host Mass Storage (FAT32), and optional NTFS JNI bridge.
 */
interface StorageBackend : Closeable {
    val driveId: String
    val displayName: String
    val fileSystemType: FileSystemType
    val accessMode: StorageAccessMode
    val totalBytes: Long
    val freeBytes: Long
    val isWritable: Boolean

    fun ensureDirectory(relativeFolder: String): Boolean
    fun findFile(relativeFolder: String, fileName: String): DestinationFileHandle?
    fun createFile(relativeFolder: String, fileName: String, mimeType: String, expectedSize: Long): DestinationFileHandle?
    fun openOutputStream(handle: DestinationFileHandle): OutputStream?
    fun openInputStream(handle: DestinationFileHandle): InputStream?
    fun deleteFile(handle: DestinationFileHandle): Boolean
    fun refreshFreeSpace(): Long
    fun buildUniqueFileName(relativeFolder: String, desiredName: String): String {
        if (findFile(relativeFolder, desiredName) == null) return desiredName
        val dotIndex = desiredName.lastIndexOf('.')
        val base = if (dotIndex > 0) desiredName.substring(0, dotIndex) else desiredName
        val ext = if (dotIndex > 0) desiredName.substring(dotIndex) else ""
        var counter = 1
        while (counter <= 9999) {
            val candidate = "${base}_dup_${counter}${ext}"
            if (findFile(relativeFolder, candidate) == null) return candidate
            counter++
        }
        return "${base}_${System.currentTimeMillis()}${ext}"
    }

    override fun close() {}
}
