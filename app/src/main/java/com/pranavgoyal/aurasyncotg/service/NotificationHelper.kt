package com.pranavgoyal.aurasyncotg.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.pranavgoyal.aurasyncotg.MainActivity
import com.pranavgoyal.aurasyncotg.R
import com.pranavgoyal.aurasyncotg.core.usb.UsbOtgReceiver
import com.pranavgoyal.aurasyncotg.core.util.FormatUtils
import com.pranavgoyal.aurasyncotg.data.model.BackupStatus
import com.pranavgoyal.aurasyncotg.data.model.TransferProgress

object NotificationHelper {

    const val CHANNEL_BACKUP = "aurasync_backup_progress"
    const val CHANNEL_DRIVE = "aurasync_drive_alerts"

    const val NOTIF_ID_PROGRESS = 1001
    const val NOTIF_ID_DRIVE = 1002
    const val NOTIF_ID_COMPLETE = 1003

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val progressChannel = NotificationChannel(
                CHANNEL_BACKUP,
                context.getString(R.string.notif_channel_backup),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_backup_desc)
                setShowBadge(false)
            }

            val driveChannel = NotificationChannel(
                CHANNEL_DRIVE,
                context.getString(R.string.notif_channel_drive),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notif_channel_drive_desc)
                enableVibration(true)
            }

            manager.createNotificationChannel(progressChannel)
            manager.createNotificationChannel(driveChannel)
        }
    }

    fun buildProgressNotification(
        context: Context,
        progress: TransferProgress
    ): Notification {
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val cancelIntent = PendingIntent.getService(
            context,
            1,
            Intent(context, BackupForegroundService::class.java).apply {
                action = BackupForegroundService.ACTION_CANCEL_BACKUP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val speedText = FormatUtils.formatSpeed(progress.speedBytesPerSec)
        val pct = progress.progressPercent
        val contentTitle = if (progress.currentFileName.isNotBlank()) {
            "${progress.phaseLabel} (${pct}%)"
        } else {
            progress.phaseLabel
        }
        val contentText = buildString {
            if (progress.currentFileName.isNotBlank()) {
                append(progress.currentFileName)
                append(" • ")
            }
            append(speedText)
            if (progress.totalFiles > 0) {
                append(" • ${progress.processedFiles}/${progress.totalFiles}")
            }
        }

        return NotificationCompat.Builder(context, CHANNEL_BACKUP)
            .setSmallIcon(R.drawable.ic_notification_usb)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(100, pct, progress.totalFiles == 0)
            .setContentIntent(openIntent)
            .addAction(0, "Cancel", cancelIntent)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    fun showCompletionNotification(
        context: Context,
        status: BackupStatus,
        verifiedCount: Int,
        skippedCount: Int,
        errorCount: Int
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openIntent = PendingIntent.getActivity(
            context,
            2,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val title = when (status) {
            BackupStatus.COMPLETED -> "Backup Complete — Safely Eject Drive"
            BackupStatus.PARTIAL -> "Backup Finished with $errorCount Warning(s)"
            BackupStatus.INTERRUPTED -> "Backup Interrupted — Drive Unplugged"
            BackupStatus.CANCELLED -> "Backup Cancelled"
            BackupStatus.FAILED -> "Backup Failed"
            BackupStatus.RUNNING -> "AuraSync OTG"
        }

        val body = when (status) {
            BackupStatus.COMPLETED -> "Verified $verifiedCount new, skipped $skippedCount. You can safely eject your USB drive."
            BackupStatus.PARTIAL -> "Verified $verifiedCount, skipped $skippedCount. Open History & Logs to review warnings."
            BackupStatus.INTERRUPTED -> "Partial target file was safely cleaned up to prevent corruption."
            BackupStatus.CANCELLED -> "No partial corrupt files were kept on your drive."
            BackupStatus.FAILED -> "Tap to open AuraSync OTG and inspect the backup log."
            BackupStatus.RUNNING -> ""
        }

        val notif = NotificationCompat.Builder(context, CHANNEL_DRIVE)
            .setSmallIcon(R.drawable.ic_notification_usb)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching { manager.notify(NOTIF_ID_COMPLETE, notif) }
    }

    fun showDriveConnectedNotification(context: Context, driveName: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val startIntent = PendingIntent.getBroadcast(
            context,
            3,
            Intent(context, UsbOtgReceiver::class.java).apply {
                action = UsbOtgReceiver.ACTION_START_BACKUP_FROM_NOTIF
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val openIntent = PendingIntent.getActivity(
            context,
            4,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_DRIVE)
            .setSmallIcon(R.drawable.ic_notification_usb)
            .setContentTitle("OTG Drive Connected: $driveName")
            .setContentText("Tap Start Backup to sync your phone media with SHA-256 verification.")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .addAction(0, "Start Backup", startIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        runCatching { manager.notify(NOTIF_ID_DRIVE, notif) }
    }
}
