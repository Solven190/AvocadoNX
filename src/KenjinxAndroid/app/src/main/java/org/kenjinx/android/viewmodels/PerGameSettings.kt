package org.kenjinx.android.viewmodels

import android.content.Context
import org.json.JSONObject
import java.io.File
import org.kenjinx.android.RegionCode
import org.kenjinx.android.SystemLanguage

// Per-game settings overrides. One JSON file per titleId; every field is
// nullable, null means "use the global setting". Covers the important
// emulation settings only (the System, Graphics and CPU tabs): the settings
// applied when a game starts. Input, interface and logging stay global.
data class PerGameSettings(
    // System
    var systemLanguage: SystemLanguage? = null,
    var regionCode: RegionCode? = null,
    var vSyncMode: VSyncMode? = null,
    var memoryConfiguration: MemoryConfiguration? = null,
    var enableFsIntegrityChecks: Boolean? = null,
    var ignoreMissingServices: Boolean? = null,
    var enablePerformanceMode: Boolean? = null,
    // Graphics
    var resScale: Float? = null,
    var maxAnisotropy: Float? = null,
    var disableThreadedRendering: Boolean? = null,
    var aspectRatio: QuickSettings.AspectRatio? = null,
    var enableShaderCache: Boolean? = null,
    var enableTextureRecompression: Boolean? = null,
    var enableMacroHLE: Boolean? = null,
    // CPU
    var useNce: Boolean? = null,
    var enablePptc: Boolean? = null,
    var enableLowPowerPptc: Boolean? = null,
    var enableJitCacheEviction: Boolean? = null,
    var memoryManagerMode: MemoryManagerMode? = null
) {
    val hasAny: Boolean
        get() = systemLanguage != null || regionCode != null || vSyncMode != null ||
            memoryConfiguration != null || enableFsIntegrityChecks != null ||
            ignoreMissingServices != null || enablePerformanceMode != null ||
            resScale != null || maxAnisotropy != null ||
            disableThreadedRendering != null || aspectRatio != null ||
            enableShaderCache != null || enableTextureRecompression != null ||
            enableMacroHLE != null || useNce != null || enablePptc != null ||
            enableLowPowerPptc != null || enableJitCacheEviction != null ||
            memoryManagerMode != null
}

// JSON settings storage. Files live in <no-backup-files>/per_game_settings/
// (never backed up), one <titleId>.json per game.
object PerGameSettingsStore {
    private const val DIR_NAME = "per_game_settings"

    // Overrides of the game currently running, kept in memory so gameplay
    // code reads them without disk I/O. Set when a game starts, cleared
    // when it stops. Null when no game runs or the game has no overrides.
    @Volatile var active: PerGameSettings? = null
    @Volatile var activeTitleId: String? = null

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

    // Load a game's overrides and make them the active ones for the run.
    // Returns the loaded overrides (empty when the game has none).
    fun activate(context: Context, titleId: String?): PerGameSettings {
        val loaded = load(context, titleId)
        active = loaded
        activeTitleId = titleId
        return loaded
    }

    fun deactivate() {
        active = null
        activeTitleId = null
    }

    // Apply the overrides for a game onto the in-memory settings used to
    // start the emulator, and make them the active ones for the run. Only
    // non-null fields are assigned; the global SharedPreferences are never
    // touched.
    fun applyTo(settings: QuickSettings, context: Context, titleId: String?) {
        if (titleId.isNullOrEmpty()) {
            deactivate()
            return
        }
        val overrides = activate(context, titleId)
        applyFields(settings, overrides)
    }

    // Apply the active game's overrides (in memory, no disk I/O) onto a
    // settings instance. Used by gameplay code that reads settings while
    // a game runs.
    fun applyActiveTo(settings: QuickSettings) {
        val overrides = active ?: return
        applyFields(settings, overrides)
    }

    // Assign every non-null override onto a settings instance. Language and
    // region are not QuickSettings fields; the game start reads them from
    // the active overrides separately.
    fun applyFields(settings: QuickSettings, overrides: PerGameSettings) {
        overrides.vSyncMode?.let { settings.vSyncMode = it }
        overrides.memoryConfiguration?.let { settings.memoryConfiguration = it }
        overrides.enableFsIntegrityChecks?.let { settings.enableFsIntegrityChecks = it }
        overrides.ignoreMissingServices?.let { settings.ignoreMissingServices = it }
        overrides.enablePerformanceMode?.let { settings.enablePerformanceMode = it }
        overrides.resScale?.let { settings.resScale = it }
        overrides.maxAnisotropy?.let { settings.maxAnisotropy = it }
        overrides.disableThreadedRendering?.let { settings.disableThreadedRendering = it }
        overrides.aspectRatio?.let { settings.aspectRatio = it }
        overrides.enableShaderCache?.let { settings.enableShaderCache = it }
        overrides.enableTextureRecompression?.let { settings.enableTextureRecompression = it }
        overrides.enableMacroHLE?.let { settings.enableMacroHLE = it }
        overrides.useNce?.let { settings.useNce = it }
        overrides.enablePptc?.let { settings.enablePptc = it }
        overrides.enableLowPowerPptc?.let { settings.enableLowPowerPptc = it }
        overrides.enableJitCacheEviction?.let { settings.enableJitCacheEviction = it }
        overrides.memoryManagerMode?.let { settings.memoryManagerMode = it }
    }

    private fun parse(json: String): PerGameSettings? {
        return runCatching {
            val root = JSONObject(json)
            PerGameSettings(
                systemLanguage = enumByName<SystemLanguage>(root, "systemLanguage"),
                regionCode = enumByName<RegionCode>(root, "regionCode"),
                vSyncMode = enumByName<VSyncMode>(root, "vSyncMode"),
                memoryConfiguration = enumByName<MemoryConfiguration>(root, "memoryConfiguration"),
                enableFsIntegrityChecks = root.opt("enableFsIntegrityChecks") as? Boolean,
                ignoreMissingServices = root.opt("ignoreMissingServices") as? Boolean,
                enablePerformanceMode = root.opt("enablePerformanceMode") as? Boolean,
                resScale = floatInRange(root, "resScale", 0.5f, 4.0f),
                maxAnisotropy = floatInRange(root, "maxAnisotropy", 0.0f, 4.0f),
                disableThreadedRendering = root.opt("disableThreadedRendering") as? Boolean,
                // Aspect ratio: new "aspectRatio" name; fall back to the old
                // "stretchToFullscreen" boolean once (true -> Stretch, false -> 16:9).
                aspectRatio = enumByName<QuickSettings.AspectRatio>(root, "aspectRatio")
                    ?: (root.opt("stretchToFullscreen") as? Boolean)?.let {
                        if (it) QuickSettings.AspectRatio.Stretch
                        else QuickSettings.AspectRatio.Ratio16x9
                    },
                enableShaderCache = root.opt("enableShaderCache") as? Boolean,
                enableTextureRecompression = root.opt("enableTextureRecompression") as? Boolean,
                enableMacroHLE = root.opt("enableMacroHLE") as? Boolean,
                useNce = root.opt("useNce") as? Boolean,
                enablePptc = root.opt("enablePptc") as? Boolean,
                enableLowPowerPptc = root.opt("enableLowPowerPptc") as? Boolean,
                enableJitCacheEviction = root.opt("enableJitCacheEviction") as? Boolean,
                memoryManagerMode = enumByName<MemoryManagerMode>(root, "memoryManagerMode")
            )
        }.getOrNull()
    }

    private fun floatInRange(root: JSONObject, key: String, min: Float, max: Float): Float? {
        return (root.opt(key) as? Number)?.toFloat()
            ?.takeIf { it.isFinite() && it in min..max }
    }

    private inline fun <reified T : Enum<T>> enumByName(root: JSONObject, key: String): T? {
        return (root.opt(key) as? String)
            ?.let { runCatching { enumValueOf<T>(it) }.getOrNull() }
    }

    private fun toJson(settings: PerGameSettings): String {
        val root = JSONObject()
        settings.systemLanguage?.let { root.put("systemLanguage", it.name) }
        settings.regionCode?.let { root.put("regionCode", it.name) }
        settings.vSyncMode?.let { root.put("vSyncMode", it.name) }
        settings.memoryConfiguration?.let { root.put("memoryConfiguration", it.name) }
        settings.enableFsIntegrityChecks?.let { root.put("enableFsIntegrityChecks", it) }
        settings.ignoreMissingServices?.let { root.put("ignoreMissingServices", it) }
        settings.enablePerformanceMode?.let { root.put("enablePerformanceMode", it) }
        settings.resScale?.let { root.put("resScale", it.toDouble()) }
        settings.maxAnisotropy?.let { root.put("maxAnisotropy", it.toDouble()) }
        settings.disableThreadedRendering?.let { root.put("disableThreadedRendering", it) }
        settings.aspectRatio?.let { root.put("aspectRatio", it.name) }
        settings.enableShaderCache?.let { root.put("enableShaderCache", it) }
        settings.enableTextureRecompression?.let { root.put("enableTextureRecompression", it) }
        settings.enableMacroHLE?.let { root.put("enableMacroHLE", it) }
        settings.useNce?.let { root.put("useNce", it) }
        settings.enablePptc?.let { root.put("enablePptc", it) }
        settings.enableLowPowerPptc?.let { root.put("enableLowPowerPptc", it) }
        settings.enableJitCacheEviction?.let { root.put("enableJitCacheEviction", it) }
        settings.memoryManagerMode?.let { root.put("memoryManagerMode", it.name) }
        return root.toString()
    }
}
