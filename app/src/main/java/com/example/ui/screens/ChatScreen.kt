package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.AloAvatar
import com.example.ui.components.MessageBubble
import com.example.ui.model.ChatUiMessage
import com.example.ui.model.UiStrings
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ChatScreen(
    messages: List<ChatUiMessage>,
    inputText: String,
    attachedImage: Bitmap?,
    isGenerating: Boolean,
    noticeMessage: String?,
    strings: UiStrings,
    onOpenDrawer: () -> Unit,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onNewChat: () -> Unit,
    onStarterClick: (String) -> Unit,
    onAttachImageUri: (android.net.Uri) -> Unit,
    onRemoveImage: () -> Unit,
    onRetry: () -> Unit,
    onRegenerate: () -> Unit = {},
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var speakingMessageId by remember { mutableStateOf<String?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) = Unit
                    override fun onDone(utteranceId: String?) {
                        scope.launch {
                            if (speakingMessageId == utteranceId) speakingMessageId = null
                        }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        scope.launch {
                            if (speakingMessageId == utteranceId) speakingMessageId = null
                        }
                    }
                })
            }
        }
        instance
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val toggleSpeak: (ChatUiMessage) -> Unit = { msg ->
        if (speakingMessageId == msg.id) {
            tts.stop()
            speakingMessageId = null
        } else if (ttsReady) {
            val cleaned = stripMarkdownForSpeech(msg.text)
            val hasBengali = cleaned.any { it in '\u0980'..'\u09FF' }
            val locale = if (hasBengali) Locale.forLanguageTag("bn-BD") else Locale.US
            val res = tts.setLanguage(locale)
            if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts.language = Locale.US
            }
            speakingMessageId = msg.id
            tts.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, msg.id)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (strings.isBengali) "এই ডিভাইসে টেক্সট-টু-স্পিচ প্রস্তুত নয়।" else "Text-to-speech is not ready on this device.",
                )
            }
        }
    }

    val showScrollToBottom by remember {
        derivedStateOf {
            messages.isNotEmpty() && listState.canScrollForward
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onAttachImageUri(uri)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val updated = if (inputText.isBlank()) spoken else "$inputText $spoken"
                onInputChange(updated)
            }
        }
    }

    LaunchedEffect(noticeMessage) {
        if (!noticeMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(noticeMessage)
            onNoticeShown()
        }
    }

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            if (isGenerating) {
                listState.scrollToItem(messages.lastIndex)
            } else {
                listState.animateScrollToItem(messages.lastIndex)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            GeminiStyleTopBar(
                strings = strings,
                hasMessages = messages.isNotEmpty(),
                onOpenDrawer = onOpenDrawer,
                onNewChat = onNewChat,
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                if (messages.isEmpty()) {
                    GeminiWelcomeView(
                        strings = strings,
                        onStarterClick = onStarterClick,
                        onPickPhoto = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp),
                    ) {
                        itemsIndexed(
                            items = messages,
                            key = { _, item -> item.id },
                        ) { index, msg ->
                            val isLast = index == messages.lastIndex
                            val isLastError = msg.isError && isLast
                            val isLastAssistantDone = !msg.isUser && !msg.isError && !msg.isStreaming && isLast && !isGenerating
                            Column {
                                MessageBubble(
                                    message = msg,
                                    strings = strings,
                                    isSpeaking = speakingMessageId == msg.id,
                                    onToggleSpeak = { toggleSpeak(msg) },
                                    onRegenerate = if (isLastAssistantDone) onRegenerate else null,
                                    onRetry = if (isLastError) onRetry else null,
                                )
                                if (isLastAssistantDone) {
                                    FollowUpChipsRow(
                                        strings = strings,
                                        onSelectPrompt = onStarterClick,
                                        modifier = Modifier.padding(start = 42.dp, top = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showScrollToBottom,
                        enter = fadeIn() + scaleIn(),
                        exit = fadeOut() + scaleOut(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 12.dp),
                    ) {
                        SmallFloatingActionButton(
                            onClick = {
                                scope.launch { listState.animateScrollToItem(messages.lastIndex) }
                            },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.primary,
                            shape = CircleShape,
                            modifier = Modifier.testTag("scroll_to_bottom_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = if (strings.isBengali) "নিচে যান" else "Scroll to bottom",
                            )
                        }
                    }
                }
            }

            GeminiComposerBar(
                inputText = inputText,
                attachedImage = attachedImage,
                isGenerating = isGenerating,
                strings = strings,
                onInputChange = onInputChange,
                onSend = onSend,
                onStop = onStop,
                onAttachPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                onRemoveImage = onRemoveImage,
                onVoiceClick = {
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                        )
                        putExtra(
                            RecognizerIntent.EXTRA_LANGUAGE,
                            if (strings.isBengali) "bn-BD" else "en-US",
                        )
                        putExtra(RecognizerIntent.EXTRA_PROMPT, strings.inputHint)
                    }
                    try {
                        voiceLauncher.launch(intent)
                    } catch (_: Exception) {
                        scope.launch {
                            snackbarHostState.showSnackbar(strings.voiceUnavailable)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .align(Alignment.CenterHorizontally),
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp),
        )
    }
}

@Composable
private fun GeminiStyleTopBar(
    strings: UiStrings,
    hasMessages: Boolean,
    onOpenDrawer: () -> Unit,
    onNewChat: () -> Unit,
) {
    val lineColor = MaterialTheme.colorScheme.onBackground

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
        // Left Gemini-style two-line (=) history/menu button
        IconButton(
            onClick = onOpenDrawer,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .testTag("drawer_menu_button"),
        ) {
            Canvas(modifier = Modifier.size(22.dp)) {
                val stroke = 2.4.dp.toPx()
                val topY = size.height * 0.34f
                val bottomY = size.height * 0.66f
                drawLine(
                    color = lineColor,
                    start = Offset(x = size.width * 0.08f, y = topY),
                    end = Offset(x = size.width * 0.92f, y = topY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = lineColor,
                    start = Offset(x = size.width * 0.08f, y = bottomY),
                    end = Offset(x = size.width * 0.68f, y = bottomY),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }

        // Centered brand wordmark
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.align(Alignment.Center),
        ) {
            AloAvatar(size = 26.dp)
            Text(
                text = "Ramu Ai",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Right new chat action
        if (hasMessages) {
            IconButton(
                onClick = onNewChat,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .testTag("new_chat_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddComment,
                    contentDescription = strings.newChat,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GeminiWelcomeView(
    strings: UiStrings,
    onStarterClick: (String) -> Unit,
    onPickPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val accentBrush = remember(primary, secondary) {
        Brush.linearGradient(colors = listOf(primary, secondary))
    }
    val pulseTransition = rememberInfiniteTransition(label = "welcome_glow")
    val haloScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Reverse),
        label = "halo_scale",
    )

    Column(
        modifier = modifier
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.14f),
                            secondary.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width / 2f, size.height * 0.28f),
                        radius = size.minDimension * 0.65f,
                    ),
                    center = Offset(size.width / 2f, size.height * 0.28f),
                    radius = size.minDimension * 0.65f,
                )
            }
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(96.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(86.dp)
                    .scale(haloScale)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                primary.copy(alpha = 0.28f),
                                tertiary.copy(alpha = 0.10f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(accentBrush)
                    .padding(3.dp),
                contentAlignment = Alignment.Center,
            ) {
                AloAvatar(size = 66.dp)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Exact greeting preserved as requested by the user
        Text(
            text = strings.welcomeTitle,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .width(56.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(accentBrush),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = strings.welcomeSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )

        Spacer(modifier = Modifier.height(28.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GeminiSuggestionChip(
                    icon = Icons.Outlined.AutoStories,
                    title = strings.starter1Title,
                    subtitle = strings.starter1Sub,
                    onClick = { onStarterClick(strings.starter1Prompt) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_poem_card"),
                )
                GeminiSuggestionChip(
                    icon = Icons.Outlined.Code,
                    title = strings.starter2Title,
                    subtitle = strings.starter2Sub,
                    onClick = { onStarterClick(strings.starter2Prompt) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_code_card"),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                GeminiSuggestionChip(
                    icon = Icons.Outlined.RestaurantMenu,
                    title = strings.starter3Title,
                    subtitle = strings.starter3Sub,
                    onClick = { onStarterClick(strings.starter3Prompt) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_recipe_card"),
                )
                GeminiSuggestionChip(
                    icon = Icons.Outlined.Image,
                    title = strings.starter4Title,
                    subtitle = strings.starter4Sub,
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("starter_photo_card"),
                )
            }
        }
    }
}

@Composable
private fun GeminiSuggestionChip(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
            .height(114.dp)
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GeminiComposerBar(
    inputText: String,
    attachedImage: Bitmap?,
    isGenerating: Boolean,
    strings: UiStrings,
    onInputChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onAttachPhoto: () -> Unit,
    onRemoveImage: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val canSend = inputText.isNotBlank() || attachedImage != null

    Column(
        modifier = modifier.padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        AnimatedVisibility(visible = attachedImage != null) {
            if (attachedImage != null) {
                Box(modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)) {
                    Image(
                        bitmap = attachedImage.asImageBitmap(),
                        contentDescription = strings.attachPhoto,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(16.dp)),
                    )
                    IconButton(
                        onClick = onRemoveImage,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .testTag("remove_photo_button"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = strings.removePhoto,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                IconButton(
                    onClick = onAttachPhoto,
                    modifier = Modifier.testTag("attach_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = strings.attachPhoto,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                TextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = strings.inputHint,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyLarge,
                    maxLines = 5,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { if (canSend && !isGenerating) onSend() }),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                )

                if (!isGenerating && !canSend) {
                    IconButton(
                        onClick = onVoiceClick,
                        modifier = Modifier.testTag("voice_input_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = strings.voiceInput,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (isGenerating) {
                    FilledIconButton(
                        onClick = onStop,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .testTag("stop_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Stop,
                            contentDescription = strings.stop,
                        )
                    }
                } else {
                    FilledIconButton(
                        onClick = onSend,
                        enabled = canSend,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = Color.Transparent,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        ),
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .testTag("send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = strings.send,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FollowUpChipsRow(
    strings: UiStrings,
    onSelectPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chips = remember(strings.isBengali) {
        if (strings.isBengali) {
            listOf(
                "সহজ করে বলো" to "উপরের উত্তরটি আরও সহজ করে সংক্ষেপে বুঝিয়ে বলো।",
                "উদাহরণ দাও" to "উপরের বিষয়টির ২-৩টি বাস্তব উদাহরণ দাও।",
                "In English" to "Explain your previous answer clearly in English.",
            )
        } else {
            listOf(
                "Explain simply" to "Explain your previous answer in simpler terms.",
                "Give examples" to "Give 2-3 practical examples for your previous answer.",
                "বাংলায় বলো" to "উপরের উত্তরটি সহজ ও সাবলীল বাংলায় বুঝিয়ে বলো।",
            )
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        chips.forEach { (label, prompt) ->
            SuggestionChip(
                onClick = { onSelectPrompt(prompt) },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                },
                shape = CircleShape,
                colors = SuggestionChipDefaults.suggestionChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.testTag("followup_chip_${label.lowercase().replace(" ", "_")}"),
            )
        }
    }
}

private fun stripMarkdownForSpeech(markdown: String): String {
    return markdown
        .replace(Regex("```[\\s\\S]*?```"), " ")
        .replace(Regex("[#>*_~`]+"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
}

