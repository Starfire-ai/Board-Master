package com.boardmaster.app.draughts

import com.boardmaster.app.GameFeedback
import com.boardmaster.app.settings.loadBoardPalette
import com.boardmaster.app.records.LocalGameRecords

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
        modifier = Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "‹  BACK",
                color = DraughtsBrass,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = .8.sp,
                modifier = Modifier.clickable(onClick = onBack).padding(vertical = 9.dp)
            )
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("BOARDMASTER", color = DraughtsMuted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("DRAUGHTS  ·  ${rules.id.uppercase()}", color = DraughtsBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, DraughtsBrass.copy(alpha = .28f), RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111C32)),
            shape = RoundedCornerShape(18.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.background(DraughtsBrass.copy(alpha = .13f), RoundedCornerShape(12.dp)).padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (gameOver) "♛" else "♟", color = DraughtsBrass, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        if (gameOver) "MATCH COMPLETE" else if (aiThinking) "COMPUTER TURN" else "MATCH IN PROGRESS",
                        color = DraughtsBrass, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp
                    )
                    Text(status, color = DraughtsPaper, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
                if (vsAi) {
                    Text("AI\nLEVEL $aiLevel", color = DraughtsMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayerLabel("BLACK", position.sideToMove == DraughtsSide.BLACK, Modifier.weight(1f))
            PlayerLabel("WHITE", position.sideToMove == DraughtsSide.WHITE, Modifier.weight(1f))
        }

        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, DraughtsBrass.copy(alpha = .42f), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0C1425)),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(7.dp)) {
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
                                val lightSquare = if (highContrast) Color(0xFFF7F4EB) else palette.lightSquare
                                val darkSquare = if (highContrast) Color(0xFF382B28) else palette.darkSquare
                                val colour = when {
                                    !playable -> lightSquare
                                    isSelected -> DraughtsSelected
                                    isTarget -> DraughtsTarget
                                    isLastMoveSquare -> Color(0xFFB78A2B)
                                    else -> darkSquare
                                }
                                Box(
                                    modifier = Modifier.weight(1f).aspectRatio(1f)
                                        .background(colour)
                                        .clickable(
                                            enabled = playable && !gameOver && !aiThinking &&
                                                (!vsAi || position.sideToMove == humanSide)
                                        ) {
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
                                        val outer = if (white) Color(0xFFF4E9D2) else Color(0xFF17202C)
                                        val inner = if (white) Color(0xFFFFFCF4) else Color(0xFF26364A)
                                        Box(
                                            modifier = Modifier.fillMaxSize(.82f)
                                                .background(outer, CircleShape)
                                                .border(1.dp, if (white) Color(0xFFB7A27C) else Color(0xFF65758A), CircleShape)
                                                .padding(2.dp)
                                                .background(inner, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (piece.isUpperCase()) {
                                                Text("♛", color = if (white) Color(0xFF8D6420) else DraughtsBrass,
                                                    fontSize = if (position.size == 10) 17.sp else 21.sp, fontWeight = FontWeight.Bold)
                                            } else if (pieceStyle == "Letter") {
                                                Text(if (white) "W" else "B", color = if (white) Color(0xFF344154) else DraughtsPaper,
                                                    fontSize = if (position.size == 10) 12.sp else 15.sp, fontWeight = FontWeight.ExtraBold)
                                            }
                                        }
                                    } else if (isTarget) {
                                        Box(
                                            Modifier.fillMaxSize(.25f)
                                                .background(Color(0xCCF4D47B), CircleShape)
                                                .border(1.dp, Color(0xFF624715), CircleShape)
                                        )
                                    }
                                    if (isSelected) {
                                        Box(Modifier.fillMaxSize().border(2.dp, Color(0xFFFFE49A)))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = { resetGame() },
                modifier = Modifier.weight(1f).height(if (largeControls) 56.dp else 48.dp),
                shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DraughtsBrass, contentColor = Color(0xFF101727))
            ) {
                Text("New game", fontWeight = FontWeight.Bold)
            }
            TextButton(
                onClick = {
                    if (history.size > 1) {
                        history.removeAt(history.lastIndex)
                        position = history.last()
                        if (moves.isNotEmpty()) moves.removeAt(moves.lastIndex)
                        selected = null; drawOfferBy = null; agreedDraw = false; resignedBy = null
                        resultRecorded = false
                        prefs.edit().putBoolean("completed_recorded", false).apply()
                        saveGame()
                    }
                },
                enabled = history.size > 1 && !vsAi
            ) { Text("Undo", color = if (history.size > 1 && !vsAi) DraughtsPaper else DraughtsMuted) }
        }

        if (!gameOver) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2E)),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!vsAi) {
                        when {
                            drawOfferBy == null -> TextButton(onClick = { drawOfferBy = position.sideToMove }) {
                                Text("Offer draw", color = DraughtsPaper, fontSize = 12.sp)
                            }
                            drawOfferBy != position.sideToMove -> {
                                TextButton(onClick = { agreedDraw = true }) { Text("Accept draw", color = DraughtsBrass, fontSize = 12.sp) }
                                TextButton(onClick = { drawOfferBy = null }) { Text("Decline", color = DraughtsPaper, fontSize = 12.sp) }
                            }
                        }
                    } else {
                        Text("Offline computer opponent", color = DraughtsMuted, fontSize = 10.sp, modifier = Modifier.padding(start = 7.dp))
                    }
                    TextButton(
                        onClick = {
                            if (settingsPrefs.getBoolean("confirm_resign", true)) confirmResign = true
                            else resignedBy = position.sideToMove
                        },
                        enabled = !aiThinking && (!vsAi || position.sideToMove == humanSide)
                    ) { Text("Resign", color = DraughtsMuted, fontSize = 12.sp) }
                }
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF111A2E)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(horizontal = 13.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("MOVE HISTORY", color = DraughtsBrass, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
                    Spacer(Modifier.weight(1f))
                    Text("${moves.size} moves", color = DraughtsMuted, fontSize = 10.sp)
                }
                Text(
                    if (moves.isEmpty()) "Your moves will appear here." else moves.takeLast(8).joinToString("   ·   "),
                    color = DraughtsPaper, fontSize = 12.sp, lineHeight = 18.sp
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                if (vsAi) "OFFLINE AI  ·  LEVEL $aiLevel  ·  ${rules.id.uppercase()} RULES"
                else "LOCAL TWO-PLAYER  ·  ${rules.id.uppercase()} RULES",
                color = DraughtsMuted, fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = .7.sp
            )
        }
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
