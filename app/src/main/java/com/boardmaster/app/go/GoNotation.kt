package com.boardmaster.app.go

data class GoRecordedMove(val black: Boolean, val point: Int?)

object GoNotation {
    fun toSgf(size: Int, rules: GoRuleset, komi: Double, moves: List<GoRecordedMove>): String {
        require(size == 9 || size == 13 || size == 19)
        val ruleName = when (rules.id) {
            "japanese" -> "Japanese"
            "chinese" -> "Chinese"
            "aga" -> "AGA"
            "new_zealand" -> "New Zealand"
            else -> rules.id
        }
        return buildString {
            append("(;GM[1]FF[4]CA[UTF-8]AP[BoardMaster]SZ[")
            append(size).append("]KM[").append(komi).append("]RU[").append(ruleName).append(']')
            moves.forEach { move ->
                append(';').append(if (move.black) 'B' else 'W').append('[')
                move.point?.let { point ->
                    require(point in 0 until size * size)
                    val row = point / size
                    val col = point % size
                    append('a' + col).append('a' + row)
                }
                append(']')
            }
            append(')')
        }
    }
}
