package org.kenjinx.android.input.melo

import android.content.Context
import android.util.Log
import android.widget.Toast
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.kenjinx.android.R
import java.io.File

// Offset in dp, added to the element's default position
data class MeloOffset(val x: Float = 0f, val y: Float = 0f)

data class MeloButtonLayout(
    val offset: MeloOffset = MeloOffset(),
    val scale: Float = 1f,
    val hidden: Boolean = false,
    val toggle: Boolean = false
)

data class MeloJoystickLayout(
    val offset: MeloOffset = MeloOffset(),
    val scale: Float = 1f,
    val hide: Boolean = true,
    val background: Boolean = false,
    val hidden: Boolean = false
)

data class MeloLayoutConfig(
    val buttons: Map<String, MeloButtonLayout> = emptyMap(),
    val joysticks: Map<String, MeloJoystickLayout> = emptyMap()
)

// Default controller size, also the QuickSettings fallback
const val MeloDefaultControllerScale = 0.8f

// JSON layout storage. Files live in <no-backup-files>/controller_layouts/ (never backed up):
// default.json for the global layout, <titleId>.json per game. The JSON shape
// matches the MeloNX .meloLayout format so layouts can be shared with it.
object MeloLayoutStore {
    private const val DIR_NAME = "controller_layouts"
    const val FILE_TYPE = "meloLayout"
    private const val TAG = "MeloLayoutStore"

    // Layout writes run on one IO thread, in order, so a later save can
    // never be overwritten by an earlier one still in flight.
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private var pendingSave: Job? = null
    private val warnedFiles = mutableSetOf<String>()

    fun dir(context: Context): File = File(context.noBackupFilesDir, DIR_NAME)

    fun file(context: Context, gameId: String?): File {
        val name = if (!gameId.isNullOrEmpty()) "$gameId.json" else "default.json"
        return File(dir(context), name)
    }

    fun exportFileName(gameId: String?): String {
        val base = if (!gameId.isNullOrEmpty()) gameId else "default"
        return "$base.$FILE_TYPE"
    }

    fun load(context: Context, gameId: String?): MeloLayoutConfig {
        val f = file(context, gameId)
        val data = runCatching { f.readText() }.getOrNull()
        val config = data?.let { parseConfig(it) }
        if (config != null) return config
        if (data != null) {
            // The file exists but does not parse: fall back, but say so
            // once instead of silently discarding the custom layout.
            Log.w(TAG, "Layout file ${f.name} could not be read; using default layout")
            if (warnedFiles.add(f.absolutePath)) {
                Toast.makeText(context, context.getString(R.string.melo_import_failed), Toast.LENGTH_LONG).show()
            }
        }
        if (gameId != null) return load(context, null)
        return MeloLayoutConfig()
    }

    fun save(context: Context, layout: MeloLayoutConfig, gameId: String?) {
        val d = dir(context)
        if (!d.exists()) d.mkdirs()
        val target = file(context, gameId)
        pendingSave?.cancel()
        pendingSave = ioScope.launch {
            runCatching { target.writeText(toJson(layout)) }
        }
    }

    fun reset(context: Context, gameId: String?) {
        pendingSave?.cancel()
        runCatching { file(context, gameId).delete() }
    }

    fun resetAll(context: Context) {
        pendingSave?.cancel()
        runCatching { dir(context).deleteRecursively() }
    }

    fun hasCustomLayout(context: Context, gameId: String): Boolean =
        file(context, gameId).exists()

    fun copyLayout(context: Context, fromGameId: String?, toGameId: String?) {
        save(context, load(context, fromGameId), toGameId)
    }

    fun allGameLayouts(context: Context): List<String> {
        val d = dir(context)
        if (!d.exists()) return emptyList()
        return d.listFiles()
            ?.mapNotNull { it.name.takeIf { n -> n.endsWith(".json") && n != "default.json" }?.removeSuffix(".json") }
            .orEmpty()
            .sorted()
    }

    // A stored offset outside a sane range can only come from a corrupt
    // file; clamp it instead of letting a bad file push a button
    // off-screen where its per-button Reset is unreachable.
    private fun clampOffset(v: Float): Float =
        if (v.isFinite()) v.coerceIn(-2000f, 2000f) else 0f

    fun parseConfig(json: String): MeloLayoutConfig? {
        return runCatching {
            val root = JSONObject(json)
            val buttons = mutableMapOf<String, MeloButtonLayout>()
            val bObj = root.optJSONObject("buttons")
            if (bObj != null) {
                val keys = bObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val o = bObj.optJSONObject(key) ?: continue
                    val off = o.optJSONObject("offset")
                    buttons[key] = MeloButtonLayout(
                        offset = MeloOffset(
                            x = clampOffset(off?.optDouble("width", 0.0)?.toFloat() ?: 0f),
                            y = clampOffset(off?.optDouble("height", 0.0)?.toFloat() ?: 0f)
                        ),
                        // A stored scale outside the editor range can only
                        // come from a corrupt file; ignore it (full size)
                        // instead of letting a bad file shrink a button.
                        scale = o.optDouble("scale", 1.0).toFloat().let { if (it in 0.5f..2.0f) it else 1f },
                        hidden = o.optBoolean("hidden", false),
                        toggle = o.optBoolean("toggle", false)
                    )
                }
            }
            val joysticks = mutableMapOf<String, MeloJoystickLayout>()
            val jObj = root.optJSONObject("joysticks")
            if (jObj != null) {
                val keys = jObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val o = jObj.optJSONObject(key) ?: continue
                    val off = o.optJSONObject("offset")
                    joysticks[key] = MeloJoystickLayout(
                        offset = MeloOffset(
                            x = clampOffset(off?.optDouble("width", 0.0)?.toFloat() ?: 0f),
                            y = clampOffset(off?.optDouble("height", 0.0)?.toFloat() ?: 0f)
                        ),
                        scale = o.optDouble("scale", 1.0).toFloat().let { if (it in 0.5f..2.0f) it else 1f },
                        hide = o.optBoolean("hide", true),
                        background = o.optBoolean("background", false),
                        hidden = o.optBoolean("hidden", false)
                    )
                }
            }
            MeloLayoutConfig(buttons = buttons, joysticks = joysticks)
        }.getOrNull()
    }

    fun toJson(layout: MeloLayoutConfig): String {
        val root = JSONObject()
        val buttons = JSONObject()
        for ((id, b) in layout.buttons) {
            val o = JSONObject()
            o.put("offset", JSONObject().put("width", b.offset.x.toDouble()).put("height", b.offset.y.toDouble()))
            o.put("scale", b.scale.toDouble())
            o.put("hidden", b.hidden)
            o.put("toggle", b.toggle)
            buttons.put(id, o)
        }
        root.put("buttons", buttons)
        val joysticks = JSONObject()
        for ((id, j) in layout.joysticks) {
            val o = JSONObject()
            o.put("offset", JSONObject().put("width", j.offset.x.toDouble()).put("height", j.offset.y.toDouble()))
            o.put("scale", j.scale.toDouble())
            o.put("hide", j.hide)
            o.put("background", j.background)
            o.put("hidden", j.hidden)
            joysticks.put(id, o)
        }
        root.put("joysticks", joysticks)
        return root.toString(2)
    }
}
