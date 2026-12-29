package com.pranavgoyal.aurasyncotg.core.storage

import android.util.Log
import com.pranavgoyal.aurasyncotg.data.model.FileSystemType
import com.pranavgoyal.aurasyncotg.data.model.StorageAccessMode
import me.jahnen.libaums.core.UsbMassStorageDevice
import me.jahnen.libaums.core.fs.FileSystem
import me.jahnen.libaums.core.fs.UsbFile
import me.jahnen.libaums.core.fs.UsbFileInputStream
import me.jahnen.libaums.core.fs.UsbFileOutputStream
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Direct USB Host Mass Storage backend powered by `me.jahnen.libaums:core:0.10.0`.
 * Used automatically when Android does not mount the drive via SAF (e.g., direct FAT32 drives).
 * Applies chunkSize-aligned buffered streams and file pre-allocation for fast throughput.
 */
class LibaumsStorageBackend(
    private val massStorageDevice: UsbMassStorageDevice,
    private val backupRootFolderName: String = "AuraSync_Backup"
) : StorageBackend {

    private val tag = "LibaumsStorageBackend"
    private val fileSystem: FileSystem
    private val rootDir: UsbFile
    private val handleMap = ConcurrentHashMap<String, UsbFile>()

    override val driveId: String
    override val displayName: String
    override val fileSystemType: FileSystemType = FileSystemType.FAT32
    override val accessMode: StorageAccessMode = StorageAccessMode.LIBAUMS

    init {
        massStorageDevice.init()
        val partition = massStorageDevice.partitions.firstOrNull()
            ?: throw IllegalStateException("No readable partition found on USB drive.")
        fileSystem = partition.fileSystem
        rootDir = fileSystem.rootDirectory
        val usb = massStorageDevice.usbDevice
        val serial = runCatching { usb.serialNumber }.getOrNull() ?: usb.deviceName
        driveId = "usb:${usb.vendorId}:${usb.productId}:$serial"
        val label = fileSystem.volumeLabel.orEmpty().trim()
        displayName = label.ifEmpty {
            usb.productName?.takeIf { it.isNotBlank() } ?: "USB OTG Drive"
        }
    }

    override val totalBytes: Long
        get() = runCatching { fileSystem.capacity }.getOrDefault(0L)

    override val freeBytes: Long
        get() = runCatching { fileSystem.freeSpace }.getOrDefault(0L)

    override val isWritable: Boolean = true

    private fun getOrCreateBackupRoot(): UsbFile {
        val existing = rootDir.search(backupRootFolderName)
        return if (existing != null && existing.isDirectory) {
            existing
        } else {
            rootDir.createDirectory(backupRootFolderName)
        }
    }

    private fun resolveDirectory(relativeFolder: String, createIfMissing: Boolean): UsbFile? {
        val clean = relativeFolder.trim('/').replace('\\', '/')
        var current = getOrCreateBackupRoot()
        if (clean.isEmpty()) return current

        for (segment in clean.split('/').filter { it.isNotBlank() }) {
            val child = current.listFiles().firstOrNull {
                it.isDirectory && it.name.equals(segment, ignoreCase = false)
            }
            current = child ?: if (createIfMissing) {
                current.createDirectory(segment)
            } else {
                return null
            }
        }
        return current
    }

    override fun ensureDirectory(relativeFolder: String): Boolean {
        return runCatching { resolveDirectory(relativeFolder, createIfMissing = true) != null }
            .getOrDefault(false)
    }

    override fun findFile(relativeFolder: String, fileName: String): DestinationFileHandle? {
        return runCatching {
            val dir = resolveDirectory(relativeFolder, createIfMissing = false) ?: return null
            val target = dir.listFiles().firstOrNull { !it.isDirectory && it.name == fileName }
                ?: return null
            val clean = relativeFolder.trim('/')
            val relPath = if (clean.isEmpty()) fileName else "$clean/$fileName"
            handleMap[relPath] = target
            DestinationFileHandle(
                name = target.name,
                relativePath = relPath,
                sizeBytes = target.length,
                uriString = null
            )
        }.getOrNull()
    }

    override fun createFile(
        relativeFolder: String,
        fileName: String,
        mimeType: String,
        expectedSize: Long
    ): DestinationFileHandle? {
        return runCatching {
            val dir = resolveDirectory(relativeFolder, createIfMissing = true) ?: return null
            val created = dir.createFile(fileName)
            // Pre-allocate length for significantly faster cluster allocation on FAT32
            if (expectedSize > 0L) {
                runCatching { created.length = expectedSize }
            }
            val clean = relativeFolder.trim('/')
            val relPath = if (clean.isEmpty()) fileName else "$clean/$fileName"
            handleMap[relPath] = created
            DestinationFileHandle(
                name = created.name,
                relativePath = relPath,
                sizeBytes = created.length,
                uriString = null
            )
        }.onFailure {
            Log.e(tag, "Failed to create USB file $fileName: ${it.message}")
        }.getOrNull()
    }

    override fun openOutputStream(handle: DestinationFileHandle): OutputStream? {
        val file = handleMap[handle.relativePath] ?: return null
        val bufferSize = fileSystem.chunkSize.coerceIn(16 * 1024, 256 * 1024)
        return BufferedOutputStream(UsbFileOutputStream(file), bufferSize)
    }

    override fun openInputStream(handle: DestinationFileHandle): InputStream? {
        val file = handleMap[handle.relativePath] ?: return null
        val bufferSize = fileSystem.chunkSize.coerceIn(16 * 1024, 256 * 1024)
        return BufferedInputStream(UsbFileInputStream(file), bufferSize)
    }

    override fun deleteFile(handle: DestinationFileHandle): Boolean {
        return runCatching {
            val file = handleMap.remove(handle.relativePath) ?: run {
                val clean = handle.relativePath.trim('/')
                val slash = clean.lastIndexOf('/')
                val folder = if (slash >= 0) clean.substring(0, slash) else ""
                val name = if (slash >= 0) clean.substring(slash + 1) else clean
                resolveDirectory(folder, createIfMissing = false)
                    ?.listFiles()
                    ?.firstOrNull { !it.isDirectory && it.name == name }
            }
            file?.delete()
            file != null
        }.getOrDefault(false)
    }

    override fun refreshFreeSpace(): Long = freeBytes

    override fun close() {
        runCatching { massStorageDevice.close() }
            .onFailure { Log.w(tag, "Error closing USB mass storage device: ${it.message}") }
        handleMap.clear()
    }
}
