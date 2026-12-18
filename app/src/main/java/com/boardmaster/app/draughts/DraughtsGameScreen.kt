package com.boardmaster.app.draughts

import com.boardmaster.app.GameFeedback
import com.boardmaster.app.settings.loadBoardPalette
import com.boardmaster.app.records.LocalGameRecords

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
import androidx.compose.ui.platform.LocalContext

private val DraughtsLight = Color(0xFFE8DCC2)
private val DraughtsDark = Color(0xFF6B4B2E)
private val DraughtsSelected = Color(0xFFD9A62E)
private val DraughtsTarget = Color(0xFF4D83FF)
private val DraughtsPaper = Color(0xFFF5F7FC)
private val DraughtsMuted = Color(0xFFAAB6CC)
private val DraughtsBrass = Color(0xFFD9A62E)

@Composable
fun DraughtsGameScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = remember(context) { loadBoardPalette(context, "checkers") }
    val prefs = remember(context) { context.getSharedPreferences("boardmaster_draughts_local", 0) }
    val settingsPrefs = remember(context) { context.getSharedPreferences("boardmaster_settings", 0) }
    val showLegalHints = settingsPrefs.getBoolean("show_legal_hints", true)
    val highlightLastMove = settingsPrefs.getBoolean("checkers_highlight_last_move", true)
    val pieceStyle = settingsPrefs.getString("piece_style", "Classic") ?: "Classic"
    val highContrast = settingsPrefs.getBoolean("high_contrast_board", false)
    val largeControls = settingsPrefs.getBoolean("large_controls", false)
    var rules by remember { mutableStateOf(loadDraughtsRules(prefs.getString("rules", "english"))) }
    val restored = remember(prefs) { loadDraughtsHistory(prefs, rules) }
    val history = remember { mutableStateListOf<DraughtsPosition>().apply { addAll(restored) } }
    var position by remember { mutableStateOf(history.last()) }
    val moves = remember {
        mutableStateListOf<String>().apply {
            val saved = prefs.getString("moves", "").orEmpty().split('\n').filter { it.isNotBlank() }
            addAll(saved.take((history.size - 1).coerceAtLeast(0)))
        }
    }
    var selected by remember { mutableStateOf<Int?>(null) }
    var drawOfferBy by remember { mutableStateOf<DraughtsSide?>(null) }
    var agreedDraw by remember { mutableStateOf(false) }
    var resignedBy by remember { mutableStateOf<DraughtsSide?>(null) }
    var confirmResign by remember { mutableStateOf(false) }
    var vsAi by remember { mutableStateOf(prefs.getBoolean("vs_ai", false)) }
    var humanSide by remember { mutableStateOf(runCatching { DraughtsSide.valueOf(prefs.getString("human_side", "WHITE") ?: "WHITE") }.getOrDefault(DraughtsSide.WHITE)) }
    var aiLevel by remember { mutableStateOf(prefs.getInt("ai_level", 4).coerceIn(1, 8)) }
    var aiThinking by remember { mutableStateOf(false) }
    var resultRecorded by remember(prefs) { mutableStateOf(prefs.getBoolean("completed_recorded", false)) }

    val legal = position.legalMoves(rules)
    val selectedMoves = selected?.let { from -> legal.filter { it.from == from } }.orEmpty()
    val noMoves = DraughtsEngine.isGameOver(position, rules)
    val repetitionDraw = DraughtsDrawRules.isThreefoldRepetition(position)
    val quietMoveDraw = when (rules.id) {
        "english" -> DraughtsDrawRules.isEnglishFortyMoveDraw(position)
        "international" -> DraughtsDrawRules.isInternationalTwentyFiveMoveDraw(position)
        else -> false
    }
    val draw = repetitionDraw || quietMoveDraw
    val gameOver = noMoves || draw || agreedDraw || resignedBy != null
    val status = when {
        aiThinking -> "AI thinking…"
        agreedDraw -> "Draw by agreement"
        resignedBy == DraughtsSide.WHITE -> "White resigned · Black wins"
        resignedBy == DraughtsSide.BLACK -> "Black resigned · White wins"
        draw -> if (repetitionDraw) "Draw by threefold repetition" else "Draw by quiet-king move rule"
        noMoves -> if (position.sideToMove == DraughtsSide.WHITE) "Black wins" else "White wins"
        position.sideToMove == DraughtsSide.WHITE -> "White to move"
        else -> "Black to move"
    }

    LaunchedEffect(gameOver) {
        if (gameOver && !resultRecorded) {
            val result = when {
                resignedBy == DraughtsSide.WHITE -> "Black win"
                resignedBy == DraughtsSide.BLACK -> "White win"
                noMoves && position.sideToMove == DraughtsSide.WHITE -> "Black win"
                noMoves && position.sideToMove == DraughtsSide.BLACK -> "White win"
                else -> "Draw"
            }
            val finish = when {
                resignedBy != null -> "Resignation"
                noMoves -> "No legal moves"
                repetitionDraw -> "Threefold repetition"
                quietMoveDraw -> "Quiet-move rule"
                agreedDraw -> "Agreement"
                else -> "Draw"
            }
            LocalGameRecords.record(
                context, "Checkers", rules.id, result, finish, moves.size,
                if (vsAi) "AI" else "Local", moves.toList(),
                if (vsAi) if (humanSide == DraughtsSide.WHITE) "White" else "Black" else null,
                history.map { it.toSaveToken() }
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
            .putString("rules", rules.id)
            .putString("positions", history.joinToString("\n") { it.toSaveToken() })
            .putString("moves", moves.joinToString("\n"))
            .putBoolean("vs_ai", vsAi)
            .putString("human_side", humanSide.name)
            .putInt("ai_level", aiLevel)
            .apply()
    }

    fun resetGame() {
        position = DraughtsPosition.initial(rules)
        history.clear(); history.add(position)
        moves.clear(); selected = null; drawOfferBy = null
        agreedDraw = false; resignedBy = null; aiThinking = false
        resultRecorded = false
        prefs.edit().putBoolean("completed_recorded", false).apply()
        saveGame()
    }

    fun play(move: DraughtsMove) {
        val mover = position.sideToMove
        position = position.play(move, rules)
        GameFeedback.onMove(context)
        if (drawOfferBy != null && drawOfferBy != mover) drawOfferBy = null
        history.add(position)
        moves.add(DraughtsNotation.format(move, rules))
        selected = null
        saveGame()
    }

    LaunchedEffect(position, rules, vsAi, humanSide, aiLevel, gameOver) {
        if (vsAi && !gameOver && position.sideToMove != humanSide) {
            aiThinking = true
            val snapshot = position
            val move = withContext(Dispatchers.Default) {
                DraughtsAi.chooseMove(snapshot, rules, aiLevel)?.move
            }
            aiThinking = false
            if (position === snapshot && move != null) play(move)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹  BACK", color = DraughtsBrass, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
            Spacer(Modifier.weight(1f))
            Text("CHECKERS · ${rules.id.uppercase()}", color = DraughtsMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2E)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("MATCH STATUS", color = DraughtsBrass, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                Text(status, color = if (gameOver) DraughtsBrass else DraughtsPaper, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = {
                rules = when (rules.id) {
                    "english" -> DraughtsVariants.INTERNATIONAL
                    "international" -> DraughtsVariants.RUSSIAN
                    else -> DraughtsVariants.ENGLISH
                }
                resetGame()
            }) { Text(rules.id.uppercase(), color = DraughtsBrass) }
            TextButton(onClick = { vsAi = !vsAi; resetGame() }) { Text(if (vsAi) "Two players" else "Play vs AI", color = DraughtsPaper) }
            if (vsAi) {
                TextButton(onClick = { aiLevel = if (aiLevel == 8) 1 else aiLevel + 1 }) { Text("AI $aiLevel", color = DraughtsMuted) }
                TextButton(onClick = { humanSide = if (humanSide == DraughtsSide.WHITE) DraughtsSide.BLACK else DraughtsSide.WHITE; resetGame() }) {
                    Text(if (humanSide == DraughtsSide.WHITE) "Play White" else "Play Black", color = DraughtsMuted)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayerLabel("BLACK", position.sideToMove == DraughtsSide.BLACK, Modifier.weight(1f))
            PlayerLabel("WHITE", position.sideToMove == DraughtsSide.WHITE, Modifier.weight(1f))
        }
        Column(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            for (row in 0 until position.size) {
                Row(modifier = Modifier.weight(1f)) {
                    for (col in 0 until position.size) {
                        val boardRow = if (vsAi && humanSide == DraughtsSide.BLACK) position.size - 1 - row else row
                        val boardCol = if (vsAi && humanSide == DraughtsSide.BLACK) position.size - 1 - col else col
                        val square = boardRow * position.size + boardCol
                        val playable = (boardRow + boardCol) % 2 == rules.darkSquareParity
                        val piece = position.board[square]
                        val isSelected = selected == square
                        val isTarget = showLegalHints && selectedMoves.any { it.destination == square }
                        val previousBoard = history.getOrNull(history.lastIndex - 1)?.board
                        val isLastMoveSquare = highlightLastMove && previousBoard != null && previousBoard[square] != position.board[square]
                        val colour = when {
                            !playable -> palette.lightSquare
                            isSelected -> DraughtsSelected
                            isTarget -> DraughtsTarget
                            isLastMoveSquare -> Color(0xFFD9A62E)
                            else -> palette.darkSquare
                        }
                        Box(
                            modifier = Modifier.weight(1f).aspectRatio(1f).background(colour)
                                .clickable(enabled = playable && !gameOver && !aiThinking && (!vsAi || position.sideToMove == humanSide)) {
                                    val chosen = selectedMoves.firstOrNull { it.destination == square }
                                    when {
                                        chosen != null -> play(chosen)
                                        piece != '.' && piece.lowercaseChar() ==
                                            if (position.sideToMove == DraughtsSide.WHITE) 'w' else 'b' -> selected = square
                                        else -> selected = null
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (piece != '.') {
                                val white = piece.lowercaseChar() == 'w'
                                Box(
                                    modifier = Modifier.fillMaxSize(0.78f).background(
                                        if (white) Color(0xFFF7F2E7) else Color(0xFF202A24),
                                        CircleShape
                                    ).padding(2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (piece.isUpperCase()) "♛" else "●",
                                        color = if (white) Color(0xFF29372E) else Color(0xFFF5F7FC),
                                        fontSize = if (position.size == 10) 18.sp else 23.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            } else if (isTarget) {
                                Box(Modifier.fillMaxSize(0.25f).background(Color(0x99708050), CircleShape))
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { resetGame() }, modifier = Modifier.weight(1f).height(if (largeControls) 58.dp else 48.dp), colors = ButtonDefaults.buttonColors(containerColor = DraughtsBrass, contentColor = Color(0xFF080D1C))) {
                Text("New game")
            }
            TextButton(onClick = {
                if (history.size > 1) {
                    history.removeAt(history.lastIndex)
                    position = history.last()
                    if (moves.isNotEmpty()) moves.removeAt(moves.lastIndex)
                    selected = null; drawOfferBy = null; agreedDraw = false; resignedBy = null
                    resultRecorded = false
                    prefs.edit().putBoolean("completed_recorded", false).apply()
                    saveGame()
                }
            }, enabled = history.size > 1 && !vsAi) { Text("Undo", color = DraughtsPaper) }
        }
        if (!gameOver) {
            if (!vsAi) {
                when {
                    drawOfferBy == null -> TextButton(onClick = { drawOfferBy = position.sideToMove }) {
                        Text("Offer draw", color = DraughtsPaper)
                    }
                    drawOfferBy != position.sideToMove -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { agreedDraw = true }) { Text("Accept draw", color = DraughtsBrass) }
                        TextButton(onClick = { drawOfferBy = null }) { Text("Decline draw", color = DraughtsPaper) }
                    }
                }
            }
            TextButton(onClick = {
                if (settingsPrefs.getBoolean("confirm_resign", true)) confirmResign = true
                else resignedBy = position.sideToMove
            }, enabled = !aiThinking && (!vsAi || position.sideToMove == humanSide)) { Text("Resign", color = DraughtsPaper) }
        }
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2E)), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("MOVE HISTORY", color = DraughtsMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text(if (moves.isEmpty()) "Moves will appear here." else moves.takeLast(5).joinToString("   "), color = DraughtsPaper, fontSize = 12.sp)
            }
        }
        Text(if (vsAi) "Offline AI · Level $aiLevel · ${rules.id.replace('_', ' ')} rules" else "Local two-player · ${rules.id.replace('_', ' ')} rules", color = DraughtsMuted, fontSize = 11.sp)
    }
    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text("Resign this game?") },
            text = { Text(if (position.sideToMove == DraughtsSide.WHITE) "White will resign and Black will win." else "Black will resign and White will win.") },
            confirmButton = { TextButton(onClick = { resignedBy = position.sideToMove; confirmResign = false }) { Text("Resign") } },
            dismissButton = { TextButton(onClick = { confirmResign = false }) { Text("Cancel") } }
        )
    }
}

private fun squareLabel(square: Int, size: Int): String =
    "${'a' + square % size}${size - square / size}"

@Composable
private fun PlayerLabel(label: String, active: Boolean, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(
        containerColor = if (active) Color(0xFF1A2742) else Color(0xFF111A2E)
    )) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(label, color = if (active) DraughtsBrass else DraughtsMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(if (active) "To move" else "Waiting", color = DraughtsPaper, fontSize = 12.sp)
        }
    }
}

private fun loadDraughtsRules(id: String?): DraughtsRuleset = when (id) {
    "international" -> DraughtsVariants.INTERNATIONAL
    "russian" -> DraughtsVariants.RUSSIAN
    else -> DraughtsVariants.ENGLISH
}

private fun DraughtsPosition.toSaveToken(): String =
    "${size}|${board.concatToString()}|${sideToMove.name}|${quietKingPlies}"

private fun loadDraughtsHistory(
    prefs: android.content.SharedPreferences,
    rules: DraughtsRuleset
): List<DraughtsPosition> {
    val tokens = prefs.getString("positions", null)?.split('\n').orEmpty()
    if (tokens.isEmpty()) return listOf(DraughtsPosition.initial(rules))
    return runCatching {
        val parsed = tokens.map { token ->
            val parts = token.split('|')
            require(parts.size == 4)
            val size = parts[0].toInt()
            require(size == rules.boardSize && parts[1].length == size * size)
            require(parts[1].all { it in ".wWbB" })
            val side = DraughtsSide.valueOf(parts[2])
            val quiet = parts[3].toInt().coerceAtLeast(0)
            Triple(parts[1].toCharArray(), side, quiet)
        }
        parsed.mapIndexed { index, entry ->
            val keys = parsed.take(index + 1).map { DraughtsEngine.positionKey(it.first, it.second) }
            DraughtsPosition(rules.boardSize, entry.first, entry.second, entry.third, keys)
        }
    }.getOrElse { listOf(DraughtsPosition.initial(rules)) }
}
