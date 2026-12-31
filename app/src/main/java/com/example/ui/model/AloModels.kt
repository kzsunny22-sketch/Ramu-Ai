package com.example.ui.model

import android.graphics.Bitmap

enum class AppTab {
    CHAT,
    STUDIO,
    GAMES,
}

enum class GameType {
    CHESS,
    TIC_TAC_TOE,
    CONNECT_FOUR,
    SLIDING_PUZZLE,
    MEMORY_MATCH,
}

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ResponseLanguage {
    BENGALI,
    ENGLISH,
    AUTO,
}

enum class StudioTool {
    WRITER,
    TRANSLATOR,
    SUMMARIZER,
    QUIZ,
    CODE_HELPER,
}

data class ChatUiMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val imageBitmap: Bitmap? = null,
    val hasSavedImage: Boolean = false,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

data class SummaryResult(
    val title: String,
    val overview: String,
    val keyPoints: List<String>,
    val actionItems: List<String>,
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

sealed interface StudioUiState {
    data object Idle : StudioUiState
    data object Loading : StudioUiState
    data class StreamingText(val text: String) : StudioUiState
    data class SuccessText(val text: String) : StudioUiState
    data class SuccessSummary(val summary: SummaryResult) : StudioUiState
    data class SuccessQuiz(
        val topicTitle: String,
        val questions: List<QuizQuestion>,
        val selectedAnswers: Map<Int, Int> = emptyMap(),
    ) : StudioUiState
    data class Error(val message: String) : StudioUiState
}
