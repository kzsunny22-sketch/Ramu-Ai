package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.components.AloAvatar
import com.example.ui.components.QuickVoiceUiState
import com.example.ui.components.RamuVoiceOverlay
import com.example.ui.model.AppTab
import com.example.ui.model.GameType
import com.example.ui.model.ThemePreference
import com.example.ui.model.UiStrings
import com.example.ui.model.uiStringsFor
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.GamesScreen
import com.example.ui.screens.HistoryDrawerContent
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.AloAiTheme
import com.example.ui.viewmodel.AloViewModel
import com.example.voice.RamuVoiceWakeController
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModel, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: AloViewModel = viewModel()
            val themePref by viewModel.themePreference.collectAsStateWithLifecycle()
            val isDark = when (themePref) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            AloAiTheme(darkTheme = isDark) {
                AloAppRoot(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: (UiStrings) -> String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(
        tab = AppTab.CHAT,
        label = { it.tabChat },
        selectedIcon = Icons.Rounded.ChatBubble,
        unselectedIcon = Icons.Outlined.ChatBubbleOutline,
        testTag = "nav_chat",
    ),
    NavDestination(
        tab = AppTab.STUDIO,
        label = { it.tabStudio },
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_studio",
    ),
    NavDestination(
        tab = AppTab.GAMES,
        label = { it.tabGames },
        selectedIcon = Icons.Rounded.SportsEsports,
        unselectedIcon = Icons.Outlined.SportsEsports,
        testTag = "nav_games",
    ),
)

@Composable
fun AloAppRoot(viewModel: AloViewModel) {
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val inputText by viewModel.inputText.collectAsStateWithLifecycle()
    val attachedImage by viewModel.attachedImage.collectAsStateWithLifecycle()
    val isGeneratingChat by viewModel.isGeneratingChat.collectAsStateWithLifecycle()
    val chatNotice by viewModel.chatNotice.collectAsStateWithLifecycle()
    val activeStudioTool by viewModel.activeStudioTool.collectAsStateWithLifecycle()
    val activeGame by viewModel.activeGame.collectAsStateWithLifecycle()
    val studioState by viewModel.studioState.collectAsStateWithLifecycle()
    val savedConversations by viewModel.savedConversations.collectAsStateWithLifecycle()
    val activeConversationId by viewModel.currentConversationId.collectAsStateWithLifecycle()
    val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
    val uiLanguage by viewModel.uiLanguage.collectAsStateWithLifecycle()
    val responseLanguage by viewModel.responseLanguage.collectAsStateWithLifecycle()
    val voiceWakeEnabled by viewModel.voiceWakeEnabled.collectAsStateWithLifecycle()
    val quickVoiceState by viewModel.quickVoiceState.collectAsStateWithLifecycle()

    val strings = remember(uiLanguage) { uiStringsFor(uiLanguage) }
    val latestStrings by rememberUpdatedState(strings)
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isForeground by remember { mutableStateOf(true) }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var pendingAudioAction by remember { mutableStateOf<String?>(null) }

    val activeVoiceController = remember(context) {
        lateinit var instance: RamuVoiceWakeController
        instance = RamuVoiceWakeController(
            context = context,
            onWakeOnly = {
                viewModel.showQuickVoiceListening()
                instance.startDirectQuestionCapture(latestStrings.isBengali)
            },
            onWakeQuery = { query ->
                viewModel.askQuickVoice(query) { reply ->
                    instance.speak(reply)
                }
            },
            onSpeakingStateChanged = { speaking ->
                viewModel.setQuickVoiceSpeaking(speaking)
            },
            onUnavailable = {
                val msg = if (latestStrings.isBengali) {
                    "এই ফোনে ভয়েস রিকগনিশন পাওয়া যায়নি।"
                } else {
                    "Voice recognition is unavailable on this device."
                }
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            },
        )
        instance
    }

    DisposableEffect(activeVoiceController) {
        onDispose { activeVoiceController.release() }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isForeground = true
                    hasAudioPermission = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isForeground = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(voiceWakeEnabled, hasAudioPermission, isForeground, strings.isBengali) {
        activeVoiceController.updateState(
            enabled = voiceWakeEnabled && hasAudioPermission,
            foreground = isForeground,
            isBengali = strings.isBengali,
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        val action = pendingAudioAction
        pendingAudioAction = null
        if (granted) {
            when (action) {
                "enable_wake" -> viewModel.setVoiceWakeEnabled(true)
                "direct_ask" -> {
                    viewModel.showQuickVoiceListening()
                    activeVoiceController.startDirectQuestionCapture(latestStrings.isBengali)
                }
            }
        } else {
            if (action == "enable_wake") {
                viewModel.setVoiceWakeEnabled(false)
            }
            val msg = if (latestStrings.isBengali) {
                "Ramu Ai ভয়েস ব্যবহারের জন্য মাইক্রোফোন অনুমতি প্রয়োজন।"
            } else {
                "Microphone permission is needed for Ramu Ai voice."
            }
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    val triggerDirectVoiceAsk: () -> Unit = {
        if (hasAudioPermission) {
            viewModel.showQuickVoiceListening()
            activeVoiceController.startDirectQuestionCapture(latestStrings.isBengali)
        } else {
            pendingAudioAction = "direct_ask"
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleVoiceWakeToggle: (Boolean) -> Unit = { enable ->
        if (enable && !hasAudioPermission) {
            pendingAudioAction = "enable_wake"
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            viewModel.setVoiceWakeEnabled(enable)
        }
    }

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }
    val closeDrawer: () -> Unit = {
        scope.launch { drawerState.close() }
    }

    if (drawerState.isOpen) {
        BackHandler { closeDrawer() }
    } else if (quickVoiceState.visible) {
        BackHandler {
            activeVoiceController.stopSpeaking()
            activeVoiceController.cancelDirectQuestionCapture()
            viewModel.dismissQuickVoice()
        }
    } else if (
        activeTab != AppTab.CHAT &&
        !(activeTab == AppTab.STUDIO && activeStudioTool != null) &&
        !(activeTab == AppTab.GAMES && activeGame != null)
    ) {
        BackHandler { viewModel.selectTab(AppTab.CHAT) }
    }

    val onToggleOverlaySpeak: () -> Unit = {
        if (quickVoiceState.isSpeaking) {
            activeVoiceController.stopSpeaking()
        } else if (quickVoiceState.reply.isNotBlank()) {
            activeVoiceController.speak(quickVoiceState.reply)
        }
    }
    val onOpenVoiceInChat: () -> Unit = {
        activeVoiceController.stopSpeaking()
        activeVoiceController.cancelDirectQuestionCapture()
        viewModel.openQuickVoiceInChat()
    }
    val onDismissVoiceOverlay: () -> Unit = {
        activeVoiceController.stopSpeaking()
        activeVoiceController.cancelDirectQuestionCapture()
        viewModel.dismissQuickVoice()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            HistoryDrawerContent(
                conversations = savedConversations,
                activeConversationId = activeConversationId,
                themePreference = themePreference,
                uiLanguage = uiLanguage,
                responseLanguage = responseLanguage,
                voiceWakeEnabled = voiceWakeEnabled,
                strings = strings,
                onNewChat = {
                    viewModel.startNewChat()
                    closeDrawer()
                },
                onOpenConversation = { id ->
                    viewModel.openConversation(id)
                    closeDrawer()
                },
                onDeleteConversation = viewModel::deleteConversation,
                onClearAll = viewModel::clearAllHistory,
                onThemeChange = viewModel::setThemePreference,
                onUiLanguageChange = viewModel::setUiLanguage,
                onResponseLanguageChange = viewModel::setResponseLanguage,
                onVoiceWakeToggle = handleVoiceWakeToggle,
            )
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            if (useRail) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            header = {
                                Spacer(modifier = Modifier.height(10.dp))
                                AloAvatar(size = 36.dp)
                                Spacer(modifier = Modifier.height(8.dp))
                            },
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = activeTab == dest.tab
                                val labelText = dest.label(strings)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = labelText,
                                        )
                                    },
                                    label = { Text(labelText) },
                                    colors = NavigationRailItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }

                        TabContentWithVoiceOverlay(
                            activeTab = activeTab,
                            viewModel = viewModel,
                            messages = messages,
                            inputText = inputText,
                            attachedImage = attachedImage,
                            isGeneratingChat = isGeneratingChat,
                            chatNotice = chatNotice,
                            activeStudioTool = activeStudioTool,
                            activeGame = activeGame,
                            studioState = studioState,
                            strings = strings,
                            voiceWakeEnabled = voiceWakeEnabled && hasAudioPermission,
                            quickVoiceState = quickVoiceState,
                            onOpenDrawer = openDrawer,
                            onTriggerDirectVoiceAsk = triggerDirectVoiceAsk,
                            onToggleOverlaySpeak = onToggleOverlaySpeak,
                            onOpenVoiceInChat = onOpenVoiceInChat,
                            onDismissVoiceOverlay = onDismissVoiceOverlay,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .imePadding(),
                        )
                    }
                }
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            tonalElevation = 1.dp,
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = activeTab == dest.tab
                                val labelText = dest.label(strings)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = labelText,
                                        )
                                    },
                                    label = { Text(labelText) },
                                    colors = NavigationBarItemDefaults.colors(
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    TabContentWithVoiceOverlay(
                        activeTab = activeTab,
                        viewModel = viewModel,
                        messages = messages,
                        inputText = inputText,
                        attachedImage = attachedImage,
                        isGeneratingChat = isGeneratingChat,
                        chatNotice = chatNotice,
                        activeStudioTool = activeStudioTool,
                        activeGame = activeGame,
                        studioState = studioState,
                        strings = strings,
                        voiceWakeEnabled = voiceWakeEnabled && hasAudioPermission,
                        quickVoiceState = quickVoiceState,
                        onOpenDrawer = openDrawer,
                        onTriggerDirectVoiceAsk = triggerDirectVoiceAsk,
                        onToggleOverlaySpeak = onToggleOverlaySpeak,
                        onOpenVoiceInChat = onOpenVoiceInChat,
                        onDismissVoiceOverlay = onDismissVoiceOverlay,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding(),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContentWithVoiceOverlay(
    activeTab: AppTab,
    viewModel: AloViewModel,
    messages: List<com.example.ui.model.ChatUiMessage>,
    inputText: String,
    attachedImage: android.graphics.Bitmap?,
    isGeneratingChat: Boolean,
    chatNotice: String?,
    activeStudioTool: com.example.ui.model.StudioTool?,
    activeGame: GameType?,
    studioState: com.example.ui.model.StudioUiState,
    strings: UiStrings,
    voiceWakeEnabled: Boolean,
    quickVoiceState: QuickVoiceUiState,
    onOpenDrawer: () -> Unit,
    onTriggerDirectVoiceAsk: () -> Unit,
    onToggleOverlaySpeak: () -> Unit,
    onOpenVoiceInChat: () -> Unit,
    onDismissVoiceOverlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        ActiveTabContent(
            activeTab = activeTab,
            viewModel = viewModel,
            messages = messages,
            inputText = inputText,
            attachedImage = attachedImage,
            isGeneratingChat = isGeneratingChat,
            chatNotice = chatNotice,
            activeStudioTool = activeStudioTool,
            activeGame = activeGame,
            studioState = studioState,
            strings = strings,
            onOpenDrawer = onOpenDrawer,
        )

        if (activeTab != AppTab.CHAT && !quickVoiceState.visible) {
            Surface(
                shape = CircleShape,
                border = if (voiceWakeEnabled) {
                    BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
                shadowElevation = 4.dp,
                color = androidx.compose.ui.graphics.Color.Transparent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 14.dp),
            ) {
                FloatingActionButton(
                    onClick = onTriggerDirectVoiceAsk,
                    shape = CircleShape,
                    containerColor = if (voiceWakeEnabled) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (voiceWakeEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("floating_ramu_voice_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = if (strings.isBengali) "Ramu Ai-কে বলুন" else "Ask Ramu Ai",
                    )
                }
            }
        }

        RamuVoiceOverlay(
            state = quickVoiceState,
            strings = strings,
            onAskAgain = onTriggerDirectVoiceAsk,
            onToggleSpeak = onToggleOverlaySpeak,
            onOpenInChat = onOpenVoiceInChat,
            onDismiss = onDismissVoiceOverlay,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ActiveTabContent(
    activeTab: AppTab,
    viewModel: AloViewModel,
    messages: List<com.example.ui.model.ChatUiMessage>,
    inputText: String,
    attachedImage: android.graphics.Bitmap?,
    isGeneratingChat: Boolean,
    chatNotice: String?,
    activeStudioTool: com.example.ui.model.StudioTool?,
    activeGame: GameType?,
    studioState: com.example.ui.model.StudioUiState,
    strings: UiStrings,
    onOpenDrawer: () -> Unit,
) {
    when (activeTab) {
        AppTab.CHAT -> {
            ChatScreen(
                messages = messages,
                inputText = inputText,
                attachedImage = attachedImage,
                isGenerating = isGeneratingChat,
                noticeMessage = chatNotice,
                strings = strings,
                onOpenDrawer = onOpenDrawer,
                onInputChange = viewModel::updateInputText,
                onSend = viewModel::sendMessage,
                onStop = viewModel::stopChatGeneration,
                onNewChat = viewModel::startNewChat,
                onStarterClick = viewModel::sendStarterPrompt,
                onAttachImageUri = viewModel::attachImageFromUri,
                onRemoveImage = viewModel::removeAttachedImage,
                onRetry = viewModel::retryLastMessage,
                onRegenerate = viewModel::regenerateLastReply,
                onNoticeShown = viewModel::clearChatNotice,
            )
        }
        AppTab.STUDIO -> {
            StudioScreen(
                activeTool = activeStudioTool,
                studioState = studioState,
                strings = strings,
                onOpenTool = viewModel::openStudioTool,
                onCloseTool = viewModel::closeStudioTool,
                onRunWriter = viewModel::runWriter,
                onRunTranslator = viewModel::runTranslator,
                onRunSummarizer = viewModel::runSummarizer,
                onRunQuiz = viewModel::runQuizMaker,
                onRunCodeHelper = viewModel::runCodeHelper,
                onSelectQuizAnswer = viewModel::selectQuizAnswer,
            )
        }
        AppTab.GAMES -> {
            GamesScreen(
                activeGame = activeGame,
                strings = strings,
                onOpenGame = viewModel::openGame,
                onCloseGame = viewModel::closeGame,
            )
        }
    }
}
