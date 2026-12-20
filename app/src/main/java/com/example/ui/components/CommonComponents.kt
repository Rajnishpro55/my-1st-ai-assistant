package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatMessage
import com.example.data.ScriptMode
import com.example.data.VoicePhase
import com.example.ui.theme.HindiFontFamily
import com.example.ui.theme.LocalPyaariColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SampleAiNoticeBanner(
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.secondaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 14.dp, end = if (onDismiss != null) 2.dp else 14.dp, top = 10.dp, bottom = 10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.sample_ai_notice_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSecondaryContainer
                )
                Text(
                    text = stringResource(R.string.sample_ai_notice_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSecondaryContainer.copy(alpha = 0.88f)
                )
            }
            if (onDismiss != null) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_notice_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_dismiss),
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SampleTagBadge(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.secondaryContainer.copy(alpha = 0.85f),
        modifier = modifier
    ) {
        Text(
            text = stringResource(R.string.sample_badge),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PrimaryVoiceButton(
    phase: VoicePhase,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val extended = LocalPyaariColors.current

    val isActive = phase == VoicePhase.LISTENING || phase == VoicePhase.SPEAKING
    val containerBrush = when (phase) {
        VoicePhase.LISTENING -> Brush.linearGradient(listOf(colors.primary, Color(0xFFFF5E8E)))
        VoicePhase.SPEAKING -> Brush.linearGradient(listOf(extended.orbGlow, colors.primary))
        VoicePhase.THINKING -> Brush.linearGradient(listOf(colors.tertiary, colors.primary))
        VoicePhase.IDLE -> Brush.linearGradient(listOf(colors.primary, extended.orbGlow))
    }

    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 10.dp,
        modifier = modifier
            .size(72.dp)
            .testTag("primary_mic_button")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(containerBrush)
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.Stop else Icons.Rounded.Mic,
                contentDescription = stringResource(
                    if (isActive) R.string.cd_stop_button else R.string.cd_mic_button
                ),
                tint = colors.onPrimary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    scriptMode: ScriptMode,
    isSpeaking: Boolean,
    onReplayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val extended = LocalPyaariColors.current
    val timeText = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(message.timestampMs))

    Row(
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start,
        modifier = modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 22.dp,
                topEnd = 22.dp,
                bottomStart = if (message.isUser) 22.dp else 6.dp,
                bottomEnd = if (message.isUser) 6.dp else 22.dp
            ),
            color = if (message.isUser) {
                colors.primaryContainer
            } else {
                colors.surfaceContainerHigh.copy(alpha = 0.94f)
            },
            border = if (message.isUser) {
                null
            } else {
                BorderStroke(
                    width = 1.dp,
                    color = if (isSpeaking) extended.orbGlow.copy(alpha = 0.7f) else extended.cardBorder
                )
            },
            modifier = Modifier.widthIn(max = 316.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                if (message.isUser) {
                    Text(
                        text = message.hinglish,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onPrimaryContainer
                    )
                } else {
                    when (scriptMode) {
                        ScriptMode.HINGLISH -> {
                            Text(
                                text = message.hinglish,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.onSurface
                            )
                        }
                        ScriptMode.DEVANAGARI -> {
                            Text(
                                text = message.devanagari,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = HindiFontFamily,
                                    lineHeight = 25.sp
                                ),
                                color = colors.onSurface
                            )
                        }
                        ScriptMode.BOTH -> {
                            Text(
                                text = message.hinglish,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = message.devanagari,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = HindiFontFamily,
                                    lineHeight = 22.sp
                                ),
                                color = colors.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (message.isSample) {
                                SampleTagBadge()
                            }
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }

                        Surface(
                            onClick = onReplayClick,
                            shape = RoundedCornerShape(50),
                            color = if (isSpeaking) colors.secondaryContainer else colors.surfaceContainerHighest,
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .testTag("replay_msg_${message.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSpeaking) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = stringResource(R.string.cd_replay_message),
                                    tint = if (isSpeaking) colors.onSecondaryContainer else colors.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.action_replay),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSpeaking) colors.onSecondaryContainer else colors.onSurface
                                )
                            }
                        }
                    }
                }

                if (message.isUser) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onPrimaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }
    }
}
