package com.example.games

import kotlin.math.abs
import kotlin.random.Random

// -------------------- Tic-Tac-Toe --------------------

object TicTacToeEngine {
    val winLines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6),
    )

    fun winningLine(board: List<Char?>): List<Int>? =
        winLines.firstOrNull { line ->
            val a = board[line[0]]
            a != null && a == board[line[1]] && a == board[line[2]]
        }

    fun winner(board: List<Char?>): Char? = winningLine(board)?.let { board[it[0]] }

    fun isDraw(board: List<Char?>): Boolean = winner(board) == null && board.none { it == null }

    fun chooseAiMove(board: List<Char?>, difficulty: AiDifficulty): Int {
        val empty = board.indices.filter { board[it] == null }
        if (empty.isEmpty()) return -1
        if (difficulty == AiDifficulty.EASY) {
            return empty.random()
        }
        if (difficulty == AiDifficulty.MEDIUM && Random.nextFloat() < 0.4f) {
            return empty.random()
        }
        var bestScore = Int.MIN_VALUE
        var bestMove = empty.first()
        val mutable = board.toMutableList()
        for (idx in empty) {
            mutable[idx] = 'O'
            val score = minimax(mutable, isMaximizing = false, depth = 0)
            mutable[idx] = null
            if (score > bestScore) {
                bestScore = score
                bestMove = idx
            }
        }
        return bestMove
    }

    private fun minimax(board: MutableList<Char?>, isMaximizing: Boolean, depth: Int): Int {
        when (winner(board)) {
            'O' -> return 10 - depth
            'X' -> return depth - 10
        }
        if (board.none { it == null }) return 0
        var best = if (isMaximizing) Int.MIN_VALUE else Int.MAX_VALUE
        for (i in 0..8) {
            if (board[i] != null) continue
            board[i] = if (isMaximizing) 'O' else 'X'
            val score = minimax(board, !isMaximizing, depth + 1)
            board[i] = null
            best = if (isMaximizing) maxOf(best, score) else minOf(best, score)
        }
        return best
    }
}

// -------------------- Connect Four --------------------

object ConnectFourEngine {
    const val ROWS = 6
    const val COLS = 7

    fun emptyBoard(): List<List<Int>> = List(ROWS) { List(COLS) { 0 } } // 0=empty, 1=Human, 2=AI

    fun dropRow(board: List<List<Int>>, col: Int): Int {
        for (r in ROWS - 1 downTo 0) {
            if (board[r][col] == 0) return r
        }
        return -1
    }

    fun applyDrop(board: List<List<Int>>, col: Int, player: Int): List<List<Int>> {
        val row = dropRow(board, col)
        if (row < 0) return board
        return board.mapIndexed { r, cols ->
            if (r == row) cols.mapIndexed { c, v -> if (c == col) player else v } else cols
        }
    }

    fun winningCells(board: List<List<Int>>): Set<Pair<Int, Int>> {
        val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                val p = board[r][c]
                if (p == 0) continue
                for ((dr, dc) in dirs) {
                    val cells = (0..3).map { k -> r + dr * k to c + dc * k }
                    if (cells.all { (rr, cc) -> rr in 0 until ROWS && cc in 0 until COLS && board[rr][cc] == p }) {
                        return cells.toSet()
                    }
                }
            }
        }
        return emptySet()
    }

    fun winner(board: List<List<Int>>): Int {
        val win = winningCells(board)
        if (win.isEmpty()) return 0
        val (r, c) = win.first()
        return board[r][c]
    }

    fun isDraw(board: List<List<Int>>): Boolean =
        winner(board) == 0 && (0 until COLS).all { dropRow(board, it) < 0 }

    fun chooseAiColumn(board: List<List<Int>>, difficulty: AiDifficulty): Int {
        val validCols = (0 until COLS).filter { dropRow(board, it) >= 0 }
        if (validCols.isEmpty()) return -1
        // Always take immediate win or block immediate threat on Medium/Hard.
        if (difficulty != AiDifficulty.EASY) {
            for (c in validCols) {
                if (winner(applyDrop(board, c, 2)) == 2) return c
            }
            for (c in validCols) {
                if (winner(applyDrop(board, c, 1)) == 1) return c
            }
        }
        if (difficulty == AiDifficulty.EASY) {
            return validCols.random()
        }
        val depth = if (difficulty == AiDifficulty.HARD) 3 else 1
        var bestScore = Int.MIN_VALUE
        var bestCol = validCols.first()
        val ordered = validCols.sortedBy { abs(it - 3) }
        for (c in ordered) {
            val next = applyDrop(board, c, 2)
            val score = minimax(next, depth - 1, false, Int.MIN_VALUE / 2, Int.MAX_VALUE / 2)
            if (score > bestScore) {
                bestScore = score
                bestCol = c
            }
        }
        return bestCol
    }

    private fun minimax(
        board: List<List<Int>>,
        depth: Int,
        maximizing: Boolean,
        alphaInit: Int,
        betaInit: Int,
    ): Int {
        val w = winner(board)
        if (w == 2) return 10_000 + depth
        if (w == 1) return -10_000 - depth
        val validCols = (0 until COLS).filter { dropRow(board, it) >= 0 }
        if (depth == 0 || validCols.isEmpty()) return scoreBoard(board)

        var alpha = alphaInit
        var beta = betaInit
        val ordered = validCols.sortedBy { abs(it - 3) }
        if (maximizing) {
            var best = Int.MIN_VALUE / 2
            for (c in ordered) {
                val score = minimax(applyDrop(board, c, 2), depth - 1, false, alpha, beta)
                best = maxOf(best, score)
                alpha = maxOf(alpha, score)
                if (alpha >= beta) break
            }
            return best
        } else {
            var best = Int.MAX_VALUE / 2
            for (c in ordered) {
                val score = minimax(applyDrop(board, c, 1), depth - 1, true, alpha, beta)
                best = minOf(best, score)
                beta = minOf(beta, score)
                if (alpha >= beta) break
            }
            return best
        }
    }

    private fun scoreBoard(board: List<List<Int>>): Int {
        var score = 0
        // Prefer center column
        for (r in 0 until ROWS) {
            if (board[r][3] == 2) score += 4
            if (board[r][3] == 1) score -= 4
        }
        val dirs = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                for ((dr, dc) in dirs) {
                    val cells = (0..3).map { k -> r + dr * k to c + dc * k }
                    if (cells.any { (rr, cc) -> rr !in 0 until ROWS || cc !in 0 until COLS }) continue
                    val vals = cells.map { (rr, cc) -> board[rr][cc] }
                    val aiCount = vals.count { it == 2 }
                    val humCount = vals.count { it == 1 }
                    if (aiCount > 0 && humCount == 0) {
                        score += when (aiCount) { 3 -> 60; 2 -> 12; else -> 1 }
                    } else if (humCount > 0 && aiCount == 0) {
                        score -= when (humCount) { 3 -> 65; 2 -> 12; else -> 1 }
                    }
                }
            }
        }
        return score
    }
}

// -------------------- Sliding Puzzle --------------------

object SlidingPuzzleEngine {
    fun solved(size: Int): List<Int> = (1 until size * size).toList() + 0

    fun shuffle(size: Int, steps: Int = if (size == 3) 45 else 85): List<Int> {
        val board = solved(size).toMutableList()
        var lastBlank = -1
        repeat(steps) {
            val blank = board.indexOf(0)
            val neighbors = movableIndices(board, size).filter { it != lastBlank }
            val pick = if (neighbors.isNotEmpty()) neighbors.random() else movableIndices(board, size).random()
            lastBlank = blank
            board[blank] = board[pick]
            board[pick] = 0
        }
        return if (board == solved(size)) shuffle(size, steps + 10) else board
    }

    fun movableIndices(board: List<Int>, size: Int): List<Int> {
        val blank = board.indexOf(0)
        val br = blank / size
        val bc = blank % size
        val list = mutableListOf<Int>()
        if (br > 0) list.add((br - 1) * size + bc)
        if (br < size - 1) list.add((br + 1) * size + bc)
        if (bc > 0) list.add(br * size + (bc - 1))
        if (bc < size - 1) list.add(br * size + (bc + 1))
        return list
    }

    fun tapTile(board: List<Int>, size: Int, index: Int): List<Int> {
        val blank = board.indexOf(0)
        if (index !in movableIndices(board, size)) return board
        return board.toMutableList().apply {
            this[blank] = this[index]
            this[index] = 0
        }
    }

    /** Returns the neighbor tile index that best reduces Manhattan distance toward solved state. */
    fun hintMove(board: List<Int>, size: Int): Int? {
        val neighbors = movableIndices(board, size)
        if (neighbors.isEmpty()) return null
        return neighbors.minByOrNull { idx ->
            val next = tapTile(board, size, idx)
            manhattan(next, size)
        }
    }

    private fun manhattan(board: List<Int>, size: Int): Int {
        var total = 0
        for (i in board.indices) {
            val v = board[i]
            if (v == 0) continue
            val target = v - 1
            total += abs(i / size - target / size) + abs(i % size - target % size)
        }
        return total
    }
}

// -------------------- Memory Match AI --------------------

data class MemoryCard(
    val id: Int,
    val symbol: String,
    val isFaceUp: Boolean = false,
    val isMatched: Boolean = false,
)

object MemoryMatchEngine {
    private val symbols = listOf("🌟", "🚀", "🎯", "🔥", "💎", "🎵", "🌙", "🍀")

    fun newDeck(): List<MemoryCard> =
        (symbols + symbols)
            .shuffled()
            .mapIndexed { idx, sym -> MemoryCard(id = idx, symbol = sym) }

    /**
     * AI picks a pair using its remembered map of seen card positions (scaled by difficulty).
     */
    fun chooseAiPair(
        deck: List<MemoryCard>,
        memory: Map<Int, String>,
        difficulty: AiDifficulty,
    ): Pair<Int, Int>? {
        val hidden = deck.filter { !it.isMatched && !it.isFaceUp }.map { it.id }
        if (hidden.size < 2) return null

        val useMemoryChance = when (difficulty) {
            AiDifficulty.EASY -> 0.25f
            AiDifficulty.MEDIUM -> 0.65f
            AiDifficulty.HARD -> 0.95f
        }
        if (Random.nextFloat() < useMemoryChance) {
            val bySymbol = hidden
                .mapNotNull { id -> memory[id]?.let { sym -> sym to id } }
                .groupBy({ it.first }, { it.second })
            val knownPair = bySymbol.values.firstOrNull { it.size >= 2 }
            if (knownPair != null) {
                return knownPair[0] to knownPair[1]
            }
        }
        val first = hidden.random()
        val knownMatch = if (Random.nextFloat() < useMemoryChance) {
            val sym = memory[first]
            if (sym != null) {
                hidden.firstOrNull { it != first && memory[it] == sym }
            } else {
                null
            }
        } else {
            null
        }
        val second = knownMatch ?: hidden.filter { it != first }.random()
        return first to second
    }
}
