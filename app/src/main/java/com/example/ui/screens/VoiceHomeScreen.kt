package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AssistantUiState
import com.example.data.ChatMessage
import com.example.data.GirlVoicePersona
import com.example.data.SampleHindiAiRepository
import com.example.data.ScriptMode
import com.example.data.VoicePhase
import com.example.ui.components.PrimaryVoiceButton
import com.example.ui.components.SampleAiNoticeBanner
import com.example.ui.components.SampleTagBadge
import com.example.ui.components.VoiceOrb
import com.example.ui.theme.HindiFontFamily
import com.example.ui.theme.LocalPyaariColors

@Composable
fun VoiceHomeScreen(
    uiState: AssistantUiState,
    onMicClick: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onSendMessage: (String) -> Unit,
    onReplayMessage: (ChatMessage) -> Unit,
    onSelectVoicePersona: (GirlVoicePersona) -> Unit,
    onOpenMoodSettings: () -> Unit,
    onToggleTorch: () -> Unit,
    onVolumeUp: () -> Unit,
    onVolumeDown: () -> Unit,
    onOpenApp: (String) -> Unit,
    onOpenAlarm: () -> Unit,
    onOpenWifi: () -> Unit,
    onAskBattery: () -> Unit,
    onOpenSetup: () -> Unit,
    onDismissNotice: () -> Unit,
    onClearStatusNotice: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val extended = LocalPyaariColors.current
    var draftText by rememberSaveable { mutableStateOf("") }
    val scrollState = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        // Atmospheric evening backdrop
        if (extended.isDark) {
            Image(
                painter = painterResource(id = R.drawable.img_evening_backdrop_1797793510197),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.55f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.background.copy(alpha = 0.25f),
                                colors.background.copy(alpha = 0.72f),
                                colors.background
                            )
                        )
                    )
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFE5EC),
                                colors.background,
                                colors.background
                            )
                        )
                    )
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top Companion Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                            color = colors.onBackground
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(extended.onlineDot)
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                }

                // Mood selector pill
                Surface(
                    onClick = onOpenMoodSettings,
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, extended.cardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("mood_header_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${uiState.settings.mood.labelHinglish} Mood",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.onSurface
                        )
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Change mood and voice",
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Notice banner only if running in offline sample mode
            AnimatedVisibility(visible = !uiState.isAiLive && !uiState.noticeDismissed) {
                Column {
                    Spacer(Modifier.height(14.dp))
                    SampleAiNoticeBanner(onDismiss = onDismissNotice)
                }
            }

            Spacer(Modifier.height(18.dp))

            // Hero Breathing Voice Orb
            VoiceOrb(
                phase = uiState.voicePhase,
                micLevel = uiState.micLevel,
                onClick = onMicClick,
                size = 224.dp
            )

            Spacer(Modifier.height(8.dp))

            // Live Phase Status Line
            val statusText = when {
                uiState.voicePhase == VoicePhase.LISTENING && uiState.partialTranscript.isNotBlank() ->
                    "“${uiState.partialTranscript}”"
                uiState.voicePhase == VoicePhase.LISTENING -> stringResource(R.string.status_listening)
                uiState.isGeneratingVoice -> stringResource(R.string.status_generating_voice)
                uiState.voicePhase == VoicePhase.THINKING -> stringResource(R.string.status_thinking)
                uiState.voicePhase == VoicePhase.SPEAKING -> stringResource(R.string.status_speaking)
                else -> stringResource(R.string.status_idle)
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = when (uiState.voicePhase) {
                    VoicePhase.LISTENING -> colors.primary
                    VoicePhase.SPEAKING -> extended.orbGlow
                    VoicePhase.THINKING -> colors.tertiary
                    VoicePhase.IDLE -> colors.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(14.dp))

            // Status / Error / Permission Notice Pill
            AnimatedVisibility(
                visible = uiState.statusNotice != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val notice = uiState.statusNotice.orEmpty()
                val isMicNotice = notice.contains("mic", ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.errorContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (isMicNotice) Icons.Rounded.MicOff else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        if (isMicNotice && !uiState.hasMicPermission) {
                            TextButton(
                                onClick = onRequestMicPermission,
                                modifier = Modifier.testTag("grant_mic_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.action_grant_mic),
                                    color = colors.onErrorContainer
                                )
                            }
                        } else if (
                            notice.contains("api key", ignoreCase = true) ||
                            notice.contains("app check", ignoreCase = true) ||
                            notice.contains("firebase", ignoreCase = true)
                        ) {
                            TextButton(
                                onClick = onOpenSetup,
                                modifier = Modifier.testTag("open_api_setup_from_notice")
                            ) {
                                Text(
                                    text = "API Key",
                                    color = colors.onErrorContainer
                                )
                            }
                        } else {
                            TextButton(onClick = onClearStatusNotice) {
                                Text(
                                    text = "OK",
                                    color = colors.onErrorContainer
                                )
                            }
                        }
                    }
                }
            }

            // Latest Lovely Hindi Reply Card
            val latestReply = uiState.latestAssistantMessage
            if (latestReply != null) {
                val isSpeakingThis = uiState.voicePhase == VoicePhase.SPEAKING &&
                    (uiState.speakingMessageId == null || uiState.speakingMessageId == latestReply.id)

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surfaceContainerHigh.copy(alpha = 0.90f),
                    border = BorderStroke(
                        width = if (isSpeakingThis) 1.5.dp else 1.dp,
                        color = if (isSpeakingThis) extended.orbGlow.copy(alpha = 0.72f) else extended.cardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("latest_reply_card")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = extended.orbGlow,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${uiState.settings.voicePersona.displayName} • ${latestReply.mood.labelHindi}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = HindiFontFamily),
                                color = colors.primary
                            )
                            if (latestReply.isSample) {
                                SampleTagBadge()
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        when (uiState.settings.scriptMode) {
                            ScriptMode.HINGLISH -> {
                                Text(
                                    text = latestReply.hinglish,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                            ScriptMode.DEVANAGARI -> {
                                Text(
                                    text = latestReply.devanagari,
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = HindiFontFamily,
                                        lineHeight = 28.sp
                                    ),
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                            ScriptMode.BOTH -> {
                                Text(
                                    text = latestReply.hinglish,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = latestReply.devanagari,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = HindiFontFamily,
                                        lineHeight = 22.sp
                                    ),
                                    color = colors.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Button(
                            onClick = { onReplayMessage(latestReply) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSpeakingThis) colors.secondaryContainer else colors.primaryContainer,
                                contentColor = if (isSpeakingThis) colors.onSecondaryContainer else colors.onPrimaryContainer
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("replay_latest_button")
                        ) {
                            Icon(
                                imageVector = if (isSpeakingThis) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSpeakingThis) "Sun rahe ho…" else "Awaaz mein suno",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Primary Glowing Mic CTA
            PrimaryVoiceButton(
                phase = uiState.voicePhase,
                onClick = onMicClick
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = when (uiState.voicePhase) {
                    VoicePhase.LISTENING -> "Tap to stop listening"
                    VoicePhase.SPEAKING -> "Tap to stop voice"
                    VoicePhase.THINKING -> "Ek pal Sir…"
                    VoicePhase.IDLE -> "Tap & bolo Hindi mein"
                },
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant
            )

            Spacer(Modifier.height(18.dp))

            // Quick Girl Voice Persona Switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = stringResource(R.string.voice_switcher_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(GirlVoicePersona.entries) { persona ->
                    val selected = uiState.settings.voicePersona == persona
                    Surface(
                        onClick = { onSelectVoicePersona(persona) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) colors.primaryContainer else colors.surfaceContainer.copy(alpha = 0.85f),
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) colors.primary else extended.cardBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("voice_persona_${persona.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = persona.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) colors.onPrimaryContainer else colors.onSurface
                            )
                            Text(
                                text = "${persona.geminiVoiceName} • ${persona.styleLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.82f)
                                else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Safe Phone Control Quick Actions Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = stringResource(R.string.phone_controls_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            val quickControls = listOf(
                QuickControlItem(
                    label = if (uiState.isTorchOn) "Torch ON" else "Torch",
                    icon = if (uiState.isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    isActive = uiState.isTorchOn,
                    tag = "control_torch",
                    onClick = onToggleTorch
                ),
                QuickControlItem(
                    label = "Vol +",
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    isActive = false,
                    tag = "control_vol_up",
                    onClick = onVolumeUp
                ),
                QuickControlItem(
                    label = "Vol -",
                    icon = Icons.AutoMirrored.Rounded.VolumeDown,
                    isActive = false,
                    tag = "control_vol_down",
                    onClick = onVolumeDown
                ),
                QuickControlItem(
                    label = "YouTube",
                    icon = Icons.Rounded.PlayCircle,
                    isActive = false,
                    tag = "control_youtube",
                    onClick = { onOpenApp("youtube") }
                ),
                QuickControlItem(
                    label = "Camera",
                    icon = Icons.Rounded.CameraAlt,
                    isActive = false,
                    tag = "control_camera",
                    onClick = { onOpenApp("camera") }
                ),
                QuickControlItem(
                    label = "Alarm",
                    icon = Icons.Rounded.Alarm,
                    isActive = false,
                    tag = "control_alarm",
                    onClick = onOpenAlarm
                ),
                QuickControlItem(
                    label = "Wi-Fi",
                    icon = Icons.Rounded.Wifi,
                    isActive = false,
                    tag = "control_wifi",
                    onClick = onOpenWifi
                ),
                QuickControlItem(
                    label = if (uiState.batteryPercent >= 0) "${uiState.batteryPercent}%" else "Battery",
                    icon = Icons.Rounded.BatteryStd,
                    isActive = uiState.isCharging,
                    tag = "control_battery",
                    onClick = onAskBattery
                )
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(quickControls, key = { it.tag }) { item ->
                    Surface(
                        onClick = item.onClick,
                        shape = RoundedCornerShape(16.dp),
                        color = if (item.isActive) colors.primaryContainer else colors.surfaceContainer.copy(alpha = 0.88f),
                        border = BorderStroke(
                            width = if (item.isActive) 1.5.dp else 1.dp,
                            color = if (item.isActive) extended.orbGlow else extended.cardBorder
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag(item.tag)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = if (item.isActive) colors.primary else colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (item.isActive) colors.onPrimaryContainer else colors.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Quick Lovely Prompts Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start
            ) {
                Text(
                    text = stringResource(R.string.quick_prompts_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(SampleHindiAiRepository.defaultQuickPrompts) { prompt ->
                    AssistChip(
                        onClick = { onSendMessage(prompt.spokenText) },
                        label = {
                            Text(
                                text = prompt.chipLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = colors.surfaceContainer.copy(alpha = 0.85f),
                            labelColor = colors.onSurface
                        ),
                        border = BorderStroke(1.dp, extended.cardBorder),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_prompt_${prompt.chipLabel.lowercase().replace(" ", "_").replace("?", "")}")
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Inline Text Input so users can also type comfortably
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.hint_message_input),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.primary,
                        unfocusedBorderColor = extended.cardBorder,
                        focusedContainerColor = colors.surfaceContainerHigh.copy(alpha = 0.9f),
                        unfocusedContainerColor = colors.surfaceContainer.copy(alpha = 0.85f)
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (draftText.isNotBlank()) {
                                onSendMessage(draftText)
                                draftText = ""
                            }
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_message_input")
                )

                Surface(
                    onClick = {
                        if (draftText.isNotBlank()) {
                            onSendMessage(draftText)
                            draftText = ""
                        }
                    },
                    shape = CircleShape,
                    color = colors.primary,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("home_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_button),
                            tint = colors.onPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

private data class QuickControlItem(
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val isActive: Boolean,
    val tag: String,
    val onClick: () -> Unit
)
