package org.kenjinx.android.viewmodels

import android.app.Activity
import android.content.SharedPreferences
import android.content.pm.ActivityInfo
import androidx.core.content.edit
import androidx.preference.PreferenceManager

class QuickSettings(val activity: Activity) {
    // --- Alignment
    enum class OrientationPreference(val value: Int) {
        Sensor(ActivityInfo.SCREEN_ORIENTATION_SENSOR),
        SensorLandscape(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),
        SensorPortrait(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);

        companion object {
            fun fromValue(v: Int): OrientationPreference =
                entries.firstOrNull { it.value == v } ?: Sensor
        }
    }

    // --- Overlay Position
    // --- Performance Overlay
    enum class PerfOverlayPosition {
        TopLeft, TopCenter, TopRight, BottomLeft, BottomCenter, BottomRight
    }

    enum class BatteryTempUnit {
        Celsius, Fahrenheit
    }

    enum class PerfOverlayLayout {
        Vertical, Horizontal
    }

    // --- Aspect Ratio
    enum class AspectRatio(val ratio: Float) {
        Ratio16x9(16f / 9f),
        Ratio4x3(4f / 3f),
        Ratio21x9(21f / 9f),
        Ratio16x10(16f / 10f),
        // Unused; the game fills the screen instead of keeping a ratio.
        Stretch(0f)
    }

    // --- Virtual Controller Preset
    enum class VirtualControllerPreset {
        Default, Layout2, Layout3, Layout4, Layout5, Layout6, Layout7
    }

    var virtualControllerPreset: VirtualControllerPreset

    var orientationPreference: OrientationPreference

    // --- Performance Overlay Settings
    var showPerfOverlay: Boolean
    var perfOverlayBackground: Boolean
    var perfOverlayPosition: PerfOverlayPosition
    var perfOverlayShowFps: Boolean
    var perfOverlayShowFrametime: Boolean
    var perfOverlayShowSystemMemory: Boolean
    var perfOverlayShowBatteryTemp: Boolean
    var perfOverlayBatteryTempUnit: BatteryTempUnit
    var perfOverlayShowBatteryInfo: Boolean
    var perfOverlayLayout: PerfOverlayLayout

    var ignoreMissingServices: Boolean
    var enablePptc: Boolean
    var enableLowPowerPptc: Boolean
    var enableJitCacheEviction: Boolean
    var enableFsIntegrityChecks: Boolean
    var fsGlobalAccessLogMode: Int
    var enableDocked: Boolean
    var vSyncMode: VSyncMode
    var useNce: Boolean
    var memoryConfiguration: MemoryConfiguration
    var useVirtualController: Boolean
    // Amiibo slots (URIs + names)
    var amiibo1Uri: String?
    var amiibo1Name: String?
    var amiibo2Uri: String?
    var amiibo2Name: String?
    var amiibo3Uri: String?
    var amiibo3Name: String?
    var amiibo4Uri: String?
    var amiibo4Name: String?
    var amiibo5Uri: String?
    var amiibo5Name: String?

    var memoryManagerMode: MemoryManagerMode
    var enableShaderCache: Boolean
    var enableTextureRecompression: Boolean
    var enableMacroHLE: Boolean
    var aspectRatio: AspectRatio
    var resScale: Float
    var maxAnisotropy: Float
    var isGrid: Boolean
    var useSwitchLayout: Boolean
    var enableMotion: Boolean
    var enablePerformanceMode: Boolean
    var controllerStickSensitivity: Float

    // --- Controller Scale (0.5f..1.5f, Default 1.0f)
    var controllerScale: Float

    // --- Default controller settings
    var meloControllerScale: Float
    var meloControllerOpacity: Float
    var meloStickButtons: Boolean
    var meloButtonSlide: Boolean
    var meloJoystickDpad: Boolean
    var meloHaptics: Boolean

    var enableStubLogs: Boolean
    var enableInfoLogs: Boolean
    var enableWarningLogs: Boolean
    var enableErrorLogs: Boolean
    var enableGuestLogs: Boolean
    var enableFsAccessLogs: Boolean
    var enableTraceLogs: Boolean
    var enableDebugLogs: Boolean
    var enableGraphicsLogs: Boolean

    // --- Threaded Rendering Toggle (persists)
    var disableThreadedRendering: Boolean

    private var sharedPref: SharedPreferences = PreferenceManager.getDefaultSharedPreferences(activity)

    init {
        // Load Amiibo slots
        amiibo1Uri = sharedPref.getString("amiibo1Uri", null)
        amiibo1Name = sharedPref.getString("amiibo1Name", null)
        amiibo2Uri = sharedPref.getString("amiibo2Uri", null)
        amiibo2Name = sharedPref.getString("amiibo2Name", null)
        amiibo3Uri = sharedPref.getString("amiibo3Uri", null)
        amiibo3Name = sharedPref.getString("amiibo3Name", null)
        amiibo4Uri = sharedPref.getString("amiibo4Uri", null)
        amiibo4Name = sharedPref.getString("amiibo4Name", null)
        amiibo5Uri = sharedPref.getString("amiibo5Uri", null)
        amiibo5Name = sharedPref.getString("amiibo5Name", null)

        // --- Load alignment (Default: Sensor)
        val oriValue = sharedPref.getInt("orientationPreference", ActivityInfo.SCREEN_ORIENTATION_SENSOR)
        orientationPreference = OrientationPreference.fromValue(oriValue)

        // --- Performance Overlay Settings laden
        showPerfOverlay = sharedPref.getBoolean("showPerfOverlay", false)
        perfOverlayBackground = sharedPref.getBoolean("perfOverlayBackground", true)
        perfOverlayPosition = PerfOverlayPosition.entries[
            sharedPref.getInt("perfOverlayPosition", PerfOverlayPosition.TopCenter.ordinal)
                .coerceIn(0, PerfOverlayPosition.entries.size - 1)
        ]
        perfOverlayShowFps = sharedPref.getBoolean("perfOverlayShowFps", true)
        perfOverlayShowFrametime = sharedPref.getBoolean("perfOverlayShowFrametime", false)
        perfOverlayShowSystemMemory = sharedPref.getBoolean("perfOverlayShowSystemMemory", false)
        perfOverlayShowBatteryTemp = sharedPref.getBoolean("perfOverlayShowBatteryTemp", true)
        perfOverlayBatteryTempUnit = BatteryTempUnit.entries[
            sharedPref.getInt("perfOverlayBatteryTempUnit", BatteryTempUnit.Celsius.ordinal)
                .coerceIn(0, BatteryTempUnit.entries.size - 1)
        ]
        perfOverlayShowBatteryInfo = sharedPref.getBoolean("perfOverlayShowBatteryInfo", false)
        perfOverlayLayout = PerfOverlayLayout.entries[
            sharedPref.getInt("perfOverlayLayout", PerfOverlayLayout.Horizontal.ordinal)
                .coerceIn(0, PerfOverlayLayout.entries.size - 1)
        ]

        memoryManagerMode = MemoryManagerMode.entries.toTypedArray()[sharedPref.getInt("memoryManagerMode", MemoryManagerMode.HostMappedUnsafe.ordinal).coerceIn(0, MemoryManagerMode.entries.size - 1)]
        useNce = sharedPref.getBoolean("useNce", false)
        memoryConfiguration = MemoryConfiguration.entries.toTypedArray()[sharedPref.getInt("memoryConfiguration", MemoryConfiguration.MemoryConfiguration4GiB.ordinal).coerceIn(0, MemoryConfiguration.entries.size - 1)]
        vSyncMode = VSyncMode.entries.toTypedArray()[sharedPref.getInt("vSyncMode", VSyncMode.Switch.ordinal).coerceIn(0, VSyncMode.entries.size - 1)]
        enableDocked = sharedPref.getBoolean("enableDocked", true)
        enablePptc = sharedPref.getBoolean("enablePptc", true)
        enableLowPowerPptc = sharedPref.getBoolean("enableLowPowerPptc", false)
        enableJitCacheEviction = sharedPref.getBoolean("enableJitCacheEviction", false)
        enableFsIntegrityChecks = sharedPref.getBoolean("enableFsIntegrityChecks", false)
        fsGlobalAccessLogMode = sharedPref.getInt("fsGlobalAccessLogMode", 0)
        ignoreMissingServices = sharedPref.getBoolean("ignoreMissingServices", false)
        enableShaderCache = sharedPref.getBoolean("enableShaderCache", true)
        enableTextureRecompression = sharedPref.getBoolean("enableTextureRecompression", false)
        enableMacroHLE = sharedPref.getBoolean("enableMacroHLE", false)
        // Aspect ratio: new "aspectRatio" int key; fall back to the old
        // "stretchToFullscreen" boolean once (true -> Stretch, false -> 16:9).
        aspectRatio = if (sharedPref.contains("aspectRatio")) {
            AspectRatio.entries[
                sharedPref.getInt("aspectRatio", AspectRatio.Ratio16x9.ordinal)
                    .coerceIn(0, AspectRatio.entries.size - 1)
            ]
        } else {
            if (sharedPref.getBoolean("stretchToFullscreen", false)) AspectRatio.Stretch
            else AspectRatio.Ratio16x9
        }
        resScale = sharedPref.getFloat("resScale", 1f)
        maxAnisotropy = sharedPref.getFloat("maxAnisotropy", 0f)
        useVirtualController = sharedPref.getBoolean("useVirtualController", true)
        virtualControllerPreset = VirtualControllerPreset.entries[
            sharedPref.getInt("virtualControllerPreset", VirtualControllerPreset.Default.ordinal)
                .coerceIn(0, VirtualControllerPreset.entries.size - 1)
        ]
        isGrid = sharedPref.getBoolean("isGrid", true)
        useSwitchLayout = sharedPref.getBoolean("useSwitchLayout", true)
        enableMotion = sharedPref.getBoolean("enableMotion", true)
        enablePerformanceMode = sharedPref.getBoolean("enablePerformanceMode", false)
        controllerStickSensitivity = sharedPref.getFloat("controllerStickSensitivity", 1.0f)

        // --- Reload: Controller Scale
        controllerScale = sharedPref.getFloat("controllerScale", 1.0f).coerceIn(0.5f, 1.5f)

        // --- Reload: Default controller settings
        meloControllerScale = sharedPref.getFloat("meloControllerScale", 0.8f).coerceIn(0.1f, 3.0f)
        meloControllerOpacity = sharedPref.getFloat("meloControllerOpacity", 1.0f).coerceIn(0.05f, 1.0f)
        meloStickButtons = sharedPref.getBoolean("meloStickButtons", false)
        meloButtonSlide = sharedPref.getBoolean("meloButtonSlide", true)
        meloJoystickDpad = sharedPref.getBoolean("meloJoystickDpad", false)
        meloHaptics = sharedPref.getBoolean("meloHaptics", true)

        enableStubLogs = sharedPref.getBoolean("enableStubLogs", false)
        enableInfoLogs = sharedPref.getBoolean("enableInfoLogs", true)
        enableWarningLogs = sharedPref.getBoolean("enableWarningLogs", true)
        enableErrorLogs = sharedPref.getBoolean("enableErrorLogs", true)
        enableGuestLogs = sharedPref.getBoolean("enableGuestLogs", true)
        enableFsAccessLogs = sharedPref.getBoolean("enableFsAccessLogs", false)
        enableTraceLogs = sharedPref.getBoolean("enableTraceLogs", false)
        enableDebugLogs = sharedPref.getBoolean("enableDebugLogs", false)
        enableGraphicsLogs = sharedPref.getBoolean("enableGraphicsLogs", false)

        // --- Reload
        disableThreadedRendering = sharedPref.getBoolean("disableThreadedRendering", false)
    }

    fun save() {
        sharedPref.edit {
            // Amiibo slots
            putString("amiibo1Uri", amiibo1Uri)
            putString("amiibo1Name", amiibo1Name)
            putString("amiibo2Uri", amiibo2Uri)
            putString("amiibo2Name", amiibo2Name)
            putString("amiibo3Uri", amiibo3Uri)
            putString("amiibo3Name", amiibo3Name)
            putString("amiibo4Uri", amiibo4Uri)
            putString("amiibo4Name", amiibo4Name)
            putString("amiibo5Uri", amiibo5Uri)
            putString("amiibo5Name", amiibo5Name)

            // --- Save orientation
            putInt("orientationPreference", orientationPreference.value)

            // --- Save overlay settings

            // --- Save performance overlay settings
            putBoolean("showPerfOverlay", showPerfOverlay)
            putBoolean("perfOverlayBackground", perfOverlayBackground)
            putInt("perfOverlayPosition", perfOverlayPosition.ordinal)
            putBoolean("perfOverlayShowFps", perfOverlayShowFps)
            putBoolean("perfOverlayShowFrametime", perfOverlayShowFrametime)
            putBoolean("perfOverlayShowSystemMemory", perfOverlayShowSystemMemory)
            putBoolean("perfOverlayShowBatteryTemp", perfOverlayShowBatteryTemp)
            putInt("perfOverlayBatteryTempUnit", perfOverlayBatteryTempUnit.ordinal)
            putBoolean("perfOverlayShowBatteryInfo", perfOverlayShowBatteryInfo)
            putInt("perfOverlayLayout", perfOverlayLayout.ordinal)

            putInt("memoryManagerMode", memoryManagerMode.ordinal)
            putBoolean("useNce", useNce)
            putInt("memoryConfiguration", memoryConfiguration.ordinal)
            putInt("vSyncMode", vSyncMode.ordinal)
            putBoolean("enableDocked", enableDocked)
            putBoolean("enablePptc", enablePptc)
            putBoolean("enableLowPowerPptc", enableLowPowerPptc)
            putBoolean("enableJitCacheEviction", enableJitCacheEviction)
            putBoolean("enableFsIntegrityChecks", enableFsIntegrityChecks)
            putInt("fsGlobalAccessLogMode", fsGlobalAccessLogMode)
            putBoolean("ignoreMissingServices", ignoreMissingServices)
            putBoolean("enableShaderCache", enableShaderCache)
            putBoolean("enableTextureRecompression", enableTextureRecompression)
            putBoolean("enableMacroHLE", enableMacroHLE)
            putInt("aspectRatio", aspectRatio.ordinal)
            remove("stretchToFullscreen")
            putFloat("resScale", resScale)
            putFloat("maxAnisotropy", maxAnisotropy)
            putBoolean("useVirtualController", useVirtualController)
            putBoolean("isGrid", isGrid)
            putBoolean("useSwitchLayout", useSwitchLayout)
            putBoolean("enableMotion", enableMotion)
            putBoolean("enablePerformanceMode", enablePerformanceMode)
            putFloat("controllerStickSensitivity", controllerStickSensitivity)

            // --- Save Controller Scale
            putFloat("controllerScale", controllerScale.coerceIn(0.5f, 1.5f))

            // --- Save Default controller settings
            putFloat("meloControllerScale", meloControllerScale.coerceIn(0.1f, 3.0f))
            putFloat("meloControllerOpacity", meloControllerOpacity.coerceIn(0.05f, 1.0f))
            putBoolean("meloStickButtons", meloStickButtons)
            putBoolean("meloButtonSlide", meloButtonSlide)
            putBoolean("meloJoystickDpad", meloJoystickDpad)
            putBoolean("meloHaptics", meloHaptics)

            putBoolean("enableStubLogs", enableStubLogs)
            putBoolean("enableInfoLogs", enableInfoLogs)
            putBoolean("enableWarningLogs", enableWarningLogs)
            putBoolean("enableErrorLogs", enableErrorLogs)
            putBoolean("enableGuestLogs", enableGuestLogs)
            putBoolean("enableFsAccessLogs", enableFsAccessLogs)
            putBoolean("enableTraceLogs", enableTraceLogs)
            putBoolean("enableDebugLogs", enableDebugLogs)
            putBoolean("enableGraphicsLogs", enableGraphicsLogs)
            putInt("virtualControllerPreset", virtualControllerPreset.ordinal)

            // --- Save
            putBoolean("disableThreadedRendering", disableThreadedRendering)
        }
    }

    fun overrideSettings(forceNceAndPptc: Boolean?)
    {
        if (forceNceAndPptc == null) return
        if(forceNceAndPptc == true)
        {
            enablePptc = true
            useNce = true
        }
        else
        {
            enablePptc = false
            useNce = false
        }
    }

    companion object {
        // Settings for gameplay: the globals with the running game's
        // overrides applied. Read-only; never save an instance built this
        // way, it would write the game's overrides into the globals.
        fun forGameplay(activity: Activity): QuickSettings {
            val settings = QuickSettings(activity)
            PerGameSettingsStore.applyActiveTo(settings)
            return settings
        }
    }
}
