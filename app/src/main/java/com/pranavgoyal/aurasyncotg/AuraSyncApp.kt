package com.pranavgoyal.aurasyncotg

import android.app.Application
import com.pranavgoyal.aurasyncotg.core.usb.UsbDeviceMonitor
import com.pranavgoyal.aurasyncotg.data.db.AuraSyncDatabase
import com.pranavgoyal.aurasyncotg.data.prefs.AppPreferences
import com.pranavgoyal.aurasyncotg.data.repository.BackupRepository
import com.pranavgoyal.aurasyncotg.service.NotificationHelper

class AuraSyncApp : Application() {

    lateinit var database: AuraSyncDatabase
        private set

    lateinit var preferences: AppPreferences
        private set

    lateinit var repository: BackupRepository
        private set

    lateinit var usbDeviceMonitor: UsbDeviceMonitor
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
        database = AuraSyncDatabase.getInstance(this)
        preferences = AppPreferences(this)
        repository = BackupRepository(database)
        usbDeviceMonitor = UsbDeviceMonitor(this, preferences)
        usbDeviceMonitor.refreshConnectedDrives()
    }
}
