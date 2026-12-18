package com.boardmaster.app.chess

import com.boardmaster.app.GameFeedback
import com.boardmaster.app.settings.loadBoardPalette
import com.boardmaster.app.records.LocalGameRecords

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val BoardLight = Color(0xFFE8DCC2)
private val BoardDark = Color(0xFF6B4B2E)
private val BoardSelected = Color(0xFFD9A62E)
private val BoardHint = Color(0xFF4D83FF)
private val ChessPaper = Color(0xFFF5F7FC)
private val ChessMuted = Color(0xFFAAB6CC)
private val ChessBrass = Color(0xFFD9A62E)
private data class ChessClockPreset(val label: String, val seconds: Int, val increment: Int)
private val ChessClockPresets: List<ChessClockPreset?> = listOf(
    null,
    ChessClockPreset("1+0 Bullet", 60, 0),
    ChessClockPreset("2+1 Bullet", 120, 1),
    ChessClockPreset("3+0 Blitz", 180, 0),
    ChessClockPreset("3+2 Blitz", 180, 2),
    ChessClockPreset("5+0 Blitz", 300, 0),
    ChessClockPreset("10+0 Rapid", 600, 0),
    ChessClockPreset("15+10 Rapid", 900, 10),
    ChessClockPreset("30+0 Classical", 1800, 0),
    ChessClockPreset("60+0 Classical", 3600, 0)
)

private val PieceGlyphs = mapOf(
    'K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
    'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟"
)

@Composable
fun ChessGameScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = remember(context) { loadBoardPalette(context, "chess") }
    val prefs = remember(context) { context.getSharedPreferences("boardmaster_chess_local", 0) }
    val settingsPrefs = remember(context) { context.getSharedPreferences("boardmaster_settings", 0) }
    val showLegalHints = settingsPrefs.getBoolean("show_legal_hints", true)
    val showCoordinates = settingsPrefs.getBoolean("chess_coordinates", true)
    val highlightLastMove = settingsPrefs.getBoolean("chess_highlight_last_move", true)
    val restoredPositions = remember(prefs) {
        prefs.getString("positions", null)?.split('\n')
            ?.mapNotNull { fen -> runCatching { ChessPosition.fromFen(fen) }.getOrNull() }
            ?.takeIf { it.isNotEmpty() } ?: listOf(ChessPosition.initial())
    }
    val positions = remember(prefs) {
        mutableStateListOf<ChessPosition>().apply { addAll(restoredPositions) }
    }
    var position by remember(prefs) { mutableStateOf(restoredPositions.last()) }
    val moves = remember(prefs) {
        mutableStateListOf<String>().apply {
            val savedMoves = prefs.getString("moves", "").orEmpty().split('\n').filter { it.isNotBlank() }
            addAll(savedMoves.take((restoredPositions.size - 1).coerceAtLeast(0)))
        }
    }
    var selected by remember { mutableStateOf<Int?>(null) }
    var promotionMove by remember { mutableStateOf<ChessMove?>(null) }
    var boardFlipped by remember { mutableStateOf(prefs.getBoolean("vs_ai", false) && !prefs.getBoolean("human_white", true)) }
    var drawClaimed by remember { mutableStateOf(false) }
    var drawOfferBy by remember { mutableStateOf<Boolean?>(null) }
    var agreedDraw by remember { mutableStateOf(false) }
    var resignedBy by remember { mutableStateOf<Boolean?>(null) }
    var confirmResign by remember { mutableStateOf(false) }
    var selectedClock by remember { mutableStateOf<ChessClockPreset?>(null) }
    var whiteSeconds by remember { mutableStateOf(0) }
    var blackSeconds by remember { mutableStateOf(0) }
    var clockStarted by remember { mutableStateOf(false) }
    var flaggedOut by remember { mutableStateOf<Boolean?>(null) }
    var showFenDialog by remember { mutableStateOf(false) }
    var fenInput by remember { mutableStateOf("") }
    var fenError by remember { mutableStateOf<String?>(null) }
    var showPgnDialog by remember { mutableStateOf(false) }
    var pgnText by remember { mutableStateOf("") }
    var playAgainstAi by remember { mutableStateOf(prefs.getBoolean("vs_ai", false)) }
    var humanPlaysWhite by remember { mutableStateOf(prefs.getBoolean("human_white", true)) }
    val pieceStyle = settingsPrefs.getString("piece_style", "Classic") ?: "Classic"
    val highContrast = settingsPrefs.getBoolean("high_contrast_board", false)
    val largeControls = settingsPrefs.getBoolean("large_controls", false)
    var aiDifficulty by remember { mutableStateOf(prefs.getInt("ai_level", 3).coerceIn(1, 8)) }
    var aiThinking by remember { mutableStateOf(false) }
    var resultRecorded by remember(prefs) { mutableStateOf(prefs.getBoolean("completed_recorded", false)) }

    val legal = position.legalMoves()
    val selectedMoves = selected?.let { from -> legal.filter { it.from == from } }.orEmpty()
    val checkmate = ChessRules.isCheckmate(position)
    val stalemate = ChessRules.isStalemate(position)
    val checked = position.isInCheck()
    val fivefoldDraw = ChessDrawRules.isFivefoldRepetition(positions)
    val seventyFiveMoveDraw = ChessDrawRules.isSeventyFiveMoveDraw(position)
    val insufficientMaterial = ChessDrawRules.isInsufficientMaterial(position)
    val canClaimDraw = ChessDrawRules.isThreefoldRepetition(positions) || ChessDrawRules.canClaimFiftyMoveDraw(position)
    val automaticDraw = stalemate || fivefoldDraw || seventyFiveMoveDraw || insufficientMaterial
    val gameOver = checkmate || automaticDraw || drawClaimed || agreedDraw || resignedBy != null || flaggedOut != null

    LaunchedEffect(gameOver) {
        if (gameOver && !resultRecorded) {
            val result = when {
                checkmate -> if (position.whiteToMove) "Black win" else "White win"
                flaggedOut == true -> "Black win"
                flaggedOut == false -> "White win"
                resignedBy == true -> "Black win"
                resignedBy == false -> "White win"
                else -> "Draw"
            }
            val finish = when {
                checkmate -> "Checkmate"
                flaggedOut != null -> "Time"
                resignedBy != null -> "Resignation"
                drawClaimed -> "Claimed draw"
                agreedDraw -> "Agreement"
                stalemate -> "Stalemate"
                fivefoldDraw -> "Fivefold repetition"
                seventyFiveMoveDraw -> "75-move rule"
                insufficientMaterial -> "Insufficient material"
                else -> "Draw"
            }
            LocalGameRecords.record(
                context, "Chess", "Standard", result, finish, moves.size,
                if (playAgainstAi) "AI" else "Local", moves.toList(),
                if (playAgainstAi) if (humanPlaysWhite) "White" else "Black" else null,
                positions.map { it.toFen() }
            )
            resultRecorded = true
            prefs.edit().putBoolean("completed_recorded", true).apply()
        }
    }

    fun saveGame() {
        if (!settingsPrefs.getBoolean("save_local_history", true)) {
            prefs.edit().remove("positions").remove("moves").apply()
            return
        }
        prefs.edit()
            .putString("positions", positions.joinToString("\n") { it.toFen() })
            .putString("moves", moves.joinToString("\n"))
            .putBoolean("vs_ai", playAgainstAi)
            .putInt("ai_level", aiDifficulty)
            .putBoolean("human_white", humanPlaysWhite)
            .apply()
    }

    fun resetGame() {
        position = ChessPosition.initial()
        positions.clear(); positions.add(position)
        moves.clear(); selected = null; promotionMove = null; drawClaimed = false
        drawOfferBy = null; agreedDraw = false; resignedBy = null; flaggedOut = null
        aiThinking = false
        resultRecorded = false
        prefs.edit().putBoolean("completed_recorded", false).apply()
        whiteSeconds = selectedClock?.seconds ?: 0
        blackSeconds = selectedClock?.seconds ?: 0
        clockStarted = selectedClock != null
        saveGame()
    }

    fun play(move: ChessMove) {
        val moverWhite = position.whiteToMove
        val notation = ChessNotation.toSan(position, move)
        if (selectedClock != null) {
            if (position.whiteToMove) whiteSeconds += selectedClock!!.increment
            else blackSeconds += selectedClock!!.increment
            clockStarted = true
        }
        position = position.play(move)
        GameFeedback.onMove(context)
        if (drawOfferBy != null && drawOfferBy != moverWhite) drawOfferBy = null
        positions.add(position)
        moves.add(notation)
        selected = null
        saveGame()
    }

    LaunchedEffect(position.toFen(), playAgainstAi, humanPlaysWhite, gameOver, aiDifficulty) {
        if (playAgainstAi && position.whiteToMove != humanPlaysWhite && !gameOver) {
            val thinkingPosition = position.toFen()
            aiThinking = true
            val response = withContext(Dispatchers.Default) {
                ChessAi.bestMove(position, aiDifficulty)
            }
            if (response != null && position.toFen() == thinkingPosition && playAgainstAi && !gameOver) {
                play(response)
            }
            aiThinking = false
        }
    }

    LaunchedEffect(clockStarted, position.whiteToMove, gameOver, selectedClock) {
        if (clockStarted && selectedClock != null && !gameOver) {
            while (true) {
                delay(1000)
                if (position.whiteToMove) {
                    whiteSeconds = (whiteSeconds - 1).coerceAtLeast(0)
                    if (whiteSeconds == 0) { flaggedOut = true; break }
                } else {
                    blackSeconds = (blackSeconds - 1).coerceAtLeast(0)
                    if (blackSeconds == 0) { flaggedOut = false; break }
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹  BACK", color = ChessBrass, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
            Spacer(Modifier.weight(1f))
            TextButton(onClick = {
                playAgainstAi = !playAgainstAi
                boardFlipped = playAgainstAi && !humanPlaysWhite
                resetGame()
            }) { Text(if (playAgainstAi) "Vs AI" else "Local", color = ChessBrass, fontSize = 10.sp) }
            if (playAgainstAi) {
                TextButton(onClick = { humanPlaysWhite = !humanPlaysWhite; boardFlipped = !humanPlaysWhite; resetGame(); saveGame() }) {
                    Text(if (humanPlaysWhite) "Play White" else "Play Black", color = ChessBrass, fontSize = 10.sp)
                }
                TextButton(onClick = { aiDifficulty = aiDifficulty % 8 + 1; resetGame() }) {
                    Text("Level $aiDifficulty", color = ChessBrass, fontSize = 10.sp)
                }
            }
            TextButton(onClick = {
                val nextIndex = (ChessClockPresets.indexOf(selectedClock) + 1) % ChessClockPresets.size
                selectedClock = ChessClockPresets[nextIndex]
                resetGame()
            }) { Text(selectedClock?.label ?: "Untimed", color = ChessBrass, fontSize = 10.sp) }
            Text("CHESS · OFFLINE", color = ChessMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2E)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("MATCH STATUS", color = ChessBrass, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text(
                when {
                checkmate -> if (position.whiteToMove) "Black wins by checkmate" else "White wins by checkmate"
                flaggedOut == true -> "White ran out of time · Black wins"
                flaggedOut == false -> "Black ran out of time · White wins"
                drawClaimed -> "Draw claimed under FIDE rules"
                agreedDraw -> "Draw by agreement"
                resignedBy == true -> "White resigned · Black wins"
                resignedBy == false -> "Black resigned · White wins"
                stalemate -> "Draw by stalemate"
                fivefoldDraw -> "Draw by fivefold repetition"
                seventyFiveMoveDraw -> "Draw by 75-move rule"
                insufficientMaterial -> "Draw by insufficient material"
                aiThinking -> "BoardMaster is thinking…"
                checked -> if (position.whiteToMove) "White to move · Check" else "Black to move · Check"
                else -> if (playAgainstAi && position.whiteToMove != humanPlaysWhite) "BoardMaster to move" else if (position.whiteToMove) "White to move" else "Black to move"
            },
            color = if (gameOver || checked) ChessBrass else ChessPaper,
            fontSize = 20.sp, fontWeight = FontWeight.SemiBold
            )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayerStrip(if (playAgainstAi && humanPlaysWhite) "BOARDMASTER" else "BLACK", !position.whiteToMove, Modifier.weight(1f), selectedClock?.let { formatClock(blackSeconds) })
            PlayerStrip(if (playAgainstAi && !humanPlaysWhite) "BOARDMASTER" else "WHITE", position.whiteToMove, Modifier.weight(1f), selectedClock?.let { formatClock(whiteSeconds) })
        }
        Column(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            for (displayRow in 0..7) {
                Row(modifier = Modifier.weight(1f)) {
                    for (displayCol in 0..7) {
                        val row = if (boardFlipped) displayRow else 7 - displayRow
                        val col = if (boardFlipped) 7 - displayCol else displayCol
                        val square = row * 8 + col
                        val piece = position.board[square]
                        val isSelected = selected == square
                        val isTarget = showLegalHints && selectedMoves.any { it.to == square }
                        val previousBoard = positions.getOrNull(positions.lastIndex - 1)?.board
                        val isLastMoveSquare = highlightLastMove && previousBoard != null && previousBoard[square] != position.board[square]
                        val base = if ((row + col) % 2 == 0) palette.lightSquare else palette.darkSquare
                        val cellColor = when {
                            isSelected -> BoardSelected
                            isTarget -> BoardHint
                            isLastMoveSquare -> Color(0xFFD9A62E)
                            else -> base
                        }
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f)
                                .background(cellColor)
                                .clickable(enabled = !gameOver && !aiThinking && (!playAgainstAi || position.whiteToMove == humanPlaysWhite)) {
                                    val chosenMove = selectedMoves.firstOrNull { it.to == square }
                                    when {
                                        chosenMove != null -> {
                                            if (chosenMove.promotion != null) promotionMove = chosenMove
                                            else play(chosenMove)
                                        }
                                        piece != '.' && piece.isUpperCase() == position.whiteToMove -> selected = square
                                        else -> selected = null
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (piece != '.') {
                                Text(
                                    if (pieceStyle == "Letter") piece.uppercaseChar().toString() else PieceGlyphs[piece] ?: piece.toString(),
                                    color = if (piece.isUpperCase()) Color(0xFFFAF7EF) else Color(0xFF172019),
                                    fontSize = if (largeControls) 38.sp else 33.sp
                                )
                            } else if (isTarget) {
                                Box(Modifier.padding(18.dp).fillMaxSize()
                                    .background(Color(0x66708050), RoundedCornerShape(50)))
                            }
                            if (showCoordinates && displayCol == 0) {
                                Text(('1' + row).toString(), color = Color(0xAA28352B),
                                    fontSize = 8.sp, modifier = Modifier.align(Alignment.TopStart).padding(2.dp))
                            }
                            if (showCoordinates && displayRow == 7) {
                                Text(('a' + col).toString(), color = Color(0xAA28352B),
                                    fontSize = 8.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(2.dp))
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { resetGame() }, modifier = Modifier.weight(1f).height(if (largeControls) 58.dp else 48.dp), colors = ButtonDefaults.buttonColors(containerColor = ChessBrass, contentColor = Color(0xFF080D1C))) {
                Text("New game")
            }
            OutlinedAction("Undo", enabled = positions.size > 1 && selectedClock == null) {
                val pliesToUndo = if (playAgainstAi) minOf(2, positions.size - 1) else 1
                repeat(pliesToUndo) {
                    positions.removeAt(positions.lastIndex)
                    if (moves.isNotEmpty()) moves.removeAt(moves.lastIndex)
                }
                position = positions.last()
                selected = null
                drawClaimed = false
                drawOfferBy = null; agreedDraw = false; resignedBy = null
                resultRecorded = false
                prefs.edit().putBoolean("completed_recorded", false).apply()
                saveGame()
            }
            OutlinedAction("Flip", enabled = true) { boardFlipped = !boardFlipped }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedAction("FEN import/export", enabled = true) {
                fenInput = position.toFen(); fenError = null; showFenDialog = true
            }
            OutlinedAction("Export PGN", enabled = moves.isNotEmpty()) {
                val result = when {
                    checkmate -> if (position.whiteToMove) "0-1" else "1-0"
                    flaggedOut == true || resignedBy == true -> "0-1"
                    flaggedOut == false || resignedBy == false -> "1-0"
                    stalemate || automaticDraw || drawClaimed || agreedDraw -> "1/2-1/2"
                    else -> "*"
                }
                pgnText = ChessNotation.toPgn(moves.toList(), result)
                showPgnDialog = true
            }
        }
        if (!gameOver && canClaimDraw) {
            OutlinedAction("Claim draw", enabled = true) { drawClaimed = true }
        }
        if (!gameOver) {
            if (!playAgainstAi) {
                when {
                    drawOfferBy == null -> OutlinedAction("Offer draw", enabled = true) { drawOfferBy = position.whiteToMove }
                    drawOfferBy != position.whiteToMove -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedAction("Accept draw", enabled = true) { agreedDraw = true }
                        OutlinedAction("Decline draw", enabled = true) { drawOfferBy = null }
                    }
                    else -> OutlinedAction("Withdraw draw offer", enabled = true) { drawOfferBy = null }
                }
            }
            OutlinedAction("Resign", enabled = !playAgainstAi || position.whiteToMove == humanPlaysWhite) {
                if (settingsPrefs.getBoolean("confirm_resign", true)) confirmResign = true
                else resignedBy = position.whiteToMove
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2E)), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("MOVE HISTORY", color = ChessMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                if (moves.isEmpty()) {
                    Text("Moves will appear here.", color = ChessMuted, fontSize = 12.sp)
                } else {
                    Text(moves.chunked(2).mapIndexed { index, pair ->
                        "${index + 1}. ${pair.joinToString("   ")}"
                    }.takeLast(4).joinToString("\n"), color = ChessPaper, fontSize = 12.sp)
                }
            }
        }
        Text(if (playAgainstAi) "Offline AI · Level $aiDifficulty · Standard chess rules" else "Local two-player · Standard chess rules and draw claims", color = ChessMuted, fontSize = 11.sp)
    }

    if (showFenDialog) {
        AlertDialog(
            onDismissRequest = { showFenDialog = false },
            title = { Text("FEN position") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = fenInput, onValueChange = { fenInput = it; fenError = null }, label = { Text("FEN") }, minLines = 2)
                    fenError?.let { Text(it, color = Color(0xFFE3A17B), fontSize = 11.sp) }
                    Text("The field starts with the current position. Copy it or replace it with a FEN to load.", color = ChessMuted, fontSize = 11.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { ChessPosition.fromFen(fenInput.trim()) }
                        .onSuccess { imported ->
                            position = imported
                            positions.clear(); positions.add(imported)
                            moves.clear(); selected = null; promotionMove = null
                            drawClaimed = false; drawOfferBy = null; agreedDraw = false; resignedBy = null; flaggedOut = null
                            resultRecorded = false
                            prefs.edit().putBoolean("completed_recorded", false).apply()
                            whiteSeconds = selectedClock?.seconds ?: 0; blackSeconds = selectedClock?.seconds ?: 0
                            clockStarted = selectedClock != null
                            saveGame()
                            showFenDialog = false
                        }
                        .onFailure { fenError = it.message ?: "Invalid FEN position" }
                }) { Text("Load FEN") }
            },
            dismissButton = { TextButton(onClick = { showFenDialog = false }) { Text("Close") } }
        )
    }

    if (showPgnDialog) {
        AlertDialog(
            onDismissRequest = { showPgnDialog = false },
            title = { Text("PGN export") },
            text = { OutlinedTextField(value = pgnText, onValueChange = {}, readOnly = true, minLines = 3) },
            confirmButton = { TextButton(onClick = { showPgnDialog = false }) { Text("Close") } }
        )
    }

    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text("Resign this game?") },
            text = { Text(if (position.whiteToMove) "White will resign and Black will win." else "Black will resign and White will win.") },
            confirmButton = {
                TextButton(onClick = {
                    resignedBy = position.whiteToMove
                    confirmResign = false
                }) { Text("Resign") }
            },
            dismissButton = { TextButton(onClick = { confirmResign = false }) { Text("Cancel") } }
        )
    }

    promotionMove?.let { pending ->
        AlertDialog(
            onDismissRequest = { promotionMove = null },
            title = { Text("Promote pawn") },
            text = {
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    listOf('q', 'r', 'b', 'n').forEach { choice ->
                        TextButton(onClick = {
                            play(pending.copy(promotion = choice))
                            promotionMove = null
                        }) {
                            Text(PieceGlyphs[if (position.whiteToMove) choice.uppercaseChar() else choice] ?: choice.toString(),
                                fontSize = 28.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { promotionMove = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PlayerStrip(label: String, active: Boolean, modifier: Modifier = Modifier, clock: String? = null) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(
        containerColor = if (active) Color(0xFF1A2742) else Color(0xFF111A2E)
    )) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(label, color = if (active) ChessBrass else ChessMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(clock ?: if (active) "To move" else "Waiting", color = ChessPaper, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun OutlinedAction(label: String, enabled: Boolean, onClick: () -> Unit) {
    TextButton(onClick = onClick, enabled = enabled) {
        Text(label, color = if (enabled) ChessPaper else ChessMuted)
    }
}

private fun formatClock(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
