package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.*
import com.example.ui.theme.MiloTheme
import com.example.viewmodel.MiloViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MiloViewModel = viewModel()
            val currentTheme by viewModel.selectedTheme.collectAsStateWithLifecycle()
            val hasCompletedOnboarding by viewModel.hasCompletedOnboarding.collectAsStateWithLifecycle()

            MiloTheme(appTheme = currentTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    var currentScreen by remember { mutableStateOf("main") } // "main", "settings", "theme_picker"

                    val chats by viewModel.allChats.collectAsStateWithLifecycle()
                    val currentChatId by viewModel.currentChatId.collectAsStateWithLifecycle()
                    val messages by viewModel.messages.collectAsStateWithLifecycle()
                    val followUps by viewModel.followUpSuggestions.collectAsStateWithLifecycle()
                    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
                    val isVoiceCallActive by viewModel.isVoiceCallActive.collectAsStateWithLifecycle()
                    val userStats by viewModel.userStats.collectAsStateWithLifecycle()
                    val messagesThisMonth by viewModel.messagesThisMonth.collectAsStateWithLifecycle()
                    val followUpEnabled by viewModel.followUpEnabled.collectAsStateWithLifecycle()
                    val temperature by viewModel.temperature.collectAsStateWithLifecycle()
                    val tone by viewModel.tone.collectAsStateWithLifecycle()
                    val systemInstructions by viewModel.systemInstructions.collectAsStateWithLifecycle()
                    val memoryBank by viewModel.memoryBank.collectAsStateWithLifecycle()
                    val notificationsEnabled by viewModel.notificationsEnabled.collectAsStateWithLifecycle()

                    if (!hasCompletedOnboarding) {
                        OnboardingScreen(
                            onFinish = {
                                viewModel.setCompletedOnboarding(true)
                            }
                        )
                    } else if (isVoiceCallActive) {
                        VoiceCallScreen(
                            onEndCall = { viewModel.setVoiceCallActive(false) },
                            onSendMessage = { text ->
                                viewModel.sendMessage(text)
                                viewModel.setVoiceCallActive(false)
                            }
                        )
                    } else {
                        when (currentScreen) {
                            "settings" -> {
                                SettingsScreen(
                                    currentTheme = currentTheme,
                                    userStats = userStats,
                                    messagesThisMonth = messagesThisMonth,
                                    followUpEnabled = followUpEnabled,
                                    temperature = temperature,
                                    tone = tone,
                                    systemInstructions = systemInstructions,
                                    memoryBank = memoryBank,
                                    notificationsEnabled = notificationsEnabled,
                                    onOpenThemePicker = { currentScreen = "theme_picker" },
                                    onFollowUpChanged = { viewModel.setFollowUpEnabled(it) },
                                    onTemperatureChanged = { viewModel.setTemperature(it) },
                                    onToneChanged = { viewModel.setTone(it) },
                                    onSystemInstructionsChanged = { viewModel.setSystemInstructions(it) },
                                    onMemoryBankChanged = { viewModel.setMemoryBank(it) },
                                    onNotificationsChanged = { viewModel.setNotificationsEnabled(it) },
                                    onClearHistory = {
                                        chats.forEach { chat -> viewModel.deleteChat(chat.id) }
                                    },
                                    onBack = { currentScreen = "main" }
                                )
                            }
                            "theme_picker" -> {
                                ThemePickerScreen(
                                    currentTheme = currentTheme,
                                    onThemeSelected = { viewModel.setTheme(it) },
                                    onBack = { currentScreen = "settings" }
                                )
                            }
                            else -> {
                                MainChatScreen(
                                    chats = chats,
                                    currentChatId = currentChatId,
                                    messages = messages,
                                    followUpSuggestions = followUps,
                                    isGenerating = isGenerating,
                                    onSelectChat = { viewModel.selectChat(it) },
                                    onCreateNewChat = { viewModel.createNewChat() },
                                    onSendMessage = { viewModel.sendMessage(it) },
                                    onDeleteChat = { viewModel.deleteChat(it) },
                                    onOpenSettings = { currentScreen = "settings" },
                                    onOpenVoiceCall = { viewModel.setVoiceCallActive(true) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
