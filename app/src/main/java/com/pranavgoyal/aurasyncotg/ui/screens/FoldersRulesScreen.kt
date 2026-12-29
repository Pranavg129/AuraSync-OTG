package com.pranavgoyal.aurasyncotg.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pranavgoyal.aurasyncotg.data.model.DefaultMediaFolder
import com.pranavgoyal.aurasyncotg.data.model.DuplicatePolicy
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
fun FoldersRulesScreen(
    state: MainUiState,
    onToggleDefaultFolder: (String, Boolean) -> Unit,
    onAddCustomFolder: () -> Unit,
    onRemoveCustomFolder: (String) -> Unit,
    onPickDestination: () -> Unit,
    onClearDestination: () -> Unit,
    onToggleAutoDelete: (Boolean) -> Unit,
    onToggleLowBatteryWarn: (Boolean) -> Unit,
    onSelectDuplicatePolicy: (DuplicatePolicy) -> Unit,
    onOpenAllFilesPermission: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp, bottom = 128.dp)
    ) {
        Text(
            text = "Folders & Rules",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Choose media sources, target drive & safety policies",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Destination Folder on HDD / SSD
        SectionLabel("DESTINATION ON EXTERNAL DRIVE")
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(IosBlueSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = IosBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.settings.destinationDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (state.settings.destinationTreeUri != null) {
                            "Persisted via SAF (exFAT / FAT32 / mounted NTFS)"
                        } else {
                            "Auto-uses USB Host (libaums) or pick SAF folder"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (state.settings.destinationTreeUri != null) {
                    IconButton(onClick = onClearDestination) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear destination",
                            tint = IosCoral
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            GlassActionButton(
                label = "Pick Drive Folder (SAF)",
                icon = Icons.Rounded.FolderOpen,
                onClick = onPickDestination,
                containerColor = IosBlue,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Permissions Banner
        if (!state.hasAllFilesAccess) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                containerAlpha = 0.72f,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(IosAmberSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = IosAmber,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "All-Files Access Recommended",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Allows direct scanning of DCIM, Pictures, Movies & Downloads.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                GlassActionButton(
                    label = "Grant Storage Access",
                    icon = Icons.Rounded.Security,
                    onClick = onOpenAllFilesPermission,
                    outlined = true,
                    containerColor = IosAmber,
                    height = 44.dp,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
        }

        // Default Media Folders
        SectionLabel("DEFAULT MEDIA FOLDERS")
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        ) {
            DefaultMediaFolder.entries.forEachIndexed { idx, folder ->
                val checked = folder.id in state.settings.enabledDefaultFolders
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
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
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (checked) IosBlueSoft else Color(0xFFEDF1F7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = folderIcon(folder),
                                contentDescription = null,
                                tint = if (checked) IosBlue else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(text = folder.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(text = folder.relativePath, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    IosGlassSwitch(
                        checked = checked,
                        onCheckedChange = { onToggleDefaultFolder(folder.id, it) },
                        activeColor = IosBlue
                    )
                }
                if (idx < DefaultMediaFolder.entries.size - 1) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFE6EDF6))
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Custom Folders
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionLabel("CUSTOM LOCAL FOLDERS")
            GlassPill(
                text = "Add Folder",
                icon = Icons.Rounded.Add,
                accentColor = IosBlue,
                backgroundColor = IosBlueSoft,
                onClick = onAddCustomFolder
            )
        }
        Spacer(modifier = Modifier.height(6.dp))

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            if (state.settings.customFolders.isEmpty()) {
                Text(
                    text = "No custom folders added yet. Tap \"Add Folder\" to include WhatsApp documents, recordings, or project folders.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                state.settings.customFolders.forEachIndexed { idx, rule ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = IosBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = rule.displayName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = rule.pathHint,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { onRemoveCustomFolder(rule.uriString) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove folder",
                                tint = IosCoral
                            )
                        }
                    }
                    if (idx < state.settings.customFolders.size - 1) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color(0xFFE6EDF6))
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Safety & Sync Rules
        SectionLabel("VERIFICATION & SAFETY RULES")
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            // Auto-delete after verified backup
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
                            .background(IosMintSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = null,
                            tint = IosMint,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Auto-delete after verified backup",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Deletes phone copy only after SHA-256 & CRC32 match",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                IosGlassSwitch(
                    checked = state.settings.autoDeleteAfterVerify,
                    onCheckedChange = onToggleAutoDelete,
                    activeColor = IosMint
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFE6EDF6))
            )
            Spacer(modifier = Modifier.height(14.dp))

            // Low battery warning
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
                    Column {
                        Text(
                            text = "Low battery HDD warning",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Warn below 15% before spinning up external HDDs",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                IosGlassSwitch(
                    checked = state.settings.warnOnLowBattery,
                    onCheckedChange = onToggleLowBatteryWarn,
                    activeColor = IosAmber
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Duplicate Filename Policy",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DuplicatePolicy.entries.forEach { policy ->
                    val selected = state.settings.duplicatePolicy == policy
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) IosBlue else Color.White.copy(alpha = 0.6f))
                            .border(1.dp, if (selected) IosBlue else GlassBorder, RoundedCornerShape(16.dp))
                            .clickable { onSelectDuplicatePolicy(policy) }
                            .padding(vertical = 12.dp, horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (policy == DuplicatePolicy.RENAME) "Keep Both" else "Skip",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = if (selected) Color.White else TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = state.settings.duplicatePolicy.description,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        DeveloperFooterPill(text = "Crafted by Pranav Goyal", onClick = onOpenAbout)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
    )
}

private fun folderIcon(folder: DefaultMediaFolder): ImageVector {
    return when (folder) {
        DefaultMediaFolder.CAMERA -> Icons.Rounded.CameraAlt
        DefaultMediaFolder.PICTURES -> Icons.Rounded.PhotoLibrary
        DefaultMediaFolder.MOVIES -> Icons.Rounded.Movie
        DefaultMediaFolder.DOWNLOADS -> Icons.Rounded.Download
    }
}
