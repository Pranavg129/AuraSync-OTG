package com.pranavgoyal.aurasyncotg.core.usb

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.documentfile.provider.DocumentFile
import com.pranavgoyal.aurasyncotg.core.storage.LibaumsStorageBackend
import com.pranavgoyal.aurasyncotg.core.storage.NtfsBridge
import com.pranavgoyal.aurasyncotg.core.storage.SafStorageBackend
import com.pranavgoyal.aurasyncotg.core.storage.StorageBackend
import com.pranavgoyal.aurasyncotg.data.model.ConnectedDriveInfo
import com.pranavgoyal.aurasyncotg.data.model.FileSystemType
import com.pranavgoyal.aurasyncotg.data.model.StorageAccessMode
import com.pranavgoyal.aurasyncotg.data.prefs.AppPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import me.jahnen.libaums.core.UsbMassStorageDevice
import me.jahnen.libaums.core.driver.BlockDeviceDriver

/**
 * Monitors attached USB OTG Mass Storage devices (via both SAF and direct USB Host / libaums),
 * detects filesystem types (exFAT, FAT32, NTFS), and opens the optimal [StorageBackend].
 */
class UsbDeviceMonitor(
    private val context: Context,
    private val preferences: AppPreferences
) {
    private val tag = "AuraSyncUsbMonitor"
    private val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager

    private val _connectedDrive = MutableStateFlow<ConnectedDriveInfo?>(null)
    val connectedDrive: StateFlow<ConnectedDriveInfo?> = _connectedDrive.asStateFlow()

    private val _needsUsbPermission = MutableStateFlow<UsbDevice?>(null)
    val needsUsbPermission: StateFlow<UsbDevice?> = _needsUsbPermission.asStateFlow()

    fun refreshConnectedDrives() {
        val settings = runBlocking { preferences.settingsFlow.first() }
        val safUriStr = settings.destinationTreeUri

        // 1. Check persisted SAF destination tree (supports exFAT, FAT32, OS-mounted NTFS)
        if (!safUriStr.isNullOrBlank()) {
            val safUri = runCatching { Uri.parse(safUriStr) }.getOrNull()
            if (safUri != null) {
                val doc = DocumentFile.fromTreeUri(context, safUri)
                if (doc != null && doc.exists() && doc.canWrite()) {
                    val (total, free) = SafStorageBackend.queryTreeSpace(context, safUri)
                    val label = doc.name ?: settings.destinationDisplayName
                    val fsType = guessFileSystemFromSafUri(safUriStr)
                    _connectedDrive.value = ConnectedDriveInfo(
                        id = "saf:${safUri.authority}:${safUri.lastPathSegment ?: safUri}",
                        displayName = label,
                        fileSystem = fsType,
                        accessMode = StorageAccessMode.SAF,
                        totalBytes = total,
                        freeBytes = free,
                        safTreeUri = safUriStr,
                        destinationFolderName = settings.destinationDisplayName,
                        isWritable = true
                    )
                    _needsUsbPermission.value = null
                    return
                }
            }
        }

        // 2. Fallback: Probe raw USB Host Mass Storage devices via libaums
        val massStorageDevices = runCatching {
            UsbMassStorageDevice.getMassStorageDevices(context)
        }.getOrDefault(emptyArray())

        val firstMassDevice = massStorageDevices.firstOrNull()
        if (firstMassDevice != null) {
            val usb = firstMassDevice.usbDevice
            if (!usbManager.hasPermission(usb)) {
                _needsUsbPermission.value = usb
                _connectedDrive.value = ConnectedDriveInfo(
                    id = "usb:${usb.vendorId}:${usb.productId}",
                    displayName = usb.productName?.takeIf { it.isNotBlank() } ?: "USB OTG Drive",
                    fileSystem = FileSystemType.UNKNOWN,
                    accessMode = StorageAccessMode.LIBAUMS,
                    totalBytes = 0L,
                    freeBytes = 0L,
                    vendorId = usb.vendorId,
                    productId = usb.productId,
                    isWritable = false,
                    statusNote = "Tap to grant USB Host access permission"
                )
                return
            }

            _needsUsbPermission.value = null
            inspectLibaumsDevice(firstMassDevice, settings.destinationDisplayName)
            return
        }

        // 3. No drive detected
        _needsUsbPermission.value = null
        _connectedDrive.value = null
    }

    private fun inspectLibaumsDevice(
        device: UsbMassStorageDevice,
        backupRootName: String
    ) {
        val usb = device.usbDevice
        try {
            device.init()
            val partition = device.partitions.firstOrNull()
            if (partition != null) {
                val fs = runCatching { partition.fileSystem }.getOrNull()
                if (fs != null) {
                    val label = fs.volumeLabel.orEmpty().trim()
                        .ifEmpty { usb.productName?.takeIf { it.isNotBlank() } ?: "USB Drive" }
                    val serial = runCatching { usb.serialNumber }.getOrNull() ?: usb.deviceName
                    _connectedDrive.value = ConnectedDriveInfo(
                        id = "usb:${usb.vendorId}:${usb.productId}:$serial",
                        displayName = label,
                        fileSystem = FileSystemType.FAT32,
                        accessMode = StorageAccessMode.LIBAUMS,
                        totalBytes = runCatching { fs.capacity }.getOrDefault(0L),
                        freeBytes = runCatching { fs.freeSpace }.getOrDefault(0L),
                        vendorId = usb.vendorId,
                        productId = usb.productId,
                        destinationFolderName = backupRootName,
                        isWritable = true,
                        statusNote = "Connected via Direct USB Host (libaums)"
                    )
                    return
                }
            }

            // Detect NTFS / exFAT OEM boot signature for clear user guidance
            val detectedFs = NtfsBridge.detectFileSystemSignature(extractPrimaryBlockDevice(device))
            val note = when (detectedFs) {
                FileSystemType.NTFS -> if (NtfsBridge.isNativeLibraryLoaded) {
                    "NTFS drive ready via native ntfs-3g bridge."
                } else {
                    "NTFS drive detected! Select it via System Drive Picker (SAF) or bundle libaurasync_ntfs.so for direct access."
                }
                FileSystemType.EXFAT -> "exFAT drive detected! Select its folder using Pick Destination (SAF) for full speed."
                else -> "Select this drive using Pick Destination (SAF) to begin."
            }

            _connectedDrive.value = ConnectedDriveInfo(
                id = "usb:${usb.vendorId}:${usb.productId}",
                displayName = usb.productName?.takeIf { it.isNotBlank() } ?: "External Drive",
                fileSystem = detectedFs,
                accessMode = if (detectedFs == FileSystemType.NTFS && NtfsBridge.isNativeLibraryLoaded) {
                    StorageAccessMode.NTFS_NATIVE
                } else {
                    StorageAccessMode.LIBAUMS
                },
                totalBytes = 0L,
                freeBytes = 0L,
                vendorId = usb.vendorId,
                productId = usb.productId,
                destinationFolderName = backupRootName,
                isWritable = false,
                statusNote = note
            )
        } catch (e: Exception) {
            Log.w(tag, "Could not inspect USB mass storage device: ${e.message}")
            _connectedDrive.value = ConnectedDriveInfo(
                id = "usb:${usb.vendorId}:${usb.productId}",
                displayName = usb.productName?.takeIf { it.isNotBlank() } ?: "USB OTG Drive",
                fileSystem = FileSystemType.UNKNOWN,
                accessMode = StorageAccessMode.LIBAUMS,
                totalBytes = 0L,
                freeBytes = 0L,
                vendorId = usb.vendorId,
                productId = usb.productId,
                isWritable = false,
                statusNote = "Use Pick Destination (SAF) if your phone mounted this drive automatically."
            )
        } finally {
            runCatching { device.close() }
        }
    }

    /**
     * Opens a live writable [StorageBackend] ready for transfers or verification.
     * Caller MUST call `close()` in a `use { ... }` block.
     */
    suspend fun openActiveBackend(): StorageBackend? {
        val settings = preferences.settingsFlow.first()
        val safUriStr = settings.destinationTreeUri

        if (!safUriStr.isNullOrBlank()) {
            val uri = runCatching { Uri.parse(safUriStr) }.getOrNull()
            if (uri != null) {
                val doc = DocumentFile.fromTreeUri(context, uri)
                if (doc != null && doc.exists() && doc.canWrite()) {
                    return SafStorageBackend(
                        context = context,
                        treeUri = uri,
                        displayName = doc.name ?: settings.destinationDisplayName,
                        fileSystemType = guessFileSystemFromSafUri(safUriStr),
                        backupRootFolderName = settings.destinationDisplayName
                    )
                }
            }
        }

        val massDevices = runCatching {
            UsbMassStorageDevice.getMassStorageDevices(context)
        }.getOrDefault(emptyArray())

        val dev = massDevices.firstOrNull { usbManager.hasPermission(it.usbDevice) } ?: return null
        return runCatching {
            LibaumsStorageBackend(dev, settings.destinationDisplayName)
        }.onFailure {
            Log.e(tag, "Failed to open libaums backend: ${it.message}")
            runCatching { dev.close() }
        }.getOrNull()
    }

    fun requestUsbPermission(usbDevice: UsbDevice) {
        val intent = Intent(ACTION_USB_PERMISSION).apply {
            setPackage(context.packageName)
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_MUTABLE
        } else {
            0
        }
        val pi = PendingIntent.getBroadcast(context, 0, intent, flags)
        usbManager.requestPermission(usbDevice, pi)
    }

    fun clearDrive() {
        _connectedDrive.value = null
        _needsUsbPermission.value = null
    }

    fun isMassStorageDevice(device: UsbDevice): Boolean {
        for (i in 0 until device.interfaceCount) {
            if (device.getInterface(i).interfaceClass == UsbConstants.USB_CLASS_MASS_STORAGE) {
                return true
            }
        }
        return false
    }

    private fun extractPrimaryBlockDevice(device: UsbMassStorageDevice): BlockDeviceDriver? {
        return runCatching {
            val clazz = device.javaClass
            val listMethod = runCatching { clazz.getMethod("getBlockDevices") }.getOrNull()
            if (listMethod != null) {
                when (val result = listMethod.invoke(device)) {
                    is Collection<*> -> result.firstOrNull() as? BlockDeviceDriver
                    is Map<*, *> -> result.values.firstOrNull() as? BlockDeviceDriver
                    is Array<*> -> result.firstOrNull() as? BlockDeviceDriver
                    else -> null
                }
            } else {
                val field = runCatching {
                    clazz.getDeclaredField("blockDevice").apply { isAccessible = true }
                }.getOrNull()
                field?.get(device) as? BlockDeviceDriver
            }
        }.getOrNull()
    }

    private fun guessFileSystemFromSafUri(uriStr: String): FileSystemType {
        // Android SAF does not directly expose exact FS format string publicly; label appropriately
        val upper = uriStr.uppercase()
        return when {
            upper.contains("NTFS") -> FileSystemType.NTFS
            upper.contains("FAT") -> FileSystemType.FAT32
            else -> FileSystemType.EXFAT
        }
    }

    companion object {
        const val ACTION_USB_PERMISSION = "com.pranavgoyal.aurasyncotg.USB_PERMISSION"
    }
}
