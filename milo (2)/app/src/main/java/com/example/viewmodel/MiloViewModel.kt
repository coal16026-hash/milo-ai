package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.network.GeminiRepository
import com.example.ui.theme.AppTheme
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class MiloViewModel(application: Application) : AndroidViewModel(application) {
    private val db = MiloDatabase.getDatabase(application)
    private val repository = MiloRepository(db.miloDao())
    val preferencesManager = PreferencesManager(application)
    private val geminiRepo = GeminiRepository()

    val allChats: StateFlow<List<ChatEntity>> = repository.allChats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userStats: StateFlow<UserStatsEntity?> = repository.userStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val messagesThisMonth: StateFlow<Int> = repository.getMessagesThisMonthCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val selectedTheme: StateFlow<AppTheme> = preferencesManager.selectedTheme
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppTheme.MIDNIGHT)

    val hasCompletedOnboarding: StateFlow<Boolean> = preferencesManager.hasCompletedOnboarding
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val followUpEnabled: StateFlow<Boolean> = preferencesManager.followUpEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val temperature: StateFlow<Float> = preferencesManager.temperature
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.7f)

    val tone: StateFlow<String> = preferencesManager.tone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "Balanced")

    val systemInstructions: StateFlow<String> = preferencesManager.systemInstructions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val memoryBank: StateFlow<String> = preferencesManager.memoryBank
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val notificationsEnabled: StateFlow<Boolean> = preferencesManager.notificationsEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private val _currentChatId = MutableStateFlow<String?>(null)
    val currentChatId: StateFlow<String?> = _currentChatId

    private val _messages = MutableStateFlow<List<MessageEntity>>(emptyList())
    val messages: StateFlow<List<MessageEntity>> = _messages

    private val _followUpSuggestions = MutableStateFlow<List<String>>(emptyList())
    val followUpSuggestions: StateFlow<List<String>> = _followUpSuggestions

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating

    private val _isVoiceCallActive = MutableStateFlow(false)
    val isVoiceCallActive: StateFlow<Boolean> = _isVoiceCallActive

    init {
        // Create initial chat if none exists
        viewModelScope.launch {
            // Observe chats and select first if none selected
        }
    }

    fun selectChat(chatId: String) {
        _currentChatId.value = chatId
        viewModelScope.launch {
            repository.getMessagesForChat(chatId).collect { msgs ->
                _messages.value = msgs
            }
        }
    }

    fun createNewChat(): String {
        val newId = UUID.randomUUID().toString()
        val chat = ChatEntity(id = newId, title = "New chat")
        viewModelScope.launch {
            repository.insertChat(chat)
            repository.incrementTotalConversations()
            selectChat(newId)
        }
        return newId
    }

    fun sendMessage(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            var chatId = _currentChatId.value
            if (chatId == null) {
                chatId = createNewChat()
            }

            val userMsg = MessageEntity(chatId = chatId, sender = "user", text = text)
            repository.insertMessage(userMsg)
            repository.recordMessageSent()

            // Update local messages list immediately
            _messages.value = _messages.value + userMsg

            _isGenerating.value = true
            _followUpSuggestions.value = emptyList()

            // Combine system instruction + memory bank
            val sysInst = buildString {
                val base = systemInstructions.value
                if (base.isNotBlank()) append("$base\n")
                val mem = memoryBank.value
                if (mem.isNotBlank()) append("User Memory Bank: $mem\n")
                val t = tone.value
                append("Tone: $t")
            }

            val aiResponseText = geminiRepo.sendMessage(text, systemPrompt = sysInst, temperature = temperature.value)
            val aiMsg = MessageEntity(chatId = chatId, sender = "ai", text = aiResponseText)
            repository.insertMessage(aiMsg)
            _messages.value = _messages.value + aiMsg
            _isGenerating.value = false

            // Check auto-titling
            checkAutoTitling(chatId, text)

            // Generate follow ups if enabled
            if (followUpEnabled.value) {
                val suggestions = geminiRepo.generateFollowUps("User: $text\nAI: $aiResponseText")
                _followUpSuggestions.value = suggestions
            }
        }
    }

    private suspend fun checkAutoTitling(chatId: String, firstMessage: String) {
        val chat = repository.getChatById(chatId)
        if (chat != null && !chat.hasBeenTitled && chat.title == "New chat") {
            val newTitle = geminiRepo.generateTitle(firstMessage)
            repository.updateChat(chat.copy(title = newTitle, hasBeenTitled = true))
        }
    }

    fun deleteChat(chatId: String) {
        viewModelScope.launch {
            repository.deleteChat(chatId)
            if (_currentChatId.value == chatId) {
                _currentChatId.value = null
                _messages.value = emptyList()
            }
        }
    }

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch { preferencesManager.setTheme(theme) }
    }

    fun setCompletedOnboarding(completed: Boolean) {
        viewModelScope.launch { preferencesManager.setCompletedOnboarding(completed) }
    }

    fun setFollowUpEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setFollowUpEnabled(enabled) }
    }

    fun setTemperature(temp: Float) {
        viewModelScope.launch { preferencesManager.setTemperature(temp) }
    }

    fun setTone(tone: String) {
        viewModelScope.launch { preferencesManager.setTone(tone) }
    }

    fun setSystemInstructions(instructions: String) {
        viewModelScope.launch { preferencesManager.setSystemInstructions(instructions) }
    }

    fun setMemoryBank(memory: String) {
        viewModelScope.launch { preferencesManager.setMemoryBank(memory) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setNotificationsEnabled(enabled) }
    }

    fun setVoiceCallActive(active: Boolean) {
        _isVoiceCallActive.value = active
    }
}
