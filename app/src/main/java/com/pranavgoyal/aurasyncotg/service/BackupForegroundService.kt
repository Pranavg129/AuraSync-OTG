package com.pranavgoyal.aurasyncotg.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import com.pranavgoyal.aurasyncotg.AuraSyncApp
import com.pranavgoyal.aurasyncotg.core.sync.BackupEngine
import com.pranavgoyal.aurasyncotg.data.model.BackupStatus
import com.pranavgoyal.aurasyncotg.data.model.TransferProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Foreground Service (`dataSync` type) with PARTIAL_WAKE_LOCK so Android never kills
 * large USB OTG backups when the screen turns off.
 */
class BackupForegroundService : Service() {

    private val tag = "AuraSyncBackupService"
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null
    private val cancelledFlag = AtomicBoolean(false)
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CANCEL_BACKUP -> {
                cancelledFlag.set(true)
                _progressFlow.value = _progressFlow.value.copy(phaseLabel = "Cancelling...")
                return START_NOT_STICKY
            }

            ACTION_START_BACKUP, null -> {
                if (activeJob?.isActive == true) {
                    Log.d(tag, "Backup already running; ignoring duplicate start.")
                    return START_STICKY
                }
                startForegroundSafe(
                    TransferProgress(isRunning = true, phaseLabel = "Initializing OTG Drive...")
                )
                launchBackupJob()
            }
        }
        return START_NOT_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        super.onTimeout(startId, fgsType)
        // Android 15 dataSync FGS time limit safeguard
        Log.w(tag, "Foreground service timeout reached (type=$fgsType); cancelling transfer safely.")
        cancelledFlag.set(true)
        stopSelf(startId)
    }

    private fun startForegroundSafe(initialProgress: TransferProgress) {
        val notification = NotificationHelper.buildProgressNotification(this, initialProgress)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.NOTIF_ID_PROGRESS,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NotificationHelper.NOTIF_ID_PROGRESS, notification)
        }
    }

    private fun launchBackupJob() {
        cancelledFlag.set(false)
        acquireWakeLock()

        activeJob = serviceScope.launch {
            val app = applicationContext as AuraSyncApp
            val notifManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            var lastStatus = BackupStatus.FAILED
            var lastNotifUpdateMs = 0L

            try {
                val backend = app.usbDeviceMonitor.openActiveBackend()
                if (backend == null) {
                    _progressFlow.value = TransferProgress(
                        isRunning = false,
                        phaseLabel = "No Writable Drive",
                        lastFinishedStatus = BackupStatus.FAILED,
                        lastMessage = "Please connect an OTG drive and grant access (SAF or USB Host)."
                    )
                    NotificationHelper.showCompletionNotification(
                        this@BackupForegroundService,
                        BackupStatus.FAILED,
                        0, 0, 1
                    )
                    return@launch
                }

                val settings = app.preferences.settingsFlow.first()
                val engine = BackupEngine(this@BackupForegroundService, app.repository)

                backend.use { activeBackend ->
                    lastStatus = engine.runBackup(
                        backend = activeBackend,
                        settings = settings,
                        isCancelled = { cancelledFlag.get() },
                        onProgress = { progress ->
                            _progressFlow.value = progress
                            if (progress.isRunning) {
                                val now = System.currentTimeMillis()
                                if (now - lastNotifUpdateMs >= 450L) {
                                    lastNotifUpdateMs = now
                                    val notif = NotificationHelper.buildProgressNotification(
                                        this@BackupForegroundService,
                                        progress
                                    )
                                    notifManager.notify(NotificationHelper.NOTIF_ID_PROGRESS, notif)
                                }
                            }
                        }
                    )
                }

                val finalProg = _progressFlow.value
                NotificationHelper.showCompletionNotification(
                    this@BackupForegroundService,
                    lastStatus,
                    finalProg.verifiedFiles,
                    finalProg.skippedFiles,
                    finalProg.errorFiles
                )
            } finally {
                app.usbDeviceMonitor.refreshConnectedDrives()
                releaseWakeLock()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun acquireWakeLock() {
        runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "AuraSyncOTG::BackupWakeLock"
            ).apply {
                setReferenceCounted(false)
                // Safety cap: 4 hours max so battery can never drain indefinitely
                acquire(4L * 60L * 60L * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            wakeLock?.let { if (it.isHeld) it.release() }
        }
        wakeLock = null
    }

    override fun onDestroy() {
        cancelledFlag.set(true)
        releaseWakeLock()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START_BACKUP = "com.pranavgoyal.aurasyncotg.ACTION_START_BACKUP"
        const val ACTION_CANCEL_BACKUP = "com.pranavgoyal.aurasyncotg.ACTION_CANCEL_BACKUP"

        private val _progressFlow = MutableStateFlow(TransferProgress())
        val progressFlow: StateFlow<TransferProgress> = _progressFlow.asStateFlow()

        fun dismissSafeEjectReminder() {
            _progressFlow.value = _progressFlow.value.copy(showSafeEjectReminder = false)
        }
    }
}
