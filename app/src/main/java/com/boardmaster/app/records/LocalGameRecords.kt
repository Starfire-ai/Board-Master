package com.boardmaster.app.records

import android.content.Context
import android.util.Base64

data class LocalGameRecord(
    val timestamp: Long,
    val game: String,
    val variant: String,
    val result: String,
    val finish: String,
    val moveCount: Int,
    val mode: String,
    val moves: List<String> = emptyList(),
    val playerSide: String? = null,
    val playerOutcome: String? = null,
    val snapshots: List<String> = emptyList()
)

object LocalGameRecords {
    private const val PREFS = "boardmaster_game_records"
    private const val KEY = "completed"

    fun all(context: Context): List<LocalGameRecord> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "").orEmpty()
        return raw.lineSequence().mapNotNull(::decode).sortedByDescending { it.timestamp }.toList()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY)
            .apply()
    }

    fun record(
        context: Context,
        game: String,
        variant: String,
        result: String,
        finish: String,
        moveCount: Int,
        mode: String,
        moves: List<String> = emptyList(),
        playerSide: String? = null,
        snapshots: List<String> = emptyList()
    ) {
        val settings = context.getSharedPreferences("boardmaster_settings", Context.MODE_PRIVATE)
        if (!settings.getBoolean("save_local_history", true)) return

        val playerOutcome = when {
            playerSide == null -> null
            result == "Draw" -> "Draw"
            result.startsWith(playerSide, ignoreCase = true) -> "Win"
            else -> "Loss"
        }
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entry = LocalGameRecord(
            System.currentTimeMillis(), clean(game), clean(variant), clean(result),
            clean(finish), moveCount.coerceAtLeast(0), clean(mode), moves.map(::clean),
            playerSide?.let(::clean), playerOutcome, snapshots.map { it.replace('\n', ' ').replace('\r', ' ') }
        )
        val updated = (listOf(entry) + all(context)).take(200)
        prefs.edit().putString(KEY, updated.joinToString("\n", transform = ::encode)).apply()
    }

    private fun clean(value: String) = value.replace('|', '/').replace('\n', ' ').replace('\r', ' ')

    private fun encode(record: LocalGameRecord): String =
        listOf(
            record.timestamp, record.game, record.variant, record.result, record.finish,
            record.moveCount, record.mode, encodeMoves(record.moves),
            record.playerSide ?: "-", record.playerOutcome ?: "-", encodeMoves(record.snapshots)
        ).joinToString("|")

    private fun encodeMoves(moves: List<String>): String =
        if (moves.isEmpty()) "-" else moves.joinToString(",") { move ->
            Base64.encodeToString(move.toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        }

    private fun decodeMoves(value: String): List<String> =
        if (value.isBlank() || value == "-") emptyList() else value.split(',').map { encoded ->
            String(Base64.decode(encoded, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
        }

    private fun decode(line: String): LocalGameRecord? = runCatching {
        val p = line.split('|')
        require(p.size == 7 || p.size == 8 || p.size == 10 || p.size == 11)
        LocalGameRecord(
            p[0].toLong(), p[1], p[2], p[3], p[4], p[5].toInt(), p[6],
            if (p.size >= 8) decodeMoves(p[7]) else emptyList(),
            if (p.size >= 10 && p[8] != "-") p[8] else null,
            if (p.size >= 10 && p[9] != "-") p[9] else null,
            if (p.size == 11) decodeMoves(p[10]) else emptyList()
        )
    }.getOrNull()
}
