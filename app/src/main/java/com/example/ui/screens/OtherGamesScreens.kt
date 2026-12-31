package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.AiDifficulty
import com.example.games.ConnectFourEngine
import com.example.games.MemoryMatchEngine
import com.example.games.SlidingPuzzleEngine
import com.example.games.TicTacToeEngine
import com.example.ui.model.UiStrings
import kotlinx.coroutines.delay

@Composable
private fun DifficultyChips(
    selected: AiDifficulty,
    strings: UiStrings,
    onSelect: (AiDifficulty) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            AiDifficulty.EASY to strings.easy,
            AiDifficulty.MEDIUM to strings.medium,
            AiDifficulty.HARD to strings.hard,
        ).forEach { (diff, label) ->
            FilterChip(
                selected = selected == diff,
                onClick = { onSelect(diff) },
                label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun ScoreStrip(
    youLabel: String,
    youScore: Int,
    midLabel: String? = null,
    midScore: Int = 0,
    aiLabel: String,
    aiScore: Int,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScoreBadge(label = youLabel, value = youScore, color = MaterialTheme.colorScheme.primary)
            if (midLabel != null) {
                ScoreBadge(label = midLabel, value = midScore, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ScoreBadge(label = aiLabel, value = aiScore, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun ScoreBadge(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = color,
        )
    }
}

// -------------------- Tic-Tac-Toe --------------------

@Composable
fun TicTacToeGameScreen(
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
    var difficulty by remember { mutableStateOf(AiDifficulty.HARD) }
    var board by remember { mutableStateOf(List<Char?>(9) { null }) }
    var playerTurn by remember { mutableStateOf(true) }
    var youScore by remember { mutableIntStateOf(0) }
    var aiScore by remember { mutableIntStateOf(0) }
    var drawScore by remember { mutableIntStateOf(0) }

    val winLine = remember(board) { TicTacToeEngine.winningLine(board) }
    val winner = remember(board) { TicTacToeEngine.winner(board) }
    val isDraw = remember(board) { TicTacToeEngine.isDraw(board) }
    val gameOver = winner != null || isDraw

    LaunchedEffect(playerTurn, board) {
        if (!playerTurn && !gameOver) {
            delay(280)
            val aiIdx = TicTacToeEngine.chooseAiMove(board, difficulty)
            if (aiIdx >= 0) {
                val next = board.toMutableList().apply { this[aiIdx] = 'O' }
                board = next
                val w = TicTacToeEngine.winner(next)
                if (w == 'O') aiScore++ else if (TicTacToeEngine.isDraw(next)) drawScore++
                playerTurn = true
            }
        }
    }

    val statusText = when {
        winner == 'X' -> strings.youWin
        winner == 'O' -> strings.aiWins
        isDraw -> strings.drawGame
        playerTurn -> strings.yourTurn
        else -> strings.aiThinking
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 500.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DifficultyChips(difficulty, strings) { difficulty = it }
            ScoreStrip(strings.youLabel, youScore, strings.drawLabel, drawScore, strings.aiLabel, aiScore)
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = if (gameOver) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(horizontal = 8.dp),
            ) {
                for (r in 0..2) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            val mark = board[idx]
                            val isWinCell = winLine?.contains(idx) == true
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isWinCell) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLowest
                                },
                                border = BorderStroke(
                                    width = if (isWinCell) 2.dp else 1.dp,
                                    color = if (isWinCell) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable(enabled = playerTurn && !gameOver && mark == null) {
                                        val next = board.toMutableList().apply { this[idx] = 'X' }
                                        board = next
                                        val w = TicTacToeEngine.winner(next)
                                        if (w == 'X') youScore++ else if (TicTacToeEngine.isDraw(next)) drawScore++
                                        playerTurn = false
                                    }
                                    .testTag("ttt_cell_$idx"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (mark != null) {
                                        Text(
                                            text = mark.toString(),
                                            fontSize = 42.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (mark == 'X') {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.secondary
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    board = List(9) { null }
                    playerTurn = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.newGame)
            }
        }
    }
}

// -------------------- Connect Four --------------------

@Composable
fun ConnectFourGameScreen(
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
    var difficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
    var board by remember { mutableStateOf(ConnectFourEngine.emptyBoard()) }
    var playerTurn by remember { mutableStateOf(true) }
    var youScore by remember { mutableIntStateOf(0) }
    var aiScore by remember { mutableIntStateOf(0) }

    val winCells = remember(board) { ConnectFourEngine.winningCells(board) }
    val winner = remember(board) { ConnectFourEngine.winner(board) }
    val isDraw = remember(board) { ConnectFourEngine.isDraw(board) }
    val gameOver = winner != 0 || isDraw

    LaunchedEffect(playerTurn, board) {
        if (!playerTurn && !gameOver) {
            delay(320)
            val col = ConnectFourEngine.chooseAiColumn(board, difficulty)
            if (col >= 0) {
                val next = ConnectFourEngine.applyDrop(board, col, 2)
                board = next
                if (ConnectFourEngine.winner(next) == 2) aiScore++
                playerTurn = true
            }
        }
    }

    val statusText = when {
        winner == 1 -> strings.youWin
        winner == 2 -> strings.aiWins
        isDraw -> strings.drawGame
        playerTurn -> strings.yourTurn
        else -> strings.aiThinking
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DifficultyChips(difficulty, strings) { difficulty = it }
            ScoreStrip(strings.youLabel, youScore, aiLabel = strings.aiLabel, aiScore = aiScore)
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = if (gameOver) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
            )

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFF0F4C5C),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(7f / 6f)
                    .padding(2.dp),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                ) {
                    for (r in 0 until ConnectFourEngine.ROWS) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            for (c in 0 until ConnectFourEngine.COLS) {
                                val cell = board[r][c]
                                val isWin = winCells.contains(r to c)
                                val discColor = when (cell) {
                                    1 -> Color(0xFF6CD4E0) // You (teal glow)
                                    2 -> Color(0xFFF5A266) // Ramu Ai (warm amber)
                                    else -> Color(0xFFFBF8F3).copy(alpha = 0.22f)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(CircleShape)
                                        .background(discColor)
                                        .then(
                                            if (isWin) {
                                                Modifier
                                                    .padding(1.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.25f))
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .clickable(
                                            enabled = playerTurn && !gameOver && ConnectFourEngine.dropRow(board, c) >= 0,
                                        ) {
                                            val next = ConnectFourEngine.applyDrop(board, c, 1)
                                            board = next
                                            if (ConnectFourEngine.winner(next) == 1) youScore++
                                            playerTurn = false
                                        },
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    board = ConnectFourEngine.emptyBoard()
                    playerTurn = true
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.newGame)
            }
        }
    }
}

// -------------------- Sliding Puzzle --------------------

@Composable
fun SlidingPuzzleGameScreen(
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
    var gridSize by remember { mutableIntStateOf(3) }
    var board by remember { mutableStateOf(SlidingPuzzleEngine.shuffle(3)) }
    var moves by remember { mutableIntStateOf(0) }
    var hintIndex by remember { mutableStateOf<Int?>(null) }

    val isSolved = remember(board, gridSize) { board == SlidingPuzzleEngine.solved(gridSize) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(3 to "3×3 (8)", 4 to "4×4 (15)").forEach { (sz, label) ->
                    FilterChip(
                        selected = gridSize == sz,
                        onClick = {
                            gridSize = sz
                            board = SlidingPuzzleEngine.shuffle(sz)
                            moves = 0
                            hintIndex = null
                        },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isSolved) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isSolved) strings.solvedLabel else "${strings.movesLabel}: $moves",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp),
                ) {
                    for (r in 0 until gridSize) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        ) {
                            for (c in 0 until gridSize) {
                                val idx = r * gridSize + c
                                val num = board[idx]
                                val isHint = hintIndex == idx
                                if (num == 0) {
                                    Box(modifier = Modifier.weight(1f).fillMaxSize())
                                } else {
                                    val inPlace = num == idx + 1
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = when {
                                            isHint -> MaterialTheme.colorScheme.secondaryContainer
                                            inPlace -> MaterialTheme.colorScheme.primaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceContainerLowest
                                        },
                                        border = BorderStroke(
                                            width = if (isHint) 2.dp else 1.dp,
                                            color = if (isHint) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clickable(enabled = !isSolved) {
                                                val next = SlidingPuzzleEngine.tapTile(board, gridSize, idx)
                                                if (next != board) {
                                                    board = next
                                                    moves++
                                                    hintIndex = null
                                                }
                                            },
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = num.toString(),
                                                fontSize = if (gridSize == 3) 32.sp else 24.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (inPlace) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { hintIndex = SlidingPuzzleEngine.hintMove(board, gridSize) },
                    enabled = !isSolved,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.hint)
                }
                Button(
                    onClick = {
                        board = SlidingPuzzleEngine.shuffle(gridSize)
                        moves = 0
                        hintIndex = null
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.newGame)
                }
            }
        }
    }
}

// -------------------- Memory Match (AI vs Human) --------------------

@Composable
fun MemoryMatchGameScreen(
    strings: UiStrings,
    modifier: Modifier = Modifier,
) {
    var difficulty by remember { mutableStateOf(AiDifficulty.MEDIUM) }
    var deck by remember { mutableStateOf(MemoryMatchEngine.newDeck()) }
    var aiMemory by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var firstFlip by remember { mutableStateOf<Int?>(null) }
    var isPlayerTurn by remember { mutableStateOf(true) }
    var isResolving by remember { mutableStateOf(false) }
    var youScore by remember { mutableIntStateOf(0) }
    var aiScore by remember { mutableIntStateOf(0) }

    val gameOver = remember(deck) { deck.all { it.isMatched } }

    LaunchedEffect(isPlayerTurn, gameOver, isResolving) {
        if (!isPlayerTurn && !gameOver && !isResolving) {
            isResolving = true
            delay(500)
            val pair = MemoryMatchEngine.chooseAiPair(deck, aiMemory, difficulty)
            if (pair != null) {
                val (a, b) = pair
                deck = deck.map { if (it.id == a) it.copy(isFaceUp = true) else it }
                aiMemory = aiMemory + (a to deck[a].symbol)
                delay(420)
                deck = deck.map { if (it.id == b) it.copy(isFaceUp = true) else it }
                aiMemory = aiMemory + (b to deck[b].symbol)
                delay(700)
                if (deck[a].symbol == deck[b].symbol) {
                    deck = deck.map { if (it.id == a || it.id == b) it.copy(isMatched = true, isFaceUp = true) else it }
                    aiScore++
                    // AI keeps turn on a match!
                } else {
                    deck = deck.map { if (it.id == a || it.id == b) it.copy(isFaceUp = false) else it }
                    isPlayerTurn = true
                }
            }
            isResolving = false
        }
    }

    val statusText = when {
        gameOver && youScore > aiScore -> strings.youWin
        gameOver && aiScore > youScore -> strings.aiWins
        gameOver -> strings.drawGame
        isPlayerTurn -> strings.yourTurn
        else -> strings.aiThinking
    }

    // Trigger pair resolution for human second flip
    var pendingHumanPair by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(pendingHumanPair) {
        val pair = pendingHumanPair ?: return@LaunchedEffect
        isResolving = true
        val (a, b) = pair
        delay(650)
        if (deck[a].symbol == deck[b].symbol) {
            deck = deck.map { if (it.id == a || it.id == b) it.copy(isMatched = true, isFaceUp = true) else it }
            youScore++
        } else {
            deck = deck.map { if (it.id == a || it.id == b) it.copy(isFaceUp = false) else it }
            isPlayerTurn = false
        }
        pendingHumanPair = null
        isResolving = false
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DifficultyChips(difficulty, strings) { difficulty = it }
            ScoreStrip(strings.youLabel, youScore, aiLabel = strings.aiLabel, aiScore = aiScore)
            Text(
                text = statusText,
                style = MaterialTheme.typography.titleMedium,
                color = if (gameOver) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onBackground,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            ) {
                for (r in 0..3) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                        for (c in 0..3) {
                            val card = deck[r * 4 + c]
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    card.isMatched -> MaterialTheme.colorScheme.primaryContainer
                                    card.isFaceUp -> MaterialTheme.colorScheme.surfaceContainerLowest
                                    else -> MaterialTheme.colorScheme.primary
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (card.isFaceUp || card.isMatched) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    } else {
                                        Color.Transparent
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clickable(enabled = isPlayerTurn && !isResolving && !gameOver && !card.isFaceUp && !card.isMatched) {
                                        deck = deck.map { if (it.id == card.id) it.copy(isFaceUp = true) else it }
                                        aiMemory = aiMemory + (card.id to card.symbol)
                                        val first = firstFlip
                                        if (first == null) {
                                            firstFlip = card.id
                                        } else {
                                            firstFlip = null
                                            pendingHumanPair = first to card.id
                                        }
                                    },
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (card.isFaceUp || card.isMatched) card.symbol else "?",
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    deck = MemoryMatchEngine.newDeck()
                    aiMemory = emptyMap()
                    firstFlip = null
                    pendingHumanPair = null
                    isResolving = false
                    isPlayerTurn = true
                    youScore = 0
                    aiScore = 0
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(strings.newGame)
            }
        }
    }
}
