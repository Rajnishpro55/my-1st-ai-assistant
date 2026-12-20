package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.VoicePhase
import com.example.ui.theme.LocalPyaariColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VoiceOrb(
    phase: VoicePhase,
    micLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 232.dp
) {
    val colors = MaterialTheme.colorScheme
    val extended = LocalPyaariColors.current

    val infiniteTransition = rememberInfiniteTransition(label = "voice_orb_anim")
    val breath by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.SPEAKING -> 680
                    VoicePhase.LISTENING -> 900
                    VoicePhase.THINKING -> 1100
                    VoicePhase.IDLE -> 2800
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    val rippleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    VoicePhase.SPEAKING -> 1500
                    VoicePhase.LISTENING -> 1400
                    VoicePhase.THINKING -> 2200
                    VoicePhase.IDLE -> 3600
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple"
    )

    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == VoicePhase.THINKING) 4000 else 16000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit"
    )

    val smoothedMic by animateFloatAsState(
        targetValue = micLevel.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "mic_smooth"
    )

    val coreScale = when (phase) {
        VoicePhase.IDLE -> 0.98f + breath * 0.04f
        VoicePhase.LISTENING -> 1.00f + breath * 0.05f + smoothedMic * 0.10f
        VoicePhase.THINKING -> 0.96f + breath * 0.05f
        VoicePhase.SPEAKING -> 1.00f + breath * 0.09f
    }

    val corePrimary = when (phase) {
        VoicePhase.SPEAKING -> extended.orbGlow
        VoicePhase.LISTENING -> colors.primary
        VoicePhase.THINKING -> colors.tertiary
        VoicePhase.IDLE -> extended.orbCore
    }

    val avatarSize = size * 0.60f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .testTag("voice_orb_button")
            .clickable(onClick = onClick)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = this.size.minDimension / 2f

            // Ambient radial halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        corePrimary.copy(alpha = 0.36f + breath * 0.14f),
                        extended.orbGlow.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius
                ),
                radius = maxRadius,
                center = center
            )

            // Concentric soundwave ripples
            val rippleCount = if (phase == VoicePhase.IDLE) 2 else 3
            for (i in 0 until rippleCount) {
                val progress = (rippleProgress + i.toFloat() / rippleCount) % 1f
                val radius = maxRadius * (0.56f + progress * (0.40f + smoothedMic * 0.08f))
                val alpha = (1f - progress) * when (phase) {
                    VoicePhase.SPEAKING -> 0.55f
                    VoicePhase.LISTENING -> 0.52f
                    VoicePhase.THINKING -> 0.34f
                    VoicePhase.IDLE -> 0.22f
                }
                drawCircle(
                    color = if (i % 2 == 0) corePrimary.copy(alpha = alpha)
                    else extended.orbGlow.copy(alpha = alpha * 0.85f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = if (phase == VoicePhase.IDLE) 1.5.dp.toPx() else 2.5.dp.toPx())
                )
            }

            // Delicate orbiting silk ring and sparkles
            rotate(degrees = orbitAngle, pivot = center) {
                val orbitRadius = maxRadius * 0.72f
                drawCircle(
                    color = colors.onSurface.copy(alpha = 0.10f),
                    radius = orbitRadius,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                val dotCount = 5
                for (i in 0 until dotCount) {
                    val theta = (2.0 * PI * i / dotCount)
                    val x = center.x + (orbitRadius * cos(theta)).toFloat()
                    val y = center.y + (orbitRadius * sin(theta)).toFloat()
                    drawCircle(
                        color = if (i % 2 == 0) extended.orbGlow.copy(alpha = 0.85f)
                        else corePrimary.copy(alpha = 0.85f),
                        radius = if (phase == VoicePhase.IDLE) 2.5.dp.toPx() else 3.5.dp.toPx(),
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Luminous glowing companion avatar core
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(avatarSize)
                .scale(coreScale)
                .clip(CircleShape)
                .border(
                    width = if (phase == VoicePhase.IDLE) 1.5.dp else 2.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            corePrimary.copy(alpha = 0.85f),
                            extended.orbGlow.copy(alpha = 0.75f)
                        )
                    ),
                    shape = CircleShape
                )
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_pyaari_avatar_1797793509520),
                contentDescription = stringResource(R.string.cd_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (extended.isDark) 0.96f else 0.92f)
            )
        }
    }
}
