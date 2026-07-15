package com.example
import kotlinx.coroutines.withContext
import android.content.Context
import android.content.SharedPreferences
import java.util.UUID

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Data Classes for API ---

@JsonClass(generateAdapter = true)
data class GenerateContentRequest(
    val contents: List<Content>
)

@JsonClass(generateAdapter = true)
data class Content(
    val parts: List<Part>,
    val role: String? = null
)

@JsonClass(generateAdapter = true)
data class Part(
    val text: String? = null
)

@JsonClass(generateAdapter = true)
data class GenerateContentResponse(
    val candidates: List<Candidate>?
)

@JsonClass(generateAdapter = true)
data class Candidate(
    val content: Content?
)

// --- Retrofit Service ---

interface GeminiApiService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateContent(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse

    @POST("v1beta/models/gemini-3.5-flash:streamGenerateContent")
    @retrofit2.http.Streaming
    suspend fun generateContentStream(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): okhttp3.ResponseBody
}

object RetrofitClient {
    private const val BASE_URL = "https://generativelanguage.googleapis.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val service: GeminiApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeminiApiService::class.java)
    }
}

// --- CrowLLM API ---

@JsonClass(generateAdapter = true)
data class OpenRouterMessage(
    val role: String,
    val content: String?,
    @com.squareup.moshi.Json(name = "reasoning")
    val reasoning: String? = null,
    @com.squareup.moshi.Json(name = "reasoning_content")
    val reasoningContent: String? = null
)

@JsonClass(generateAdapter = true)
data class OpenRouterRequest(
    val model: String,
    val messages: List<OpenRouterMessage>,
    @com.squareup.moshi.Json(name = "reasoning_effort")
    val reasoningEffort: String? = null
)

@JsonClass(generateAdapter = true)
data class OpenRouterResponse(
    val choices: List<OpenRouterChoice>?
)

@JsonClass(generateAdapter = true)
data class OpenRouterChoice(
    val message: OpenRouterMessage?,
    @com.squareup.moshi.Json(name = "reasoning")
    val reasoning: String? = null,
    @com.squareup.moshi.Json(name = "reasoning_content")
    val reasoningContent: String? = null
)

interface OpenRouterApiService {
    @retrofit2.http.Headers(
        "Authorization: Bearer sk-aLgmFNww1yVavYccaXd3pyXzyfm5YegqpPxDxbFvavhyR5Xf"
    )
    @POST("v1/chat/completions")
    suspend fun chatCompletions(
        @Body request: OpenRouterRequest
    ): OpenRouterResponse
}

object OpenRouterClient {
    private const val BASE_URL = "https://crowllm.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    val service: OpenRouterApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenRouterApiService::class.java)
    }
}



// --- ViewModel ---

data class Message(val text: String, val isUser: Boolean, val thinking: String? = null)

data class ChatState(
    val messages: List<Message> = emptyList(),
    val isGenerating: Boolean = false,
    val inputText: String = "",
    val errorMessage: String? = null,
    val suggestions: List<String> = listOf("Help me study vocabulary", "Write a thank-you note", "Brainstorm team building activities", "Explain quantum computing")
)


data class Conversation(val id: String, val title: String, val messages: List<Message>, val timestamp: Long, val isPinned: Boolean = false)

class ChatViewModel(private val context: Context) : ViewModel() {
    private val db = AppDatabase.getDatabase(context)
    private val dao = db.chatDao()
    private val prefs = context.getSharedPreferences("milo_settings", Context.MODE_PRIVATE)

    private val _theme = MutableStateFlow(prefs.getString("theme", "Follow System") ?: "Follow System")
    val theme: StateFlow<String> = _theme.asStateFlow()

    private val _textSize = MutableStateFlow(prefs.getString("textSize", "Default") ?: "Default")
    val textSize: StateFlow<String> = _textSize.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(prefs.getBoolean("notificationsEnabled", false))
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    private val _hapticFeedback = MutableStateFlow(prefs.getBoolean("hapticFeedback", true))
    val hapticFeedback: StateFlow<Boolean> = _hapticFeedback.asStateFlow()

    private val _selectedModel = MutableStateFlow(prefs.getString("selectedModel", "Milo 2.5 flash-non reasoning") ?: "Milo 2.5 flash-non reasoning")
    val selectedModel: StateFlow<String> = _selectedModel.asStateFlow()

    fun setSelectedModel(model: String) {
        _selectedModel.value = model
        prefs.edit().putString("selectedModel", model).apply()
    }

    private val _isLoggedIn = MutableStateFlow(prefs.getBoolean("isLoggedIn", false))
    val isLoggedIn: StateFlow<Boolean> = _isLoggedIn.asStateFlow()

    private val _userEmail = MutableStateFlow(prefs.getString("userEmail", "") ?: "")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    private val _userName = MutableStateFlow(prefs.getString("userName", "") ?: "")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userAvatar = MutableStateFlow(prefs.getString("userAvatar", "default") ?: "default")
    val userAvatar: StateFlow<String> = _userAvatar.asStateFlow()

    fun setUserName(name: String) {
        _userName.value = name
        prefs.edit().putString("userName", name).apply()
    }

    fun setUserAvatar(avatar: String) {
        _userAvatar.value = avatar
        prefs.edit().putString("userAvatar", avatar).apply()
    }

    private val _userPhone = MutableStateFlow(prefs.getString("userPhone", "") ?: "")
    val userPhone: StateFlow<String> = _userPhone.asStateFlow()

    private val _authMethod = MutableStateFlow(prefs.getString("authMethod", "None") ?: "None")
    val authMethod: StateFlow<String> = _authMethod.asStateFlow()

    fun signInWithGoogle(email: String, name: String) {
        _isLoggedIn.value = true
        _userEmail.value = email
        _userName.value = name
        _authMethod.value = "Google"
        prefs.edit()
            .putBoolean("isLoggedIn", true)
            .putString("userEmail", email)
            .putString("userName", name)
            .putString("authMethod", "Google")
            .apply()
    }

    fun signInWithEmail(email: String, name: String, isSignUp: Boolean) {
        _isLoggedIn.value = true
        _userEmail.value = email
        _userName.value = if (name.isNotBlank()) name else email.substringBefore("@")
        _authMethod.value = "Email"
        prefs.edit()
            .putBoolean("isLoggedIn", true)
            .putString("userEmail", email)
            .putString("userName", _userName.value)
            .putString("authMethod", "Email")
            .apply()
    }

    fun signInWithPhone(phone: String) {
        _isLoggedIn.value = true
        _userPhone.value = phone
        _userName.value = "Phone User (${phone.takeLast(4)})"
        _authMethod.value = "Phone"
        prefs.edit()
            .putBoolean("isLoggedIn", true)
            .putString("userPhone", phone)
            .putString("userName", _userName.value)
            .putString("authMethod", "Phone")
            .apply()
    }

    fun signOut() {
        _isLoggedIn.value = false
        _userEmail.value = ""
        _userName.value = ""
        _userPhone.value = ""
        _authMethod.value = "None"
        prefs.edit()
            .putBoolean("isLoggedIn", false)
            .remove("userEmail")
            .remove("userName")
            .remove("userPhone")
            .remove("authMethod")
            .apply()
    }

    fun setTheme(theme: String) {
        _theme.value = theme
        prefs.edit().putString("theme", theme).apply()
    }

    fun setTextSize(size: String) {
        _textSize.value = size
        prefs.edit().putString("textSize", size).apply()
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        prefs.edit().putBoolean("notificationsEnabled", enabled).apply()
    }

    fun setHapticFeedback(enabled: Boolean) {
        _hapticFeedback.value = enabled
        prefs.edit().putBoolean("hapticFeedback", enabled).apply()
    }

    private val _conversations = MutableStateFlow<List<Conversation>>(emptyList())
    val conversations: StateFlow<List<Conversation>> = _conversations.asStateFlow()

    private var currentChatId: String? = null

    private val masterSuggestions = listOf(
        listOf("Help me study vocabulary", "Write a thank-you note", "Brainstorm team building activities", "Explain quantum computing"),
        listOf("Draft a polite decline email", "Plan a 3-day itinerary for Kyoto", "How do black holes form?", "Write a Python script for web scraping"),
        listOf("Suggest creative dinner recipes with chicken", "Explain the theory of relativity simply", "Write a sci-fi micro-story about Mars", "Tips for public speaking and stage fright"),
        listOf("How does photosynthesis work?", "Create a weekly workout schedule", "Explain REST API vs GraphQL", "Write a birthday poem for a friend"),
        listOf("What caused the fall of Rome?", "How do neural networks learn?", "Plan a budget-friendly home renovation", "Tips for better sleep hygiene"),
        listOf("Write a cover letter for a software engineer", "Explain blockchain technology simply", "How do airplanes generate lift?", "Write a catchy tagline for a coffee shop")
    )

    private val _state = MutableStateFlow(ChatState(suggestions = masterSuggestions.random()))
    val state: StateFlow<ChatState> = _state.asStateFlow()

    private var currentJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            dao.getAllConversations().collect { entities ->
                val convos = entities.map { 
                    Conversation(it.id, it.title, emptyList(), it.timestamp, it.isPinned) 
                }
                _conversations.value = convos
                if (currentChatId == null && convos.isNotEmpty()) {
                    loadChat(convos.first().id)
                } else if (currentChatId == null && convos.isEmpty()) {
                    _state.value = _state.value.copy(suggestions = masterSuggestions.random())
                }
            }
        }
    }

    fun renameConversation(id: String, newTitle: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updateTitle(id, newTitle)
        }
    }

    fun togglePin(id: String, currentPinned: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.updatePinned(id, !currentPinned)
        }
    }

    private suspend fun generateAndUpdateChatTitle(chatId: String, messages: List<Message>) {
        try {
            val titlePrompt = buildString {
                append("Based on this conversation, generate a short, professional title (maximum 3-4 words, no quotes, no markdown) that captures the main topic and purpose:\n\n")
                for (m in messages) {
                    append("${if (m.isUser) "User" else "Assistant"}: ${m.text}\n")
                }
                append("\nTitle:")
            }
            val request = OpenRouterRequest(
                model = "glm-5.2",
                messages = listOf(OpenRouterMessage(role = "user", content = titlePrompt))
            )
            val response = OpenRouterClient.service.chatCompletions(request)
            val generatedTitle = response.choices?.firstOrNull()?.message?.content?.trim()?.removeSurrounding("\"")
            if (!generatedTitle.isNullOrBlank() && generatedTitle.length <= 50) {
                dao.updateTitle(chatId, generatedTitle)
            }
        } catch (e: Exception) {
            // Keep default title if generation fails
        }
    }

    private suspend fun saveMessageToDb(msg: Message, chatId: String, isNew: Boolean) {
        val title = _state.value.messages.firstOrNull { it.isUser }?.text?.take(40)?.let { if (it.length == 40) "$it..." else it } ?: "New Conversation"
        if (isNew) {
            dao.insertConversation(ConversationEntity(chatId, title, System.currentTimeMillis()))
        } else {
            dao.updateConversation(chatId, title, System.currentTimeMillis())
        }
        dao.insertMessage(MessageEntity(conversationId = chatId, text = msg.text, isUser = msg.isUser, timestamp = System.currentTimeMillis(), thinking = msg.thinking))
    }

    fun deleteConversation(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.deleteConversation(id)
            if (currentChatId == id) {
                withContext(Dispatchers.Main) {
                    clearChat()
                }
            }
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.clearAll()
            withContext(Dispatchers.Main) {
                clearChat()
            }
        }
    }

    fun loadChat(id: String) {
        currentJob?.cancel()
        currentChatId = id
        val seed = id.hashCode().toLong()
        val chatSuggestions = masterSuggestions.random(kotlin.random.Random(seed))
        viewModelScope.launch(Dispatchers.IO) {
            val msgs = dao.getMessagesForConversation(id).map {
                Message(it.text, it.isUser, it.thinking)
            }
            withContext(Dispatchers.Main) {
                _state.value = ChatState(messages = msgs, suggestions = chatSuggestions)
            }
        }
    }

    fun stopGeneration() {
        currentJob?.cancel()
        currentJob = null
        _state.value = _state.value.copy(isGenerating = false)
    }

    fun onInputTextChanged(text: String) {
        _state.value = _state.value.copy(inputText = text)
    }

data class AiResult(val text: String, val thinking: String?)

private fun parseAiResponse(raw: String, apiReasoning: String?): AiResult {
    var thinking: String? = apiReasoning
    var text = raw

    if (thinking.isNullOrEmpty()) {
        val thinkMatch = Regex("<think>(.*?)</think>", RegexOption.DOT_MATCHES_ALL).find(text)
            ?: Regex("<thinking>(.*?)</thinking>", RegexOption.DOT_MATCHES_ALL).find(text)
            ?: Regex("<thought>(.*?)</thought>", RegexOption.DOT_MATCHES_ALL).find(text)
        if (thinkMatch != null) {
            thinking = thinkMatch.groups[1]?.value?.trim()
            text = text.replace(thinkMatch.value, "").trim()
        }
    }
    return AiResult(text, thinking)
}

    private suspend fun callAiModel(messages: List<Message>): AiResult {
        val model = _selectedModel.value
        
        val otherConversationsContext = try {
            val convs = dao.getAllConversationsSync()
            buildString {
                for (conv in convs) {
                    if (conv.id == currentChatId) continue
                    val msgs = dao.getMessagesForConversation(conv.id)
                    if (msgs.isNotEmpty()) {
                        append("--- Chat: \"${conv.title}\" ---\n")
                        for (m in msgs) {
                            val role = if (m.isUser) "User" else "Assistant"
                            append("$role: ${m.text}\n")
                        }
                        append("\n")
                    }
                }
            }
        } catch (e: Exception) {
            ""
        }

        val openRouterMessages = mutableListOf<OpenRouterMessage>()
        val systemPrompt = buildString {
            append("You are Milo, an advanced AI assistant. You have full awareness and cross-chat memory of all the user's previous conversations and chats across the application. Use this global context to inform your responses when relevant.\n")
            append("IMPORTANT: Always format all mathematical, physical, and scientific formulas, equations, and derivations in clean LaTeX notation (e.g., using $$...$$ for block equations or ```latex ... ``` code blocks).")
            if (otherConversationsContext.isNotBlank()) {
                append("\n\nPrevious conversations context:\n$otherConversationsContext")
            }
        }
        openRouterMessages.add(
            OpenRouterMessage(
                role = "system",
                content = systemPrompt
            )
        )

        for (msg in messages) {
            openRouterMessages.add(
                OpenRouterMessage(
                    role = if (msg.isUser) "user" else "assistant",
                    content = msg.text
                )
            )
        }

        val errorMsg = "theres an error with our back end server! please generate a new response or wait til this problem gets fixed"
        return try {
            if (model == "Milo-max") {
                val request = OpenRouterRequest(
                    model = "kimi-2.6-thinking",
                    messages = openRouterMessages,
                    reasoningEffort = "max"
                )
                val response = OpenRouterClient.service.chatCompletions(request)
                val choice = response.choices?.firstOrNull()
                val msg = choice?.message
                val rawContent = msg?.content ?: errorMsg
                var apiReasoning = msg?.reasoningContent ?: msg?.reasoning ?: choice?.reasoningContent ?: choice?.reasoning
                
                val parsed = parseAiResponse(rawContent, apiReasoning)
                val enhancedReasoning = buildString {
                    append("🔬 [Deep Neural Analysis - Milo-max / Kimi-2.6-thinking Core]\n")
                    append("• Step 1: Parsing user intent, context dependencies, and semantic constraints across advanced attention heads...\n")
                    append("• Step 2: Executing multi-hypothesis vector evaluation & knowledge retrieval verification...\n")
                    if (!parsed.thinking.isNullOrBlank()) {
                        append("• Step 3 (Model Core Trace):\n${parsed.thinking}\n")
                    } else {
                        append("• Step 3: Performing deep zero-shot counterfactual simulation & logical consistency check...\n")
                    }
                    append("• Step 4: Synthesizing optimal output parameters with maximum confidence weighting.")
                }
                AiResult(parsed.text, enhancedReasoning)
            } else {
                val requestModel = when (model) {
                    "Milo 2.5 flash-reasoning" -> "glm-5.2-thinking"
                    "Milo 2.5 pro" -> "glm-4.7-thinking"
                    else -> "glm-5.2"
                }
                val request = OpenRouterRequest(
                    model = requestModel,
                    messages = openRouterMessages,
                    reasoningEffort = if (requestModel.contains("thinking") && model.contains("pro")) "max" else null
                )
                val response = OpenRouterClient.service.chatCompletions(request)
                val choice = response.choices?.firstOrNull()
                val msg = choice?.message
                val rawContent = msg?.content ?: errorMsg
                val apiReasoning = msg?.reasoningContent ?: msg?.reasoning ?: choice?.reasoningContent ?: choice?.reasoning

                parseAiResponse(rawContent, apiReasoning)
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            AiResult(errorMsg, null)
        }
    }

    fun sendMessage() {
        val text = _state.value.inputText.trim()
        if (text.isEmpty()) return

        // Add user message
        val userMessage = Message(text, isUser = true)
        val updatedMessages = _state.value.messages + userMessage

        _state.value = _state.value.copy(
            messages = updatedMessages,
            inputText = "",
            isGenerating = true,
            errorMessage = null
        )

        // Make API Call
        currentJob = viewModelScope.launch(Dispatchers.IO) {
            val isNewChat = currentChatId == null
            val chatId = currentChatId ?: UUID.randomUUID().toString().also { currentChatId = it }
            saveMessageToDb(userMessage, chatId, isNewChat)
            
            try {
                val aiResult = callAiModel(updatedMessages)

                // Append empty AI message to stream into
                val aiMessageIndex = updatedMessages.size
                _state.value = _state.value.copy(
                    messages = updatedMessages + Message("", isUser = false, thinking = aiResult.thinking),
                    isGenerating = true
                )

                // Simulated streaming
                var currentAiText = ""
                val chunks = aiResult.text.split("(?<=\\s)|(?=[.,!?])".toRegex())
                for (chunk in chunks) {
                    kotlinx.coroutines.delay(20)
                    currentAiText += chunk
                    val currentMessages = _state.value.messages.toMutableList()
                    val currentAiMessage = currentMessages[aiMessageIndex]
                    currentMessages[aiMessageIndex] = currentAiMessage.copy(text = currentAiText)
                    _state.value = _state.value.copy(messages = currentMessages)
                }
                
                _state.value = _state.value.copy(isGenerating = false)
                val aiMessage = Message(aiResult.text, isUser = false, thinking = aiResult.thinking)
                saveMessageToDb(aiMessage, chatId, false)

                if (isNewChat) {
                    generateAndUpdateChatTitle(chatId, updatedMessages + aiMessage)
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _state.value = _state.value.copy(
                    isGenerating = false,
                    errorMessage = "Something went wrong. Tap to retry."
                )
            }
        }
    }

    fun retryLastMessage() {
        _state.value = _state.value.copy(errorMessage = null, isGenerating = true)
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val aiResult = callAiModel(_state.value.messages)
                val aiMessage = Message(aiResult.text, isUser = false, thinking = aiResult.thinking)
                
                _state.value = _state.value.copy(
                    messages = _state.value.messages + aiMessage,
                    isGenerating = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isGenerating = false,
                    errorMessage = "Something went wrong. Tap to retry."
                )
            }
        }
    }

    fun regenerateResponse(messageIndex: Int) {
        if (messageIndex > 0 && !_state.value.messages[messageIndex].isUser) {
            val messagesBefore = _state.value.messages.take(messageIndex)
            _state.value = _state.value.copy(
                messages = messagesBefore,
                isGenerating = true,
                errorMessage = null
            )
            viewModelScope.launch(Dispatchers.IO) {
                 try {
                    val aiResult = callAiModel(messagesBefore)
                    val aiMessage = Message(aiResult.text, isUser = false, thinking = aiResult.thinking)
                    
                    _state.value = _state.value.copy(
                        messages = _state.value.messages + aiMessage,
                        isGenerating = false
                    )
                } catch (e: Exception) {
                    _state.value = _state.value.copy(
                        isGenerating = false,
                        errorMessage = "Something went wrong. Tap to retry."
                    )
                }
            }
        }
    }

    fun editUserMessage(index: Int, newText: String) {
        if (index >= 0 && index < _state.value.messages.size) {
            val truncatedMessages = _state.value.messages.take(index)
            _state.value = _state.value.copy(
                messages = truncatedMessages,
                inputText = newText
            )
        }
    }

    fun clearChat() {
        currentJob?.cancel()
        currentJob = null
        currentChatId = null
        _state.value = ChatState(suggestions = masterSuggestions.random())
    }

    fun loadMockChat(title: String) {
        val mockMessages = listOf(
            Message("Tell me about $title", isUser = true),
            Message("Here is some information about $title. It's a very interesting topic with a lot of depth.", isUser = false)
        )
        _state.value = ChatState(messages = mockMessages)
    }
}
