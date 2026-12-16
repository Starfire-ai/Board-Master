package com.boardmaster.app.settings

import android.content.Context
import androidx.compose.ui.graphics.Color

data class BoardPalette(
    val id: String,
    val name: String,
    val lightSquare: Color,
    val darkSquare: Color,
    val wood: Color,
    val grid: Color
)

object BoardPalettes {
    val CLASSIC = BoardPalette(
        "classic", "Classic wood",
        Color(0xFFF0D9B5), Color(0xFFB58863),
        Color(0xFFD8B77D), Color(0xFF58452F)
    )
    val FOREST = BoardPalette(
        "forest", "Forest",
        Color(0xFFE5E9D5), Color(0xFF6B8E65),
        Color(0xFFD9C89A), Color(0xFF5C5036)
    )
    val OCEAN = BoardPalette(
        "ocean", "Ocean",
        Color(0xFFDCE9F0), Color(0xFF6386A3),
        Color(0xFFC4D6E3), Color(0xFF38536B)
    )

    val all = listOf(CLASSIC, FOREST, OCEAN)

    fun from(id: String?): BoardPalette = all.firstOrNull { it.id == id } ?: CLASSIC
}

fun loadBoardPalette(context: Context, game: String? = null): BoardPalette {
    val prefs = context.getSharedPreferences("boardmaster_settings", Context.MODE_PRIVATE)
    val key = when (game?.lowercase()) {
        "chess" -> "chess_board_theme"
        "checkers", "draughts" -> "checkers_board_theme"
        else -> "board_theme"
    }
    val id = prefs.getString(key, prefs.getString("board_theme", "classic"))
    return BoardPalettes.from(id)
}
