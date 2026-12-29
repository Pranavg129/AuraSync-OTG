package com.pranavgoyal.aurasyncotg.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pranavgoyal.aurasyncotg.ui.theme.AuraBgBottom
import com.pranavgoyal.aurasyncotg.ui.theme.AuraBgTop
import com.pranavgoyal.aurasyncotg.ui.theme.AuraOrbBlue
import com.pranavgoyal.aurasyncotg.ui.theme.AuraOrbMint
import com.pranavgoyal.aurasyncotg.ui.theme.AuraOrbPeriwinkle
import com.pranavgoyal.aurasyncotg.ui.theme.GlassBorder
import com.pranavgoyal.aurasyncotg.ui.theme.GlassShadowAmbient
import com.pranavgoyal.aurasyncotg.ui.theme.GlassShadowSpot
import com.pranavgoyal.aurasyncotg.ui.theme.GlassWhite
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlue
import com.pranavgoyal.aurasyncotg.ui.theme.IosMint
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary

/**
 * Full-screen off-white / ice-blue mesh gradient background with blurred ambient pastel orbs
 * that give frosted cards real depth and refraction.
 */
@Composable
fun AuraMeshBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(72.dp, BlurredEdgeTreatment.Unbounded)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(AuraBgTop, AuraBgBottom, Color(0xFFF6FAFF))
                )
            )
    ) {
        // Ambient orb layer blurred behind floating frosted cards
        Box(modifier = Modifier.fillMaxSize().then(blurModifier)) {
            Box(
                modifier = Modifier
                    .size(290.dp)
                    .offset(x = (-70).dp, y = (-50).dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(AuraOrbBlue.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(260.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 80.dp, y = 140.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(AuraOrbPeriwinkle.copy(alpha = 0.62f), Color.Transparent)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .align(Alignment.BottomCenter)
                    .offset(x = (-20).dp, y = 110.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(AuraOrbMint.copy(alpha = 0.55f), Color.Transparent)
                        )
                    )
            )
        }
        content()
    }
}

/**
 * Translucent iOS frosted glass card with crisp 1dp inner highlight border & diffuse shadow.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    containerAlpha: Float = 0.65f,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val clickMod = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = shape,
                ambientColor = GlassShadowAmbient,
                spotColor = GlassShadowSpot,
                clip = false
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (containerAlpha + 0.10f).coerceAtMost(0.92f)),
                        Color.White.copy(alpha = containerAlpha)
                    )
                )
            )
            .border(
                BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            GlassBorder,
                            Color.White.copy(alpha = 0.45f),
                            GlassBorder.copy(alpha = 0.72f)
                        )
                    )
                ),
                shape = shape
            )
            .then(clickMod)
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

/**
 * Soft rounded pill badge for drive status, filesystem tags (exFAT/FAT32/NTFS), and developer credit.
 */
@Composable
fun GlassPill(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accentColor: Color = IosBlue,
    backgroundColor: Color = GlassWhite,
    onClick: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = CircleShape,
        color = backgroundColor,
        border = BorderStroke(1.dp, GlassBorder),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor
                )
            )
        }
    }
}

/**
 * Vibrant iOS-style frosted action button (`RoundedCornerShape(16.dp)`).
 */
@Composable
fun GlassActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = IosBlue,
    contentColor: Color = Color.White,
    outlined: Boolean = false,
    height: Dp = 54.dp
) {
    val bgBrush = if (outlined) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.78f), Color.White.copy(alpha = 0.56f)))
    } else if (enabled) {
        Brush.linearGradient(listOf(containerColor, containerColor.copy(alpha = 0.85f)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFB7C3D4), Color(0xFFA7B5C8)))
    }
    val fgColor = if (outlined) {
        if (enabled) containerColor else TextSecondary.copy(alpha = 0.6f)
    } else {
        contentColor
    }
    val border = if (outlined) {
        BorderStroke(1.dp, GlassBorder)
    } else {
        BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
    }

    val shadowElevation = if (outlined) 0.dp else if (enabled) 12.dp else 4.dp

    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = shadowElevation,
                shape = RoundedCornerShape(16.dp),
                ambientColor = containerColor.copy(alpha = 0.25f),
                spotColor = containerColor.copy(alpha = 0.30f)
            )
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (outlined) {
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.80f)))
                } else {
                    bgBrush
                }
            )
            .border(border, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = fgColor,
                    fontWeight = FontWeight.SemiBold
                )
            )
        }
    }
}

/**
 * Tactile iOS-style circular toggle switch with smooth spring animation.
 */
@Composable
fun IosGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = IosMint
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) activeColor else Color(0xFFD1D9E6),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 2.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(50.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
