package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.DrawerValue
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.components.AloAvatar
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

    val strings = remember(uiLanguage) { uiStringsFor(uiLanguage) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val openDrawer: () -> Unit = {
        scope.launch { drawerState.open() }
    }
    val closeDrawer: () -> Unit = {
        scope.launch { drawerState.close() }
    }

    if (drawerState.isOpen) {
        BackHandler { closeDrawer() }
    } else if (
        activeTab != AppTab.CHAT &&
        !(activeTab == AppTab.STUDIO && activeStudioTool != null) &&
        !(activeTab == AppTab.GAMES && activeGame != null)
    ) {
        BackHandler { viewModel.selectTab(AppTab.CHAT) }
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

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .imePadding(),
                        ) {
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
                                onOpenDrawer = openDrawer,
                            )
                        }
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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding(),
                    ) {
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
                            onOpenDrawer = openDrawer,
                        )
                    }
                }
            }
        }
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
