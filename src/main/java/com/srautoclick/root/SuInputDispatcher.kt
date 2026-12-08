package com.srautoclick.root

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter

class SuInputDispatcher : RootDispatcher {
    private val lock = Any()
    private var process: Process? = null
    private var writer: BufferedWriter? = null

    override fun isAvailable(): Boolean {
        return try {
            val proc = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
            val out = BufferedReader(InputStreamReader(proc.inputStream)).use { it.readText() }
            proc.waitFor()
            out.contains("uid=0")
        } catch (_: Exception) {
            false
        }
    }

    override fun tap(x: Int, y: Int, holdMs: Int, endX: Int, endY: Int) {
        if (holdMs >= 15) {
            sendLine("input touchscreen swipe $x $y $endX $endY $holdMs")
        } else {
            sendLine("input touchscreen tap $x $y")
        }
    }

    override fun swipe(x1: Int, y1: Int, x2: Int, y2: Int, durationMs: Int) {
        sendLine("input touchscreen swipe $x1 $y1 $x2 $y2 $durationMs")
    }

    override fun stop() {
        synchronized(lock) {
            closeSessionLocked()
        }
    }

    private fun sendLine(cmd: String) {
        synchronized(lock) {
            try {
                val out = ensureSessionLocked() ?: return
                out.write(cmd)
                out.newLine()
                out.flush()
            } catch (_: Exception) {
                closeSessionLocked()
                try {
                    val retryOut = ensureSessionLocked() ?: return
                    retryOut.write(cmd)
                    retryOut.newLine()
                    retryOut.flush()
                } catch (_: Exception) {
                    closeSessionLocked()
                }
            }
        }
    }

    private fun ensureSessionLocked(): BufferedWriter? {
        val current = process
        val currentWriter = writer
        if (current != null && currentWriter != null && isAlive(current)) {
            return currentWriter
        }
        closeSessionLocked()
        return try {
            val started = ProcessBuilder("su").redirectErrorStream(true).start()
            Thread {
                runCatching {
                    BufferedReader(InputStreamReader(started.inputStream)).use { reader ->
                        while (reader.readLine() != null) {
                        }
                    }
                }
            }.apply {
                isDaemon = true
                start()
            }
            val newWriter = BufferedWriter(OutputStreamWriter(started.outputStream))
            process = started
            writer = newWriter
            newWriter
        } catch (_: Exception) {
            null
        }
    }

    private fun isAlive(proc: Process): Boolean {
        return try {
            proc.exitValue()
            false
        } catch (_: IllegalThreadStateException) {
            true
        }
    }

    private fun closeSessionLocked() {
        runCatching { writer?.write("exit\n") }
        runCatching { writer?.flush() }
        runCatching { writer?.close() }
        runCatching { process?.destroy() }
        writer = null
        process = null
    }
}
