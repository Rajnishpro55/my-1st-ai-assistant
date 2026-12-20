package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDestination
import com.example.data.VoicePhase
import com.example.firebase.configureAppCheck
import com.example.ui.AssistantViewModel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.VoiceHomeScreen
import com.example.ui.theme.PyaariTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
        )
        setContent {
            val viewModel: AssistantViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settings.darkTheme) {
                if (uiState.settings.darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb()),
                        navigationBarStyle = SystemBarStyle.dark(Color.Transparent.toArgb())
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            Color.Transparent.toArgb(),
                            Color.Transparent.toArgb()
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            Color.Transparent.toArgb(),
                            Color.Transparent.toArgb()
                        )
                    )
                }
            }

            PyaariTheme(darkTheme = uiState.settings.darkTheme) {
                PyaariAppRoot(
                    viewModel = viewModel
                )
            }
        }
    }
}

@Composable
private fun PyaariAppRoot(
    viewModel: AssistantViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateMicPermission(granted)
        if (granted && uiState.currentDestination != AppDestination.SETUP) {
            viewModel.startListeningAfterPermission()
        }
    }

    val handleMicClick: () -> Unit = {
        when (uiState.voicePhase) {
            VoicePhase.LISTENING, VoicePhase.SPEAKING -> viewModel.toggleListening()
            VoicePhase.IDLE -> {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) {
                    viewModel.toggleListening()
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
            VoicePhase.THINKING -> Unit
        }
    }

    val requestMicPermission: () -> Unit = {
        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val openTtsSettings: () -> Unit = {
        val ttsIntent = Intent("com.android.settings.TTS_SETTINGS")
        val fallbackIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
        try {
            context.startActivity(ttsIntent)
        } catch (_: Exception) {
            try {
                context.startActivity(fallbackIntent)
            } catch (_: Exception) {
                // No TTS settings screen available on device
            }
        }
    }

    val navDestinations = listOf(
        AppDestination.VOICE,
        AppDestination.CHAT,
        AppDestination.SETTINGS
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isSetupScreen = uiState.currentDestination == AppDestination.SETUP
        val useRail = maxWidth >= 600.dp && !isSetupScreen
        val colors = MaterialTheme.colorScheme

        Scaffold(
            containerColor = colors.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && !isSetupScreen) {
                    NavigationBar(
                        containerColor = colors.surfaceContainerLow.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.currentDestination == dest
                            val meta = navMetaFor(dest)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                        contentDescription = stringResource(meta.labelRes)
                                    )
                                },
                                label = { Text(stringResource(meta.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = colors.onPrimaryContainer,
                                    selectedTextColor = colors.primary,
                                    indicatorColor = colors.primaryContainer,
                                    unselectedIconColor = colors.onSurfaceVariant,
                                    unselectedTextColor = colors.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(meta.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = colors.surfaceContainerLow,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = uiState.currentDestination == dest
                            val meta = navMetaFor(dest)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) meta.selectedIcon else meta.unselectedIcon,
                                        contentDescription = stringResource(meta.labelRes)
                                    )
                                },
                                label = { Text(stringResource(meta.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = colors.onPrimaryContainer,
                                    selectedTextColor = colors.primary,
                                    indicatorColor = colors.primaryContainer,
                                    unselectedIconColor = colors.onSurfaceVariant,
                                    unselectedTextColor = colors.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(meta.tag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = uiState.currentDestination,
                        animationSpec = tween(220),
                        label = "screen_crossfade"
                    ) { destination ->
                        when (destination) {
                            AppDestination.SETUP -> SetupScreen(
                                uiState = uiState,
                                onRequestMicPermission = requestMicPermission,
                                onOpenTtsSettings = openTtsSettings,
                                onToggleUseCustomApiKey = viewModel::toggleUseCustomApiKey,
                                onSaveCustomApiKey = viewModel::saveCustomApiKey,
                                onClearCustomApiKey = viewModel::clearCustomApiKey,
                                onTestApiKey = viewModel::testCustomApiKey,
                                onCompleteSetup = viewModel::completeSetup,
                                onBack = { viewModel.navigateTo(AppDestination.SETTINGS) }
                            )
                            AppDestination.VOICE -> VoiceHomeScreen(
                                uiState = uiState,
                                onMicClick = handleMicClick,
                                onRequestMicPermission = requestMicPermission,
                                onSendMessage = viewModel::sendUserMessage,
                                onReplayMessage = viewModel::speakMessage,
                                onSelectVoicePersona = { viewModel.selectVoicePersona(it, speakIntro = true) },
                                onOpenMoodSettings = { viewModel.navigateTo(AppDestination.SETTINGS) },
                                onToggleTorch = viewModel::toggleTorch,
                                onVolumeUp = viewModel::volumeUp,
                                onVolumeDown = viewModel::volumeDown,
                                onOpenApp = viewModel::openApp,
                                onOpenAlarm = viewModel::openAlarm,
                                onOpenWifi = { viewModel.openSettingsPanel("wifi") },
                                onAskBattery = viewModel::askBatteryStatus,
                                onOpenSetup = viewModel::openSetup,
                                onDismissNotice = viewModel::dismissSampleBanner,
                                onClearStatusNotice = viewModel::clearNotice
                            )
                            AppDestination.CHAT -> ChatScreen(
                                uiState = uiState,
                                onSendMessage = viewModel::sendUserMessage,
                                onMicClick = handleMicClick,
                                onReplayMessage = viewModel::speakMessage,
                                onClearChat = viewModel::clearConversation,
                                onBackHome = { viewModel.navigateTo(AppDestination.VOICE) }
                            )
                            AppDestination.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onNicknameChange = viewModel::updateNickname,
                                onMoodSelect = { viewModel.selectMood(it, speakPreview = true) },
                                onScriptSelect = viewModel::selectScriptMode,
                                onPitchChange = viewModel::updatePitch,
                                onRateChange = viewModel::updateSpeechRate,
                                onAutoSpeakToggle = viewModel::toggleAutoSpeak,
                                onDarkThemeToggle = viewModel::toggleDarkTheme,
                                onVoiceSelect = viewModel::selectVoice,
                                onVoicePersonaSelect = { viewModel.selectVoicePersona(it, speakIntro = true) },
                                onUseAiVoiceToggle = viewModel::toggleUseAiVoice,
                                onOpenDeviceVoiceSettings = openTtsSettings,
                                onOpenSetup = viewModel::openSetup,
                                onPreviewVoice = viewModel::previewVoice,
                                onBackHome = { viewModel.navigateTo(AppDestination.VOICE) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun navMetaFor(dest: AppDestination): NavMeta = when (dest) {
    AppDestination.VOICE, AppDestination.SETUP -> NavMeta(
        R.string.nav_voice,
        Icons.Filled.GraphicEq,
        Icons.Outlined.GraphicEq,
        "nav_voice"
    )
    AppDestination.CHAT -> NavMeta(
        R.string.nav_chat,
        Icons.AutoMirrored.Filled.Chat,
        Icons.AutoMirrored.Outlined.Chat,
        "nav_chat"
    )
    AppDestination.SETTINGS -> NavMeta(
        R.string.nav_settings,
        Icons.Filled.Tune,
        Icons.Outlined.Tune,
        "nav_settings"
    )
}

private data class NavMeta(
    val labelRes: Int,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val tag: String
)
