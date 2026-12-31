package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.ErrorBanner
import com.example.ui.components.MarkdownText
import com.example.ui.components.TypingPulseIndicator
import com.example.ui.model.StudioTool
import com.example.ui.model.StudioUiState
import com.example.ui.model.SummaryResult
import com.example.ui.model.UiStrings

@Composable
fun StudioScreen(
    activeTool: StudioTool?,
    studioState: StudioUiState,
    strings: UiStrings,
    onOpenTool: (StudioTool) -> Unit,
    onCloseTool: () -> Unit,
    onRunWriter: (topic: String, format: String, tone: String) -> Unit,
    onRunTranslator: (text: String, targetLang: String) -> Unit,
    onRunSummarizer: (text: String) -> Unit,
    onRunQuiz: (topic: String, difficulty: String) -> Unit,
    onRunCodeHelper: (query: String, lang: String) -> Unit,
    onSelectQuizAnswer: (questionIndex: Int, optionIndex: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (activeTool != null) {
        BackHandler(onBack = onCloseTool)
        StudioToolDetailScreen(
            tool = activeTool,
            state = studioState,
            strings = strings,
            onBack = onCloseTool,
            onRunWriter = onRunWriter,
            onRunTranslator = onRunTranslator,
            onRunSummarizer = onRunSummarizer,
            onRunQuiz = onRunQuiz,
            onRunCodeHelper = onRunCodeHelper,
            onSelectQuizAnswer = onSelectQuizAnswer,
            modifier = modifier,
        )
    } else {
        StudioHubScreen(
            strings = strings,
            onOpenTool = onOpenTool,
            modifier = modifier,
        )
    }
}

@Composable
private fun StudioHubScreen(
    strings: UiStrings,
    onOpenTool: (StudioTool) -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_studio_banner)
    } else {
        null
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = strings.studioTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.studioSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AsyncImage(
                    model = R.drawable.img_studio_banner,
                    contentDescription = strings.studioTitle,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 7.5f),
                )
            }

            StudioToolCard(
                icon = Icons.Outlined.EditNote,
                title = strings.writerTitle,
                description = strings.writerDesc,
                accentBg = MaterialTheme.colorScheme.primaryContainer,
                accentFg = MaterialTheme.colorScheme.primary,
                onClick = { onOpenTool(StudioTool.WRITER) },
                modifier = Modifier.testTag("tool_card_writer"),
            )
            StudioToolCard(
                icon = Icons.Outlined.Translate,
                title = strings.translatorTitle,
                description = strings.translatorDesc,
                accentBg = MaterialTheme.colorScheme.secondaryContainer,
                accentFg = MaterialTheme.colorScheme.secondary,
                onClick = { onOpenTool(StudioTool.TRANSLATOR) },
                modifier = Modifier.testTag("tool_card_translator"),
            )
            StudioToolCard(
                icon = Icons.Outlined.Summarize,
                title = strings.summarizerTitle,
                description = strings.summarizerDesc,
                accentBg = MaterialTheme.colorScheme.tertiaryContainer,
                accentFg = MaterialTheme.colorScheme.tertiary,
                onClick = { onOpenTool(StudioTool.SUMMARIZER) },
                modifier = Modifier.testTag("tool_card_summarizer"),
            )
            StudioToolCard(
                icon = Icons.Outlined.Quiz,
                title = strings.quizTitle,
                description = strings.quizDesc,
                accentBg = MaterialTheme.colorScheme.primaryContainer,
                accentFg = MaterialTheme.colorScheme.primary,
                onClick = { onOpenTool(StudioTool.QUIZ) },
                modifier = Modifier.testTag("tool_card_quiz"),
            )
            StudioToolCard(
                icon = Icons.Outlined.Code,
                title = strings.codeTitle,
                description = strings.codeDesc,
                accentBg = MaterialTheme.colorScheme.secondaryContainer,
                accentFg = MaterialTheme.colorScheme.secondary,
                onClick = { onOpenTool(StudioTool.CODE_HELPER) },
                modifier = Modifier.testTag("tool_card_code"),
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StudioToolCard(
    icon: ImageVector,
    title: String,
    description: String,
    accentBg: Color,
    accentFg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentFg,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StudioToolDetailScreen(
    tool: StudioTool,
    state: StudioUiState,
    strings: UiStrings,
    onBack: () -> Unit,
    onRunWriter: (String, String, String) -> Unit,
    onRunTranslator: (String, String) -> Unit,
    onRunSummarizer: (String) -> Unit,
    onRunQuiz: (String, String) -> Unit,
    onRunCodeHelper: (String, String) -> Unit,
    onSelectQuizAnswer: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bn = strings.isBengali
    val toolTitle = when (tool) {
        StudioTool.WRITER -> strings.writerTitle
        StudioTool.TRANSLATOR -> strings.translatorTitle
        StudioTool.SUMMARIZER -> strings.summarizerTitle
        StudioTool.QUIZ -> strings.quizTitle
        StudioTool.CODE_HELPER -> strings.codeTitle
    }

    var textInput by remember(tool) { mutableStateOf("") }
    var selectedOption1 by remember(tool, bn) {
        mutableStateOf(
            when (tool) {
                StudioTool.WRITER -> if (bn) "ইমেইল" else "Email"
                StudioTool.TRANSLATOR -> "English"
                StudioTool.QUIZ -> if (bn) "সহজ" else "Easy"
                StudioTool.CODE_HELPER -> "Kotlin"
                StudioTool.SUMMARIZER -> ""
            },
        )
    }
    var selectedOption2 by remember(tool, bn) {
        mutableStateOf(
            when (tool) {
                StudioTool.WRITER -> if (bn) "পেশাদার" else "Professional"
                else -> ""
            },
        )
    }

    val isBusy = state is StudioUiState.Loading || state is StudioUiState.StreamingText

    val onGenerate: () -> Unit = {
        when (tool) {
            StudioTool.WRITER -> onRunWriter(textInput, selectedOption1, selectedOption2)
            StudioTool.TRANSLATOR -> onRunTranslator(textInput, selectedOption1)
            StudioTool.SUMMARIZER -> onRunSummarizer(textInput)
            StudioTool.QUIZ -> onRunQuiz(textInput, selectedOption1)
            StudioTool.CODE_HELPER -> onRunCodeHelper(textInput, selectedOption1)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("studio_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.back,
                )
            }
            Text(
                text = toolTitle,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant),
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                when (tool) {
                    StudioTool.WRITER -> {
                        ChipRow(
                            label = if (bn) "ধরন" else "Format",
                            options = if (bn) {
                                listOf("ইমেইল", "সোশ্যাল পোস্ট", "আবেদনপত্র", "গল্প", "রচনা")
                            } else {
                                listOf("Email", "Social Post", "Application", "Story", "Essay")
                            },
                            selected = selectedOption1,
                            onSelect = { selectedOption1 = it },
                        )
                        ChipRow(
                            label = if (bn) "স্বর (Tone)" else "Tone",
                            options = if (bn) {
                                listOf("পেশাদার", "বন্ধুভাবাপন্ন", "সৃজনশীল", "সংক্ষিপ্ত")
                            } else {
                                listOf("Professional", "Friendly", "Creative", "Concise")
                            },
                            selected = selectedOption2,
                            onSelect = { selectedOption2 = it },
                        )
                    }
                    StudioTool.TRANSLATOR -> {
                        ChipRow(
                            label = if (bn) "কোন ভাষায় অনুবাদ করবেন" else "Target language",
                            options = listOf("English", "বাংলা", "हिन्दी", "العربية"),
                            selected = selectedOption1,
                            onSelect = { selectedOption1 = it },
                        )
                    }
                    StudioTool.QUIZ -> {
                        ChipRow(
                            label = if (bn) "কঠিনতা" else "Difficulty",
                            options = if (bn) listOf("সহজ", "মাঝারি", "কঠিন") else listOf("Easy", "Medium", "Hard"),
                            selected = selectedOption1,
                            onSelect = { selectedOption1 = it },
                        )
                    }
                    StudioTool.CODE_HELPER -> {
                        ChipRow(
                            label = if (bn) "প্রোগ্রামিং ভাষা" else "Programming language",
                            options = listOf("Kotlin", "Python", "JavaScript", "Java", "C++"),
                            selected = selectedOption1,
                            onSelect = { selectedOption1 = it },
                        )
                    }
                    StudioTool.SUMMARIZER -> Unit
                }

                val placeholderText = when (tool) {
                    StudioTool.WRITER -> if (bn) "যেমন: ছুটির জন্য অফিসিয়াল ইমেইল লিখো…" else "e.g., Write a leave request email to my manager…"
                    StudioTool.TRANSLATOR -> if (bn) "যে লেখাটি অনুবাদ করতে চান তা এখানে লিখুন বা পেস্ট করুন…" else "Type or paste text to translate…"
                    StudioTool.SUMMARIZER -> if (bn) "দীর্ঘ আর্টিকেল, নোট বা সংবাদ এখানে পেস্ট করুন…" else "Paste a long article, notes, or news here…"
                    StudioTool.QUIZ -> if (bn) "যেমন: বাংলাদেশের ইতিহাস, পদার্থবিজ্ঞান, ইংরেজি গ্রামার…" else "e.g., Organic Chemistry, World History, Android Dev…"
                    StudioTool.CODE_HELPER -> if (bn) "আপনার কোড বা প্রোগ্রামিং প্রশ্ন এখানে লিখুন…" else "Paste your code or programming question here…"
                }

                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text(placeholderText) },
                    minLines = if (tool == StudioTool.QUIZ) 2 else 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_input_field"),
                )

                Button(
                    onClick = onGenerate,
                    enabled = textInput.isNotBlank() && !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("studio_generate_button"),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(strings.thinking)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.generate,
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }

                when (state) {
                    is StudioUiState.Idle -> Unit
                    is StudioUiState.Loading -> {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.padding(18.dp)) {
                                TypingPulseIndicator(strings = strings)
                            }
                        }
                    }
                    is StudioUiState.StreamingText -> {
                        ResultTextCard(text = state.text, isStreaming = true, strings = strings)
                    }
                    is StudioUiState.SuccessText -> {
                        ResultTextCard(text = state.text, isStreaming = false, strings = strings)
                    }
                    is StudioUiState.SuccessSummary -> {
                        SummaryResultCard(summary = state.summary, strings = strings)
                    }
                    is StudioUiState.SuccessQuiz -> {
                        QuizResultSection(
                            state = state,
                            strings = strings,
                            onSelectAnswer = onSelectQuizAnswer,
                        )
                    }
                    is StudioUiState.Error -> {
                        ErrorBanner(
                            message = state.message,
                            strings = strings,
                            onRetry = onGenerate,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ChipRow(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option ->
                FilterChip(
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    label = { Text(option) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                )
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun ResultTextCard(
    text: String,
    isStreaming: Boolean,
    strings: UiStrings,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.result,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (!isStreaming) {
                    Row {
                        IconButton(onClick = { clipboard.setText(AnnotatedString(text)) }) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = strings.copy,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    putExtra(Intent.EXTRA_TEXT, text)
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, strings.share))
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = strings.share,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            MarkdownText(markdown = text)
        }
    }
}

@Composable
private fun SummaryResultCard(
    summary: SummaryResult,
    strings: UiStrings,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = summary.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = summary.overview,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (summary.keyPoints.isNotEmpty()) {
                Text(
                    text = strings.keyPointsLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
                summary.keyPoints.forEach { point ->
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(top = 3.dp, end = 8.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = point,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
            if (summary.actionItems.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.actionItemsLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        summary.actionItems.forEach { action ->
                            Text(
                                text = "• $action",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizResultSection(
    state: StudioUiState.SuccessQuiz,
    strings: UiStrings,
    onSelectAnswer: (Int, Int) -> Unit,
) {
    val answeredCount = state.selectedAnswers.size
    val correctCount = state.selectedAnswers.count { (qIdx, optIdx) ->
        state.questions.getOrNull(qIdx)?.correctIndex == optIdx
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = state.topicTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$correctCount / ${state.questions.size}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        state.questions.forEachIndexed { qIdx, question ->
            val chosen = state.selectedAnswers[qIdx]
            val isAnswered = chosen != null

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${qIdx + 1}. ${question.question}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    question.options.forEachIndexed { optIdx, optText ->
                        val isCorrect = optIdx == question.correctIndex
                        val isChosen = optIdx == chosen
                        val bgColor = when {
                            isAnswered && isCorrect -> MaterialTheme.colorScheme.primaryContainer
                            isAnswered && isChosen && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }
                        val borderColor = when {
                            isAnswered && isCorrect -> MaterialTheme.colorScheme.primary
                            isAnswered && isChosen && !isCorrect -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = bgColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isAnswered) {
                                    onSelectAnswer(qIdx, optIdx)
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = optText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isAnswered && isCorrect) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else if (isAnswered && isChosen) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    if (isAnswered) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = question.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }

        if (answeredCount == state.questions.size && state.questions.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "${strings.quizCompletePrefix}: $correctCount / ${state.questions.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}
