package com.pranavgoyal.aurasyncotg.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pranavgoyal.aurasyncotg.core.util.FormatUtils
import com.pranavgoyal.aurasyncotg.data.db.BackupLogEntity
import com.pranavgoyal.aurasyncotg.data.db.BackupSessionEntity
import com.pranavgoyal.aurasyncotg.data.model.BackupStatus
import com.pranavgoyal.aurasyncotg.data.model.LogAction
import com.pranavgoyal.aurasyncotg.ui.components.DeveloperFooterPill
import com.pranavgoyal.aurasyncotg.ui.components.GlassCard
import com.pranavgoyal.aurasyncotg.ui.components.GlassPill
import com.pranavgoyal.aurasyncotg.ui.theme.IosAmber
import com.pranavgoyal.aurasyncotg.ui.theme.IosAmberSoft
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlue
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlueSoft
import com.pranavgoyal.aurasyncotg.ui.theme.IosCoral
import com.pranavgoyal.aurasyncotg.ui.theme.IosCoralSoft
import com.pranavgoyal.aurasyncotg.ui.theme.IosMint
import com.pranavgoyal.aurasyncotg.ui.theme.IosMintSoft
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary
import com.pranavgoyal.aurasyncotg.ui.viewmodel.MainUiState

@Composable
fun HistoryLogsScreen(
    state: MainUiState,
    onToggleSession: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Backup History",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Timeline of verified transfers & checksum logs",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (state.sessions.isNotEmpty()) {
                    IconButton(onClick = onClearHistory) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear history",
                            tint = IosCoral
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryTile(
                    title = "Verified Data",
                    value = FormatUtils.formatBytes(state.totalVerifiedBytes),
                    color = IosBlue,
                    modifier = Modifier.weight(1f)
                )
                SummaryTile(
                    title = "Files Safe",
                    value = "${state.totalVerifiedFiles}",
                    color = IosMint,
                    modifier = Modifier.weight(1f)
                )
                SummaryTile(
                    title = "Sessions",
                    value = "${state.sessions.size}",
                    color = TextSecondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.sessions.isEmpty()) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    contentPadding = PaddingValues(28.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = TextSecondary.copy(alpha = 0.6f),
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No backups recorded yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Connect an OTG drive and tap Start Backup to see detailed verification logs here.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(state.sessions, key = { it.id }) { session ->
                val expanded = state.expandedSessionId == session.id
                val logs = state.selectedSessionLogs[session.id].orEmpty()
                SessionTimelineCard(
                    session = session,
                    expanded = expanded,
                    logs = logs,
                    onClick = { onToggleSession(session.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            DeveloperFooterPill(
                text = "Crafted by Pranav Goyal",
                onClick = onOpenAbout
            )
        }
    }
}

@Composable
private fun SummaryTile(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = color
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SessionTimelineCard(
    session: BackupSessionEntity,
    expanded: Boolean,
    logs: List<BackupLogEntity>,
    onClick: () -> Unit
) {
    val status = runCatching { BackupStatus.valueOf(session.status) }.getOrDefault(BackupStatus.COMPLETED)
    val (accent, softBg, icon) = when (status) {
        BackupStatus.COMPLETED -> Triple(IosMint, IosMintSoft, Icons.Rounded.CheckCircle)
        BackupStatus.PARTIAL -> Triple(IosAmber, IosAmberSoft, Icons.Rounded.WarningAmber)
        BackupStatus.INTERRUPTED, BackupStatus.FAILED -> Triple(IosCoral, IosCoralSoft, Icons.Rounded.ErrorOutline)
        BackupStatus.CANCELLED -> Triple(TextSecondary, Color(0xFFEDF1F7), Icons.Rounded.WarningAmber)
        BackupStatus.RUNNING -> Triple(IosBlue, IosBlueSoft, Icons.Rounded.History)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(softBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.driveName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FormatUtils.formatTimestamp(session.startedAtMs)} • ${FormatUtils.formatDuration(session.startedAtMs, session.finishedAtMs)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            GlassPill(
                text = session.fileSystem,
                accentColor = IosBlue,
                backgroundColor = IosBlueSoft
            )
            Icon(
                imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = FormatUtils.formatBytes(session.bytesTransferred),
                style = MaterialTheme.typography.labelLarge.copy(color = IosBlue)
            )
            Text(
                text = "${session.filesVerified} verified",
                style = MaterialTheme.typography.labelMedium.copy(color = IosMint)
            )
            Text(
                text = "${session.filesSkipped} skipped",
                style = MaterialTheme.typography.labelMedium
            )
            if (session.errorCount > 0) {
                Text(
                    text = "${session.errorCount} err",
                    style = MaterialTheme.typography.labelMedium.copy(color = IosCoral)
                )
            }
        }

        if (!session.notes.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = session.notes,
                style = MaterialTheme.typography.bodyMedium.copy(color = accent)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color(0xFFE6EDF6))
                )
                if (logs.isEmpty()) {
                    Text(
                        text = "Loading item logs...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                } else {
                    logs.take(40).forEach { log ->
                        LogEntryRow(log)
                    }
                    if (logs.size > 40) {
                        Text(
                            text = "Showing latest 40 of ${logs.size} log entries",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LogEntryRow(log: BackupLogEntity) {
    val action = runCatching { LogAction.valueOf(log.action) }.getOrDefault(LogAction.COPIED_VERIFIED)
    val (color, icon) = when (action) {
        LogAction.COPIED_VERIFIED -> IosMint to Icons.Rounded.CheckCircle
        LogAction.SKIPPED -> TextSecondary to Icons.Rounded.SkipNext
        LogAction.DELETED_SOURCE -> IosBlue to Icons.Rounded.DeleteSweep
        LogAction.RENAMED -> IosBlue to Icons.Rounded.History
        LogAction.WARNING -> IosAmber to Icons.Rounded.WarningAmber
        LogAction.ERROR -> IosCoral to Icons.Rounded.ErrorOutline
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = log.fileName,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall.copy(color = color)
                )
            }
            Text(
                text = log.details,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
