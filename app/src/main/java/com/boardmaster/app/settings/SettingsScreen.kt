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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SettingsBackground = Color(0xFF101713)
private val SettingsPanel = Color(0xFF1B2821)
private val SettingsText = Color(0xFFF1EBDD)
private val SettingsMuted = Color(0xFF9EAA9F)
private val SettingsBrass = Color(0xFFC5A66A)

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("boardmaster_settings", 0) }
    var selected by remember { mutableStateOf(loadBoardPalette(context).id) }

    Column(
        modifier = Modifier.fillMaxSize().background(SettingsBackground).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("‹  BACK", color = SettingsBrass, fontSize = 13.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clickable(onClick = onBack).padding(vertical = 8.dp))
        Text("Settings", color = SettingsText, fontSize = 27.sp, fontWeight = FontWeight.SemiBold)
        Text("Board appearance", color = SettingsBrass, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text("Choose a board palette. The selection is used across Chess, Draughts and Go.", color = SettingsMuted, fontSize = 12.sp)
        BoardPalettes.all.forEach { palette ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable {
                    selected = palette.id
                    prefs.edit().putString("board_theme", palette.id).apply()
                },
                colors = CardDefaults.cardColors(containerColor = SettingsPanel),
                shape = RoundedCornerShape(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected == palette.id,
                        onClick = {
                            selected = palette.id
                            prefs.edit().putString("board_theme", palette.id).apply()
                        }
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(palette.name, color = SettingsText, fontWeight = FontWeight.SemiBold)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            listOf(palette.lightSquare, palette.darkSquare, palette.wood, palette.grid).forEach { swatch ->
                                Box(
                                    Modifier.size(26.dp).background(swatch, RoundedCornerShape(5.dp))
                                        .border(1.dp, Color(0x44000000), RoundedCornerShape(5.dp))
                                )
                            }
                        }
                    }
                    if (selected == palette.id) Text("Selected", color = SettingsBrass, fontSize = 11.sp)
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Text("BoardMaster · Local preferences", color = SettingsMuted, fontSize = 10.sp)
    }
}
