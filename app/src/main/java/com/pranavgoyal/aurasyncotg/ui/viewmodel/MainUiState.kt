package com.pranavgoyal.aurasyncotg.ui.viewmodel

import com.pranavgoyal.aurasyncotg.data.db.BackupLogEntity
import com.pranavgoyal.aurasyncotg.data.db.BackupSessionEntity
import com.pranavgoyal.aurasyncotg.data.model.BackupSettings
import com.pranavgoyal.aurasyncotg.data.model.BatteryState
import com.pranavgoyal.aurasyncotg.data.model.ConnectedDriveInfo
import com.pranavgoyal.aurasyncotg.data.model.SafeDeleteSummary
import com.pranavgoyal.aurasyncotg.data.model.TransferProgress

data class MainUiState(
    val connectedDrive: ConnectedDriveInfo? = null,
    val settings: BackupSettings = BackupSettings(),
    val progress: TransferProgress = TransferProgress(),
    val battery: BatteryState = BatteryState(),
    val hasAllFilesAccess: Boolean = false,
    val hasMediaPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val safeDeleteSummary: SafeDeleteSummary = SafeDeleteSummary(0, 0L, emptyMap()),
    val sessions: List<BackupSessionEntity> = emptyList(),
    val selectedSessionLogs: Map<Long, List<BackupLogEntity>> = emptyMap(),
    val expandedSessionId: Long? = null,
    val totalVerifiedFiles: Int = 0,
    val totalVerifiedBytes: Long = 0L,
    val isDeletingSources: Boolean = false,
    val showSafeDeleteSheet: Boolean = false,
    val showLowBatteryDialog: Boolean = false,
    val showAboutDialog: Boolean = false,
    val userBannerMessage: String? = null
)
