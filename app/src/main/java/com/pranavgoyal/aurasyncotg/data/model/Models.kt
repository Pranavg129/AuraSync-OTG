package com.pranavgoyal.aurasyncotg.data.model

enum class FileSystemType(val displayName: String) {
    EXFAT("exFAT"),
    FAT32("FAT32"),
    NTFS("NTFS"),
    UNKNOWN("USB Storage")
}

enum class StorageAccessMode {
    SAF,            // Android Storage Access Framework (exFAT, FAT32, OS-mounted NTFS)
    LIBAUMS,        // Direct USB Host Mass Storage via libaums (FAT32)
    NTFS_NATIVE     // Direct USB Host via optional native ntfs-3g JNI bridge
}

enum class DuplicatePolicy(val displayName: String, val description: String) {
    RENAME("Keep Both (Rename)", "Saves modified copies with a unique suffix like _dup_1"),
    SKIP("Skip Conflicts", "Leaves existing files on the drive untouched")
}

enum class BackupStatus(val displayName: String) {
    COMPLETED("Completed"),
    PARTIAL("Completed with Warnings"),
    INTERRUPTED("Interrupted (Drive Unplugged)"),
    CANCELLED("Cancelled"),
    FAILED("Failed"),
    RUNNING("In Progress")
}

enum class LogAction(val label: String) {
    COPIED_VERIFIED("Verified"),
    SKIPPED("Skipped"),
    DELETED_SOURCE("Freed"),
    RENAMED("Renamed"),
    WARNING("Warning"),
    ERROR("Error")
}

enum class DefaultMediaFolder(
    val id: String,
    val displayName: String,
    val relativePath: String,
    val subtitle: String
) {
    CAMERA("camera", "Camera Roll", "DCIM/Camera", "Photos & videos captured by camera"),
    PICTURES("pictures", "Pictures", "Pictures", "Screenshots, WhatsApp & saved photos"),
    MOVIES("movies", "Movies & Videos", "Movies", "Screen recordings & downloaded clips"),
    DOWNLOADS("downloads", "Downloads", "Download", "PDFs, APKs, archives & web downloads")
}

data class ConnectedDriveInfo(
    val id: String,
    val displayName: String,
    val fileSystem: FileSystemType,
    val accessMode: StorageAccessMode,
    val totalBytes: Long,
    val freeBytes: Long,
    val vendorId: Int = 0,
    val productId: Int = 0,
    val safTreeUri: String? = null,
    val destinationFolderName: String = "AuraSync_Backup",
    val isWritable: Boolean = true,
    val statusNote: String? = null
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usageFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f) else 0f
}

data class CustomFolderRule(
    val uriString: String,
    val displayName: String,
    val pathHint: String
)

data class SourceFileItem(
    val id: String,
    val displayName: String,
    val relativeFolder: String,
    val relativePath: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val mimeType: String,
    val localPath: String? = null,
    val contentUri: String? = null
)

data class TransferProgress(
    val isRunning: Boolean = false,
    val phaseLabel: String = "Ready",
    val currentFileName: String = "",
    val processedFiles: Int = 0,
    val totalFiles: Int = 0,
    val copiedFiles: Int = 0,
    val skippedFiles: Int = 0,
    val verifiedFiles: Int = 0,
    val errorFiles: Int = 0,
    val bytesTransferred: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L,
    val sessionId: Long? = null,
    val lastFinishedStatus: BackupStatus? = null,
    val lastMessage: String? = null,
    val showSafeEjectReminder: Boolean = false
) {
    val overallFraction: Float
        get() = when {
            totalBytes > 0L -> (bytesTransferred.toDouble() / totalBytes.toDouble()).toFloat().coerceIn(0f, 1f)
            totalFiles > 0 -> (processedFiles.toDouble() / totalFiles.toDouble()).toFloat().coerceIn(0f, 1f)
            else -> 0f
        }
    val progressPercent: Int get() = (overallFraction * 100f).toInt().coerceIn(0, 100)
}

data class SafeDeleteSummary(
    val totalFiles: Int,
    val totalBytes: Long,
    val folderBreakdown: Map<String, Pair<Int, Long>>
)

data class BatteryState(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false
) {
    val isLowForHdd: Boolean get() = levelPercent < 15 && !isCharging
}

data class BackupSettings(
    val autoBackupOnConnect: Boolean = true,
    val autoDeleteAfterVerify: Boolean = false,
    val enabledDefaultFolders: Set<String> = setOf(
        DefaultMediaFolder.CAMERA.id,
        DefaultMediaFolder.PICTURES.id,
        DefaultMediaFolder.MOVIES.id
    ),
    val customFolders: List<CustomFolderRule> = emptyList(),
    val destinationTreeUri: String? = null,
    val destinationDisplayName: String = "AuraSync_Backup",
    val duplicatePolicy: DuplicatePolicy = DuplicatePolicy.RENAME,
    val warnOnLowBattery: Boolean = true
)
