package org.kenjinx.android.viewmodels

import android.content.Context
import org.json.JSONObject
import java.io.File

// Per-game settings overrides. One JSON file per titleId; every field is
// nullable, null means "use the global setting".
data class PerGameSettings(
    var resScale: Float? = null,
    var memoryManagerMode: MemoryManagerMode? = null,
    var useNce: Boolean? = null,
    var memoryConfiguration: MemoryConfiguration? = null,
    var enableJitCacheEviction: Boolean? = null,
    var enableDocked: Boolean? = null,
    var vSyncMode: VSyncMode? = null
) {
    val hasAny: Boolean
        get() = resScale != null || memoryManagerMode != null || useNce != null ||
            memoryConfiguration != null || enableJitCacheEviction != null ||
            enableDocked != null || vSyncMode != null
}

// JSON settings storage. Files live in <no-backup-files>/per_game_settings/
// (never backed up), one <titleId>.json per game.
object PerGameSettingsStore {
    private const val DIR_NAME = "per_game_settings"

    fun dir(context: Context): File = File(context.noBackupFilesDir, DIR_NAME)

    fun file(context: Context, titleId: String): File =
        File(dir(context), "$titleId.json")

    fun load(context: Context, titleId: String?): PerGameSettings {
        if (titleId.isNullOrEmpty()) return PerGameSettings()
        val data = runCatching { file(context, titleId).readText() }.getOrNull()
            ?: return PerGameSettings()
        return parse(data) ?: PerGameSettings()
    }

    fun save(context: Context, titleId: String, settings: PerGameSettings) {
        if (titleId.isEmpty()) return
        if (!settings.hasAny) {
            reset(context, titleId)
            return
        }
        val d = dir(context)
        if (!d.exists()) d.mkdirs()
        runCatching { file(context, titleId).writeText(toJson(settings)) }
    }

    fun reset(context: Context, titleId: String) {
        if (titleId.isEmpty()) return
        runCatching { file(context, titleId).delete() }
    }

    fun hasCustom(context: Context, titleId: String): Boolean =
        titleId.isNotEmpty() && file(context, titleId).exists()

    // Apply the overrides for a game onto the in-memory settings used to
    // start the emulator. Only non-null fields are assigned; the global
    // SharedPreferences are never touched.
    fun applyTo(settings: QuickSettings, context: Context, titleId: String?) {
        if (titleId.isNullOrEmpty()) return
        val overrides = load(context, titleId)
        overrides.resScale?.let { settings.resScale = it }
        overrides.memoryManagerMode?.let { settings.memoryManagerMode = it }
        overrides.useNce?.let { settings.useNce = it }
        overrides.memoryConfiguration?.let { settings.memoryConfiguration = it }
        overrides.enableJitCacheEviction?.let { settings.enableJitCacheEviction = it }
        overrides.enableDocked?.let { settings.enableDocked = it }
        overrides.vSyncMode?.let { settings.vSyncMode = it }
    }

    private fun parse(json: String): PerGameSettings? {
        return runCatching {
            val root = JSONObject(json)
            PerGameSettings(
                resScale = (root.opt("resScale") as? Number)?.toFloat()
                    ?.takeIf { it.isFinite() && it in 0.5f..4.0f },
                memoryManagerMode = (root.opt("memoryManagerMode") as? String)
                    ?.let { runCatching { MemoryManagerMode.valueOf(it) }.getOrNull() },
                useNce = root.opt("useNce") as? Boolean,
                memoryConfiguration = (root.opt("memoryConfiguration") as? String)
                    ?.let { runCatching { MemoryConfiguration.valueOf(it) }.getOrNull() },
                enableJitCacheEviction = root.opt("enableJitCacheEviction") as? Boolean,
                enableDocked = root.opt("enableDocked") as? Boolean,
                vSyncMode = (root.opt("vSyncMode") as? String)
                    ?.let { runCatching { VSyncMode.valueOf(it) }.getOrNull() }
            )
        }.getOrNull()
    }

    private fun toJson(settings: PerGameSettings): String {
        val root = JSONObject()
        settings.resScale?.let { root.put("resScale", it.toDouble()) }
        settings.memoryManagerMode?.let { root.put("memoryManagerMode", it.name) }
        settings.useNce?.let { root.put("useNce", it) }
        settings.memoryConfiguration?.let { root.put("memoryConfiguration", it.name) }
        settings.enableJitCacheEviction?.let { root.put("enableJitCacheEviction", it) }
        settings.enableDocked?.let { root.put("enableDocked", it) }
        settings.vSyncMode?.let { root.put("vSyncMode", it.name) }
        return root.toString()
    }
}
