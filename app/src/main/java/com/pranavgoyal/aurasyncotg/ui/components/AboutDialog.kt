package com.pranavgoyal.aurasyncotg.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.pranavgoyal.aurasyncotg.BuildConfig
import com.pranavgoyal.aurasyncotg.R
import com.pranavgoyal.aurasyncotg.core.storage.NtfsBridge
import com.pranavgoyal.aurasyncotg.ui.theme.GlassBorder
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlue
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlueSoft
import com.pranavgoyal.aurasyncotg.ui.theme.IosMint
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary

@Composable
fun AboutDialog(
    onDismiss: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            containerAlpha = 0.92f,
            contentPadding = PaddingValues(22.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.aurasync_logo),
                    contentDescription = "AuraSync OTG Logo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "AuraSync OTG",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Version ${BuildConfig.VERSION_NAME} • API 26–35",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            GlassPill(
                text = "Developed by Pranav Goyal",
                icon = Icons.Rounded.Security,
                accentColor = IosBlue,
                backgroundColor = IosBlueSoft
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Fast, checksum-verified USB OTG backup vault built with Kotlin, Jetpack Compose Material 3, Room, DataStore, Android SAF, and libaums.",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AboutBullet("SHA-256 + CRC32 read-back verification before Safe Delete")
                AboutBullet("Plug-and-play USB Mass Storage & Media Mount auto-detection")
                AboutBullet("exFAT & FAT32 via SAF + Direct USB Host (libaums)")
                AboutBullet(
                    if (NtfsBridge.isNativeLibraryLoaded) {
                        "NTFS native ntfs-3g bridge: Loaded & Ready"
                    } else {
                        "NTFS supported via OS SAF mount (optional JNI bridge ready)"
                    }
                )
                AboutBullet("WakeLock + dataSync Foreground Service for screen-off reliability")
            }

            Spacer(modifier = Modifier.height(16.dp))

            GlassActionButton(
                label = "GitHub • Pranavg129",
                icon = Icons.Rounded.Code,
                onClick = { runCatching { uriHandler.openUri(PRANAV_GITHUB_URL) } },
                outlined = true,
                containerColor = IosBlue,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            GlassActionButton(
                label = "Close",
                icon = Icons.Rounded.CheckCircle,
                onClick = onDismiss,
                containerColor = IosBlue,
                contentColor = Color.White,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AboutBullet(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = IosMint,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
        )
    }
}
