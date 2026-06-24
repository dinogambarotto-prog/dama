package com.dama.italiana

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View

class CheckersView(context: Context) : View(context) {

    companion object {
        const val BOARD_SIZE = 8
        const val EMPTY = 0
        const val WHITE = 1       // Dino
        const val BLUE = 2        // Marco
        const val WHITE_KING = 3
        const val BLUE_KING = 4
    }

    private var board = Array(BOARD_SIZE) { IntArray(BOARD_SIZE) }
    private var currentPlayer = BLUE // Marco moves first
    private var selectedRow = -1
    private var selectedCol = -1
    private var validMoves = mutableListOf<Pair<Int, Int>>()
    private var mustContinueCapture = false
    private var winner = 0 // 0=none, WHITE=Dino, BLUE=Marco
    private var captureSequenceMoves = mutableListOf<List<Pair<Int, Int>>>()

    private val lightSquareColor = Color.rgb(240, 217, 181)
    private val darkSquareColor = Color.rgb(181, 136, 99)
    private val whitePieceColor = Color.WHITE
    private val bluePieceColor = Color.rgb(100, 181, 246)
    private val selectedColor = Color.rgb(255, 235, 59)
    private val validMoveColor = Color.rgb(76, 175, 80)

    private val paintSquare = Paint()
    private val paintPiece = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        color = Color.BLACK
    }
    private val paintHighlight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
    }
    private val paintOverlay = Paint().apply { color = Color.argb(220, 0, 0, 0) }
    private val paintWinText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }
    private val paintButton = Paint(Paint.ANTI_ALIAS_FLAG)
    private val paintButtonText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
        color = Color.WHITE
    }
    private val paintTurnText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.DEFAULT_BOLD
    }

    private var cellSize = 0f
    private var boardOffsetY = 0f
    private var buttonRect = RectF()

    init {
        initBoard()
    }

    private fun initBoard() {
        board = Array(BOARD_SIZE) { IntArray(BOARD_SIZE) }
        // In Dama Italiana, pieces go on dark squares (where (row+col) is odd)
        // Rows 0-2: Blue (Marco) at top
        // Rows 5-7: White (Dino) at bottom
        for (row in 0 until BOARD_SIZE) {
            for (col in 0 until BOARD_SIZE) {
                if ((row + col) % 2 == 1) {
                    when {
                        row < 3 -> board[row][col] = BLUE
                        row > 4 -> board[row][col] = WHITE
                    }
                }
            }
        }
        currentPlayer = BLUE
        selectedRow = -1
        selectedCol = -1
        validMoves.clear()
        mustContinueCapture = false
        winner = 0
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        cellSize = w / BOARD_SIZE
        boardOffsetY = (h - w) / 2f

        canvas.drawColor(Color.rgb(50, 50, 50))

        // Draw turn indicator above board
        val turnY = boardOffsetY - 20f
        if (winner == 0 && turnY > 30f) {
            val name = if (currentPlayer == BLUE || currentPlayer == BLUE_KING) "Marco" else "Dino"
            paintTurnText.textSize = cellSize * 0.5f
            paintTurnText.color = if (currentPlayer == BLUE || currentPlayer == BLUE_KING) bluePieceColor else whitePieceColor
            canvas.drawText("Turno di $name", w / 2f, turnY, paintTurnText)
        }

        // Draw board
        for (row in 0 until BOARD_SIZE) {
            for (col in 0 until BOARD_SIZE) {
                val x = col * cellSize
                val y = row * cellSize + boardOffsetY

                // Square color
                paintSquare.color = if ((row + col) % 2 == 0) lightSquareColor else darkSquareColor
                canvas.drawRect(x, y, x + cellSize, y + cellSize, paintSquare)

                // Highlight selected
                if (row == selectedRow && col == selectedCol) {
                    paintSquare.color = selectedColor
                    canvas.drawRect(x, y, x + cellSize, y + cellSize, paintSquare)
                }

                // Valid move dots
                if (validMoves.contains(Pair(row, col))) {
                    paintPiece.color = validMoveColor
                    paintPiece.alpha = 150
                    canvas.drawCircle(x + cellSize / 2, y + cellSize / 2, cellSize * 0.15f, paintPiece)
                    paintPiece.alpha = 255
                }

                // Draw piece
                val piece = board[row][col]
                if (piece != EMPTY) {
                    val cx = x + cellSize / 2
                    val cy = y + cellSize / 2
                    val radius = cellSize * 0.38f

                    // Shadow
                    paintPiece.color = Color.argb(60, 0, 0, 0)
                    canvas.drawCircle(cx + 2f, cy + 3f, radius, paintPiece)

                    // Piece body
                    paintPiece.color = when (piece) {
                        WHITE, WHITE_KING -> whitePieceColor
                        else -> bluePieceColor
                    }
                    canvas.drawCircle(cx, cy, radius, paintPiece)

                    // Border
                    paintHighlight.color = Color.rgb(80, 80, 80)
                    paintHighlight.strokeWidth = 2f
                    canvas.drawCircle(cx, cy, radius, paintHighlight)

                    // Label
                    paintText.textSize = cellSize * 0.32f
                    paintText.color = Color.rgb(30, 30, 30)
                    val label = if (piece == WHITE || piece == WHITE_KING) "D" else "M"
                    val textY = cy + paintText.textSize * 0.35f

                    if (piece == WHITE_KING || piece == BLUE_KING) {
                        // Crown above letter
                        paintText.textSize = cellSize * 0.22f
                        canvas.drawText("♛", cx, cy - cellSize * 0.08f, paintText)
                        paintText.textSize = cellSize * 0.26f
                        canvas.drawText(label, cx, cy + cellSize * 0.2f, paintText)
                    } else {
                        canvas.drawText(label, cx, textY, paintText)
                    }
                }
            }
        }

        // Win screen overlay
        if (winner != 0) {
            canvas.drawRect(0f, 0f, w, h, paintOverlay)
            val winName = if (winner == WHITE) "W Dino" else "W Marco"
            paintWinText.textSize = w * 0.15f
            paintWinText.color = if (winner == WHITE) Color.WHITE else bluePieceColor
            canvas.drawText(winName, w / 2f, h * 0.4f, paintWinText)

            // New game button
            val bw = w * 0.5f
            val bh = cellSize * 1.2f
            buttonRect = RectF(w / 2f - bw / 2f, h * 0.55f, w / 2f + bw / 2f, h * 0.55f + bh)
            paintButton.color = Color.rgb(76, 175, 80)
            canvas.drawRoundRect(buttonRect, 20f, 20f, paintButton)
            paintButtonText.textSize = cellSize * 0.4f
            canvas.drawText("Nuova Partita", buttonRect.centerX(), buttonRect.centerY() + paintButtonText.textSize * 0.35f, paintButtonText)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action != MotionEvent.ACTION_DOWN) return true

        if (winner != 0) {
            if (buttonRect.contains(event.x, event.y)) {
                initBoard()
                invalidate()
            }
            return true
        }

        val col = (event.x / cellSize).toInt()
        val row = ((event.y - boardOffsetY) / cellSize).toInt()
        if (row !in 0 until BOARD_SIZE || col !in 0 until BOARD_SIZE) return true

        val piece = board[row][col]

        // If a valid move target is tapped
        if (validMoves.contains(Pair(row, col))) {
            makeMove(selectedRow, selectedCol, row, col)
            return true
        }

        // If not in a forced capture continuation, allow selecting own piece
        if (!mustContinueCapture && isOwnPiece(piece)) {
            selectedRow = row
            selectedCol = col
            validMoves = getValidMovesForPiece(row, col)
            invalidate()
        }

        return true
    }

    private fun isOwnPiece(piece: Int): Boolean {
        return when (currentPlayer) {
            BLUE -> piece == BLUE || piece == BLUE_KING
            WHITE -> piece == WHITE || piece == WHITE_KING
            else -> false
        }
    }

    private fun isKing(piece: Int) = piece == WHITE_KING || piece == BLUE_KING

    private fun makeMove(fromRow: Int, fromCol: Int, toRow: Int, toCol: Int) {
        val piece = board[fromRow][fromCol]
        board[fromRow][fromCol] = EMPTY
        board[toRow][toCol] = piece

        val isCapture = Math.abs(toRow - fromRow) == 2
        if (isCapture) {
            val midRow = (fromRow + toRow) / 2
            val midCol = (fromCol + toCol) / 2
            board[midRow][midCol] = EMPTY
            FartSound.play()

            // Check for multi-capture
            promoteIfNeeded(toRow, toCol)
            val furtherCaptures = getCapturesForPiece(toRow, toCol)
            if (furtherCaptures.isNotEmpty()) {
                selectedRow = toRow
                selectedCol = toCol
                validMoves = furtherCaptures
                mustContinueCapture = true
                invalidate()
                checkWin()
                return
            }
        }

        promoteIfNeeded(toRow, toCol)
        mustContinueCapture = false
        selectedRow = -1
        selectedCol = -1
        validMoves.clear()

        // Switch turn
        currentPlayer = if (currentPlayer == BLUE) WHITE else BLUE
        checkWin()
        invalidate()
    }

    private fun promoteIfNeeded(row: Int, col: Int) {
        val piece = board[row][col]
        if (piece == WHITE && row == 0) board[row][col] = WHITE_KING
        if (piece == BLUE && row == 7) board[row][col] = BLUE_KING
    }

    private fun getValidMovesForPiece(row: Int, col: Int): MutableList<Pair<Int, Int>> {
        // Dama Italiana: if any piece can capture, you MUST capture
        val allCaptures = getAllCapturesForPlayer()
        if (allCaptures.isNotEmpty()) {
            // Only return captures for this specific piece
            return getCapturesForPiece(row, col)
        }
        // No captures available anywhere, return simple moves
        return getSimpleMovesForPiece(row, col)
    }

    private fun getAllCapturesForPlayer(): MutableList<Triple<Int, Int, List<Pair<Int, Int>>>> {
        val result = mutableListOf<Triple<Int, Int, List<Pair<Int, Int>>>>()
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                if (isOwnPiece(board[r][c])) {
                    val caps = getCapturesForPiece(r, c)
                    if (caps.isNotEmpty()) {
                        result.add(Triple(r, c, caps))
                    }
                }
            }
        }
        return result
    }

    private fun getCapturesForPiece(row: Int, col: Int): MutableList<Pair<Int, Int>> {
        val piece = board[row][col]
        val captures = mutableListOf<Pair<Int, Int>>()
        val directions = if (isKing(piece)) {
            listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        } else if (piece == WHITE || piece == WHITE_KING) {
            listOf(-1 to -1, -1 to 1) // White moves up
        } else {
            listOf(1 to -1, 1 to 1) // Blue moves down
        }

        // In Dama Italiana, men cannot capture kings
        for ((dr, dc) in directions) {
            val midR = row + dr
            val midC = col + dc
            val endR = row + dr * 2
            val endC = col + dc * 2
            if (endR in 0 until BOARD_SIZE && endC in 0 until BOARD_SIZE) {
                val midPiece = board[midR][midC]
                if (midPiece != EMPTY && !isOwnPiece(midPiece) && board[endR][endC] == EMPTY) {
                    // Men cannot capture kings in Dama Italiana
                    if (!isKing(piece) && isKing(midPiece)) continue
                    captures.add(Pair(endR, endC))
                }
            }
        }
        return captures
    }

    private fun getSimpleMovesForPiece(row: Int, col: Int): MutableList<Pair<Int, Int>> {
        val piece = board[row][col]
        val moves = mutableListOf<Pair<Int, Int>>()
        val directions = if (isKing(piece)) {
            listOf(-1 to -1, -1 to 1, 1 to -1, 1 to 1)
        } else if (piece == WHITE || piece == WHITE_KING) {
            listOf(-1 to -1, -1 to 1)
        } else {
            listOf(1 to -1, 1 to 1)
        }

        for ((dr, dc) in directions) {
            val newR = row + dr
            val newC = col + dc
            if (newR in 0 until BOARD_SIZE && newC in 0 until BOARD_SIZE && board[newR][newC] == EMPTY) {
                moves.add(Pair(newR, newC))
            }
        }
        return moves
    }

    private fun checkWin() {
        var whiteCount = 0
        var blueCount = 0
        var whiteCanMove = false
        var blueCanMove = false

        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                when (board[r][c]) {
                    WHITE, WHITE_KING -> {
                        whiteCount++
                        if (!whiteCanMove) {
                            val saved = currentPlayer
                            currentPlayer = WHITE
                            if (getSimpleMovesForPiece(r, c).isNotEmpty() || getCapturesForPiece(r, c).isNotEmpty())
                                whiteCanMove = true
                            currentPlayer = saved
                        }
                    }
                    BLUE, BLUE_KING -> {
                        blueCount++
                        if (!blueCanMove) {
                            val saved = currentPlayer
                            currentPlayer = BLUE
                            if (getSimpleMovesForPiece(r, c).isNotEmpty() || getCapturesForPiece(r, c).isNotEmpty())
                                blueCanMove = true
                            currentPlayer = saved
                        }
                    }
                }
            }
        }

        if (blueCount == 0 || (!blueCanMove && currentPlayer == BLUE)) winner = WHITE
        else if (whiteCount == 0 || (!whiteCanMove && currentPlayer == WHITE)) winner = BLUE
    }
}
