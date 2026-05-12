package com.example.chessapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Palette ─────────────────────────────────────────────────────────────────
private val LightSquare   = Color(0xFFF0D9B5)
private val DarkSquare    = Color(0xFFB58863)
private val SelectedTint  = Color(0xFF7FC97F)
private val CheckTint     = Color(0xCCFF4444)
private val LastMoveLight = Color(0xFFCDD16F)
private val LastMoveDark  = Color(0xFFAAA23A)
private val AppBg         = Color(0xFF312E2B)
private val PanelBg       = Color(0xFF272522)
private val TextPrimary   = Color(0xFFBABABA)
private val AccentGold    = Color(0xFFDAA520)

// ── Entry point ──────────────────────────────────────────────────────────────
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ChessGameScreen() }
    }
}

// ── Root screen ──────────────────────────────────────────────────────────────
@Composable
fun ChessGameScreen() {
    var board          by remember { mutableStateOf(initialBoard()) }
    var selected       by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var isWhiteTurn    by remember { mutableStateOf(true) }
    var whiteInCheck   by remember { mutableStateOf(false) }
    var blackInCheck   by remember { mutableStateOf(false) }
    var whiteCheckmate by remember { mutableStateOf(false) }
    var blackCheckmate by remember { mutableStateOf(false) }
    var lastMove       by remember { mutableStateOf<Pair<Pair<Int,Int>, Pair<Int,Int>>?>(null) }
    var capturedByWhite by remember { mutableStateOf(listOf<String>()) }
    var capturedByBlack by remember { mutableStateOf(listOf<String>()) }

    val validMoves = remember(selected, board) {
        val sq = selected ?: return@remember emptySet<Pair<Int,Int>>()
        val (r, c) = sq
        val piece = board[r][c] ?: return@remember emptySet<Pair<Int,Int>>()
        buildSet {
            for (tr in 0..7) for (tc in 0..7)
                if (isValidMove(piece, r, c, tr, tc, board)) add(tr to tc)
        }
    }

    fun restart() {
        board = initialBoard(); selected = null; isWhiteTurn = true
        whiteInCheck = false; blackInCheck = false
        whiteCheckmate = false; blackCheckmate = false
        lastMove = null; capturedByWhite = emptyList(); capturedByBlack = emptyList()
    }

    fun handleClick(row: Int, col: Int) {
        val piece = board[row][col]
        val gameOver = whiteCheckmate || blackCheckmate

        if (gameOver) return

        if (selected == null) {
            if (piece != null) {
                val isWhitePiece = piece in listOf("♙","♖","♘","♗","♕","♔")
                if (isWhiteTurn == isWhitePiece) selected = row to col
            }
            return
        }

        val (fr, fc) = selected!!
        val movingPiece = board[fr][fc]

        // Tap the same square → deselect
        if (row == fr && col == fc) { selected = null; return }

        // Tap another own piece → reselect
        if (piece != null) {
            val isWhitePiece = piece in listOf("♙","♖","♘","♗","♕","♔")
            if (isWhiteTurn == isWhitePiece) { selected = row to col; return }
        }

        if (movingPiece != null && isValidMove(movingPiece, fr, fc, row, col, board)) {
            val newBoard = board.map { it.copyOf() }.toTypedArray()
            val captured = newBoard[row][col]
            newBoard[row][col] = movingPiece
            newBoard[fr][fc] = null

            // Pawn promotion → auto-queen
            if (movingPiece == "♙" && row == 0) newBoard[row][col] = "♕"
            if (movingPiece == "♟" && row == 7) newBoard[row][col] = "♛"

            board = newBoard
            lastMove = (fr to fc) to (row to col)
            if (captured != null) {
                if (isWhiteTurn) capturedByWhite = capturedByWhite + captured
                else capturedByBlack = capturedByBlack + captured
            }
            isWhiteTurn = !isWhiteTurn
            whiteInCheck   = isKingInCheck(true, newBoard)
            blackInCheck   = isKingInCheck(false, newBoard)
            whiteCheckmate = isCheckmate(true, newBoard)
            blackCheckmate = isCheckmate(false, newBoard)
        }
        selected = null
    }

    Column(
        modifier = Modifier.fillMaxSize().background(AppBg),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // ── App header ───────────────────────────────────────────────────────
        Box(
            Modifier.fillMaxWidth().background(PanelBg).padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("CHESS", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold,
                color = AccentGold, letterSpacing = 6.sp)
        }

        Spacer(Modifier.height(8.dp))

        // ── Black player bar ─────────────────────────────────────────────────
        PlayerBar(
            label     = "Black",
            captured  = capturedByWhite,
            isActive  = !isWhiteTurn && !whiteCheckmate && !blackCheckmate,
            inCheck   = blackInCheck,
            isWhite   = false
        )

        Spacer(Modifier.height(6.dp))

        // ── Board ────────────────────────────────────────────────────────────
        BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
            val coordWidth = 18.dp
            val boardSize  = minOf(maxWidth - coordWidth, 500.dp)
            val sqSize     = boardSize / 8f

            Column(
                modifier = Modifier.width(boardSize + coordWidth).align(Alignment.Center)
            ) {
                // Column labels (a–h)
                Row(Modifier.padding(start = coordWidth)) {
                    for (c in 0..7) {
                        Box(Modifier.width(sqSize), contentAlignment = Alignment.Center) {
                            Text(('a' + c).toString(),
                                fontSize = (sqSize.value * 0.22f).sp,
                                color = TextPrimary.copy(alpha = 0.65f),
                                fontWeight = FontWeight.Medium)
                        }
                    }
                }

                for (row in 0..7) {
                    Row(verticalAlignment = Alignment.CenterVertically) {

                        // Row label (8 … 1)
                        Box(Modifier.width(coordWidth), contentAlignment = Alignment.Center) {
                            Text((8 - row).toString(),
                                fontSize = (sqSize.value * 0.22f).sp,
                                color = TextPrimary.copy(alpha = 0.65f),
                                fontWeight = FontWeight.Medium)
                        }

                        for (col in 0..7) {
                            val piece      = board[row][col]
                            val isLight    = (row + col) % 2 == 0
                            val isSel      = selected == (row to col)
                            val isValidDst = validMoves.contains(row to col)
                            val isLastFrom = lastMove?.first  == (row to col)
                            val isLastTo   = lastMove?.second == (row to col)
                            val isCheckSq  = (piece == "♔" && whiteInCheck) ||
                                             (piece == "♚" && blackInCheck)

                            val sqColor = when {
                                isSel              -> SelectedTint
                                isCheckSq          -> CheckTint
                                isLastFrom || isLastTo -> if (isLight) LastMoveLight else LastMoveDark
                                isLight            -> LightSquare
                                else               -> DarkSquare
                            }

                            Box(
                                modifier = Modifier
                                    .size(sqSize)
                                    .background(sqColor)
                                    .clickable { handleClick(row, col) },
                                contentAlignment = Alignment.Center
                            ) {
                                // Valid-move indicator
                                if (isValidDst && piece == null) {
                                    Box(
                                        Modifier
                                            .size(sqSize * 0.32f)
                                            .clip(CircleShape)
                                            .background(Color(0x55000000))
                                    )
                                } else if (isValidDst) {
                                    Box(
                                        Modifier
                                            .fillMaxSize()
                                            .border(
                                                width = (sqSize.value * 0.09f).dp,
                                                color = Color(0x88000000),
                                                shape = CircleShape
                                            )
                                    )
                                }

                                if (piece != null) {
                                    Text(
                                        text = piece,
                                        fontSize = (sqSize.value * 0.62f).sp,
                                        textAlign = TextAlign.Center,
                                        lineHeight = (sqSize.value * 0.7f).sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // ── White player bar ─────────────────────────────────────────────────
        PlayerBar(
            label    = "White",
            captured = capturedByBlack,
            isActive = isWhiteTurn && !whiteCheckmate && !blackCheckmate,
            inCheck  = whiteInCheck,
            isWhite  = true
        )

        Spacer(Modifier.height(8.dp))

        // ── Status + controls ────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(PanelBg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val (statusText, statusColor) = when {
                whiteCheckmate -> "Checkmate — Black wins!" to Color(0xFFFF6B6B)
                blackCheckmate -> "Checkmate — White wins!" to Color(0xFFFF6B6B)
                whiteInCheck   -> "White King is in Check!" to Color(0xFFFFD700)
                blackInCheck   -> "Black King is in Check!" to Color(0xFFFFD700)
                isWhiteTurn    -> "White's turn"            to TextPrimary
                else           -> "Black's turn"            to TextPrimary
            }

            Text(statusText, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                color = statusColor)

            Spacer(Modifier.height(12.dp))

            Button(
                onClick = { restart() },
                colors  = ButtonDefaults.buttonColors(
                    containerColor = AccentGold,
                    contentColor   = Color(0xFF1A1A1A)
                ),
                shape  = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth(0.55f).height(42.dp)
            ) {
                Text("New Game", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}

// ── Player bar ───────────────────────────────────────────────────────────────
@Composable
fun PlayerBar(
    label: String,
    captured: List<String>,
    isActive: Boolean,
    inCheck: Boolean,
    isWhite: Boolean
) {
    val borderColor = when {
        inCheck  -> Color(0xFFFF4444)
        isActive -> AccentGold
        else     -> Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .background(PanelBg, RoundedCornerShape(8.dp))
            .border(2.dp, borderColor, RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(if (isWhite) Color.White else Color(0xFF1A1A1A))
                .border(1.5.dp, Color(0xFF888888), CircleShape)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            label,
            color      = if (isActive) AccentGold else TextPrimary,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
            fontSize   = 14.sp
        )
        if (isActive) {
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(AccentGold)
            )
        }
        Spacer(Modifier.weight(1f))
        Text(captured.joinToString(""), fontSize = 13.sp, color = TextPrimary)
    }
}

// ── Board initialisation ─────────────────────────────────────────────────────
fun initialBoard(): Array<Array<String?>> = arrayOf(
    arrayOf("♜","♞","♝","♛","♚","♝","♞","♜"),
    arrayOf("♟","♟","♟","♟","♟","♟","♟","♟"),
    arrayOfNulls(8), arrayOfNulls(8), arrayOfNulls(8), arrayOfNulls(8),
    arrayOf("♙","♙","♙","♙","♙","♙","♙","♙"),
    arrayOf("♖","♘","♗","♕","♔","♗","♘","♖")
)

// ── Move validation ──────────────────────────────────────────────────────────
fun isValidMove(
    piece: String, startRow: Int, startCol: Int,
    endRow: Int, endCol: Int, board: Array<Array<String?>>
): Boolean = when (piece) {
    "♙","♟" -> isValidPawnMove(piece, startRow, startCol, endRow, endCol, board)
    "♘","♞" -> isValidKnightMove(piece, startRow, startCol, endRow, endCol, board)
    "♖","♜" -> isValidRookMove(piece, startRow, startCol, endRow, endCol, board)
    "♗","♝" -> isValidBishopMove(piece, startRow, startCol, endRow, endCol, board)
    "♕","♛" -> isValidQueenMove(piece, startRow, startCol, endRow, endCol, board)
    "♔","♚" -> isValidKingMove(piece, startRow, startCol, endRow, endCol, board)
    else    -> false
}

fun isValidPawnMove(
    piece: String, fromRow: Int, fromCol: Int,
    toRow: Int, toCol: Int, board: Array<Array<String?>>
): Boolean {
    val dir = if (piece == "♙") -1 else 1
    if (fromCol == toCol && toRow == fromRow + dir && board[toRow][toCol] == null) return true
    if (fromCol == toCol &&
        ((piece == "♙" && fromRow == 6) || (piece == "♟" && fromRow == 1)) &&
        toRow == fromRow + 2 * dir &&
        board[fromRow + dir][toCol] == null && board[toRow][toCol] == null) return true
    if (kotlin.math.abs(toCol - fromCol) == 1 &&
        toRow == fromRow + dir && board[toRow][toCol] != null) return true
    return false
}

fun isValidRookMove(
    piece: String, fromRow: Int, fromCol: Int,
    toRow: Int, toCol: Int, board: Array<Array<String?>>
): Boolean {
    if (fromRow != toRow && fromCol != toCol) return false
    if (fromRow == toRow) {
        var c = fromCol + if (toCol > fromCol) 1 else -1
        while (c != toCol) { if (board[fromRow][c] != null) return false; c += if (toCol > fromCol) 1 else -1 }
    } else {
        var r = fromRow + if (toRow > fromRow) 1 else -1
        while (r != toRow) { if (board[r][fromCol] != null) return false; r += if (toRow > fromRow) 1 else -1 }
    }
    val target = board[toRow][toCol]
    if (target != null) {
        val isWhite = piece in listOf("♙","♖","♘","♗","♕","♔")
        if (isWhite == (target in listOf("♙","♖","♘","♗","♕","♔"))) return false
    }
    return true
}

fun isValidKnightMove(
    piece: String, fromRow: Int, fromCol: Int,
    toRow: Int, toCol: Int, board: Array<Array<String?>>
): Boolean {
    val rd = kotlin.math.abs(toRow - fromRow); val cd = kotlin.math.abs(toCol - fromCol)
    if (!((rd == 2 && cd == 1) || (rd == 1 && cd == 2))) return false
    val target = board[toRow][toCol]
    if (target != null) {
        val isWhite = piece in listOf("♙","♖","♘","♗","♕","♔")
        if (isWhite == (target in listOf("♙","♖","♘","♗","♕","♔"))) return false
    }
    return true
}

fun isValidBishopMove(
    piece: String, fromRow: Int, fromCol: Int,
    toRow: Int, toCol: Int, board: Array<Array<String?>>
): Boolean {
    val rd = kotlin.math.abs(toRow - fromRow); val cd = kotlin.math.abs(toCol - fromCol)
    if (rd == 0 || rd != cd) return false
    val rs = if (toRow > fromRow) 1 else -1; val cs = if (toCol > fromCol) 1 else -1
    var r = fromRow + rs; var c = fromCol + cs
    while (r != toRow) { if (board[r][c] != null) return false; r += rs; c += cs }
    val target = board[toRow][toCol]
    if (target != null) {
        val isWhite = piece in listOf("♙","♖","♘","♗","♕","♔")
        if (isWhite == (target in listOf("♙","♖","♘","♗","♕","♔"))) return false
    }
    return true
}

fun isValidQueenMove(
    piece: String, fromRow: Int, fromCol: Int,
    toRow: Int, toCol: Int, board: Array<Array<String?>>
): Boolean =
    isValidRookMove(piece, fromRow, fromCol, toRow, toCol, board) ||
    isValidBishopMove(piece, fromRow, fromCol, toRow, toCol, board)

fun isValidKingMove(
    piece: String, fromRow: Int, fromCol: Int,
    toRow: Int, toCol: Int, board: Array<Array<String?>>
): Boolean {
    if (kotlin.math.abs(toRow - fromRow) > 1 || kotlin.math.abs(toCol - fromCol) > 1) return false
    val target = board[toRow][toCol]
    if (target != null) {
        val isWhite = piece in listOf("♙","♖","♘","♗","♕","♔")
        if (isWhite == (target in listOf("♙","♖","♘","♗","♕","♔"))) return false
    }
    return true
}

// ── Check / checkmate ────────────────────────────────────────────────────────
fun isKingInCheck(isWhiteKing: Boolean, board: Array<Array<String?>>): Boolean {
    val king = if (isWhiteKing) "♔" else "♚"
    var kr = -1; var kc = -1
    outer@ for (r in 0..7) for (c in 0..7) if (board[r][c] == king) { kr = r; kc = c; break@outer }
    if (kr == -1) return false
    for (r in 0..7) for (c in 0..7) {
        val p = board[r][c] ?: continue
        val isWhitePiece = p in listOf("♙","♖","♘","♗","♕","♔")
        if (isWhitePiece == isWhiteKing) continue
        if (isValidMove(p, r, c, kr, kc, board)) return true
    }
    return false
}

fun isCheckmate(isWhiteTurn: Boolean, board: Array<Array<String?>>): Boolean {
    if (!isKingInCheck(isWhiteTurn, board)) return false
    for (r in 0..7) for (c in 0..7) {
        val p = board[r][c] ?: continue
        val isWhitePiece = p in listOf("♙","♖","♘","♗","♕","♔")
        if (isWhitePiece != isWhiteTurn) continue
        for (tr in 0..7) for (tc in 0..7) {
            if (!isValidMove(p, r, c, tr, tc, board)) continue
            val nb = board.map { it.copyOf() }.toTypedArray()
            nb[tr][tc] = p; nb[r][c] = null
            if (!isKingInCheck(isWhiteTurn, nb)) return false
        }
    }
    return true
}
