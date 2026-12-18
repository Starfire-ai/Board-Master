package com.boardmaster.app.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.boardmaster.app.records.LocalGameRecords
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import kotlinx.coroutines.launch

private val SettingsBackground = Color(0xFF080D1C)
private val SettingsPanel = Color(0xFF111A2E)
private val SettingsText = Color(0xFFF5F7FC)
private val SettingsMuted = Color(0xFFAAB6CC)
private val SettingsBrass = Color(0xFFD9A62E)
private val SettingsBlue = Color(0xFF245BFF)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("boardmaster_settings", 0) }
    var chessPalette by remember { mutableStateOf(BoardPalettes.from(prefs.getString("chess_board_theme", prefs.getString("board_theme", "classic"))).id) }
    var checkersPalette by remember { mutableStateOf(BoardPalettes.from(prefs.getString("checkers_board_theme", prefs.getString("board_theme", "classic"))).id) }
    var updateInfo by remember { mutableStateOf<BoardMasterUpdate?>(null) }
    var updateStatus by remember { mutableStateOf("Check whether a newer BoardMaster version is available.") }
    var checkingUpdate by remember { mutableStateOf(false) }
    var downloadReady by remember { mutableStateOf(AppUpdateManager.hasCompletedDownload(context)) }
    val scope = rememberCoroutineScope()

    DisposableEffect(context) {
        val receiver = AppUpdateManager.registerDownloadCompletion(context) { successful ->
            downloadReady = successful
            updateStatus = if (successful) "Update downloaded. Tap Install update to continue."
                else "The update download failed. Check your connection and download it again."
        }
        onDispose { runCatching { context.unregisterReceiver(receiver) } }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(SettingsBackground)
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Text("‹  BACK", color = SettingsBrass, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF142B58)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    Modifier.size(54.dp).background(SettingsBrass.copy(alpha = .16f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⚙", color = SettingsBrass, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("YOUR STRATEGY ROOM", color = SettingsBrass, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.6.sp)
                    Text("Settings", color = SettingsText, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                    Text("Make BoardMaster play your way.", color = SettingsMuted, fontSize = 11.sp)
                }
            }
        }
        Text("PREFERENCES & CONTROLS", color = SettingsBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text("Changes are saved on this device.", color = SettingsMuted, fontSize = 12.sp)

        SettingsSection("ACCOUNT", "Your BoardMaster identity and account access") {
            SettingsInfo("Account", "Sign-in, guest conversion and account security are managed from your Profile.")
            SettingsInfo("Data storage", "Guest preferences and local game records stay on this device.")
        }

        SettingsSection("GAME PREFERENCES", "Independent defaults for each game") {
            PreferenceToggle(prefs, "chess_coordinates", "Chess board coordinates", "Show rank and file labels on Chess boards.", true)
            PreferenceToggle(prefs, "chess_highlight_last_move", "Highlight last Chess move", "Show the previous move on the board.", true)
            PreferenceToggle(prefs, "checkers_highlight_last_move", "Highlight last Checkers move", "Show the previous move on the board.", true)
            PreferenceToggle(prefs, "confirm_resign", "Confirm resignation", "Ask before ending a game by resignation.", true)
            PreferenceToggle(prefs, "show_legal_hints", "Legal move hints", "Show available legal destinations after selecting a piece.", true)
        }

        SettingsSection("BOARD APPEARANCE", "Chess and Checkers keep separate board themes") {
            Text("CHESS", color = SettingsBrass, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            BoardPalettes.all.forEach { palette ->
                PaletteChoice(palette, chessPalette == palette.id) {
                    chessPalette = palette.id
                    prefs.edit().putString("chess_board_theme", palette.id).apply()
                }
            }
            Text("CHECKERS", color = SettingsBrass, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp))
            BoardPalettes.all.forEach { palette ->
                PaletteChoice(palette, checkersPalette == palette.id) {
                    checkersPalette = palette.id
                    prefs.edit().putString("checkers_board_theme", palette.id).apply()
                }
            }
        }

        SettingsSection("PIECE APPEARANCE", "Choose how pieces are displayed in both games") {
            PreferenceChoice(prefs, "piece_style", "Classic", listOf("Classic", "Letter"))
            Text("Classic uses traditional chess symbols and crowned draughts pieces. Letter uses clear piece initials.", color = SettingsMuted, fontSize = 11.sp)
        }

        SettingsSection("SOUND", "Local move feedback; no audio is sent online") {
            PreferenceToggle(prefs, "game_sounds", "Game sounds", "Play a short tone after each move.", false)
            PreferenceToggle(prefs, "haptic_feedback", "Haptic feedback", "Use a light vibration after each move.", false)
        }

        SettingsSection("NOTIFICATIONS", "Online activity reminders") {
            SettingsInfo("Background push", "Not enabled")
            SettingsInfo("Live match updates", "Available while an online match is open")
            Text("BoardMaster does not send background push notifications. Live match state updates arrive while the match screen is open.", color = SettingsMuted, fontSize = 11.sp)
        }

        SettingsSection("LANGUAGE", "App display language") {
            SettingsInfo("Current language", "English")
            Text("English is the currently supported interface language. Additional translations will be added only when the full interface is translated.", color = SettingsMuted, fontSize = 11.sp)
        }

        SettingsSection("PRIVACY", "Control local data and optional activity") {
            PreferenceToggle(prefs, "save_local_history", "Save game history", "Keep completed games and in-progress positions on this device.", true) { enabled ->
                if (!enabled) {
                    LocalGameRecords.clear(context)
                    context.getSharedPreferences("boardmaster_chess_local", 0).edit().remove("positions").remove("moves").remove("completed_recorded").apply()
                    context.getSharedPreferences("boardmaster_draughts_local", 0).edit().remove("positions").remove("moves").remove("completed_recorded").apply()
                }
            }
            SettingsInfo("Diagnostics", "No diagnostic data is currently shared.")
            SettingsInfo("Guest privacy", "Guest play does not require an online account. Online services require sign-in.")
        }

        SettingsSection("ACCESSIBILITY", "Adjust board visibility and control size") {
            PreferenceToggle(prefs, "high_contrast_board", "High-contrast board", "Use stronger light and dark square contrast.", false)
            PreferenceToggle(prefs, "large_controls", "Larger pieces and controls", "Increase piece size and primary button height.", false)
            SettingsInfo("Board coordinates", "Controlled separately in Game Preferences for Chess.")
            SettingsInfo("Legal move hints", "Controlled separately in Game Preferences for both games.")
        }

        SettingsSection("ABOUT", "BoardMaster application information") {
            val version = runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Unknown"
            }.getOrDefault("Unknown")
            SettingsInfo("Version", version)
            SettingsInfo("Games", "Chess and Checkers")
            SettingsInfo("Mode", "Offline local play with optional online account features")
            Text(updateStatus, color = SettingsMuted, fontSize = 12.sp)
            TextButton(enabled = !checkingUpdate, onClick = {
                scope.launch {
                    checkingUpdate = true
                    updateStatus = "Checking for updates…"
                    when (val result = AppUpdateManager.checkForUpdate()) {
                        UpdateCheckResult.UpToDate -> {
                            updateInfo = null
                            downloadReady = false
                            updateStatus = "BoardMaster is up to date."
                        }
                        is UpdateCheckResult.Available -> {
                            updateInfo = result.update
                            downloadReady = false
                            updateStatus = "Version ${result.update.versionName} is available."
                        }
                        is UpdateCheckResult.Failed -> updateStatus = result.message
                    }
                    checkingUpdate = false
                }
            }) { Text(if (checkingUpdate) "Checking…" else "Check for updates", color = SettingsText) }
            updateInfo?.let { update ->
                TextButton(onClick = {
                    runCatching {
                        AppUpdateManager.downloadUpdate(context, update)
                        updateStatus = "Downloading version ${update.versionName}…"
                    }.onFailure { updateStatus = "Could not start the download. Try again." }
                }) { Text("Download update", color = SettingsBrass) }
            }
            if (downloadReady) {
                TextButton(onClick = {
                    val opened = runCatching { AppUpdateManager.installDownloadedUpdate(context) }.getOrDefault(false)
                    updateStatus = if (opened) "Android's installer opened. Approve the update there."
                    else "Allow BoardMaster to install unknown apps in Android settings, then tap Install update again."
                }) { Text("Install update", color = SettingsBrass) }
            }
        }

        Text("BoardMaster · Settings are stored locally unless a feature explicitly requires an online account.", color = SettingsMuted, fontSize = 10.sp,
            modifier = Modifier.padding(vertical = 10.dp))
    }
}

@Composable
private fun SettingsSection(title: String, subtitle: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SettingsPanel),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, SettingsBrass.copy(alpha = .16f), RoundedCornerShape(18.dp))
    ) {
        Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(width = 3.dp, height = 25.dp).background(SettingsBrass, RoundedCornerShape(4.dp)))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(title, color = SettingsBrass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.15.sp)
                    Text(subtitle, color = SettingsMuted, fontSize = 10.sp)
                }
            }
            content()
        }
    }
}

@Composable
private fun SettingsInfo(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = SettingsText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Text(value, color = SettingsMuted, fontSize = 11.sp, modifier = Modifier.weight(1f).padding(start = 12.dp))
    }
}

@Composable
private fun PreferenceToggle(
    prefs: android.content.SharedPreferences,
    key: String,
    title: String,
    description: String,
    default: Boolean,
    onChanged: ((Boolean) -> Unit)? = null
) {
    var enabled by remember(key) { mutableStateOf(prefs.getBoolean(key, default)) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = SettingsText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(description, color = SettingsMuted, fontSize = 10.sp)
        }
        Switch(checked = enabled, onCheckedChange = {
            enabled = it
            prefs.edit().putBoolean(key, it).apply()
            onChanged?.invoke(it)
        })
    }
}

@Composable
private fun PreferenceChoice(
    prefs: android.content.SharedPreferences,
    key: String,
    default: String,
    choices: List<String>
) {
    var selected by remember(key) { mutableStateOf(prefs.getString(key, default) ?: default) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Piece set", color = SettingsText, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.forEach { choice ->
                Text(choice, color = if (selected == choice) SettingsBrass else SettingsMuted,
                    modifier = Modifier.background(if (selected == choice) SettingsBlue.copy(alpha = .18f) else Color.Transparent,
                        RoundedCornerShape(9.dp)).clickable {
                        selected = choice
                        prefs.edit().putString(key, choice).apply()
                    }.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun PaletteChoice(palette: BoardPalette, selected: Boolean, onSelect: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onSelect),
        colors = CardDefaults.cardColors(containerColor = if (selected) SettingsBlue.copy(alpha = .15f) else SettingsPanel),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onSelect)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(palette.name, color = SettingsText, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(palette.lightSquare, palette.darkSquare, palette.wood, palette.grid).forEach { swatch ->
                        Box(Modifier.size(22.dp).background(swatch, RoundedCornerShape(5.dp))
                            .border(1.dp, Color(0x44000000), RoundedCornerShape(5.dp)))
                    }
                }
            }
            if (selected) Text("Selected", color = SettingsBrass, fontSize = 10.sp)
        }
    }
}
