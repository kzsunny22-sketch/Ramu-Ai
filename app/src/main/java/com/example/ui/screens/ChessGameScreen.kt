package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.AiDifficulty
import com.example.games.ChessEngine
import com.example.games.ChessMove
import com.example.games.ChessStatus
import com.example.games.PieceColor
import com.example.games.PieceType
import com.example.ui.model.UiStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun ChessGameScreen(
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
    var difficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
    var state by remember { mutableStateOf(ChessEngine.initialState()) }
    var selectedSquare by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var legalTargets by remember { mutableStateOf<List<ChessMove>>(emptyList()) }
    var isAiThinking by remember { mutableStateOf(false) }

    val gameOver = state.status == ChessStatus.CHECKMATE_WHITE_WINS ||
        state.status == ChessStatus.CHECKMATE_BLACK_WINS ||
        state.status == ChessStatus.STALEMATE

    LaunchedEffect(state.turn, state.moveCount, difficulty) {
        if (state.turn == PieceColor.BLACK && !gameOver) {
            isAiThinking = true
            delay(280)
            val snapshot = state
            val aiMove = withContext(Dispatchers.Default) {
                ChessEngine.chooseAiMove(snapshot, difficulty)
            }
            if (aiMove != null && state === snapshot) {
                state = ChessEngine.applyMove(snapshot, aiMove)
            }
            isAiThinking = false
        }
    }

    val statusText = when (state.status) {
        ChessStatus.CHECKMATE_WHITE_WINS -> strings.checkmateYouWin
        ChessStatus.CHECKMATE_BLACK_WINS -> strings.checkmateAiWins
        ChessStatus.STALEMATE -> strings.stalemateLabel
        ChessStatus.CHECK -> if (state.turn == PieceColor.WHITE) {
            "${strings.checkLabel} ${strings.yourTurn}"
        } else {
            "${strings.checkLabel} ${strings.aiThinking}"
        }
        ChessStatus.PLAYING -> if (state.turn == PieceColor.WHITE) strings.yourTurn else strings.aiThinking
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    AiDifficulty.EASY to strings.easy,
                    AiDifficulty.MEDIUM to strings.medium,
                    AiDifficulty.HARD to strings.hard,
                ).forEach { (diff, label) ->
                    FilterChip(
                        selected = difficulty == diff,
                        onClick = { difficulty = diff },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (gameOver) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (isAiThinking) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = "${strings.movesLabel}: ${state.moveCount}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Captured by AI (white pieces lost)
            if (state.capturedByBlack.isNotEmpty()) {
                Text(
                    text = "${strings.aiLabel}: ${state.capturedByBlack.joinToString(" ") { it.symbol }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // 8x8 Chess board
            val lightSquare = Color(0xFFF3ECE1)
            val darkSquare = Color(0xFF3E7280)
            val selectedColor = Color(0xFFF5A266).copy(alpha = 0.72f)
            val lastMoveColor = Color(0xFF7BC8D2).copy(alpha = 0.45f)
            val checkColor = Color(0xFFD94A38).copy(alpha = 0.78f)

            Surface(
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .testTag("chess_board"),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0..7) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            for (c in 0..7) {
                                val piece = state.board[r][c]
                                val isLight = (r + c) % 2 == 0
                                val isSelected = selectedSquare == (r to c)
                                val moveMatch = legalTargets.firstOrNull { it.toRow == r && it.toCol == c }
                                val isLastMove = state.lastMove?.let {
                                    (it.fromRow == r && it.fromCol == c) || (it.toRow == r && it.toCol == c)
                                } ?: false
                                val isKingInCheck = state.status == ChessStatus.CHECK &&
                                    piece?.type == PieceType.KING &&
                                    piece.color == state.turn

                                val baseBg = if (isLight) lightSquare else darkSquare
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .background(baseBg)
                                        .then(
                                            when {
                                                isKingInCheck -> Modifier.background(checkColor)
                                                isSelected -> Modifier.background(selectedColor)
                                                isLastMove -> Modifier.background(lastMoveColor)
                                                else -> Modifier
                                            },
                                        )
                                        .clickable(enabled = !isAiThinking && !gameOver && state.turn == PieceColor.WHITE) {
                                            if (moveMatch != null) {
                                                state = ChessEngine.applyMove(state, moveMatch)
                                                selectedSquare = null
                                                legalTargets = emptyList()
                                            } else if (piece != null && piece.color == PieceColor.WHITE) {
                                                selectedSquare = r to c
                                                legalTargets = ChessEngine.legalMovesFrom(state, r, c)
                                            } else {
                                                selectedSquare = null
                                                legalTargets = emptyList()
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (moveMatch != null && piece == null) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF0F4C5C).copy(alpha = 0.45f)),
                                        )
                                    } else if (moveMatch != null && piece != null) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(3.dp)
                                                .border(2.5.dp, Color(0xFFD96B27), CircleShape),
                                        )
                                    }
                                    if (piece != null) {
                                        Text(
                                            text = piece.symbol,
                                            fontSize = 27.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = if (piece.color == PieceColor.WHITE) {
                                                Color(0xFF1A252B)
                                            } else {
                                                Color(0xFF0B1418)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Captured by player (black pieces captured)
            if (state.capturedByWhite.isNotEmpty()) {
                Text(
                    text = "${strings.youLabel}: ${state.capturedByWhite.joinToString(" ") { it.symbol }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedButton(
                    onClick = {
                        state = ChessEngine.undoLastTurn(state)
                        selectedSquare = null
                        legalTargets = emptyList()
                    },
                    enabled = state.history.isNotEmpty() && !isAiThinking,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("chess_undo_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.undo)
                }
                Button(
                    onClick = {
                        state = ChessEngine.initialState()
                        selectedSquare = null
                        legalTargets = emptyList()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("chess_new_game_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.newGame)
                }
            }
        }
    }
}
