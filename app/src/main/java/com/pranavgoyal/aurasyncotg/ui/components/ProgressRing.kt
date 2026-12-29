package com.pranavgoyal.aurasyncotg.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pranavgoyal.aurasyncotg.ui.theme.IosBlue
import com.pranavgoyal.aurasyncotg.ui.theme.IosMint
import com.pranavgoyal.aurasyncotg.ui.theme.TextSecondary

@Composable
fun AnimatedProgressRing(
    progress: Float,
    isRunning: Boolean,
    isDriveConnected: Boolean,
    isComplete: Boolean,
    headlineText: String,
    subtitleText: String,
    modifier: Modifier = Modifier,
    size: Dp = 204.dp,
    strokeWidth: Dp = 15.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "ringProgress"
    )

    val pulseTransition = rememberInfiniteTransition(label = "ringPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val idleAngle by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200),
            repeatMode = RepeatMode.Restart
        ),
        label = "idleAngle"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 10.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Subtle outer frosted halo
            drawCircle(
                color = when {
                    isComplete -> IosMint.copy(alpha = 0.14f)
                    isRunning -> IosBlue.copy(alpha = pulseAlpha * 0.25f)
                    isDriveConnected -> IosBlue.copy(alpha = 0.10f)
                    else -> Color.White.copy(alpha = 0.45f)
                },
                radius = this.size.minDimension / 2f - 2.dp.toPx()
            )

            // Soft inner frosted face
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.90f), Color.White.copy(alpha = 0.56f))
                ),
                radius = (this.size.minDimension / 2f) - inset - strokePx * 0.55f
            )

            // Track ring
            drawArc(
                color = Color(0xFFDCE6F4).copy(alpha = 0.72f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active sweep arc
            when {
                isRunning && animatedProgress < 0.02f -> {
                    drawArc(
                        brush = Brush.sweepGradient(colors = listOf(IosBlue, IosMint, IosBlue)),
                        startAngle = idleAngle,
                        sweepAngle = 92f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                animatedProgress > 0f -> {
                    drawArc(
                        brush = Brush.linearGradient(
                            colors = if (isComplete) {
                                listOf(IosMint, Color(0xFF28B463))
                            } else {
                                listOf(IosBlue, IosMint)
                            }
                        ),
                        startAngle = -90f,
                        sweepAngle = animatedProgress * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                isDriveConnected -> {
                    drawArc(
                        color = IosBlue.copy(alpha = pulseAlpha),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx * 0.45f, cap = StrokeCap.Round)
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = when {
                    isComplete -> Icons.Rounded.CheckCircle
                    isRunning -> Icons.Rounded.Sync
                    else -> Icons.Rounded.Usb
                },
                contentDescription = null,
                tint = when {
                    isComplete -> IosMint
                    isRunning || isDriveConnected -> IosBlue
                    else -> TextSecondary.copy(alpha = 0.7f)
                },
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = headlineText,
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}
