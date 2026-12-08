package com.srautoclick.engine

object DelayUnits {
    fun toMs(value: Int, unit: Int): Int {
        val safe = value.coerceAtLeast(1)
        return when (unit) {
            1 -> (safe * 1000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            2 -> (safe * 60_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
            else -> safe
        }
    }
}
