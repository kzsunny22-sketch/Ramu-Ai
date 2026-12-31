package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Grid3x3
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.model.GameType
import com.example.ui.model.UiStrings

@Composable
fun GamesScreen(
    activeGame: GameType?,
    strings: UiStrings,
    onOpenGame: (GameType) -> Unit,
    onCloseGame: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (activeGame != null) {
        BackHandler(onBack = onCloseGame)
        Column(modifier = modifier.fillMaxSize()) {
            val gameTitle = when (activeGame) {
                GameType.CHESS -> strings.gameChessTitle
                GameType.TIC_TAC_TOE -> strings.gameTicTacToeTitle
                GameType.CONNECT_FOUR -> strings.gameConnectFourTitle
                GameType.SLIDING_PUZZLE -> strings.gamePuzzleTitle
                GameType.MEMORY_MATCH -> strings.gameMemoryTitle
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onCloseGame,
                    modifier = Modifier.testTag("game_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.back,
                    )
                }
                Text(
                    text = gameTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.padding(end = 12.dp),
                ) {
                    Text(
                        text = strings.aiVsHumanBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant),
            )

            when (activeGame) {
                GameType.CHESS -> ChessGameScreen(strings = strings, modifier = Modifier.weight(1f))
                GameType.TIC_TAC_TOE -> TicTacToeGameScreen(strings = strings, modifier = Modifier.weight(1f))
                GameType.CONNECT_FOUR -> ConnectFourGameScreen(strings = strings, modifier = Modifier.weight(1f))
                GameType.SLIDING_PUZZLE -> SlidingPuzzleGameScreen(strings = strings, modifier = Modifier.weight(1f))
                GameType.MEMORY_MATCH -> MemoryMatchGameScreen(strings = strings, modifier = Modifier.weight(1f))
            }
        }
    } else {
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
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    Text(
                        text = strings.gamesTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.gamesSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                GameHubCard(
                    icon = Icons.Outlined.SportsEsports,
                    title = strings.gameChessTitle,
                    description = strings.gameChessDesc,
                    badge = strings.aiVsHumanBadge,
                    accentBg = MaterialTheme.colorScheme.primaryContainer,
                    accentFg = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenGame(GameType.CHESS) },
                    modifier = Modifier.testTag("game_card_chess"),
                )
                GameHubCard(
                    icon = Icons.Outlined.Grid3x3,
                    title = strings.gameTicTacToeTitle,
                    description = strings.gameTicTacToeDesc,
                    badge = strings.aiVsHumanBadge,
                    accentBg = MaterialTheme.colorScheme.secondaryContainer,
                    accentFg = MaterialTheme.colorScheme.secondary,
                    onClick = { onOpenGame(GameType.TIC_TAC_TOE) },
                    modifier = Modifier.testTag("game_card_tictactoe"),
                )
                GameHubCard(
                    icon = Icons.Outlined.GridOn,
                    title = strings.gameConnectFourTitle,
                    description = strings.gameConnectFourDesc,
                    badge = strings.aiVsHumanBadge,
                    accentBg = MaterialTheme.colorScheme.tertiaryContainer,
                    accentFg = MaterialTheme.colorScheme.tertiary,
                    onClick = { onOpenGame(GameType.CONNECT_FOUR) },
                    modifier = Modifier.testTag("game_card_connect4"),
                )
                GameHubCard(
                    icon = Icons.Outlined.Extension,
                    title = strings.gamePuzzleTitle,
                    description = strings.gamePuzzleDesc,
                    badge = strings.hint,
                    accentBg = MaterialTheme.colorScheme.primaryContainer,
                    accentFg = MaterialTheme.colorScheme.primary,
                    onClick = { onOpenGame(GameType.SLIDING_PUZZLE) },
                    modifier = Modifier.testTag("game_card_puzzle"),
                )
                GameHubCard(
                    icon = Icons.Outlined.Psychology,
                    title = strings.gameMemoryTitle,
                    description = strings.gameMemoryDesc,
                    badge = strings.aiVsHumanBadge,
                    accentBg = MaterialTheme.colorScheme.secondaryContainer,
                    accentFg = MaterialTheme.colorScheme.secondary,
                    onClick = { onOpenGame(GameType.MEMORY_MATCH) },
                    modifier = Modifier.testTag("game_card_memory"),
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun GameHubCard(
    icon: ImageVector,
    title: String,
    description: String,
    badge: String,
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
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentFg,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = accentBg.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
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
