package org.kenjinx.android.viewmodels

import android.content.Context
import org.json.JSONObject
import java.io.File
import org.kenjinx.android.RegionCode
import org.kenjinx.android.SystemLanguage

// Per-game settings overrides. One JSON file per titleId; every field is
// nullable, null means "use the global setting". Covers every game-relevant
// setting from the general settings screen: the emulation settings applied
// when a game starts, the controller / overlay / display settings read while
// a game runs, the log levels, and the system language and region.
data class PerGameSettings(
    // Emulation (applied at game start)
    var resScale: Float? = null,
    var maxAnisotropy: Float? = null,
    var memoryManagerMode: MemoryManagerMode? = null,
    var useNce: Boolean? = null,
    var enablePptc: Boolean? = null,
    var enableLowPowerPptc: Boolean? = null,
    var enableJitCacheEviction: Boolean? = null,
    var memoryConfiguration: MemoryConfiguration? = null,
    var enableDocked: Boolean? = null,
    var vSyncMode: VSyncMode? = null,
    var enableMacroHLE: Boolean? = null,
    var enableShaderCache: Boolean? = null,
    var enableTextureRecompression: Boolean? = null,
    var disableThreadedRendering: Boolean? = null,
    var stretchToFullscreen: Boolean? = null,
    var enableFsIntegrityChecks: Boolean? = null,
    var fsGlobalAccessLogMode: Int? = null,
    var ignoreMissingServices: Boolean? = null,
    var enablePerformanceMode: Boolean? = null,
    var systemLanguage: SystemLanguage? = null,
    var regionCode: RegionCode? = null,
    // Input and controller (read while a game runs)
    var virtualControllerPreset: QuickSettings.VirtualControllerPreset? = null,
    var useVirtualController: Boolean? = null,
    var useSwitchLayout: Boolean? = null,
    var controllerScale: Float? = null,
    var controllerStickSensitivity: Float? = null,
    var enableMotion: Boolean? = null,
    var meloControllerScale: Float? = null,
    var meloControllerOpacity: Float? = null,
    var meloStickButtons: Boolean? = null,
    var meloButtonSlide: Boolean? = null,
    var meloJoystickDpad: Boolean? = null,
    var meloHaptics: Boolean? = null,
    // Interface (read while a game runs)
    var orientationPreference: QuickSettings.OrientationPreference? = null,
    var overlayMenuPosition: QuickSettings.OverlayMenuPosition? = null,
    var overlayMenuOpacity: Float? = null,
    // Logging
    var enableStubLogs: Boolean? = null,
    var enableInfoLogs: Boolean? = null,
    var enableWarningLogs: Boolean? = null,
    var enableErrorLogs: Boolean? = null,
    var enableGuestLogs: Boolean? = null,
    var enableTraceLogs: Boolean? = null,
    var enableFsAccessLogs: Boolean? = null,
    var enableDebugLogs: Boolean? = null,
    var enableGraphicsLogs: Boolean? = null
) {
    val hasAny: Boolean
        get() = resScale != null || maxAnisotropy != null || memoryManagerMode != null ||
            useNce != null || enablePptc != null || enableLowPowerPptc != null ||
            enableJitCacheEviction != null || memoryConfiguration != null ||
            enableDocked != null || vSyncMode != null || enableMacroHLE != null ||
            enableShaderCache != null || enableTextureRecompression != null ||
            disableThreadedRendering != null || stretchToFullscreen != null ||
            enableFsIntegrityChecks != null || fsGlobalAccessLogMode != null ||
            ignoreMissingServices != null || enablePerformanceMode != null ||
            systemLanguage != null || regionCode != null ||
            virtualControllerPreset != null || useVirtualController != null ||
            useSwitchLayout != null || controllerScale != null ||
            controllerStickSensitivity != null || enableMotion != null ||
            meloControllerScale != null || meloControllerOpacity != null ||
            meloStickButtons != null || meloButtonSlide != null ||
            meloJoystickDpad != null || meloHaptics != null ||
            orientationPreference != null || overlayMenuPosition != null ||
            overlayMenuOpacity != null || enableStubLogs != null ||
            enableInfoLogs != null || enableWarningLogs != null ||
            enableErrorLogs != null || enableGuestLogs != null ||
            enableTraceLogs != null || enableFsAccessLogs != null ||
            enableDebugLogs != null || enableGraphicsLogs != null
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
        if (titleId.isNullOrEmpty()) return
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
        overrides.resScale?.let { settings.resScale = it }
        overrides.maxAnisotropy?.let { settings.maxAnisotropy = it }
        overrides.memoryManagerMode?.let { settings.memoryManagerMode = it }
        overrides.useNce?.let { settings.useNce = it }
        overrides.enablePptc?.let { settings.enablePptc = it }
        overrides.enableLowPowerPptc?.let { settings.enableLowPowerPptc = it }
        overrides.enableJitCacheEviction?.let { settings.enableJitCacheEviction = it }
        overrides.memoryConfiguration?.let { settings.memoryConfiguration = it }
        overrides.enableDocked?.let { settings.enableDocked = it }
        overrides.vSyncMode?.let { settings.vSyncMode = it }
        overrides.enableMacroHLE?.let { settings.enableMacroHLE = it }
        overrides.enableShaderCache?.let { settings.enableShaderCache = it }
        overrides.enableTextureRecompression?.let { settings.enableTextureRecompression = it }
        overrides.disableThreadedRendering?.let { settings.disableThreadedRendering = it }
        overrides.stretchToFullscreen?.let { settings.stretchToFullscreen = it }
        overrides.enableFsIntegrityChecks?.let { settings.enableFsIntegrityChecks = it }
        overrides.fsGlobalAccessLogMode?.let { settings.fsGlobalAccessLogMode = it }
        overrides.ignoreMissingServices?.let { settings.ignoreMissingServices = it }
        overrides.enablePerformanceMode?.let { settings.enablePerformanceMode = it }
        overrides.virtualControllerPreset?.let { settings.virtualControllerPreset = it }
        overrides.useVirtualController?.let { settings.useVirtualController = it }
        overrides.useSwitchLayout?.let { settings.useSwitchLayout = it }
        overrides.controllerScale?.let { settings.controllerScale = it }
        overrides.controllerStickSensitivity?.let { settings.controllerStickSensitivity = it }
        overrides.enableMotion?.let { settings.enableMotion = it }
        overrides.meloControllerScale?.let { settings.meloControllerScale = it }
        overrides.meloControllerOpacity?.let { settings.meloControllerOpacity = it }
        overrides.meloStickButtons?.let { settings.meloStickButtons = it }
        overrides.meloButtonSlide?.let { settings.meloButtonSlide = it }
        overrides.meloJoystickDpad?.let { settings.meloJoystickDpad = it }
        overrides.meloHaptics?.let { settings.meloHaptics = it }
        overrides.orientationPreference?.let { settings.orientationPreference = it }
        overrides.overlayMenuPosition?.let { settings.overlayMenuPosition = it }
        overrides.overlayMenuOpacity?.let { settings.overlayMenuOpacity = it }
        overrides.enableStubLogs?.let { settings.enableStubLogs = it }
        overrides.enableInfoLogs?.let { settings.enableInfoLogs = it }
        overrides.enableWarningLogs?.let { settings.enableWarningLogs = it }
        overrides.enableErrorLogs?.let { settings.enableErrorLogs = it }
        overrides.enableGuestLogs?.let { settings.enableGuestLogs = it }
        overrides.enableTraceLogs?.let { settings.enableTraceLogs = it }
        overrides.enableFsAccessLogs?.let { settings.enableFsAccessLogs = it }
        overrides.enableDebugLogs?.let { settings.enableDebugLogs = it }
        overrides.enableGraphicsLogs?.let { settings.enableGraphicsLogs = it }
    }

    private fun parse(json: String): PerGameSettings? {
        return runCatching {
            val root = JSONObject(json)
            PerGameSettings(
                resScale = floatInRange(root, "resScale", 0.5f, 4.0f),
                maxAnisotropy = floatInRange(root, "maxAnisotropy", 0.0f, 4.0f),
                memoryManagerMode = enumByName<MemoryManagerMode>(root, "memoryManagerMode"),
                useNce = root.opt("useNce") as? Boolean,
                enablePptc = root.opt("enablePptc") as? Boolean,
                enableLowPowerPptc = root.opt("enableLowPowerPptc") as? Boolean,
                enableJitCacheEviction = root.opt("enableJitCacheEviction") as? Boolean,
                memoryConfiguration = enumByName<MemoryConfiguration>(root, "memoryConfiguration"),
                enableDocked = root.opt("enableDocked") as? Boolean,
                vSyncMode = enumByName<VSyncMode>(root, "vSyncMode"),
                enableMacroHLE = root.opt("enableMacroHLE") as? Boolean,
                enableShaderCache = root.opt("enableShaderCache") as? Boolean,
                enableTextureRecompression = root.opt("enableTextureRecompression") as? Boolean,
                disableThreadedRendering = root.opt("disableThreadedRendering") as? Boolean,
                stretchToFullscreen = root.opt("stretchToFullscreen") as? Boolean,
                enableFsIntegrityChecks = root.opt("enableFsIntegrityChecks") as? Boolean,
                fsGlobalAccessLogMode = (root.opt("fsGlobalAccessLogMode") as? Number)?.toInt()
                    ?.takeIf { it in 0..3 },
                ignoreMissingServices = root.opt("ignoreMissingServices") as? Boolean,
                enablePerformanceMode = root.opt("enablePerformanceMode") as? Boolean,
                systemLanguage = enumByName<SystemLanguage>(root, "systemLanguage"),
                regionCode = enumByName<RegionCode>(root, "regionCode"),
                virtualControllerPreset = enumByName<QuickSettings.VirtualControllerPreset>(root, "virtualControllerPreset"),
                useVirtualController = root.opt("useVirtualController") as? Boolean,
                useSwitchLayout = root.opt("useSwitchLayout") as? Boolean,
                controllerScale = floatInRange(root, "controllerScale", 0.5f, 1.5f),
                controllerStickSensitivity = floatInRange(root, "controllerStickSensitivity", 0.1f, 2.0f),
                enableMotion = root.opt("enableMotion") as? Boolean,
                meloControllerScale = floatInRange(root, "meloControllerScale", 0.1f, 3.0f),
                meloControllerOpacity = floatInRange(root, "meloControllerOpacity", 0.05f, 1.0f),
                meloStickButtons = root.opt("meloStickButtons") as? Boolean,
                meloButtonSlide = root.opt("meloButtonSlide") as? Boolean,
                meloJoystickDpad = root.opt("meloJoystickDpad") as? Boolean,
                meloHaptics = root.opt("meloHaptics") as? Boolean,
                orientationPreference = enumByName<QuickSettings.OrientationPreference>(root, "orientationPreference"),
                overlayMenuPosition = enumByName<QuickSettings.OverlayMenuPosition>(root, "overlayMenuPosition"),
                overlayMenuOpacity = floatInRange(root, "overlayMenuOpacity", 0.0f, 1.0f),
                enableStubLogs = root.opt("enableStubLogs") as? Boolean,
                enableInfoLogs = root.opt("enableInfoLogs") as? Boolean,
                enableWarningLogs = root.opt("enableWarningLogs") as? Boolean,
                enableErrorLogs = root.opt("enableErrorLogs") as? Boolean,
                enableGuestLogs = root.opt("enableGuestLogs") as? Boolean,
                enableTraceLogs = root.opt("enableTraceLogs") as? Boolean,
                enableFsAccessLogs = root.opt("enableFsAccessLogs") as? Boolean,
                enableDebugLogs = root.opt("enableDebugLogs") as? Boolean,
                enableGraphicsLogs = root.opt("enableGraphicsLogs") as? Boolean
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
        settings.resScale?.let { root.put("resScale", it.toDouble()) }
        settings.maxAnisotropy?.let { root.put("maxAnisotropy", it.toDouble()) }
        settings.memoryManagerMode?.let { root.put("memoryManagerMode", it.name) }
        settings.useNce?.let { root.put("useNce", it) }
        settings.enablePptc?.let { root.put("enablePptc", it) }
        settings.enableLowPowerPptc?.let { root.put("enableLowPowerPptc", it) }
        settings.enableJitCacheEviction?.let { root.put("enableJitCacheEviction", it) }
        settings.memoryConfiguration?.let { root.put("memoryConfiguration", it.name) }
        settings.enableDocked?.let { root.put("enableDocked", it) }
        settings.vSyncMode?.let { root.put("vSyncMode", it.name) }
        settings.enableMacroHLE?.let { root.put("enableMacroHLE", it) }
        settings.enableShaderCache?.let { root.put("enableShaderCache", it) }
        settings.enableTextureRecompression?.let { root.put("enableTextureRecompression", it) }
        settings.disableThreadedRendering?.let { root.put("disableThreadedRendering", it) }
        settings.stretchToFullscreen?.let { root.put("stretchToFullscreen", it) }
        settings.enableFsIntegrityChecks?.let { root.put("enableFsIntegrityChecks", it) }
        settings.fsGlobalAccessLogMode?.let { root.put("fsGlobalAccessLogMode", it) }
        settings.ignoreMissingServices?.let { root.put("ignoreMissingServices", it) }
        settings.enablePerformanceMode?.let { root.put("enablePerformanceMode", it) }
        settings.systemLanguage?.let { root.put("systemLanguage", it.name) }
        settings.regionCode?.let { root.put("regionCode", it.name) }
        settings.virtualControllerPreset?.let { root.put("virtualControllerPreset", it.name) }
        settings.useVirtualController?.let { root.put("useVirtualController", it) }
        settings.useSwitchLayout?.let { root.put("useSwitchLayout", it) }
        settings.controllerScale?.let { root.put("controllerScale", it.toDouble()) }
        settings.controllerStickSensitivity?.let { root.put("controllerStickSensitivity", it.toDouble()) }
        settings.enableMotion?.let { root.put("enableMotion", it) }
        settings.meloControllerScale?.let { root.put("meloControllerScale", it.toDouble()) }
        settings.meloControllerOpacity?.let { root.put("meloControllerOpacity", it.toDouble()) }
        settings.meloStickButtons?.let { root.put("meloStickButtons", it) }
        settings.meloButtonSlide?.let { root.put("meloButtonSlide", it) }
        settings.meloJoystickDpad?.let { root.put("meloJoystickDpad", it) }
        settings.meloHaptics?.let { root.put("meloHaptics", it) }
        settings.orientationPreference?.let { root.put("orientationPreference", it.name) }
        settings.overlayMenuPosition?.let { root.put("overlayMenuPosition", it.name) }
        settings.overlayMenuOpacity?.let { root.put("overlayMenuOpacity", it.toDouble()) }
        settings.enableStubLogs?.let { root.put("enableStubLogs", it) }
        settings.enableInfoLogs?.let { root.put("enableInfoLogs", it) }
        settings.enableWarningLogs?.let { root.put("enableWarningLogs", it) }
        settings.enableErrorLogs?.let { root.put("enableErrorLogs", it) }
        settings.enableGuestLogs?.let { root.put("enableGuestLogs", it) }
        settings.enableTraceLogs?.let { root.put("enableTraceLogs", it) }
        settings.enableFsAccessLogs?.let { root.put("enableFsAccessLogs", it) }
        settings.enableDebugLogs?.let { root.put("enableDebugLogs", it) }
        settings.enableGraphicsLogs?.let { root.put("enableGraphicsLogs", it) }
        return root.toString()
    }
}
