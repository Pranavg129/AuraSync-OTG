package com.pranavgoyal.aurasyncotg.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pranavgoyal.aurasyncotg.AuraSyncApp
import com.pranavgoyal.aurasyncotg.core.sync.SafeDeleteManager
import com.pranavgoyal.aurasyncotg.core.util.BatteryMonitor
import com.pranavgoyal.aurasyncotg.core.util.FormatUtils
import com.pranavgoyal.aurasyncotg.core.util.PermissionHelper
import com.pranavgoyal.aurasyncotg.data.model.CustomFolderRule
import com.pranavgoyal.aurasyncotg.data.model.DuplicatePolicy
import com.pranavgoyal.aurasyncotg.service.BackupForegroundService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AuraSyncApp
    private val preferences = app.preferences
    private val repository = app.repository
    private val usbMonitor = app.usbDeviceMonitor
    private val safeDeleteManager = SafeDeleteManager(app, repository)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        observeFlows()
        refreshSystemStatus()
    }

    private fun observeFlows() {
        viewModelScope.launch {
            usbMonitor.connectedDrive.collect { drive ->
                _uiState.update { it.copy(connectedDrive = drive) }
            }
        }
        viewModelScope.launch {
            preferences.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
            }
        }
        viewModelScope.launch {
            BackupForegroundService.progressFlow.collect { progress ->
                _uiState.update { it.copy(progress = progress) }
            }
        }
        viewModelScope.launch {
            repository.sessionsFlow.collect { sessions ->
                _uiState.update { it.copy(sessions = sessions) }
            }
        }
        viewModelScope.launch {
            repository.totalVerifiedCountFlow.collect { count ->
                _uiState.update { it.copy(totalVerifiedFiles = count) }
            }
        }
        viewModelScope.launch {
            repository.totalVerifiedBytesFlow.collect { bytes ->
                _uiState.update { it.copy(totalVerifiedBytes = bytes) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            repository.eligibleForDeleteFlow.collect { eligible ->
                val summary = safeDeleteManager.buildSummary(eligible)
                _uiState.update { it.copy(safeDeleteSummary = summary) }
            }
        }
    }

    fun refreshSystemStatus() {
        usbMonitor.refreshConnectedDrives()
        val battery = BatteryMonitor.getCurrentState(app)
        _uiState.update {
            it.copy(
                battery = battery,
                hasAllFilesAccess = PermissionHelper.hasAllFilesAccess(),
                hasMediaPermission = PermissionHelper.hasMediaPermissions(app),
                hasNotificationPermission = PermissionHelper.hasNotificationPermission(app)
            )
        }
    }

    fun requestUsbHostPermissionIfNeeded() {
        val pendingDevice = usbMonitor.needsUsbPermission.value
        if (pendingDevice != null) {
            usbMonitor.requestUsbPermission(pendingDevice)
        } else {
            refreshSystemStatus()
        }
    }

    fun onStartBackupTapped(bypassBatteryWarning: Boolean = false) {
        refreshSystemStatus()
        val state = _uiState.value
        if (state.progress.isRunning) return

        val drive = state.connectedDrive
        if (drive == null) {
            _uiState.update {
                it.copy(userBannerMessage = "Connect an external OTG HDD, SSD, or flash drive first.")
            }
            return
        }
        if (!drive.isWritable) {
            if (usbMonitor.needsUsbPermission.value != null) {
                requestUsbHostPermissionIfNeeded()
            } else {
                _uiState.update {
                    it.copy(userBannerMessage = drive.statusNote ?: "Pick destination folder via SAF to enable writes.")
                }
            }
            return
        }

        // Low battery safety warning (<15%) for high-power mechanical HDDs
        if (!bypassBatteryWarning && state.settings.warnOnLowBattery && state.battery.isLowForHdd) {
            _uiState.update { it.copy(showLowBatteryDialog = true) }
            return
        }

        val intent = Intent(app, BackupForegroundService::class.java).apply {
            action = BackupForegroundService.ACTION_START_BACKUP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            app.startForegroundService(intent)
        } else {
            app.startService(intent)
        }
    }

    fun cancelBackup() {
        val intent = Intent(app, BackupForegroundService::class.java).apply {
            action = BackupForegroundService.ACTION_CANCEL_BACKUP
        }
        app.startService(intent)
    }

    fun dismissLowBatteryDialog() {
        _uiState.update { it.copy(showLowBatteryDialog = false) }
    }

    fun proceedDespiteLowBattery() {
        _uiState.update { it.copy(showLowBatteryDialog = false) }
        onStartBackupTapped(bypassBatteryWarning = true)
    }

    fun onSafeDeleteTapped() {
        val state = _uiState.value
        if (state.connectedDrive == null || !state.connectedDrive.isWritable) {
            _uiState.update {
                it.copy(userBannerMessage = "Reconnect your backup drive to verify checksums before freeing space.")
            }
            return
        }
        if (state.safeDeleteSummary.totalFiles == 0) {
            _uiState.update {
                it.copy(userBannerMessage = "No verified source files waiting to be freed right now.")
            }
            return
        }
        _uiState.update { it.copy(showSafeDeleteSheet = true) }
    }

    fun dismissSafeDeleteSheet() {
        _uiState.update { it.copy(showSafeDeleteSheet = false) }
    }

    fun confirmSafeDelete() {
        if (_uiState.value.isDeletingSources) return
        _uiState.update { it.copy(isDeletingSources = true) }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val backend = usbMonitor.openActiveBackend()
                if (backend == null) {
                    _uiState.update {
                        it.copy(
                            isDeletingSources = false,
                            showSafeDeleteSheet = false,
                            userBannerMessage = "Drive unavailable. Safety lock prevented any deletions."
                        )
                    }
                    return@launch
                }

                val result = backend.use { active ->
                    safeDeleteManager.deleteVerifiedSources(active)
                }

                val msg = buildString {
                    append("Freed ${FormatUtils.formatBytes(result.freedBytes)} (${result.deletedCount} file(s)).")
                    if (result.skippedUnverified > 0) {
                        append(" Skipped ${result.skippedUnverified} unverified file(s) safely.")
                    }
                }
                _uiState.update {
                    it.copy(
                        isDeletingSources = false,
                        showSafeDeleteSheet = false,
                        userBannerMessage = msg
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDeletingSources = false,
                        showSafeDeleteSheet = false,
                        userBannerMessage = "Safe Delete aborted: ${e.localizedMessage ?: "Drive error"}"
                    )
                }
            }
        }
    }

    fun onDestinationTreePicked(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                app.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val doc = DocumentFile.fromTreeUri(app, uri)
            val name = doc?.name ?: "AuraSync_Backup"
            preferences.setDestinationFolder(uri.toString(), name)
            usbMonitor.refreshConnectedDrives()
            _uiState.update { it.copy(userBannerMessage = "Destination remembered: $name") }
        }
    }

    fun clearDestinationFolder() {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.setDestinationFolder(null, "AuraSync_Backup")
            usbMonitor.refreshConnectedDrives()
            _uiState.update { it.copy(userBannerMessage = "Cleared saved SAF destination.") }
        }
    }

    fun onCustomFolderPicked(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                app.contentResolver.takePersistableUriPermission(uri, flags)
            }
            val doc = DocumentFile.fromTreeUri(app, uri)
            val displayName = doc?.name ?: "Custom Folder"
            val hint = uri.lastPathSegment?.substringAfter(':', displayName) ?: displayName
            preferences.addCustomFolder(
                CustomFolderRule(
                    uriString = uri.toString(),
                    displayName = displayName,
                    pathHint = hint
                )
            )
            _uiState.update { it.copy(userBannerMessage = "Added folder: $displayName") }
        }
    }

    fun removeCustomFolder(uriString: String) {
        viewModelScope.launch {
            preferences.removeCustomFolder(uriString)
        }
    }

    fun setAutoBackupOnConnect(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoBackupOnConnect(enabled) }
    }

    fun setAutoDeleteAfterVerify(enabled: Boolean) {
        viewModelScope.launch { preferences.setAutoDeleteAfterVerify(enabled) }
    }

    fun setWarnOnLowBattery(enabled: Boolean) {
        viewModelScope.launch { preferences.setWarnOnLowBattery(enabled) }
    }

    fun toggleDefaultFolder(folderId: String, enabled: Boolean) {
        viewModelScope.launch { preferences.toggleDefaultFolder(folderId, enabled) }
    }

    fun setDuplicatePolicy(policy: DuplicatePolicy) {
        viewModelScope.launch { preferences.setDuplicatePolicy(policy) }
    }

    fun toggleSessionExpanded(sessionId: Long) {
        val current = _uiState.value.expandedSessionId
        if (current == sessionId) {
            _uiState.update { it.copy(expandedSessionId = null) }
            return
        }
        _uiState.update { it.copy(expandedSessionId = sessionId) }
        viewModelScope.launch(Dispatchers.IO) {
            val logs = repository.getLogsForSession(sessionId)
            _uiState.update {
                it.copy(selectedSessionLogs = it.selectedSessionLogs + (sessionId to logs))
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearHistory()
            _uiState.update {
                it.copy(
                    expandedSessionId = null,
                    selectedSessionLogs = emptyMap(),
                    userBannerMessage = "Backup history cleared."
                )
            }
        }
    }

    fun dismissSafeEjectReminder() {
        BackupForegroundService.dismissSafeEjectReminder()
    }

    fun dismissBanner() {
        _uiState.update { it.copy(userBannerMessage = null) }
    }

    fun openAboutDialog() {
        _uiState.update { it.copy(showAboutDialog = true) }
    }

    fun dismissAboutDialog() {
        _uiState.update { it.copy(showAboutDialog = false) }
    }
}
