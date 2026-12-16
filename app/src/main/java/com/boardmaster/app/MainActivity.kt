package com.boardmaster.app

import com.boardmaster.app.chess.ChessGameScreen
import com.boardmaster.app.draughts.DraughtsGameScreen
import com.boardmaster.app.settings.SettingsScreen
import com.boardmaster.app.settings.AppUpdateManager
import com.boardmaster.app.settings.UpdateCheckResult
import io.github.jan.supabase.auth.handleDeeplinks

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private enum class Screen { WELCOME, CREATE_ACCOUNT, SIGN_IN, GAMES, GAME_ENTRY, CHESS, DRAUGHTS, SETTINGS }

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
        updateAvailable = AppUpdateManager.checkForUpdate() is UpdateCheckResult.Available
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BOARDMASTER", color = Brass, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(
                        when (screen) {
                            Screen.WELCOME -> "The strategy room."
                            Screen.CREATE_ACCOUNT -> "Create your account."
                            Screen.SIGN_IN -> "Welcome back."
                            Screen.GAMES -> "Choose your game."
                            Screen.GAME_ENTRY -> "Enter ${selectedGame ?: "your game"}."
                            Screen.CHESS -> "Chess."
                            Screen.DRAUGHTS -> "Draughts."
                            Screen.SETTINGS -> "Settings."
                        },
                        color = Paper, fontSize = 27.sp, fontWeight = FontWeight.SemiBold
                    )
                }
                if (screen == Screen.GAMES) {
                    Text(if (guest) "GUEST" else "PLAYER", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            when (screen) {
                Screen.WELCOME -> {
                    Text("Play first. Create an account when you need online features.", color = Muted, fontSize = 14.sp)
                    PrimaryAction("Continue as Guest", busy) {
                        scope.launch {
                            busy = true
                            notice = null
                            runCatching { authRepository.continueAsGuest() }
                                .onSuccess {
                                    userId = it
                                    guest = true
                                    screen = Screen.GAMES
                                }
                                .onFailure { notice = friendlyError(it) }
                            busy = false
                        }
                    }
                    SecondaryAction("Create Account") { screen = Screen.CREATE_ACCOUNT; notice = null }
                    SecondaryAction("Sign In") { screen = Screen.SIGN_IN; notice = null }
                }
                Screen.CREATE_ACCOUNT, Screen.SIGN_IN -> {
                    Text(
                        if (screen == Screen.CREATE_ACCOUNT && guest && !guestEmailSubmitted)
                            "Keep this guest identity. Submit your email first, open the confirmation link, then return here to set a password."
                        else if (screen == Screen.CREATE_ACCOUNT && guest)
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
                    if (screen == Screen.SIGN_IN || !guest || guestEmailSubmitted) {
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
                        guest && !guestEmailSubmitted -> "Send Verification Email"
                        guest -> "Set Password"
                        else -> "Create Account"
                    }
                    PrimaryAction(actionLabel, busy) {
                        val needsEmail = screen == Screen.CREATE_ACCOUNT && guest && !guestEmailSubmitted
                        if (email.isBlank() || (!needsEmail && password.length < 6)) {
                            notice = if (needsEmail) "Enter your email address."
                                else "Enter a valid email and a password of at least 6 characters."
                        } else {
                            scope.launch {
                                busy = true
                                notice = null
                                if (screen == Screen.CREATE_ACCOUNT && guest && !guestEmailSubmitted) {
                                    runCatching { authRepository.requestGuestAccountEmail(email) }
                                        .onSuccess { linkedId ->
                                            userId = linkedId
                                            guestEmailSubmitted = true
                                            notice = "Verification email sent. Open its confirmation link, then return to BoardMaster and set your password."
                                        }
                                        .onFailure { notice = friendlyError(it) }
                                } else if (screen == Screen.CREATE_ACCOUNT && guest) {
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
                            scope.launch {
                                busy = true
                                notice = null
                                runCatching { authRepository.continueAsGuest() }
                                    .onSuccess {
                                        userId = it
                                        guest = true
                                        screen = gameScreen(selectedGame)
                                    }
                                    .onFailure { notice = friendlyError(it) }
                                busy = false
                            }
                        }
                        SecondaryAction("Sign In") { screen = Screen.SIGN_IN; notice = null }
                        SecondaryAction("Create Account") { screen = Screen.CREATE_ACCOUNT; notice = null }
                    }
                    SecondaryAction("Back to games") { screen = Screen.GAMES; notice = null }
                }
                Screen.CHESS -> {
                    ChessGameScreen(onBack = { screen = Screen.GAMES })
                }
                Screen.DRAUGHTS -> {
                    DraughtsGameScreen(onBack = { screen = Screen.GAMES })
                }
                Screen.SETTINGS -> {
                    SettingsScreen(onBack = { screen = Screen.GAMES })
                }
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
                                scope.launch {
                                    busy = true
                                    notice = null
                                    runCatching { authRepository.continueAsGuest() }
                                        .onSuccess {
                                            userId = it
                                            guest = true
                                            screen = gameScreen(selectedGame)
                                        }
                                        .onFailure { notice = friendlyError(it) }
                                    busy = false
                                }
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(172.dp)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF163C9B), Color(0xFF07142F), Color(0xFF38220A))
                ),
                RoundedCornerShape(22.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
            Text("PLAY  •  LEARN  •  IMPROVE", color = Color(0xFFF0C45A), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            Text("Tap to continue", color = Color(0xFFD6DEEF), fontSize = 11.sp)
        }
        Box(
            modifier = Modifier
                .background(Color(0x332A64FF), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(leftPiece, color = Color(0xFFF4D27A), fontSize = 42.sp, fontWeight = FontWeight.Bold)
                Text(emblem, color = Color.White, fontSize = 38.sp, fontWeight = FontWeight.Bold)
                Text(rightPiece, color = Color(0xFFCBD5E8), fontSize = 34.sp, fontWeight = FontWeight.Bold)
            }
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
