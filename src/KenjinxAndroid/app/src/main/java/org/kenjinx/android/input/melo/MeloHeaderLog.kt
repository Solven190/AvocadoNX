package org.kenjinx.android.input.melo

import android.content.Context
import java.io.File

object MeloHeaderLog {
    fun tap(context: Context, isLandscape: Boolean, expandedBefore: Boolean) {
        runCatching {
            val dir = File(context.getExternalFilesDir(null), "Logs")
            if (!dir.exists()) dir.mkdirs()
            File(dir, "melo-header.log").appendText(
                "TAP landscape=$isLandscape expandedBefore=$expandedBefore time=${System.currentTimeMillis()}\n"
            )
        }
    }
}
