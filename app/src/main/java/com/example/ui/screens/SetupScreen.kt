package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AssistantUiState
import com.example.ui.theme.LocalPyaariColors

@Composable
fun SetupScreen(
    uiState: AssistantUiState,
    onRequestMicPermission: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onToggleUseCustomApiKey: (Boolean) -> Unit,
    onSaveCustomApiKey: (String) -> Unit,
    onClearCustomApiKey: () -> Unit,
    onTestApiKey: (String) -> Unit,
    onCompleteSetup: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler {
        if (uiState.settings.hasCompletedSetup) onBack() else onCompleteSetup()
    }

    val colors = MaterialTheme.colorScheme
    val extended = LocalPyaariColors.current
    val settings = uiState.settings

    var apiKeyDraft by rememberSaveable(settings.customApiKey) {
        mutableStateOf(settings.customApiKey)
    }
    var showApiKey by rememberSaveable { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        if (extended.isDark) {
            Image(
                painter = painterResource(id = R.drawable.img_evening_backdrop_1797793510197),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.35f)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.background.copy(alpha = 0.55f),
                                colors.background.copy(alpha = 0.90f),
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
                .widthIn(max = 620.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Welcome Hero Header
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(92.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                extended.orbGlow.copy(alpha = 0.45f),
                                colors.primaryContainer
                            )
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_pyaari_avatar_1797793509520),
                    contentDescription = stringResource(R.string.cd_avatar),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.setup_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = colors.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.setup_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Section 1: Permissions & Phone Control Enable Checklist
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh.copy(alpha = 0.95f),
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
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.setup_permissions_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }

                    SetupChecklistRow(
                        icon = Icons.Rounded.Mic,
                        title = stringResource(R.string.setup_mic_title),
                        subtitle = stringResource(R.string.setup_mic_subtitle),
                        isReady = uiState.hasMicPermission,
                        readyLabel = "Enabled",
                        actionLabel = "Enable",
                        onAction = onRequestMicPermission,
                        testTag = "setup_enable_mic_button"
                    )

                    SetupChecklistRow(
                        icon = Icons.Rounded.FlashlightOn,
                        title = stringResource(R.string.setup_torch_title),
                        subtitle = if (uiState.isFlashAvailable) {
                            stringResource(R.string.setup_torch_ready)
                        } else {
                            stringResource(R.string.setup_torch_unavailable)
                        },
                        isReady = uiState.isFlashAvailable,
                        readyLabel = "Ready",
                        actionLabel = null,
                        onAction = null,
                        testTag = "setup_torch_status"
                    )

                    SetupChecklistRow(
                        icon = Icons.Rounded.Alarm,
                        title = stringResource(R.string.setup_apps_title),
                        subtitle = stringResource(R.string.setup_apps_subtitle),
                        isReady = true,
                        readyLabel = "Ready",
                        actionLabel = null,
                        onAction = null,
                        testTag = "setup_apps_status"
                    )

                    SetupChecklistRow(
                        icon = Icons.Rounded.RecordVoiceOver,
                        title = stringResource(R.string.setup_tts_title),
                        subtitle = if (uiState.isHindiTtsAvailable) {
                            stringResource(R.string.setup_tts_ready)
                        } else {
                            stringResource(R.string.setup_tts_subtitle)
                        },
                        isReady = uiState.isHindiTtsAvailable,
                        readyLabel = "Ready",
                        actionLabel = "Check",
                        onAction = onOpenTtsSettings,
                        testTag = "setup_check_tts_button"
                    )
                }
            }

            // Section 2: AI Connection & Optional Custom Gemini API Key
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = colors.surfaceContainerHigh.copy(alpha = 0.95f),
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
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.setup_ai_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.onSurface
                        )
                    }

                    // Option A: Built-in Firebase AI Logic
                    Surface(
                        onClick = { onToggleUseCustomApiKey(false) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (!settings.useCustomApiKey) {
                            colors.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            colors.surfaceContainer
                        },
                        border = BorderStroke(
                            width = if (!settings.useCustomApiKey) 1.5.dp else 1.dp,
                            color = if (!settings.useCustomApiKey) colors.primary else extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_mode_firebase")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            RadioButton(
                                selected = !settings.useCustomApiKey,
                                onClick = { onToggleUseCustomApiKey(false) }
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CloudDone,
                                        contentDescription = null,
                                        tint = extended.onlineDot,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.setup_firebase_mode_title),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.onSurface
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.setup_firebase_mode_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Option B: Optional Custom Gemini API Key
                    Surface(
                        onClick = { onToggleUseCustomApiKey(true) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (settings.useCustomApiKey) {
                            colors.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            colors.surfaceContainer
                        },
                        border = BorderStroke(
                            width = if (settings.useCustomApiKey) 1.5.dp else 1.dp,
                            color = if (settings.useCustomApiKey) colors.primary else extended.cardBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("setup_mode_custom_api")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            RadioButton(
                                selected = settings.useCustomApiKey,
                                onClick = { onToggleUseCustomApiKey(true) }
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.setup_custom_api_title),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.setup_custom_api_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Expandable API key editor
                    AnimatedVisibility(visible = settings.useCustomApiKey) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = apiKeyDraft,
                                onValueChange = { apiKeyDraft = it },
                                label = { Text(stringResource(R.string.api_key_label)) },
                                placeholder = { Text(stringResource(R.string.api_key_hint)) },
                                singleLine = true,
                                visualTransformation = if (showApiKey) {
                                    VisualTransformation.None
                                } else {
                                    PasswordVisualTransformation()
                                },
                                trailingIcon = {
                                    IconButton(
                                        onClick = { showApiKey = !showApiKey },
                                        modifier = Modifier.testTag("setup_toggle_api_visibility")
                                    ) {
                                        Icon(
                                            imageVector = if (showApiKey) {
                                                Icons.Rounded.VisibilityOff
                                            } else {
                                                Icons.Rounded.Visibility
                                            },
                                            contentDescription = if (showApiKey) "Hide API key" else "Show API key"
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.primary,
                                    unfocusedBorderColor = extended.cardBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_api_key_input")
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Button(
                                    onClick = {
                                        onSaveCustomApiKey(apiKeyDraft)
                                        onTestApiKey(apiKeyDraft)
                                    },
                                    enabled = !uiState.isTestingApiKey && apiKeyDraft.isNotBlank(),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("setup_save_test_api_button")
                                ) {
                                    if (uiState.isTestingApiKey) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = colors.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Check ho raha…")
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Verified,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Save & Test")
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        apiKeyDraft = ""
                                        onClearCustomApiKey()
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, extended.cardBorder),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("setup_clear_api_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Clear API key",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (uiState.apiKeyTestMessage != null) {
                                val ok = uiState.apiKeyTestSuccess == true
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (ok) {
                                        colors.secondaryContainer.copy(alpha = 0.85f)
                                    } else {
                                        colors.errorContainer.copy(alpha = 0.85f)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = uiState.apiKeyTestMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (ok) colors.onSecondaryContainer else colors.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }

                            Text(
                                text = stringResource(R.string.api_key_privacy_note),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Primary Start CTA
            Button(
                onClick = {
                    if (settings.useCustomApiKey && apiKeyDraft.isNotBlank()) {
                        onSaveCustomApiKey(apiKeyDraft)
                    }
                    onCompleteSetup()
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("setup_start_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.setup_start_button),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            TextButton(
                onClick = onCompleteSetup,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("setup_skip_button")
            ) {
                Text(
                    text = stringResource(R.string.setup_skip_button),
                    color = colors.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SetupChecklistRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isReady: Boolean,
    readyLabel: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    testTag: String
) {
    val colors = MaterialTheme.colorScheme
    val extended = LocalPyaariColors.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceContainer.copy(alpha = 0.9f),
        border = BorderStroke(
            width = 1.dp,
            color = if (isReady) extended.onlineDot.copy(alpha = 0.35f) else extended.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        if (isReady) extended.onlineDot.copy(alpha = 0.16f)
                        else colors.primaryContainer.copy(alpha = 0.7f)
                    )
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isReady) extended.onlineDot else colors.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            if (isReady) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = readyLabel,
                        tint = extended.onlineDot,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = readyLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = extended.onlineDot
                    )
                }
            } else if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(testTag)
                ) {
                    Text(
                        text = actionLabel,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
