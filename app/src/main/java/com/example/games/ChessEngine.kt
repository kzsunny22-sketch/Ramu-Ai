package com.example.games

import kotlin.math.abs
import kotlin.random.Random

enum class PieceColor {
    WHITE,
    BLACK;

    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType {
    KING,
    QUEEN,
    ROOK,
    BISHOP,
    KNIGHT,
    PAWN,
}

data class ChessPiece(
    val type: PieceType,
    val color: PieceColor,
) {
    val symbol: String
        get() = when (color) {
            PieceColor.WHITE -> when (type) {
                PieceType.KING -> "♔"
                PieceType.QUEEN -> "♕"
                PieceType.ROOK -> "♖"
                PieceType.BISHOP -> "♗"
                PieceType.KNIGHT -> "♘"
                PieceType.PAWN -> "♙"
            }
            PieceColor.BLACK -> when (type) {
                PieceType.KING -> "♚"
                PieceType.QUEEN -> "♛"
                PieceType.ROOK -> "♜"
                PieceType.BISHOP -> "♝"
                PieceType.KNIGHT -> "♞"
                PieceType.PAWN -> "♟"
            }
        }
}

data class ChessMove(
    val fromRow: Int,
    val fromCol: Int,
    val toRow: Int,
    val toCol: Int,
    val promoted: Boolean = false,
)

enum class ChessStatus {
    PLAYING,
    CHECK,
    CHECKMATE_WHITE_WINS,
    CHECKMATE_BLACK_WINS,
    STALEMATE,
}

enum class AiDifficulty {
    EASY,
    MEDIUM,
    HARD,
}

data class ChessState(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val lastMove: ChessMove? = null,
    val capturedByWhite: List<ChessPiece> = emptyList(),
    val capturedByBlack: List<ChessPiece> = emptyList(),
    val status: ChessStatus = ChessStatus.PLAYING,
    val moveCount: Int = 0,
    val history: List<ChessSnapshot> = emptyList(),
)

data class ChessSnapshot(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor,
    val lastMove: ChessMove?,
    val capturedByWhite: List<ChessPiece>,
    val capturedByBlack: List<ChessPiece>,
    val moveCount: Int,
)

object ChessEngine {

    private val materialValues = mapOf(
        PieceType.PAWN to 100,
        PieceType.KNIGHT to 320,
        PieceType.BISHOP to 330,
        PieceType.ROOK to 500,
        PieceType.QUEEN to 900,
        PieceType.KING to 20_000,
    )

    private val pawnCenterBonus = arrayOf(
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
        intArrayOf(50, 50, 50, 50, 50, 50, 50, 50),
        intArrayOf(10, 10, 20, 30, 30, 20, 10, 10),
        intArrayOf(5, 5, 10, 25, 25, 10, 5, 5),
        intArrayOf(0, 0, 0, 20, 20, 0, 0, 0),
        intArrayOf(5, -5, -10, 0, 0, -10, -5, 5),
        intArrayOf(5, 10, 10, -20, -20, 10, 10, 5),
        intArrayOf(0, 0, 0, 0, 0, 0, 0, 0),
    )

    fun initialState(): ChessState {
        val backRank = listOf(
            PieceType.ROOK,
            PieceType.KNIGHT,
            PieceType.BISHOP,
            PieceType.QUEEN,
            PieceType.KING,
            PieceType.BISHOP,
            PieceType.KNIGHT,
            PieceType.ROOK,
        )
        val board = MutableList(8) { row ->
            MutableList<ChessPiece?>(8) { col ->
                when (row) {
                    0 -> ChessPiece(backRank[col], PieceColor.BLACK)
                    1 -> ChessPiece(PieceType.PAWN, PieceColor.BLACK)
                    6 -> ChessPiece(PieceType.PAWN, PieceColor.WHITE)
                    7 -> ChessPiece(backRank[col], PieceColor.WHITE)
                    else -> null
                }
            }
        }
        return ChessState(board = board)
    }

    fun legalMovesFrom(state: ChessState, row: Int, col: Int): List<ChessMove> {
        val piece = state.board[row][col] ?: return emptyList()
        if (piece.color != state.turn) return emptyList()
        return pseudoMovesForPiece(state.board, row, col, piece)
            .filter { move ->
                val nextBoard = applyMoveToBoard(state.board, move)
                !isKingInCheck(nextBoard, piece.color)
            }
    }

    fun allLegalMoves(board: List<List<ChessPiece?>>, color: PieceColor): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.color != color) continue
                pseudoMovesForPiece(board, r, c, p).forEach { move ->
                    val next = applyMoveToBoard(board, move)
                    if (!isKingInCheck(next, color)) {
                        moves.add(move)
                    }
                }
            }
        }
        return moves
    }

    fun applyMove(state: ChessState, move: ChessMove): ChessState {
        val captured = state.board[move.toRow][move.toCol]
        val nextBoard = applyMoveToBoard(state.board, move)
        val nextTurn = state.turn.opposite()
        val capWhite = if (captured != null && state.turn == PieceColor.WHITE) {
            state.capturedByWhite + captured
        } else {
            state.capturedByWhite
        }
        val capBlack = if (captured != null && state.turn == PieceColor.BLACK) {
            state.capturedByBlack + captured
        } else {
            state.capturedByBlack
        }
        val snapshot = ChessSnapshot(
            board = state.board,
            turn = state.turn,
            lastMove = state.lastMove,
            capturedByWhite = state.capturedByWhite,
            capturedByBlack = state.capturedByBlack,
            moveCount = state.moveCount,
        )
        val nextStatus = evaluateStatus(nextBoard, nextTurn)
        return ChessState(
            board = nextBoard,
            turn = nextTurn,
            lastMove = move,
            capturedByWhite = capWhite,
            capturedByBlack = capBlack,
            status = nextStatus,
            moveCount = state.moveCount + 1,
            history = state.history + snapshot,
        )
    }

    fun undoLastTurn(state: ChessState): ChessState {
        if (state.history.isEmpty()) return state
        // Undo AI reply + player move when it's White's turn, else undo one move.
        val popCount = if (state.turn == PieceColor.WHITE && state.history.size >= 2) 2 else 1
        val target = state.history[state.history.size - popCount]
        val remainingHistory = state.history.dropLast(popCount)
        return ChessState(
            board = target.board,
            turn = target.turn,
            lastMove = target.lastMove,
            capturedByWhite = target.capturedByWhite,
            capturedByBlack = target.capturedByBlack,
            status = evaluateStatus(target.board, target.turn),
            moveCount = target.moveCount,
            history = remainingHistory,
        )
    }

    fun chooseAiMove(state: ChessState, difficulty: AiDifficulty): ChessMove? {
        val legal = allLegalMoves(state.board, state.turn)
        if (legal.isEmpty()) return null

        val ordered = legal.sortedByDescending { move ->
            val target = state.board[move.toRow][move.toCol]
            if (target != null) materialValues[target.type] ?: 0 else 0
        }

        return when (difficulty) {
            AiDifficulty.EASY -> {
                if (Random.nextFloat() < 0.6f) {
                    ordered.take(minOf(4, ordered.size)).random()
                } else {
                    ordered.random()
                }
            }
            AiDifficulty.MEDIUM -> {
                bestMoveWithDepth(state.board, state.turn, depth = 1, jitter = 18)
            }
            AiDifficulty.HARD -> {
                bestMoveWithDepth(state.board, state.turn, depth = 2, jitter = 4)
            }
        }
    }

    private fun bestMoveWithDepth(
        board: List<List<ChessPiece?>>,
        aiColor: PieceColor,
        depth: Int,
        jitter: Int,
    ): ChessMove? {
        val legal = allLegalMoves(board, aiColor)
        if (legal.isEmpty()) return null
        var bestScore = Int.MIN_VALUE
        var bestMove = legal.first()
        var alpha = Int.MIN_VALUE / 2
        val beta = Int.MAX_VALUE / 2

        val ordered = legal.sortedByDescending { move ->
            val target = board[move.toRow][move.toCol]
            if (target != null) materialValues[target.type] ?: 0 else 0
        }

        for (move in ordered) {
            val next = applyMoveToBoard(board, move)
            val score = -negamax(next, aiColor.opposite(), depth - 1, -beta, -alpha) +
                if (jitter > 0) Random.nextInt(-jitter, jitter + 1) else 0
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
            if (score > alpha) alpha = score
        }
        return bestMove
    }

    private fun negamax(
        board: List<List<ChessPiece?>>,
        color: PieceColor,
        depth: Int,
        alphaInit: Int,
        beta: Int,
    ): Int {
        if (depth == 0) {
            return evaluateBoard(board, color)
        }
        val legal = allLegalMoves(board, color)
        if (legal.isEmpty()) {
            return if (isKingInCheck(board, color)) -19_000 - depth else 0
        }
        var alpha = alphaInit
        var best = Int.MIN_VALUE / 2
        val ordered = legal.sortedByDescending { move ->
            val target = board[move.toRow][move.toCol]
            if (target != null) materialValues[target.type] ?: 0 else 0
        }
        for (move in ordered) {
            val next = applyMoveToBoard(board, move)
            val score = -negamax(next, color.opposite(), depth - 1, -beta, -alpha)
            if (score > best) best = score
            if (score > alpha) alpha = score
            if (alpha >= beta) break
        }
        return best
    }

    private fun evaluateBoard(board: List<List<ChessPiece?>>, perspective: PieceColor): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                var value = materialValues[p.type] ?: 0
                val tableRow = if (p.color == PieceColor.WHITE) r else 7 - r
                value += when (p.type) {
                    PieceType.PAWN -> pawnCenterBonus[tableRow][c]
                    PieceType.KNIGHT, PieceType.BISHOP -> {
                        val centerDist = abs(3.5 - r) + abs(3.5 - c)
                        ((7.0 - centerDist) * 5).toInt()
                    }
                    else -> 0
                }
                score += if (p.color == perspective) value else -value
            }
        }
        return score
    }

    private fun evaluateStatus(board: List<List<ChessPiece?>>, turn: PieceColor): ChessStatus {
        val inCheck = isKingInCheck(board, turn)
        val hasMoves = allLegalMoves(board, turn).isNotEmpty()
        return when {
            inCheck && !hasMoves -> {
                if (turn == PieceColor.BLACK) {
                    ChessStatus.CHECKMATE_WHITE_WINS
                } else {
                    ChessStatus.CHECKMATE_BLACK_WINS
                }
            }
            !inCheck && !hasMoves -> ChessStatus.STALEMATE
            inCheck -> ChessStatus.CHECK
            else -> ChessStatus.PLAYING
        }
    }

    private fun applyMoveToBoard(
        board: List<List<ChessPiece?>>,
        move: ChessMove,
    ): List<List<ChessPiece?>> {
        val copy = board.map { it.toMutableList() }
        val moving = copy[move.fromRow][move.fromCol]
        copy[move.fromRow][move.fromCol] = null
        val placed = if (moving != null && moving.type == PieceType.PAWN && (move.toRow == 0 || move.toRow == 7)) {
            moving.copy(type = PieceType.QUEEN)
        } else {
            moving
        }
        copy[move.toRow][move.toCol] = placed
        return copy
    }

    private fun isKingInCheck(board: List<List<ChessPiece?>>, color: PieceColor): Boolean {
        var kingRow = -1
        var kingCol = -1
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p != null && p.color == color && p.type == PieceType.KING) {
                    kingRow = r
                    kingCol = c
                    break
                }
            }
        }
        if (kingRow == -1) return true
        val attacker = color.opposite()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.color != attacker) continue
                val attacks = pseudoMovesForPiece(board, r, c, p)
                if (attacks.any { it.toRow == kingRow && it.toCol == kingCol }) {
                    return true
                }
            }
        }
        return false
    }

    private fun pseudoMovesForPiece(
        board: List<List<ChessPiece?>>,
        row: Int,
        col: Int,
        piece: ChessPiece,
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        fun inBounds(r: Int, c: Int) = r in 0..7 && c in 0..7
        fun addSlide(directions: List<Pair<Int, Int>>) {
            for ((dr, dc) in directions) {
                var r = row + dr
                var c = col + dc
                while (inBounds(r, c)) {
                    val target = board[r][c]
                    if (target == null) {
                        moves.add(ChessMove(row, col, r, c))
                    } else {
                        if (target.color != piece.color) {
                            moves.add(ChessMove(row, col, r, c))
                        }
                        break
                    }
                    r += dr
                    c += dc
                }
            }
        }

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (piece.color == PieceColor.WHITE) -1 else 1
                val startRow = if (piece.color == PieceColor.WHITE) 6 else 1
                val promoRow = if (piece.color == PieceColor.WHITE) 0 else 7
                val oneRow = row + dir
                if (inBounds(oneRow, col) && board[oneRow][col] == null) {
                    moves.add(ChessMove(row, col, oneRow, col, promoted = oneRow == promoRow))
                    val twoRow = row + dir * 2
                    if (row == startRow && board[twoRow][col] == null) {
                        moves.add(ChessMove(row, col, twoRow, col))
                    }
                }
                for (dc in listOf(-1, 1)) {
                    val nc = col + dc
                    if (inBounds(oneRow, nc)) {
                        val target = board[oneRow][nc]
                        if (target != null && target.color != piece.color) {
                            moves.add(ChessMove(row, col, oneRow, nc, promoted = oneRow == promoRow))
                        }
                    }
                }
            }
            PieceType.KNIGHT -> {
                val deltas = listOf(
                    -2 to -1, -2 to 1, -1 to -2, -1 to 2,
                    1 to -2, 1 to 2, 2 to -1, 2 to 1,
                )
                for ((dr, dc) in deltas) {
                    val r = row + dr
                    val c = col + dc
                    if (inBounds(r, c)) {
                        val target = board[r][c]
                        if (target == null || target.color != piece.color) {
                            moves.add(ChessMove(row, col, r, c))
                        }
                    }
                }
            }
            PieceType.BISHOP -> addSlide(listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1))
            PieceType.ROOK -> addSlide(listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1))
            PieceType.QUEEN -> addSlide(
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
            )
            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val r = row + dr
                        val c = col + dc
                        if (inBounds(r, c)) {
                            val target = board[r][c]
                            if (target == null || target.color != piece.color) {
                                moves.add(ChessMove(row, col, r, c))
                            }
                        }
                    }
                }
            }
        }
        return moves
    }
}
