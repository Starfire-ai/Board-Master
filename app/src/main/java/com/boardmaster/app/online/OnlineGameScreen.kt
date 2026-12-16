package com.boardmaster.app.online

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boardmaster.app.BoardMasterAuthRepository
import com.boardmaster.app.GameFeedback
import com.boardmaster.app.records.LocalGameRecords
import com.boardmaster.app.chess.ChessMove
import com.boardmaster.app.chess.ChessPosition
import com.boardmaster.app.chess.ChessRules
import com.boardmaster.app.draughts.DraughtsEngine
import com.boardmaster.app.draughts.DraughtsMove
import com.boardmaster.app.draughts.DraughtsPosition
import com.boardmaster.app.draughts.DraughtsRuleset
import com.boardmaster.app.draughts.DraughtsSide
import com.boardmaster.app.draughts.DraughtsVariants
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject

private val LivePanel = Color(0xFF111A2E)
private val LivePaper = Color(0xFFF5F7FC)
private val LiveMuted = Color(0xFFAAB6CC)
private val LiveBrass = Color(0xFFD9A62E)
private val LiveBlue = Color(0xFF245BFF)
private val LiveLightSquare = Color(0xFFE8DCC2)
private val LiveDarkSquare = Color(0xFF6B4B2E)

private fun rulesFor(variant: String): DraughtsRuleset = when (variant) {
    "international" -> DraughtsVariants.INTERNATIONAL
    "russian" -> DraughtsVariants.RUSSIAN
    else -> DraughtsVariants.ENGLISH
}

private fun DraughtsPosition.toOnlineToken(): String =
    "${size}|${board.concatToString()}|${sideToMove.name}|${quietKingPlies}"

private fun parseOnlineDraughtsToken(token: String, rules: DraughtsRuleset): DraughtsPosition {
    val parts = token.split('|')
    require(parts.size == 4)
    val size = parts[0].toInt()
    require(size == rules.boardSize && parts[1].length == size * size)
    val board = parts[1].toCharArray()
    val side = DraughtsSide.valueOf(parts[2])
    val key = DraughtsEngine.positionKey(board, side)
    return DraughtsPosition(size, board, side, parts[3].toInt(), listOf(key))
}

@Composable
fun OnlineGameScreen(sessionId: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val userId = BoardMasterAuthRepository().currentUserId().orEmpty()
    var session by remember(sessionId) { mutableStateOf<JSONObject?>(null) }
    var remoteMoves by remember(sessionId) { mutableStateOf<List<JSONObject>>(emptyList()) }
    val recordPrefs = remember(sessionId) { context.getSharedPreferences("boardmaster_online_records", Context.MODE_PRIVATE) }
    var resultRecorded by remember(sessionId) { mutableStateOf(recordPrefs.getBoolean("recorded_$sessionId", false)) }
    var chessPosition by remember(sessionId) { mutableStateOf(ChessPosition.initial()) }
    var draughtsPosition by remember(sessionId) { mutableStateOf(DraughtsPosition.initial(DraughtsVariants.ENGLISH)) }
    var selectedSquare by remember(sessionId) { mutableStateOf<Int?>(null) }
    var pendingPromotion by remember(sessionId) { mutableStateOf<List<ChessMove>?>(null) }
    var confirmResign by remember(sessionId) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var refreshCount by remember { mutableIntStateOf(0) }

    val gameType = session?.optString("game_type").orEmpty()
    val variant = session?.optString("variant").orEmpty()
    val rules = remember(variant) { rulesFor(variant) }
    val state = session?.optJSONObject("game_state")
    val playerOneId = session?.optString("player_one_id").orEmpty()
    val playerTwoId = session?.optString("player_two_id").orEmpty()
    val isPlayerOne = userId == playerOneId
    val isMyTurn = userId.isNotBlank() && state?.optString("next_player_id") == userId
    val status = session?.optString("status").orEmpty()
    val ply = state?.optInt("ply", 0) ?: 0
    val myDraughtsSide = if (isPlayerOne) {
        if (rules.whiteStarts) DraughtsSide.WHITE else DraughtsSide.BLACK
    } else {
        if (rules.whiteStarts) DraughtsSide.BLACK else DraughtsSide.WHITE
    }

    suspend fun refreshMatch() {
        val response = OnlineGameApi.call(context, "get", mapOf("session_id" to sessionId))
        val updatedSession = response.optJSONObject("session") ?: return
        session = updatedSession
        val moveArray = response.optJSONArray("moves")
        remoteMoves = if (moveArray == null) emptyList() else
            (0 until moveArray.length()).mapNotNull { moveArray.optJSONObject(it) }
        val gameState = updatedSession.optJSONObject("game_state")
        if (updatedSession.optString("game_type") == "chess") {
            val fen = gameState?.optString("fen").orEmpty()
            if (fen.isNotBlank() && fen != chessPosition.toFen()) {
                runCatching { ChessPosition.fromFen(fen) }.onSuccess { chessPosition = it }
            }
        } else {
            val token = gameState?.optString("token").orEmpty()
            val sessionRules = rulesFor(updatedSession.optString("variant"))
            if (token.isNotBlank() && token != draughtsPosition.toOnlineToken()) {
                runCatching { parseOnlineDraughtsToken(token, sessionRules) }
                    .onSuccess { draughtsPosition = it }
            } else if (token.isBlank()) {
                val initial = DraughtsPosition.initial(sessionRules)
                if (initial.toOnlineToken() != draughtsPosition.toOnlineToken()) draughtsPosition = initial
            }
        }
        refreshCount++
    }

    LaunchedEffect(sessionId) {
        while (true) {
            runCatching { refreshMatch() }
                .onFailure { notice = it.message ?: "Connection interrupted. Reconnecting…" }
            delay(1800)
        }
    }

    LaunchedEffect(session?.optString("status"), session?.optString("result"), remoteMoves.size) {
        val finishedSession = session
        val resultCode = finishedSession?.optString("result").orEmpty()
        if (finishedSession?.optString("status") == "completed" && !resultRecorded) {
            val playerOneSide = if (finishedSession.optString("game_type") == "chess" || rules.whiteStarts) "White" else "Black"
            val playerTwoSide = if (playerOneSide == "White") "Black" else "White"
            val winnerSide = when (resultCode) {
                "player_one_win" -> playerOneSide
                "player_two_win" -> playerTwoSide
                "draw" -> "Draw"
                else -> "Abandoned"
            }
            val resultText = if (winnerSide == "Draw") "Draw" else "$winnerSide win"
            val mySide = if (isPlayerOne) playerOneSide else playerTwoSide
            val gameName = if (finishedSession.optString("game_type") == "chess") "Chess" else "Checkers"
            val snapshots = mutableListOf(
                if (gameName == "Chess") ChessPosition.initial().toFen()
                else DraughtsPosition.initial(rules).toOnlineToken()
            )
            val notation = remoteMoves.map { item ->
                val move = item.optJSONObject("move_data") ?: JSONObject()
                val resulting = item.optJSONObject("resulting_state") ?: JSONObject()
                val snapshot = if (gameName == "Chess") resulting.optString("fen") else resulting.optString("token")
                if (snapshot.isNotBlank()) snapshots.add(snapshot)
                if (gameName == "Chess") move.optString("uci")
                else move.optString("from") + "×" + move.optString("landings").replace(',', '×')
            }
            LocalGameRecords.record(
                context = context,
                game = gameName,
                variant = finishedSession.optString("variant"),
                result = resultText,
                finishReason = "Online match",
                moveCount = remoteMoves.size,
                mode = "Online",
                moves = notation,
                playerSide = mySide,
                snapshots = snapshots
            )
            recordPrefs.edit().putBoolean("recorded_$sessionId", true).apply()
            resultRecorded = true
        }
    }

    fun submitChessMove(move: ChessMove) {
        if (busy || !isMyTurn || status != "active") return
        scope.launch {
            busy = true
            notice = ""
            val next = runCatching { chessPosition.play(move) }.getOrElse {
                notice = "That move is no longer legal."
                busy = false
                return@launch
            }
            val nextPlayer = if (isPlayerOne) playerTwoId else playerOneId
            val nextPly = ply + 1
            val nextState = JSONObject()
                .put("ply", nextPly)
                .put("next_player_id", nextPlayer)
                .put("fen", next.toFen())
            val moveData = JSONObject().put("uci", move.toUci())
            runCatching {
                OnlineGameApi.call(context, "move", mapOf(
                    "session_id" to sessionId,
                    "ply" to nextPly,
                    "move_data" to moveData,
                    "resulting_state" to nextState
                ))
            }.onSuccess {
                chessPosition = next
                GameFeedback.onMove(context)
                if (next.legalMoves().isEmpty()) {
                    val result = when {
                        next.isInCheck() -> if (isPlayerOne) "player_one_win" else "player_two_win"
                        else -> "draw"
                    }
                    runCatching { OnlineGameApi.call(context, "finish", mapOf("session_id" to sessionId, "result" to result)) }
                }
                runCatching { refreshMatch() }
            }.onFailure { notice = it.message ?: "Move could not be sent. Try again." }
            busy = false
        }
    }

    fun submitDraughtsMove(move: DraughtsMove) {
        if (busy || !isMyTurn || status != "active") return
        scope.launch {
            busy = true
            notice = ""
            val next = runCatching { draughtsPosition.play(move, rules) }.getOrElse {
                notice = "That move is no longer legal."
                busy = false
                return@launch
            }
            val nextPlayer = if (isPlayerOne) playerTwoId else playerOneId
            val nextPly = ply + 1
            val nextState = JSONObject()
                .put("ply", nextPly)
                .put("next_player_id", nextPlayer)
                .put("token", next.toOnlineToken())
            val moveData = JSONObject()
                .put("from", move.from)
                .put("landings", move.landings.joinToString(","))
                .put("captured", move.captured.joinToString(","))
            runCatching {
                OnlineGameApi.call(context, "move", mapOf(
                    "session_id" to sessionId,
                    "ply" to nextPly,
                    "move_data" to moveData,
                    "resulting_state" to nextState
                ))
            }.onSuccess {
                draughtsPosition = next
                GameFeedback.onMove(context)
                if (next.legalMoves(rules).isEmpty()) {
                    val result = if (isPlayerOne) "player_one_win" else "player_two_win"
                    runCatching { OnlineGameApi.call(context, "finish", mapOf("session_id" to sessionId, "result" to result)) }
                }
                runCatching { refreshMatch() }
            }.onFailure { notice = it.message ?: "Move could not be sent. Try again." }
            busy = false
        }
    }

    val chessLegal = if (gameType == "chess") chessPosition.legalMoves() else emptyList()
    val chessSelectedMoves = selectedSquare?.let { from -> chessLegal.filter { it.from == from } }.orEmpty()
    val draughtsLegal = if (gameType == "draughts") draughtsPosition.legalMoves(rules) else emptyList()
    val draughtsSelectedMoves = selectedSquare?.let { from -> draughtsLegal.filter { it.from == from } }.orEmpty()

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹  BACK", color = LiveBrass, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
            Spacer(Modifier.weight(1f))
            Text("ONLINE MATCH", color = LiveBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        if (session == null) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LiveBrass)
            }
        } else {
            val current = session!!
            val typeLabel = if (gameType == "chess") "Chess" else "Checkers · $variant"
            Text(typeLabel, color = LivePaper, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Text(
                when {
                    status == "waiting" -> "Waiting for an opponent to join. Share the match ID below."
                    status == "completed" -> "Match completed · ${current.optString("result").replace('_', ' ')}"
                    status == "cancelled" -> "This match was cancelled."
                    isMyTurn -> "Your turn · Move $ply"
                    else -> "Opponent's turn · Move $ply"
                },
                color = if (isMyTurn) LiveBrass else LiveMuted,
                fontSize = 12.sp
            )
            if (status == "waiting") {
                Card(colors = CardDefaults.cardColors(containerColor = LivePanel), shape = RoundedCornerShape(12.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("MATCH INVITE CODE", color = LiveBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(sessionId, color = LivePaper, fontSize = 11.sp)
                        TextButton(onClick = { OnlineGameApi.copyMatchCode(context, sessionId); notice = "Invite code copied." }) {
                            Text("Copy match code", color = LiveBrass)
                        }
                        Text("This code is the private invite link. Public matches also appear in the lobby.", color = LiveMuted, fontSize = 10.sp)
                    }
                }
            }
            if (status == "active" || status == "completed") {
                if (gameType == "chess") {
                    val flipped = !isPlayerOne
                    Column(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        for (displayRow in 0 until 8) {
                            Row(Modifier.weight(1f)) {
                                for (displayCol in 0 until 8) {
                                    val row = if (flipped) 7 - displayRow else displayRow
                                    val col = if (flipped) 7 - displayCol else displayCol
                                    val square = row * 8 + col
                                    val piece = chessPosition.board[square]
                                    val isSelected = selectedSquare == square
                                    val isDestination = chessSelectedMoves.any { it.to == square }
                                    Box(
                                        Modifier.weight(1f).aspectRatio(1f)
                                            .background(
                                                when {
                                                    isSelected -> Color(0xFFB38B36)
                                                    isDestination -> Color(0xFF527C62)
                                                    (row + col) % 2 == 0 -> LiveLightSquare
                                                    else -> LiveDarkSquare
                                                }
                                            )
                                            .clickable(enabled = isMyTurn && !busy && status == "active") {
                                                if (selectedSquare == null) {
                                                    if (piece != '.' && piece.isUpperCase() == isPlayerOne) selectedSquare = square
                                                } else {
                                                    val candidates = chessSelectedMoves.filter { it.to == square }
                                                    if (candidates.isNotEmpty()) {
                                                        val promotions = candidates.filter { it.promotion != null }
                                                        if (promotions.size > 1) pendingPromotion = promotions
                                                        else submitChessMove(candidates.firstOrNull { it.promotion == 'Q' } ?: candidates.first())
                                                        selectedSquare = null
                                                    } else if (piece != '.' && piece.isUpperCase() == isPlayerOne) selectedSquare = square
                                                    else selectedSquare = null
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (piece != '.') {
                                            val glyph = mapOf('K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
                                                'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟")[piece] ?: ""
                                            Text(glyph, color = if (piece.isUpperCase()) Color(0xFFFAF7EF) else Color(0xFF172019),
                                                fontSize = 30.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val flipped = myDraughtsSide == DraughtsSide.BLACK
                    Column(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        for (displayRow in 0 until draughtsPosition.size) {
                            Row(Modifier.weight(1f)) {
                                for (displayCol in 0 until draughtsPosition.size) {
                                    val row = if (flipped) draughtsPosition.size - 1 - displayRow else displayRow
                                    val col = if (flipped) draughtsPosition.size - 1 - displayCol else displayCol
                                    val square = row * draughtsPosition.size + col
                                    val piece = draughtsPosition.board[square]
                                    val isSelected = selectedSquare == square
                                    val isDestination = draughtsSelectedMoves.any { it.destination == square }
                                    val playable = (row + col) % 2 == rules.darkSquareParity
                                    Box(
                                        Modifier.weight(1f).aspectRatio(1f)
                                            .background(
                                                when {
                                                    isSelected -> Color(0xFFB38B36)
                                                    isDestination -> Color(0xFF527C62)
                                                    !playable -> LiveLightSquare
                                                    else -> LiveDarkSquare
                                                }
                                            )
                                            .clickable(enabled = isMyTurn && !busy && status == "active" && playable) {
                                                if (selectedSquare == null) {
                                                    val whitePiece = piece != '.' && piece.lowercaseChar() == 'w'
                                                    if (piece != '.' && whitePiece == (myDraughtsSide == DraughtsSide.WHITE)) selectedSquare = square
                                                } else {
                                                    val chosen = draughtsSelectedMoves.firstOrNull { it.destination == square }
                                                    if (chosen != null) {
                                                        submitDraughtsMove(chosen)
                                                        selectedSquare = null
                                                    } else {
                                                        val whitePiece = piece != '.' && piece.lowercaseChar() == 'w'
                                                        if (piece != '.' && whitePiece == (myDraughtsSide == DraughtsSide.WHITE)) selectedSquare = square
                                                        else selectedSquare = null
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (piece != '.') {
                                            val whitePiece = piece.lowercaseChar() == 'w'
                                            val symbol = if (piece.isUpperCase()) "♛" else "●"
                                            Text(symbol, color = if (whitePiece) Color(0xFF29372E) else Color(0xFFF5F7FC),
                                                fontSize = if (draughtsPosition.size == 10) 19.sp else 25.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (isPlayerOne) "You · Player 1" else "Opponent · Player 1", color = LiveMuted, fontSize = 10.sp)
                    Text(if (isPlayerOne) "Opponent · Player 2" else "You · Player 2", color = LiveMuted, fontSize = 10.sp)
                }
            }
            if (status == "waiting" && isPlayerOne) {
                TextButton(onClick = {
                    scope.launch {
                        runCatching { OnlineGameApi.call(context, "cancel", mapOf("session_id" to sessionId)) }
                            .onSuccess { runCatching { refreshMatch() } }
                            .onFailure { notice = it.message ?: "Could not cancel the match." }
                    }
                }) { Text("Cancel waiting match", color = Color(0xFFE5A47C)) }
            }
            if (status == "active") {
                TextButton(onClick = { confirmResign = true }, enabled = !busy) {
                    Text("Resign match", color = Color(0xFFE5A47C))
                }
            }
            if (busy) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(Modifier.size(16.dp), color = LiveBrass, strokeWidth = 2.dp)
                Text("Sending move…", color = LiveMuted, fontSize = 11.sp)
            }
            if (notice.isNotBlank()) Text(notice, color = Color(0xFFE5A47C), fontSize = 11.sp)
            Text("Unrated match · Move legality is checked on this device; the server enforces account, player, turn and move-order checks.", color = LiveMuted, fontSize = 10.sp)
        }
    }

    if (confirmResign) {
        AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text("Resign this match?") },
            text = { Text("Your opponent will be recorded as the winner.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmResign = false
                    scope.launch {
                        busy = true
                        runCatching { OnlineGameApi.call(context, "resign", mapOf("session_id" to sessionId)) }
                            .onSuccess { runCatching { refreshMatch() } }
                            .onFailure { notice = it.message ?: "Could not resign this match." }
                        busy = false
                    }
                }) { Text("Resign", color = Color(0xFFE5A47C)) }
            },
            dismissButton = { TextButton(onClick = { confirmResign = false }) { Text("Keep playing") } }
        )
    }

    pendingPromotion?.let { options ->
        AlertDialog(
            onDismissRequest = { pendingPromotion = null },
            title = { Text("Promote pawn") },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    options.forEach { option ->
                        TextButton(onClick = { pendingPromotion = null; submitChessMove(option) }) {
                            Text(option.promotion?.toString() ?: "Q", color = LiveBrass, fontSize = 18.sp)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pendingPromotion = null }) { Text("Cancel") } }
        )
    }
}
