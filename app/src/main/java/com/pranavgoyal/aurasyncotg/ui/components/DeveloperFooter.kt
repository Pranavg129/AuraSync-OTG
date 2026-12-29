package com.pranavgoyal.aurasyncotg.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlue
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlueSoft
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary

const val PRANAV_GITHUB_URL = "https://github.com/Pranavg129"

@Composable
fun DeveloperFooterPill(
    text: String = "Crafted by Pranav Goyal",
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uriHandler = LocalUriHandler.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        GlassPill(
            text = text,
            icon = Icons.Rounded.AutoAwesome,
            accentColor = TextSecondary,
            backgroundColor = Color.White.copy(alpha = 0.72f),
            onClick = onClick
        )
        Spacer(modifier = Modifier.height(6.dp))
        GlassPill(
            text = "github.com/Pranavg129",
            icon = Icons.Rounded.Code,
            accentColor = IosBlue,
            backgroundColor = IosBlueSoft,
            onClick = { runCatching { uriHandler.openUri(PRANAV_GITHUB_URL) } }
        )
    }
}
