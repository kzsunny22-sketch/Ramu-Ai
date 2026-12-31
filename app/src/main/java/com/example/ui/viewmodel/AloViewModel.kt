package com.example.ui.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.ai.AloAiService
import com.example.data.AloDatabase
import com.example.data.ChatRepository
import com.example.data.ConversationEntity
import com.example.data.PreferencesStore
import com.example.ui.components.QuickVoiceUiState
import com.example.ui.model.AppTab
import com.example.ui.model.ChatUiMessage
import com.example.ui.model.GameType
import com.example.ui.model.ResponseLanguage
import com.example.ui.model.StudioTool
import com.example.ui.model.StudioUiState
import com.example.ui.model.ThemePreference
import com.example.ui.model.UiLanguage
import com.example.ui.model.uiStringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "AloViewModel"
private const val MAX_IMAGE_DIMENSION = 768
private const val STREAM_UI_THROTTLE_MS = 35L

private val STRONG_BANGLISH_TOKENS = setOf(
    "kmn", "kemon", "achu", "acho", "achho", "achhi", "kivabe", "kmne", "korcho",
    "korso", "korbo", "korte", "dhonnobad", "banayeche", "banaise", "banaisos",
    "nirmata", "kothay", "shomoy", "somoy", "bujhlam", "bujhi", "tomake", "tmk",
    "apnar", "khub", "onek", "bhalo", "valo", "lagbe", "parbo", "kisu", "kicu",
    "ektu", "akhon", "ekhon", "naki", "sotti", "asole", "khabo", "jabo",
)

private val COMMON_BANGLISH_TOKENS = setOf(
    "tumi", "tmi", "ami", "amr", "amar", "tomar", "tui", "tor", "apni", "ki", "ke",
    "koro", "kori", "kore", "kor", "achi", "ache", "ase", "nai", "na", "ha", "hya",
    "keno", "kno", "bol", "bolo", "bolen", "hobe", "hoy", "hoye", "paro", "pari",
    "nam", "naam", "bhai", "vai", "apu", "chai", "dao", "den", "jano", "jani",
    "din", "rat", "ghum", "mone", "mon", "ar", "ebong", "kintu", "taile", "tobe",
    "eta", "ota", "seta", "eita", "oita", "sob", "shob", "kar", "kake",
)

class AloViewModel(application: Application) : AndroidViewModel(application) {

    private val aiService = AloAiService()
    private val repository = ChatRepository(AloDatabase.getInstance(application).conversationDao())
    private val prefs = PreferencesStore(application)

    private val _activeTab = MutableStateFlow(AppTab.CHAT)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    val themePreference: StateFlow<ThemePreference> = prefs.themePreference
    val uiLanguage: StateFlow<UiLanguage> = prefs.uiLanguage
    val responseLanguage: StateFlow<ResponseLanguage> = prefs.responseLanguage
    val voiceWakeEnabled: StateFlow<Boolean> = prefs.voiceWakeEnabled

    private val _quickVoiceState = MutableStateFlow(QuickVoiceUiState())
    val quickVoiceState: StateFlow<QuickVoiceUiState> = _quickVoiceState.asStateFlow()

    val savedConversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private val _currentConversationId = MutableStateFlow<Long?>(null)
    val currentConversationId: StateFlow<Long?> = _currentConversationId.asStateFlow()

    private val _messages = MutableStateFlow<List<ChatUiMessage>>(emptyList())
    val messages: StateFlow<List<ChatUiMessage>> = _messages.asStateFlow()

    private val _inputText = MutableStateFlow("")
    val inputText: StateFlow<String> = _inputText.asStateFlow()

    private val _attachedImage = MutableStateFlow<Bitmap?>(null)
    val attachedImage: StateFlow<Bitmap?> = _attachedImage.asStateFlow()

    private val _isGeneratingChat = MutableStateFlow(false)
    val isGeneratingChat: StateFlow<Boolean> = _isGeneratingChat.asStateFlow()

    private val _chatNotice = MutableStateFlow<String?>(null)
    val chatNotice: StateFlow<String?> = _chatNotice.asStateFlow()

    private val _activeStudioTool = MutableStateFlow<StudioTool?>(null)
    val activeStudioTool: StateFlow<StudioTool?> = _activeStudioTool.asStateFlow()

    private val _activeGame = MutableStateFlow<GameType?>(null)
    val activeGame: StateFlow<GameType?> = _activeGame.asStateFlow()

    private val _studioState = MutableStateFlow<StudioUiState>(StudioUiState.Idle)
    val studioState: StateFlow<StudioUiState> = _studioState.asStateFlow()

    private var chatJob: Job? = null
    private var studioJob: Job? = null
    private var quickVoiceJob: Job? = null
    private var lastFailedPrompt: Pair<String, Bitmap?>? = null
    private var lastStreamingAssistantId: String? = null

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openGame(game: GameType) {
        _activeGame.value = game
    }

    fun closeGame() {
        _activeGame.value = null
    }

    fun setThemePreference(preference: ThemePreference) {
        prefs.setThemePreference(preference)
    }

    fun setUiLanguage(language: UiLanguage) {
        prefs.setUiLanguage(language)
    }

    fun setResponseLanguage(language: ResponseLanguage) {
        prefs.setResponseLanguage(language)
    }

    fun setVoiceWakeEnabled(enabled: Boolean) {
        prefs.setVoiceWakeEnabled(enabled)
    }

    fun showQuickVoiceListening() {
        quickVoiceJob?.cancel()
        _quickVoiceState.value = QuickVoiceUiState(
            visible = true,
            isListeningQuestion = true,
        )
    }

    fun setQuickVoiceSpeaking(speaking: Boolean) {
        _quickVoiceState.update { it.copy(isSpeaking = speaking) }
    }

    fun dismissQuickVoice() {
        quickVoiceJob?.cancel()
        _quickVoiceState.value = QuickVoiceUiState(visible = false)
    }

    fun openQuickVoiceInChat() {
        val convId = _quickVoiceState.value.savedConversationId
        dismissQuickVoice()
        if (convId != null) {
            openConversation(convId)
        } else {
            _activeTab.value = AppTab.CHAT
        }
    }

    fun askQuickVoice(
        query: String,
        onSpeakReply: (String) -> Unit,
    ) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        maybeAutoSwitchUiLanguage(trimmed)
        val strings = uiStringsFor(uiLanguage.value)
        quickVoiceJob?.cancel()
        _quickVoiceState.value = QuickVoiceUiState(
            visible = true,
            isListeningQuestion = false,
            isGenerating = true,
            transcript = trimmed,
        )

        quickVoiceJob = viewModelScope.launch {
            try {
                val convIdDeferred = async(Dispatchers.IO) {
                    val labelPrefix = if (strings.isBengali) "ভয়েস · " else "Voice · "
                    val convId = repository.createConversation(
                        title = "$labelPrefix$trimmed",
                        firstPreview = trimmed,
                    )
                    repository.appendMessage(
                        conversationId = convId,
                        isUser = true,
                        text = trimmed,
                    )
                    convId
                }

                var lastEmitMs = 0L
                val fullReply = aiService.streamChatMessage(
                    historyMessages = emptyList(),
                    userPrompt = trimmed,
                    attachedBitmap = null,
                    language = responseLanguage.value,
                    onStreamChunk = { partial ->
                        val now = System.currentTimeMillis()
                        if (lastEmitMs == 0L || now - lastEmitMs >= STREAM_UI_THROTTLE_MS) {
                            lastEmitMs = now
                            _quickVoiceState.update { it.copy(reply = partial, isGenerating = true) }
                        }
                    },
                )

                val convId = convIdDeferred.await()
                if (fullReply.isNotBlank()) {
                    withContext(Dispatchers.IO) {
                        repository.appendMessage(
                            conversationId = convId,
                            isUser = false,
                            text = fullReply,
                        )
                    }
                    _quickVoiceState.update {
                        it.copy(
                            reply = fullReply,
                            isGenerating = false,
                            savedConversationId = convId,
                        )
                    }
                    onSpeakReply(fullReply)
                } else {
                    _quickVoiceState.update {
                        it.copy(
                            isGenerating = false,
                            error = strings.errorEmpty,
                            savedConversationId = convId,
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quick voice timed out", e)
                _quickVoiceState.update { it.copy(isGenerating = false, error = strings.errorTimeout) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quick voice failed", e)
                _quickVoiceState.update {
                    it.copy(
                        isGenerating = false,
                        error = e.localizedMessage?.takeIf { m -> m.isNotBlank() } ?: strings.errorGeneric,
                    )
                }
            }
        }
    }

    fun updateInputText(value: String) {
        _inputText.value = value
    }

    fun clearChatNotice() {
        _chatNotice.value = null
    }

    fun removeAttachedImage() {
        _attachedImage.value = null
    }

    fun attachImageFromUri(uri: Uri) {
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) { decodeScaledBitmap(uri) }
            if (bitmap != null) {
                _attachedImage.value = bitmap
            } else {
                _chatNotice.value = uiStringsFor(uiLanguage.value).photoLoadError
            }
        }
    }

    fun startNewChat() {
        stopChatGeneration()
        _currentConversationId.value = null
        _messages.value = emptyList()
        _inputText.value = ""
        _attachedImage.value = null
        lastFailedPrompt = null
        _activeTab.value = AppTab.CHAT
    }

    fun openConversation(conversationId: Long) {
        stopChatGeneration()
        viewModelScope.launch {
            val loaded = repository.getMessages(conversationId).map { entity ->
                ChatUiMessage(
                    id = entity.id.toString(),
                    isUser = entity.isUser,
                    text = entity.text,
                    hasSavedImage = entity.hasImage,
                    createdAt = entity.createdAt,
                )
            }
            _currentConversationId.value = conversationId
            _messages.value = loaded
            _attachedImage.value = null
            lastFailedPrompt = null
            _activeTab.value = AppTab.CHAT
        }
    }

    fun deleteConversation(conversationId: Long) {
        viewModelScope.launch {
            repository.deleteConversation(conversationId)
            if (_currentConversationId.value == conversationId) {
                _currentConversationId.value = null
                _messages.value = emptyList()
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            repository.clearAll()
            _currentConversationId.value = null
            _messages.value = emptyList()
        }
    }

    fun stopChatGeneration() {
        val partialToSave = lastStreamingAssistantId?.let { id ->
            _messages.value.firstOrNull { it.id == id && !it.isUser && it.text.isNotBlank() && !it.isError }?.text
        }
        val activeConvId = _currentConversationId.value
        chatJob?.cancel()
        chatJob = null
        lastStreamingAssistantId = null
        _isGeneratingChat.value = false
        _messages.update { list ->
            list.map { if (it.isStreaming) it.copy(isStreaming = false) else it }
        }
        // Save stopped partial replies too so no chat content is ever lost.
        if (!partialToSave.isNullOrBlank() && activeConvId != null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching {
                    repository.appendMessage(
                        conversationId = activeConvId,
                        isUser = false,
                        text = partialToSave,
                    )
                }
            }
        }
    }

    fun sendStarterPrompt(prompt: String) {
        _inputText.value = prompt
        sendMessage()
    }

    fun retryLastMessage() {
        val (prompt, bitmap) = lastFailedPrompt ?: return
        _messages.update { list ->
            val cleaned = list.dropLastWhile { it.isError || (!it.isUser && it.text.isBlank()) }
            cleaned
        }
        sendMessageInternal(prompt, bitmap, appendUserBubble = false)
    }

    fun regenerateLastReply() {
        if (_isGeneratingChat.value) return
        val lastUser = _messages.value.lastOrNull { it.isUser } ?: return
        val bitmap = lastUser.imageBitmap
        _messages.update { list ->
            if (list.isNotEmpty() && !list.last().isUser) {
                list.dropLast(1)
            } else {
                list
            }
        }
        sendMessageInternal(lastUser.text, bitmap, appendUserBubble = false)
    }

    fun sendMessage() {
        if (_isGeneratingChat.value) return
        val rawText = _inputText.value.trim()
        val image = _attachedImage.value
        if (rawText.isEmpty() && image == null) return

        maybeAutoSwitchUiLanguage(rawText)
        val strings = uiStringsFor(uiLanguage.value)
        val prompt = rawText.ifEmpty { strings.photoDefaultPrompt }
        _inputText.value = ""
        _attachedImage.value = null
        sendMessageInternal(prompt, image, appendUserBubble = true)
    }

    private fun maybeAutoSwitchUiLanguage(text: String) {
        if (text.isBlank()) return
        val lower = text.lowercase()
        val requestsEnglish = lower.contains("in english") ||
            lower.contains("english mode") ||
            lower.contains("switch to english") ||
            lower.contains("speak english") ||
            lower.contains("english e bolo") ||
            lower.contains("ingrejite") ||
            lower.contains("sob english") ||
            lower.contains("ইংরেজিতে") ||
            lower.contains("সব ইংরেজি")
        val hasBengaliScript = text.any { it in '\u0980'..'\u09FF' }
        val requestsBengali = lower.contains("bangla") ||
            lower.contains("bengali") ||
            lower.contains("banglish") ||
            lower.contains("বাংলা") ||
            lower.contains("সব বাংলা")
        val isBanglish = isBanglishText(lower)

        when {
            requestsEnglish && !requestsBengali -> prefs.setUiLanguage(UiLanguage.ENGLISH)
            hasBengaliScript || requestsBengali || isBanglish -> prefs.setUiLanguage(UiLanguage.BENGALI)
        }
    }

    private fun isBanglishText(lowerText: String): Boolean {
        val tokens = lowerText
            .split(Regex("[^a-zA-Z]+"))
            .filter { it.isNotEmpty() }
            .toSet()
        if (tokens.isEmpty()) return false

        if (tokens.any { it in STRONG_BANGLISH_TOKENS }) return true
        return tokens.count { it in COMMON_BANGLISH_TOKENS } >= 2
    }

    private fun sendMessageInternal(
        prompt: String,
        image: Bitmap?,
        appendUserBubble: Boolean,
    ) {
        val strings = uiStringsFor(uiLanguage.value)
        val historySnapshot = _messages.value.filter { !it.isError && !it.isStreaming }
        val userMsgId = UUID.randomUUID().toString()
        val assistantMsgId = UUID.randomUUID().toString()

        if (appendUserBubble) {
            _messages.update {
                it + ChatUiMessage(
                    id = userMsgId,
                    isUser = true,
                    text = prompt,
                    imageBitmap = image,
                    hasSavedImage = image != null,
                )
            }
        }
        _messages.update {
            it + ChatUiMessage(
                id = assistantMsgId,
                isUser = false,
                text = "",
                isStreaming = true,
            )
        }

        _isGeneratingChat.value = true
        lastFailedPrompt = prompt to image
        lastStreamingAssistantId = assistantMsgId

        chatJob = viewModelScope.launch {
            try {
                // Save conversation & user message concurrently so Gemini streaming starts immediately.
                val convIdDeferred = async(Dispatchers.IO) {
                    val existing = _currentConversationId.value
                    val convId = existing ?: repository.createConversation(
                        title = prompt,
                        firstPreview = prompt,
                    ).also { _currentConversationId.value = it }

                    if (appendUserBubble) {
                        repository.appendMessage(
                            conversationId = convId,
                            isUser = true,
                            text = prompt,
                            hasImage = image != null,
                        )
                    }
                    convId
                }

                var lastEmitMs = 0L
                val fullReply = aiService.streamChatMessage(
                    historyMessages = historySnapshot,
                    userPrompt = prompt,
                    attachedBitmap = image,
                    language = responseLanguage.value,
                    onStreamChunk = { partialText ->
                        val now = System.currentTimeMillis()
                        if (lastEmitMs == 0L || now - lastEmitMs >= STREAM_UI_THROTTLE_MS) {
                            lastEmitMs = now
                            _messages.update { list ->
                                list.map { msg ->
                                    if (msg.id == assistantMsgId) {
                                        msg.copy(text = partialText, isStreaming = true)
                                    } else {
                                        msg
                                    }
                                }
                            }
                        }
                    },
                )

                val convId = convIdDeferred.await()

                if (fullReply.isNotBlank()) {
                    _messages.update { list ->
                        list.map { msg ->
                            if (msg.id == assistantMsgId) {
                                msg.copy(text = fullReply, isStreaming = false, isError = false)
                            } else {
                                msg
                            }
                        }
                    }
                    withContext(Dispatchers.IO) {
                        repository.appendMessage(
                            conversationId = convId,
                            isUser = false,
                            text = fullReply,
                        )
                    }
                    lastFailedPrompt = null
                } else {
                    showChatError(assistantMsgId, strings.errorEmpty)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat generation timed out", e)
                showChatError(assistantMsgId, strings.errorTimeout)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat generation failed", e)
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: strings.errorGeneric
                showChatError(assistantMsgId, friendly)
            } finally {
                _isGeneratingChat.value = false
                lastStreamingAssistantId = null
                chatJob = null
            }
        }
    }

    private fun showChatError(assistantMsgId: String, message: String) {
        _messages.update { list ->
            list.map { msg ->
                if (msg.id == assistantMsgId) {
                    msg.copy(text = message, isStreaming = false, isError = true)
                } else {
                    msg
                }
            }
        }
    }

    // --- Studio Tools ---

    fun openStudioTool(tool: StudioTool) {
        studioJob?.cancel()
        _activeStudioTool.value = tool
        _studioState.value = StudioUiState.Idle
    }

    fun closeStudioTool() {
        studioJob?.cancel()
        _activeStudioTool.value = null
        _studioState.value = StudioUiState.Idle
    }

    private fun saveStudioEntryToHistory(label: String, userText: String, assistantText: String) {
        if (userText.isBlank() || assistantText.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val convId = repository.createConversation(
                    title = "Studio · $label: $userText",
                    firstPreview = userText,
                )
                repository.appendMessage(conversationId = convId, isUser = true, text = userText)
                repository.appendMessage(conversationId = convId, isUser = false, text = assistantText)
            }
        }
    }

    fun runWriter(topic: String, format: String, tone: String) {
        if (topic.isBlank()) return
        val prompt = """
            Write a $format about the following topic in a $tone tone.
            ${languageInstruction()}
            Keep the writing natural, polished, and ready to use.

            Topic / Instructions:
            $topic
        """.trimIndent()
        runStudioStream(prompt, historyLabel = format, historyUserText = topic)
    }

    fun runTranslator(sourceText: String, targetLanguage: String) {
        if (sourceText.isBlank()) return
        val prompt = """
            Translate the following text naturally and accurately into $targetLanguage.
            Provide:
            1. The main natural translation
            2. A brief tone/context note if helpful (in the user's language)

            Text to translate:
            $sourceText
        """.trimIndent()
        runStudioStream(prompt, historyLabel = "Translate → $targetLanguage", historyUserText = sourceText)
    }

    fun runCodeHelper(query: String, programmingLanguage: String) {
        if (query.isBlank()) return
        val prompt = """
            You are an expert programming mentor. Help with the following $programmingLanguage task.
            Provide clean, runnable code in a fenced markdown code block, followed by a concise explanation.
            ${languageInstruction()}

            Task:
            $query
        """.trimIndent()
        runStudioStream(prompt, historyLabel = "Code ($programmingLanguage)", historyUserText = query)
    }

    private fun runStudioStream(prompt: String, historyLabel: String, historyUserText: String) {
        val strings = uiStringsFor(uiLanguage.value)
        studioJob?.cancel()
        _studioState.value = StudioUiState.Loading
        studioJob = viewModelScope.launch {
            try {
                val result = aiService.streamStudioPrompt(prompt) { partial ->
                    _studioState.value = StudioUiState.StreamingText(partial)
                }
                if (result.isNotBlank()) {
                    _studioState.value = StudioUiState.SuccessText(result)
                    saveStudioEntryToHistory(historyLabel, historyUserText, result)
                } else {
                    _studioState.value = StudioUiState.Error(strings.errorEmpty)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Studio stream timed out", e)
                _studioState.value = StudioUiState.Error(strings.errorTimeout)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Studio stream failed", e)
                _studioState.value = StudioUiState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: strings.errorGeneric,
                )
            }
        }
    }

    fun runSummarizer(sourceText: String) {
        if (sourceText.isBlank()) return
        val strings = uiStringsFor(uiLanguage.value)
        studioJob?.cancel()
        _studioState.value = StudioUiState.Loading
        studioJob = viewModelScope.launch {
            try {
                val summary = aiService.generateSummary(sourceText, responseLanguage.value)
                _studioState.value = StudioUiState.SuccessSummary(summary)
                val formatted = buildString {
                    append("**${summary.title}**\n\n${summary.overview}")
                    if (summary.keyPoints.isNotEmpty()) {
                        append("\n\n")
                        summary.keyPoints.forEach { append("- $it\n") }
                    }
                }
                saveStudioEntryToHistory("Summary", sourceText, formatted)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Summary timed out", e)
                _studioState.value = StudioUiState.Error(strings.errorTimeout)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Summary failed", e)
                _studioState.value = StudioUiState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: strings.errorGeneric,
                )
            }
        }
    }

    fun runQuizMaker(topic: String, difficulty: String) {
        if (topic.isBlank()) return
        val strings = uiStringsFor(uiLanguage.value)
        studioJob?.cancel()
        _studioState.value = StudioUiState.Loading
        studioJob = viewModelScope.launch {
            try {
                val (title, questions) = aiService.generateQuiz(topic, difficulty, responseLanguage.value)
                _studioState.value = StudioUiState.SuccessQuiz(
                    topicTitle = title,
                    questions = questions,
                )
                val formatted = buildString {
                    append("**$title**\n\n")
                    questions.forEachIndexed { idx, q ->
                        append("${idx + 1}. ${q.question}\n")
                        val ans = q.options.getOrNull(q.correctIndex).orEmpty()
                        if (ans.isNotBlank()) append("   - Answer: $ans\n")
                    }
                }
                saveStudioEntryToHistory("Quiz", "$topic ($difficulty)", formatted)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _studioState.value = StudioUiState.Error(strings.errorTimeout)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _studioState.value = StudioUiState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: strings.errorGeneric,
                )
            }
        }
    }

    fun selectQuizAnswer(questionIndex: Int, optionIndex: Int) {
        _studioState.update { current ->
            if (current is StudioUiState.SuccessQuiz && !current.selectedAnswers.containsKey(questionIndex)) {
                current.copy(selectedAnswers = current.selectedAnswers + (questionIndex to optionIndex))
            } else {
                current
            }
        }
    }

    private fun languageInstruction(): String = when (responseLanguage.value) {
        ResponseLanguage.BENGALI -> "Respond in natural, polished Bengali (বাংলা)."
        ResponseLanguage.ENGLISH -> "Respond in clear, concise English."
        ResponseLanguage.AUTO -> "Match the language of the user's input naturally."
    }

    private fun decodeScaledBitmap(uri: Uri): Bitmap? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > MAX_IMAGE_DIMENSION * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val ratio = minOf(
                1f,
                MAX_IMAGE_DIMENSION.toFloat() / maxOf(decoded.width, decoded.height).toFloat(),
            )
            if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * ratio).toInt().coerceAtLeast(1),
                    (decoded.height * ratio).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                decoded
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode bitmap from URI", e)
            null
        }
    }
}
