package org.kenjinx.android.input.melo

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Temporary diagnostic log for the editor freeze. Writes next to crash.log
// so it can be sent the same way. Removed once the freeze is diagnosed.
object MeloGestureLog {
    private const val LOG_FOLDER = "Logs"
    private const val LOG_FILE = "melo-gesture.log"

    private fun file(context: Context): File {
        val base = context.getExternalFilesDir(null) ?: context.filesDir
        val dir = File(base, LOG_FOLDER).apply { if (!exists()) mkdirs() }
        return File(dir, LOG_FILE)
    }

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }

    fun append(context: Context, msg: String) {
        runCatching {
            val stamp = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()).format(Date())
            file(context).appendText("$stamp [${Thread.currentThread().name}] $msg\n")
        }
    }

    // Watches the main thread from a background thread: posts a ping every
    // 100ms and logs whenever the main thread takes over 300ms to run it.
    class StallWatch(private val context: Context) {
        @Volatile
        private var running = true
        private val mainHandler = Handler(Looper.getMainLooper())
        private val thread = Thread({
            while (running) {
                val postedAt = SystemClock.uptimeMillis()
                mainHandler.post {
                    val delay = SystemClock.uptimeMillis() - postedAt
                    if (delay > 300) {
                        append(context, "MAIN-THREAD STALL ${delay}ms")
                    }
                }
                try {
                    Thread.sleep(100)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }, "melo-stall-watch")

        fun start() = runCatching { thread.start() }

        fun stop() {
            running = false
            thread.interrupt()
        }
    }
}
