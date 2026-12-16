package com.boardmaster.app.online

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.boardmaster.app.BoardMasterSupabase
import io.github.jan.supabase.gotrue.gotrue
import io.github.jan.supabase.gotrue.currentSessionOrNull
import org.json.JSONObject

private val OnlineInk = Color(0xFF080D1C)
private val OnlinePanel = Color(0xFF111A2E)
private val OnlinePaper = Color(0xFFF5F7FC)
private val OnlineMuted = Color(0xFFAAB6CC)
private val OnlineBrass = Color(0xFFD9A62E)
private val OnlineBlue = Color(0xFF245BFF)

@Composable
fun OnlineLobbyScreen(
    guest: Boolean,
    onBack: () -> Unit,
    onOpenGame: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUserId = BoardMasterSupabase.client.gotrue.currentSessionOrNull()?.user?.id.orEmpty()
    var inviteInput by remember { mutableStateOf("") }
    var gameType by remember { mutableStateOf("chess") }
    var variant by remember { mutableStateOf("standard") }
    var visibility by remember { mutableStateOf("public") }
    var sessions by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var loadingLobby by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    suspend fun refreshLobby() {
        loadingLobby = true
        runCatching { OnlineGameApi.call(context, "list") }
            .onSuccess { sessions = OnlineGameApi.sessionsFrom(it); notice = "" }
            .onFailure { notice = it.message ?: "Could not refresh the lobby." }
        loadingLobby = false
    }

    LaunchedEffect(guest) {
        if (!guest) refreshLobby()
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        TextButton(onClick = onBack) { Text("‹  BACK", color = OnlineBrass, fontWeight = FontWeight.Bold) }
        Text("ONLINE PLAY", color = OnlineBrass, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Text("Play a live match against another BoardMaster account.", color = OnlineMuted, fontSize = 12.sp)
        if (guest) {
            Card(colors = CardDefaults.cardColors(containerColor = OnlinePanel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sign in required", color = OnlinePaper, fontWeight = FontWeight.SemiBold)
                    Text("Guest play remains offline. Sign in or create a BoardMaster account to enter online matches.", color = OnlineMuted, fontSize = 12.sp)
                }
            }
        } else {
            Card(colors = CardDefaults.cardColors(containerColor = OnlinePanel), shape = RoundedCornerShape(14.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CREATE A MATCH", color = OnlineBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("chess" to "Chess", "draughts" to "Checkers").forEach { (value, label) ->
                            TextButton(onClick = {
                                gameType = value
                                variant = if (value == "chess") "standard" else "english"
                            }) {
                                Text(label, color = if (gameType == value) OnlineBrass else OnlineMuted, fontWeight = if (gameType == value) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                    if (gameType == "draughts") {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("english", "international", "russian").forEach { choice ->
                                TextButton(onClick = { variant = choice }) {
                                    Text(choice.replaceFirstChar { it.uppercase() }, color = if (variant == choice) OnlineBrass else OnlineMuted, fontSize = 10.sp)
                                }
                            }
                        }
                    } else {
                        Text("Standard chess", color = OnlineMuted, fontSize = 12.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("public" to "Public lobby", "private" to "Private invite").forEach { (value, label) ->
                            TextButton(onClick = { visibility = value }) {
                                Text(label, color = if (visibility == value) OnlineBrass else OnlineMuted, fontSize = 11.sp)
                            }
                        }
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                notice = ""
                                runCatching {
                                    OnlineGameApi.call(context, "create", mapOf(
                                        "game_type" to gameType,
                                        "variant" to variant,
                                        "visibility" to visibility
                                    ))
                                }.onSuccess { response ->
                                    val session = response.optJSONObject("session")
                                    val id = session?.optString("id").orEmpty()
                                    if (id.isNotBlank()) {
                                        inviteCode = if (visibility == "private") id else ""
                                        onOpenGame(id)
                                    } else notice = "The match was created but its ID was not returned."
                                }.onFailure { notice = it.message ?: "Could not create the match." }
                                busy = false
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = OnlineBlue, contentColor = Color.White)
                    ) {
                        if (busy) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        else Text(if (visibility == "private") "Create private invite" else "Create public match")
                    }
                    if (inviteCode.isNotBlank()) {
                        Text("Private invite code: $inviteCode", color = OnlinePaper, fontSize = 10.sp)
                        TextButton(onClick = { OnlineGameApi.copyMatchCode(context, inviteCode); notice = "Invite code copied." }) {
                            Text("Copy invite code", color = OnlineBrass)
                        }
                    }
                }
            }

            Card(colors = CardDefaults.cardColors(containerColor = OnlinePanel), shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("JOIN WITH INVITE CODE", color = OnlineBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = inviteInput,
                        onValueChange = { inviteInput = it.trim() },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Private match ID") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = OnlinePaper, unfocusedTextColor = OnlinePaper,
                            focusedBorderColor = OnlineBrass, unfocusedBorderColor = OnlineMuted,
                            focusedLabelColor = OnlineBrass, unfocusedLabelColor = OnlineMuted
                        )
                    )
                    Button(
                        onClick = {
                            scope.launch {
                                busy = true
                                runCatching { OnlineGameApi.call(context, "join", mapOf("session_id" to inviteInput.trim())) }
                                    .onSuccess { onOpenGame(inviteInput.trim()) }
                                    .onFailure { notice = it.message ?: "Could not join this private match." }
                                busy = false
                            }
                        },
                        enabled = !busy && inviteInput.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = OnlineBlue)
                    ) { Text("Join private match", color = Color.White) }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("PUBLIC LOBBY", color = OnlineBrass, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                TextButton(enabled = !loadingLobby, onClick = { scope.launch { refreshLobby() } }) {
                    Text(if (loadingLobby) "Refreshing…" else "Refresh", color = OnlinePaper, fontSize = 11.sp)
                }
            }
            if (loadingLobby && sessions.isEmpty()) {
                Box(Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OnlineBrass)
                }
            } else if (sessions.isEmpty()) {
                Text("No public matches are waiting. Create one to open the lobby.", color = OnlineMuted, fontSize = 12.sp)
            } else {
                sessions.forEach { session ->
                    val id = session.optString("id")
                    val type = session.optString("game_type").replaceFirstChar { it.uppercase() }
                    val variantName = session.optString("variant")
                    val created = session.optString("created_at").replace("T", " ").take(16)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OnlinePanel),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("$type · $variantName", color = OnlinePaper, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                Text("Waiting for opponent · $created", color = OnlineMuted, fontSize = 10.sp)
                                Text("Match ${id.take(8).uppercase()}", color = OnlineBrass, fontSize = 10.sp)
                            }
                            TextButton(onClick = {
                                if (session.optString("created_by") == currentUserId) {
                                    onOpenGame(id)
                                } else {
                                    scope.launch {
                                        busy = true
                                        runCatching { OnlineGameApi.call(context, "join", mapOf("session_id" to id)) }
                                            .onSuccess { onOpenGame(id) }
                                            .onFailure { notice = it.message ?: "Could not join the match."; refreshLobby() }
                                        busy = false
                                    }
                                }
                            }, enabled = !busy) {
                                Text(if (session.optString("created_by") == currentUserId) "Open" else "Join", color = OnlineBrass, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        if (notice.isNotBlank()) Text(notice, color = if (notice.contains("copied", true)) OnlineBrass else Color(0xFFE5A47C), fontSize = 11.sp)
        Text("Online matches are currently unrated. Local Chess and Checkers remain playable without an internet connection.", color = OnlineMuted, fontSize = 11.sp)
    }
}
