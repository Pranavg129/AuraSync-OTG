package com.pranavgoyal.aurasyncotg.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Eject
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.UsbOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pranavgoyal.aurasyncotg.R
import com.pranavgoyal.aurasyncotg.core.util.FormatUtils
import com.pranavgoyal.aurasyncotg.data.model.BackupStatus
import com.pranavgoyal.aurasyncotg.data.model.ConnectedDriveInfo
import com.pranavgoyal.aurasyncotg.ui.components.AnimatedProgressRing
import com.pranavgoyal.aurasyncotg.ui.components.DeveloperFooterPill
import com.pranavgoyal.aurasyncotg.ui.components.GlassActionButton
import com.pranavgoyal.aurasyncotg.ui.components.GlassCard
import com.pranavgoyal.aurasyncotg.ui.components.GlassPill
import com.pranavgoyal.aurasyncotg.ui.components.IosGlassSwitch
import com.pranavgoyal.aurasyncotg.ui.theme.GlassBorder
import com.pranavgoyal.aurasyncotg.ui.theme.IosAmber
import com.pranavgoyal.aurasyncotg.ui.theme.IosAmberSoft
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlue
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlueSoft
import com.pranavgoyal.aurasyncotg.ui.theme.IosCoral
import com.pranavgoyal.aurasyncotg.ui.theme.IosMint
import com.pranavgoyal.aurasyncotg.ui.theme.IosMintSoft
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary
import com.pranavgoyal.aurasyncotg.ui.viewmodel.MainUiState

@Composable
fun HomeScreen(
    state: MainUiState,
    onStartBackup: () -> Unit,
    onCancelBackup: () -> Unit,
    onFreeUpSpace: () -> Unit,
    onToggleAutoBackup: (Boolean) -> Unit,
    onPickDestination: () -> Unit,
    onRefreshDrive: () -> Unit,
    onDismissSafeEject: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drive = state.connectedDrive
    val progress = state.progress
    val isComplete = !progress.isRunning && progress.lastFinishedStatus == BackupStatus.COMPLETED

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 128.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.aurasync_logo),
                    contentDescription = "AuraSync OTG Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(13.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AuraSync OTG",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Checksum-Verified Drive Vault",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Row {
                IconButton(onClick = onRefreshDrive) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh drives",
                        tint = IosBlue
                    )
                }
                IconButton(onClick = onOpenAbout) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "About AuraSync OTG",
                        tint = TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Connected Drive Status Pill Card
        ConnectedDriveCard(
            drive = drive,
            onPickDestination = onPickDestination,
            onRequestUsb = onRefreshDrive
        )

        // Low Battery Warning Banner (< 15% for high-power mechanical HDDs)
        AnimatedVisibility(visible = state.battery.isLowForHdd && state.settings.warnOnLowBattery) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerAlpha = 0.72f,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(IosAmberSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryAlert,
                                contentDescription = null,
                                tint = IosAmber,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Low Battery (${state.battery.levelPercent}%)",
                                style = MaterialTheme.typography.titleMedium.copy(color = IosAmber)
                            )
                            Text(
                                text = "External HDDs draw high power. Charge above 15% to prevent disconnects.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // Safely Eject Reminder Banner
        AnimatedVisibility(visible = progress.showSafeEjectReminder) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    containerAlpha = 0.78f,
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(IosMintSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Eject,
                                contentDescription = null,
                                tint = IosMint,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Safe to Eject Drive",
                                style = MaterialTheme.typography.titleMedium.copy(color = IosMint)
                            )
                            Text(
                                text = progress.lastMessage ?: "All checksums verified on disk.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        IconButton(onClick = onDismissSafeEject) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Circular Animated Progress Ring
        AnimatedProgressRing(
            progress = when {
                progress.isRunning -> progress.overallFraction
                isComplete -> 1f
                else -> 0f
            },
            isRunning = progress.isRunning,
            isDriveConnected = drive?.isWritable == true,
            isComplete = isComplete,
            headlineText = when {
                progress.isRunning -> "${progress.progressPercent}%"
                isComplete -> "100%"
                state.totalVerifiedFiles > 0 -> "${state.totalVerifiedFiles}"
                else -> "Ready"
            },
            subtitleText = when {
                progress.isRunning -> "${progress.processedFiles} / ${progress.totalFiles} files"
                isComplete -> "All verified"
                state.totalVerifiedFiles > 0 -> "Files backed up"
                drive == null -> "Attach OTG drive"
                else -> "Tap Start Backup"
            }
        )

        // Current file indicator while running
        if (progress.isRunning && progress.currentFileName.isNotBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${progress.phaseLabel}: ${progress.currentFileName}",
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
        } else if (!progress.lastMessage.isNullOrBlank() && !progress.showSafeEjectReminder) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = progress.lastMessage,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Live Speed / ETA / Verified Stats Tiles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatGlassTile(
                label = "Speed",
                value = if (progress.isRunning) FormatUtils.formatSpeed(progress.speedBytesPerSec) else "— MB/s",
                icon = Icons.Rounded.Speed,
                accentColor = IosBlue,
                modifier = Modifier.weight(1f)
            )
            StatGlassTile(
                label = if (progress.isRunning) "ETA" else "Vaulted",
                value = if (progress.isRunning) {
                    FormatUtils.formatEta(progress.etaSeconds)
                } else {
                    FormatUtils.formatBytes(state.totalVerifiedBytes)
                },
                icon = Icons.Rounded.Timer,
                accentColor = IosMint,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Primary Frosted Action Area ("Start Backup" / "Free Up Space")
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            if (progress.isRunning) {
                GlassActionButton(
                    label = "Cancel Backup",
                    icon = Icons.Rounded.Stop,
                    onClick = onCancelBackup,
                    containerColor = IosCoral,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                GlassActionButton(
                    label = if (drive?.isWritable == true) "Start Backup" else "Select OTG Drive",
                    icon = if (drive?.isWritable == true) Icons.Rounded.PlayArrow else Icons.Rounded.FolderOpen,
                    onClick = if (drive?.isWritable == true) onStartBackup else onPickDestination,
                    containerColor = IosBlue,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            val eligibleBytes = state.safeDeleteSummary.totalBytes
            GlassActionButton(
                label = if (eligibleBytes > 0L) {
                    "Free Up Space (${FormatUtils.formatBytes(eligibleBytes)})"
                } else {
                    "Free Up Phone Storage"
                },
                icon = Icons.Rounded.DeleteSweep,
                onClick = onFreeUpSpace,
                outlined = true,
                containerColor = if (eligibleBytes > 0L) IosMint else TextSecondary,
                enabled = !progress.isRunning,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Auto-Start on OTG Connect Toggle Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(IosBlueSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = IosBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Auto-Start on OTG Connect",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Begin verified backup as soon as a drive attaches",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                IosGlassSwitch(
                    checked = state.settings.autoBackupOnConnect,
                    onCheckedChange = onToggleAutoBackup,
                    activeColor = IosMint
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        DeveloperFooterPill(
            text = "Crafted by Pranav Goyal",
            onClick = onOpenAbout
        )
    }
}

@Composable
private fun ConnectedDriveCard(
    drive: ConnectedDriveInfo?,
    onPickDestination: () -> Unit,
    onRequestUsb: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(16.dp),
        onClick = { if (drive == null) onPickDestination() else onRequestUsb() }
    ) {
        if (drive == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE6ECF5)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UsbOff,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Waiting for OTG Drive...",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Plug in HDD/SSD/flash drive or tap to pick SAF folder",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (drive.isWritable) IosMintSoft else IosAmberSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Usb,
                            contentDescription = null,
                            tint = if (drive.isWritable) IosMint else IosAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = drive.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (drive.totalBytes > 0L) {
                                "${FormatUtils.formatBytes(drive.freeBytes)} free of ${FormatUtils.formatBytes(drive.totalBytes)}"
                            } else {
                                drive.statusNote ?: "Connected & ready"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                GlassPill(
                    text = drive.fileSystem.displayName,
                    accentColor = if (drive.isWritable) IosBlue else IosAmber,
                    backgroundColor = if (drive.isWritable) IosBlueSoft else IosAmberSoft
                )
            }

            if (drive.totalBytes > 0L) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(
                    progress = { drive.usageFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(CircleShape),
                    color = IosBlue,
                    trackColor = Color(0xFFDCE6F4),
                    strokeCap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
private fun StatGlassTile(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = label, style = MaterialTheme.typography.labelMedium)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
