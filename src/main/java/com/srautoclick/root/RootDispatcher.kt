package com.srautoclick.root

interface RootDispatcher {
    fun isAvailable(): Boolean
    fun tap(x: Int, y: Int, holdMs: Int = 0, endX: Int = x, endY: Int = y)
    fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, durationMs: Int)
    fun stop()
}
