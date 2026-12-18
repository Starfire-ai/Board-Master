package com.boardmaster.app

import com.boardmaster.app.chess.ChessGameScreen
import com.boardmaster.app.draughts.DraughtsGameScreen
import com.boardmaster.app.settings.SettingsScreen
import com.boardmaster.app.settings.AppUpdateManager
import com.boardmaster.app.settings.UpdateCheckResult
import com.boardmaster.app.records.LocalGameRecord
import com.boardmaster.app.records.LocalGameRecords
import com.boardmaster.app.online.OnlineLobbyScreen
import com.boardmaster.app.online.OnlineGameScreen
import com.boardmaster.app.online.OnlineGameApi
import io.github.jan.supabase.auth.handleDeeplinks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Ink = Color(0xFF080D1C)
private val Panel = Color(0xFF111A2E)
private val Paper = Color(0xFFF5F7FC)
private val Muted = Color(0xFFAAB6CC)
private val Brass = Color(0xFFD9A62E)
private val RoyalBlue = Color(0xFF245BFF)
private val TileBlue = Color(0xFF1A2742)
private val authRepository = BoardMasterAuthRepository()

class MainActivity : ComponentActivity() {
    private val authCallbackVersion = mutableIntStateOf(0)
    private var openedFromAuthCallback = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        openedFromAuthCallback = intent?.data?.scheme == "boardmaster"
        if (openedFromAuthCallback) BoardMasterSupabase.client.handleDeeplinks(intent)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink,
                surface = Panel,
                primary = RoyalBlue,
                onPrimary = Color.White,
                secondary = Brass,
                onSecondary = Ink,
                onBackground = Paper,
                onSurface = Paper
            )) {
                BoardMasterRoot(authCallbackVersion.intValue, openedFromAuthCallback)
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data?.scheme == "boardmaster") {
            BoardMasterSupabase.client.handleDeeplinks(intent)
            authCallbackVersion.intValue += 1
        }
    }
}

private enum class Screen { WELCOME, CREATE_ACCOUNT, SIGN_IN, GAMES, GAME_ENTRY, HOME, CHESS, DRAUGHTS, ONLINE, ONLINE_GAME, STATS, AWARDS, PROFILE, LEARNING, SETTINGS }

@Composable
private fun BoardMasterRoot(authCallbackVersion: Int, openedFromAuthCallback: Boolean) {
    var screen by remember { mutableStateOf(Screen.GAMES) }
    var email by remember { mutableStateOf("") }
    var guestEmailSubmitted by remember { mutableStateOf(false) }
    var password by remember { mutableStateOf("") }
    var userId by remember { mutableStateOf<String?>(null) }
    var guest by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var selectedGame by remember { mutableStateOf<String?>(null) }
    var onlineSessionId by remember { mutableStateOf("") }
    var showGameAccess by remember { mutableStateOf(false) }
    var updateAvailable by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        val restoredId = runCatching { authRepository.currentUserId() }.getOrNull()
        if (restoredId != null) {
            userId = restoredId
        }
        screen = if (openedFromAuthCallback) Screen.CREATE_ACCOUNT else Screen.GAMES
        if (openedFromAuthCallback) {
            guest = true
            guestEmailSubmitted = true
            notice = "Email confirmation returned to BoardMaster. Set a password to finish securing this guest account."
        }
        // Update checks stay manual in Settings so guest play does not require a network request.
    }

    LaunchedEffect(authCallbackVersion) {
        if (authCallbackVersion > 0) {
            guest = true
            guestEmailSubmitted = true
            screen = Screen.CREATE_ACCOUNT
            notice = "Email confirmation returned to BoardMaster. Set a password to finish securing this guest account."
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (screen != Screen.GAMES) Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BOARDMASTER", color = Brass, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(
                        when (screen) {
                            Screen.WELCOME -> "The strategy room."
                            Screen.CREATE_ACCOUNT -> "Create your account."
                            Screen.SIGN_IN -> "Welcome back."
                            Screen.GAMES -> ""
                            Screen.GAME_ENTRY -> "Enter ${selectedGame ?: "your game"}."
                            Screen.HOME -> "Your strategy room."
                            Screen.CHESS -> "Chess."
                            Screen.DRAUGHTS -> "Checkers."
                            Screen.ONLINE -> "Online play."
                            Screen.ONLINE_GAME -> "Live match."
                            Screen.STATS -> "Statistics."
                            Screen.AWARDS -> "Achievements."
                            Screen.PROFILE -> "Player profile."
                            Screen.LEARNING -> "Learning centre."
                            Screen.SETTINGS -> "Settings."
                        },
                        color = Paper, fontSize = 27.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                if (screen == Screen.GAMES) {
                    Text(if (guest) "GUEST" else "PLAYER", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Crossfade(targetState = screen, label = "boardmaster-screen-transition") { activeScreen ->
                when (activeScreen) {
                Screen.WELCOME -> {
                    Text("Play first. Create an account when you need online features.", color = Muted, fontSize = 14.sp)
                    PrimaryAction("Continue as Guest", busy) {
                        userId = null
                        guest = true
                        screen = Screen.GAMES
                        notice = "Playing locally as a guest. Sign in when you want online features."
                    }
                    SecondaryAction("Create Account") { screen = Screen.CREATE_ACCOUNT; notice = null }
                    SecondaryAction("Sign In") { screen = Screen.SIGN_IN; notice = null }
                }
                Screen.CREATE_ACCOUNT, Screen.SIGN_IN -> {
                    Text(
                        if (screen == Screen.CREATE_ACCOUNT && guest && userId != null && !guestEmailSubmitted)
                            "Keep this guest identity. Submit your email first, open the confirmation link, then return here to set a password."
                        else if (screen == Screen.CREATE_ACCOUNT && guest && userId != null)
                            "After confirming your email, set a password. Your existing guest identity is retained."
                        else if (screen == Screen.CREATE_ACCOUNT)
                            "Create a BoardMaster account with your email address and password."
                        else "Sign in to continue with your existing BoardMaster account.",
                        color = Muted, fontSize = 13.sp
                    )
                    OutlinedTextField(
                        value = email, onValueChange = { email = it },
                        modifier = Modifier.fillMaxWidth(), label = { Text("Email") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        colors = fieldColors()
                    )
                    if (screen == Screen.SIGN_IN || !guest || userId == null || guestEmailSubmitted) {
                        OutlinedTextField(
                            value = password, onValueChange = { password = it },
                            modifier = Modifier.fillMaxWidth(), label = { Text("Password") },
                            singleLine = true, visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            colors = fieldColors()
                        )
                    }
                    val actionLabel = when {
                        screen == Screen.SIGN_IN -> "Sign In"
                        guest && userId != null && !guestEmailSubmitted -> "Send Verification Email"
                        guest && userId != null -> "Set Password"
                        else -> "Create Account"
                    }
                    PrimaryAction(actionLabel, busy) {
                        val needsEmail = screen == Screen.CREATE_ACCOUNT && guest && userId != null && !guestEmailSubmitted
                        if (email.isBlank() || (!needsEmail && password.length < 6)) {
                            notice = if (needsEmail) "Enter your email address."
                                else "Enter a valid email and a password of at least 6 characters."
                        } else {
                            scope.launch {
                                busy = true
                                notice = null
                                if (screen == Screen.CREATE_ACCOUNT && guest && userId != null && !guestEmailSubmitted) {
                                    runCatching { authRepository.requestGuestAccountEmail(email) }
                                        .onSuccess { linkedId ->
                                            userId = linkedId
                                            guestEmailSubmitted = true
                                            notice = "Verification email sent. Open its confirmation link, then return to BoardMaster and set your password."
                                        }
                                        .onFailure { notice = friendlyError(it) }
                                } else if (screen == Screen.CREATE_ACCOUNT && guest && userId != null) {
                                    runCatching { authRepository.setGuestAccountPassword(password) }
                                        .onSuccess {
                                            userId = it
                                            guest = false
                                            guestEmailSubmitted = false
                                            password = ""
                                            notice = "Account secured. Your guest identity has been retained."
                                            screen = Screen.GAMES
                                        }
                                        .onFailure { notice = friendlyError(it) }
                                } else if (screen == Screen.CREATE_ACCOUNT) {
                                    runCatching { authRepository.createAccount(email, password) }
                                        .onSuccess { result ->
                                            userId = result.userId ?: userId
                                            guest = false
                                            notice = result.message
                                            if (result.userId != null) screen = gameScreen(selectedGame)
                                        }
                                        .onFailure { notice = friendlyError(it) }
                                } else {
                                    runCatching { authRepository.signIn(email, password) }
                                        .onSuccess {
                                            userId = it
                                            guest = false
                                            screen = gameScreen(selectedGame)
                                            password = ""
                                        }
                                        .onFailure { notice = friendlyError(it) }
                                }
                                busy = false
                            }
                        }
                    }
                    SecondaryAction("Back") { screen = if (userId != null) Screen.GAMES else Screen.WELCOME; notice = null }
                }
                Screen.GAME_ENTRY -> {
                    Text(
                        "Your BoardMaster account works across Chess and Draughts. Each game keeps its own settings and progress.",
                        color = Muted, fontSize = 13.sp
                    )
                    if (userId != null) {
                        PrimaryAction("Continue to ${selectedGame ?: "game"}", busy) {
                            screen = gameScreen(selectedGame)
                        }
                    } else {
                        PrimaryAction("Continue as Guest", busy) {
                            userId = null
                            guest = true
                            screen = gameScreen(selectedGame)
                            notice = "Playing locally as a guest. Sign in when you want online features."
                        }
                        SecondaryAction("Sign In") { screen = Screen.SIGN_IN; notice = null }
                        SecondaryAction("Create Account") { screen = Screen.CREATE_ACCOUNT; notice = null }
                    }
                    SecondaryAction("Back to games") { screen = Screen.GAMES; notice = null }
                }
                Screen.HOME -> HomeHub(
                    onChess = { selectedGame = "Chess"; screen = Screen.CHESS },
                    onCheckers = { selectedGame = "Draughts"; screen = Screen.DRAUGHTS },
                    onLearn = { screen = Screen.LEARNING },
                    onOnline = { screen = Screen.ONLINE }
                )
                Screen.CHESS -> ChessGameScreen(onBack = { screen = Screen.HOME })
                Screen.DRAUGHTS -> DraughtsGameScreen(onBack = { screen = Screen.HOME })
                Screen.ONLINE -> OnlineLobbyScreen(guest = guest, onBack = { screen = Screen.HOME }, onOpenGame = { id -> onlineSessionId = id; screen = Screen.ONLINE_GAME })
                Screen.ONLINE_GAME -> OnlineGameScreen(sessionId = onlineSessionId, onBack = { screen = Screen.ONLINE })
                Screen.STATS -> StatisticsScreen()
                Screen.AWARDS -> AwardsScreen()
                Screen.PROFILE -> ProfileScreen(guest = guest, userId = userId, onSignOut = {
                    if (userId == null) {
                        guest = false
                        selectedGame = null
                        screen = Screen.GAMES
                        notice = null
                    } else {
                        scope.launch {
                            busy = true
                            runCatching { authRepository.signOut() }.onSuccess {
                                userId = null; guest = false; selectedGame = null; screen = Screen.GAMES
                            }.onFailure { notice = friendlyError(it) }
                            busy = false
                        }
                    }
                })
                Screen.LEARNING -> LearningScreen(onChess = { screen = Screen.CHESS }, onCheckers = { screen = Screen.DRAUGHTS })
                Screen.SETTINGS -> SettingsScreen(onBack = { screen = Screen.HOME })
                Screen.GAMES -> {
                    Spacer(modifier = Modifier.weight(0.35f))
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("♛", color = Brass, fontSize = 58.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "BOARDMASTER",
                            color = Paper,
                            fontSize = 29.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            "SELECT YOUR GAME",
                            color = Brass,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp
                        )
                    }
                    Spacer(modifier = Modifier.weight(0.25f))
                    GameTile("CHESS", "♞", "♟", "♜") {
                        selectedGame = "Chess"
                        notice = null
                        showGameAccess = true
                    }
                    GameTile("CHECKERS", "●", "◉", "●") {
                        selectedGame = "Draughts"
                        notice = null
                        showGameAccess = true
                    }
                    Spacer(modifier = Modifier.weight(0.6f))
                }
                }
            }

            if ((userId != null || guest) && screen !in listOf(Screen.GAMES, Screen.CREATE_ACCOUNT, Screen.SIGN_IN, Screen.CHESS, Screen.DRAUGHTS, Screen.ONLINE_GAME)) {
                BottomNavigationBar(screen = screen, onNavigate = { destination -> screen = destination })
            }
            if (updateAvailable && screen != Screen.SETTINGS) {
                TextButton(onClick = { screen = Screen.SETTINGS }) {
                    Text("A BoardMaster update is available · Open Settings", color = Brass)
                }
            }
            if (showGameAccess && selectedGame != null) {
                AlertDialog(
                    onDismissRequest = { showGameAccess = false },
                    containerColor = Panel,
                    titleContentColor = Paper,
                    textContentColor = Muted,
                    title = {
                        Text(
                            selectedGame!!.uppercase(),
                            color = Brass,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.5.sp
                        )
                    },
                    text = { Text("Choose how you want to play.") },
                    confirmButton = {
                        TextButton(onClick = {
                            showGameAccess = false
                            if (userId != null) {
                                screen = gameScreen(selectedGame)
                            } else {
                                userId = null
                                guest = true
                                screen = gameScreen(selectedGame)
                                notice = "Playing locally as a guest. Sign in when you want online features."
                            }
                        }) {
                            Text("Play as Guest", color = Brass, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        Column(horizontalAlignment = Alignment.End) {
                            TextButton(onClick = {
                                showGameAccess = false
                                screen = Screen.SIGN_IN
                                notice = null
                            }) { Text("Sign In", color = Paper) }
                            TextButton(onClick = {
                                showGameAccess = false
                                screen = Screen.CREATE_ACCOUNT
                                notice = null
                            }) { Text("Create Account", color = Paper) }
                        }
                    }
                )
            }
            notice?.let { Text(it, color = Brass, fontSize = 12.sp) }
            if (busy) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    CircularProgressIndicator(color = Brass)
                }
            }
        }
    }
}


@Composable
private fun HomeHub(onChess: () -> Unit, onCheckers: () -> Unit, onLearn: () -> Unit, onOnline: () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("CHOOSE YOUR NEXT MOVE", color = Brass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        GameTile("CHESS", "♞", "♟", "♜", onChess)
        GameTile("CHECKERS", "●", "◉", "●", onCheckers)
        PrimaryAction("Learning Centre", false, onLearn)
        PrimaryAction("Online Play", false, onOnline)
        Text("Chess and Checkers progress is kept separately on this device.", color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun BottomNavigationBar(screen: Screen, onNavigate: (Screen) -> Unit) {
    val items = listOf(
        Screen.HOME to "Home",
        Screen.ONLINE to "Online",
        Screen.STATS to "Stats",
        Screen.AWARDS to "Awards",
        Screen.PROFILE to "Profile",
        Screen.SETTINGS to "Settings"
    )
    Row(
        modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEach { (destination, label) ->
            TextButton(onClick = { onNavigate(destination) }) {
                Text(label, color = if (screen == destination) Brass else Muted, fontSize = 10.sp, fontWeight = if (screen == destination) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

@Composable
private fun StatisticsScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var filter by remember { mutableStateOf("All") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var selectedRecord by remember { mutableStateOf<LocalGameRecord?>(null) }
    var replayIndex by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableStateOf(0) }
    val records = remember(context, refresh) { LocalGameRecords.all(context) }
    val visible = records.filter { filter == "All" || it.game == filter }
    val chessCount = records.count { it.game == "Chess" }
    val checkersCount = records.count { it.game == "Checkers" }
    val draws = visible.count { it.result == "Draw" }
    val whiteWins = visible.count { it.result == "White win" }
    val blackWins = visible.count { it.result == "Black win" }
    val aiGames = visible.filter { it.mode == "AI" && it.playerOutcome != null }
    val aiWins = aiGames.count { it.playerOutcome == "Win" }
    val aiLosses = aiGames.count { it.playerOutcome == "Loss" }
    val aiDraws = aiGames.count { it.playerOutcome == "Draw" }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("COMPLETED GAMES", color = Brass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Chess", "Checkers").forEach { item ->
                TextButton(onClick = { filter = item }) {
                    Text(item, color = if (filter == item) Brass else Muted, fontWeight = if (filter == item) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        StatPanel("Completed games", "${visible.size}", "Saved completed local games on this device")
        StatPanel("White wins", "$whiteWins", "Recorded result by board colour")
        StatPanel("Black wins", "$blackWins", "Recorded result by board colour")
        StatPanel("Draws", "$draws", "Recorded drawn games")
        if (aiGames.isNotEmpty()) {
            StatPanel("Your AI record", "$aiWins wins · $aiLosses losses · $aiDraws draws", "Calculated from the side you controlled in completed AI games")
        }
        if (filter == "All") {
            Text("Chess: $chessCount · Checkers: $checkersCount", color = Muted, fontSize = 12.sp)
        }
        Text("RECENT RESULTS", color = Brass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        if (visible.isEmpty()) {
            Text("Completed games will appear here after a result is recorded.", color = Muted, fontSize = 12.sp)
        } else {
            visible.take(8).forEach { record ->
                Column(
                    Modifier.fillMaxWidth()
                        .background(Panel, RoundedCornerShape(14.dp))
                        .clickable { selectedRecord = record; replayIndex = 0 }
                        .padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("${record.game} · ${record.variant}", color = Brass, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("${record.result} · ${record.finish}", color = Paper, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("${record.moveCount} moves · ${record.mode} · ${java.util.Date(record.timestamp)}", color = Muted, fontSize = 11.sp)
                    record.playerOutcome?.let { Text("Your result vs AI: $it · ${record.playerSide}", color = Brass, fontSize = 11.sp) }
                    Text("Tap to view board replay and move record", color = Brass, fontSize = 10.sp)
                }
            }
        }
        TextButton(onClick = { showClearConfirm = true }, enabled = records.isNotEmpty()) { Text("Clear local game history", color = Color(0xFFE3A17B)) }
        Text("White/Black totals describe board colours. The AI record is shown separately only when the app knows which side you controlled. Local two-player results are not treated as personal wins or losses. Online ratings and cross-device history are not yet connected.", color = Muted, fontSize = 12.sp)
        if (showClearConfirm) {
            AlertDialog(
                onDismissRequest = { showClearConfirm = false },
                title = { Text("Clear completed-game history?") },
                text = { Text("This permanently removes the saved local results from this device. It does not delete saved in-progress positions.") },
                confirmButton = { TextButton(onClick = { LocalGameRecords.clear(context); refresh++; showClearConfirm = false }) { Text("Clear history") } },
                dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
            )
        }
        selectedRecord?.let { record ->
            val moveText = if (record.moves.isEmpty()) {
                "Move notation is not available for this older saved result."
            } else {
                record.moves.mapIndexed { index, move -> "${index + 1}. $move" }.joinToString("\n")
            }
            AlertDialog(
                onDismissRequest = { selectedRecord = null },
                title = { Text("${record.game} · ${record.variant}") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${record.result} · ${record.finish}", color = Brass, fontWeight = FontWeight.SemiBold)
                        Text("${record.moveCount} moves · ${record.mode}", color = Muted, fontSize = 12.sp)
                        if (record.snapshots.isNotEmpty()) {
                            Text("BOARD REPLAY · ${replayIndex} / ${record.snapshots.lastIndex}", color = Brass, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            ReplayBoard(record, replayIndex)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                TextButton(onClick = { replayIndex = (replayIndex - 1).coerceAtLeast(0) }, enabled = replayIndex > 0) { Text("Previous", color = Paper) }
                                TextButton(onClick = { replayIndex = (replayIndex + 1).coerceAtMost(record.snapshots.lastIndex) }, enabled = replayIndex < record.snapshots.lastIndex) { Text("Next", color = Brass) }
                            }
                            Text("Position ${replayIndex + 1} of ${record.snapshots.size}", color = Muted, fontSize = 10.sp)
                        } else {
                            Text("Board replay is unavailable for this older record.", color = Muted, fontSize = 11.sp)
                        }
                        Text("MOVE NOTATION", color = Brass, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(moveText, color = Paper, fontSize = 13.sp)
                    }
                },
                confirmButton = { TextButton(onClick = { selectedRecord = null }) { Text("Close") } }
            )
        }
    }
}

@Composable
private fun ReplayBoard(record: LocalGameRecord, frameIndex: Int) {
    val token = record.snapshots.getOrNull(frameIndex) ?: return
    val isChess = record.game == "Chess"
    val size = if (isChess) 8 else token.substringBefore('|').toIntOrNull() ?: return
    val board = if (isChess) {
        val placement = token.substringBefore(' ')
        val cells = CharArray(64) { '.' }
        val ranks = placement.split('/')
        if (ranks.size != 8) return
        ranks.forEachIndexed { row, rank ->
            var col = 0
            rank.forEach { ch ->
                if (ch.isDigit()) col += ch.digitToInt()
                else if (col < 8) { cells[row * 8 + col] = ch; col++ }
            }
        }
        cells
    } else {
        val parts = token.split('|')
        if (parts.size != 4 || parts[1].length != size * size) return
        parts[1].toCharArray()
    }
    val glyphs = mapOf('K' to "♔", 'Q' to "♕", 'R' to "♖", 'B' to "♗", 'N' to "♘", 'P' to "♙",
        'k' to "♚", 'q' to "♛", 'r' to "♜", 'b' to "♝", 'n' to "♞", 'p' to "♟")
    Column(Modifier.fillMaxWidth().aspectRatio(1f)) {
        for (row in 0 until size) {
            Row(Modifier.weight(1f)) {
                for (col in 0 until size) {
                    val piece = board[row * size + col]
                    val dark = if (isChess) (row + col) % 2 == 1 else (row + col) % 2 == 1
                    Box(
                        Modifier.weight(1f).aspectRatio(1f)
                            .background(if (dark) Color(0xFF6B4B2E) else Color(0xFFE8DCC2)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (piece != '.') {
                            val label = if (isChess) glyphs[piece] ?: "" else if (piece.isUpperCase()) "♛" else "●"
                            val whitePiece = if (isChess) piece.isUpperCase() else piece.lowercaseChar() == 'w'
                            Text(label, color = if (whitePiece) Color(0xFFF8F4EA) else Color(0xFF18202A),
                                fontSize = if (size == 10) 13.sp else 19.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AwardsScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val records = LocalGameRecords.all(context)
    var filter by remember { mutableStateOf("All") }
    val chess = records.filter { it.game == "Chess" }
    val checkers = records.filter { it.game == "Checkers" }
    val chessAiWins = chess.count { it.mode == "AI" && it.playerOutcome == "Win" }
    val checkersAiWins = checkers.count { it.mode == "AI" && it.playerOutcome == "Win" }
    val allAiWins = records.count { it.mode == "AI" && it.playerOutcome == "Win" }
    val awards = listOf(
        Triple("All · First finish", records.isNotEmpty(), "Complete your first recorded game."),
        Triple("All · Ten finished games", records.size >= 10, "Complete 10 recorded games."),
        Triple("Chess · First finish", chess.isNotEmpty(), "Complete a Chess game."),
        Triple("Chess · Five finished games", chess.size >= 5, "Complete 5 Chess games."),
        Triple("Chess · First AI victory", chessAiWins >= 1, "Win a completed Chess game against the AI."),
        Triple("Checkers · First finish", checkers.isNotEmpty(), "Complete a Checkers game."),
        Triple("Checkers · Five finished games", checkers.size >= 5, "Complete 5 Checkers games."),
        Triple("Checkers · First AI victory", checkersAiWins >= 1, "Win a completed Checkers game against the AI."),
        Triple("AI · Five victories", allAiWins >= 5, "Win 5 completed games against the AI.")
    )
    val visibleAwards = awards.filter { filter == "All" || it.first.startsWith("$filter ·") }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("ACHIEVEMENTS", color = Brass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Chess", "Checkers").forEach { item ->
                TextButton(onClick = { filter = item }) {
                    Text(item, color = if (filter == item) Brass else Muted, fontWeight = if (filter == item) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        Text("${visibleAwards.count { it.second }} of ${visibleAwards.size} achievements unlocked", color = Paper, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        visibleAwards.forEach { award ->
            AchievementTile(award.first, award.second, award.third)
        }
        Text("Achievements are calculated from completed games saved on this device. AI victories count only when your playing side is known. Online and cross-device achievement sync is not connected yet.", color = Muted, fontSize = 12.sp)
    }
}
@Composable
private fun ProfileScreen(guest: Boolean, userId: String?, onSignOut: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val profilePrefs = remember(context) { context.getSharedPreferences("boardmaster_profile", 0) }
    val scope = rememberCoroutineScope()
    var displayName by remember(profilePrefs) { mutableStateOf(profilePrefs.getString("display_name", "").orEmpty()) }
    var saved by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var profileNotice by remember { mutableStateOf("") }

    LaunchedEffect(userId, guest) {
        if (!guest && userId != null) {
            runCatching { OnlineGameApi.call(context, "profile_get") }
                .onSuccess { response ->
                    val cloudName = response.optJSONObject("profile")?.optString("display_name").orEmpty()
                    if (cloudName.isNotBlank()) {
                        displayName = cloudName
                        profilePrefs.edit().putString("display_name", cloudName).apply()
                    }
                }
                .onFailure { profileNotice = "Cloud profile is unavailable. Local profile remains usable." }
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("♛", color = Brass, fontSize = 58.sp)
        Text(displayName.ifBlank { if (guest) "Guest Player" else "BoardMaster Player" }, color = Paper, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(if (guest) "Playing with a local guest identity" else "Signed in to your shared BoardMaster account", color = Muted, fontSize = 12.sp)
        Text(if (userId == null) "No active account" else "Account session active", color = Brass, fontSize = 11.sp)
        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it.take(32); saved = false; profileNotice = "" },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Display name") },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Paper, unfocusedTextColor = Paper,
                focusedBorderColor = Brass, unfocusedBorderColor = Muted,
                focusedLabelColor = Brass, unfocusedLabelColor = Muted,
                cursorColor = Brass
            )
        )
        PrimaryAction(if (saving) "Saving…" else "Save display name", saving) {
            val cleaned = displayName.trim()
            profilePrefs.edit().putString("display_name", cleaned).apply()
            displayName = cleaned
            saved = true
            if (!guest && userId != null) {
                scope.launch {
                    saving = true
                    runCatching { OnlineGameApi.call(context, "profile_save", mapOf("display_name" to cleaned)) }
                        .onSuccess { profileNotice = "Display name saved on this device and to your BoardMaster account." }
                        .onFailure { profileNotice = "Saved on this device. Cloud sync failed: ${it.message ?: "connection unavailable"}" }
                    saving = false
                }
            } else {
                profileNotice = "Display name saved on this device."
            }
        }
        if (saved && profileNotice.isBlank()) Text("Display name saved on this device.", color = Brass, fontSize = 11.sp)
        if (profileNotice.isNotBlank()) Text(profileNotice, color = if (profileNotice.startsWith("Display name saved")) Brass else Muted, fontSize = 11.sp)
        SecondaryAction("Sign Out", onSignOut)
    }
}

private data class LearningQuestion(
    val prompt: String,
    val choices: List<String>,
    val answer: Int,
    val explanation: String
)

@Composable
private fun LearningScreen(onChess: () -> Unit, onCheckers: () -> Unit) {
    var topic by remember { mutableStateOf("Chess") }
    var questionIndex by remember(topic) { mutableIntStateOf(0) }
    var selectedAnswer by remember(topic, questionIndex) { mutableIntStateOf(-1) }
    var submitted by remember(topic, questionIndex) { mutableStateOf(false) }
    var score by remember(topic) { mutableIntStateOf(0) }
    val chessQuestions = listOf(
        LearningQuestion("Which piece moves in an L-shape?", listOf("Bishop", "Knight", "Rook", "Queen"), 1, "The knight moves two squares in one direction and one square perpendicular. It can jump over pieces."),
        LearningQuestion("What is checkmate?", listOf("A king is captured", "A player has no pawns", "The king is in check with no legal escape", "Both kings are checked"), 2, "The king is never captured. The game ends when the checked side has no legal move that removes the check."),
        LearningQuestion("When is castling legal?", listOf("Whenever the king has not moved", "When the king and rook have not moved, the path is clear and the king does not castle through check", "Only on the first move", "After the queen is captured"), 1, "Castling also cannot be used while the king is in check. The king and chosen rook must retain castling rights."),
        LearningQuestion("What happens when a pawn reaches the last rank?", listOf("It must become a queen", "It is removed", "It promotes to a queen, rook, bishop or knight", "It becomes a king"), 2, "Promotion is mandatory, but the player chooses one of the four permitted pieces."),
        LearningQuestion("Can a move be played if it leaves your own king in check?", listOf("Yes, if it captures a queen", "Yes, only in the endgame", "No", "Only when castling"), 2, "A legal move must leave your own king safe. Pinned pieces therefore have restricted movement.")
    )
    val checkersQuestions = listOf(
        LearningQuestion("Which squares do draughts pieces normally occupy?", listOf("All squares", "Only the playable dark squares", "Only the light squares", "The outer border"), 1, "Draughts pieces move on the dark playable squares. The board size depends on the variant."),
        LearningQuestion("What is normally required when a capture is available?", listOf("A quiet move is preferred", "The player must capture", "The player may skip every capture", "The game ends"), 1, "The supported English, International and Russian profiles enforce compulsory captures."),
        LearningQuestion("How does an English-American king move?", listOf("One diagonal square forward or backward", "Any number of diagonal squares", "Like a chess queen", "Only forward"), 0, "English-American kings are short kings: they move one diagonal square in either direction."),
        LearningQuestion("How does an International king move?", listOf("One square only", "Like a knight", "Any unobstructed distance diagonally", "Only forward"), 2, "International draughts uses flying kings, which may travel multiple empty diagonal squares."),
        LearningQuestion("What is a multi-capture?", listOf("Capturing two or more opposing pieces in one turn", "Moving two pieces at once", "Promoting twice", "Skipping a turn"), 0, "A capture sequence continues while another legal jump is available, subject to the selected variant's rules.")
    )
    val questions = if (topic == "Chess") chessQuestions else checkersQuestions
    val question = questions[questionIndex]
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("LEARNING CENTRE", color = Brass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Chess", "Checkers").forEach { item ->
                TextButton(onClick = { topic = item }) {
                    Text(item, color = if (topic == item) Brass else Muted, fontWeight = if (topic == item) FontWeight.Bold else FontWeight.Normal)
                }
            }
        }
        if (topic == "Chess") {
            StatPanel("The board", "8 ranks × 8 files", "Chess is played on 64 alternating light and dark squares. White moves first.")
            StatPanel("The pieces", "King · Queen · Rook · Bishop · Knight · Pawn", "Each piece has its own movement. The objective is checkmate.")
            StatPanel("Special moves", "Castling · En passant · Promotion", "Special moves have strict conditions. A move cannot leave your own king in check.")
            PrimaryAction("Practise Chess", false, onChess)
        } else {
            StatPanel("The board", "Playable dark squares", "English and Russian draughts use an 8×8 board; International draughts uses a 10×10 board.")
            StatPanel("Captures", "Captures are compulsory", "A player must take an available capture. International draughts also requires a maximum capture sequence.")
            StatPanel("Kings", "Short kings and flying kings", "English kings move one diagonal square. International and Russian kings can move multiple squares.")
            PrimaryAction("Practise Checkers", false, onCheckers)
        }
        Text("QUICK KNOWLEDGE CHECK", color = Brass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Text("Question ${questionIndex + 1} of ${questions.size} · Score $score", color = Muted, fontSize = 12.sp)
        Text(question.prompt, color = Paper, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        question.choices.forEachIndexed { index, choice ->
            val chosen = selectedAnswer == index
            val correct = submitted && index == question.answer
            val wrong = submitted && chosen && index != question.answer
            Row(
                Modifier.fillMaxWidth()
                    .background(
                        when {
                            correct -> Color(0x332E9B67)
                            wrong -> Color(0x33C45151)
                            chosen -> RoyalBlue.copy(alpha = .24f)
                            else -> Panel
                        }, RoundedCornerShape(10.dp)
                    )
                    .clickable(enabled = !submitted) { selectedAnswer = index }
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(listOf("A", "B", "C", "D")[index], color = Brass, fontWeight = FontWeight.Bold)
                Text(choice, color = Paper, fontSize = 13.sp, modifier = Modifier.padding(start = 10.dp))
            }
        }
        if (submitted) {
            Text(if (selectedAnswer == question.answer) "Correct." else "Not quite. The correct answer is ${question.choices[question.answer]}.", color = if (selectedAnswer == question.answer) Color(0xFF6FD19B) else Color(0xFFE6A36F), fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(question.explanation, color = Muted, fontSize = 12.sp)
            PrimaryAction(if (questionIndex == questions.lastIndex) "Finish quiz" else "Next question", false) {
                if (questionIndex == questions.lastIndex) {
                    questionIndex = 0
                    score = 0
                } else questionIndex++
            }
        } else {
            PrimaryAction("Check answer", selectedAnswer < 0) {
                submitted = true
                if (selectedAnswer == question.answer) score++
            }
        }
        Text("Lessons and quizzes work offline. Practice opens the selected local game.", color = Muted, fontSize = 11.sp)
    }
}
@Composable
private fun StatPanel(title: String, value: String, detail: String) {
    Column(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(14.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(title, color = Brass, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(value, color = Paper, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Text(detail, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun AchievementTile(title: String, unlocked: Boolean, description: String) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(12.dp)).padding(13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(if (unlocked) "★" else "☆", color = if (unlocked) Brass else Muted, fontSize = 27.sp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = Paper, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(description, color = Muted, fontSize = 11.sp)
        }
        Text(if (unlocked) "UNLOCKED" else "LOCKED", color = if (unlocked) Brass else Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Paper,
    unfocusedTextColor = Paper,
    focusedBorderColor = Brass,
    unfocusedBorderColor = Muted,
    focusedLabelColor = Brass,
    unfocusedLabelColor = Muted,
    cursorColor = Brass
)

@Composable
private fun PrimaryAction(label: String, busy: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !busy,
        modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue, contentColor = Color.White)
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SecondaryAction(label: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Paper)
    }
}

@Composable
private fun GameTile(
    title: String,
    emblem: String,
    leftPiece: String,
    rightPiece: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) .985f else 1f,
        animationSpec = spring(stiffness = 650f, dampingRatio = .78f),
        label = "game-card-press"
    )
    val isChess = title.equals("CHESS", ignoreCase = true)
    val accent = if (isChess) Color(0xFFE0B64C) else Color(0xFFE45A54)
    val deep = if (isChess) Color(0xFF102D70) else Color(0xFF321B3D)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .height(188.dp)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF142D62),
                        deep,
                        Color(0xFF111A2E),
                        if (isChess) Color(0xFF553C18) else Color(0xFF55242B)
                    )
                ),
                RoundedCornerShape(24.dp)
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(start = 20.dp, end = 14.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                if (isChess) "01  /  STRATEGY" else "02  /  TACTICS",
                color = accent,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.8.sp
            )
            Text(title, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.4.sp)
            Text(
                if (isChess) "Think ahead. Own the board." else "Read the board. Take control.",
                color = Color(0xFFE2E8F5),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text("PLAY  •  LEARN  •  IMPROVE", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
        }
        Box(
            modifier = Modifier
                .size(142.dp)
                .background(Color(0x332A64FF), RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            BoardArtwork(isChess = isChess, accent = accent)
            if (isChess) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    Text(leftPiece, color = Color(0xFFF5D98F), fontSize = 29.sp, fontWeight = FontWeight.Bold)
                    Text(emblem, color = Color.White, fontSize = 57.sp, fontWeight = FontWeight.Bold)
                    Text(rightPiece, color = Color(0xFFE7EAF2), fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
            } else {
                Text("◉", color = accent, fontSize = 76.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BoardArtwork(isChess: Boolean, accent: Color) {
    Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        val count = 5
        val cell = size.minDimension / count
        val boardSize = cell * count
        val left = (size.width - boardSize) / 2f
        val top = (size.height - boardSize) / 2f
        for (row in 0 until count) {
            for (column in 0 until count) {
                val light = (row + column) % 2 == 0
                drawRect(
                    color = if (light) Color(0xFFDFD0B4).copy(alpha = .34f) else Color(0xFF17243D).copy(alpha = .72f),
                    topLeft = androidx.compose.ui.geometry.Offset(left + column * cell, top + row * cell),
                    size = androidx.compose.ui.geometry.Size(cell, cell)
                )
            }
        }
        if (!isChess) {
            val pieces = listOf(
                Triple(0, 1, Color(0xFFE4B64C)),
                Triple(1, 3, Color(0xFFE45A54)),
                Triple(2, 0, Color(0xFFE4B64C)),
                Triple(3, 2, Color(0xFFE45A54)),
                Triple(4, 4, Color(0xFFE4B64C))
            )
            pieces.forEach { (row, column, color) ->
                drawCircle(
                    color = color,
                    radius = cell * .31f,
                    center = androidx.compose.ui.geometry.Offset(left + (column + .5f) * cell, top + (row + .5f) * cell)
                )
                drawCircle(
                    color = Color(0xFF10182A).copy(alpha = .55f),
                    radius = cell * .21f,
                    center = androidx.compose.ui.geometry.Offset(left + (column + .5f) * cell, top + (row + .5f) * cell),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = cell * .055f)
                )
            }
        } else {
            drawCircle(
                color = accent.copy(alpha = .78f),
                radius = cell * .28f,
                center = androidx.compose.ui.geometry.Offset(left + cell * 1.5f, top + cell * 3.5f)
            )
            drawCircle(
                color = Color.White.copy(alpha = .72f),
                radius = cell * .24f,
                center = androidx.compose.ui.geometry.Offset(left + cell * 3.5f, top + cell * 1.5f)
            )
        }
    }
}

private fun gameScreen(game: String?): Screen = when (game) {
    "Chess" -> Screen.CHESS
    "Draughts" -> Screen.DRAUGHTS
    else -> Screen.GAMES
}

private fun friendlyError(error: Throwable): String {
    val message = error.message.orEmpty()
    return when {
        message.contains("invalid login", ignoreCase = true) -> "Email or password is incorrect."
        message.contains("already registered", ignoreCase = true) -> "That email is already registered. Sign in instead."
        message.contains("network", ignoreCase = true) -> "Network error. Check your internet connection and try again."
        message.isNotBlank() -> message.take(180)
        else -> "Something went wrong. Please try again."
    }
}
