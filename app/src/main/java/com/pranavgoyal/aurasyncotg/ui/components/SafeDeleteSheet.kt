package com.pranavgoyal.aurasyncotg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pranavgoyal.aurasyncotg.core.util.FormatUtils
import com.pranavgoyal.aurasyncotg.data.model.SafeDeleteSummary
import com.pranavgoyal.aurasyncotg.ui.theme.AuraBgTop
import com.pranavgoyal.aurasyncotg.ui.theme.IosCoral
import com.pranavgoyal.aurasyncotg.ui.theme.IosMint
import com.pranavgoyal.aurasyncotg.ui.theme.IosMintSoft
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SafeDeleteBottomSheet(
    summary: SafeDeleteSummary,
    driveName: String,
    isDeleting: Boolean,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AuraBgTop,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = IosMint,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Free Up Phone Storage",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Checksum safety lock active",
                        style = MaterialTheme.typography.bodyMedium.copy(color = IosMint)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                containerAlpha = 0.80f
            ) {
                Text(
                    text = FormatUtils.formatBytes(summary.totalBytes),
                    style = MaterialTheme.typography.displaySmall.copy(
                        color = IosMint,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${summary.totalFiles} verified file(s) will be safely removed from your phone.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                GlassPill(
                    text = "Re-checked on $driveName before deleting",
                    icon = Icons.Rounded.VerifiedUser,
                    accentColor = IosMint,
                    backgroundColor = IosMintSoft
                )
            }

            if (summary.folderBreakdown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "BREAKDOWN BY FOLDER",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))

                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp),
                    containerAlpha = 0.72f
                ) {
                    summary.folderBreakdown.entries.forEachIndexed { idx, (folder, pair) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Folder,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$folder (${pair.first})",
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Text(
                                text = FormatUtils.formatBytes(pair.second),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (idx < summary.folderBreakdown.size - 1) {
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassActionButton(
                    label = "Cancel",
                    icon = Icons.Rounded.VerifiedUser,
                    onClick = onDismiss,
                    outlined = true,
                    containerColor = TextSecondary,
                    enabled = !isDeleting,
                    modifier = Modifier.weight(1f)
                )
                GlassActionButton(
                    label = if (isDeleting) "Cleaning..." else "Free ${FormatUtils.formatBytes(summary.totalBytes)}",
                    icon = Icons.Rounded.DeleteSweep,
                    onClick = onConfirmDelete,
                    containerColor = IosCoral,
                    contentColor = Color.White,
                    enabled = !isDeleting && summary.totalFiles > 0,
                    modifier = Modifier.weight(1.35f)
                )
            }
        }
    }
}
