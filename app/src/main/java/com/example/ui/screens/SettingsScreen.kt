package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssistantMood
import com.example.data.AssistantUiState
import com.example.data.GirlVoicePersona
import com.example.data.ScriptMode
import com.example.ui.theme.HindiFontFamily
import com.example.ui.theme.LocalPyaariColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: AssistantUiState,
    onNicknameChange: (String) -> Unit,
    onMoodSelect: (AssistantMood) -> Unit,
    onScriptSelect: (ScriptMode) -> Unit,
    onPitchChange: (Float) -> Unit,
    onRateChange: (Float) -> Unit,
    onAutoSpeakToggle: (Boolean) -> Unit,
    onDarkThemeToggle: (Boolean) -> Unit,
    onVoiceSelect: (String?) -> Unit,
    onVoicePersonaSelect: (GirlVoicePersona) -> Unit,
    onUseAiVoiceToggle: (Boolean) -> Unit,
    onOpenDeviceVoiceSettings: () -> Unit,
    onOpenSetup: () -> Unit,
    onPreviewVoice: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackHome)

    val colors = MaterialTheme.colorScheme
    val extended = LocalPyaariColors.current
    val settings = uiState.settings
    var voiceMenuExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onBackground
                )
                Text(
                    text = "Apni Pyaari ko apne hisaab se sajayein",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }

            // Personalization Card: Nickname
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_name_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = settings.nickname,
                        onValueChange = onNicknameChange,
                        placeholder = { Text(stringResource(R.string.settings_name_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nickname_input")
                    )
                }
            }

            // Mood Selector
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(R.string.settings_mood_label),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onBackground
                )
                AssistantMood.entries.chunked(2).forEach { pair ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pair.forEach { mood ->
                            val selected = settings.mood == mood
                            val icon = when (mood) {
                                AssistantMood.LOVELY -> Icons.Rounded.Favorite
                                AssistantMood.CARING -> Icons.Rounded.Spa
                                AssistantMood.PLAYFUL -> Icons.Rounded.SentimentVerySatisfied
                                AssistantMood.CALM -> Icons.Rounded.SelfImprovement
                            }
                            Surface(
                                onClick = { onMoodSelect(mood) },
                                shape = RoundedCornerShape(20.dp),
                                color = if (selected) colors.primaryContainer else colors.surfaceContainer,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) colors.primary else extended.cardBorder
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mood_card_${mood.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) colors.primary else colors.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = mood.labelHinglish,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (selected) colors.onPrimaryContainer else colors.onSurface
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = mood.labelHindi,
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = HindiFontFamily),
                                        color = if (selected) colors.primary else colors.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = mood.tagline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.85f)
                                        else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Script display selector
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = stringResource(R.string.settings_script_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScriptMode.entries.forEach { mode ->
                            val selected = settings.scriptMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onScriptSelect(mode) },
                                label = {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = if (mode == ScriptMode.DEVANAGARI) HindiFontFamily
                                            else MaterialTheme.typography.labelLarge.fontFamily
                                        )
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primaryContainer,
                                    selectedLabelColor = colors.onPrimaryContainer
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("script_chip_${mode.id}")
                            )
                        }
                    }
                }
            }

            // Sweet Voice Tuning Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RecordVoiceOver,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_voice_section),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }

                    // Live AI Neural Girl Voice Switch
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stringResource(R.string.settings_ai_voice_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = stringResource(R.string.settings_ai_voice_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.useAiVoice,
                            onCheckedChange = onUseAiVoiceToggle,
                            modifier = Modifier.testTag("use_ai_voice_switch")
                        )
                    }

                    // 4 Girl Voice Profiles
                    Text(
                        text = stringResource(R.string.settings_girl_voice_label),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    GirlVoicePersona.entries.chunked(2).forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            pair.forEach { persona ->
                                val selected = settings.voicePersona == persona
                                Surface(
                                    onClick = { onVoicePersonaSelect(persona) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) colors.primaryContainer else colors.surfaceContainer,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) colors.primary else extended.cardBorder
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 52.dp)
                                        .testTag("settings_voice_persona_${persona.id}")
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                        Text(
                                            text = "${persona.displayName} (${persona.hindiName})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = HindiFontFamily),
                                            color = if (selected) colors.onPrimaryContainer else colors.onSurface
                                        )
                                        Text(
                                            text = "${persona.geminiVoiceName} • ${persona.styleLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (selected) colors.onPrimaryContainer.copy(alpha = 0.82f)
                                            else colors.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pitch & Rate sliders (apply to Device TTS fallback mode)
                    val slidersEnabled = !settings.useAiVoice
                    if (!slidersEnabled) {
                        Text(
                            text = stringResource(R.string.settings_sliders_ai_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                    }

                    // Pitch slider
                    Column(modifier = Modifier.alpha(if (slidersEnabled) 1f else 0.5f)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.settings_pitch_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = String.format(Locale.US, "%.2fx", settings.pitch),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary
                            )
                        }
                        Slider(
                            value = settings.pitch,
                            onValueChange = onPitchChange,
                            enabled = slidersEnabled,
                            valueRange = 0.85f..1.35f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.primary,
                                activeTrackColor = colors.primary
                            ),
                            modifier = Modifier.testTag("pitch_slider")
                        )
                    }

                    // Rate slider
                    Column(modifier = Modifier.alpha(if (slidersEnabled) 1f else 0.5f)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.settings_rate_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface
                            )
                            Text(
                                text = String.format(Locale.US, "%.2fx", settings.speechRate),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.primary
                            )
                        }
                        Slider(
                            value = settings.speechRate,
                            onValueChange = onRateChange,
                            enabled = slidersEnabled,
                            valueRange = 0.75f..1.25f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.primary,
                                activeTrackColor = colors.primary
                            ),
                            modifier = Modifier.testTag("rate_slider")
                        )
                    }

                    // Installed Hindi voice picker
                    if (uiState.availableVoices.isNotEmpty()) {
                        Column {
                            Text(
                                text = stringResource(R.string.settings_voice_picker_label),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Box {
                                Surface(
                                    onClick = { voiceMenuExpanded = true },
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.surfaceContainer,
                                    border = BorderStroke(1.dp, extended.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        Text(
                                            text = uiState.activeVoiceLabel,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = "Choose Hindi voice",
                                            tint = colors.onSurfaceVariant
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = voiceMenuExpanded,
                                    onDismissRequest = { voiceMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.settings_voice_default)) },
                                        onClick = {
                                            voiceMenuExpanded = false
                                            onVoiceSelect(null)
                                        }
                                    )
                                    uiState.availableVoices.forEach { voice ->
                                        DropdownMenuItem(
                                            text = { Text(voice.displayLabel) },
                                            onClick = {
                                                voiceMenuExpanded = false
                                                onVoiceSelect(voice.name)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onPreviewVoice,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.action_test_voice),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenDeviceVoiceSettings,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, extended.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("install_voices_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_install_voices),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Toggles Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_auto_speak_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_auto_speak_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.autoSpeak,
                            onCheckedChange = onAutoSpeakToggle,
                            modifier = Modifier.testTag("auto_speak_switch")
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = extended.orbGlow,
                                modifier = Modifier.size(20.dp)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_dark_theme_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_dark_theme_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = settings.darkTheme,
                            onCheckedChange = onDarkThemeToggle,
                            modifier = Modifier.testTag("dark_theme_switch")
                        )
                    }
                }
            }

            // Setup, Permissions & Optional API Key Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh,
                border = BorderStroke(1.dp, extended.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_setup_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }
                    Text(
                        text = if (settings.isCustomApiActive) {
                            "Active Mode: Personal Gemini API Key"
                        } else {
                            "Active Mode: Firebase AI Logic (Connected • No Key Needed)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onOpenSetup,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, extended.cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_setup_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_setup_open_button),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Firebase AI Info Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.secondaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, colors.secondary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = if (settings.isCustomApiActive) {
                                "Custom API Key Active"
                            } else {
                                stringResource(R.string.settings_firebase_card_title)
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSecondaryContainer
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (settings.isCustomApiActive) {
                                "Aapki personal Gemini API key private storage mein saved hai aur direct HTTPS header se use ho rahi hai."
                            } else {
                                stringResource(R.string.settings_firebase_card_body)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSecondaryContainer.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}
