package com.pranavgoyal.aurasyncotg.core.storage

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.pranavgoyal.aurasyncotg.data.model.FileSystemType
import com.pranavgoyal.aurasyncotg.data.model.StorageAccessMode
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Storage Access Framework backend.
 * Works seamlessly with exFAT, FAT32, and OS-mounted NTFS drives without requiring root.
 */
class SafStorageBackend(
    private val context: Context,
    private val treeUri: Uri,
    override val displayName: String,
    override val fileSystemType: FileSystemType,
    private val backupRootFolderName: String = "AuraSync_Backup"
) : StorageBackend {

    override val driveId: String = "saf:${treeUri.authority}:${treeUri.lastPathSegment ?: treeUri}"
    override val accessMode: StorageAccessMode = StorageAccessMode.SAF

    private val dirCache = ConcurrentHashMap<String, DocumentFile>()

    private val rootTree: DocumentFile? by lazy {
        DocumentFile.fromTreeUri(context, treeUri)
    }

    private val spaceStats: Pair<Long, Long>
        get() = queryTreeSpace(context, treeUri)

    override val totalBytes: Long
        get() = spaceStats.first

    override val freeBytes: Long
        get() = spaceStats.second

    override val isWritable: Boolean
        get() = rootTree?.canWrite() == true

    private fun getOrCreateBackupRoot(): DocumentFile? {
        val tree = rootTree ?: return null
        if (tree.name.equals(backupRootFolderName, ignoreCase = true)) {
            return tree
        }
        return dirCache.getOrPut("") {
            tree.findFile(backupRootFolderName)?.takeIf { it.isDirectory }
                ?: tree.createDirectory(backupRootFolderName)
                ?: tree
        }
    }

    private fun resolveDirectory(relativeFolder: String, createIfMissing: Boolean): DocumentFile? {
        val clean = relativeFolder.trim('/').replace('\\', '/')
        if (clean.isEmpty()) return getOrCreateBackupRoot()

        dirCache[clean]?.let { cached ->
            if (cached.exists() && cached.isDirectory) return cached
        }

        var current = getOrCreateBackupRoot() ?: return null
        val segments = clean.split('/').filter { it.isNotBlank() }
        val builtPath = StringBuilder()

        for (segment in segments) {
            if (builtPath.isNotEmpty()) builtPath.append('/')
            builtPath.append(segment)
            val key = builtPath.toString()

            val next = dirCache[key]?.takeIf { it.exists() && it.isDirectory }
                ?: current.findFile(segment)?.takeIf { it.isDirectory }
                ?: if (createIfMissing) current.createDirectory(segment) else null

            if (next == null) return null
            dirCache[key] = next
            current = next
        }
        return current
    }

    override fun ensureDirectory(relativeFolder: String): Boolean {
        return resolveDirectory(relativeFolder, createIfMissing = true) != null
    }

    override fun findFile(relativeFolder: String, fileName: String): DestinationFileHandle? {
        val dir = resolveDirectory(relativeFolder, createIfMissing = false) ?: return null
        val file = dir.findFile(fileName)?.takeIf { it.isFile } ?: return null
        val clean = relativeFolder.trim('/')
        val relPath = if (clean.isEmpty()) fileName else "$clean/$fileName"
        return DestinationFileHandle(
            name = file.name ?: fileName,
            relativePath = relPath,
            sizeBytes = file.length(),
            uriString = file.uri.toString()
        )
    }

    override fun createFile(
        relativeFolder: String,
        fileName: String,
        mimeType: String,
        expectedSize: Long
    ): DestinationFileHandle? {
        val dir = resolveDirectory(relativeFolder, createIfMissing = true) ?: return null
        val safeMime = mimeType.ifBlank { "application/octet-stream" }
        // Use createFile and preserve exact filename when SAF appends extensions
        val created = dir.createFile(safeMime, fileName) ?: return null
        val finalName = created.name ?: fileName
        val clean = relativeFolder.trim('/')
        val relPath = if (clean.isEmpty()) finalName else "$clean/$finalName"
        return DestinationFileHandle(
            name = finalName,
            relativePath = relPath,
            sizeBytes = created.length(),
            uriString = created.uri.toString()
        )
    }

    override fun openOutputStream(handle: DestinationFileHandle): OutputStream? {
        val uriStr = handle.uriString ?: return null
        return context.contentResolver.openOutputStream(Uri.parse(uriStr), "w")
    }

    override fun openInputStream(handle: DestinationFileHandle): InputStream? {
        val uriStr = handle.uriString ?: return null
        return context.contentResolver.openInputStream(Uri.parse(uriStr))
    }

    override fun deleteFile(handle: DestinationFileHandle): Boolean {
        val uriStr = handle.uriString ?: return false
        return runCatching {
            val doc = DocumentFile.fromSingleUri(context, Uri.parse(uriStr))
            doc?.delete() == true
        }.getOrDefault(false)
    }

    override fun refreshFreeSpace(): Long = queryTreeSpace(context, treeUri).second

    companion object {
        fun queryTreeSpace(context: Context, treeUri: Uri): Pair<Long, Long> {
            return runCatching {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                // Query via StorageStats/StatFs when available from ParcelFileDescriptor
                context.contentResolver.openFileDescriptor(docUri, "r")?.use { pfd ->
                    val stats = android.system.Os.fstatvfs(pfd.fileDescriptor)
                    val total = stats.f_blocks * stats.f_frsize
                    val free = stats.f_bavail * stats.f_frsize
                    if (total > 0L) return total to free
                }
                0L to 0L
            }.getOrDefault(0L to 0L)
        }
    }
}
