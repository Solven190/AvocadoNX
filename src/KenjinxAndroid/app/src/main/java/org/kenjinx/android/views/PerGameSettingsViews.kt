package org.kenjinx.android.views

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ColorLens
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VideogameAsset
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.preference.PreferenceManager
import org.kenjinx.android.R
import org.kenjinx.android.RegionCode
import org.kenjinx.android.SystemLanguage
import org.kenjinx.android.viewmodels.MemoryConfiguration
import org.kenjinx.android.viewmodels.MemoryManagerMode
import org.kenjinx.android.viewmodels.PerGameSettings
import org.kenjinx.android.viewmodels.PerGameSettingsStore
import org.kenjinx.android.viewmodels.QuickSettings
import org.kenjinx.android.viewmodels.VSyncMode

// Per-game settings screen, laid out exactly like the general settings
// screen: the same category tabs across the top, the same sections and the
// same rows inside each tab. Every setting is either an explicit value or
// null (use the global setting); the global value is shown next to it.
@Composable
fun PerGameSettingsDialog(
    titleId: String,
    gameTitle: String?,
    activity: Activity,
    onDismiss: () -> Unit
) {
    val global = remember { QuickSettings(activity) }
    val globalLanguage = remember { globalSystemLanguage(activity) }
    val globalRegion = remember { globalRegionCode(activity) }
    val initial = remember { PerGameSettingsStore.load(activity, titleId) }

    // System tab
    var systemLanguage by remember { mutableStateOf(initial.systemLanguage) }
    var regionCode by remember { mutableStateOf(initial.regionCode) }
    var vSyncMode by remember { mutableStateOf(initial.vSyncMode) }
    var memoryConfiguration by remember { mutableStateOf(initial.memoryConfiguration) }
    var enableFsIntegrityChecks by remember { mutableStateOf(initial.enableFsIntegrityChecks) }
    var ignoreMissingServices by remember { mutableStateOf(initial.ignoreMissingServices) }
    var enablePerformanceMode by remember { mutableStateOf(initial.enablePerformanceMode) }
    // Graphics tab
    var resScale by remember { mutableStateOf(initial.resScale) }
    var maxAnisotropy by remember { mutableStateOf(initial.maxAnisotropy) }
    var disableThreadedRendering by remember { mutableStateOf(initial.disableThreadedRendering) }
    var stretchToFullscreen by remember { mutableStateOf(initial.stretchToFullscreen) }
    var enableShaderCache by remember { mutableStateOf(initial.enableShaderCache) }
    var enableTextureRecompression by remember { mutableStateOf(initial.enableTextureRecompression) }
    var enableMacroHLE by remember { mutableStateOf(initial.enableMacroHLE) }
    // CPU tab
    var useNce by remember { mutableStateOf(initial.useNce) }
    var enablePptc by remember { mutableStateOf(initial.enablePptc) }
    var enableLowPowerPptc by remember { mutableStateOf(initial.enableLowPowerPptc) }
    var enableJitCacheEviction by remember { mutableStateOf(initial.enableJitCacheEviction) }
    var memoryManagerMode by remember { mutableStateOf(initial.memoryManagerMode) }
    // Input tab
    var useVirtualController by remember { mutableStateOf(initial.useVirtualController) }
    var useSwitchLayout by remember { mutableStateOf(initial.useSwitchLayout) }
    var virtualControllerPreset by remember { mutableStateOf(initial.virtualControllerPreset) }
    var meloControllerScale by remember { mutableStateOf(initial.meloControllerScale) }
    var meloControllerOpacity by remember { mutableStateOf(initial.meloControllerOpacity) }
    var meloStickButtons by remember { mutableStateOf(initial.meloStickButtons) }
    var meloButtonSlide by remember { mutableStateOf(initial.meloButtonSlide) }
    var meloJoystickDpad by remember { mutableStateOf(initial.meloJoystickDpad) }
    var meloHaptics by remember { mutableStateOf(initial.meloHaptics) }
    var controllerScale by remember { mutableStateOf(initial.controllerScale) }
    var controllerStickSensitivity by remember { mutableStateOf(initial.controllerStickSensitivity) }
    var enableDocked by remember { mutableStateOf(initial.enableDocked) }
    var enableMotion by remember { mutableStateOf(initial.enableMotion) }
    // Interface tab
    var orientationPreference by remember { mutableStateOf(initial.orientationPreference) }
    var overlayMenuPosition by remember { mutableStateOf(initial.overlayMenuPosition) }
    var overlayMenuOpacity by remember { mutableStateOf(initial.overlayMenuOpacity) }
    // Logging tab
    var enableStubLogs by remember { mutableStateOf(initial.enableStubLogs) }
    var enableInfoLogs by remember { mutableStateOf(initial.enableInfoLogs) }
    var enableWarningLogs by remember { mutableStateOf(initial.enableWarningLogs) }
    var enableErrorLogs by remember { mutableStateOf(initial.enableErrorLogs) }
    var enableGuestLogs by remember { mutableStateOf(initial.enableGuestLogs) }
    var enableTraceLogs by remember { mutableStateOf(initial.enableTraceLogs) }
    var enableFsAccessLogs by remember { mutableStateOf(initial.enableFsAccessLogs) }
    var enableDebugLogs by remember { mutableStateOf(initial.enableDebugLogs) }
    var enableGraphicsLogs by remember { mutableStateOf(initial.enableGraphicsLogs) }
    var fsGlobalAccessLogMode by remember { mutableStateOf(initial.fsGlobalAccessLogMode) }

    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val useGlobal = stringResource(R.string.per_game_use_global)

    // Same tabs as the general settings screen, in the same order, minus
    // System Files (firmware, keys and folders are device actions, not
    // per-game settings).
    val categories = listOf(
        Triple(stringResource(R.string.settings_tab_system), Icons.Outlined.Settings, 0),
        Triple(stringResource(R.string.section_graphics), Icons.Outlined.ColorLens, 1),
        Triple("CPU", Icons.Outlined.Speed, 2),
        Triple(stringResource(R.string.settings_tab_input), Icons.Outlined.VideogameAsset, 3),
        Triple(stringResource(R.string.settings_tab_interface), Icons.Outlined.Dashboard, 4),
        Triple(stringResource(R.string.settings_tab_logging), Icons.Outlined.FileOpen, 5)
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        PerGameSettingsStore.reset(activity, titleId)
                        onDismiss()
                    }) { Text(stringResource(R.string.per_game_reset)) }

                    Row {
                        TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) }
                        TextButton(onClick = {
                            PerGameSettingsStore.save(
                                activity,
                                titleId,
                                PerGameSettings(
                                    resScale = resScale,
                                    maxAnisotropy = maxAnisotropy,
                                    memoryManagerMode = memoryManagerMode,
                                    useNce = useNce,
                                    enablePptc = enablePptc,
                                    enableLowPowerPptc = enableLowPowerPptc,
                                    enableJitCacheEviction = enableJitCacheEviction,
                                    memoryConfiguration = memoryConfiguration,
                                    enableDocked = enableDocked,
                                    vSyncMode = vSyncMode,
                                    enableMacroHLE = enableMacroHLE,
                                    enableShaderCache = enableShaderCache,
                                    enableTextureRecompression = enableTextureRecompression,
                                    disableThreadedRendering = disableThreadedRendering,
                                    stretchToFullscreen = stretchToFullscreen,
                                    enableFsIntegrityChecks = enableFsIntegrityChecks,
                                    fsGlobalAccessLogMode = fsGlobalAccessLogMode,
                                    ignoreMissingServices = ignoreMissingServices,
                                    enablePerformanceMode = enablePerformanceMode,
                                    systemLanguage = systemLanguage,
                                    regionCode = regionCode,
                                    virtualControllerPreset = virtualControllerPreset,
                                    useVirtualController = useVirtualController,
                                    useSwitchLayout = useSwitchLayout,
                                    controllerScale = controllerScale,
                                    controllerStickSensitivity = controllerStickSensitivity,
                                    enableMotion = enableMotion,
                                    meloControllerScale = meloControllerScale,
                                    meloControllerOpacity = meloControllerOpacity,
                                    meloStickButtons = meloStickButtons,
                                    meloButtonSlide = meloButtonSlide,
                                    meloJoystickDpad = meloJoystickDpad,
                                    meloHaptics = meloHaptics,
                                    orientationPreference = orientationPreference,
                                    overlayMenuPosition = overlayMenuPosition,
                                    overlayMenuOpacity = overlayMenuOpacity,
                                    enableStubLogs = enableStubLogs,
                                    enableInfoLogs = enableInfoLogs,
                                    enableWarningLogs = enableWarningLogs,
                                    enableErrorLogs = enableErrorLogs,
                                    enableGuestLogs = enableGuestLogs,
                                    enableTraceLogs = enableTraceLogs,
                                    enableFsAccessLogs = enableFsAccessLogs,
                                    enableDebugLogs = enableDebugLogs,
                                    enableGraphicsLogs = enableGraphicsLogs
                                )
                            )
                            onDismiss()
                        }) { Text(stringResource(R.string.common_save)) }
                    }
                }

                Text(
                    stringResource(R.string.menu_per_game_settings),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                if (!gameTitle.isNullOrEmpty()) {
                    Text(
                        gameTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp)
                    )
                }
                Text(
                    stringResource(R.string.per_game_settings_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp, start = 16.dp, end = 16.dp)
                )

                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(categories) { index, category ->
                        FilterChip(
                            selected = selectedCategoryIndex == index,
                            onClick = { selectedCategoryIndex = index },
                            label = { Text(category.first) },
                            leadingIcon = {
                                Icon(
                                    imageVector = category.second,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp)
                ) {
                    when (selectedCategoryIndex) {
                        0 -> SystemTab(
                            global, globalLanguage, globalRegion, useGlobal,
                            systemLanguage, { systemLanguage = it },
                            regionCode, { regionCode = it },
                            vSyncMode, { vSyncMode = it },
                            memoryConfiguration, { memoryConfiguration = it },
                            enableFsIntegrityChecks, { enableFsIntegrityChecks = it },
                            ignoreMissingServices, { ignoreMissingServices = it },
                            enablePerformanceMode, { enablePerformanceMode = it }
                        )
                        1 -> GraphicsTab(
                            global, useGlobal,
                            resScale, { resScale = it },
                            maxAnisotropy, { maxAnisotropy = it },
                            disableThreadedRendering, { disableThreadedRendering = it },
                            stretchToFullscreen, { stretchToFullscreen = it },
                            enableShaderCache, { enableShaderCache = it },
                            enableTextureRecompression, { enableTextureRecompression = it },
                            enableMacroHLE, { enableMacroHLE = it }
                        )
                        2 -> CpuTab(
                            global, useGlobal,
                            useNce, { useNce = it },
                            enablePptc, { enablePptc = it },
                            enableLowPowerPptc, { enableLowPowerPptc = it },
                            enableJitCacheEviction, { enableJitCacheEviction = it },
                            memoryManagerMode, { memoryManagerMode = it }
                        )
                        3 -> InputTab(
                            global, useGlobal,
                            useVirtualController, { useVirtualController = it },
                            useSwitchLayout, { useSwitchLayout = it },
                            virtualControllerPreset, { virtualControllerPreset = it },
                            meloControllerScale, { meloControllerScale = it },
                            meloControllerOpacity, { meloControllerOpacity = it },
                            meloStickButtons, { meloStickButtons = it },
                            meloButtonSlide, { meloButtonSlide = it },
                            meloJoystickDpad, { meloJoystickDpad = it },
                            meloHaptics, { meloHaptics = it },
                            controllerScale, { controllerScale = it },
                            controllerStickSensitivity, { controllerStickSensitivity = it },
                            enableDocked, { enableDocked = it },
                            enableMotion, { enableMotion = it }
                        )
                        4 -> InterfaceTab(
                            global, useGlobal,
                            orientationPreference, { orientationPreference = it },
                            overlayMenuPosition, { overlayMenuPosition = it },
                            overlayMenuOpacity, { overlayMenuOpacity = it }
                        )
                        5 -> LoggingTab(
                            global, useGlobal,
                            enableStubLogs, { enableStubLogs = it },
                            enableInfoLogs, { enableInfoLogs = it },
                            enableWarningLogs, { enableWarningLogs = it },
                            enableErrorLogs, { enableErrorLogs = it },
                            enableGuestLogs, { enableGuestLogs = it },
                            enableTraceLogs, { enableTraceLogs = it },
                            enableFsAccessLogs, { enableFsAccessLogs = it },
                            enableDebugLogs, { enableDebugLogs = it },
                            enableGraphicsLogs, { enableGraphicsLogs = it },
                            fsGlobalAccessLogMode, { fsGlobalAccessLogMode = it }
                        )
                    }
                }
            }
        }
    }
}

// Global system language / region, read from the app preferences the same
// way the game start does. QuickSettings does not hold them.
private fun globalSystemLanguage(activity: Activity): SystemLanguage {
    val prefs = PreferenceManager.getDefaultSharedPreferences(activity)
    val stored = prefs.getString("system_language", "AmericanEnglish") ?: "AmericanEnglish"
    return runCatching { SystemLanguage.valueOf(stored) }.getOrElse { SystemLanguage.AmericanEnglish }
}

private fun globalRegionCode(activity: Activity): RegionCode {
    val prefs = PreferenceManager.getDefaultSharedPreferences(activity)
    val stored = prefs.getString("region_code", "USA") ?: "USA"
    return runCatching { RegionCode.valueOf(stored) }.getOrElse { RegionCode.USA }
}

// --- System tab ---
@Composable
private fun SystemTab(
    global: QuickSettings,
    globalLanguage: SystemLanguage,
    globalRegion: RegionCode,
    useGlobal: String,
    systemLanguage: SystemLanguage?, onSystemLanguage: (SystemLanguage?) -> Unit,
    regionCode: RegionCode?, onRegionCode: (RegionCode?) -> Unit,
    vSyncMode: VSyncMode?, onVSyncMode: (VSyncMode?) -> Unit,
    memoryConfiguration: MemoryConfiguration?, onMemoryConfiguration: (MemoryConfiguration?) -> Unit,
    enableFsIntegrityChecks: Boolean?, onEnableFsIntegrityChecks: (Boolean?) -> Unit,
    ignoreMissingServices: Boolean?, onIgnoreMissingServices: (Boolean?) -> Unit,
    enablePerformanceMode: Boolean?, onEnablePerformanceMode: (Boolean?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_region_language)) {
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.system_language),
            description = stringResource(R.string.desc_system_language),
            selectedValue = systemLanguage,
            options = listOf(null) + SystemLanguage.entries,
            getDisplayText = { lang ->
                if (lang == null) "$useGlobal (${systemLanguageLabel(globalLanguage)})"
                else systemLanguageLabel(lang)
            },
            onOptionSelected = onSystemLanguage
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.region),
            description = stringResource(R.string.desc_region),
            selectedValue = regionCode,
            options = listOf(null) + RegionCode.entries,
            getDisplayText = { region ->
                if (region == null) "$useGlobal (${regionCodeLabel(globalRegion)})"
                else regionCodeLabel(region)
            },
            onOptionSelected = onRegionCode
        )
    }

    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_system_behaviour)) {
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.vsync),
            description = stringResource(R.string.desc_vsync),
            selectedValue = vSyncMode,
            options = listOf(null) + VSyncMode.entries,
            getDisplayText = { mode ->
                if (mode == null) "$useGlobal (${vSyncModeLabel(global.vSyncMode)})"
                else vSyncModeLabel(mode)
            },
            onOptionSelected = onVSyncMode
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.dram_size),
            description = stringResource(R.string.desc_dram_size),
            selectedValue = memoryConfiguration,
            options = listOf(null) + MemoryConfiguration.entries,
            getDisplayText = { configuration ->
                if (configuration == null) "$useGlobal (${memoryConfigurationLabel(global.memoryConfiguration)})"
                else memoryConfigurationLabel(configuration)
            },
            onOptionSelected = onMemoryConfiguration
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.fs_integrity_check),
            description = stringResource(R.string.desc_fs_integrity_check),
            isChecked = enableFsIntegrityChecks ?: global.enableFsIntegrityChecks,
            onCheckedChange = { newValue -> onEnableFsIntegrityChecks(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.ignore_missing_services),
            description = stringResource(R.string.desc_ignore_missing_services),
            isChecked = ignoreMissingServices ?: global.ignoreMissingServices,
            onCheckedChange = { newValue -> onIgnoreMissingServices(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.performance_mode),
            description = stringResource(R.string.desc_performance_mode),
            isChecked = enablePerformanceMode ?: global.enablePerformanceMode,
            onCheckedChange = { newValue -> onEnablePerformanceMode(newValue) }
        )
    }
}

// --- Graphics tab ---
@Composable
private fun GraphicsTab(
    global: QuickSettings,
    useGlobal: String,
    resScale: Float?, onResScale: (Float?) -> Unit,
    maxAnisotropy: Float?, onMaxAnisotropy: (Float?) -> Unit,
    disableThreadedRendering: Boolean?, onDisableThreadedRendering: (Boolean?) -> Unit,
    stretchToFullscreen: Boolean?, onStretchToFullscreen: (Boolean?) -> Unit,
    enableShaderCache: Boolean?, onEnableShaderCache: (Boolean?) -> Unit,
    enableTextureRecompression: Boolean?, onEnableTextureRecompression: (Boolean?) -> Unit,
    enableMacroHLE: Boolean?, onEnableMacroHLE: (Boolean?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_rendering)) {
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.setting_resolution),
            description = stringResource(R.string.desc_resolution_scale),
            selectedValue = resScale,
            options = listOf(null, 0.5f, 0.75f, 1f, 2f, 3f, 4f),
            getDisplayText = { scale ->
                if (scale == null) "$useGlobal (${resScaleLabel(global.resScale)})"
                else resScaleLabel(scale)
            },
            onOptionSelected = onResScale
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.anisotropic_filtering),
            description = stringResource(R.string.desc_anisotropic_filtering),
            selectedValue = maxAnisotropy,
            options = listOf(null, 0.0f, 1.0f, 2.0f, 3.0f, 4.0f),
            getDisplayText = { anisotropy ->
                if (anisotropy == null) "$useGlobal (${maxAnisotropyLabel(global.maxAnisotropy)})"
                else maxAnisotropyLabel(anisotropy)
            },
            onOptionSelected = onMaxAnisotropy
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.disable_threaded_rendering),
            description = stringResource(R.string.desc_disable_threaded_rendering),
            isChecked = disableThreadedRendering ?: global.disableThreadedRendering,
            onCheckedChange = { newValue -> onDisableThreadedRendering(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.stretch_to_fullscreen),
            description = stringResource(R.string.desc_stretch_to_fullscreen),
            isChecked = stretchToFullscreen ?: global.stretchToFullscreen,
            onCheckedChange = { newValue -> onStretchToFullscreen(newValue) }
        )
    }

    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_post_processing)) {
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.shader_cache),
            description = stringResource(R.string.desc_shader_cache),
            isChecked = enableShaderCache ?: global.enableShaderCache,
            onCheckedChange = { newValue -> onEnableShaderCache(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.texture_recompression),
            description = stringResource(R.string.desc_texture_recompression),
            isChecked = enableTextureRecompression ?: global.enableTextureRecompression,
            onCheckedChange = { newValue -> onEnableTextureRecompression(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.macro_hle),
            description = stringResource(R.string.desc_macro_hle),
            isChecked = enableMacroHLE ?: global.enableMacroHLE,
            onCheckedChange = { newValue -> onEnableMacroHLE(newValue) }
        )
    }
}

// --- CPU tab ---
@Composable
private fun CpuTab(
    global: QuickSettings,
    useGlobal: String,
    useNce: Boolean?, onUseNce: (Boolean?) -> Unit,
    enablePptc: Boolean?, onEnablePptc: (Boolean?) -> Unit,
    enableLowPowerPptc: Boolean?, onEnableLowPowerPptc: (Boolean?) -> Unit,
    enableJitCacheEviction: Boolean?, onEnableJitCacheEviction: (Boolean?) -> Unit,
    memoryManagerMode: MemoryManagerMode?, onMemoryManagerMode: (MemoryManagerMode?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_cpu_emulation)) {
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.nce_native_code_execution),
            description = stringResource(R.string.desc_nce),
            isChecked = useNce ?: global.useNce,
            onCheckedChange = { newValue -> onUseNce(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = "PPTC",
            description = stringResource(R.string.desc_pptc),
            isChecked = enablePptc ?: global.enablePptc,
            onCheckedChange = { newValue -> onEnablePptc(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.low_power_pptc),
            description = stringResource(R.string.desc_low_power_pptc),
            isChecked = enableLowPowerPptc ?: global.enableLowPowerPptc,
            onCheckedChange = { newValue -> onEnableLowPowerPptc(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.jit_cache_eviction),
            description = stringResource(R.string.desc_jit_cache_eviction),
            isChecked = enableJitCacheEviction ?: global.enableJitCacheEviction,
            onCheckedChange = { newValue -> onEnableJitCacheEviction(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.memory_manager_mode),
            description = stringResource(R.string.desc_memory_manager_mode),
            selectedValue = memoryManagerMode,
            options = listOf(null) + MemoryManagerMode.entries,
            getDisplayText = { mode ->
                if (mode == null) "$useGlobal (${memoryManagerModeLabel(global.memoryManagerMode)})"
                else memoryManagerModeLabel(mode)
            },
            onOptionSelected = onMemoryManagerMode
        )
    }
}

// --- Input tab ---
@Composable
private fun InputTab(
    global: QuickSettings,
    useGlobal: String,
    useVirtualController: Boolean?, onUseVirtualController: (Boolean?) -> Unit,
    useSwitchLayout: Boolean?, onUseSwitchLayout: (Boolean?) -> Unit,
    virtualControllerPreset: QuickSettings.VirtualControllerPreset?, onVirtualControllerPreset: (QuickSettings.VirtualControllerPreset?) -> Unit,
    meloControllerScale: Float?, onMeloControllerScale: (Float?) -> Unit,
    meloControllerOpacity: Float?, onMeloControllerOpacity: (Float?) -> Unit,
    meloStickButtons: Boolean?, onMeloStickButtons: (Boolean?) -> Unit,
    meloButtonSlide: Boolean?, onMeloButtonSlide: (Boolean?) -> Unit,
    meloJoystickDpad: Boolean?, onMeloJoystickDpad: (Boolean?) -> Unit,
    meloHaptics: Boolean?, onMeloHaptics: (Boolean?) -> Unit,
    controllerScale: Float?, onControllerScale: (Float?) -> Unit,
    controllerStickSensitivity: Float?, onControllerStickSensitivity: (Float?) -> Unit,
    enableDocked: Boolean?, onEnableDocked: (Boolean?) -> Unit,
    enableMotion: Boolean?, onEnableMotion: (Boolean?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_virtual_controller)) {
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.use_virtual_controller),
            description = stringResource(R.string.desc_use_virtual_controller),
            isChecked = useVirtualController ?: global.useVirtualController,
            onCheckedChange = { newValue -> onUseVirtualController(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.use_switch_controller_layout),
            description = stringResource(R.string.desc_use_switch_controller_layout),
            isChecked = useSwitchLayout ?: global.useSwitchLayout,
            onCheckedChange = { newValue -> onUseSwitchLayout(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.controller_layout),
            description = stringResource(R.string.desc_controller_layout),
            selectedValue = virtualControllerPreset,
            options = listOf(null) + QuickSettings.VirtualControllerPreset.entries,
            getDisplayText = { preset ->
                if (preset == null) "$useGlobal (${virtualControllerPresetLabel(global.virtualControllerPreset)})"
                else virtualControllerPresetLabel(preset)
            },
            onOptionSelected = onVirtualControllerPreset
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.melo_controller_size),
            description = stringResource(R.string.desc_melo_controller_size),
            selectedValue = meloControllerScale,
            options = listOf(null, 0.5f, 0.8f, 1.0f, 1.5f, 2.0f, 3.0f),
            getDisplayText = { scale ->
                if (scale == null) "$useGlobal (${scaleLabel(global.meloControllerScale)})"
                else scaleLabel(scale)
            },
            onOptionSelected = onMeloControllerScale
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.melo_controller_opacity),
            description = stringResource(R.string.desc_melo_controller_opacity),
            selectedValue = meloControllerOpacity,
            options = listOf(null, 0.25f, 0.5f, 0.75f, 1.0f),
            getDisplayText = { opacity ->
                if (opacity == null) "$useGlobal (${percentLabel(global.meloControllerOpacity)})"
                else percentLabel(opacity)
            },
            onOptionSelected = onMeloControllerOpacity
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.melo_show_stick_buttons),
            description = stringResource(R.string.desc_melo_show_stick_buttons),
            isChecked = meloStickButtons ?: global.meloStickButtons,
            onCheckedChange = { newValue -> onMeloStickButtons(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.melo_roll_between_buttons),
            description = stringResource(R.string.desc_melo_roll_between_buttons),
            isChecked = meloButtonSlide ?: global.meloButtonSlide,
            onCheckedChange = { newValue -> onMeloButtonSlide(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.melo_dpad_as_stick),
            description = stringResource(R.string.desc_melo_dpad_as_stick),
            isChecked = meloJoystickDpad ?: global.meloJoystickDpad,
            onCheckedChange = { newValue -> onMeloJoystickDpad(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.melo_haptics),
            description = stringResource(R.string.desc_melo_haptics),
            isChecked = meloHaptics ?: global.meloHaptics,
            onCheckedChange = { newValue -> onMeloHaptics(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.settings_controller_scale_title),
            description = stringResource(R.string.desc_controller_scale),
            selectedValue = controllerScale,
            options = listOf(null, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f),
            getDisplayText = { scale ->
                if (scale == null) "$useGlobal (${scaleLabel(global.controllerScale)})"
                else scaleLabel(scale)
            },
            onOptionSelected = onControllerScale
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.setting_stick_sensitivity),
            description = stringResource(R.string.desc_controller_stick_sensitivity),
            selectedValue = controllerStickSensitivity,
            options = listOf(null, 0.5f, 1.0f, 1.5f, 2.0f),
            getDisplayText = { sensitivity ->
                if (sensitivity == null) "$useGlobal (${decimalLabel(global.controllerStickSensitivity)})"
                else decimalLabel(sensitivity)
            },
            onOptionSelected = onControllerStickSensitivity
        )
    }

    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_hardware_input)) {
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.docked_mode),
            description = stringResource(R.string.desc_docked_mode),
            isChecked = enableDocked ?: global.enableDocked,
            onCheckedChange = { newValue -> onEnableDocked(newValue) }
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSwitchItem(
            title = stringResource(R.string.motion_sensor),
            description = stringResource(R.string.desc_motion_sensor),
            isChecked = enableMotion ?: global.enableMotion,
            onCheckedChange = { newValue -> onEnableMotion(newValue) }
        )
    }
}

// --- Interface tab ---
@Composable
private fun InterfaceTab(
    global: QuickSettings,
    useGlobal: String,
    orientationPreference: QuickSettings.OrientationPreference?, onOrientationPreference: (QuickSettings.OrientationPreference?) -> Unit,
    overlayMenuPosition: QuickSettings.OverlayMenuPosition?, onOverlayMenuPosition: (QuickSettings.OverlayMenuPosition?) -> Unit,
    overlayMenuOpacity: Float?, onOverlayMenuOpacity: (Float?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_display)) {
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.screen_orientation),
            description = stringResource(R.string.desc_screen_orientation),
            selectedValue = orientationPreference,
            options = listOf(null) + QuickSettings.OrientationPreference.entries,
            getDisplayText = { preference ->
                if (preference == null) "$useGlobal (${orientationPreferenceLabel(global.orientationPreference)})"
                else orientationPreferenceLabel(preference)
            },
            onOptionSelected = onOrientationPreference
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.overlay_menu_position),
            description = stringResource(R.string.desc_overlay_menu_position),
            selectedValue = overlayMenuPosition,
            options = listOf(null) + QuickSettings.OverlayMenuPosition.entries,
            getDisplayText = { position ->
                if (position == null) "$useGlobal (${overlayMenuPositionLabel(global.overlayMenuPosition)})"
                else overlayMenuPositionLabel(position)
            },
            onOptionSelected = onOverlayMenuPosition
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.overlay_transparency),
            description = stringResource(R.string.desc_overlay_transparency),
            selectedValue = overlayMenuOpacity,
            options = listOf(null, 0.25f, 0.5f, 0.75f, 1.0f),
            getDisplayText = { opacity ->
                if (opacity == null) "$useGlobal (${percentLabel(global.overlayMenuOpacity)})"
                else percentLabel(opacity)
            },
            onOptionSelected = onOverlayMenuOpacity
        )
    }
}

// --- Logging tab ---
@Composable
private fun LoggingTab(
    global: QuickSettings,
    useGlobal: String,
    enableStubLogs: Boolean?, onEnableStubLogs: (Boolean?) -> Unit,
    enableInfoLogs: Boolean?, onEnableInfoLogs: (Boolean?) -> Unit,
    enableWarningLogs: Boolean?, onEnableWarningLogs: (Boolean?) -> Unit,
    enableErrorLogs: Boolean?, onEnableErrorLogs: (Boolean?) -> Unit,
    enableGuestLogs: Boolean?, onEnableGuestLogs: (Boolean?) -> Unit,
    enableTraceLogs: Boolean?, onEnableTraceLogs: (Boolean?) -> Unit,
    enableFsAccessLogs: Boolean?, onEnableFsAccessLogs: (Boolean?) -> Unit,
    enableDebugLogs: Boolean?, onEnableDebugLogs: (Boolean?) -> Unit,
    enableGraphicsLogs: Boolean?, onEnableGraphicsLogs: (Boolean?) -> Unit,
    fsGlobalAccessLogMode: Int?, onFsGlobalAccessLogMode: (Int?) -> Unit
) {
    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_log_levels)) {
        logRow(stringResource(R.string.stub_logs), stringResource(R.string.desc_stub_logs), global.enableStubLogs, enableStubLogs, onEnableStubLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.info_logs), stringResource(R.string.desc_info_logs), global.enableInfoLogs, enableInfoLogs, onEnableInfoLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.warning_logs), stringResource(R.string.desc_warning_logs), global.enableWarningLogs, enableWarningLogs, onEnableWarningLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.error_logs), stringResource(R.string.desc_error_logs), global.enableErrorLogs, enableErrorLogs, onEnableErrorLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.guest_logs), stringResource(R.string.desc_guest_logs), global.enableGuestLogs, enableGuestLogs, onEnableGuestLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.trace_logs), stringResource(R.string.desc_trace_logs), global.enableTraceLogs, enableTraceLogs, onEnableTraceLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.fs_access_logs), stringResource(R.string.desc_fs_access_logs), global.enableFsAccessLogs, enableFsAccessLogs, onEnableFsAccessLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.debug_logs), stringResource(R.string.desc_debug_logs), global.enableDebugLogs, enableDebugLogs, onEnableDebugLogs)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        logRow(stringResource(R.string.graphics_logs), stringResource(R.string.desc_graphics_logs), global.enableGraphicsLogs, enableGraphicsLogs, onEnableGraphicsLogs)
    }

    SettingViews.SettingsCard(title = stringResource(R.string.settings_section_advanced)) {
        SettingViews.SettingSelectionItem(
            title = stringResource(R.string.fs_global_access_log_mode),
            description = stringResource(R.string.desc_fs_global_access_log_mode),
            selectedValue = fsGlobalAccessLogMode,
            options = listOf(null, 0, 1, 2, 3),
            getDisplayText = { mode ->
                if (mode == null) "$useGlobal (${global.fsGlobalAccessLogMode})"
                else mode.toString()
            },
            onOptionSelected = onFsGlobalAccessLogMode
        )
    }
}

// One log toggle row, to keep the nine identical rows short.
@Composable
private fun logRow(
    title: String,
    description: String,
    globalValue: Boolean,
    value: Boolean?,
    onValue: (Boolean?) -> Unit
) {
    SettingViews.SettingSwitchItem(
        title = title,
        description = description,
        isChecked = value ?: globalValue,
        onCheckedChange = { newValue -> onValue(newValue) }
    )
}

// Value labels, matching the global settings screen.
@Composable
private fun resScaleLabel(scale: Float): String {
    return when (scale) {
        0.5f -> stringResource(R.string.resolution_scale_0_5x)
        0.75f -> stringResource(R.string.resolution_scale_0_75x)
        1f -> stringResource(R.string.resolution_scale_1_0x)
        2f -> stringResource(R.string.resolution_scale_2_0x)
        3f -> stringResource(R.string.resolution_scale_3_0x)
        4f -> stringResource(R.string.resolution_scale_4_0x)
        else -> "${scale}x"
    }
}

@Composable
private fun maxAnisotropyLabel(anisotropy: Float): String {
    return when (anisotropy) {
        0.0f -> "0x"
        1.0f -> "2x"
        2.0f -> "4x"
        3.0f -> "8x"
        4.0f -> "16x"
        else -> "${anisotropy}x"
    }
}

@Composable
private fun memoryManagerModeLabel(mode: MemoryManagerMode): String {
    return when (mode) {
        MemoryManagerMode.SoftwarePageTable -> stringResource(R.string.memory_manager_software)
        MemoryManagerMode.HostMapped -> stringResource(R.string.memory_manager_host_fast)
        MemoryManagerMode.HostMappedUnsafe -> stringResource(R.string.memory_manager_host_unchecked)
    }
}

@Composable
private fun memoryConfigurationLabel(configuration: MemoryConfiguration): String {
    return when (configuration) {
        MemoryConfiguration.MemoryConfiguration4GiB -> stringResource(R.string.dram_size_4gib)
        MemoryConfiguration.MemoryConfiguration6GiB -> stringResource(R.string.dram_size_6gib)
        MemoryConfiguration.MemoryConfiguration8GiB -> stringResource(R.string.dram_size_8gib)
        MemoryConfiguration.MemoryConfiguration10GiB -> stringResource(R.string.dram_size_10gib)
        MemoryConfiguration.MemoryConfiguration12GiB -> stringResource(R.string.dram_size_12gib)
    }
}

@Composable
private fun vSyncModeLabel(mode: VSyncMode): String {
    return when (mode) {
        VSyncMode.Switch -> stringResource(R.string.vsync_switch)
        VSyncMode.Unbounded -> stringResource(R.string.vsync_unbounded)
    }
}

@Composable
private fun systemLanguageLabel(language: SystemLanguage): String {
    return when (language) {
        SystemLanguage.Japanese -> stringResource(R.string.lang_japanese)
        SystemLanguage.AmericanEnglish -> stringResource(R.string.lang_american_english)
        SystemLanguage.French -> stringResource(R.string.lang_french)
        SystemLanguage.German -> stringResource(R.string.lang_german)
        SystemLanguage.Italian -> stringResource(R.string.lang_italian)
        SystemLanguage.Spanish -> stringResource(R.string.lang_spanish)
        SystemLanguage.Chinese -> stringResource(R.string.lang_chinese)
        SystemLanguage.Korean -> stringResource(R.string.lang_korean)
        SystemLanguage.Dutch -> stringResource(R.string.lang_dutch)
        SystemLanguage.Portuguese -> stringResource(R.string.lang_portuguese)
        SystemLanguage.Russian -> stringResource(R.string.lang_russian)
        SystemLanguage.Taiwanese -> stringResource(R.string.lang_taiwanese)
        SystemLanguage.BritishEnglish -> stringResource(R.string.lang_british_english)
        SystemLanguage.CanadianFrench -> stringResource(R.string.lang_canadian_french)
        SystemLanguage.LatinAmericanSpanish -> stringResource(R.string.lang_latin_american_spanish)
        SystemLanguage.SimplifiedChinese -> stringResource(R.string.lang_simplified_chinese)
        SystemLanguage.TraditionalChinese -> stringResource(R.string.lang_traditional_chinese)
        SystemLanguage.BrazilianPortuguese -> stringResource(R.string.lang_brazilian_portuguese)
    }
}

@Composable
private fun regionCodeLabel(region: RegionCode): String {
    return when (region) {
        RegionCode.Japan -> stringResource(R.string.region_japan)
        RegionCode.USA -> "USA"
        RegionCode.Europe -> stringResource(R.string.region_europe)
        RegionCode.Australia -> stringResource(R.string.region_australia)
        RegionCode.China -> stringResource(R.string.region_china)
        RegionCode.Korea -> stringResource(R.string.region_korea)
        RegionCode.Taiwan -> stringResource(R.string.region_taiwan)
    }
}

@Composable
private fun virtualControllerPresetLabel(preset: QuickSettings.VirtualControllerPreset): String {
    return when (preset) {
        QuickSettings.VirtualControllerPreset.Default -> stringResource(R.string.controller_layout_default)
        QuickSettings.VirtualControllerPreset.Layout2 -> stringResource(R.string.controller_layout_2)
        QuickSettings.VirtualControllerPreset.Layout3 -> stringResource(R.string.controller_layout_3)
        QuickSettings.VirtualControllerPreset.Layout4 -> stringResource(R.string.controller_layout_4)
        QuickSettings.VirtualControllerPreset.Layout5 -> stringResource(R.string.controller_layout_5)
        QuickSettings.VirtualControllerPreset.Layout6 -> stringResource(R.string.controller_layout_6)
        QuickSettings.VirtualControllerPreset.Layout7 -> stringResource(R.string.controller_layout_7)
    }
}

@Composable
private fun orientationPreferenceLabel(preference: QuickSettings.OrientationPreference): String {
    return when (preference) {
        QuickSettings.OrientationPreference.Sensor -> stringResource(R.string.orientation_sensor)
        QuickSettings.OrientationPreference.SensorLandscape -> stringResource(R.string.orientation_sensor_landscape)
        QuickSettings.OrientationPreference.SensorPortrait -> stringResource(R.string.orientation_sensor_portrait)
    }
}

@Composable
private fun overlayMenuPositionLabel(position: QuickSettings.OverlayMenuPosition): String {
    return when (position) {
        QuickSettings.OverlayMenuPosition.BottomMiddle -> stringResource(R.string.overlay_position_bottom_middle)
        QuickSettings.OverlayMenuPosition.BottomLeft -> stringResource(R.string.overlay_position_bottom_left)
        QuickSettings.OverlayMenuPosition.BottomRight -> stringResource(R.string.overlay_position_bottom_right)
        QuickSettings.OverlayMenuPosition.TopMiddle -> stringResource(R.string.overlay_position_top_middle)
        QuickSettings.OverlayMenuPosition.TopLeft -> stringResource(R.string.overlay_position_top_left)
        QuickSettings.OverlayMenuPosition.TopRight -> stringResource(R.string.overlay_position_top_right)
    }
}

// A scale factor without trailing zeros ("1x", "0.8x", "1.25x").
private fun scaleLabel(value: Float): String {
    return "%.2f".format(value).trimEnd('0').trimEnd('.') + "x"
}

// A decimal with two places ("0.50", "1.00"), like the sensitivity slider.
private fun decimalLabel(value: Float): String {
    return "%.2f".format(value)
}

// An opacity as a percentage ("25%", "100%").
private fun percentLabel(value: Float): String {
    return "%.0f%%".format(value * 100)
}
