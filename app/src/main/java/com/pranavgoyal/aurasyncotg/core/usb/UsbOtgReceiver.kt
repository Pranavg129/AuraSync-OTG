package com.pranavgoyal.aurasyncotg.core.usb

import android.app.ForegroundServiceStartNotAllowedException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import android.os.Build
import android.util.Log
import com.pranavgoyal.aurasyncotg.AuraSyncApp
import com.pranavgoyal.aurasyncotg.service.BackupForegroundService
import com.pranavgoyal.aurasyncotg.service.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Plug-and-play receiver for USB OTG attach/detach and media mount/unmount events.
 * Automatically wakes up, refreshes connected drive info, and triggers backup when
 * "Auto-Backup on Connect" is enabled.
 */
class UsbOtgReceiver : BroadcastReceiver() {

    private val tag = "AuraSyncUsbReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext as? AuraSyncApp ?: return
        val monitor = app.usbDeviceMonitor

        Log.d(tag, "Received broadcast: $action")

        when (action) {
            UsbManager.ACTION_USB_DEVICE_ATTACHED,
            Intent.ACTION_MEDIA_MOUNTED -> {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        // Brief settle time for Android storage subsystem / drive spin-up
                        delay(1200L)
                        monitor.refreshConnectedDrives()
                        val settings = app.preferences.settingsFlow.first()

                        if (action == UsbManager.ACTION_USB_DEVICE_ATTACHED) {
                            val attached = intent.getUsbDeviceCompat()
                            if (attached != null && monitor.isMassStorageDevice(attached)) {
                                val usbManager = context.getSystemService(Context.USB_SERVICE) as UsbManager
                                if (!usbManager.hasPermission(attached)) {
                                    monitor.requestUsbPermission(attached)
                                }
                            }
                        }

                        val drive = monitor.connectedDrive.value
                        if (drive != null && settings.autoBackupOnConnect && drive.isWritable) {
                            tryStartBackupService(context)
                        } else if (drive != null) {
                            NotificationHelper.showDriveConnectedNotification(context, drive.displayName)
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            UsbManager.ACTION_USB_DEVICE_DETACHED,
            Intent.ACTION_MEDIA_UNMOUNTED,
            Intent.ACTION_MEDIA_EJECT -> {
                monitor.refreshConnectedDrives()
            }

            UsbDeviceMonitor.ACTION_USB_PERMISSION -> {
                val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                if (granted) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            monitor.refreshConnectedDrives()
                            val settings = app.preferences.settingsFlow.first()
                            if (settings.autoBackupOnConnect && monitor.connectedDrive.value?.isWritable == true) {
                                tryStartBackupService(context)
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            ACTION_START_BACKUP_FROM_NOTIF -> {
                tryStartBackupService(context)
            }
        }
    }

    private fun tryStartBackupService(context: Context) {
        val serviceIntent = Intent(context, BackupForegroundService::class.java).apply {
            action = BackupForegroundService.ACTION_START_BACKUP
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: Exception) {
            // Android 12+ may restrict starting FGS from certain background contexts
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(tag, "FGS background start restricted; posting actionable prompt notification.")
                NotificationHelper.showDriveConnectedNotification(context, "External OTG Drive")
            } else {
                Log.e(tag, "Failed to start backup service: ${e.message}")
            }
        }
    }

    private fun Intent.getUsbDeviceCompat(): UsbDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(UsbManager.EXTRA_DEVICE, UsbDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(UsbManager.EXTRA_DEVICE)
        }
    }

    companion object {
        const val ACTION_START_BACKUP_FROM_NOTIF = "com.pranavgoyal.aurasyncotg.ACTION_START_BACKUP_FROM_NOTIF"
    }
}
