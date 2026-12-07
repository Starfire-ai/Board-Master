package com.boardmaster.app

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF101713)
private val Panel = Color(0xFF1B2821)
private val Paper = Color(0xFFEDE9DC)
private val Muted = Color(0xFF9EAA9F)
private val Brass = Color(0xFFC5A66A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                background = Ink,
                surface = Panel,
                primary = Brass,
                onPrimary = Ink,
                onBackground = Paper,
                onSurface = Paper
            )) {
                BoardMasterRoot()
            }
        }
    }
}

@Composable
private fun BoardMasterRoot() {
    var selected by remember { mutableStateOf<String?>(null) }
    Surface(modifier = Modifier.fillMaxSize(), color = Ink) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("BOARDMASTER", color = Brass, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("The strategy room.", color = Paper, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
                }
                Text("GUEST", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Text("CHOOSE YOUR GAME", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            GameTile("Chess", "Classic strategy · 8 × 8", "♟") { selected = "Chess" }
            GameTile("Draughts", "Captures, kings and variants", "◈") { selected = "Draughts" }
            GameTile("Go", "Territory and influence", "碁") { selected = "Go" }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                selected?.let { "$it selected — game engine and match setup are the next implementation stage." }
                    ?: "Offline-first · Guest access · Three strategy games",
                color = Muted,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun GameTile(title: String, subtitle: String, mark: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Panel, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .background(Color(0xFF29392F), RoundedCornerShape(14.dp))
                .padding(horizontal = 17.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(mark, color = Brass, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Paper, fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, color = Muted, fontSize = 12.sp)
        }
        Text("›", color = Brass, fontSize = 26.sp)
    }
}
