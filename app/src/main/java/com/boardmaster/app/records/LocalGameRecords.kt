package com.boardmaster.app.records

import android.content.Context

data class LocalGameRecord(
    val timestamp: Long,
    val game: String,
    val variant: String,
    val result: String,
    val finish: String,
    val moveCount: Int,
    val mode: String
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
        mode: String
    ) {
        val settings = context.getSharedPreferences("boardmaster_settings", Context.MODE_PRIVATE)
        if (!settings.getBoolean("save_local_history", true)) return

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val entry = LocalGameRecord(
            System.currentTimeMillis(), clean(game), clean(variant), clean(result),
            clean(finish), moveCount.coerceAtLeast(0), clean(mode)
        )
        val updated = (listOf(entry) + all(context)).take(200)
        prefs.edit().putString(KEY, updated.joinToString("\n", transform = ::encode)).apply()
    }

    private fun clean(value: String) = value.replace('|', '/').replace('\n', ' ').replace('\r', ' ')

    private fun encode(record: LocalGameRecord): String =
        listOf(record.timestamp, record.game, record.variant, record.result, record.finish,
            record.moveCount, record.mode).joinToString("|")

    private fun decode(line: String): LocalGameRecord? = runCatching {
        val p = line.split('|')
        require(p.size == 7)
        LocalGameRecord(p[0].toLong(), p[1], p[2], p[3], p[4], p[5].toInt(), p[6])
    }.getOrNull()
}
