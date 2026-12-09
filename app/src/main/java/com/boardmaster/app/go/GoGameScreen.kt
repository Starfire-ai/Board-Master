package com.boardmaster.app.go

import com.boardmaster.app.settings.loadBoardPalette

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext

private val GoWood = Color(0xFFD8B77D)
private val GoGrid = Color(0xFF58452F)
private val GoPaper = Color(0xFFEDE9DC)
private val GoMuted = Color(0xFF9EAA9F)
private val GoBrass = Color(0xFFC5A66A)
private val GoPanel = Color(0xFF1B2821)

@Composable
fun GoGameScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val palette = remember(context) { loadBoardPalette(context) }
    val prefs = remember(context) { context.getSharedPreferences("boardmaster_go_local", 0) }
    var size by remember { mutableStateOf(prefs.getInt("size", 9).let { if (it in listOf(9, 13, 19)) it else 9 }) }
    var rules by remember { mutableStateOf(loadGoRules(prefs.getString("rules", "japanese"), prefs.getString("scoring", null))) }
    var komi by remember { mutableStateOf(prefs.getFloat("komi", defaultGoKomi(rules).toFloat()).toDouble()) }
    val restored = remember(prefs) { loadGoHistory(prefs, size, rules) }
    val history = remember { mutableStateListOf<GoPosition>().apply { addAll(restored) } }
    val moves = remember { mutableStateListOf<GoRecordedMove>().apply { addAll(loadGoMoves(prefs)) } }
    val moveCounts = remember { mutableStateListOf<Int>().apply { addAll(loadGoMoveCounts(prefs, restored.size, moves.size)) } }
    var position by remember { mutableStateOf(history.last()) }
    var notice by remember { mutableStateOf<String?>(null) }
    var deadMarks by remember {
        mutableStateOf(prefs.getString("dead_marks", "").orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet())
    }
    var resignedBy by remember { mutableStateOf<Boolean?>(null) }
    var confirmResign by remember { mutableStateOf(false) }
    var showSgfDialog by remember { mutableStateOf(false) }
    var sgfText by remember { mutableStateOf("") }
    var playAgainstAi by remember { mutableStateOf(prefs.getBoolean("vs_ai", false)) }
    var aiDifficulty by remember { mutableStateOf(prefs.getInt("ai_level", 3).coerceIn(1, 8)) }
    var aiThinking by remember { mutableStateOf(false) }

    val waitingForAgreement = position.consecutivePasses >= 2 && rules.endByAgreement && !position.finished
    val gameOver = position.finished || (position.consecutivePasses >= 2 && !rules.endByAgreement) || resignedBy != null
    val score = if (gameOver && resignedBy == null) GoEngine.score(position, rules, komi, deadMarks) else null

    fun saveGame() {
        prefs.edit()
            .putInt("size", size)
            .putString("rules", rules.id)
            .putString("scoring", rules.scoring.name)
            .putFloat("komi", komi.toFloat())
            .putString("positions", history.joinToString("\n") { it.toSaveToken() })
            .putString("dead_marks", deadMarks.joinToString(","))
            .putString("moves", moves.joinToString("\n") { it.toSaveToken() })
            .putString("move_counts", moveCounts.joinToString(","))
            .putBoolean("vs_ai", playAgainstAi)
            .putInt("ai_level", aiDifficulty)
            .apply()
    }

    fun resetGame() {
        position = GoPosition.initial(size, rules)
        history.clear()
        history.add(position)
        moves.clear()
        moveCounts.clear(); moveCounts.add(0)
        notice = null
        deadMarks = emptySet()
        resignedBy = null
        aiThinking = false
        saveGame()
    }

    fun play(move: GoMove) {
        val moverBlack = position.blackToMove
        runCatching { position.play(move, rules) }
            .onSuccess {
                position = it
                history.add(position)
                moves.add(GoRecordedMove(moverBlack, move.point))
                moveCounts.add(moves.size)
                notice = null
                deadMarks = emptySet()
                saveGame()
            }
            .onFailure { notice = it.message ?: "That move is not legal." }
    }

    LaunchedEffect(GoEngine.boardKey(position.board), position.blackToMove, position.consecutivePasses, position.finished, playAgainstAi, aiDifficulty) {
        if (playAgainstAi && !position.blackToMove && !gameOver && !waitingForAgreement) {
            val thinkingKey = GoEngine.boardKey(position.board)
            aiThinking = true
            val response = withContext(Dispatchers.Default) {
                GoAi.bestMove(position, rules, aiDifficulty)
            }
            if (response != null && GoEngine.boardKey(position.board) == thinkingKey &&
                playAgainstAi && !position.blackToMove && !gameOver
            ) play(response)
            aiThinking = false
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹  BACK", color = GoBrass, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { playAgainstAi = !playAgainstAi; resetGame() }) {
                Text(if (playAgainstAi) "Vs AI" else "Local", color = GoBrass, fontSize = 10.sp)
            }
            if (playAgainstAi) TextButton(onClick = { aiDifficulty = aiDifficulty % 8 + 1; resetGame() }) {
                Text("L$aiDifficulty", color = GoBrass, fontSize = 10.sp)
            }
            Text("GO · OFFLINE", color = GoMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        Text(
            when {
                resignedBy == true -> "Black resigned · White wins"
                resignedBy == false -> "White resigned · Black wins"
                gameOver -> "Game complete · both players passed"
                waitingForAgreement -> "Both players passed · agree or resume"
                aiThinking -> "BoardMaster is thinking…"
                position.blackToMove -> "Black to move"
                playAgainstAi -> "BoardMaster to move"
                else -> "White to move"
            },
            color = if (gameOver) GoBrass else GoPaper,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                size = when (size) { 9 -> 13; 13 -> 19; else -> 9 }
                resetGame()
            }) { Text("${size}×${size}", color = GoPaper) }
            TextButton(onClick = {
                val next = when (rules.id) {
                    "japanese" -> GoRulesets.CHINESE
                    "chinese" -> GoRulesets.AGA
                    "aga" -> GoRulesets.NEW_ZEALAND
                    else -> GoRulesets.JAPANESE
                }
                rules = next
                komi = when (next.id) { "japanese" -> 6.5; "new_zealand" -> 7.0; else -> 7.5 }
                resetGame()
            }) { Text(rules.id.replace('_', ' ').uppercase(), color = GoBrass) }
            TextButton(onClick = { komi = (komi - 0.5).coerceAtLeast(0.0); saveGame() }) { Text("−", color = GoPaper) }
            Text("Komi $komi", color = GoMuted, fontSize = 11.sp)
            TextButton(onClick = { komi += 0.5; saveGame() }) { Text("+", color = GoPaper) }
        }
        val boardSize = size
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(palette.wood).padding(10.dp)
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val step = this.size.width / (boardSize.toFloat() - 1f)
                for (index in 0 until boardSize) {
                    val x = index * step
                    drawLine(palette.grid, Offset(x, 0f), Offset(x, this.size.height), strokeWidth = 1.4f)
                    drawLine(GoGrid, Offset(0f, x), Offset(this.size.width, x), strokeWidth = 1.4f)
                }
                val star = when (boardSize) { 9 -> listOf(2, 4, 6); 13 -> listOf(3, 6, 9); else -> listOf(3, 9, 15) }
                for (row in star) for (col in star) {
                    drawCircle(palette.grid, radius = 2.8f, center = Offset(col * step, row * step))
                }
            }
            Column(Modifier.fillMaxSize()) {
                repeat(size) { row ->
                    Row(Modifier.weight(1f)) {
                        repeat(size) { col ->
                            val point = row * size + col
                            val stone = position.board[point]
                            Box(
                                modifier = Modifier.weight(1f).fillMaxHeight()
                                    .clickable(enabled = !aiThinking && !(playAgainstAi && !position.blackToMove) && (if (gameOver) resignedBy == null && stone != 0 else !waitingForAgreement && stone == 0)) {
                                        if (gameOver) {
                                            val group = GoEngine.groupStones(position, point)
                                            deadMarks = if (point in deadMarks) deadMarks - group else deadMarks + group
                                            saveGame()
                                        } else play(GoMove(point))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (stone != 0) {
                                    Box(
                                        Modifier.size(if (size == 19) 18.dp else if (size == 13) 23.dp else 27.dp)
                                            .background(if (stone == 1) Color(0xFF171A18) else Color(0xFFF6F2E8), CircleShape)
                                            .border(if (point in deadMarks) 2.dp else 0.7.dp, if (point in deadMarks) Color(0xFFD65B52) else Color(0x55000000), CircleShape)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { play(GoMove.pass()) }, enabled = !gameOver && !waitingForAgreement && !aiThinking && !(playAgainstAi && !position.blackToMove),
                modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = GoBrass, contentColor = Color(0xFF101713))) {
                Text("Pass")
            }
            TextButton(onClick = {
                if (history.size > 1) {
                    val pliesToUndo = if (playAgainstAi) minOf(2, history.size - 1) else 1
                    repeat(pliesToUndo) {
                        history.removeAt(history.lastIndex)
                        moveCounts.removeAt(moveCounts.lastIndex)
                    }
                    while (moves.size > moveCounts.last()) moves.removeAt(moves.lastIndex)
                    position = history.last()
                    notice = null
                    deadMarks = emptySet()
                    saveGame()
                }
            }, enabled = history.size > 1) { Text("Undo", color = GoPaper) }
            TextButton(onClick = { resetGame() }) { Text("New game", color = GoPaper) }
            TextButton(onClick = { sgfText = GoNotation.toSgf(size, rules, komi, moves.toList()); showSgfDialog = true }, enabled = moves.isNotEmpty()) { Text("SGF", color = GoPaper) }
            TextButton(onClick = { confirmResign = true }, enabled = !gameOver) { Text("Resign", color = GoPaper) }
        }
        if (waitingForAgreement) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    position = GoEngine.finish(position)
                    history.add(position)
                    moveCounts.add(moves.size)
                    saveGame()
                }) { Text("Agree to finish", color = GoBrass) }
                TextButton(onClick = {
                    position = GoEngine.resume(position)
                    history.add(position)
                    moveCounts.add(moves.size)
                    deadMarks = emptySet()
                    saveGame()
                }) { Text("Resume play", color = GoPaper) }
            }
        }
        if (gameOver && resignedBy == null) {
            Text("Tap dead groups to mark or unmark them. Both players should agree.", color = GoMuted, fontSize = 10.sp)
            TextButton(onClick = {
                position = GoEngine.resume(position)
                history.add(position)
                moveCounts.add(moves.size)
                deadMarks = emptySet()
                saveGame()
            }) { Text("Resume play", color = GoPaper) }
        }
        if (rules.id == "aga") {
            TextButton(onClick = {
                rules = rules.copy(scoring = if (rules.scoring == GoScoring.AREA) GoScoring.TERRITORY else GoScoring.AREA)
                resetGame()
            }) { Text("Scoring: ${rules.scoring.name.lowercase()}", color = GoMuted) }
        }
        notice?.let { Text(it, color = Color(0xFFE3A17B), fontSize = 11.sp) }
        score?.let {
            Card(colors = CardDefaults.cardColors(containerColor = GoPanel), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text("PROVISIONAL SCORE", color = GoBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("Black ${it.black}  ·  White ${it.white}  ·  ${it.winner} leads by ${it.margin}", color = GoPaper, fontSize = 12.sp)
                    Text("Provisional score; complete ruleset-specific dispute handling is still in progress.", color = GoMuted, fontSize = 10.sp)
                }
            }
        }
        Text(if (playAgainstAi) "Offline tactical AI · Level $aiDifficulty · ${rules.id.replace('_', ' ')} rules" else "Local two-player · ${rules.id.replace('_', ' ')} rules · ${moves.size} moves", color = GoMuted, fontSize = 10.sp)
    }
    if (showSgfDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showSgfDialog = false },
            title = { Text("SGF export") },
            text = { OutlinedTextField(value = sgfText, onValueChange = {}, readOnly = true, minLines = 4) },
            confirmButton = { TextButton(onClick = { showSgfDialog = false }) { Text("Close") } }
        )
    }
    if (confirmResign) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmResign = false },
            title = { Text("Resign this game?") },
            text = { Text(if (position.blackToMove) "Black will resign and White will win." else "White will resign and Black will win.") },
            confirmButton = { TextButton(onClick = { resignedBy = position.blackToMove; confirmResign = false }) { Text("Resign") } },
            dismissButton = { TextButton(onClick = { confirmResign = false }) { Text("Cancel") } }
        )
    }
}

private fun loadGoRules(id: String?, scoring: String?): GoRuleset {
    val base = when (id) {
        "chinese" -> GoRulesets.CHINESE
        "aga" -> GoRulesets.AGA
        "new_zealand" -> GoRulesets.NEW_ZEALAND
        else -> GoRulesets.JAPANESE
    }
    val selectedScoring = runCatching { GoScoring.valueOf(scoring ?: base.scoring.name) }.getOrDefault(base.scoring)
    return base.copy(scoring = selectedScoring)
}

private fun defaultGoKomi(rules: GoRuleset): Double = when (rules.id) {
    "japanese" -> 6.5
    "new_zealand" -> 7.0
    else -> 7.5
}

private fun GoPosition.toSaveToken(): String =
    "${size}|${GoEngine.boardKey(board)}|${blackToMove}|${prisonersBlack}|${prisonersWhite}|${consecutivePasses}|${finished}"

private data class SavedGoState(
    val board: IntArray,
    val blackToMove: Boolean,
    val prisonersBlack: Int,
    val prisonersWhite: Int,
    val consecutivePasses: Int,
    val finished: Boolean
)

private fun loadGoHistory(prefs: android.content.SharedPreferences, size: Int, rules: GoRuleset): List<GoPosition> {
    val tokens = prefs.getString("positions", null)?.split('\n').orEmpty()
    if (tokens.isEmpty()) return listOf(GoPosition.initial(size, rules))
    return runCatching {
        val parsed = tokens.map { token ->
            val parts = token.split('|')
            require(parts.size == 7 && parts[0].toInt() == size)
            require(parts[1].length == size * size && parts[1].all { it in "012" })
            SavedGoState(
                board = IntArray(parts[1].length) { parts[1][it].digitToInt() },
                blackToMove = parts[2].toBooleanStrict(),
                prisonersBlack = parts[3].toInt().coerceAtLeast(0),
                prisonersWhite = parts[4].toInt().coerceAtLeast(0),
                consecutivePasses = parts[5].toInt().coerceAtLeast(0),
                finished = parts[6].toBooleanStrict()
            )
        }
        parsed.mapIndexed { index, state ->
            val previousKey = if (index > 0) GoEngine.boardKey(parsed[index - 1].board) else null
            val prior = parsed.take(index + 1)
            GoPosition(
                size = size,
                board = state.board,
                blackToMove = state.blackToMove,
                prisonersBlack = state.prisonersBlack,
                prisonersWhite = state.prisonersWhite,
                consecutivePasses = state.consecutivePasses,
                previousBoardKey = previousKey,
                historyPositionKeys = prior.map { GoEngine.boardKey(it.board) },
                historySituationKeys = prior.map { "${GoEngine.boardKey(it.board)}|${if (it.blackToMove) "B" else "W"}" },
                finished = state.finished
            )
        }
    }.getOrElse { listOf(GoPosition.initial(size, rules)) }
}

private fun GoRecordedMove.toSaveToken(): String = "${if (black) "B" else "W"}:${point ?: "-"}"

private fun loadGoMoves(prefs: android.content.SharedPreferences): List<GoRecordedMove> =
    prefs.getString("moves", "").orEmpty().split('\n').mapNotNull { token ->
        val parts = token.split(':')
        if (parts.size != 2 || parts[0] !in setOf("B", "W")) null
        else GoRecordedMove(parts[0] == "B", if (parts[1] == "-") null else parts[1].toIntOrNull())
    }

private fun loadGoMoveCounts(
    prefs: android.content.SharedPreferences,
    historySize: Int,
    moveCount: Int
): List<Int> {
    val saved = prefs.getString("move_counts", null)
    val parsed = saved?.split(',')?.mapNotNull { it.toIntOrNull() }
    return if (parsed != null && parsed.size == historySize && parsed.firstOrNull() == 0 &&
        parsed.lastOrNull()?.let { it <= moveCount } == true
    ) parsed else (0 until historySize).map { it.coerceAtMost(moveCount) }
}
