package com.example.games.chess

import kotlin.math.abs

enum class PieceColor {
    WHITE, BLACK;
    fun opposite(): PieceColor = if (this == WHITE) BLACK else WHITE
}

enum class PieceType(val value: Int, val symbol: String) {
    KING(20000, "K"),
    QUEEN(900, "Q"),
    ROOK(500, "R"),
    BISHOP(330, "B"),
    KNIGHT(320, "N"),
    PAWN(100, "")
}

data class ChessPiece(
    val color: PieceColor,
    val type: PieceType
)

data class Square(val row: Int, val col: Int) {
    fun isValid(): Boolean = row in 0..7 && col in 0..7
    fun algebraic(): String {
        val file = ('a' + col)
        val rank = (8 - row)
        return "$file$rank"
    }
}

data class CastlingRights(
    val whiteKingSide: Boolean = true,
    val whiteQueenSide: Boolean = true,
    val blackKingSide: Boolean = true,
    val blackQueenSide: Boolean = true
)

data class ChessMove(
    val from: Square,
    val to: Square,
    val piece: ChessPiece,
    val captured: ChessPiece? = null,
    val promotion: PieceType? = null,
    val isCastlingKingSide: Boolean = false,
    val isCastlingQueenSide: Boolean = false,
    val isEnPassant: Boolean = false
) {
    fun notation(): String {
        if (isCastlingKingSide) return "O-O"
        if (isCastlingQueenSide) return "O-O-O"
        val sep = if (captured != null || isEnPassant) "×" else "→"
        val promo = promotion?.let { "=${it.symbol}" } ?: ""
        return "${piece.type.symbol}${from.algebraic()}$sep${to.algebraic()}$promo"
    }
}

enum class ChessStatus {
    IN_PROGRESS,
    CHECK,
    CHECKMATE,
    STALEMATE,
    DRAW_INSUFFICIENT_MATERIAL
}

data class ChessBoardState(
    val board: List<List<ChessPiece?>>,
    val turn: PieceColor = PieceColor.WHITE,
    val castlingRights: CastlingRights = CastlingRights(),
    val enPassantTarget: Square? = null,
    val moveHistory: List<ChessMove> = emptyList(),
    val lastMove: ChessMove? = null,
    val status: ChessStatus = ChessStatus.IN_PROGRESS,
    val winner: PieceColor? = null
)

object ChessEngine {

    fun initialBoardState(): ChessBoardState {
        val emptyRow = List<ChessPiece?>(8) { null }
        val grid = MutableList(8) { emptyRow.toMutableList() }

        val backRank = listOf(
            PieceType.ROOK, PieceType.KNIGHT, PieceType.BISHOP, PieceType.QUEEN,
            PieceType.KING, PieceType.BISHOP, PieceType.KNIGHT, PieceType.ROOK
        )
        for (c in 0..7) {
            grid[0][c] = ChessPiece(PieceColor.BLACK, backRank[c])
            grid[1][c] = ChessPiece(PieceColor.BLACK, PieceType.PAWN)
            grid[6][c] = ChessPiece(PieceColor.WHITE, PieceType.PAWN)
            grid[7][c] = ChessPiece(PieceColor.WHITE, backRank[c])
        }
        return ChessBoardState(board = grid.map { it.toList() })
    }

    fun legalMovesFrom(state: ChessBoardState, from: Square): List<ChessMove> {
        val piece = state.board[from.row][from.col] ?: return emptyList()
        if (piece.color != state.turn) return emptyList()
        return pseudoLegalMovesFrom(state, from, piece)
            .filter { move -> !isKingInCheckAfterMove(state, move, piece.color) }
    }

    fun allLegalMoves(state: ChessBoardState): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c]
                if (p != null && p.color == state.turn) {
                    moves += legalMovesFrom(state, Square(r, c))
                }
            }
        }
        return moves
    }

    fun applyMove(state: ChessBoardState, move: ChessMove): ChessBoardState {
        val grid = state.board.map { it.toMutableList() }.toMutableList()
        val movingPiece = grid[move.from.row][move.from.col] ?: return state

        // Clear origin
        grid[move.from.row][move.from.col] = null

        // Handle En Passant capture
        if (move.isEnPassant) {
            val capturedRow = move.from.row
            grid[capturedRow][move.to.col] = null
        }

        // Handle Castling rook shift
        if (move.isCastlingKingSide) {
            val r = move.from.row
            grid[r][5] = grid[r][7]
            grid[r][7] = null
        } else if (move.isCastlingQueenSide) {
            val r = move.from.row
            grid[r][3] = grid[r][0]
            grid[r][0] = null
        }

        // Place moved or promoted piece
        val placedPiece = if (move.promotion != null) {
            ChessPiece(movingPiece.color, move.promotion)
        } else {
            movingPiece
        }
        grid[move.to.row][move.to.col] = placedPiece

        // Update castling rights
        var rights = state.castlingRights
        if (movingPiece.type == PieceType.KING) {
            rights = if (movingPiece.color == PieceColor.WHITE) {
                rights.copy(whiteKingSide = false, whiteQueenSide = false)
            } else {
                rights.copy(blackKingSide = false, blackQueenSide = false)
            }
        }
        if (movingPiece.type == PieceType.ROOK) {
            rights = when (move.from) {
                Square(7, 7) -> rights.copy(whiteKingSide = false)
                Square(7, 0) -> rights.copy(whiteQueenSide = false)
                Square(0, 7) -> rights.copy(blackKingSide = false)
                Square(0, 0) -> rights.copy(blackQueenSide = false)
                else -> rights
            }
        }
        if (move.captured?.type == PieceType.ROOK) {
            rights = when (move.to) {
                Square(7, 7) -> rights.copy(whiteKingSide = false)
                Square(7, 0) -> rights.copy(whiteQueenSide = false)
                Square(0, 7) -> rights.copy(blackKingSide = false)
                Square(0, 0) -> rights.copy(blackQueenSide = false)
                else -> rights
            }
        }

        // Update En Passant target
        val newEnPassant = if (movingPiece.type == PieceType.PAWN && abs(move.to.row - move.from.row) == 2) {
            Square((move.from.row + move.to.row) / 2, move.from.col)
        } else {
            null
        }

        val nextTurn = state.turn.opposite()
        val rawNext = ChessBoardState(
            board = grid.map { it.toList() },
            turn = nextTurn,
            castlingRights = rights,
            enPassantTarget = newEnPassant,
            moveHistory = state.moveHistory + move,
            lastMove = move
        )

        val nextLegal = allLegalMoves(rawNext)
        val inCheck = isKingInCheck(rawNext.board, nextTurn)

        val (status, winner) = when {
            nextLegal.isEmpty() && inCheck -> ChessStatus.CHECKMATE to state.turn
            nextLegal.isEmpty() && !inCheck -> ChessStatus.STALEMATE to null
            hasInsufficientMaterial(rawNext.board) -> ChessStatus.DRAW_INSUFFICIENT_MATERIAL to null
            inCheck -> ChessStatus.CHECK to null
            else -> ChessStatus.IN_PROGRESS to null
        }

        return rawNext.copy(status = status, winner = winner)
    }

    fun isKingInCheck(board: List<List<ChessPiece?>>, color: PieceColor): Boolean {
        val kingSq = findKing(board, color) ?: return false
        return isSquareAttackedBy(board, kingSq, color.opposite())
    }

    /**
     * Honest tactical bot (1-2 ply minimax with alpha-beta pruning, material + center bonus).
     * Intentionally transparent: beginner-to-intermediate strength, not grandmaster strength.
     */
    fun chooseBotMove(state: ChessBoardState): ChessMove? {
        val legal = allLegalMoves(state)
        if (legal.isEmpty()) return null

        val botColor = state.turn
        var bestMove: ChessMove? = null
        var bestScore = Int.MIN_VALUE

        // Prioritize captures/promotions first for pruning efficiency
        val ordered = legal.sortedByDescending {
            (it.captured?.type?.value ?: 0) + (it.promotion?.value ?: 0)
        }

        for (move in ordered) {
            val next = applyMove(state, move)
            val score = if (next.status == ChessStatus.CHECKMATE) {
                100_000
            } else if (next.status == ChessStatus.STALEMATE || next.status == ChessStatus.DRAW_INSUFFICIENT_MATERIAL) {
                0
            } else {
                // 1-ply opponent reply search (2 plies total)
                val oppMoves = allLegalMoves(next)
                var worstReply = Int.MAX_VALUE
                for (opp in oppMoves) {
                    val afterOpp = applyMove(next, opp)
                    val eval = if (afterOpp.status == ChessStatus.CHECKMATE) {
                        -90_000
                    } else {
                        evaluateBoard(afterOpp, botColor)
                    }
                    if (eval < worstReply) worstReply = eval
                    if (worstReply < bestScore) break // Alpha-beta cutoff
                }
                if (oppMoves.isEmpty()) evaluateBoard(next, botColor) else worstReply
            }
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
        }
        return bestMove ?: legal.first()
    }

    private fun evaluateBoard(state: ChessBoardState, perspective: PieceColor): Int {
        var score = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val p = state.board[r][c] ?: continue
                val centerBonus = if (r in 2..5 && c in 2..5) 14 else 0
                val pieceScore = p.type.value + centerBonus
                score += if (p.color == perspective) pieceScore else -pieceScore
            }
        }
        if (state.status == ChessStatus.CHECK) {
            score += if (state.turn == perspective) -45 else 45
        }
        return score
    }

    private fun isKingInCheckAfterMove(
        state: ChessBoardState,
        move: ChessMove,
        color: PieceColor
    ): Boolean {
        val grid = state.board.map { it.toMutableList() }.toMutableList()
        val p = grid[move.from.row][move.from.col] ?: return true
        grid[move.from.row][move.from.col] = null
        if (move.isEnPassant) {
            grid[move.from.row][move.to.col] = null
        }
        grid[move.to.row][move.to.col] = move.promotion?.let { ChessPiece(color, it) } ?: p
        return isKingInCheck(grid, color)
    }

    private fun findKing(board: List<List<ChessPiece?>>, color: PieceColor): Square? {
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c]
                if (p != null && p.color == color && p.type == PieceType.KING) {
                    return Square(r, c)
                }
            }
        }
        return null
    }

    private fun isSquareAttackedBy(
        board: List<List<ChessPiece?>>,
        sq: Square,
        attacker: PieceColor
    ): Boolean {
        // Pawn attacks
        val pawnDir = if (attacker == PieceColor.WHITE) 1 else -1
        for (dc in listOf(-1, 1)) {
            val pr = sq.row + pawnDir
            val pc = sq.col + dc
            if (pr in 0..7 && pc in 0..7) {
                val p = board[pr][pc]
                if (p != null && p.color == attacker && p.type == PieceType.PAWN) return true
            }
        }

        // Knight attacks
        val knightOffsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
        for ((dr, dc) in knightOffsets) {
            val nr = sq.row + dr
            val nc = sq.col + dc
            if (nr in 0..7 && nc in 0..7) {
                val p = board[nr][nc]
                if (p != null && p.color == attacker && p.type == PieceType.KNIGHT) return true
            }
        }

        // King attacks
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue
                val kr = sq.row + dr
                val kc = sq.col + dc
                if (kr in 0..7 && kc in 0..7) {
                    val p = board[kr][kc]
                    if (p != null && p.color == attacker && p.type == PieceType.KING) return true
                }
            }
        }

        // Orthogonal rays (Rook / Queen)
        val orth = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in orth) {
            var r = sq.row + dr
            var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.ROOK || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }

        // Diagonal rays (Bishop / Queen)
        val diag = listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        for ((dr, dc) in diag) {
            var r = sq.row + dr
            var c = sq.col + dc
            while (r in 0..7 && c in 0..7) {
                val p = board[r][c]
                if (p != null) {
                    if (p.color == attacker && (p.type == PieceType.BISHOP || p.type == PieceType.QUEEN)) {
                        return true
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
        return false
    }

    private fun pseudoLegalMovesFrom(
        state: ChessBoardState,
        from: Square,
        piece: ChessPiece
    ): List<ChessMove> {
        val moves = mutableListOf<ChessMove>()
        val board = state.board

        when (piece.type) {
            PieceType.PAWN -> {
                val dir = if (piece.color == PieceColor.WHITE) -1 else 1
                val startRow = if (piece.color == PieceColor.WHITE) 6 else 1
                val promoRow = if (piece.color == PieceColor.WHITE) 0 else 7

                val oneStep = Square(from.row + dir, from.col)
                if (oneStep.isValid() && board[oneStep.row][oneStep.col] == null) {
                    if (oneStep.row == promoRow) {
                        for (pt in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                            moves += ChessMove(from, oneStep, piece, promotion = pt)
                        }
                    } else {
                        moves += ChessMove(from, oneStep, piece)
                        val twoStep = Square(from.row + 2 * dir, from.col)
                        if (from.row == startRow && twoStep.isValid() && board[twoStep.row][twoStep.col] == null) {
                            moves += ChessMove(from, twoStep, piece)
                        }
                    }
                }

                // Captures & En Passant
                for (dc in listOf(-1, 1)) {
                    val target = Square(from.row + dir, from.col + dc)
                    if (!target.isValid()) continue
                    val targetPiece = board[target.row][target.col]
                    if (targetPiece != null && targetPiece.color != piece.color) {
                        if (target.row == promoRow) {
                            for (pt in listOf(PieceType.QUEEN, PieceType.ROOK, PieceType.BISHOP, PieceType.KNIGHT)) {
                                moves += ChessMove(from, target, piece, captured = targetPiece, promotion = pt)
                            }
                        } else {
                            moves += ChessMove(from, target, piece, captured = targetPiece)
                        }
                    } else if (state.enPassantTarget == target) {
                        val epPawn = board[from.row][target.col]
                        if (epPawn != null && epPawn.color != piece.color && epPawn.type == PieceType.PAWN) {
                            moves += ChessMove(from, target, piece, captured = epPawn, isEnPassant = true)
                        }
                    }
                }
            }

            PieceType.KNIGHT -> {
                val offsets = listOf(-2 to -1, -2 to 1, -1 to -2, -1 to 2, 1 to -2, 1 to 2, 2 to -1, 2 to 1)
                for ((dr, dc) in offsets) {
                    val target = Square(from.row + dr, from.col + dc)
                    if (!target.isValid()) continue
                    val occ = board[target.row][target.col]
                    if (occ == null || occ.color != piece.color) {
                        moves += ChessMove(from, target, piece, captured = occ)
                    }
                }
            }

            PieceType.BISHOP -> addSlidingMoves(board, from, piece, listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1), moves)
            PieceType.ROOK -> addSlidingMoves(board, from, piece, listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1), moves)
            PieceType.QUEEN -> addSlidingMoves(
                board,
                from,
                piece,
                listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1, -1 to 0, 1 to 0, 0 to -1, 0 to 1),
                moves
            )

            PieceType.KING -> {
                for (dr in -1..1) {
                    for (dc in -1..1) {
                        if (dr == 0 && dc == 0) continue
                        val target = Square(from.row + dr, from.col + dc)
                        if (!target.isValid()) continue
                        val occ = board[target.row][target.col]
                        if (occ == null || occ.color != piece.color) {
                            moves += ChessMove(from, target, piece, captured = occ)
                        }
                    }
                }

                // Castling
                val homeRow = if (piece.color == PieceColor.WHITE) 7 else 0
                if (from == Square(homeRow, 4) && !isKingInCheck(board, piece.color)) {
                    val canKingSide = if (piece.color == PieceColor.WHITE) state.castlingRights.whiteKingSide else state.castlingRights.blackKingSide
                    val canQueenSide = if (piece.color == PieceColor.WHITE) state.castlingRights.whiteQueenSide else state.castlingRights.blackQueenSide

                    if (canKingSide &&
                        board[homeRow][5] == null &&
                        board[homeRow][6] == null &&
                        board[homeRow][7]?.type == PieceType.ROOK &&
                        board[homeRow][7]?.color == piece.color &&
                        !isSquareAttackedBy(board, Square(homeRow, 5), piece.color.opposite()) &&
                        !isSquareAttackedBy(board, Square(homeRow, 6), piece.color.opposite())
                    ) {
                        moves += ChessMove(from, Square(homeRow, 6), piece, isCastlingKingSide = true)
                    }

                    if (canQueenSide &&
                        board[homeRow][3] == null &&
                        board[homeRow][2] == null &&
                        board[homeRow][1] == null &&
                        board[homeRow][0]?.type == PieceType.ROOK &&
                        board[homeRow][0]?.color == piece.color &&
                        !isSquareAttackedBy(board, Square(homeRow, 3), piece.color.opposite()) &&
                        !isSquareAttackedBy(board, Square(homeRow, 2), piece.color.opposite())
                    ) {
                        moves += ChessMove(from, Square(homeRow, 2), piece, isCastlingQueenSide = true)
                    }
                }
            }
        }
        return moves
    }

    private fun addSlidingMoves(
        board: List<List<ChessPiece?>>,
        from: Square,
        piece: ChessPiece,
        dirs: List<Pair<Int, Int>>,
        out: MutableList<ChessMove>
    ) {
        for ((dr, dc) in dirs) {
            var r = from.row + dr
            var c = from.col + dc
            while (r in 0..7 && c in 0..7) {
                val occ = board[r][c]
                if (occ == null) {
                    out += ChessMove(from, Square(r, c), piece)
                } else {
                    if (occ.color != piece.color) {
                        out += ChessMove(from, Square(r, c), piece, captured = occ)
                    }
                    break
                }
                r += dr
                c += dc
            }
        }
    }

    private fun hasInsufficientMaterial(board: List<List<ChessPiece?>>): Boolean {
        val nonKings = mutableListOf<ChessPiece>()
        for (r in 0..7) {
            for (c in 0..7) {
                val p = board[r][c] ?: continue
                if (p.type != PieceType.KING) nonKings += p
            }
        }
        if (nonKings.isEmpty()) return true
        if (nonKings.size == 1 && (nonKings[0].type == PieceType.BISHOP || nonKings[0].type == PieceType.KNIGHT)) {
            return true
        }
        return false
    }
}
